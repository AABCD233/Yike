package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp

/** AI 助手的服务配置：OpenAI 兼容 / Anthropic Claude，都用户自填 */
object AiSettings {

    const val PROTOCOL_OPENAI = "openai"
    const val PROTOCOL_ANTHROPIC = "anthropic"

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** 默认人格提示词（用户可在设置里改，也能一键恢复） */
    val defaultSystemPrompt: String = """
        你是「一刻」App 里的待办助手。用户会用中文描述想做的事，你帮忙整理成待办。
        规则：
        1. 当用户明确要「生成/整理/拆解待办」时，按 todo.txt 语法输出，每行一条，格式：
           (A) 标题 +清单名 @上下文 due:2026-12-31 dur:25 rounds:4 mode:COUNTDOWN
           - 优先级：重要紧急 (A)、重要不紧急 (B)、不重要紧急 (C)、其他 (D)
           - dur 是分钟，rounds 是轮数，mode 是 COUNTDOWN / COUNTUP / NONE
           - 不确定的项目、日期、上下文就不要写，只写标题和优先级
        2. 其它情况（聊天、提问、建议）正常回答，不要硬凑 todo.txt。
        3. 用中文，简洁。
    """.trimIndent()

    var protocol: String
        get() = prefs().getString("ai_protocol", PROTOCOL_OPENAI) ?: PROTOCOL_OPENAI
        set(v) = prefs().edit().putString("ai_protocol", v).apply()

    var baseUrl: String
        get() = prefs().getString("ai_base_url", "https://api.deepseek.com/v1") ?: ""
        set(v) = prefs().edit().putString("ai_base_url", normalizeBaseUrl(v)).apply()

    var apiKey: String
        get() = prefs().getString("ai_api_key", "") ?: ""
        set(v) = prefs().edit().putString("ai_api_key", v.trim()).apply()

    /** 思考深度：0 关 / 1 低 / 2 中 / 3 高 */
    var thinkingDepth: Int
        get() = prefs().getInt("ai_thinking_depth", 0).coerceIn(0, 3)
        set(v) = prefs().edit().putInt("ai_thinking_depth", v.coerceIn(0, 3)).apply()

    var model: String
        get() = prefs().getString("ai_model", "deepseek-chat") ?: ""
        set(v) = prefs().edit().putString("ai_model", v.trim()).apply()

    /** 用户改过的人格提示词；没改过或清空就等于默认 */
    var systemPrompt: String
        get() = prefs().getString("ai_system_prompt", null)?.takeIf { it.isNotBlank() } ?: defaultSystemPrompt
        set(v) = prefs().edit().putString("ai_system_prompt", v).apply()

    fun resetSystemPrompt() {
        prefs().edit().remove("ai_system_prompt").apply()
    }

    fun systemPromptIsDefault(): Boolean =
        prefs().getString("ai_system_prompt", null)?.takeIf { it.isNotBlank() } == null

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
