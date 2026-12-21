package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * 私人功能：一刻自己的 AI 模型调用本机 proot 工具桥。
 *
 * 只负责发工具清单/工具调用请求；模型仍是一刻里配置的那个。
 * 正式 release 不显示入口，由 BuildConfig.PRIVATE_AGENT 控制。
 */
object AiExternal {

    const val DEFAULT_URL = "http://127.0.0.1:18765"
    const val DEFAULT_MAX_ROUNDS = 40

    /** 每轮回复最多调用多少次外部工具；0/负数按默认值算 */
    var maxRounds: Int
        get() = prefs().getInt("ai_ext_max_rounds", DEFAULT_MAX_ROUNDS).let {
            if (it <= 0) DEFAULT_MAX_ROUNDS else it.coerceIn(4, 200)
        }
        set(v) = prefs().edit().putInt("ai_ext_max_rounds", v.coerceIn(4, 200)).apply()

    /** 只有 PRIVATE_AGENT=true 的私人构建才会启用 */
    val available: Boolean
        get() = com.yike.focus.BuildConfig.PRIVATE_AGENT

    private const val KEY_ENABLED = "ai_ext_enabled"
    private const val KEY_URL = "ai_ext_url"
    private const val KEY_TOKEN = "ai_ext_token"

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs().getBoolean(KEY_ENABLED, false)
        set(v) = prefs().edit().putBoolean(KEY_ENABLED, v).apply()

    var baseUrl: String
        get() = prefs().getString(KEY_URL, DEFAULT_URL)?.ifBlank { DEFAULT_URL } ?: DEFAULT_URL
        set(v) = prefs().edit().putString(KEY_URL, v.trim().ifBlank { DEFAULT_URL }).apply()

    var token: String
        get() = prefs().getString(KEY_TOKEN, "") ?: ""
        set(v) = prefs().edit().putString(KEY_TOKEN, v.trim()).apply()

    fun configured(): Boolean = enabled && baseUrl.isNotBlank() && token.isNotBlank()

    data class Tool(val name: String, val description: String, val parameters: JSONObject, val danger: Boolean)

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(330, TimeUnit.SECONDS)
        .build()

    private fun friendlyError(e: Throwable, action: String): String = when (e) {
        is java.net.ConnectException -> "$action：连不上本机工具桥，确认桥接已启动、地址端口正确"
        is java.net.SocketTimeoutException -> "$action：本机工具桥超时"
        is java.net.UnknownHostException -> "$action：地址解析失败"
        else -> "$action：${e.message ?: e.javaClass.simpleName}"
    }

    private fun request(path: String): Request =
        Request.Builder()
            .url(baseUrl.trimEnd('/') + path)
            .addHeader("X-Bridge-Token", token)
            .build()

