package com.yike.focus

import com.yike.focus.data.Countdown
import com.yike.focus.data.Repeat
import com.yike.focus.data.RepeatEnd
import com.yike.focus.data.RepeatType
import com.yike.focus.data.Todo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RepeatRuleTest {

    private val monday = LocalDate.of(2026, 12, 7) // 周一
    private fun habit(
        type: RepeatType,
        days: String = "",
        interval: Int = 1,
        startDate: String? = null,
        end: RepeatEnd = RepeatEnd.NEVER,
        endDate: String? = null,
        endCount: Int = 0,
        done: Int = 0,
    ) = Todo(
        title = "习惯",
        repeatType = type,
        repeatDays = days,
        repeatInterval = interval,
        startDate = startDate,
        repeatEnd = end,
        repeatEndDate = endDate,
        repeatEndCount = endCount,
        repeatDoneCount = done,
    )

    @Test
    fun `每天规则天天有安排`() {
        val t = habit(RepeatType.DAILY)
        assertTrue(Repeat.scheduledOn(t, monday))
        assertTrue(Repeat.scheduledOn(t, monday.plusDays(3)))
    }

    @Test
    fun `工作日规则跳过周末`() {
        val t = habit(RepeatType.WEEKDAYS)
        assertTrue(Repeat.scheduledOn(t, monday))
        assertFalse(Repeat.scheduledOn(t, monday.plusDays(5))) // 周六
    }

    @Test
    fun `每周只排选中的星期`() {
        val t = habit(RepeatType.WEEKLY, days = "1,3,5")
        assertTrue(Repeat.scheduledOn(t, monday))            // 周一
        assertFalse(Repeat.scheduledOn(t, monday.plusDays(1))) // 周二
        assertTrue(Repeat.scheduledOn(t, monday.plusDays(2)))  // 周三
    }

    @Test
    fun `每隔 N 天从开始日期起算`() {
        val start = monday.toString()
        val t = habit(RepeatType.EVERY_N, interval = 3, startDate = start)
        assertTrue(Repeat.scheduledOn(t, monday))
        assertFalse(Repeat.scheduledOn(t, monday.plusDays(1)))
        assertFalse(Repeat.scheduledOn(t, monday.plusDays(2)))
        assertTrue(Repeat.scheduledOn(t, monday.plusDays(3)))
    }

    @Test
    fun `到结束日期后不再安排`() {
        val t = habit(RepeatType.DAILY, end = RepeatEnd.DATE, endDate = monday.plusDays(1).toString())
        assertTrue(Repeat.scheduledOn(t, monday))
        assertFalse(Repeat.scheduledOn(t, monday.plusDays(2)))
    }

    @Test
    fun `次数用完后不再安排`() {
        val t = habit(RepeatType.DAILY, end = RepeatEnd.COUNT, endCount = 3, done = 3)
        assertFalse(Repeat.scheduledOn(t, monday))
    }

    @Test
    fun `不重复的待办天天都算有安排`() {
        val t = Todo(title = "一次性")
        assertTrue(Repeat.scheduledOn(t, monday))
    }

    @Test
    fun `每年重复的倒数日滚到下一年`() {
        val c = Countdown(id = 1, title = "生日", date = "2026-12-31", repeat = "YEARLY")
        assertEquals(LocalDate.of(2027, 12, 31), c.nextDate(LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun `每天重复的倒数日归到今天`() {
        val c = Countdown(id = 2, title = "每日", date = "2026-01-01", repeat = "DAILY")
        assertEquals(monday, c.nextDate(monday))
    }

    @Test
    fun `倒数日列表显示规则`() {
        val onDay = Countdown(id = 3, title = "x", date = monday.toString(), showInList = "ON_DAY")
        assertTrue(onDay.due(monday))
        assertFalse(onDay.due(monday.minusDays(1)))
        val never = Countdown(id = 4, title = "y", date = monday.toString(), showInList = "NEVER")
        assertFalse(never.due(monday))
    }

    @Test
    fun `weekdays 只保留 1 到 7 的合法数字`() {
        val t = habit(RepeatType.WEEKLY, days = " 3 , 1 ,9,0,-2,x,7 ")
        assertEquals(setOf(1, 3, 7), Repeat.weekdays(t))
        assertTrue(Repeat.weekdays(habit(RepeatType.WEEKLY, days = "")).isEmpty())
    }

    @Test
    fun `weekly 没选任何星期时哪天都不安排`() {
        val t = habit(RepeatType.WEEKLY, days = "")
        assertFalse(Repeat.scheduledOn(t, monday))
        assertEquals("每周", Repeat.label(t))
    }

    @Test
    fun `每周的显示文案按星期顺序拼`() {
        assertEquals("每周一三五", Repeat.label(habit(RepeatType.WEEKLY, days = "5,1,3")))
        assertEquals("每周日", Repeat.label(habit(RepeatType.WEEKLY, days = "7")))
    }

    @Test
    fun `每隔 N 天跨月仍按起点算`() {
        val t = habit(RepeatType.EVERY_N, interval = 3, startDate = "2026-01-30")
        assertTrue(Repeat.scheduledOn(t, LocalDate.of(2026, 2, 2)))
        assertFalse(Repeat.scheduledOn(t, LocalDate.of(2026, 2, 1)))
    }

    @Test
    fun `间隔写 0 时退化成每天`() {
        val t = habit(RepeatType.EVERY_N, interval = 0, startDate = monday.toString())
        assertTrue(Repeat.scheduledOn(t, monday))
        assertTrue(Repeat.scheduledOn(t, monday.plusDays(1)))
        assertEquals("每 1 天", Repeat.label(t))
    }

    @Test
    fun `还没到开始日期时不安排`() {
        val t = habit(RepeatType.EVERY_N, interval = 2, startDate = monday.toString())
        assertFalse(Repeat.scheduledOn(t, monday.minusDays(1)))
        assertTrue(Repeat.scheduledOn(t, monday))
    }

    @Test
    fun `开始日期写坏时按其它条件照常安排`() {
        val t = habit(RepeatType.EVERY_N, interval = 5, startDate = "下周一")
        assertTrue(Repeat.scheduledOn(t, monday))
    }

    @Test
    fun `结束日期当天还算有安排 之后才停`() {
        val t = habit(RepeatType.DAILY, end = RepeatEnd.DATE, endDate = monday.toString())
        assertFalse(Repeat.finished(t, monday))
        assertTrue(Repeat.scheduledOn(t, monday))
        assertTrue(Repeat.finished(t, monday.plusDays(1)))
        assertFalse(Repeat.scheduledOn(t, monday.plusDays(1)))
    }

    @Test
    fun `不重复的待办即使次数写满也不算结束`() {
        val t = habit(RepeatType.NONE, end = RepeatEnd.COUNT, endCount = 2, done = 5)
        assertFalse(Repeat.finished(t, monday))
        assertTrue(Repeat.scheduledOn(t, monday))
    }

    @Test
    fun `结束日期写坏时不判定结束`() {
        val t = habit(RepeatType.DAILY, end = RepeatEnd.DATE, endDate = "2026-13-40")
        assertFalse(Repeat.finished(t, monday))
        assertTrue(Repeat.scheduledOn(t, monday))
    }

    @Test
    fun `结束文案`() {
        assertNull(Repeat.endLabel(habit(RepeatType.DAILY)))
        assertNull(Repeat.endLabel(habit(RepeatType.DAILY, end = RepeatEnd.DATE, endDate = null)))
        assertEquals("到 2026-12-31 结束", Repeat.endLabel(habit(RepeatType.DAILY, end = RepeatEnd.DATE, endDate = "2026-12-31")))
        assertEquals("共 3 次（已完成 1）", Repeat.endLabel(habit(RepeatType.DAILY, end = RepeatEnd.COUNT, endCount = 3, done = 1)))
        assertNull(Repeat.endLabel(habit(RepeatType.DAILY, end = RepeatEnd.COUNT, endCount = 0)))
    }

    @Test
    fun `三种基本规则的中文文案`() {
        assertEquals("不重复", Repeat.label(Todo(title = "一次性")))
        assertEquals("每天", Repeat.label(habit(RepeatType.DAILY)))
        assertEquals("工作日", Repeat.label(habit(RepeatType.WEEKDAYS)))
    }
}
