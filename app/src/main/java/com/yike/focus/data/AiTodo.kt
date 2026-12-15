package com.yike.focus.data

/**
 * 从 AI 的回复里挑出「像待办」的行再解析。
 * 聊天回复整段丢给 TodoTxt.parse 会把解释文字也变成待办，所以：
 * - 去掉 ``` 代码围栏、列表符号
 * - 只保留带 todo.txt 标记的行（(A) 优先级 / +项目 / @上下文 / key:value）
 * - 一行都没有就返回空，界面上也就不会出现「导入」按钮
 */
object AiTodo {

    private val fenceRe = Regex("""^\s*```.*$""")
    private val bulletRe = Regex("""^\s*(?:[-*•]|\d+[.、)])\s+""")
    // 同理，只认这四个扩展键；否则「明天 23:00 睡觉」这种普通句子也会被当成待办行
    private val markerRe = Regex("""(^|\s)(\([A-D]\)|\+[^\s+]+|@[^\s@]+|(?:due|dur|rounds|mode):[^\s:]+)""")

    fun extract(reply: String): List<TodoTxt.Item> {
        val lines = reply.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() && !fenceRe.matches(it) }
            .map { bulletRe.replace(it, "").trim() }
            .filter { markerRe.containsMatchIn(it) }
        if (lines.isEmpty()) return emptyList()
        return TodoTxt.parse(lines.joinToString("\n"))
    }
}
