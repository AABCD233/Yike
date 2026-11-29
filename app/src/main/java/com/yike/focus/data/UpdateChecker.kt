package com.yike.focus.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import com.yike.focus.templateApp
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/** 检查 GitHub Releases 是否有新版本，并支持走加速镜像下载 */
object UpdateChecker {

    private const val API_PATH = "/repos/AABCD233/Yike/releases/latest"

    /** 依次尝试直连和几个镜像，任何一个成功就停 */
    private val apiUrls = listOf(
        "https://api.github.com$API_PATH",
        "https://gh-proxy.com/https://api.github.com$API_PATH",
        "https://ghfast.top/https://api.github.com$API_PATH",
    )

    data class Info(
        val version: String,
        val notes: String,
        val apkUrl: String,
    )

    val dialogState = mutableStateOf<Info?>(null)
    val checking = mutableStateOf(false)
    val error = mutableStateOf<String?>(null)

    /** 下载进度：null 表示没在下载，0..100 为百分比 */
    val downloadProgress = mutableStateOf<Int?>(null)
    private var downloadId: Long? = null

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** 自动检查（打开 App 时） */
    var autoCheck: Boolean
        get() = prefs().getBoolean("auto_check_update", true)
        set(value) = prefs().edit().putBoolean("auto_check_update", value).apply()

    /** 下载时使用 GitHub 加速 */
    var useAccel: Boolean
        get() = prefs().getBoolean("update_use_accel", true)
        set(value) = prefs().edit().putBoolean("update_use_accel", value).apply()

    /** 本次运行里点过"稍后"的版本；重启后会重新提示 */
    var skipped: String? = null

    private val mirrors = listOf(
        "https://gh-proxy.com/",
        "https://ghfast.top/",
        "https://ghproxy.net/",
    )

    fun accelerate(url: String): String = mirrors.first() + url

    /** 由界面每秒调用：刷新下载进度，完成后拉起安装 */
    fun refreshDownload(context: Context) {
        val id = downloadId ?: return
        val dm = context.getSystemService(android.app.DownloadManager::class.java) ?: return
        val cursor = dm.query(android.app.DownloadManager.Query().setFilterById(id)) ?: return
        cursor.use { c ->
            if (!c.moveToFirst()) return
            val status = c.getInt(c.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_STATUS))
            val total = c.getLong(c.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            val done = c.getLong(c.getColumnIndexOrThrow(android.app.DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            if (status == android.app.DownloadManager.STATUS_SUCCESSFUL) {
                downloadProgress.value = null
                downloadId = null
                runCatching {
                    val uri = dm.getUriForDownloadedFile(id) ?: return@runCatching
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }
            } else if (status == android.app.DownloadManager.STATUS_FAILED) {
                downloadProgress.value = null
                downloadId = null
                toast("下载失败，可以关掉加速再试")
            } else {
                downloadProgress.value = if (total > 0) (done * 100 / total).toInt() else 0
            }
        }
    }

    fun currentVersion(): String = runCatching {
        templateApp.packageManager.getPackageInfo(templateApp.packageName, 0).versionName ?: "0"
    }.getOrDefault("0")

    fun checkNow(context: Context, silent: Boolean = false) {
        if (checking.value) {
            if (!silent) toast("正在检查更新，请稍候…")
            return
        }
        checking.value = true
        error.value = null
        if (!silent) toast("正在检查更新…")
        thread {
            runCatching {
                var text: String? = null
                var lastError: Exception? = null
                for (u in apiUrls) {
                    try {
                        val conn = URL(u).openConnection() as HttpURLConnection
                        conn.setRequestProperty("User-Agent", "Yike")
                        conn.setRequestProperty("Accept", "application/vnd.github+json")
                        conn.connectTimeout = 5000
                        conn.readTimeout = 5000
                        if (conn.responseCode in 200..299) {
                            text = conn.inputStream.bufferedReader().use { it.readText() }
                            break
                        }
                    } catch (e: Exception) {
                        lastError = e
                    }
                }
                if (text == null) throw lastError ?: IllegalStateException("无法连接 GitHub")
                val obj = JSONObject(text)
                val tag = obj.getString("tag_name").removePrefix("v")
                val body = obj.optString("body", "")
                val asset = obj.optJSONArray("assets")?.let { arr ->
                    (0 until arr.length()).map { arr.getJSONObject(it) }
                        .firstOrNull { it.getString("name").endsWith(".apk") }
                }
                val url = asset?.getString("browser_download_url") ?: ""
                if (isNewer(tag, currentVersion()) && url.isNotEmpty()) {
                    val info = Info(tag, body, url)
                    if (!silent || (skipped != tag && dialogState.value == null)) {
                        dialogState.value = info
                    }
                } else if (!silent) {
                    toast("已经是最新版本 ${currentVersion()}")
                }
            }.onFailure {
                if (!silent) {
                    val reason = it.message?.takeIf { m -> m.isNotBlank() } ?: "无法连接 GitHub，请稍后重试"
                    toast("检查失败：$reason")
                }
            }
            checking.value = false
        }
    }

    private fun toast(text: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            runCatching {
                android.widget.Toast.makeText(templateApp, text, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun isNewer(remote: String, local: String): Boolean {
        fun parts(v: String) = v.split(".", "-", "+").mapNotNull { it.toIntOrNull() }
        val a = parts(remote)
        val b = parts(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    fun openDownload(context: Context, info: Info) {
        val url = if (useAccel) accelerate(info.apkUrl) else info.apkUrl
        runCatching {
            val dm = context.getSystemService(android.app.DownloadManager::class.java)
            if (dm != null) {
                val request = android.app.DownloadManager.Request(Uri.parse(url))
                    .setTitle("一刻 ${info.version}")
                    .setDescription("正在下载新版本")
                    .setNotificationVisibility(
                        android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                    )
                    .setDestinationInExternalPublicDir(
                        android.os.Environment.DIRECTORY_DOWNLOADS,
                        "yike-${info.version}.apk",
                    )
                    .setMimeType("application/vnd.android.package-archive")
                downloadId = dm.enqueue(request)
                downloadProgress.value = 0
                toast("已开始下载")
            } else {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
}
