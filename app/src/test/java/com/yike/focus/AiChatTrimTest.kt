package com.yike.focus

import com.yike.focus.data.AiChat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiChatTrimTest {

    private fun m(role: String, n: Int) = AiChat.Msg(role, "x".repeat(n))

    @Test
    fun `没超长就原样返回`() {
        val list = listOf(m("user", 10), m("assistant", 10))
        val (out, dropped) = AiChat.trim(list, maxChars = 100)
        assertEquals(2, out.size)
        assertEquals(0, dropped)
    }

    @Test
    fun `超长时丢掉最早的，保留最近的`() {
        val list = listOf(m("user", 50), m("assistant", 50), m("user", 50), m("assistant", 50))
        val (out, dropped) = AiChat.trim(list, maxChars = 120)
        assertTrue(dropped > 0)
        assertEquals(list.size - dropped, out.size)
        // 最后一条一定保留
        assertEquals(list.last(), out.last())
    }

    @Test
    fun `裁剪后第一条尽量是用户消息`() {
        val list = listOf(m("user", 60), m("assistant", 60), m("user", 60), m("assistant", 60))
        val (out, _) = AiChat.trim(list, maxChars = 130)
        assertTrue(out.isNotEmpty())
        assertEquals("user", out.first().role)
    }

    @Test
    fun `只剩一条时不会裁空`() {
        val list = listOf(m("user", 9999))
        val (out, dropped) = AiChat.trim(list, maxChars = 100)
        assertEquals(1, out.size)
        assertEquals(0, dropped)
    }
}
