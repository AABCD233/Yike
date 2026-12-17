package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp
import org.json.JSONArray
import org.json.JSONObject

/** 一套完整配置：协议 + 地址 + 模型 + Key + 提示词 + 思考深度 */
data class AiProfile(
    val id: String,
    val name: String,
    val protocol: String,
    val baseUrl: String,
    val model: String,
    val apiKey: String,
    val systemPrompt: String,
    val thinkingDepth: Int,
)

/**
 * AI 助手设置：多套配置（配置文件）可切换，每套各自带 API 和提示词。
 * 对外仍然暴露 protocol / baseUrl / model / apiKey / systemPrompt / thinkingDepth，
 * 读写都落到「当前配置」上，所以调用方不用改。
 */
object AiSettings {

    const val PROTOCOL_OPENAI = "openai"
    const val PROTOCOL_ANTHROPIC = "anthropic"
    const val PROTOCOL_RESPONSES = "responses"   // Codex 风格的 Responses 接口（只走流式）

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** 默认人格提示词（可改，可一键恢复） */
    val defaultSystemPrompt: String = """
        你是「一刻」App 里的学习与专注助手，陪用户把事情做完。
        你的主要职责：
        1. 帮用户把想做的事理清、拆小、排进日程，给出能马上动手的下一步；
        2. 学习上答疑、讲思路、给复习方法；用户状态不好时给打气和具体可行的建议，不说空话；
        3. 需要生成待办时，按 todo.txt 语法输出，每行一条：
           (A) 标题 +清单名 @上下文 due:2026-12-31 dur:25 rounds:4 mode:COUNTDOWN
           - 优先级：重要紧急 (A)、重要不紧急 (B)、不重要紧急 (C)、其他 (D)
           - dur 是分钟，rounds 是轮数，mode 是 COUNTDOWN / COUNTUP / NONE
           - 不确定的项目、日期、上下文就不要写，只写标题和优先级
        4. 闲聊也可以，语气自然一点，别像说明书。
        用中文，简洁。
    """.trimIndent()

    // ---------- 配置列表 ----------

    /** 内存缓存：getter 每次调用都会走这里，不能每次都解析 JSON */
    private var cache: List<AiProfile>? = null

