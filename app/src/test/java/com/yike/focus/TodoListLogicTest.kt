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
    fun rowsKeepGivenOrder() {
        val a = Todo(id = 1, title = "A", sortOrder = 0)
        val b = Todo(id = 2, title = "B", sortOrder = 1)
        val rows = TodoListLogic.rows(listOf(a, b), hideUnscheduled = false, today = monday, todaySeconds = { 0 }, todayCount = { 0 })
        assertEquals(listOf(1L, 2L), rows.map { it.todo.id })
    }

    @Test
    fun hideUnscheduledDropsRestDays() {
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
    fun habitDoneByDuration() {
        val habit = Todo(
            id = 1, title = "背单词", kind = TodoKind.HABIT,
            timerMode = TimerMode.COUNTDOWN, dailyMin = 30,
        )
        assertFalse(TodoListLogic.isHabitDone(habit, 29 * 60, 0))
        assertTrue(TodoListLogic.isHabitDone(habit, 30 * 60, 0))
    }

    @Test
    fun habitDoneByCheckIn() {
        val habit = Todo(id = 1, title = "打卡", kind = TodoKind.HABIT, timerMode = TimerMode.NONE)
        assertFalse(TodoListLogic.isHabitDone(habit, 0, 0))
        assertTrue(TodoListLogic.isHabitDone(habit, 0, 1))
    }

    @Test
    fun normalTodoNeverDoneByLogic() {
        val normal = Todo(id = 1, title = "普通")
        assertFalse(TodoListLogic.isHabitDone(normal, 99999, 99))
    }
}
