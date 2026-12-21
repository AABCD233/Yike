package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp
import org.json.JSONArray
import org.json.JSONObject

/** 本地对话记录（支持多个会话）+ 发送前的模型上下文压缩 */
object AiChat {

    /** 消息带的附件：文本文件或图片，path 是 filesDir 下的绝对路径 */
    data class FileRef(val name: String, val path: String, val kind: String = "text")

    data class Msg(
        val role: String,
        val content: String,
        val files: List<FileRef> = emptyList(),
        /** role = tool 时的工具名、参数、状态和调用 id；用于界面的工具调用卡片 */
        val toolName: String = "",
        val toolArgs: String = "",
        val toolStatus: String = "",
        val toolCallId: String = "",
    )

    /** 一个会话 */
    data class Session(
        val id: String,
        val title: String,
        val updatedAt: Long,
        val messages: List<Msg>,
        /** 已经写入 summary 的消息数量；消息本身仍完整保留在 messages 中 */
        val summarizedMessages: Int = 0,
        val summary: String = "",
    )

    /** 一次请求最多带多少字符的上下文（粗估，约 1 万 token 上下） */
    const val MAX_CONTEXT_CHARS = 24000

    /** 触发压缩的阈值，给系统提示词、工具定义和附件留空间 */
    const val SUMMARY_TRIGGER_CHARS = 18000
    const val RECENT_CONTEXT_CHARS = 12000
    const val SUMMARY_BATCH_CHARS = 10000
    const val MAX_SUMMARY_CHARS = 6000

    private const val KEY_SESSIONS = "ai_sessions"
    private const val KEY_ACTIVE = "ai_active_session"
    private const val KEY_LEGACY = "ai_chat_log"

    /** 会话数据变了就 +1，聊天页据此刷新（比如定时提醒往会话里写了消息） */
    val version = androidx.compose.runtime.mutableIntStateOf(0)

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private fun nextId(): String =
        "s" + System.currentTimeMillis().toString(36) + kotlin.random.Random.nextInt(100, 999)

