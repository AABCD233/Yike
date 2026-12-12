package com.yike.focus.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.yike.focus.templateApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 自动备份：
 * - 本地：写到「下载/一刻备份」，超过保留份数就删最旧的（走 MediaStore，公共目录，卸载也不丢）
 * - WebDAV：上传到用户配置的服务器（单文件覆盖）
 * 触发时机：App 打开时检查，按用户设置的「每 N 天」执行。
 */
object AutoBackup {

    const val FOLDER = "一刻备份"

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var localEnabled: Boolean
        get() = prefs().getBoolean("auto_backup_local", false)
        set(v) = prefs().edit().putBoolean("auto_backup_local", v).apply()

    var webdavEnabled: Boolean
        get() = prefs().getBoolean("auto_backup_webdav", false)
        set(v) = prefs().edit().putBoolean("auto_backup_webdav", v).apply()

    /** 本地备份间隔天数 */
    var localDays: Int
        get() = prefs().getInt("auto_backup_local_days", 1).coerceIn(1, 30)
        set(v) = prefs().edit().putInt("auto_backup_local_days", v.coerceIn(1, 30)).apply()

    /** WebDAV 备份间隔天数 */
    var webdavDays: Int
        get() = prefs().getInt("auto_backup_webdav_days", 1).coerceIn(1, 30)
        set(v) = prefs().edit().putInt("auto_backup_webdav_days", v.coerceIn(1, 30)).apply()

    var keepCount: Int
        get() = prefs().getInt("auto_backup_keep", 5).coerceIn(1, 50)
        set(v) = prefs().edit().putInt("auto_backup_keep", v.coerceIn(1, 50)).apply()

    private var lastLocalAt: Long
        get() = prefs().getLong("auto_backup_last_local", 0L)
        set(v) = prefs().edit().putLong("auto_backup_last_local", v).apply()

    private var lastWebDavAt: Long
        get() = prefs().getLong("auto_backup_last_webdav", 0L)
        set(v) = prefs().edit().putLong("auto_backup_last_webdav", v).apply()

    fun lastLocalTime(): Long = lastLocalAt
    fun lastWebDavTime(): Long = lastWebDavAt

    data class LocalFile(val uri: Uri, val name: String, val size: Long, val modified: Long)

    private fun collection(): Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    } else {
        MediaStore.Files.getContentUri("external")
    }

    /** 列出「下载/一刻备份」里的备份文件（新的在前） */
    fun localFiles(context: Context = templateApp): List<LocalFile> {
        val out = mutableListOf<LocalFile>()
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("%$FOLDER%")
        runCatching {
            context.contentResolver.query(collection(), projection, selection, args, null)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val modCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    out += LocalFile(
                        uri = android.content.ContentUris.withAppendedId(collection(), id),
                        name = c.getString(nameCol) ?: "备份",
                        size = c.getLong(sizeCol),
                        modified = c.getLong(modCol) * 1000,
                    )
                }
            }
        }
        return out.sortedByDescending { it.modified }
    }

    /** 备份到「下载/一刻备份」，并按保留份数清理 */
    fun backupLocal(context: Context = templateApp): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date())
        val name = "yike-$stamp.zip"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/$FOLDER")
            }
        }
        val uri = context.contentResolver.insert(collection(), values)
            ?: error("无法在下载目录创建文件")
        context.contentResolver.openOutputStream(uri)?.use { Backup.exportZip(context, it) }
            ?: error("无法写入备份文件")
        val keep = keepCount
        localFiles(context).drop(keep).forEach { f ->
            runCatching { context.contentResolver.delete(f.uri, null, null) }
        }
        lastLocalAt = System.currentTimeMillis()
        return name
    }

    fun deleteLocal(context: Context, file: LocalFile) {
        runCatching { context.contentResolver.delete(file.uri, null, null) }
    }

    /** 到了该备份的时间就做一次，返回做了什么 */
    suspend fun runIfDue(context: Context = templateApp): String? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val actions = mutableListOf<String>()
        if (localEnabled && now - lastLocalAt >= localDays.toLong() * 24 * 60 * 60 * 1000) {
            runCatching { backupLocal(context) }
                .onSuccess { actions += "本地 $it" }
                .onFailure { actions += "本地失败：${it.message}" }
        }
        if (webdavEnabled && WebDav.configured() &&
            now - lastWebDavAt >= webdavDays.toLong() * 24 * 60 * 60 * 1000
        ) {
            runCatching { WebDav.upload() }
                .onSuccess { lastWebDavAt = System.currentTimeMillis(); actions += "WebDAV 已上传" }
                .onFailure { actions += "WebDAV 失败：${it.message}" }
        }
        if (actions.isEmpty()) null else actions.joinToString("；")
    }
}
