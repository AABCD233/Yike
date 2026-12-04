package com.yike.focus.data

/**
 * 统一决定「开始这个待办时，倒计时用多少分钟」：
 * - 定目标：目标总时长 - 已累计完成时长（至少 1 分钟）
 * - 养习惯：每日目标分钟
 * - 其他：待办自己的单次时长
 */
object StartTodo {

    fun minutesFor(todo: Todo): Int? = when {
        todo.kind == TodoKind.GOAL && todo.targetHours > 0f -> {
            val targetSec = (todo.targetHours * 3600).toInt()
            val done = TodoStore.totalSecondsFor(todo.id)
            ((targetSec - done) / 60).coerceAtLeast(1)
        }
        todo.kind == TodoKind.HABIT && todo.timerMode == TimerMode.COUNTDOWN && todo.dailyMin > 0 ->
            todo.dailyMin.coerceAtLeast(1)
        else -> null
    }

    fun start(todo: Todo, fromSet: Boolean = false) {
        FocusTimer.start(todo, minutesFor(todo), fromSet)
    }
}
