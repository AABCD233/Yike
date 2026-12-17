package com.yike.focus.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * 给 AI 助手用的「工具」：查/建/改/删待办、看统计、建定时提醒。
 * 这里只管 schema 与执行；「改/删要弹确认」「删完 10 秒可撤销」由界面负责。
 */
object AiTools {

    /** 一次工具定义（parameters 是 JSON Schema） */
    class Spec(val name: String, val description: String, val parameters: JSONObject)

    /** 可撤销操作：界面弹条，10 秒内可点撤销 */
    data class Undo(val message: String, val run: () -> Unit)

    const val MAX_ROUNDS = 4

    private fun schema(required: List<String>, props: JSONObject): JSONObject =
        JSONObject().put("type", "object").put("properties", props)
            .put("required", JSONArray(required))

    private fun p(type: String, desc: String): JSONObject =
        JSONObject().put("type", type).put("description", desc)

    private fun pEnum(type: String, desc: String, values: List<String>): JSONObject =
        JSONObject().put("type", type).put("description", desc).put("enum", JSONArray(values))

    fun specs(): List<Spec> = listOf(
        Spec(
            "list_todos",
            "查看用户的待办（返回 id、标题、象限、时长、轮数、所属清单、今天是否已完成）。改或删之前先用它拿到 id。",
            schema(
                emptyList(),
                JSONObject().put(
                    "filter",
                    pEnum("string", "all=全部（默认）；today=今天要做的；undone=还没完成的", listOf("all", "today", "undone"))
                )
            ),
        ),
        Spec(
            "create_todo",
            "新建一条待办。",
            schema(
                listOf("title"),
                JSONObject()
                    .put("title", p("string", "待办标题"))
                    .put("quadrant", p("integer", "四象限：0 重要紧急 / 1 重要不紧急 / 2 不重要紧急 / 3 不重要不紧急，默认 3"))
                    .put("kind", pEnum("string", "类型：normal 普通番茄钟（默认）/ goal 定目标 / habit 养习惯", listOf("normal", "goal", "habit")))
                    .put("minutes", p("integer", "每次专注多少分钟，默认 25"))
                    .put("rounds", p("integer", "每个循环几轮，默认 4"))
                    .put("total_rounds", p("integer", "总共要完成几轮才算完成，0=不限（默认 0）"))
                    .put("target_hours", p("number", "kind=goal 时的目标总小时数"))
                    .put("daily_min", p("integer", "kind=habit 时每天目标分钟数"))
                    .put("set", p("string", "要放进哪个清单（写清单名，可以不填）"))
            ),
        ),
        Spec(
            "update_todo",
            "修改一条待办（只改你传的字段）。",
            schema(
                listOf("id"),
                JSONObject()
                    .put("id", p("integer", "待办 id（先用 list_todos 查）"))
                    .put("title", p("string", "新标题"))
                    .put("quadrant", p("integer", "新象限 0-3"))
                    .put("minutes", p("integer", "新的每次专注分钟数"))
                    .put("rounds", p("integer", "新的循环轮数"))
                    .put("total_rounds", p("integer", "新的总轮数（0=不限）"))
                    .put("note", p("string", "备注"))
            ),
        ),
        Spec(
            "delete_todo",
            "删除一条待办（会先让用户确认，删掉后 10 秒内可撤销）。",
            schema(listOf("id"), JSONObject().put("id", p("integer", "待办 id（先用 list_todos 查）"))),
        ),
        Spec(
            "query_stats",
            "查看专注统计数据（总时长、次数、每天分布、按待办排行、连续天数）。",
            schema(
                emptyList(),
                JSONObject().put("days", p("integer", "看最近多少天，默认 7，最多 365"))
            ),
        ),
        Spec(
            "list_reminders",
            "查看用户设置的「AI 定时提醒」（到点会发一条通知，内容由你写）。",
            schema(emptyList(), JSONObject()),
        ),
        Spec(
            "create_reminder",
            "新建一条「AI 定时提醒」：到点会把你传的 prompt 发给 AI，AI 写的几句话直接变成一条通知。",
            schema(
                listOf("name", "prompt", "hour", "minute"),
                JSONObject()
                    .put("name", p("string", "提醒的名字（显示在通知标题）"))
                    .put("prompt", p("string", "到点要发给 AI 的提示词，比如「用一句话提醒我今天最重要的一件事」；AI 会结合对话看，不用写太长"))
                    .put("hour", p("integer", "小时 0-23"))
                    .put("minute", p("integer", "分钟 0-59"))
                    .put("repeat", pEnum("string", "重复方式：DAILY 每天（默认）/ WEEKLY 每周指定几天 / ONCE 只一次", listOf("DAILY", "WEEKLY", "ONCE")))
                    .put("days", p("string", "repeat=WEEKLY 时用：1=周一…7=周日，逗号分隔，如 1,3,5"))
                    .put("date", p("string", "repeat=ONCE 时用：yyyy-MM-dd"))
            ),
        ),
        Spec(
            "delete_reminder",
            "删除一条 AI 定时提醒。",
            schema(listOf("id"), JSONObject().put("id", p("integer", "提醒 id，先用 list_reminders 查"))),
        ),
    )