    suspend fun listTools(): List<Tool> = withContext(Dispatchers.IO) {
        if (!available) error("本机工具桥只在私人构建里可用")
        if (baseUrl.isBlank() || token.isBlank()) error("先填本机工具桥地址和令牌")
        val req = request("/tools")
        val text = try {
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("本机工具桥返回 HTTP ${resp.code}")
                body
            }
        } catch (t: Throwable) {
            if (t is IllegalStateException) throw t
            error(friendlyError(t, "读取工具清单失败"))
        }
        val root = runCatching { JSONObject(text) }.getOrNull()
            ?: error("本机工具桥返回的不是 JSON")
        if (!root.optBoolean("ok", false)) error(root.optString("error").ifBlank { "本机工具桥报错" })
        val arr = root.optJSONArray("tools") ?: JSONArray()
        val out = mutableListOf<Tool>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name")
            if (name.isBlank()) continue
            out += Tool(
                name = name,
                description = o.optString("description"),
                parameters = o.optJSONObject("parameters") ?: JSONObject().put("type", "object"),
                danger = o.optBoolean("danger", false),
            )
        }
        out
    }

    suspend fun call(name: String, args: JSONObject): String = withContext(Dispatchers.IO) {
        if (!configured()) error("本机工具桥还没启用或没填令牌")
        val body = JSONObject().put("name", name).put("arguments", args).toString()
        val req = Request.Builder()
            .url(baseUrl.trimEnd('/') + "/call")
            .addHeader("X-Bridge-Token", token)
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        val text = try {
            client.newCall(req).execute().use { resp ->
                val b = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("本机工具桥返回 HTTP ${resp.code}")
                b
            }
        } catch (t: Throwable) {
            if (t is IllegalStateException) throw t
            error(friendlyError(t, "执行本机工具失败"))
        }
        val root = runCatching { JSONObject(text) }.getOrNull()
            ?: error("本机工具桥返回的不是 JSON")
        if (!root.optBoolean("ok", false)) {
            error(root.optString("error").ifBlank { "工具执行失败" })
        }
        root.optString("content")
    }

    fun isExternal(name: String): Boolean = name.startsWith("ext_")

    /**
     * 返回需要确认的原因；null 表示可直接自动执行。
     * 确认范围按用户选择：系统设置/安装卸载、提权或系统级命令、手机操控。
     */
    fun dangerReason(name: String, args: JSONObject): String? {
        if (name.startsWith("ext_phone")) return "手机操控类操作"
        if (name == "ext_write_file" || name == "ext_replace_in_file") {
            val path = args.optString("path")
            if (isSystemPath(path)) return "会修改系统路径"
        }
        if (name == "ext_bash") {
            return bashDangerReason(args.optString("command"))
        }
        return null
    }

    fun isSystemPath(path: String): Boolean {
        val p = path.trim()
        return p == "/system" || p == "/data" || p == "/vendor" ||
            p.startsWith("/system/") || p.startsWith("/data/system/") ||
            p.startsWith("/data/adb/") || p.startsWith("/vendor/") ||
            p.startsWith("/proc/") || p.startsWith("/sys/")
    }

    private val DANGER_PATTERNS: List<Pair<Regex, String>> = listOf(
        Regex("""(?i)(^|[;&|]\s*)(sudo|su)\b""") to "提权命令",
        Regex("""(?i)\b(pm|cmd\s+package)\s+(install|uninstall|disable|enable|hide|unhide|clear|grant|revoke)\b""") to "安装/卸载或修改应用状态",
        Regex("""(?i)\bsettings\s+(put|delete|reset)\b""") to "修改系统设置",
        Regex("""(?i)\b(reboot|shutdown|poweroff)\b""") to "重启/关机",
        Regex("""(?i)\b(mount|umount)\b""") to "挂载/卸载文件系统",
        Regex("""(?i)\bsetprop\b""") to "修改系统属性",
        Regex("""(?i)\b(am|activity)\s+(start|start-activity|stop|force-stop|broadcast|kill)\b""") to "操控 Android 应用",
        Regex("""(?i)\binput\s+(tap|swipe|text|keyevent|draganddrop|motionevent)\b""") to "手机操控",
        Regex("""(?i)\badb\s+(install|uninstall|root|remount|reboot|shell)\b""") to "ADB 系统操作",
        Regex("""(?i)\b(systemctl|service)\s+(start|stop|restart|reload)\b""") to "管理系统服务",
        Regex("""(?i)\brm\s+(-[a-z]*\s+)*/(system|data|sdcard|vendor|etc)\b""") to "删除系统目录/存储",
        Regex("""(?i)>\s*/(system|data/system|data/adb|vendor|etc)\b""") to "写入系统路径",
    )

    fun bashDangerReason(command: String): String? {
        if (command.isBlank()) return null
        return DANGER_PATTERNS.firstOrNull { it.first.containsMatchIn(command) }?.second
    }

    fun describe(name: String, args: JSONObject): String = when (name) {
        "ext_bash" -> "运行命令：\n" + args.optString("command").take(600)
        "ext_write_file" -> "写入文件：" + args.optString("path") + "\n" + args.optString("content").take(200)
        "ext_replace_in_file" -> "修改文件：" + args.optString("path")
        "ext_phone_adb" -> "通过 ADB 执行手机命令：\n" + args.optString("command").take(600)
        else -> name + "\n" + args.toString().take(400)
    }
}
