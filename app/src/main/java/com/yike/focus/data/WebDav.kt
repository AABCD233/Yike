package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * WebDAV 备份：把 zip 备份上传到用户自己的服务器，或者拉回来恢复。
 * 只支持最常见的 PUT / GET / MKCOL，够用且不依赖第三方服务。
 */
object WebDav {

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var url: String
        get() = prefs().getString("webdav_url", "") ?: ""
        set(v) = prefs().edit().putString("webdav_url", v).apply()

    var user: String
        get() = prefs().getString("webdav_user", "") ?: ""
        set(v) = prefs().edit().putString("webdav_user", v).apply()

    var password: String
        get() = prefs().getString("webdav_pass", "") ?: ""
        set(v) = prefs().edit().putString("webdav_pass", v).apply()

    /** 远端文件名，默认 yike-backup.zip */
    var fileName: String
        get() = prefs().getString("webdav_file", "yike-backup.zip") ?: "yike-backup.zip"
        set(v) = prefs().edit().putString("webdav_file", v).apply()

    var lastSyncAt: Long
        get() = prefs().getLong("webdav_last", 0L)
        set(v) = prefs().edit().putLong("webdav_last", v).apply()

    fun configured(): Boolean = url.isNotBlank()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private fun targetUrl(): String {
        val base = url.trim().trimEnd('/')
        return "$base/${fileName.trim().ifBlank { "yike-backup.zip" }}"
    }

    private fun auth(): String? =
        if (user.isBlank()) null else Credentials.basic(user, password)

    /** 检查地址是否可访问（PROPFIND 目录） */
    fun test(): Result<String> = runCatching {
        val req = Request.Builder()
            .url(url.trim().trimEnd('/') + "/")
            .method("PROPFIND", ByteArray(0).toRequestBody(null))
            .header("Depth", "0")
            .apply { auth()?.let { header("Authorization", it) } }
            .build()
        client.newCall(req).execute().use { resp ->
            when {
                resp.isSuccessful || resp.code == 207 -> "连接成功（${resp.code}）"
                resp.code == 401 -> error("认证失败，检查用户名或密码")
                resp.code == 404 -> error("目录不存在（404），请先创建该文件夹")
                else -> error("服务器返回 ${resp.code}")
            }
        }
    }

    /** 上传当前数据（内部生成 zip 备份） */
    fun upload(): Result<String> = runCatching {
        if (!configured()) error("还没填 WebDAV 地址")
        val buffer = ByteArrayOutputStream()
        val images = Backup.exportZip(templateApp, buffer)
        val bytes = buffer.toByteArray()
        val req = Request.Builder()
            .url(targetUrl())
            .put(bytes.toRequestBody("application/zip".toMediaType()))
            .apply { auth()?.let { header("Authorization", it) } }
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("上传失败：HTTP ${resp.code}")
        }
        lastSyncAt = System.currentTimeMillis()
        "已上传 ${bytes.size / 1024} KB（含 $images 张图）"
    }

    /** 从服务器拉取备份并恢复 */
    fun downloadAndRestore(context: Context): Result<Backup.ImportResult> = runCatching {
        if (!configured()) error("还没填 WebDAV 地址")
        val req = Request.Builder()
            .url(targetUrl())
            .get()
            .apply { auth()?.let { header("Authorization", it) } }
            .build()
        val bytes = client.newCall(req).execute().use { resp ->
            when {
                resp.code == 404 -> error("服务器上没有找到 ${fileName}")
                !resp.isSuccessful -> error("下载失败：HTTP ${resp.code}")
                else -> resp.body?.bytes() ?: error("服务器返回空内容")
            }
        }
        bytes.inputStream().use { Backup.importAny(context, it) }
    }

    /** 备份文件在本地的临时副本，便于分享排查 */
    fun saveLocalCopy(context: Context): Result<File> = runCatching {
        val dir = File(context.cacheDir, "webdav").apply { mkdirs() }
        val out = File(dir, "yike-backup.zip")
        out.outputStream().use { Backup.exportZip(context, it) }
        out
    }
}