    /** 删除/修改必须先弹确认；其余直接执行 */
    fun needsConfirm(name: String): Boolean = name == "delete_todo" || name == "update_todo"

    /** 给用户看的确认/说明文案 */
    fun describe(name: String, args: JSONObject): String = when (name) {
        "delete_todo" -> {
            val t = TodoStore.todo(args.optLong("id"))
            if (t != null) "删除待办「${t.title}」" else "删除 id=${args.optLong("id")} 的待办"
        }
        "update_todo" -> {
            val t = TodoStore.todo(args.optLong("id"))
            val changes = buildList {
                if (args.has("title")) add("标题改为「${args.optString("title")}」")
                if (args.has("quadrant")) add("象限改为 ${args.optInt("quadrant")}")
                if (args.has("minutes")) add("时长改为 ${args.optInt("minutes")} 分钟")
                if (args.has("rounds")) add("轮数改为 ${args.optInt("rounds")}")
                if (args.has("total_rounds")) add("总轮数改为 ${args.optInt("total_rounds")}")
                if (args.has("note")) add("备注改为「${args.optString("note")}」")
            }
            val who = if (t != null) "「${t.title}」" else "id=${args.optLong("id")}"
            if (changes.isEmpty()) "修改待办 $who" else "修改待办 $who：${changes.joinToString("，")}"
        }
        else -> name
    }

    /** 执行一个工具调用；返回给模型看的结果文本 + 可撤销操作 */
    fun execute(name: String, args: JSONObject): Pair<String, Undo?> = when (name) {
        "list_todos" -> listTodos(args) to null
        "create_todo" -> createTodo(args)
        "update_todo" -> updateTodo(args)
        "delete_todo" -> deleteTodo(args)
        "query_stats" -> queryStats(args) to null
        "list_reminders" -> listReminders() to null
        "create_reminder" -> createReminder(args)
        "delete_reminder" -> deleteReminder(args)
        else -> errorJson("未知工具：$name") to null
    }

    private fun errorJson(msg: String, extra: JSONObject.() -> Unit = {}): String =
        JSONObject().put("ok", false).put("error", msg).apply(extra).toString()

    private fun doneJson(extra: JSONObject.() -> Unit = {}): String =
        JSONObject().put("ok", true).apply(extra).toString()

    // ---------- 待办 ----------

