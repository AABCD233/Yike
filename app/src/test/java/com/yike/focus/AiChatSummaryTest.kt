package com.yike.focus

import com.yike.focus.data.AiChat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 会话摘要字段（summary / summarizedMessages）的纯数据行为，以及上下文压缩用到的预算常量。
 * 说明：AiChat.toJson / fromJson 依赖 org.json，在 JVM 单测里 org.json 是 android.jar 的桩，
 * 调用会抛 RuntimeException("Stub!")，所以这里不跑真实的序列化往返。
 */
class AiChatSummaryTest {

    private fun msg(role: String, text: String) = AiChat.Msg(role, text)

    @Test
    fun `新建会话的摘要字段默认是空的`() {
        val s = AiChat.Session(
            id = "s1", title = "新对话", updatedAt = 100L,
            messages = listOf(msg("user", "你好")),
        )
        assertEquals("", s.summary)
        assertEquals(0, s.summarizedMessages)
    }

    @Test
    fun `追加消息的 copy 会保留已有摘要`() {
        val s = AiChat.Session(
            id = "s1", title = "聊过了", updatedAt = 100L,
            messages = listOf(msg("user", "你好")),
            summarizedMessages = 3,
            summary = "之前聊了今天的时间安排",
        )
        val next = s.copy(messages = s.messages + msg("assistant", "好的"))
        assertEquals(3, next.summarizedMessages)
        assertEquals("之前聊了今天的时间安排", next.summary)
        assertEquals(2, next.messages.size)
    }

    @Test
    fun `摘要阈值落在上下文预算里`() {
        // 触发摘要的阈值必须比一次请求的上限小，否则永远压不下去
        assertTrue(AiChat.SUMMARY_TRIGGER_CHARS < AiChat.MAX_CONTEXT_CHARS)
        // 最近保留的窗口必须比触发阈值小，否则一次压缩腾不出空间
        assertTrue(AiChat.RECENT_CONTEXT_CHARS < AiChat.SUMMARY_TRIGGER_CHARS)
        // 一次送去压缩的批次不能超过触发阈值
        assertTrue(AiChat.SUMMARY_BATCH_CHARS in 1..AiChat.SUMMARY_TRIGGER_CHARS)
        // 压缩后的摘要必须比喂进去的批次短，不然越压越长
        assertTrue(AiChat.MAX_SUMMARY_CHARS in 1..AiChat.SUMMARY_BATCH_CHARS)
    }
}
