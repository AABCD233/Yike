package com.yike.focus

import com.yike.focus.data.RepeatType
import com.yike.focus.data.TimerMode
import com.yike.focus.data.Todo
import com.yike.focus.data.TodoKind
import com.yike.focus.data.TodoListLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TodoListLogicTest {

    private val monday = LocalDate.of(2026, 12, 7)

    @Test
    fun `行顺序与传入顺序一致`() {
        val a = Todo(id = 1, title = "A", sortOrder = 0)
        val b = Todo(id = 2, title = "B", sortOrder = 1)
        val rows = TodoListLogic.rows(listOf(a, b), hideUnscheduled = false, today = monday, todaySeconds = { 0 }, todayCount = { 0 })
        assertEquals(listOf(1L, 2L), rows.map { it.todo.id })
    }

    @Test
    fun `隐藏开关丢掉休息日`() {
        val habit = Todo(id = 1, title = "周末跑", kind = TodoKind.HABIT, repeatType = RepeatType.WEEKDAYS)
        val normal = Todo(id = 2, title = "普通")
        val saturday = LocalDate.of(2026, 12, 12)
        val hidden = TodoListLogic.rows(listOf(habit, normal), true, saturday, { 0 }, { 0 })
        assertEquals(listOf(2L), hidden.map { it.todo.id })
        val shown = TodoListLogic.rows(listOf(habit, normal), false, saturday, { 0 }, { 0 })
        assertTrue(shown.first { it.todo.id == 1L }.restDay)
        assertTrue(shown.first { it.todo.id == 1L }.dimmed)
    }

    @Test
    fun `习惯按时长判完成`() {
        val habit = Todo(
            id = 1, title = "背单词", kind = TodoKind.HABIT,
            timerMode = TimerMode.COUNTDOWN, dailyMin = 30,
        )
        assertFalse(TodoListLogic.isHabitDone(habit, 29 * 60, 0))
        assertTrue(TodoListLogic.isHabitDone(habit, 30 * 60, 0))
    }

    @Test
    fun `习惯按打卡判完成`() {
        val habit = Todo(id = 1, title = "打卡", kind = TodoKind.HABIT, timerMode = TimerMode.NONE)
        assertFalse(TodoListLogic.isHabitDone(habit, 0, 0))
        assertTrue(TodoListLogic.isHabitDone(habit, 0, 1))
    }

    @Test
    fun `普通待办不走习惯完成判定`() {
        val normal = Todo(id = 1, title = "普通")
        assertFalse(TodoListLogic.isHabitDone(normal, 99999, 99))
    }

    @Test
    fun `空列表不会出任何行`() {
        val rows = TodoListLogic.rows(emptyList(), hideUnscheduled = true, today = monday, todaySeconds = { 0 }, todayCount = { 0 })
        assertTrue(rows.isEmpty())
    }

    @Test
    fun `只有一个待办时也照常出列`() {
        val only = Todo(id = 1, title = "唯一", timerMode = TimerMode.COUNTDOWN, dailyMin = 10)
        val rows = TodoListLogic.rows(listOf(only), hideUnscheduled = false, today = monday, todaySeconds = { 0 }, todayCount = { 0 })
        assertEquals(1, rows.size)
        assertEquals(1L, rows[0].todo.id)
        assertFalse(rows[0].restDay)
        assertFalse(rows[0].doneToday)
        assertFalse(rows[0].dimmed)
    }

    @Test
    fun `隐藏开关把所有待办都藏掉时返回空行`() {
        val a = Todo(id = 1, title = "周末跑", kind = TodoKind.HABIT, repeatType = RepeatType.WEEKDAYS)
        val b = Todo(id = 2, title = "周末读书", kind = TodoKind.HABIT, repeatType = RepeatType.WEEKDAYS)
        val saturday = LocalDate.of(2026, 12, 12)
        val rows = TodoListLogic.rows(listOf(a, b), hideUnscheduled = true, today = saturday, todaySeconds = { 0 }, todayCount = { 0 })
        assertTrue(rows.isEmpty())
    }

    @Test
    fun `每日目标为 0 的习惯永远不算完成`() {
        val habit = Todo(id = 1, title = "没设目标", kind = TodoKind.HABIT, timerMode = TimerMode.COUNTDOWN, dailyMin = 0)
        assertFalse(TodoListLogic.isHabitDone(habit, 99999, 0))
    }

    @Test
    fun `秒数和次数按各自的待办 id 取值`() {
        val a = Todo(id = 1, title = "背单词", kind = TodoKind.HABIT, timerMode = TimerMode.COUNTDOWN, dailyMin = 30)
        val b = Todo(id = 2, title = "晨跑", kind = TodoKind.HABIT, timerMode = TimerMode.COUNTDOWN, dailyMin = 30)
        val rows = TodoListLogic.rows(
            listOf(a, b), hideUnscheduled = false, today = monday,
            todaySeconds = { id -> if (id == 1L) 30 * 60 else 0 },
            todayCount = { 0 },
        )
        assertTrue(rows.first { it.todo.id == 1L }.doneToday)
        assertFalse(rows.first { it.todo.id == 2L }.doneToday)
    }

    @Test
    fun `打卡型习惯今天打过就置灰`() {
        val habit = Todo(id = 1, title = "打卡", kind = TodoKind.HABIT, timerMode = TimerMode.NONE)
        val rows = TodoListLogic.rows(listOf(habit), hideUnscheduled = false, today = monday, todaySeconds = { 0 }, todayCount = { id -> if (id == 1L) 1 else 0 })
        assertEquals(1, rows.size)
        assertTrue(rows[0].doneToday)
        assertTrue(rows[0].dimmed)
        assertFalse(rows[0].restDay)
    }
}
