package com.yike.focus

import com.yike.focus.data.AiTodo
import com.yike.focus.data.TodoTxt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 标题里的时间不能被当成 key:value 扩展键吃掉 */
class AiTodoTimeTest {

    @Test
    fun `标题里的时间要保留`() {
        val item = TodoTxt.parseLine("(B) 每晚23:00前上床并放下手机")!!
        assertEquals("每晚23:00前上床并放下手机", item.title)
        assertEquals(1, item.quadrant)
    }

    @Test
    fun `带时间的 AI 回复要能出待办`() {
        val reply = "(*´▽`*) 提醒记下了——\n\n(B) 每晚23:00前上床并放下手机"
        val items = AiTodo.extract(reply)
        assertEquals(1, items.size)
        assertTrue(items[0].title.contains("23:00"))
    }

    @Test
    fun `扩展键照样能识别`() {
        val item = TodoTxt.parseLine("(A) 复习高数 dur:45 rounds:3 mode:COUNTUP due:2026-12-31")!!
        assertEquals("复习高数", item.title)
        assertEquals(45, item.durationMin)
        assertEquals(3, item.totalRounds)
        assertEquals("2026-12-31", item.endDate)
    }

    @Test
    fun `普通带时间的句子不算待办`() {
        assertTrue(AiTodo.extract("明天 23:00 前要睡觉").isEmpty())
    }
}
