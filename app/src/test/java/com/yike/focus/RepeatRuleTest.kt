package com.yike.focus

import com.yike.focus.data.Countdown
import com.yike.focus.data.Repeat
import com.yike.focus.data.RepeatEnd
import com.yike.focus.data.RepeatType
import com.yike.focus.data.Todo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun dailyRunsEveryDay() {
        val t = habit(RepeatType.DAILY)
        assertTrue(Repeat.scheduledOn(t, monday))
        assertTrue(Repeat.scheduledOn(t, monday.plusDays(3)))
    }

    @Test
    fun weekdaysSkipWeekend() {
        val t = habit(RepeatType.WEEKDAYS)
        assertTrue(Repeat.scheduledOn(t, monday))
        assertFalse(Repeat.scheduledOn(t, monday.plusDays(5))) // 周六
    }

    @Test
    fun weeklyOnlyOnChosenDays() {
        val t = habit(RepeatType.WEEKLY, days = "1,3,5")
        assertTrue(Repeat.scheduledOn(t, monday))            // 周一
        assertFalse(Repeat.scheduledOn(t, monday.plusDays(1))) // 周二
        assertTrue(Repeat.scheduledOn(t, monday.plusDays(2)))  // 周三
    }

    @Test
    fun everyNRunsOnIntervalFromStart() {
        val start = monday.toString()
        val t = habit(RepeatType.EVERY_N, interval = 3, startDate = start)
        assertTrue(Repeat.scheduledOn(t, monday))
        assertFalse(Repeat.scheduledOn(t, monday.plusDays(1)))
        assertFalse(Repeat.scheduledOn(t, monday.plusDays(2)))
        assertTrue(Repeat.scheduledOn(t, monday.plusDays(3)))
    }

    @Test
    fun endDateStopsRule() {
        val t = habit(RepeatType.DAILY, end = RepeatEnd.DATE, endDate = monday.plusDays(1).toString())
        assertTrue(Repeat.scheduledOn(t, monday))
        assertFalse(Repeat.scheduledOn(t, monday.plusDays(2)))
    }

    @Test
    fun doneCountStopsRule() {
        val t = habit(RepeatType.DAILY, end = RepeatEnd.COUNT, endCount = 3, done = 3)
        assertFalse(Repeat.scheduledOn(t, monday))
    }

    @Test
    fun nonRepeatAlwaysScheduled() {
        val t = Todo(title = "一次性")
        assertTrue(Repeat.scheduledOn(t, monday))
    }

    @Test
    fun countdownYearlyRollsToNextYear() {
        val c = Countdown(id = 1, title = "生日", date = "2026-12-31", repeat = "YEARLY")
        assertEquals(LocalDate.of(2027, 12, 31), c.nextDate(LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun countdownDailyRollsToToday() {
        val c = Countdown(id = 2, title = "每日", date = "2026-01-01", repeat = "DAILY")
        assertEquals(monday, c.nextDate(monday))
    }

    @Test
    fun countdownShowRules() {
        val onDay = Countdown(id = 3, title = "x", date = monday.toString(), showInList = "ON_DAY")
        assertTrue(onDay.due(monday))
        assertFalse(onDay.due(monday.minusDays(1)))
        val never = Countdown(id = 4, title = "y", date = monday.toString(), showInList = "NEVER")
        assertFalse(never.due(monday))
    }
}
