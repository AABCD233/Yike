package com.yike.focus.data

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * 专注流程的决策逻辑：清单查找、轮数是否跑满、下一个待办、整组是否完成、写记录。
 * 界面只负责调用并执行跳转，避免这些规则散落在 Composable 里。
 */
object FocusFlow {

    /** 待办所属清单（没有则 null） */
    fun setOf(todo: Todo?): TodoSet? {
        val id = todo?.setId ?: return null
        return TodoStore.todoSets().firstOrNull { it.id == id }
    }

    /** 这条待办的轮数是否已跑满；不限轮数（0）永远不算完成 */
    fun isDone(todo: Todo): Boolean {
        if (todo.totalRounds <= 0) return false
        return PomodoroSettings.runRounds(todo.id) >= todo.totalRounds
    }

    /** 清单里下一个还没做完的待办（需要清单开启「连续执行」且本次从清单进入） */
    fun nextTodo(todo: Todo?, fromSet: Boolean): Todo? {
        if (!fromSet) return null
        val set = setOf(todo) ?: return null
        if (!set.autoNext) return null
        return nextIn(todo, set)
    }

    fun nextIn(todo: Todo?, set: TodoSet): Todo? =
        TodoStore.todos(set.id).firstOrNull { it.id != todo?.id && !isDone(it) }

    /** 清单是否所有待办都跑满了轮数 */
    fun allSetDone(set: TodoSet): Boolean = TodoStore.todos(set.id).all { isDone(it) }

    /**
     * 记录一次专注；补录时把时间落到指定日期。
     * @return 写入的会话
     */
    fun markDoneSession(todo: Todo, usedSeconds: Int, backfillDate: String?): FocusSession {
        val used = usedSeconds.coerceAtLeast(1)
        val now = if (backfillDate != null) {
            runCatching {
                LocalDate.parse(backfillDate)
                    .atTime(LocalTime.now())
                    .atZone(ZoneId.systemDefault())
                    .toInstant().toEpochMilli()
            }.getOrDefault(System.currentTimeMillis())
        } else System.currentTimeMillis()
        val session = FocusSession(
            todoId = todo.id,
            title = todo.title,
            startTs = now - used * 1000L,
            endTs = now,
            seconds = used,
            kind = "focus",
            abandoned = false,
            manual = backfillDate != null,
        )
        TodoStore.insertSession(session)
        Repeat.markDone(todo)
        // 定目标：如果这一次刚好把总时长做够，回主界面给个明确反馈
        if (todo.kind == TodoKind.GOAL && todo.targetHours > 0f) {
            val target = (todo.targetHours * 3600).toInt()
            val total = TodoStore.totalSecondsFor(todo.id)
            if (total >= target && total - used < target) {
                RoundEvent.goalReached = todo.title
            }
        }
        return session
    }
}
