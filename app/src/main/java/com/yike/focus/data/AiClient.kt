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

/** AI 聊天客户端：OpenAI 兼容格式 / Anthropic Claude 格式。只发必要内容，不做本地持久化。 */
object AiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    /** 一轮对话。role = user / assistant / tool；带 tools 的是助手发起的工具调用 */
    data class ChatMessage(
        val role: String,
        val content: String,
        /** role = tool 时对应的调用 id */
        val toolCallId: String? = null,
        /** role = assistant 时，本轮要求调用的工具 */
        val toolCalls: List<ToolCall>? = null,
        /** 图片（data:image/jpeg;base64,... 形式），只有支持视觉的模型能看 */
        val images: List<String> = emptyList(),
    )

    data class ToolCall(val id: String, val name: String, val args: JSONObject)

    data class ChatReply(val text: String, val toolCalls: List<ToolCall> = emptyList())

    private fun isAnthropic() = AiSettings.protocol == AiSettings.PROTOCOL_ANTHROPIC
    private fun isResponses() = AiSettings.protocol == AiSettings.PROTOCOL_RESPONSES

    /** 流式里正在拼的函数调用 */
    private class FnCall(var callId: String, var name: String) {
        val args = StringBuilder()
    }

    /** 流式回调：只转发正文和工具调用，不转发思考/推理内容 */
    class StreamCallbacks(
        val onText: suspend (String) -> Unit = {},
        val onToolCall: suspend (id: String, name: String, args: String, done: Boolean) -> Unit = { _, _, _, _ -> },
    )

    private data class StreamOutcome(val code: Int, val reply: ChatReply, val err: String)

    /** 返回 AI 的回复文本；抛异常时 message 是用户能看懂的中文 */
    suspend fun chat(
        messages: List<ChatMessage>,
        systemPrompt: String? = null,
    ): String = chatWithTools(messages, systemPrompt, emptyList()).text

    /**
     * 带工具的请求：返回文本 + 本轮要调用的工具。
     * 模型/服务商不支持工具时（常见是 400/404/422）会自动去掉 tools 再请求一次。
     */
    suspend fun chatWithTools(
        messages: List<ChatMessage>,
        systemPrompt: String? = null,
        tools: List<AiTools.Spec> = emptyList(),
        stream: StreamCallbacks? = null,
    ): ChatReply = withContext(Dispatchers.IO) {
        if (!AiSettings.configured()) error("还没配置 AI 服务，点右上角设置填一下")
        val base = AiSettings.baseUrl.trimEnd('/')
        val depth = AiSettings.thinkingDepth

        // Responses 接口（Codex 风格）是另一套报文格式，而且只能流式
        if (isResponses()) return@withContext responsesChat(base, messages, systemPrompt, depth, tools, stream)
        if (stream != null) return@withContext streamChat(base, messages, systemPrompt, depth, tools, stream)

        fun build(useTools: Boolean): Request =
            if (isAnthropic()) buildAnthropic(base, messages, systemPrompt, depth, if (useTools) tools else emptyList())
            else buildOpenAi(base, messages, systemPrompt, depth, if (useTools) tools else emptyList())

        var (code, text) = execute(build(tools.isNotEmpty()))
        if (code !in 200..299 && tools.isNotEmpty()) {
            val (c2, t2) = execute(build(false))
            if (c2 in 200..299) { code = c2; text = t2 }
        }
        if (code !in 200..299) {
            val msg = runCatching { JSONObject(text).optJSONObject("error").optString("message") }
                .getOrNull()?.takeIf { it.isNotBlank() }
            error(if (msg != null) "AI 返回错误：${shorten(msg)}" else "AI 请求失败（HTTP $code）")
        }
        val reply = if (isAnthropic()) parseAnthropic(text) else parseOpenAi(text)
        if (reply.text.isBlank() && reply.toolCalls.isEmpty()) error("AI 没返回内容")
        reply
    }

    /** ChatGPT/Claude 兼容协议的流式工具调用；Responses 协议走自己的流式实现 */
    private suspend fun streamChat(
        base: String,
        messages: List<ChatMessage>,
        systemPrompt: String?,
        depth: Int,
        tools: List<AiTools.Spec>,
        cb: StreamCallbacks,
    ): ChatReply {
        val anthropic = isAnthropic()
        fun build(useTools: Boolean, streamFlag: Boolean): Request =
            if (anthropic) {
                buildAnthropic(base, messages, systemPrompt, depth, if (useTools) tools else emptyList(), streamFlag)
            } else {
                buildOpenAi(base, messages, systemPrompt, depth, if (useTools) tools else emptyList(), streamFlag)
            }

        val first = if (anthropic) streamAnthropic(build(true, true), cb) else streamOpenAi(build(true, true), cb)
        if (first.code in 200..299) {
            if (first.reply.text.isBlank() && first.reply.toolCalls.isEmpty()) {
                val msg = runCatching { JSONObject(first.err).optJSONObject("error")?.optString("message") }
                    .getOrNull()?.takeIf { it.isNotBlank() }
                error(if (msg != null) "AI 返回错误：${shorten(msg)}" else "AI 没返回内容")
            }
            return first.reply
        }
        if (tools.isNotEmpty()) {
            // 服务商不支持流式工具时，退回原来的非流式 + 无工具重试
            val (c2, t2) = execute(build(false, false))
            if (c2 in 200..299) {
                val reply = if (anthropic) parseAnthropic(t2) else parseOpenAi(t2)
                if (reply.text.isBlank() && reply.toolCalls.isEmpty()) error("AI 没返回内容")
                return reply
            }
        }
        val msg = runCatching { JSONObject(first.err).optJSONObject("error")?.optString("message") }
            .getOrNull()?.takeIf { it.isNotBlank() }
        error(if (msg != null) "AI 返回错误：${shorten(msg)}" else "AI 请求失败（HTTP ${first.code}）")
    }

    private fun buildOpenAi(
        base: String,
        messages: List<ChatMessage>,
        systemPrompt: String?,
        depth: Int,
        tools: List<AiTools.Spec>,
        stream: Boolean = false,
    ): Request {
        val arr = JSONArray()
        systemPrompt?.takeIf { it.isNotBlank() }?.let {
            arr.put(JSONObject().put("role", "system").put("content", it))
        }
        messages.forEach { m ->
            val o = JSONObject().put("role", m.role)
            when {
                m.role == "tool" -> {
                    o.put("tool_call_id", m.toolCallId ?: "")
                    o.put("content", m.content)
                }
                m.toolCalls != null -> {
                    if (m.content.isBlank()) o.put("content", JSONObject.NULL) else o.put("content", m.content)
                    val calls = JSONArray()
                    m.toolCalls.forEach { c ->
                        calls.put(
                            JSONObject()
                                .put("id", c.id)
                                .put("type", "function")
                                .put(
                                    "function",
                                    JSONObject().put("name", c.name).put("arguments", c.args.toString())
                                )
                        )
                    }
                    o.put("tool_calls", calls)
                }
                m.images.isNotEmpty() -> {
                    val parts = JSONArray()
                    if (m.content.isNotBlank()) parts.put(JSONObject().put("type", "text").put("text", m.content))
                    m.images.forEach { url ->
                        parts.put(
                            JSONObject().put("type", "image_url")
                                .put("image_url", JSONObject().put("url", url))
                        )
                    }
                    o.put("content", parts)
                }
                else -> o.put("content", m.content)
            }
            arr.put(o)
        }
        val body = JSONObject().put("model", AiSettings.model).put("messages", arr).put("stream", stream)
        if (depth > 0) body.put("reasoning_effort", listOf("low", "medium", "high")[depth - 1])
        if (tools.isNotEmpty()) {
            val ta = JSONArray()
            tools.forEach { s ->
                ta.put(
                    JSONObject().put("type", "function").put(
                        "function",
                        JSONObject()
                            .put("name", s.name)
                            .put("description", s.description)
                            .put("parameters", s.parameters)
                    )
                )
            }
            body.put("tools", ta)
            body.put("tool_choice", "auto")
        }
        return Request.Builder()
            .url(base + "/chat/completions")
            .addHeader("Authorization", "Bearer " + AiSettings.apiKey)
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
    }

    private fun buildAnthropic(
        base: String,
        messages: List<ChatMessage>,
        systemPrompt: String?,
        depth: Int,
        tools: List<AiTools.Spec>,
        stream: Boolean = false,
    ): Request {
        val arr = JSONArray()
        var i = 0
        while (i < messages.size) {
            val m = messages[i]
            when {
                m.role == "tool" -> {
                    // 连续的工具结果并成一条 user 消息（Claude 要求 user/assistant 交替）
                    val blocks = JSONArray()
                    while (i < messages.size && messages[i].role == "tool") {
                        val t = messages[i]
                        blocks.put(
                            JSONObject()
                                .put("type", "tool_result")
                                .put("tool_use_id", t.toolCallId ?: "")
                                .put("content", t.content)
                        )
                        i++
                    }
                    arr.put(JSONObject().put("role", "user").put("content", blocks))
                    continue
                }
                m.toolCalls != null -> {
                    val blocks = JSONArray()
                    if (m.content.isNotBlank()) {
                        blocks.put(JSONObject().put("type", "text").put("text", m.content))
                    }
                    m.toolCalls.forEach { c ->
                        blocks.put(
                            JSONObject()
                                .put("type", "tool_use")
                                .put("id", c.id)
                                .put("name", c.name)
                                .put("input", c.args)
                        )
                    }
                    arr.put(JSONObject().put("role", "assistant").put("content", blocks))
                }
                m.images.isNotEmpty() -> {
                    val blocks = JSONArray()
                    m.images.forEach { url ->
                        val comma = url.indexOf(',')
                        val meta = if (comma > 0) url.substring(0, comma) else "data:image/jpeg;base64"
                        val media = meta.substringAfter("data:").substringBefore(";").ifBlank { "image/jpeg" }
                        val data = if (comma > 0) url.substring(comma + 1) else url
                        blocks.put(
                            JSONObject().put("type", "image").put(
                                "source",
                                JSONObject().put("type", "base64").put("media_type", media).put("data", data)
                            )
                        )
                    }
                    if (m.content.isNotBlank()) blocks.put(JSONObject().put("type", "text").put("text", m.content))
                    arr.put(JSONObject().put("role", m.role).put("content", blocks))
                }
                else -> arr.put(JSONObject().put("role", m.role).put("content", m.content))
            }
            i++
        }
        val body = JSONObject().put("model", AiSettings.model).put("messages", arr)
        systemPrompt?.takeIf { it.isNotBlank() }?.let { body.put("system", it) }
        if (tools.isNotEmpty()) {
            val ta = JSONArray()
            tools.forEach { s ->
                ta.put(
                    JSONObject()
                        .put("name", s.name)
                        .put("description", s.description)
                        .put("input_schema", s.parameters)
                )
            }
            body.put("tools", ta)
        }
        // Claude 开思考时不能同时用工具（thinking 块要原样回传，容易踩坑），有工具就关掉思考
        val budget = if (tools.isEmpty()) when (depth) { 1 -> 1024; 2 -> 4096; 3 -> 8192; else -> 0 } else 0
        if (budget > 0) {
            body.put("max_tokens", budget + 2048)
            body.put("thinking", JSONObject().put("type", "enabled").put("budget_tokens", budget))
        } else {
            body.put("max_tokens", 2048)
        }
        if (stream) body.put("stream", true)
        return Request.Builder()
            .url(base + "/messages")
            .addHeader("x-api-key", AiSettings.apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
    }

    /** OpenAI 返回 choices[0].message（content + tool_calls） */
    private fun parseOpenAi(text: String): ChatReply = runCatching {
        val msg = JSONObject(text).getJSONArray("choices").getJSONObject(0).getJSONObject("message")
        val content = if (msg.isNull("content")) "" else msg.optString("content")
        val calls = mutableListOf<ToolCall>()
        msg.optJSONArray("tool_calls")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val fn = o.optJSONObject("function") ?: continue
                val name = fn.optString("name")
                if (name.isBlank()) continue
                val args = runCatching { JSONObject(fn.optString("arguments")) }.getOrNull() ?: JSONObject()
                calls += ToolCall(o.optString("id").ifBlank { "call_$i" }, name, args)
            }
        }
        ChatReply(content, calls)
    }.getOrNull() ?: ChatReply("")

    /** Anthropic 返回 {"content":[{"type":"text"…},{"type":"tool_use"…}]} */
    private fun parseAnthropic(text: String): ChatReply = runCatching {
        val arr = JSONObject(text).getJSONArray("content")
        val sb = StringBuilder()
        val calls = mutableListOf<ToolCall>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            when (o.optString("type")) {
                "text" -> sb.append(o.optString("text"))
                "tool_use" -> {
                    val name = o.optString("name")
                    if (name.isNotBlank()) {
                        calls += ToolCall(
                            o.optString("id").ifBlank { "toolu_$i" },
                            name,
                            o.optJSONObject("input") ?: JSONObject(),
                        )
                    }
                }
            }
        }
        ChatReply(sb.toString(), calls)
    }.getOrNull() ?: ChatReply("")

    // ---------- OpenAI / Anthropic 流式工具调用 ----------

    private suspend fun streamOpenAi(req: Request, cb: StreamCallbacks): StreamOutcome {
        try {
            client.newCall(req).execute().use { resp ->
                val code = resp.code
                val src = resp.body?.source() ?: return StreamOutcome(code, ChatReply(""), "")
                if (code !in 200..299) {
                    val t = runCatching { src.readUtf8() }.getOrNull().orEmpty()
                    return StreamOutcome(code, ChatReply(""), t)
                }
                val text = StringBuilder()
                val calls = LinkedHashMap<Int, FnCall>()
                var err = ""
                while (true) {
                    val line = src.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isEmpty() || payload == "[DONE]") continue
                    val d = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                    if (d.has("error")) { err = payload; continue }
                    val choices = d.optJSONArray("choices") ?: continue
                    for (ci in 0 until choices.length()) {
                        val ch = choices.optJSONObject(ci) ?: continue
                        val delta = ch.optJSONObject("delta") ?: continue
                        val td = if (delta.isNull("content")) "" else delta.optString("content")
                        if (td.isNotEmpty()) {
                            text.append(td)
                            cb.onText(td)
                        }
                        val tcs = delta.optJSONArray("tool_calls") ?: continue
                        for (ti in 0 until tcs.length()) {
                            val tc = tcs.optJSONObject(ti) ?: continue
                            val idx = tc.optInt("index", ti)
                            val fc = calls.getOrPut(idx) { FnCall("", "") }
                            var changed = false
                            val id = tc.optString("id")
                            if (id.isNotBlank() && fc.callId != id) {
                                fc.callId = id
                                changed = true
                            }
                            val fn = tc.optJSONObject("function")
                            if (fn != null) {
                                val nm = fn.optString("name")
                                if (nm.isNotBlank() && fc.name != nm) {
                                    fc.name = nm
                                    changed = true
                                }
                                val a = fn.optString("arguments")
                                if (a.isNotEmpty()) {
                                    fc.args.append(a)
                                    changed = true
                                }
                            }
                            if (changed && fc.name.isNotBlank()) {
                                cb.onToolCall(fc.callId.ifBlank { "call_$idx" }, fc.name, fc.args.toString(), false)
                            }
                        }
                    }
                }
                val toolCalls = mutableListOf<ToolCall>()
                for ((idx, fc) in calls.entries.sortedBy { it.key }) {
                    if (fc.name.isBlank()) continue
                    val args = runCatching { JSONObject(fc.args.toString()) }.getOrNull() ?: JSONObject()
                    toolCalls += ToolCall(fc.callId.ifBlank { "call_$idx" }, fc.name, args)
                }
                for ((idx, fc) in calls.entries.sortedBy { it.key }) {
                    if (fc.name.isNotBlank()) {
                        cb.onToolCall(fc.callId.ifBlank { "call_$idx" }, fc.name, fc.args.toString(), true)
                    }
                }
                return StreamOutcome(code, ChatReply(text.toString(), toolCalls), err)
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
    }

    private suspend fun streamAnthropic(req: Request, cb: StreamCallbacks): StreamOutcome {
        try {
            client.newCall(req).execute().use { resp ->
                val code = resp.code
                val src = resp.body?.source() ?: return StreamOutcome(code, ChatReply(""), "")
                if (code !in 200..299) {
                    val t = runCatching { src.readUtf8() }.getOrNull().orEmpty()
                    return StreamOutcome(code, ChatReply(""), t)
                }
                val text = StringBuilder()
                val calls = LinkedHashMap<Int, FnCall>()
                var err = ""
                while (true) {
                    val line = src.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isEmpty() || payload == "[DONE]") continue
                    val d = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                    when (d.optString("type")) {
                        "error" -> err = payload
                        "content_block_start" -> {
                            val idx = d.optInt("index", 0)
                            val block = d.optJSONObject("content_block") ?: continue
                            when (block.optString("type")) {
                                "text" -> {
                                    val s = block.optString("text")
                                    if (s.isNotEmpty()) {
                                        text.append(s)
                                        cb.onText(s)
                                    }
                                }
                                "tool_use" -> {
                                    val id = block.optString("id").ifBlank { "toolu_$idx" }
                                    val name = block.optString("name")
                                    val fc = FnCall(id, name)
                                    calls[idx] = fc
                                    if (name.isNotBlank()) cb.onToolCall(id, name, "", false)
                                }
                            }
                        }
                        "content_block_delta" -> {
                            val idx = d.optInt("index", 0)
                            val delta = d.optJSONObject("delta") ?: continue
                            when (delta.optString("type")) {
                                "text_delta" -> {
                                    val s = delta.optString("text")
                                    if (s.isNotEmpty()) {
                                        text.append(s)
                                        cb.onText(s)
                                    }
                                }
                                "input_json_delta" -> {
                                    val fc = calls[idx] ?: continue
                                    val partial = delta.optString("partial_json")
                                    if (partial.isNotEmpty()) {
                                        fc.args.append(partial)
                                        if (fc.name.isNotBlank()) {
                                            cb.onToolCall(fc.callId, fc.name, fc.args.toString(), false)
                                        }
                                    }
                                }
                            }
                        }
                        "content_block_stop" -> {
                            val idx = d.optInt("index", 0)
                            val fc = calls[idx] ?: continue
                            if (fc.name.isNotBlank()) cb.onToolCall(fc.callId, fc.name, fc.args.toString(), true)
                        }
                    }
                }
                val toolCalls = mutableListOf<ToolCall>()
                for (fc in calls.toSortedMap().values) {
                    if (fc.name.isBlank()) continue
                    val args = runCatching { JSONObject(fc.args.toString()) }.getOrNull() ?: JSONObject()
                    toolCalls += ToolCall(fc.callId, fc.name, args)
                }
                for (fc in calls.toSortedMap().values) {
                    if (fc.name.isNotBlank()) cb.onToolCall(fc.callId, fc.name, fc.args.toString(), true)
                }
                return StreamOutcome(code, ChatReply(text.toString(), toolCalls), err)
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
    }

    // ---------- Responses 接口（openminds / Codex 风格，只支持 stream） ----------

    private suspend fun responsesChat(
        base: String,
        messages: List<ChatMessage>,
        systemPrompt: String?,
        depth: Int,
        tools: List<AiTools.Spec>,
        cb: StreamCallbacks? = null,
    ): ChatReply {
        fun build(useTools: Boolean): Request {
            val input = JSONArray()
            messages.forEach { m ->
                when {
                    m.role == "tool" -> input.put(
                        JSONObject()
                            .put("type", "function_call_output")
                            .put("call_id", m.toolCallId ?: "")
                            .put("output", m.content)
                    )
                    m.toolCalls != null -> {
                        if (m.content.isNotBlank()) {
                            input.put(JSONObject().put("role", "assistant").put("content", m.content))
                        }
                        m.toolCalls.forEach { c ->
                            input.put(
                                JSONObject()
                                    .put("type", "function_call")
                                    .put("call_id", c.id)
                                    .put("name", c.name)
                                    .put("arguments", c.args.toString())
                            )
                        }
                    }
                    m.images.isNotEmpty() -> {
                        val parts = JSONArray()
                        if (m.content.isNotBlank()) {
                            parts.put(JSONObject().put("type", "input_text").put("text", m.content))
                        }
                        m.images.forEach { url ->
                            parts.put(JSONObject().put("type", "input_image").put("image_url", url))
                        }
                        input.put(JSONObject().put("role", "user").put("content", parts))
                    }
                    else -> input.put(JSONObject().put("role", m.role).put("content", m.content))
                }
            }
            val body = JSONObject()
                .put("model", AiSettings.model)
                .put("input", input)
                .put("stream", true)
            systemPrompt?.takeIf { it.isNotBlank() }?.let { body.put("instructions", it) }
            if (depth > 0) {
                body.put("reasoning", JSONObject().put("effort", listOf("low", "medium", "high")[depth - 1]))
            }
            if (useTools && tools.isNotEmpty()) {
                val ta = JSONArray()
                tools.forEach { sp ->
                    ta.put(
                        JSONObject()
                            .put("type", "function")
                            .put("name", sp.name)
                            .put("description", sp.description)
                            .put("parameters", sp.parameters)
                    )
                }
                body.put("tools", ta)
                body.put("tool_choice", "auto")
            }
            return Request.Builder()
                .url(base + "/responses")
                .addHeader("Authorization", "Bearer " + AiSettings.apiKey)
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "text/event-stream")
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()
        }

        var (code, reply, err) = streamResponses(build(tools.isNotEmpty()), cb)
        if (code !in 200..299 && tools.isNotEmpty()) {
            val second = streamResponses(build(false), cb)
            if (second.first in 200..299) {
                code = second.first
                reply = second.second
                err = second.third
            }
        }
        if (code !in 200..299) {
            val msg = runCatching {
                JSONObject(err).optJSONObject("error")?.optString("message")
            }.getOrNull()?.takeIf { it.isNotBlank() }
            error(if (msg != null) "AI 返回错误：${shorten(msg)}" else "AI 请求失败（HTTP $code）")
        }
        if (reply.text.isBlank() && reply.toolCalls.isEmpty()) error("AI 没返回内容")
        return reply
    }

    /** 读 Responses 的 SSE 流，拼出文本和函数调用 */
    private suspend fun streamResponses(req: Request, cb: StreamCallbacks? = null): Triple<Int, ChatReply, String> {
        val call = client.newCall(req)
        try {
            call.execute().use { resp ->
                val code = resp.code
                val src = resp.body?.source() ?: return Triple(code, ChatReply(""), "")
                if (code !in 200..299) {
                    val t = runCatching { src.readUtf8() }.getOrNull().orEmpty()
                    return Triple(code, ChatReply(""), t)
                }
                val text = StringBuilder()
                val calls = LinkedHashMap<String, FnCall>()
                var failText = ""
                while (true) {
                    val line = src.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isEmpty() || payload == "[DONE]") continue
                    val d = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                    when (d.optString("type")) {
                        "response.output_text.delta" -> {
                            val delta = d.optString("delta")
                            if (delta.isNotEmpty()) {
                                text.append(delta)
                                cb?.onText?.invoke(delta)
                            }
                        }
                        "response.output_item.added" -> {
                            val item = d.optJSONObject("item") ?: JSONObject()
                            if (item.optString("type") == "function_call") {
                                val callId = item.optString("call_id").ifBlank { item.optString("id") }
                                    .ifBlank { "call_${calls.size}" }
                                val key = item.optString("id").ifBlank { callId }
                                val name = item.optString("name")
                                calls[key] = FnCall(callId, name)
                                if (name.isNotBlank()) cb?.onToolCall?.invoke(callId, name, "", false)
                            }
                        }
                        "response.function_call_arguments.delta" -> {
                            val fc = calls[d.optString("item_id")] ?: continue
                            val delta = d.optString("delta")
                            if (delta.isNotEmpty()) {
                                fc.args.append(delta)
                                if (fc.name.isNotBlank()) {
                                    cb?.onToolCall?.invoke(fc.callId, fc.name, fc.args.toString(), false)
                                }
                            }
                        }
                        "response.function_call_arguments.done" -> {
                            val fc = calls[d.optString("item_id")]
                            if (fc != null) {
                                fc.args.setLength(0)
                                fc.args.append(d.optString("arguments"))
                                if (fc.name.isNotBlank()) {
                                    cb?.onToolCall?.invoke(fc.callId, fc.name, fc.args.toString(), false)
                                }
                            }
                        }
                        "error", "response.failed" -> failText = payload
                    }
                }
                val toolCalls = calls.values.mapNotNull { fc ->
                    if (fc.name.isBlank()) return@mapNotNull null
                    val args = runCatching { JSONObject(fc.args.toString()) }.getOrNull() ?: JSONObject()
                    ToolCall(fc.callId.ifBlank { "call" }, fc.name, args)
                }
                for (fc in calls.values) {
                    if (fc.name.isNotBlank()) {
                        cb?.onToolCall?.invoke(fc.callId.ifBlank { "call" }, fc.name, fc.args.toString(), true)
                    }
                }
                return Triple(code, ChatReply(text.toString(), toolCalls), failText)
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
    }

    private fun execute(req: Request): Pair<Int, String> = try {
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

    /** 拉取模型列表（GET /models），点选替代手打 */
    suspend fun listModels(): List<String> = withContext(Dispatchers.IO) {
        if (AiSettings.baseUrl.isBlank() || AiSettings.apiKey.isBlank()) {
            error("先填 Base URL 和 API Key，再点获取模型")
        }
        val b = Request.Builder().url(AiSettings.baseUrl.trimEnd('/') + "/models")
        val req = if (isAnthropic()) {
            b.addHeader("x-api-key", AiSettings.apiKey)
                .addHeader("anthropic-version", "2023-06-01")
                .get().build()
        } else {
            b.addHeader("Authorization", "Bearer " + AiSettings.apiKey).get().build()
        }
        val (code, text) = execute(req)
        if (code !in 200..299) {
            val msg = runCatching { JSONObject(text).optJSONObject("error").optString("message") }
                .getOrNull()?.takeIf { it.isNotBlank() }
            error(if (msg != null) "获取模型失败：${shorten(msg)}" else "获取模型失败（HTTP $code）")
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

    /** 服务商的报错常常是一大坨 JSON，界面上只显示前 160 字 */
    fun shorten(s: String, max: Int = 160): String =
        if (s.length <= max) s else s.take(max) + "…"
}
