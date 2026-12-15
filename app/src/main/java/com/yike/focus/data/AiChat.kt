package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp
import org.json.JSONArray
import org.json.JSONObject

/** 本地对话记录 + 发送前的上下文裁剪 */
object AiChat {

    data class Msg(val role: String, val content: String)

    /** 一次请求最多带多少字符的上下文（粗估，约 1 万 token 上下） */
    const val MAX_CONTEXT_CHARS = 24000

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(): List<Msg> {
        val raw = prefs().getString("ai_chat_log", null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<Msg>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val role = o.optString("role")
            val content = o.optString("content")
            if (role.isNotBlank() && content.isNotBlank()) out += Msg(role, content)
        }
        return out
    }

    fun save(list: List<Msg>) {
        val arr = JSONArray()
        list.takeLast(200).forEach {
            arr.put(JSONObject().put("role", it.role).put("content", it.content))
        }
        prefs().edit().putString("ai_chat_log", arr.toString()).apply()
    }

    fun clear() {
        prefs().edit().remove("ai_chat_log").apply()
    }

    /**
     * 上下文超长时裁掉最早的消息（不额外花钱调模型）。
     * 返回裁剪后的列表 + 被丢掉的条数（界面可以提示一句）。
     */
    fun trim(list: List<Msg>, maxChars: Int = MAX_CONTEXT_CHARS): Pair<List<Msg>, Int> {
        if (list.isEmpty()) return emptyList<Msg>() to 0
        var total = list.sumOf { it.content.length }
        if (total <= maxChars) return list to 0
        var start = 0
        while (start < list.size - 1 && total > maxChars) {
            total -= list[start].content.length
            start++
        }
        // 裁剪后让第一条尽量是用户消息，模型更好接
        while (start < list.size - 1 && list[start].role != "user") start++
        return list.subList(start, list.size).toList() to start
    }
}