    private fun listTodos(args: JSONObject): String {
        val filter = args.optString("filter", "all")
        val today = LocalDate.now()
        val sets = TodoStore.todoSets().associate { it.id to it.name }
        val todayStats = TodoStore.todayStatsByTodo()
        val arr = JSONArray()
        var n = 0
        for (t in TodoStore.todos()) {
            val secs = todayStats[t.id]?.first ?: 0
            val cnt = todayStats[t.id]?.second ?: 0
            val doneToday = FocusFlow.isDone(t) || TodoListLogic.isHabitDone(t, secs, cnt)
            if (filter == "today" && !Repeat.scheduledOn(t, today)) continue
            if (filter == "undone" && doneToday) continue
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("quadrant", t.quadrant)
                    .put("kind", t.kind.name.lowercase())
                    .put("minutes", t.durationMin)
                    .put("rounds", t.rounds)
                    .put("total_rounds", t.totalRounds)
                    .put("set", sets[t.setId] ?: "")
                    .put("done_today", doneToday)
            )
            if (++n >= 80) break
        }
        return JSONObject().put("ok", true).put("count", n).put("todos", arr).toString()
    }

    private fun createTodo(args: JSONObject): Pair<String, Undo?> {
        val title = args.optString("title").trim()
        if (title.isEmpty()) return errorJson("title 不能为空") to null
        val kind = when (args.optString("kind", "normal").lowercase()) {
            "goal" -> TodoKind.GOAL
            "habit" -> TodoKind.HABIT
            else -> TodoKind.NORMAL
        }
        val setName = args.optString("set").trim()
        val setId = if (setName.isEmpty()) null else
            TodoStore.todoSets().firstOrNull {
                it.name.equals(setName, ignoreCase = true) || it.name.contains(setName)
            }?.id
        val todo = Todo(
            title = title,
            kind = kind,
            quadrant = args.optInt("quadrant", 3).coerceIn(0, 3),
            durationMin = args.optInt("minutes", 25).coerceIn(1, 600),
            rounds = args.optInt("rounds", 4).coerceIn(1, 50),
            totalRounds = args.optInt("total_rounds", 0).coerceIn(0, 999),
            targetHours = args.optDouble("target_hours", 0.0).toFloat(),
            dailyMin = args.optInt("daily_min", 0).coerceAtLeast(0),
            setId = setId,
        )
        val id = TodoStore.insertTodo(todo)
        if (id <= 0) return errorJson("写入数据库失败") to null
        val extra = if (setName.isNotEmpty() && setId == null) "（清单「$setName」没找到，已放到默认列表）" else ""
        return doneJson { put("id", id); put("title", title); put("note", "已创建$extra") } to
            Undo("已创建待办「$title」") { TodoStore.deleteTodo(id) }
    }

    private fun updateTodo(args: JSONObject): Pair<String, Undo?> {
        val id = args.optLong("id", 0L)
        val old = TodoStore.todo(id) ?: return errorJson("找不到 id=$id 的待办，先 list_todos 看一下") to null
        var t = old
        if (args.has("title")) {
            val nt = args.optString("title").trim()
            if (nt.isNotEmpty()) t = t.copy(title = nt)
        }
        if (args.has("quadrant")) t = t.copy(quadrant = args.optInt("quadrant").coerceIn(0, 3))
        if (args.has("minutes")) t = t.copy(durationMin = args.optInt("minutes").coerceIn(1, 600))
        if (args.has("rounds")) t = t.copy(rounds = args.optInt("rounds").coerceIn(1, 50))
        if (args.has("total_rounds")) t = t.copy(totalRounds = args.optInt("total_rounds").coerceIn(0, 999))
        if (args.has("note")) t = t.copy(note = args.optString("note"))
        TodoStore.updateTodo(t)
        return doneJson { put("id", id); put("title", t.title) } to
            Undo("已修改待办「${old.title}」") { TodoStore.updateTodo(old) }
    }

    private fun deleteTodo(args: JSONObject): Pair<String, Undo?> {
        val id = args.optLong("id", 0L)
        val old = TodoStore.todo(id) ?: return errorJson("找不到 id=$id 的待办，先 list_todos 看一下") to null
        TodoStore.deleteTodo(id)
        return doneJson { put("id", id); put("title", old.title) } to
            Undo("已删除待办「${old.title}」") { TodoStore.restoreTodo(old) }
    }

    private fun queryStats(args: JSONObject): String {
        val days = args.optInt("days", 7).coerceIn(1, 365)
        val today = LocalDate.now()
        val from = today.minusDays(days - 1L)
        val fromMs = TodoStore.dayStartMillis(from)
        val toMs = TodoStore.dayEndMillis(today)
        val sum = TodoStore.summary(fromMs, toMs)
        val perTodo = JSONArray()
        TodoStore.secondsByTitle(fromMs, toMs).take(8).forEach { (title, sec) ->
            perTodo.put(JSONObject().put("title", title).put("minutes", sec / 60))
        }
        val daily = JSONArray()
        TodoStore.dailySeconds(days).forEach { (d, sec) ->
            daily.put(JSONObject().put("date", d.toString()).put("minutes", sec / 60))
        }
        return JSONObject()
            .put("ok", true)
            .put("days", days)
            .put("total_minutes", sum.seconds / 60)
            .put("sessions", sum.count)
            .put("streak_days", TodoStore.streakDays())
            .put("by_todo", perTodo)
            .put("by_day", daily)
            .toString()
    }

    // ---------- AI 定时提醒 ----------

    private fun listReminders(): String {
        val arr = JSONArray()
        AiReminders.all().forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("name", r.name)
                    .put("prompt", r.prompt)
                    .put("time", "%02d:%02d".format(r.hour, r.minute))
                    .put("repeat", r.repeat)
                    .put("days", r.days)
                    .put("date", r.date ?: "")
                    .put("enabled", r.enabled)
            )
        }
        return JSONObject().put("ok", true).put("count", arr.length()).put("reminders", arr).toString()
    }

    private fun createReminder(args: JSONObject): Pair<String, Undo?> {
        val name = args.optString("name").trim().ifEmpty { "AI 提醒" }
        val prompt = args.optString("prompt").trim()
        if (prompt.isEmpty()) return errorJson("prompt 不能为空（到点要发给 AI 的提示词）") to null
        val hour = args.optInt("hour", 8).coerceIn(0, 23)
        val minute = args.optInt("minute", 0).coerceIn(0, 59)
        val repeat = when (args.optString("repeat", "DAILY").uppercase()) {
            "WEEKLY" -> "WEEKLY"
            "ONCE" -> "ONCE"
            else -> "DAILY"
        }
        val days = args.optString("days").trim()
        val today = LocalDate.now()
        var date = args.optString("date").trim().ifEmpty { null }
        if (repeat == "WEEKLY" && days.isBlank()) return errorJson("repeat=WEEKLY 要填 days，例如 1,3,5") to null
        if (repeat == "ONCE") {
            // 模型常常看不到当前时间，日期填错（甚至填到过去）就会永远不响 —— 这里兜一下
            if (date == null) date = today.toString()
            val parsed = runCatching { LocalDate.parse(date) }.getOrNull()
                ?: return errorJson("date 格式不对，要用 yyyy-MM-dd，今天是 $today") to null
            if (parsed.isBefore(today)) {
                return errorJson("date=$date 已经过去了，今天是 $today，请用今天的日期或更晚的") to null
            }
        }
        val saved = AiReminders.upsert(
            AiReminders.Item(
                name = name,
                prompt = prompt,
                hour = hour,
                minute = minute,
                repeat = repeat,
                days = days,
                date = date,
            )
        )
        return doneJson {
            put("id", saved.id)
            put("name", saved.name)
            put("time", "%02d:%02d".format(hour, minute))
        } to Undo("已新建 AI 提醒「$name」") { AiReminders.delete(saved.id) }
    }

    private fun deleteReminder(args: JSONObject): Pair<String, Undo?> {
        val id = args.optLong("id", 0L)
        val old = AiReminders.all().firstOrNull { it.id == id }
            ?: return errorJson("找不到 id=$id 的提醒") to null
        AiReminders.delete(id)
        return doneJson { put("id", id); put("name", old.name) } to
            Undo("已删除 AI 提醒「${old.name}」") { AiReminders.upsert(old) }
    }
}
