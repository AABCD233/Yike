package com.yike.focus

import com.yike.focus.data.AiChat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 会话摘要 + 上下文组装的纯函数：contextPlan（决定发什么 / 压缩什么）和 summarySource（摘要请求的文本）。
 */
class AiChatContextPlanTest {

    private fun m(role: String, n: Int) = AiChat.Msg(role, "x".repeat(n))

    @Test
    fun `空会话不会给出上下文`() {
        val plan = AiChat.contextPlan(emptyList())
        assertTrue(plan.recent.isEmpty())
        assertTrue(plan.toSummarize.isEmpty())
        assertEquals(0, plan.summarizedMessages)
        assertFalse(plan.hasSummary)
    }

    @Test
    fun `没有摘要也没超阈值时原样带上全部消息`() {
        val msgs = listOf(m("user", 10), m("assistant", 10), m("user", 10))
        val plan = AiChat.contextPlan(msgs, triggerChars = 1000, recentChars = 100)
        assertEquals(msgs, plan.recent)
        assertTrue(plan.toSummarize.isEmpty())
        assertEquals(0, plan.summarizedMessages)
        assertFalse(plan.hasSummary)
    }

    @Test
    fun `有摘要时摘要覆盖的旧消息不再塞进上下文`() {
        val msgs = listOf(m("user", 10), m("assistant", 10), m("user", 11), m("assistant", 12))
        val plan = AiChat.contextPlan(
            msgs, summary = "之前聊过", summarizedMessages = 2,
            triggerChars = 1000, recentChars = 100,
        )
        assertEquals(msgs.drop(2), plan.recent)
        assertTrue(plan.toSummarize.isEmpty())
        assertEquals(2, plan.summarizedMessages)
        assertTrue(plan.hasSummary)
    }

    @Test
    fun `摘要只有空白时不跳过任何消息`() {
        val msgs = listOf(m("user", 10), m("assistant", 10), m("user", 10))
        val plan = AiChat.contextPlan(
            msgs, summary = "   ", summarizedMessages = 2,
            triggerChars = 1000, recentChars = 100,
        )
        assertEquals(msgs, plan.recent)
        assertEquals(0, plan.summarizedMessages)
        assertFalse(plan.hasSummary)
    }

    @Test
    fun `摘要覆盖条数为 0 或负数时不跳过任何消息`() {
        val msgs = listOf(m("user", 10), m("assistant", 10), m("user", 10))
        val zero = AiChat.contextPlan(
            msgs, summary = "旧摘要", summarizedMessages = 0,
            triggerChars = 1000, recentChars = 100,
        )
        assertEquals(msgs, zero.recent)
        assertFalse(zero.hasSummary)

        val negative = AiChat.contextPlan(
            msgs, summary = "旧摘要", summarizedMessages = -5,
            triggerChars = 1000, recentChars = 100,
        )
        assertEquals(msgs, negative.recent)
        assertEquals(0, negative.summarizedMessages)
    }

    @Test
    fun `摘要覆盖条数超过消息总数时按全部覆盖算`() {
        val msgs = listOf(m("user", 10), m("assistant", 10))
        val plan = AiChat.contextPlan(
            msgs, summary = "全在摘要里", summarizedMessages = 99,
            triggerChars = 1000, recentChars = 100,
        )
        assertTrue(plan.recent.isEmpty())
        assertTrue(plan.toSummarize.isEmpty())
        assertEquals(2, plan.summarizedMessages)
        assertTrue(plan.hasSummary)
    }

    @Test
    fun `超阈值时较早的消息交给摘要 只留最近两条`() {
        val msgs = listOf(
            m("user", 40), m("assistant", 40), m("user", 40),
            m("assistant", 40), m("user", 40), m("assistant", 40),
        )
        val plan = AiChat.contextPlan(msgs, triggerChars = 150, recentChars = 100)
        assertEquals(msgs.subList(4, 6), plan.recent)
        assertEquals(msgs.subList(0, 4), plan.toSummarize)
        assertEquals(4, plan.summarizedMessages)
        // 交给摘要的 + 留着的，必须正好拼回整段历史，不能漏消息
        assertEquals(msgs, plan.toSummarize + plan.recent)
    }

    @Test
    fun `压缩后的最近消息从用户消息开始`() {
        val msgs = listOf(m("user", 30), m("assistant", 90), m("user", 30), m("assistant", 30))
        val plan = AiChat.contextPlan(msgs, triggerChars = 100, recentChars = 60)
        assertEquals("user", plan.recent.first().role)
        assertEquals(msgs.subList(2, 4), plan.recent)
        assertEquals(msgs.subList(0, 2), plan.toSummarize)
        assertEquals(2, plan.summarizedMessages)
    }

    @Test
    fun `压缩起点落在助手消息时会再往后跳一条`() {
        // 第一轮按 recentChars 切完正好停在下标 2（助手消息），要再跳到下标 3 的用户消息
        val msgs = listOf(m("user", 10), m("assistant", 7), m("assistant", 5), m("user", 10))
        val plan = AiChat.contextPlan(msgs, triggerChars = 20, recentChars = 15)
        assertEquals("user", plan.recent.first().role)
        assertEquals(msgs.subList(3, 4), plan.recent)
        assertEquals(msgs.subList(0, 3), plan.toSummarize)
        assertEquals(3, plan.summarizedMessages)
    }

