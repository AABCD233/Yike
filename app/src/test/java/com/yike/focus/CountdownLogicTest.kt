package com.yike.focus

import com.yike.focus.data.Countdown
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** 倒数日的「每月 / 每年」重复不能因为 2 月/小月被永久截断 */
class CountdownLogicTest {

    private fun c(date: String, repeat: String) =
        Countdown(id = 1, title = "t", date = date, repeat = repeat)

    @Test
    fun `每月 31 号向前滚不会漂移成 28 号`() {
        val d = c("2026-01-31", "MONTHLY")
        // 逐月 plusMonths 的错误结果会是 3-28
        assertEquals(LocalDate.of(2026, 3, 31), d.nextDate(LocalDate.of(2026, 3, 1)))
        assertEquals(LocalDate.of(2026, 1, 31), d.nextDate(LocalDate.of(2026, 1, 10)))
        // 2 月没有 31 号，夹到月底
        assertEquals(LocalDate.of(2026, 2, 28), d.nextDate(LocalDate.of(2026, 2, 1)))
        // 3-31 之后是 4-30（4 月只有 30 天）
        assertEquals(LocalDate.of(2026, 4, 30), d.nextDate(LocalDate.of(2026, 4, 1)))
        // 再往后回到 5-31，不会停在 30
        assertEquals(LocalDate.of(2026, 5, 31), d.nextDate(LocalDate.of(2026, 5, 5)))
    }

    @Test
    fun `普通的每月 15 号照常`() {
        val d = c("2026-01-15", "MONTHLY")
        assertEquals(LocalDate.of(2026, 3, 15), d.nextDate(LocalDate.of(2026, 3, 1)))
        assertEquals(LocalDate.of(2026, 1, 15), d.nextDate(LocalDate.of(2026, 1, 15)))
    }

    @Test
    fun `每年 2 月 29 日在平年夹到 28 号`() {
        val d = c("2024-02-29", "YEARLY")
        assertEquals(LocalDate.of(2026, 2, 28), d.nextDate(LocalDate.of(2026, 1, 1)))
        // 2026-03-01 之后下一次是 2027-02-28（平年夹月底）
        assertEquals(LocalDate.of(2027, 2, 28), d.nextDate(LocalDate.of(2026, 3, 1)))
        // 但不会被永久截断：闰年照样回到 2-29
        assertEquals(LocalDate.of(2028, 2, 29), d.nextDate(LocalDate.of(2027, 3, 1)))
    }

    @Test
    fun `每周与每天不变`() {
        assertEquals(
            LocalDate.of(2026, 12, 21),
            c("2026-12-14", "WEEKLY").nextDate(LocalDate.of(2026, 12, 16)),
        )
        assertEquals(
            LocalDate.of(2026, 12, 16),
            c("2026-12-01", "DAILY").nextDate(LocalDate.of(2026, 12, 16)),
        )
    }
}
