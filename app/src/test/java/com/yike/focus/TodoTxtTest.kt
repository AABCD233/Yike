package com.yike.focus

import com.yike.focus.data.TimerMode
import com.yike.focus.data.TodoTxt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TodoTxtTest {

    @Test
    fun priorityMapsToQuadrant() {
        assertEquals(0, TodoTxt.parseLine("(A) 写周报")!!.quadrant)
        assertEquals(1, TodoTxt.parseLine("(B) 学英语")!!.quadrant)
        assertEquals(2, TodoTxt.parseLine("(C) 回消息")!!.quadrant)
        assertEquals(3, TodoTxt.parseLine("(D) 刷视频")!!.quadrant)
        assertEquals(3, TodoTxt.parseLine("(E) 其他")!!.quadrant)
    }

    @Test
    fun stripsPriorityAndDate() {
        val item = TodoTxt.parseLine("(A) 2026-12-01 给粉丝回信")
        assertEquals("给粉丝回信", item!!.title)
        assertTrue(item.note.contains("2026-12-01"))
    }

    @Test
    fun extractsProjectContextAndDue() {
        val item = TodoTxt.parseLine("(B) 写文案 +内容运营 @手机 due:2026-12-31")!!
        assertEquals("写文案", item.title)
        assertEquals("内容运营", item.project)
        assertEquals("2026-12-31", item.endDate)
        assertTrue(item.note.contains("手机"))
        assertEquals(1, item.quadrant)
    }

    @Test
    fun supportsExtensions() {
        val item = TodoTxt.parseLine("复习 dur:45 rounds:3 mode:COUNTUP +学习")!!
        assertEquals(45, item.durationMin)
        assertEquals(3, item.totalRounds)
        assertEquals(TimerMode.COUNTUP, item.mode)
        assertEquals("学习", item.project)
    }

    @Test
    fun defaultsWhenNoExtensions() {
        val item = TodoTxt.parseLine("随便做点什么")!!
        assertEquals(25, item.durationMin)
        assertEquals(2, item.totalRounds)
        assertEquals(TimerMode.COUNTDOWN, item.mode)
        assertNull(item.project)
    }

    @Test
    fun detectsCompletedLine() {
        val item = TodoTxt.parseLine("x 2026-12-01 已完成的事")!!
        assertTrue(item.completed)
        assertEquals("已完成的事", item.title)
    }

    @Test
    fun blankAndTokenOnlyLinesIgnored() {
        assertEquals(null, TodoTxt.parseLine("   "))
        assertEquals(null, TodoTxt.parseLine("+只有项目"))
    }
}
