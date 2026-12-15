package com.yike.focus.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.FileProvider
import com.yike.focus.templateApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * 应用内检查更新 / 下载 / 安装。
 * 走 GitHub Releases API，失败会按顺序换加速镜像重试；
 * 下载到 cacheDir，带真实进度，装完清理旧包。
 */
object UpdateChecker {

    data class Latest(
        val tag: String,
        val htmlUrl: String,
        val apkUrl: String?,
        val newer: Boolean,
        val notes: String = "",
    )

    private const val API_PATH = "/repos/AABCD233/Yike/releases/latest"

    private val apiBases = listOf(
        "https://api.github.com",
        "https://gh-proxy.com/https://api.github.com",
        "https://ghfast.top/https://api.github.com",
    )

    private val scope = CoroutineScope(Dispatchers.IO)
    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** 发现的新版本（有值且 newer 时弹窗） */
    val latest = mutableStateOf<Latest?>(null)
    val checking = mutableStateOf(false)
    val downloading = mutableStateOf(false)
    /** 0f..1f；null 表示不知道总大小（不确定进度） */
    val progress = mutableStateOf<Float?>(null)
    val error = mutableStateOf<String?>(null)
    val installing = mutableStateOf(false)
    /** 上次检查结果，设置页直接显示 */
    val lastResult = mutableStateOf<String?>(null)

    var autoCheck: Boolean
        get() = prefs().getBoolean("auto_check_update", true)
        set(value) = prefs().edit().putBoolean("auto_check_update", value).apply()

    var useAccel: Boolean
        get() = prefs().getBoolean("update_use_accel", true)
        set(value) = prefs().edit().putBoolean("update_use_accel", value).apply()

    fun currentVersion(): String = runCatching {
        templateApp.packageManager.getPackageInfo(templateApp.packageName, 0).versionName ?: "0"
    }.getOrDefault("0")

    private fun isNewer(remote: String, local: String): Boolean {
        val a = remote.split(".", "-", "+").mapNotNull { it.toIntOrNull() }
        val b = local.split(".", "-", "+").mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** 多架构 Release 下按机型挑包；只有单包时直接用它 */
    private fun pickApk(urls: List<String>): String? {
        if (urls.isEmpty()) return null
        for (abi in Build.SUPPORTED_ABIS.map { it.lowercase() }) {
            urls.firstOrNull { it.lowercase().contains(abi) }?.let { return it }
        }
        return urls.firstOrNull { it.contains("arm64", true) } ?: urls.firstOrNull()
    }

    /** Toast 必须在主线程弹，否则会崩 */
    private fun postToast(toast: (String) -> Unit, msg: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            runCatching { toast(msg) }
        }
    }

    fun check(silent: Boolean, toast: (String) -> Unit) {
        if (checking.value) {
            if (!silent) toast("正在检查更新，请稍候…")
            return
        }
        checking.value = true
        error.value = null
        android.util.Log.i("YikeUpdate", "check start silent=$silent current=${currentVersion()}")
        lastResult.value = "检查中…"
        if (!silent) toast("正在检查更新…")
        scope.launch {
          try {
            var lastError: String? = null
            var found: Latest? = null
            for (base in apiBases) {
                val url = base + API_PATH
                try {
                    val text = httpGet(url)
                    val o = JSONObject(text)
                    val tag = o.optString("tag_name").removePrefix("v")
                    val html = o.optString("html_url")
                    val assets = o.optJSONArray("assets")
                    val apks = buildList {
                        for (i in 0 until (assets?.length() ?: 0)) {
                            val u = assets!!.getJSONObject(i).optString("browser_download_url")
                            if (u.endsWith(".apk", true)) add(u)
                        }
                    }
                    if (tag.isBlank()) error("没有版本号")
                    android.util.Log.i("YikeUpdate", "mirror ok base='$base' tag=$tag")
                    found = Latest(
                        tag = tag,
                        htmlUrl = html,
                        apkUrl = pickApk(apks),
                        newer = isNewer(tag, currentVersion()),
                        notes = o.optString("body", ""),
                    )
                    break
                } catch (e: Exception) {
                    lastError = e.message ?: "网络错误"
                    android.util.Log.w("YikeUpdate", "mirror fail base='$base': ${e.message}")
                }
            }
            val result = found
            checking.value = false
            android.util.Log.i("YikeUpdate", "check done found=${result?.tag} newer=${result?.newer}")
            if (result == null) {
                lastResult.value = "检查失败：${lastError ?: "无法连接 GitHub"}"
                if (!silent) postToast(toast, "检查更新失败：${lastError ?: "无法连接 GitHub"}")
                return@launch
            }
            if (result.newer && result.apkUrl != null) {
                lastResult.value = "发现新版本 ${result.tag}"
                android.util.Log.i("YikeUpdate", "show dialog for ${result.tag}")
                latest.value = result
                if (!silent) postToast(toast, "发现新版本 ${result.tag}")
            } else {
                lastResult.value = "已是最新版本（${currentVersion()}）"
                if (!silent) postToast(toast, "已是最新版本（${currentVersion()}）")
            }
          } finally {
            checking.value = false
          }
        }
    }

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.setRequestProperty("User-Agent", "Yike")
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /** 下载到 cacheDir/update/app.apk，带进度 */
    fun download(context: Context, toast: (String) -> Unit) {
        val info = latest.value ?: return
        val rawUrl = info.apkUrl ?: return
        if (downloading.value) return
        downloading.value = true
        progress.value = 0f
        error.value = null
        scope.launch {
            try {
                val url = if (useAccel) "https://gh-proxy.com/$rawUrl" else rawUrl
                val dir = File(context.cacheDir, "update").apply { mkdirs() }
                val dest = File(dir, "app.apk")
                if (dest.exists()) dest.delete()
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: 0L
                var written = 0L
                conn.inputStream.use { input ->
                    dest.outputStream().use { out ->
                        val buf = ByteArray(256 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            written += n
                            progress.value = if (total > 0) (written.toFloat() / total) else null
                        }
                    }
                }
                conn.disconnect()
                if (written < 1024) error("文件太小，可能不是安装包")
                withContext(Dispatchers.Main) { install(context, dest) }
            } catch (e: Exception) {
                // 下载中断别留半个 apk
                runCatching { File(context.cacheDir, "update/app.apk").delete() }
                error.value = e.message ?: "下载失败"
                postToast(toast, "下载失败：${e.message ?: "网络错误"}")
            } finally {
                downloading.value = false
            }
        }
    }

    private fun install(context: Context, file: File) {
        installing.value = true
        runCatching {
            val uri: Uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file
            )
            context.startActivity(
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            latest.value = null
            progress.value = null
        }.onFailure {
            error.value = "无法调用安装器：${it.message}"
        }
        installing.value = false
    }

    /** 启动时清理上次留下的安装包 */
    fun cleanup(context: Context) {
        runCatching {
            File(context.cacheDir, "update").deleteRecursively()
        }
    }
}
