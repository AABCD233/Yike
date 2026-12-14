package com.yike.focus

import com.yike.focus.data.TodoTxt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 验证 AI 回复里的 todo.txt 能被正确解析成待办（导入入口依赖这个） */
class AiTodoTxtParseTest {

    @Test
    fun `AI 常见输出格式能被解析`() {
        val text = """
            明天上午复习高数 (A) 复习高数 dur:120 rounds:2
            (B) 背六级单词 +英语 @睡前 dur:30 mode:NONE
            普通事项不带格式也可以
        """.trimIndent()
        val items = TodoTxt.parse(text)
        assertEquals(3, items.size)
        assertEquals("复习高数", items[0].title)
        assertEquals(0, items[0].quadrant)
        assertEquals(120, items[0].durationMin)
        assertEquals("背六级单词", items[1].title)
        assertEquals("英语", items[1].project)
        assertEquals(1, items[1].quadrant)
    }

    @Test
    fun `代码块包裹也能解析`() {
        val text = "```\n(A) 任务一\n(B) 任务二\n```"
        val items = TodoTxt.parse(text)
        assertEquals(2, items.size)
        assertEquals("任务一", items[0].title)
        assertEquals("任务二", items[1].title)
    }

    @Test
    fun `没有待办行时返回空`() {
        val items = TodoTxt.parse("好的，我帮你安排。")
        assertTrue(items.isEmpty())
    }
}
