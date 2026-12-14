package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp

/** AI 助手的服务配置：OpenAI 兼容格式，用户自填 */
object AiSettings {

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var baseUrl: String
        get() = prefs().getString("ai_base_url", "https://api.deepseek.com/v1") ?: ""
        set(v) = prefs().edit().putString("ai_base_url", v.trim()).apply()

    var apiKey: String
        get() = prefs().getString("ai_api_key", "") ?: ""
        set(v) = prefs().edit().putString("ai_api_key", v.trim()).apply()

    var model: String
        get() = prefs().getString("ai_model", "deepseek-chat") ?: ""
        set(v) = prefs().edit().putString("ai_model", v.trim()).apply()

    fun configured(): Boolean = baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank()
}