    @Test
    fun `有摘要时压缩从摘要边界之后接着算`() {
        val msgs = listOf(
            m("user", 40), m("assistant", 40), m("user", 40),
            m("assistant", 40), m("user", 40), m("assistant", 40),
        )
        val plan = AiChat.contextPlan(
            msgs, summary = "旧摘要", summarizedMessages = 2,
            triggerChars = 100, recentChars = 60,
        )
        assertEquals(msgs.subList(5, 6), plan.recent)
        assertEquals(msgs.subList(2, 5), plan.toSummarize)
        assertEquals(5, plan.summarizedMessages)
        assertTrue(plan.hasSummary)
    }

    @Test
    fun `只剩一条消息时不会把上下文裁空`() {
        val msgs = listOf(m("user", 99999))
        val plan = AiChat.contextPlan(msgs, triggerChars = 100, recentChars = 50)
        assertEquals(msgs, plan.recent)
        assertTrue(plan.toSummarize.isEmpty())
        assertEquals(0, plan.summarizedMessages)
    }

    @Test
    fun `默认阈值按 SUMMARY_TRIGGER_CHARS 和 RECENT_CONTEXT_CHARS 生效`() {
        val fit = listOf(m("user", 9000), m("assistant", 9000))
        assertEquals(AiChat.SUMMARY_TRIGGER_CHARS, fit.sumOf { it.content.length })
        val kept = AiChat.contextPlan(fit)
        assertEquals(fit, kept.recent)
        assertTrue(kept.toSummarize.isEmpty())

        val over = listOf(m("user", 9001), m("assistant", 9000))
        val plan = AiChat.contextPlan(over)
        assertEquals(listOf(over[0]), plan.toSummarize)
        assertEquals(listOf(over[1]), plan.recent)
        assertEquals(1, plan.summarizedMessages)
        assertTrue(plan.recent.sumOf { it.content.length } <= AiChat.RECENT_CONTEXT_CHARS)
    }

    @Test
    fun `摘要文本按用户和助手分段`() {
        val text = AiChat.summarySource(
            "", listOf(AiChat.Msg("user", "你好"), AiChat.Msg("assistant", "好的")),
        )
        assertEquals("用户：你好\n助手：好的\n", text)
    }

    @Test
    fun `有旧摘要时先放旧摘要`() {
        val text = AiChat.summarySource("旧摘要", listOf(AiChat.Msg("user", "你好")))
        assertEquals("已有摘要：\n旧摘要\n\n用户：你好\n", text)
    }

    @Test
    fun `旧摘要两端空白会去掉 只有空白就不加前缀`() {
        val batch = listOf(AiChat.Msg("user", "你好"))
        assertEquals("已有摘要：\n旧摘要\n\n用户：你好\n", AiChat.summarySource("  旧摘要  ", batch))
        assertEquals("用户：你好\n", AiChat.summarySource("  \n ", batch))
    }

    @Test
    fun `非 user 的消息都按助手算`() {
        val text = AiChat.summarySource(
            "", listOf(AiChat.Msg("tool", "工具结果"), AiChat.Msg("assistant", "好的")),
        )
        assertEquals("助手：工具结果\n助手：好的\n", text)
    }

    @Test
    fun `没有旧摘要也没有新消息时是空串`() {
        assertEquals("", AiChat.summarySource("", emptyList()))
    }

    @Test
    fun `摘要输入刚好等于上限时不截断`() {
        // "用户：" 3 个字 + 内容 + 换行 1 个字
        val text = AiChat.summarySource(
            "", listOf(AiChat.Msg("user", "x".repeat(AiChat.SUMMARY_BATCH_CHARS - 4))),
        )
        assertEquals(AiChat.SUMMARY_BATCH_CHARS, text.length)
        assertFalse(text.endsWith("上限）"))
    }

    @Test
    fun `摘要输入超过上限时截断并加上提示`() {
        val text = AiChat.summarySource(
            "", listOf(AiChat.Msg("user", "x".repeat(AiChat.SUMMARY_BATCH_CHARS - 3))),
        )
        assertEquals("用户：" + "x".repeat(AiChat.SUMMARY_BATCH_CHARS - 3) + "\n（本次摘要输入已达到单次上限）", text)
        assertEquals(
            AiChat.SUMMARY_BATCH_CHARS + "\n（本次摘要输入已达到单次上限）".length,
            text.length,
        )
    }

    @Test
    fun `多条消息合计超上限时也截断`() {
        val long = "x".repeat(6000)
        val text = AiChat.summarySource(
            "", listOf(AiChat.Msg("user", long), AiChat.Msg("assistant", long)),
        )
        assertTrue(text.endsWith("\n（本次摘要输入已达到单次上限）"))
        assertEquals(AiChat.SUMMARY_BATCH_CHARS + "\n（本次摘要输入已达到单次上限）".length, text.length)
        assertTrue(text.startsWith("用户：" + long))
    }
}
