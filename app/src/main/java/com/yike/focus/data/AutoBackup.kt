package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 自动备份：
 * - 本地：写 zip 到 filesDir/backups，超过保留数量就删最旧的
 * - WebDAV：上传到用户配置的服务器（单文件覆盖，避免远端堆积）
 * 触发时机：App 打开 / 回到前台时检查，默认每天一次。
 */
object AutoBackup {

    private const val DAY = 24L * 60 * 60 * 1000

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var localEnabled: Boolean
        get() = prefs().getBoolean("auto_backup_local", false)
        set(v) = prefs().edit().putBoolean("auto_backup_local", v).apply()

    var webdavEnabled: Boolean
        get() = prefs().getBoolean("auto_backup_webdav", false)
        set(v) = prefs().edit().putBoolean("auto_backup_webdav", v).apply()

    /** 本地保留几份 */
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

    fun dir(context: Context = templateApp): File =
        File(context.filesDir, "backups").apply { mkdirs() }

    fun localFiles(context: Context = templateApp): List<File> =
        dir(context).listFiles()?.filter { it.name.endsWith(".zip") }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()

    /** 写一份本地备份，并按保留数量清理旧文件 */
    fun backupLocal(context: Context = templateApp): File {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date())
        val out = File(dir(context), "yike-$stamp.zip")
        out.outputStream().use { Backup.exportZip(context, it) }
        val keep = keepCount
        localFiles(context).drop(keep).forEach { runCatching { it.delete() } }
        lastLocalAt = System.currentTimeMillis()
        return out
    }

    fun deleteLocal(file: File) = runCatching { file.delete() }.getOrDefault(false)

    /** 到了该备份的时间就做一次，返回做了什么（用于日志/提示） */
    suspend fun runIfDue(context: Context = templateApp): String? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val actions = mutableListOf<String>()
        if (localEnabled && now - lastLocalAt >= DAY) {
            runCatching { backupLocal(context) }
                .onSuccess { actions += "本地 ${it.name}" }
                .onFailure { actions += "本地失败：${it.message}" }
        }
        if (webdavEnabled && WebDav.configured() && now - lastWebDavAt >= DAY) {
            runCatching { WebDav.upload() }
                .onSuccess { lastWebDavAt = System.currentTimeMillis(); actions += "WebDAV 已上传" }
                .onFailure { actions += "WebDAV 失败：${it.message}" }
        }
        if (actions.isEmpty()) null else actions.joinToString("；")
    }
}
