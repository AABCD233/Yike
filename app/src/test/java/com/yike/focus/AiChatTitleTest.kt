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

    @Test
    fun `正好 18 个字不截断`() {
        val s = "一二三四五六七八九十一二三四五六七八"
        assertEquals(18, s.length)
        assertEquals(s, AiChat.autoTitle(listOf(AiChat.Msg("user", s))))
    }

    @Test
    fun `19 个字截成 18 个字加省略号`() {
        val s = "一二三四五六七八九十一二三四五六七八九"
        assertEquals(19, s.length)
        assertEquals("一二三四五六七八九十一二三四五六七八…", AiChat.autoTitle(listOf(AiChat.Msg("user", s))))
    }

    @Test
    fun `首条用户消息两端的空白会去掉`() {
        assertEquals("帮我排一下", AiChat.autoTitle(listOf(AiChat.Msg("user", "  帮我排一下\n "))))
    }

    @Test
    fun `只有空白的用户消息叫新对话`() {
        assertEquals("新对话", AiChat.autoTitle(listOf(AiChat.Msg("user", "   \n  "))))
    }

    @Test
    fun `只取第一条用户消息当标题`() {
        val msgs = listOf(
            AiChat.Msg("user", "第一句"),
            AiChat.Msg("assistant", "嗯"),
            AiChat.Msg("user", "第二句"),
        )
        assertEquals("第一句", AiChat.autoTitle(msgs))
    }

    @Test
    fun `换行压成一行后再按 18 个字截断`() {
        val t = AiChat.autoTitle(listOf(AiChat.Msg("user", "第一行\n" + "一".repeat(30))))
        assertEquals("第一行 " + "一".repeat(14) + "…", t)
        assertEquals(19, t.length)
    }
}
