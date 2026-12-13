package com.yike.focus

import com.yike.focus.data.TimerMode
import com.yike.focus.data.Todo
import com.yike.focus.data.TodoTxt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TodoTxtTest {

    @Test
    fun `优先级映射到四象限`() {
        assertEquals(0, TodoTxt.parseLine("(A) 写周报")!!.quadrant)
        assertEquals(1, TodoTxt.parseLine("(B) 学英语")!!.quadrant)
        assertEquals(2, TodoTxt.parseLine("(C) 回消息")!!.quadrant)
        assertEquals(3, TodoTxt.parseLine("(D) 刷视频")!!.quadrant)
        assertEquals(3, TodoTxt.parseLine("(E) 其他")!!.quadrant)
    }

    @Test
    fun `去掉优先级并识别创建日期`() {
        val item = TodoTxt.parseLine("(A) 2026-12-01 给粉丝回信")
        assertEquals("给粉丝回信", item!!.title)
        assertTrue(item.note.contains("2026-12-01"))
    }

    @Test
    fun `提取项目 上下文 和截止日期`() {
        val item = TodoTxt.parseLine("(B) 写文案 +内容运营 @手机 due:2026-12-31")!!
        assertEquals("写文案", item.title)
        assertEquals("内容运营", item.project)
        assertEquals("2026-12-31", item.endDate)
        assertTrue(item.note.contains("手机"))
        assertEquals(1, item.quadrant)
    }

    @Test
    fun `支持 dur rounds mode 扩展`() {
        val item = TodoTxt.parseLine("复习 dur:45 rounds:3 mode:COUNTUP +学习")!!
        assertEquals(45, item.durationMin)
        assertEquals(3, item.totalRounds)
        assertEquals(TimerMode.COUNTUP, item.mode)
        assertEquals("学习", item.project)
    }

    @Test
    fun `没有扩展字段时用默认值`() {
        val item = TodoTxt.parseLine("随便做点什么")!!
        assertEquals(25, item.durationMin)
        assertEquals(2, item.totalRounds)
        assertEquals(TimerMode.COUNTDOWN, item.mode)
        assertNull(item.project)
    }

    @Test
    fun `识别已完成行`() {
        val item = TodoTxt.parseLine("x 2026-12-01 已完成的事")!!
        assertTrue(item.completed)
        assertEquals("已完成的事", item.title)
    }

    @Test
    fun `导出字段齐全的一行`() {
        val todo = com.yike.focus.data.Todo(
            id = 1, title = "写周报", quadrant = 1, durationMin = 45, totalRounds = 3,
            timerMode = TimerMode.COUNTUP, endDate = "2026-12-31",
        )
        val lines = TodoTxt.exportLines(listOf(todo), mapOf(5L to "工作"))
        assertEquals(1, lines.size)
        assertTrue(lines[0].startsWith("(B) 写周报"))
        assertTrue(lines[0].contains("dur:45"))
        assertTrue(lines[0].contains("rounds:3"))
        assertTrue(lines[0].contains("mode:COUNTUP"))
        assertTrue(lines[0].contains("due:2026-12-31"))
    }

    @Test
    fun `已完成导出带 x 前缀并能解析回来`() {
        val todo = com.yike.focus.data.Todo(id = 2, title = "已完成")
        val line = TodoTxt.exportLines(listOf(todo), emptyMap(), doneIds = setOf(2L)).first()
        assertTrue(line.startsWith("x "))
        val parsed = TodoTxt.parseLine(line)!!
        assertTrue(parsed.completed)
        assertEquals("已完成", parsed.title)
    }

    @Test
    fun `空行和只有标记的行忽略`() {
        assertEquals(null, TodoTxt.parseLine("   "))
        assertEquals(null, TodoTxt.parseLine("+只有项目"))
    }

    @Test
    fun `只有标记没有标题的行直接丢掉`() {
        assertNull(TodoTxt.parseLine("(A)"))
        assertNull(TodoTxt.parseLine("(A)   "))
        assertNull(TodoTxt.parseLine("due:2026-12-31"))
        assertNull(TodoTxt.parseLine("x "))
    }

    @Test
    fun `单独的 x 不是已完成标记`() {
        val item = TodoTxt.parseLine("x")!!
        assertFalse(item.completed)
        assertEquals("x", item.title)
    }

    @Test
    fun `小写优先级不当作优先级`() {
        val item = TodoTxt.parseLine("(a) 任务")!!
        assertEquals(3, item.quadrant)
        assertEquals("(a) 任务", item.title)
    }

    @Test
    fun `dur 和 rounds 超出范围时退回默认值`() {
        assertEquals(25, TodoTxt.parseLine("写 dur:0")!!.durationMin)
        assertEquals(25, TodoTxt.parseLine("写 dur:601")!!.durationMin)
        assertEquals(600, TodoTxt.parseLine("写 dur:600")!!.durationMin)
        assertEquals(2, TodoTxt.parseLine("写 rounds:0")!!.totalRounds)
        assertEquals(2, TodoTxt.parseLine("写 rounds:100")!!.totalRounds)
        assertEquals(99, TodoTxt.parseLine("写 rounds:99")!!.totalRounds)
    }

    @Test
    fun `写错的日期和模式不会污染字段`() {
        val item = TodoTxt.parseLine("写 due:2026-13-40 mode:快速 dur:abc")!!
        assertNull(item.endDate)
        assertEquals(TimerMode.COUNTDOWN, item.mode)
        assertEquals(25, item.durationMin)
        assertEquals("写", item.title)
    }

    @Test
    fun `mode 不区分大小写`() {
        assertEquals(TimerMode.COUNTUP, TodoTxt.parseLine("写 mode:countup")!!.mode)
        assertEquals(TimerMode.NONE, TodoTxt.parseLine("写 mode:None")!!.mode)
    }

    @Test
    fun `多个上下文一起拼进备注`() {
        val item = TodoTxt.parseLine("写文案 @手机 @电脑 +内容运营")!!
        assertEquals("写文案", item.title)
        assertEquals("内容运营", item.project)
        assertEquals("手机 电脑", item.note)
    }

    @Test
    fun `已完成行里的优先级和日期都认得出`() {
        val item = TodoTxt.parseLine("x 2026-12-01 (A) 交房租")!!
        assertTrue(item.completed)
        assertEquals("交房租", item.title)
        assertEquals(0, item.quadrant)
        assertTrue(item.note.contains("2026-12-01"))
    }

    @Test
    fun `parse 跳过空行只保留真内容`() {
        val items = TodoTxt.parse("(A) 甲任务\n\n\n   \n(B) 乙任务 +工作\n")
        assertEquals(2, items.size)
        assertEquals(listOf("甲任务", "乙任务"), items.map { it.title })
        assertEquals(listOf(0, 1), items.map { it.quadrant })
        assertEquals(listOf(null, "工作"), items.map { it.project })
    }

    @Test
    fun `默认待办导出最简单的一行`() {
        val lines = TodoTxt.exportLines(listOf(Todo(id = 1, title = "倒垃圾")), emptyMap())
        assertEquals(listOf("(D) 倒垃圾"), lines)
    }

    @Test
    fun `象限越界按第四象限导出`() {
        val lines = TodoTxt.exportLines(listOf(Todo(id = 1, title = "越界", quadrant = 9)), emptyMap())
        assertEquals(listOf("(D) 越界"), lines)
    }

    @Test
    fun `清单名查不到时不加项目标记`() {
        val todo = Todo(id = 1, title = "写周报", setId = 99, quadrant = 0)
        val lines = TodoTxt.exportLines(listOf(todo), mapOf(5L to "工作"))
        assertEquals(listOf("(A) 写周报"), lines)
    }

    @Test
    fun `已完成的导出带 x 和指定日期`() {
        val todo = Todo(id = 3, title = "交作业", quadrant = 1)
        val line = TodoTxt.exportLines(listOf(todo), emptyMap(), doneIds = setOf(3L), today = LocalDate.of(2026, 12, 7)).first()
        assertEquals("x 2026-12-07 (B) 交作业", line)
    }

    @Test
    fun `导出的 NONE 计时能原样导回`() {
        val todo = Todo(id = 1, title = "冥想", timerMode = TimerMode.NONE, durationMin = 10)
        val line = TodoTxt.exportLines(listOf(todo), emptyMap()).first()
        assertEquals("(D) 冥想 dur:10 mode:NONE", line)
        val back = TodoTxt.parseLine(line)!!
        assertEquals("冥想", back.title)
        assertEquals(TimerMode.NONE, back.mode)
        assertEquals(10, back.durationMin)
    }
}
