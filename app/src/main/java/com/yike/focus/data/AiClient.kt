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
        // 必须在 use 里把 body 读完：resp 已经被 use 关闭后再 body.string() 会抛 "closed"
        val (code, text) = try {
            client.newCall(req).execute().use { resp ->
                resp.code to (resp.body?.string() ?: "")
            }
        } catch (e: java.net.UnknownHostException) {
            error("连不上服务器，检查 Base URL 是否写错、手机网络是否正常")
        } catch (e: java.net.SocketTimeoutException) {
            error("请求超时，检查网络或换一个服务商/模型")
        } catch (e: javax.net.ssl.SSLException) {
            error("HTTPS 握手失败，检查 Base URL 的 http(s) 和端口")
        } catch (e: java.io.IOException) {
            error("网络请求失败：${e.message ?: e.javaClass.simpleName}")
        }
        if (code !in 200..299) {
            val msg = runCatching { JSONObject(text).optJSONObject("error").optString("message") }
                .getOrNull()?.takeIf { it.isNotBlank() }
            error(if (msg != null) "AI 返回错误：$msg" else "AI 请求失败（HTTP $code）")
        }
        val content = runCatching {
            JSONObject(text).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").optString("content")
        }.getOrNull()
        content?.takeIf { it.isNotBlank() } ?: error("AI 没返回内容")
    }

    /** 拉取模型列表（OpenAI 兼容的 GET /models），点选替代手打 */
    suspend fun listModels(): List<String> = withContext(Dispatchers.IO) {
        if (AiSettings.baseUrl.isBlank() || AiSettings.apiKey.isBlank()) {
            error("先填 Base URL 和 API Key，再点获取模型")
        }
        val req = Request.Builder()
            .url(AiSettings.baseUrl.trimEnd('/') + "/models")
            .addHeader("Authorization", "Bearer " + AiSettings.apiKey)
            .get()
            .build()
        val text = try {
            client.newCall(req).execute().use { it.body?.string() ?: "" }
        } catch (e: java.net.UnknownHostException) {
            error("连不上服务器，检查 Base URL 是否写错、手机网络是否正常")
        } catch (e: java.net.SocketTimeoutException) {
            error("请求超时，检查网络或换一个服务商")
        } catch (e: java.io.IOException) {
            error("网络请求失败：${e.message ?: e.javaClass.simpleName}")
        }
        val arr = runCatching { JSONObject(text).optJSONArray("data") }.getOrNull()
            ?: runCatching { JSONObject(text).optJSONArray("models") }.getOrNull()
            ?: error("这个服务没有返回模型列表，手动填模型名吧")
        val ids = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").ifBlank { o.optString("name") }
            if (id.isNotBlank()) ids += id
        }
        if (ids.isEmpty()) error("返回的模型列表是空的，手动填模型名吧")
        ids.sorted()
    }

    /** 测试连接：发一条极短消息，验证 URL/Key/模型可用 */
    suspend fun testConnection(): String = chat(
        messages = listOf(ChatMessage("user", "ping")),
        systemPrompt = "只回复两个字：正常",
    )
}
