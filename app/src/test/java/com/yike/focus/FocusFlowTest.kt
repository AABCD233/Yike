package com.yike.focus

import com.yike.focus.data.FocusFlow
import com.yike.focus.data.Todo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * FocusFlow 的纯判定分支。
 * 注意：nextIn / nextTodo（清单存在的分支）/ allSetDone / markDoneSession 都直接调用
 * TodoStore 和 SharedPreferences，JVM 单测里没有 Context，这里不覆盖它们。
 */
class FocusFlowTest {

    @Test
    fun `没有清单 id 的待办查不到所属清单`() {
        assertNull(FocusFlow.setOf(null))
        assertNull(FocusFlow.setOf(Todo(id = 7, title = "独立待办", setId = null)))
    }

    @Test
    fun `不限轮数的待办永远不算跑满`() {
        assertFalse(FocusFlow.isDone(Todo(id = 1, title = "不限轮数", totalRounds = 0)))
        assertFalse(FocusFlow.isDone(Todo(id = 2, title = "轮数为负", totalRounds = -3)))
    }

    @Test
    fun `不是从清单进入时没有下一个待办`() {
        val todo = Todo(id = 1, title = "清单第一个", setId = 3L)
        assertNull(FocusFlow.nextTodo(todo, fromSet = false))
    }

    @Test
    fun `待办不属于任何清单时没有下一个待办`() {
        assertNull(FocusFlow.nextTodo(Todo(id = 1, title = "孤立待办", setId = null), fromSet = true))
        assertNull(FocusFlow.nextTodo(null, fromSet = true))
    }
}
