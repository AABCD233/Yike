package com.yike.focus

import com.yike.focus.data.AiChat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 会话字段序列化的一致性检查（静态比对源码）。
 *
 * AiChat.toJson / fromJson 走 org.json，而 JVM 单测里的 org.json 是 android.jar 的桩
 * （app/build.gradle.kts 没开 unitTests.returnDefaultValues），调用即抛 RuntimeException("Stub!"，
 * 所以没法跑真正的序列化往返。这里改成读源码比对 key：
 * - toJson 写出的 key 必须和 fromJson / readFiles 读的 key 完全一致；
 * - readAll 读的 key 也要和 fromJson 一致（这两段逻辑是手抄的两份，最容易只改一处）；
 * - Session / Msg / FileRef 的每个字段都必须被写进 JSON，避免加字段忘了序列化。
 */
class AiChatSessionSerializationTest {

    private fun source(): String {
        val candidates = listOf(
            File("src/main/java/com/yike/focus/data/AiChat.kt"),
            File("app/src/main/java/com/yike/focus/data/AiChat.kt"),
        )
        val f = candidates.firstOrNull { it.exists() }
            ?: error("找不到 AiChat.kt，工作目录=${File(".").absolutePath}")
        return f.readText()
    }

    /** 取出某个具名函数的完整函数体（含大括号），括号配对时跳过字符串和注释 */
    private fun body(src: String, name: String): String {
        val from = src.indexOf("fun $name(")
        assertTrue("找不到函数 $name", from >= 0)
        val open = src.indexOf('{', from)
        assertTrue("找不到函数 $name 的函数体", open >= 0)
        var depth = 0
        var i = open
        var inString = false
        var inChar = false
        var inLineComment = false
        var inBlockComment = false
        while (i < src.length) {
            val c = src[i]
            val next = if (i + 1 < src.length) src[i + 1] else '\u0000'
            when {
                inLineComment -> if (c == '\n') inLineComment = false
                inBlockComment -> if (c == '*' && next == '/') {
                    inBlockComment = false
                    i++
                }
                inString -> if (c == '\\') i++ else if (c == '"') inString = false
                inChar -> if (c == '\\') i++ else if (c == '\'') inChar = false
                c == '/' && next == '/' -> inLineComment = true
                c == '/' && next == '*' -> {
                    inBlockComment = true
                    i++
                }
                c == '"' -> inString = true
                c == '\'' -> inChar = true
                c == '{' -> depth++
                c == '}' -> {
                    depth--
                    if (depth == 0) return src.substring(open, i + 1)
                }
            }
            i++
        }
        error("函数 $name 的大括号没配平")
    }

    /** `put("key", ...)` 写出的 key */
    private fun writtenKeys(b: String): Set<String> =
        Regex("put\\(\\s*\"(\\w+)\"")
            .findAll(b)
            .map { it.groupValues[1] }
            .toSet()

    /** `optString("key")` / `has("key")` 等读出来的 key */
    private fun readKeys(b: String): Set<String> =
        Regex("(?:optString|optLong|optInt|optBoolean|optDouble|optJSONArray|optJSONObject|getString|getLong|getInt|has)\\(\\s*\"(\\w+)\"")
            .findAll(b)
            .map { it.groupValues[1] }
            .toSet()

    /** 数据类的字段名 */
    private fun fields(src: String, dataClass: String): Set<String> {
        val from = src.indexOf("data class $dataClass(")
        assertTrue("找不到 data class $dataClass", from >= 0)
        val open = src.indexOf('(', from)
        var depth = 0
        var i = open
        var end = -1
        while (i < src.length) {
            when (src[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) {
                        end = i
                        break
                    }
                }
            }
            i++
        }
        assertTrue("data class $dataClass 的括号没配平", end > open)
        return src.substring(open + 1, end)
            .split(',')
            .mapNotNull { Regex("val\\s+(\\w+)\\s*:").find(it)?.groupValues?.get(1) }
            .toSet()
    }

    @Test
    fun `toJson 写出的字段和 fromJson 读的字段完全一致`() {
        val src = source()
        val written = writtenKeys(body(src, "toJson"))
        val read = readKeys(body(src, "fromJson")) + readKeys(body(src, "readFiles"))
        assertTrue("toJson 至少要有 id/title/updatedAt/messages", written.containsAll(listOf("id", "title", "updatedAt", "messages")))
        assertEquals("toJson 写的 key 和 fromJson 读的 key 对不上", written, read)
    }

    @Test
    fun `readAll 和 fromJson 读的字段一致`() {
        val src = source()
        assertEquals(
            "readAll 和 fromJson 是两份手抄的读取逻辑，读的字段必须一样",
            readKeys(body(src, "fromJson")),
            readKeys(body(src, "readAll")),
        )
    }

    @Test
    fun `摘要字段会被写进 JSON 也会被读回来`() {
        val src = source()
        val written = writtenKeys(body(src, "toJson"))
        val readFromJson = readKeys(body(src, "fromJson")) + readKeys(body(src, "readFiles"))
        val readFromAll = readKeys(body(src, "readAll")) + readKeys(body(src, "readFiles"))
        assertTrue("toJson 没写 summary", "summary" in written)
        assertTrue("toJson 没写 summarizedMessages", "summarizedMessages" in written)
        assertTrue("fromJson 没读 summary", "summary" in readFromJson)
        assertTrue("fromJson 没读 summarizedMessages", "summarizedMessages" in readFromJson)
        assertTrue("readAll 没读 summary", "summary" in readFromAll)
        assertTrue("readAll 没读 summarizedMessages", "summarizedMessages" in readFromAll)
    }

    @Test
    fun `Session 和 Msg 的每个字段都被写进 JSON`() {
        val src = source()
        val written = writtenKeys(body(src, "toJson"))
        val sessionFields = fields(src, "Session")
        assertTrue("没找到 Session 的摘要字段", sessionFields.containsAll(listOf("summary", "summarizedMessages")))
        assertTrue("Session 有字段没写进 JSON：${sessionFields - written}", written.containsAll(sessionFields))
        val msgFields = fields(src, "Msg")
        assertTrue("Msg 有字段没写进 JSON：${msgFields - written}", written.containsAll(msgFields))
        val fileFields = fields(src, "FileRef")
        assertTrue("FileRef 有字段没写进 JSON：${fileFields - written}", written.containsAll(fileFields))
    }

    @Test
    fun `fromJson 遇到空值和坏格式返回空列表`() {
        assertTrue(AiChat.fromJson(null).isEmpty())
        assertTrue(AiChat.fromJson("").isEmpty())
        assertTrue(AiChat.fromJson("   ").isEmpty())
        // 下面这些都靠 fromJson 里的 runCatching && optJSONObject ?: continue 兜住
        assertTrue(AiChat.fromJson("不是 json").isEmpty())
        assertTrue(AiChat.fromJson("{}").isEmpty())
        assertTrue(AiChat.fromJson("[1,2,3]").isEmpty())
    }
}