    private fun readAll(): MutableList<Session> {
        val raw = prefs().getString(KEY_SESSIONS, null)
        if (!raw.isNullOrBlank()) {
            val arr = runCatching { JSONArray(raw) }.getOrNull()
            if (arr != null) {
                val out = mutableListOf<Session>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { nextId() }
                    val messages = mutableListOf<Msg>()
                    o.optJSONArray("messages")?.let { ma ->
                        for (j in 0 until ma.length()) {
                            val m = ma.optJSONObject(j) ?: continue
                            val role = m.optString("role")
                            val content = m.optString("content")
                            if (role.isNotBlank() && (content.isNotBlank() || m.has("files") || m.has("toolName"))) {
                                messages += Msg(
                                    role = role,
                                    content = content,
                                    files = readFiles(m),
                                    toolName = m.optString("toolName"),
                                    toolArgs = m.optString("toolArgs"),
                                    toolStatus = m.optString("toolStatus"),
                                    toolCallId = m.optString("toolCallId"),
                                )
                            }
                        }
                    }
                    out += Session(
                        id = id,
                        title = o.optString("title").ifBlank { "新对话" },
                        updatedAt = o.optLong("updatedAt", 0L),
                        messages = messages,
                        summarizedMessages = o.optInt("summarizedMessages", 0),
                        summary = o.optString("summary"),
                    )
                }
                if (out.isNotEmpty()) return out
            }
        }
        // 老版本只有一段对话记录：搬成一个会话
        val legacyRaw = prefs().getString(KEY_LEGACY, null)
        if (!legacyRaw.isNullOrBlank()) {
            val arr = runCatching { JSONArray(legacyRaw) }.getOrNull()
            if (arr != null && arr.length() > 0) {
                val msgs = mutableListOf<Msg>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val role = o.optString("role")
                    val content = o.optString("content")
                    if (role.isNotBlank() && content.isNotBlank()) msgs += Msg(role, content)
                }
                if (msgs.isNotEmpty()) {
                    val s = Session(
                        id = nextId(),
                        title = autoTitle(msgs),
                        updatedAt = System.currentTimeMillis(),
                        messages = msgs,
                    )
                    writeAll(mutableListOf(s))
                    prefs().edit().putString(KEY_ACTIVE, s.id).remove(KEY_LEGACY).apply()
                    return mutableListOf(s)
                }
            }
        }
        return mutableListOf()
    }

    /** 备份用：会话列表序列化 */
    fun toJson(list: List<Session>): String {
        val arr = JSONArray()
        list.forEach { s ->
            val ma = JSONArray()
            s.messages.forEach { m ->
                val o = JSONObject().put("role", m.role).put("content", m.content)
                if (m.toolName.isNotBlank()) o.put("toolName", m.toolName)
                if (m.toolArgs.isNotBlank()) o.put("toolArgs", m.toolArgs)
                if (m.toolStatus.isNotBlank()) o.put("toolStatus", m.toolStatus)
                if (m.toolCallId.isNotBlank()) o.put("toolCallId", m.toolCallId)
                if (m.files.isNotEmpty()) {
                    val fa = JSONArray()
                    m.files.forEach { f ->
                        fa.put(JSONObject().put("name", f.name).put("path", f.path).put("kind", f.kind))
                    }
                    o.put("files", fa)
                }
                ma.put(o)
            }
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("title", s.title)
                    .put("updatedAt", s.updatedAt)
                    .put("summarizedMessages", s.summarizedMessages)
                    .put("summary", s.summary)
                    .put("messages", ma)
            )
        }
        return arr.toString()
    }

    private fun writeAll(list: List<Session>) {
        prefs().edit().putString(KEY_SESSIONS, toJson(list)).apply()
        version.value++
    }

    /** 备份用：把 JSON 还原成会话 */
    fun fromJson(raw: String?): List<Session> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<Session>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").ifBlank { nextId() }
            val messages = mutableListOf<Msg>()
            o.optJSONArray("messages")?.let { ma ->
                for (j in 0 until ma.length()) {
                    val m = ma.optJSONObject(j) ?: continue
                    val role = m.optString("role")
                    val content = m.optString("content")
                    if (role.isNotBlank() && (content.isNotBlank() || m.has("files") || m.has("toolName"))) {
                        messages += Msg(
                            role = role,
                            content = content,
                            files = readFiles(m),
                            toolName = m.optString("toolName"),
                            toolArgs = m.optString("toolArgs"),
                            toolStatus = m.optString("toolStatus"),
                            toolCallId = m.optString("toolCallId"),
                        )
                    }
                }
            }
            out += Session(
                id = id,
                title = o.optString("title").ifBlank { "新对话" },
                updatedAt = o.optLong("updatedAt", 0L),
                messages = messages,
                summarizedMessages = o.optInt("summarizedMessages", 0),
                summary = o.optString("summary"),
            )
        }
        return out
    }

    /** 导入：id 已存在的跳过，返回新加了几条 */
    fun merge(incoming: List<Session>): Int {
        if (incoming.isEmpty()) return 0
        val cur = readAll()
        val have = cur.map { it.id }.toSet()
        var added = 0
        incoming.forEach { s ->
            if (s.id !in have) {
                cur += s
                added++
            }
        }
        if (added > 0) writeAll(cur)
        return added
    }

    /** 列表用：按最近更新时间倒序 */
    fun sessions(): List<Session> = readAll().sortedByDescending { it.updatedAt }

    fun activeId(): String {
        val list = readAll()
        val stored = prefs().getString(KEY_ACTIVE, null)
        return if (list.any { it.id == stored }) stored!! else list.firstOrNull()?.id ?: ""
    }

    fun setActive(id: String) {
        prefs().edit().putString(KEY_ACTIVE, id).apply()
    }

    fun find(id: String): Session? = readAll().firstOrNull { it.id == id }

    /** 当前会话；没有就新建一个 */
    fun activeOrNew(): Session {
        val id = activeId()
        if (id.isNotBlank()) find(id)?.let { return it }
        return newSession()
    }

    fun newSession(): Session {
        val list = readAll()
        val s = Session(
            id = nextId(),
            title = "新对话",
            updatedAt = System.currentTimeMillis(),
            messages = emptyList(),
        )
        writeAll((list + s).toMutableList())
        setActive(s.id)
        return s
    }

    fun delete(id: String) {
        val list = readAll()
        val left = list.filter { it.id != id }.toMutableList()
        writeAll(left)
        if (activeId() == id || prefs().getString(KEY_ACTIVE, null) == id) {
            left.firstOrNull()?.let { setActive(it.id) }
        }
    }

    fun rename(id: String, title: String) {
        val list = readAll()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return
        list[idx] = list[idx].copy(title = title.ifBlank { "新对话" })
        writeAll(list)
    }

    /** 保存摘要覆盖范围；完整消息仍保留，后续只压缩新增的旧消息。 */
    fun saveSummary(id: String, summary: String, summarizedMessages: Int) {
        val list = readAll()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return
        val old = list[idx]
        list[idx] = old.copy(
            summary = summary.trim().take(MAX_SUMMARY_CHARS),
            summarizedMessages = summarizedMessages.coerceIn(0, old.messages.size),
            updatedAt = System.currentTimeMillis(),
        )
        writeAll(list)
    }

    data class ContextPlan(
        val recent: List<Msg>,
        val toSummarize: List<Msg>,
        val summarizedMessages: Int,
        val hasSummary: Boolean,
    )

    /**
     * 计算请求上下文：摘要覆盖的旧消息不再重复发送，只保留摘要和最近消息。
     * 这里只做纯计算，真正的摘要由当前配置的模型生成。
     */
    fun contextPlan(
        messages: List<Msg>,
        summary: String = "",
        summarizedMessages: Int = 0,
        triggerChars: Int = SUMMARY_TRIGGER_CHARS,
        recentChars: Int = RECENT_CONTEXT_CHARS,
    ): ContextPlan {
        if (messages.isEmpty()) return ContextPlan(emptyList(), emptyList(), 0, false)
        val validCount = summarizedMessages.coerceIn(0, messages.size)
        val hasSummary = summary.isNotBlank() && validCount > 0
        val start = if (hasSummary) validCount else 0
        var total = messages.subList(start, messages.size).sumOf { it.content.length }
        if (total <= triggerChars) {
            return ContextPlan(messages.subList(start, messages.size), emptyList(), start, hasSummary)
        }

        var boundary = start
        while (boundary < messages.size - 1 && total > recentChars) {
            total -= messages[boundary].content.length
            boundary++
        }
        // 尽量从用户消息开始，避免上下文从助手半句话接起。
        while (boundary < messages.size - 1 && messages[boundary].role != "user") {
            total -= messages[boundary].content.length
            boundary++
        }
        return ContextPlan(
            recent = messages.subList(boundary, messages.size),
            toSummarize = messages.subList(start, boundary),
            summarizedMessages = boundary,
            hasSummary = hasSummary,
        )
    }

    /** 给摘要请求使用的文本格式；上限只限制单次摘要请求，不影响本地完整历史。 */
    fun summarySource(previous: String, batch: List<Msg>, maxChars: Int = SUMMARY_BATCH_CHARS): String {
        val prefix = if (previous.isNotBlank()) "已有摘要：\n${previous.trim()}\n\n" else ""
        val batchText = buildString {
            batch.forEach { m ->
                append(if (m.role == "user") "用户：" else "助手：")
                    .append(m.content).append("\n")
            }
        }
        if (prefix.length + batchText.length <= maxChars) return prefix + batchText
        if (prefix.isBlank()) {
            return batchText.take(maxChars) + "\n（本次摘要输入已达到单次上限）"
        }
        val available = (maxChars - prefix.length).coerceAtLeast(0)
        val tail = batchText.takeLast(available)
        return prefix.take(maxChars) + tail + "\n（本次摘要输入已达到单次上限）"
    }

    /** 保存某个会话的消息（同时更新时间和自动标题） */
    fun saveMessages(id: String, messages: List<Msg>) {
        val list = readAll()
        val idx = list.indexOfFirst { it.id == id }
        val now = System.currentTimeMillis()
        if (idx >= 0) {
            val old = list[idx]
            val title = if (old.title.isBlank() || old.title == "新对话") autoTitle(messages) else old.title
            list[idx] = old.copy(messages = messages, updatedAt = now, title = title)
        } else {
            list += Session(id = id, title = autoTitle(messages), updatedAt = now, messages = messages)
        }
        writeAll(list)
    }

    private fun readFiles(o: JSONObject): List<FileRef> {
        val arr = o.optJSONArray("files") ?: return emptyList()
        val out = mutableListOf<FileRef>()
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i) ?: continue
            val path = f.optString("path")
            if (path.isBlank()) continue
            out += FileRef(f.optString("name").ifBlank { "文件" }, path, f.optString("kind").ifBlank { "text" })
        }
        return out
    }

    /** 用第一条用户消息自动起个标题 */
    fun autoTitle(messages: List<Msg>): String {
        val first = messages.firstOrNull { it.role == "user" }?.content?.trim().orEmpty()
        if (first.isEmpty()) return "新对话"
        val oneLine = first.replace('\n', ' ').trim()
        return if (oneLine.length <= 18) oneLine else oneLine.take(18) + "…"
    }

    /** 兼容旧调用的字符裁剪工具；聊天页现在优先使用 contextPlan + 模型摘要。 */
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
