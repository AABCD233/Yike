package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp

/** 番茄循环：学习 → 短休息 → 学习 … 每 4 个一轮长休息 */
object PomodoroSettings {

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var breakMinutes: Int
        get() = prefs().getInt("pomo_break", 5)
        set(value) = prefs().edit().putInt("pomo_break", value.coerceIn(1, 60)).apply()

    var longBreakMinutes: Int
        get() = prefs().getInt("pomo_long_break", 15)
        set(value) = prefs().edit().putInt("pomo_long_break", value.coerceIn(1, 120)).apply()

    var roundsBeforeLong: Int
        get() = prefs().getInt("pomo_rounds", 4)
        set(value) = prefs().edit().putInt("pomo_rounds", value.coerceIn(1, 12)).apply()

    var autoBreak: Boolean
        get() = prefs().getBoolean("pomo_auto_break", true)
        set(value) = prefs().edit().putBoolean("pomo_auto_break", value).apply()

    /** 常驻提醒服务（前台服务 + 静音通知），比闹钟准时 */
    var reminderService: Boolean
        get() = prefs().getBoolean("reminder_service", false)
        set(value) = prefs().edit().putBoolean("reminder_service", value).apply()

    /** 本次连续执行里，这个待办已经完成的轮数（跳过一次也 +1） */
    /** 今天的轮数；跨天自动归零，避免昨天做满的轮数显示到今天 */
    fun runRounds(todoId: Long): Int {
        val today = java.time.LocalDate.now().toString()
        val day = prefs().getString("run_rounds_date_$todoId", null)
        return if (day == today) prefs().getInt("run_rounds_$todoId", 0) else 0
    }

    fun addRunRound(todoId: Long) {
        val today = java.time.LocalDate.now().toString()
        prefs().edit()
            .putString("run_rounds_date_$todoId", today)
            .putInt("run_rounds_$todoId", runRounds(todoId) + 1)
            .apply()
    }

    fun resetRunRounds(todoId: Long) {
        prefs().edit()
            .remove("run_rounds_$todoId")
            .remove("run_rounds_date_$todoId")
            .apply()
    }

    /** 今天这个待办被"跳过"了几轮（跳过也计入轮数） */
    fun skipCount(todoId: Long): Int {
        val key = "skips_${todoId}_${java.time.LocalDate.now()}"
        return prefs().getInt(key, 0)
    }

    fun addSkip(todoId: Long) {
        val key = "skips_${todoId}_${java.time.LocalDate.now()}"
        prefs().edit().putInt(key, prefs().getInt(key, 0) + 1).apply()
    }

    var autoNext: Boolean
        get() = prefs().getBoolean("pomo_auto_next", false)
        set(value) = prefs().edit().putBoolean("pomo_auto_next", value).apply()

    /** 本次会话里已经完成几个番茄（进程重启后清零就行） */
    var roundIndex: Int
        get() = prefs().getInt("pomo_round", 0)
        set(value) = prefs().edit().putInt("pomo_round", value).apply()

    /** 休息结束后要回到哪个任务 */
    var lastTodoId: Long
        get() = prefs().getLong("pomo_last_todo", 0L)
        set(value) = prefs().edit().putLong("pomo_last_todo", value).apply()

    val nextIsLongBreak: Boolean
        get() = roundIndex > 0 && roundIndex % roundsBeforeLong == 0
}
