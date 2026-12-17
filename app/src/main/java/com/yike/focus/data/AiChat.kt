package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp
import org.json.JSONArray
import org.json.JSONObject

/** 本地对话记录（支持多个会话）+ 发送前的上下文裁剪 */
object AiChat {

    /** 消息带的附件：文本文件或图片，path 是 filesDir 下的绝对路径 */
    data class FileRef(val name: String, val path: String, val kind: String = "text")

    data class Msg(
        val role: String,
        val content: String,
        val files: List<FileRef> = emptyList(),
    )

    /** 一个会话 */
    data class Session(
        val id: String,
        val title: String,
        val updatedAt: Long,
        val messages: List<Msg>,
    )

    /** 一次请求最多带多少字符的上下文（粗估，约 1 万 token 上下） */
    const val MAX_CONTEXT_CHARS = 24000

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
                            if (role.isNotBlank() && (content.isNotBlank() || m.has("files"))) {
                                messages += Msg(role, content, readFiles(m))
                            }
                        }
                    }
                    out += Session(
                        id = id,
                        title = o.optString("title").ifBlank { "新对话" },
                        updatedAt = o.optLong("updatedAt", 0L),
                        messages = messages,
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
            s.messages.takeLast(200).forEach { m ->
                val o = JSONObject().put("role", m.role).put("content", m.content)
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
                    if (role.isNotBlank() && (content.isNotBlank() || m.has("files"))) {
                        messages += Msg(role, content, readFiles(m))
                    }
                }
            }
            out += Session(
                id = id,
                title = o.optString("title").ifBlank { "新对话" },
                updatedAt = o.optLong("updatedAt", 0L),
                messages = messages,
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
