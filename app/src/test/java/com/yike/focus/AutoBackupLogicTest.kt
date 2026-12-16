package com.yike.focus

import com.yike.focus.data.AutoBackup
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 自动备份的到期判定 + 失败重试节流（纯函数，不依赖 Android） */
class AutoBackupLogicTest {

    private val day = 24 * 60 * 60 * 1000L
    private val now = 1_800_000_000_000L

    @Test
    fun `从没备份过就立刻该做`() {
        assertTrue(AutoBackup.isDue(now, lastAt = 0L, days = 1))
        assertTrue(AutoBackup.isDue(now, lastAt = 0L, days = 7))
    }

    @Test
    fun `没到间隔就不该做`() {
        assertFalse(AutoBackup.isDue(now, lastAt = now - 12 * 60 * 60 * 1000L, days = 1))
        assertFalse(AutoBackup.isDue(now, lastAt = now - 6 * day, days = 7))
    }

    @Test
    fun `到点或超过就该做`() {
        assertTrue(AutoBackup.isDue(now, lastAt = now - day, days = 1))
        assertTrue(AutoBackup.isDue(now, lastAt = now - 8 * day, days = 7))
    }

    @Test
    fun `天数非法时按 1 天算`() {
        assertTrue(AutoBackup.isDue(now, lastAt = now - day, days = 0))
        assertTrue(AutoBackup.isDue(now, lastAt = now - day, days = -5))
        assertFalse(AutoBackup.isDue(now, lastAt = now - 60_000L, days = 0))
    }

    @Test
    fun `失败后半小时内不重试`() {
        assertTrue(AutoBackup.shouldSkipAfterFail(now, lastFailAt = now - 5 * 60 * 1000L))
        assertTrue(AutoBackup.shouldSkipAfterFail(now, lastFailAt = now - 29 * 60 * 1000L))
    }

    @Test
    fun `超过半小时或没失败过就正常重试`() {
        assertFalse(AutoBackup.shouldSkipAfterFail(now, lastFailAt = 0L))
        assertFalse(AutoBackup.shouldSkipAfterFail(now, lastFailAt = now - 31 * 60 * 1000L))
    }
}