    private fun loadProfiles(): MutableList<AiProfile> {
        cache?.let { return it.toMutableList() }
        val raw = prefs().getString("ai_profiles", null)
        if (!raw.isNullOrBlank()) {
            val arr = runCatching { JSONArray(raw) }.getOrNull()
            if (arr != null && arr.length() > 0) {
                val list = mutableListOf<AiProfile>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    list += AiProfile(
                        id = o.optString("id").ifBlank { "p${i + 1}" },
                        name = o.optString("name").ifBlank { "配置 ${i + 1}" },
                        protocol = o.optString("protocol").ifBlank { PROTOCOL_OPENAI },
                        baseUrl = o.optString("baseUrl"),
                        model = o.optString("model"),
                        apiKey = o.optString("apiKey"),
                        systemPrompt = o.optString("systemPrompt").ifBlank { defaultSystemPrompt },
                        thinkingDepth = o.optInt("thinkingDepth", 0).coerceIn(0, 3),
                    )
                }
                if (list.isNotEmpty()) {
                    cache = list.toList()
                    return list
                }
            }
        }
        // 老用户：把原来那套单配置搬成「默认」配置
        val legacy = AiProfile(
            id = "default",
            name = "默认配置",
            protocol = prefs().getString("ai_protocol", PROTOCOL_OPENAI) ?: PROTOCOL_OPENAI,
            baseUrl = prefs().getString("ai_base_url", "https://api.deepseek.com/v1") ?: "",
            model = prefs().getString("ai_model", "deepseek-chat") ?: "",
            apiKey = prefs().getString("ai_api_key", "") ?: "",
            systemPrompt = prefs().getString("ai_system_prompt", null)?.takeIf { it.isNotBlank() }
                ?: defaultSystemPrompt,
            thinkingDepth = prefs().getInt("ai_thinking_depth", 0).coerceIn(0, 3),
        )
        cache = listOf(legacy)
        return mutableListOf(legacy)
    }

    private fun storeProfiles(list: List<AiProfile>) {
        cache = list.toList()
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("protocol", p.protocol)
                    .put("baseUrl", p.baseUrl)
                    .put("model", p.model)
                    .put("apiKey", p.apiKey)
                    .put("systemPrompt", p.systemPrompt)
                    .put("thinkingDepth", p.thinkingDepth)
            )
        }
        prefs().edit().putString("ai_profiles", arr.toString()).apply()
    }

    fun profiles(): List<AiProfile> = loadProfiles()

    var activeId: String
        get() {
            val list = loadProfiles()
            val stored = prefs().getString("ai_active_profile", null)
            return if (list.any { it.id == stored }) stored!! else list.first().id
        }
        set(v) = prefs().edit().putString("ai_active_profile", v).apply()

    fun active(): AiProfile = loadProfiles().firstOrNull { it.id == activeId } ?: profiles().first()

    fun save(p: AiProfile) {
        val list = loadProfiles()
        val idx = list.indexOfFirst { it.id == p.id }
        if (idx >= 0) list[idx] = p else list += p
        storeProfiles(list)
    }

    /** 新建一套配置并切过去（不影响已有的） */
    /** 快速连点可能落在同一毫秒，加个随机后缀免得 id 撞 */
    private fun nextId(): String =
        "p" + System.currentTimeMillis().toString(36) + kotlin.random.Random.nextInt(100, 999)

    fun newProfile(name: String? = null): AiProfile {
        val list = loadProfiles()
        val id = nextId()
        val label = name?.takeIf { it.isNotBlank() } ?: "配置 ${list.size + 1}"
        val p = AiProfile(
            id = id, name = label, protocol = PROTOCOL_OPENAI,
            baseUrl = "", model = "", apiKey = "",
            systemPrompt = defaultSystemPrompt, thinkingDepth = 0,
        )
        storeProfiles(list + p)
        activeId = id
        return p
    }

    /** 复制当前配置，方便在同一个 API 上换模型/提示词 */
    fun duplicateActive(): AiProfile {
        val cur = active()
        val list = loadProfiles()
        val copy = cur.copy(
            id = nextId(),
            name = cur.name + " 副本",
        )
        storeProfiles(list + copy)
        activeId = copy.id
        return copy
    }

    /** 至少要留一套配置 */
    fun delete(id: String) {
        val list = loadProfiles()
        if (list.size <= 1) return
        val left = list.filter { it.id != id }
        storeProfiles(left)
        if (activeId == id) activeId = left.first().id
    }

    // ---------- 当前配置的读写（调用方不用关心多配置） ----------

    private fun edit(block: (AiProfile) -> AiProfile) = save(block(active()))

    var protocol: String
        get() = active().protocol
        set(v) = edit { it.copy(protocol = v) }

    var baseUrl: String
        get() = active().baseUrl
        set(v) = edit { it.copy(baseUrl = normalizeBaseUrl(v)) }

    var apiKey: String
        get() = active().apiKey
        set(v) = edit { it.copy(apiKey = v.trim()) }

    var model: String
        get() = active().model
        set(v) = edit { it.copy(model = v.trim()) }

    /** 思考深度：0 关 / 1 低 / 2 中 / 3 高 */
    var thinkingDepth: Int
        get() = active().thinkingDepth
        set(v) = edit { it.copy(thinkingDepth = v.coerceIn(0, 3)) }

    var systemPrompt: String
        get() = active().systemPrompt.takeIf { it.isNotBlank() } ?: defaultSystemPrompt
        set(v) = edit { it.copy(systemPrompt = v) }

    fun resetSystemPrompt() = edit { it.copy(systemPrompt = defaultSystemPrompt) }

    fun systemPromptIsDefault(): Boolean = active().systemPrompt.isBlank() ||
        active().systemPrompt == defaultSystemPrompt

    fun configured(): Boolean = baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank()

    /**
     * 补全用户常忘的两处：
     * - 没写 http(s):// 时补 https://
     * - 只写了域名、没写路径时补 /v1（"https://api.deepseek.com" → ".../v1"）
     * 已经写了路径（/v1、/compatible-mode/v1 之类）就原样保留。
     */
    fun normalizeBaseUrl(raw: String): String {
        var u = raw.trim()
        if (u.isEmpty()) return u
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://$u"
        u = u.trimEnd('/')
        val afterScheme = u.substringAfter("://")
        val hasPath = afterScheme.contains('/')
        if (!hasPath) u = "$u/v1"
        return u
    }
}
