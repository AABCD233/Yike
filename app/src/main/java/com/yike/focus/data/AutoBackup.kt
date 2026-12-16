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

    /** 上一次自动备份尝试的结果（成功/失败原因），备份页可以显示 */
    var lastRunMessage: String?
        get() = prefs().getString("auto_backup_last_msg", null)
        private set(v) = prefs().edit().putString("auto_backup_last_msg", v).apply()

    var lastRunAt: Long
        get() = prefs().getLong("auto_backup_last_at", 0L)
        private set(v) = prefs().edit().putLong("auto_backup_last_at", v).apply()

    /** 上一次尝试是不是失败（消息里带「失败」） */
    fun lastRunFailed(): Boolean = lastRunMessage?.contains("失败") == true

    private val running = java.util.concurrent.atomic.AtomicBoolean(false)

    /** 上次失败的时间；失败后半小时内不重试，免得每 15 分钟的 JobScheduler 反复打接口 */
    private var lastFailAt: Long
        get() = prefs().getLong("auto_backup_last_fail", 0L)
        set(v) = prefs().edit().putLong("auto_backup_last_fail", v).apply()

    private const val RETRY_GAP_MS = 30 * 60 * 1000L
    private const val DAY_MS = 24 * 60 * 60 * 1000L

    /**
     * 是否到了该备份的时间。
     * 纯函数，方便单测：lastAt = 0 表示从没备份过 → 立刻该做。
     */
    fun isDue(now: Long, lastAt: Long, days: Int): Boolean =
        lastAt <= 0L || now - lastAt >= days.coerceAtLeast(1) * DAY_MS

    /** 上次失败后半小时内不重试（JobScheduler 每 15 分钟就会调一次） */
    fun shouldSkipAfterFail(now: Long, lastFailAt: Long): Boolean =
        lastFailAt > 0L && now - lastFailAt < RETRY_GAP_MS

    data class LocalFile(val uri: Uri, val name: String, val size: Long, val modified: Long)

    /** 自建索引：名称 -> 大小;时间，防止部分机型 MediaStore 列全为 0 */
    private fun indexRaw(): String = prefs().getString("auto_backup_index", "") ?: ""

    private fun index(): MutableMap<String, LongArray> {
        val map = mutableMapOf<String, LongArray>()
        indexRaw().split(';').filter { it.isNotBlank() }.forEach { entry ->
            val parts = entry.split(',')
            if (parts.size == 3) {
                val size = parts[1].toLongOrNull() ?: -1
                val time = parts[2].toLongOrNull() ?: -1
                map[parts[0]] = longArrayOf(size, time)
            }
        }
        return map
    }

    private fun saveIndex(map: Map<String, LongArray>) {
        prefs().edit().putString(
            "auto_backup_index",
            map.entries.joinToString(";") { (k, v) -> "$k,${v[0]},${v[1]}" },
        ).apply()
    }

    private fun trueSize(context: Context, uri: Uri): Long =
        runCatching { context.contentResolver.openFileDescriptor(uri, "r")?.statSize ?: 0L }
            .getOrDefault(0L)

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
        val idxMap = index()   // 循环里每行都调一次 index() 会重复解析 prefs
        runCatching {
            context.contentResolver.query(collection(), projection, selection, args, null)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val modCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val name = c.getString(nameCol) ?: "备份"
                    val idx = idxMap[name]
                    val sizeFromStore = c.getLong(sizeCol)
                    val timeFromStore = c.getLong(modCol) * 1000
                    val uri = android.content.ContentUris.withAppendedId(collection(), id)
                    out += LocalFile(
                        uri = uri,
                        name = name,
                        size = idx?.get(0)?.takeIf { it > 0 } ?: sizeFromStore.takeIf { it > 0 }
                        ?: trueSize(context, uri),
                        modified = idx?.get(1)?.takeIf { it > 0 } ?: timeFromStore.takeIf { it > 0 }
                        ?: System.currentTimeMillis(),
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
        val size = trueSize(context, uri)
        val map = index()
        map[name] = longArrayOf(size, System.currentTimeMillis())
        saveIndex(map)
        val keep = keepCount
        localFiles(context).drop(keep).forEach { f ->
            runCatching { context.contentResolver.delete(f.uri, null, null) }
        }
        lastLocalAt = System.currentTimeMillis()
        return name
    }

    fun deleteLocal(context: Context, file: LocalFile) {
        runCatching { context.contentResolver.delete(file.uri, null, null) }
        val map = index()
        map.remove(file.name)
        saveIndex(map)
    }

    /** 到了该备份的时间就做一次，返回做了什么 */
    suspend fun runIfDue(context: Context = templateApp): String? = withContext(Dispatchers.IO) {
        // 启动时和回到前台时都会调，别让两次撞在一起各备份一次
        if (!running.compareAndSet(false, true)) return@withContext null
        try {
            runIfDueLocked(context)
        } finally {
            running.set(false)
        }
    }

    private suspend fun runIfDueLocked(context: Context): String? {
        val now = System.currentTimeMillis()
        if (shouldSkipAfterFail(now, lastFailAt)) return null
        val actions = mutableListOf<String>()
        if (localEnabled && isDue(now, lastLocalAt, localDays)) {
            runCatching { backupLocal(context) }
                .onSuccess { actions += "本地 $it" }
                .onFailure { actions += "本地失败：${it.message}" }
        }
        if (webdavEnabled && WebDav.configured() && isDue(now, lastWebDavAt, webdavDays)) {
            runCatching { WebDav.upload() }
                .onSuccess { lastWebDavAt = System.currentTimeMillis(); actions += "WebDAV 已上传" }
                .onFailure { actions += "WebDAV 失败：${it.message}" }
        }
        if (actions.isEmpty()) return null
        val msg = actions.joinToString("；")
        lastRunMessage = msg
        lastRunAt = System.currentTimeMillis()
        lastFailAt = if (msg.contains("失败")) now else 0L
        return msg
    }
}
