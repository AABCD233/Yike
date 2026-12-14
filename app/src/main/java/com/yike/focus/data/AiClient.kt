package com.yike.focus.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** OpenAI 兼容的聊天客户端。只发必要内容，不做本地持久化。 */
object AiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    data class ChatMessage(val role: String, val content: String)

    /** 返回 AI 的回复文本；抛异常时 message 是用户能看懂的中文 */
    suspend fun chat(
        messages: List<ChatMessage>,
        systemPrompt: String? = null,
    ): String = withContext(Dispatchers.IO) {
        if (!AiSettings.configured()) error("还没配置 AI 服务，点右上角设置填一下")
        val arr = JSONArray()
        systemPrompt?.takeIf { it.isNotBlank() }?.let {
            arr.put(JSONObject().put("role", "system").put("content", it))
        }
        messages.forEach { arr.put(JSONObject().put("role", it.role).put("content", it.content)) }
        val body = JSONObject()
            .put("model", AiSettings.model)
            .put("messages", arr)
            .put("stream", false)
        val url = AiSettings.baseUrl.trimEnd('/') + "/chat/completions"
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer " + AiSettings.apiKey)
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        val resp = client.newCall(req).execute().use { it }
        val text = resp.body?.string() ?: ""
        if (!resp.isSuccessful) {
            val msg = runCatching { JSONObject(text).optJSONObject("error").optString("message") }
                .getOrNull()?.takeIf { it.isNotBlank() }
            error(if (msg != null) "AI 返回错误：$msg" else "AI 请求失败（HTTP ${resp.code}）")
        }
        val content = runCatching {
            JSONObject(text).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").optString("content")
        }.getOrNull()
        content?.takeIf { it.isNotBlank() } ?: error("AI 没返回内容")
    }

    /** 测试连接：发一条极短消息，验证 URL/Key/模型可用 */
    suspend fun testConnection(): String = chat(
        messages = listOf(ChatMessage("user", "ping")),
        systemPrompt = "只回复两个字：正常",
    )
}
