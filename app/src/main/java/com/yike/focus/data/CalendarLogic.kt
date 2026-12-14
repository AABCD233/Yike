package com.yike.focus.data

import java.time.LocalDate
import java.time.YearMonth

/**
 * 日历视图的纯逻辑：某天该做哪些待办、某天有没有记录。
 * 抽出来是为了能单测，也避免界面里堆判断。
 */
object CalendarLogic {

    /** 月历网格：从周一开头补齐到 7 的倍数，每格是日期或 null（上下月留白） */
    fun monthGrid(month: YearMonth): List<LocalDate?> {
        val first = month.atDay(1)
        val lead = first.dayOfWeek.value - 1  // 周一=0
        val days = month.lengthOfMonth()
        val cells = mutableListOf<LocalDate?>()
        repeat(lead) { cells += null }
        for (d in 1..days) cells += month.atDay(d)
        while (cells.size % 7 != 0) cells += null
        return cells
    }

    /** 周视图：给定一周内任意一天，返回周一到周日 */
    fun weekOf(date: LocalDate): List<LocalDate> {
        val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
        return (0..6).map { monday.plusDays(it.toLong()) }
    }

    /**
     * 某天应该出现的待办：
     * - 有重复规则：按规则判断
     * - 有起止日期：在区间内
     * - 都没有：常驻，每天都能看到（这类是「随时可做」的待办）
     */
    fun todosOn(todos: List<Todo>, date: LocalDate): List<Todo> =
        todos.filter { appearsOn(it, date) }

    /**
     * 预解析过的待办：把 startDate/endDate 的字符串解析提到一次，
     * 渲染一个月的格子时不必每格都解析一遍（这是之前卡顿的主因）。
     */
    class Prepared(val todo: Todo, val start: LocalDate?, val end: LocalDate?) {
        val repeating: Boolean = todo.repeatType != RepeatType.NONE
    }

    fun prepare(todos: List<Todo>): List<Prepared> = todos.map {
        Prepared(
            todo = it,
            start = it.startDate?.let { d -> runCatching { LocalDate.parse(d) }.getOrNull() },
            end = it.endDate?.let { d -> runCatching { LocalDate.parse(d) }.getOrNull() },
        )
    }

    fun appearsOn(p: Prepared, date: LocalDate): Boolean {
        if (p.repeating) return Repeat.scheduledOn(p.todo, date)
        if (p.start != null && date.isBefore(p.start)) return false
        if (p.end != null && date.isAfter(p.end)) return false
        return true
    }

    fun todosOnPrepared(prepared: List<Prepared>, date: LocalDate): List<Todo> =
        prepared.filter { appearsOn(it, date) }.map { it.todo }

    fun appearsOn(todo: Todo, date: LocalDate): Boolean {
        if (todo.repeatType != RepeatType.NONE) return Repeat.scheduledOn(todo, date)
        val start = todo.startDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val end = todo.endDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (start != null && date.isBefore(start)) return false
        if (end != null && date.isAfter(end)) return false
        return true
    }

    /** 某天有几条待办、几条已完成，用于格子上的小圆点 */
    data class DayMark(val total: Int, val done: Int)

    fun marksOf(todos: List<Todo>, date: LocalDate, isDone: (Todo) -> Boolean): DayMark {
        val list = todosOn(todos, date)
        return DayMark(list.size, list.count { isDone(it) })
    }

    /** 日历格子上要标点：那天有专注记录 */
    fun hasRecord(secondsByDay: Map<LocalDate, Int>, date: LocalDate): Boolean =
        (secondsByDay[date] ?: 0) > 0
}
