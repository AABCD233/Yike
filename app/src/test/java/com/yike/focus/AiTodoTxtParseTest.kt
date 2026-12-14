package com.yike.focus

import com.yike.focus.data.AiTodo
import com.yike.focus.data.TimerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** AI 回复 → 待办：只挑 todo.txt 行，聊天解释文字不能变成待办 */
class AiTodoTxtParseTest {

    @Test
    fun `标准 todo 行能解析出优先级时长轮数`() {
        val items = AiTodo.extract("(A) 复习高数 dur:120 rounds:2")
        assertEquals(1, items.size)
        assertEquals("复习高数", items[0].title)
        assertEquals(0, items[0].quadrant)
        assertEquals(120, items[0].durationMin)
        assertEquals(2, items[0].totalRounds)
    }

    @Test
    fun `项目与上下文与不计时模式`() {
        val items = AiTodo.extract("(B) 背六级单词 +英语 @睡前 dur:30 mode:NONE")
        assertEquals(1, items.size)
        assertEquals("背六级单词", items[0].title)
        assertEquals(1, items[0].quadrant)
        assertEquals("英语", items[0].project)
        assertEquals(TimerMode.NONE, items[0].mode)
    }

    @Test
    fun `代码块包裹和列表符号都能解析`() {
        val reply = """
            好的，给你排了三条：
            ```
            (A) 任务一
            - (B) 任务二 dur:25
            ```
            需要调整告诉我。
        """.trimIndent()
        val items = AiTodo.extract(reply)
        assertEquals(2, items.size)
        assertEquals("任务一", items[0].title)
        assertEquals("任务二", items[1].title)
    }

    @Test
    fun `纯聊天回复不产生待办`() {
        assertTrue(AiTodo.extract("好的，我帮你安排。").isEmpty())
        assertTrue(AiTodo.extract("").isEmpty())
    }

    @Test
    fun `没有标记的解释行会被丢掉`() {
        val reply = """
            下面是我的建议：
            1. 先复习高数，重点看第三章
            (C) 复习高数第三章 dur:60
            加油！
        """.trimIndent()
        val items = AiTodo.extract(reply)
        assertEquals(1, items.size)
        assertEquals("复习高数第三章", items[0].title)
    }
}
