package com.yike.focus

import com.yike.focus.data.AiReminders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AiRemindersTest {

    private fun item(
        id: Long = 1,
        hour: Int = 8,
        minute: Int = 0,
        repeat: String = "DAILY",
        days: String = "",
        date: String? = null,
        enabled: Boolean = true,
    ) = AiReminders.Item(
        id = id, name = "提醒", prompt = "说一句", hour = hour, minute = minute,
        repeat = repeat, days = days, date = date, enabled = enabled,
    )

    private val thu = LocalDate.of(2026, 12, 17) // 周四

    @Test
    fun `每天重复每天都要响`() {
        assertTrue(AiReminders.scheduledOn(item(), thu))
        assertTrue(AiReminders.scheduledOn(item(), LocalDate.of(2026, 12, 20)))
    }

    @Test
    fun `每周只在指定星期响`() {
        val r = item(repeat = "WEEKLY", days = "1,4")   // 周一、周四
        assertTrue(AiReminders.scheduledOn(r, thu))
        assertFalse(AiReminders.scheduledOn(r, LocalDate.of(2026, 12, 18))) // 周五
    }

    @Test
    fun `一次性的只在指定那天响`() {
        val r = item(repeat = "ONCE", date = "2026-12-17")
        assertTrue(AiReminders.scheduledOn(r, thu))
        assertFalse(AiReminders.scheduledOn(r, LocalDate.of(2026, 12, 18)))
    }

    @Test
    fun `一次性日期写错了就当不响，不崩`() {
        val bad = item(repeat = "ONCE", date = "2026-13-40")
        assertFalse(AiReminders.scheduledOn(bad, thu))
        val nullDate = item(repeat = "ONCE", date = null)
        assertFalse(AiReminders.scheduledOn(nullDate, thu))
    }

    @Test
    fun `没到点不响，到点了才响`() {
        val r = item(hour = 8, minute = 30)
        assertTrue(AiReminders.dueAmong(listOf(r), thu, 8 * 60 + 29) { false }.isEmpty())
        assertEquals(1, AiReminders.dueAmong(listOf(r), thu, 8 * 60 + 30) { false }.size)
        assertEquals(1, AiReminders.dueAmong(listOf(r), thu, 23 * 60) { false }.size)
    }

    @Test
    fun `今天已经发过的不再响`() {
        val r = item()
        assertTrue(AiReminders.dueAmong(listOf(r), thu, 9 * 60) { true }.isEmpty())
    }

    @Test
    fun `关掉的提醒不响`() {
        val r = item(enabled = false)
        assertTrue(AiReminders.dueAmong(listOf(r), thu, 9 * 60) { false }.isEmpty())
    }

    @Test
    fun `时间文案和重复文案`() {
        assertEquals("08:05", item(hour = 8, minute = 5).timeText())
        assertEquals("每天", item().repeatText())
        assertEquals("周一、周四", item(repeat = "WEEKLY", days = "1,4").repeatText())
        assertEquals("2026-12-17 一次", item(repeat = "ONCE", date = "2026-12-17").repeatText())
    }
}
