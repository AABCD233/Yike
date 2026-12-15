package com.yike.focus.data

import java.time.LocalDate

/**
 * todo.txt 导入：一行一个任务。
 * 支持 `(A)` 优先级 → 四象限、创建日期、`+项目`、`@上下文`、`key:value`。
 * 一刻扩展：dur（分钟）/ rounds（轮数）/ mode（COUNTDOWN/COUNTUP/NONE）。
 */
object TodoTxt {

    data class Item(
        val raw: String,
        val title: String,
        val quadrant: Int,
        val project: String?,
        val note: String,
        val mode: TimerMode = TimerMode.COUNTDOWN,
        val durationMin: Int = 25,
        val totalRounds: Int = 2,
        val endDate: String? = null,
        val completed: Boolean = false,
    )

    private val dateRe = Regex("""^(\d{4}-\d{2}-\d{2})$""")
    private val prioRe = Regex("""^\(([A-Z])\)\s*""")
    // 只认我们自己的四个扩展键。原来用 \b\w+:[^\s:]+ 会把标题里的时间一起吃掉：
    // 「(B) 每晚23:00前上床并放下手机」→ 标题只剩「每晚」，甚至被当成空行丢掉。
    private val tokenRe = Regex("""(\+[^\s+]+|@[^\s@]+|(?:due|dur|rounds|mode):[^\s:]+)""")

    fun parse(text: String): List<Item> = text.lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .mapNotNull { parseLine(it) }
        .toList()

    fun parseLine(line: String): Item? {
        var rest = line
        val completed = rest.startsWith("x ")
        if (completed) rest = rest.removePrefix("x ").trim()

        var priority: Char? = null
        prioRe.find(rest)?.let {
            priority = it.groupValues[1][0]
            rest = rest.substring(it.range.last + 1)
        }

        // 完成行：完成日期在前，创建日期在后（这里只跳过一个日期）
        var createdDate: String? = null
        dateRe.find(rest.substringBefore(' '))?.let {
            createdDate = it.groupValues[1]
            rest = rest.removePrefix(it.value).trim()
        }
        // 完成行是「x 完成日期 (A) 描述」，日期后面还可能跟着优先级
        prioRe.find(rest)?.let {
            if (priority == null) priority = it.groupValues[1][0]
            rest = rest.substring(it.range.last + 1)
        }

        val tokens = tokenRe.findAll(rest).toList()
        val project = tokens.firstOrNull { it.value.startsWith("+") }?.value?.removePrefix("+")
        val context = tokens.filter { it.value.startsWith("@") }
            .joinToString(" ") { it.value.removePrefix("@") }
        var due: String? = null
        var duration: Int? = null
        var rounds: Int? = null
        var mode: TimerMode? = null
        tokens.forEach { t ->
            val v = t.value
            when {
                v.startsWith("due:") -> due = v.removePrefix("due:").takeIf { d ->
                    runCatching { LocalDate.parse(d) }.isSuccess
                }
                v.startsWith("dur:") -> duration = v.removePrefix("dur:").toIntOrNull()
                v.startsWith("rounds:") -> rounds = v.removePrefix("rounds:").toIntOrNull()
                v.startsWith("mode:") -> mode = when (v.removePrefix("mode:").uppercase()) {
                    "COUNTUP" -> TimerMode.COUNTUP
                    "NONE" -> TimerMode.NONE
                    "COUNTDOWN" -> TimerMode.COUNTDOWN
                    else -> null
                }
            }
        }

        val title = rest.replace(tokenRe, "").replace(Regex("""\s{2,}"""), " ").trim()
        if (title.isBlank()) return null

        val quadrant = when (priority) {
            'A' -> 0
            'B' -> 1
            'C' -> 2
            else -> 3
        }

        val noteParts = buildList {
            if (createdDate != null) add("创建于 $createdDate")
            if (context.isNotBlank()) add(context)
        }

        return Item(
            raw = line,
            title = title,
            quadrant = quadrant,
            project = project,
            note = noteParts.joinToString(" · "),
            mode = mode ?: TimerMode.COUNTDOWN,
            durationMin = duration?.takeIf { it in 1..600 } ?: 25,
            totalRounds = rounds?.takeIf { it in 1..99 } ?: 2,
            endDate = due,
            completed = completed,
        )
    }

    /** 生成 todo.txt 文本（纯函数，方便单测） */
    fun exportLines(
        todos: List<Todo>,
        setNames: Map<Long, String>,
        doneIds: Set<Long> = emptySet(),
        today: LocalDate = LocalDate.now(),
    ): List<String> {
        val priority = listOf("A", "B", "C", "D")
        return todos.map { todo ->
            val done = todo.id in doneIds
            buildString {
                if (done) append("x ").append(today).append(' ')
                append("(").append(priority[todo.quadrant.coerceIn(0, 3)]).append(") ")
                append(todo.title)
                todo.setId?.let { id -> setNames[id]?.let { append(" +").append(it) } }
                todo.endDate?.let { append(" due:").append(it) }
                if (todo.timerMode != TimerMode.COUNTDOWN || todo.durationMin != 25) {
                    append(" dur:").append(todo.durationMin)
                }
                if (todo.totalRounds > 0 && todo.totalRounds != 2) {
                    append(" rounds:").append(todo.totalRounds)
                }
                if (todo.timerMode != TimerMode.COUNTDOWN) {
                    append(" mode:").append(todo.timerMode.name)
                }
            }
        }
    }

    /** 导出全部待办为 todo.txt */
    fun export(): String {
        val names = TodoStore.todoSets().associate { it.id to it.name }
        val todos = TodoStore.todos()
        // 一次查完今天所有待办的秒数/次数，以前每条待办要查两次库
        val todayStats = TodoStore.todayStatsByTodo()
        val doneIds = todos.filter { t ->
            val stat = todayStats[t.id]
            FocusFlow.isDone(t) || TodoListLogic.isHabitDone(
                t, stat?.first ?: 0, stat?.second ?: 0,
            )
        }.map { it.id }.toSet()
        return exportLines(todos, names, doneIds).joinToString("\n")
    }

    /** 真正写入数据库；已存在的清单按名称合并。返回导入条数 */
    fun import(items: List<Item>): Int {
        val existingSets = TodoStore.todoSets().associateBy { it.name }.toMutableMap()
        var count = 0
        items.forEach { item ->
            val setName = item.project
            val setId = if (setName.isNullOrBlank()) null else {
                existingSets[setName]?.id
                    ?: TodoStore.insertTodoSet(TodoSet(name = setName)).also { id ->
                        // 必须回写：否则同名的每一行都会新建一个清单
                        existingSets[setName] = TodoSet(id = id, name = setName)
                    }
            }
            TodoStore.insertTodo(
                Todo(
                    title = item.title,
                    kind = TodoKind.NORMAL,
                    timerMode = item.mode,
                    durationMin = item.durationMin,
                    totalRounds = if (item.mode == TimerMode.COUNTDOWN) item.totalRounds else 0,
                    note = item.note,
                    endDate = item.endDate,
                    quadrant = item.quadrant,
                    setId = setId,
                )
            )
            count++
        }
        return count
    }
}
