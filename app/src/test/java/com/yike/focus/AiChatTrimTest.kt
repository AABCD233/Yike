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

    @Test
    fun `空列表不裁剪也不报丢条数`() {
        val (out, dropped) = AiChat.trim(emptyList(), maxChars = 100)
        assertTrue(out.isEmpty())
        assertEquals(0, dropped)
    }

    @Test
    fun `总长刚好等于上限时不裁剪`() {
        val list = listOf(m("user", 20), m("assistant", 20))
        val (out, dropped) = AiChat.trim(list, maxChars = 40)
        assertEquals(list, out)
        assertEquals(0, dropped)
    }

    @Test
    fun `上限为 0 时只剩最后一条并如实报告丢掉的条数`() {
        val list = listOf(m("user", 5), m("assistant", 5), m("user", 5))
        val (out, dropped) = AiChat.trim(list, maxChars = 0)
        assertEquals(1, out.size)
        assertEquals(list.last(), out.first())
        assertEquals(2, dropped)
    }

    @Test
    fun `结果就是丢掉 N 条之后的子列表且不超上限`() {
        val list = listOf(
            m("user", 40), m("assistant", 40), m("user", 40),
            m("assistant", 40), m("user", 40), m("assistant", 40),
        )
        val (out, dropped) = AiChat.trim(list, maxChars = 130)
        assertEquals(4, dropped)
        assertEquals(list.drop(dropped), out)
        assertEquals("user", out.first().role)
        assertTrue(out.sumOf { it.content.length } <= 130)
    }

    @Test
    fun `裁到助手消息时会继续往后跳到用户消息`() {
        val list = listOf(m("user", 50), m("assistant", 50), m("assistant", 50), m("user", 50))
        val (out, dropped) = AiChat.trim(list, maxChars = 100)
        assertEquals(3, dropped)
        assertEquals(listOf(list.last()), out)
        assertEquals("user", out.first().role)
    }

    @Test
    fun `默认上限就是 MAX_CONTEXT_CHARS`() {
        val justFit = listOf(m("user", 12000), m("assistant", 12000))
        assertEquals(AiChat.MAX_CONTEXT_CHARS, justFit.sumOf { it.content.length })
        val (kept, keptDropped) = AiChat.trim(justFit)
        assertEquals(2, kept.size)
        assertEquals(0, keptDropped)

        val over = listOf(m("user", 12001), m("assistant", 12000))
        val (trimmed, dropped) = AiChat.trim(over)
        assertEquals(1, dropped)
        assertEquals(listOf(over[1]), trimmed)
    }

    @Test
    fun `最后一条自己就超长时也保留它`() {
        val list = listOf(m("user", 10), m("assistant", 99999))
        val (out, dropped) = AiChat.trim(list, maxChars = 100)
        assertEquals(1, out.size)
        assertEquals(list.last(), out.first())
        assertEquals(1, dropped)
    }
}
