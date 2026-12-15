package com.yike.focus

import com.yike.focus.data.AiChat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiChatTitleTest {

    @Test
    fun `用第一条用户消息当标题`() {
        val msgs = listOf(
            AiChat.Msg("assistant", "你好"),
            AiChat.Msg("user", "帮我规划今天的时间表"),
        )
        assertEquals("帮我规划今天的时间表", AiChat.autoTitle(msgs))
    }

    @Test
    fun `太长的截断加省略号`() {
        val long = "一".repeat(30)
        val t = AiChat.autoTitle(listOf(AiChat.Msg("user", long)))
        assertEquals(19, t.length)
        assertTrue(t.endsWith("…"))
    }

    @Test
    fun `没有用户消息就叫新对话`() {
        assertEquals("新对话", AiChat.autoTitle(emptyList()))
        assertEquals("新对话", AiChat.autoTitle(listOf(AiChat.Msg("assistant", "hi"))))
    }

    @Test
    fun `换行会压成一行`() {
        val t = AiChat.autoTitle(listOf(AiChat.Msg("user", "第一行\n第二行")))
        assertEquals("第一行 第二行", t)
    }
}
