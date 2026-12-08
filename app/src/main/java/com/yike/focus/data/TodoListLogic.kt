package com.yike.focus.data

import java.time.LocalDate

/**
 * 待办列表的显示逻辑（纯函数，方便单测）：
 * - 是否今天有安排
 * - 是否今天已经完成
 * - 「隐藏今天不用做的习惯」开关
 * - 排序完全交给 sort_order，界面不再按状态重排
 */
object TodoListLogic {

    data class Row(
        val todo: Todo,
        /** 今天没有安排 */
        val restDay: Boolean,
        /** 习惯今天已经做够 */
        val doneToday: Boolean,
    ) {
        val dimmed: Boolean get() = restDay || doneToday
    }

    fun isHabitDone(todo: Todo, todaySeconds: Int, todayCount: Int): Boolean {
        if (todo.kind != TodoKind.HABIT) return false
        return if (todo.timerMode == TimerMode.NONE) todayCount > 0
        else todo.dailyMin > 0 && todaySeconds >= todo.dailyMin * 60
    }

    /**
     * @param todos 已按用户排序（sort_order）排好的列表
     * @param hideUnscheduled 隐藏今天不用做的待办
     * @param todaySeconds 每条待办今天的专注秒数（按 id 查）
     * @param todayCount 每条待办今天的次数
     */
    fun rows(
        todos: List<Todo>,
        hideUnscheduled: Boolean,
        today: LocalDate = LocalDate.now(),
        todaySeconds: (Long) -> Int,
        todayCount: (Long) -> Int,
    ): List<Row> = todos.mapNotNull { todo ->
        val restDay = !Repeat.scheduledOn(todo, today)
        if (hideUnscheduled && restDay) return@mapNotNull null
        Row(
            todo = todo,
            restDay = restDay,
            doneToday = isHabitDone(todo, todaySeconds(todo.id), todayCount(todo.id)),
        )
    }
}
