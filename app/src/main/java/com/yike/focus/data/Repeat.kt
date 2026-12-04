package com.yike.focus.data

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.yike.focus.templateApp
import java.time.LocalDate

/** 重复规则的判定：今天该不该做、怎么显示、是否已结束 */
object Repeat {

    /** 设置项：今天没安排时隐藏还是置灰 */
    var hideUnscheduled: Boolean
        get() = templateApp.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
            .getBoolean("repeat_hide_unscheduled", false)
        set(value) = templateApp.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("repeat_hide_unscheduled", value).apply()

    /** 列表刷新用，改规则后自增 */
    val version = mutableIntStateOf(0)

    fun weekdays(todo: Todo): Set<Int> =
        todo.repeatDays.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()

    /** 这个重复规则是否已经在某天结束（结束日期/次数） */
    fun finished(todo: Todo, today: LocalDate = LocalDate.now()): Boolean {
        if (todo.repeatType == RepeatType.NONE) return false
        return when (todo.repeatEnd) {
            RepeatEnd.DATE -> todo.repeatEndDate?.let { end ->
                runCatching { LocalDate.parse(end).isBefore(today) }.getOrDefault(false)
            } ?: false
            RepeatEnd.COUNT -> todo.repeatEndCount > 0 && todo.repeatDoneCount >= todo.repeatEndCount
            RepeatEnd.NEVER -> false
        }
    }

    /** 某天是否有安排 */
    fun scheduledOn(todo: Todo, date: LocalDate): Boolean {
        if (todo.repeatType == RepeatType.NONE) return true
        if (finished(todo, date)) return false
        if (todo.startDate != null) {
            val start = runCatching { LocalDate.parse(todo.startDate) }.getOrNull()
            if (start != null && date.isBefore(start)) return false
        }
        if (todo.endDate != null) {
            val end = runCatching { LocalDate.parse(todo.endDate) }.getOrNull()
            if (end != null && date.isAfter(end)) return false
        }
        return when (todo.repeatType) {
            RepeatType.DAILY -> true
            RepeatType.WEEKDAYS -> date.dayOfWeek.value <= 5
            RepeatType.WEEKLY -> date.dayOfWeek.value in weekdays(todo)
            RepeatType.EVERY_N -> {
                val start = todo.startDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    ?: return true
                val days = java.time.temporal.ChronoUnit.DAYS.between(start, date)
                days >= 0 && days % todo.repeatInterval.coerceAtLeast(1) == 0L
            }
            RepeatType.NONE -> true
        }
    }

    fun scheduledToday(todo: Todo): Boolean = scheduledOn(todo, LocalDate.now())

    /** 规则的中文描述 */
    fun label(todo: Todo): String = when (todo.repeatType) {
        RepeatType.NONE -> "不重复"
        RepeatType.DAILY -> "每天"
        RepeatType.WEEKDAYS -> "工作日"
        RepeatType.WEEKLY -> {
            val names = listOf("一", "二", "三", "四", "五", "六", "日")
            val set = weekdays(todo)
            if (set.isEmpty()) "每周" else "每周" + set.sorted().joinToString("") { names[it - 1] }
        }
        RepeatType.EVERY_N -> "每 ${todo.repeatInterval.coerceAtLeast(1)} 天"
    }

    /** 结束时长的描述，没有就返回 null */
    fun endLabel(todo: Todo): String? = when (todo.repeatEnd) {
        RepeatEnd.NEVER -> null
        RepeatEnd.DATE -> todo.repeatEndDate?.let { "到 $it 结束" }
        RepeatEnd.COUNT -> if (todo.repeatEndCount > 0) "共 ${todo.repeatEndCount} 次（已完成 ${todo.repeatDoneCount}）" else null
    }

    /** 做满次数、或被用户确认删除前，用来提示的待办 */
    var finishedEvent = mutableStateOf<Todo?>(null)

    /** 今天算完成一次；返回 true 表示这次刚好做满设定的次数 */
    fun markDone(todo: Todo): Boolean {
        if (todo.repeatType == RepeatType.NONE) return false
        if (todo.repeatEnd != RepeatEnd.COUNT) return false
        val prefs = templateApp.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
        val key = "repeat_done_${todo.id}_${LocalDate.now()}"
        if (prefs.getBoolean(key, false)) return false
        prefs.edit().putBoolean(key, true).apply()
        val done = todo.repeatDoneCount + 1
        TodoStore.updateTodo(todo.copy(repeatDoneCount = done))
        version.value++
        val justFinished = todo.repeatEndCount > 0 && done >= todo.repeatEndCount
        if (justFinished) finishedEvent.value = todo
        return justFinished
    }
}
