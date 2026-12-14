package com.yike.focus

import com.yike.focus.data.CalendarLogic
import com.yike.focus.data.RepeatEnd
import com.yike.focus.data.RepeatType
import com.yike.focus.data.Todo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarLogicTest {

    @Test
    fun `月历网格从周一开始补齐到整周`() {
        // 2026 年 12 月 1 日是周二，所以前面留 1 个空位
        val cells = CalendarLogic.monthGrid(YearMonth.of(2026, 12))
        assertEquals(0, cells.size % 7)
        assertEquals(null, cells[0])
        assertEquals(LocalDate.of(2026, 12, 1), cells[1])
        assertEquals(LocalDate.of(2026, 12, 31), cells.filterNotNull().last())
    }

    @Test
    fun `月历网格总数够放下整月`() {
        listOf(
            YearMonth.of(2026, 1), YearMonth.of(2026, 2),
            YearMonth.of(2026, 3), YearMonth.of(2026, 11),
        ).forEach { m ->
            val cells = CalendarLogic.monthGrid(m)
            assertEquals(0, cells.size % 7)
            assertEquals(m.lengthOfMonth(), cells.count { it != null })
        }
    }

    @Test
    fun `周视图从周一到周日`() {
        // 2026-12-13 是周日
        val week = CalendarLogic.weekOf(LocalDate.of(2026, 12, 13))
        assertEquals(LocalDate.of(2026, 12, 7), week.first())
        assertEquals(LocalDate.of(2026, 12, 13), week.last())
        assertEquals(7, week.size)
    }

    @Test
    fun `没有日期的待办每天都能看到`() {
        val todo = Todo(title = "随时可做")
        assertTrue(CalendarLogic.appearsOn(todo, LocalDate.of(2026, 12, 1)))
        assertTrue(CalendarLogic.appearsOn(todo, LocalDate.of(2027, 6, 1)))
    }

    @Test
    fun `有起止日期的待办只在区间内出现`() {
        val todo = Todo(
            title = "项目",
            startDate = "2026-12-10",
            endDate = "2026-12-20",
        )
        assertFalse(CalendarLogic.appearsOn(todo, LocalDate.of(2026, 12, 9)))
        assertTrue(CalendarLogic.appearsOn(todo, LocalDate.of(2026, 12, 10)))
        assertTrue(CalendarLogic.appearsOn(todo, LocalDate.of(2026, 12, 20)))
        assertFalse(CalendarLogic.appearsOn(todo, LocalDate.of(2026, 12, 21)))
    }

    @Test
    fun `日期写坏时按常驻处理`() {
        val todo = Todo(title = "坏日期", startDate = "2026-13-40")
        assertTrue(CalendarLogic.appearsOn(todo, LocalDate.of(2026, 12, 1)))
    }

    @Test
    fun `重复的待办按重复规则判断`() {
        // 2026-12-07 是周一
        val daily = Todo(
            title = "每天",
            repeatType = RepeatType.DAILY,
            repeatEnd = RepeatEnd.NEVER,
        )
        assertTrue(CalendarLogic.appearsOn(daily, LocalDate.of(2026, 12, 7)))
        assertTrue(CalendarLogic.appearsOn(daily, LocalDate.of(2026, 12, 8)))

        val weekdays = Todo(
            title = "工作日",
            repeatType = RepeatType.WEEKDAYS,
            repeatEnd = RepeatEnd.NEVER,
        )
        assertTrue(CalendarLogic.appearsOn(weekdays, LocalDate.of(2026, 12, 7)))
        assertFalse(CalendarLogic.appearsOn(weekdays, LocalDate.of(2026, 12, 12)))
    }

    @Test
    fun `空列表返回空结果`() {
        assertTrue(CalendarLogic.todosOn(emptyList(), LocalDate.of(2026, 12, 1)).isEmpty())
    }

    @Test
    fun `有记录的日子才打点`() {
        val map = mapOf(LocalDate.of(2026, 12, 1) to 600)
        assertTrue(CalendarLogic.hasRecord(map, LocalDate.of(2026, 12, 1)))
        assertFalse(CalendarLogic.hasRecord(map, LocalDate.of(2026, 12, 2)))
        assertFalse(CalendarLogic.hasRecord(map, LocalDate.of(2026, 12, 1)).not())
    }
}
