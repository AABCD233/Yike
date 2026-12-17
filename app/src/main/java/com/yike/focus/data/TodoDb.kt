package com.yike.focus.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val DB_NAME = "yike.db"
private const val DB_VERSION = 13
private val DAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

class TodoDb(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE todo_set(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                color INTEGER NOT NULL DEFAULT 0,
                sort_order INTEGER NOT NULL DEFAULT 0,
                rest_min INTEGER NOT NULL DEFAULT 5,
                long_rest_min INTEGER NOT NULL DEFAULT 15,
                auto_next INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE todo(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                kind TEXT NOT NULL DEFAULT 'NORMAL',
                timer_mode TEXT NOT NULL DEFAULT 'COUNTDOWN',
                duration_min INTEGER NOT NULL DEFAULT 25,
                set_id INTEGER,
                target_hours REAL NOT NULL DEFAULT 0,
                start_date TEXT,
                end_date TEXT,
                daily_min INTEGER NOT NULL DEFAULT 0,
                note TEXT NOT NULL DEFAULT '',
                sort_order INTEGER NOT NULL DEFAULT 0,
                quadrant INTEGER NOT NULL DEFAULT 3,
                created_at INTEGER NOT NULL DEFAULT 0,
                bg_path TEXT,
                break_min INTEGER NOT NULL DEFAULT 5,
                long_break_min INTEGER NOT NULL DEFAULT 15,
                rounds INTEGER NOT NULL DEFAULT 4,
                reminder_enabled INTEGER NOT NULL DEFAULT 0,
                reminder_hour INTEGER NOT NULL DEFAULT 8,
                reminder_minute INTEGER NOT NULL DEFAULT 0,
                total_rounds INTEGER NOT NULL DEFAULT 0,
                habit_per_week INTEGER NOT NULL DEFAULT 0,
                repeat_type TEXT NOT NULL DEFAULT 'NONE',
                repeat_days TEXT NOT NULL DEFAULT '',
                repeat_interval INTEGER NOT NULL DEFAULT 1,
                repeat_end TEXT NOT NULL DEFAULT 'NEVER',
                repeat_end_date TEXT,
                repeat_end_count INTEGER NOT NULL DEFAULT 0,
                repeat_done_count INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE session(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                todo_id INTEGER,
                title TEXT NOT NULL DEFAULT '',
                start_ts INTEGER NOT NULL,
                end_ts INTEGER NOT NULL,
                seconds INTEGER NOT NULL,
                kind TEXT NOT NULL DEFAULT 'focus',
                abandoned INTEGER NOT NULL DEFAULT 0,
                manual INTEGER NOT NULL DEFAULT 0,
                note TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_session_start ON session(start_ts)")
        db.execSQL("CREATE INDEX idx_todo_set ON todo(set_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 9) {
            // 9 只是占位版本号，没有结构变化
        }
        if (oldVersion < 12) {
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN quadrant INTEGER NOT NULL DEFAULT 3") }
        }
        if (oldVersion < 11) {
            // 10 版新建的库里缺这几列（建表语句漏了），这里补齐；已存在的会报错，忽略即可
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_type TEXT NOT NULL DEFAULT 'NONE'") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_days TEXT NOT NULL DEFAULT ''") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_interval INTEGER NOT NULL DEFAULT 1") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_end TEXT NOT NULL DEFAULT 'NEVER'") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_end_date TEXT") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_end_count INTEGER NOT NULL DEFAULT 0") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_done_count INTEGER NOT NULL DEFAULT 0") }
        }
        if (oldVersion < 10) {
            runCatching { db.execSQL("ALTER TABLE session ADD COLUMN manual INTEGER NOT NULL DEFAULT 0") }
        }
        if (oldVersion < 13) {
            runCatching { db.execSQL("ALTER TABLE session ADD COLUMN note TEXT NOT NULL DEFAULT ''") }
        }
        // 只做加列，不重建表：重建会把用户已有的待办和记录全清掉
        if (oldVersion < 2) {
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN bg_path TEXT") }
        }
        if (oldVersion < 3) {
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN break_min INTEGER NOT NULL DEFAULT 5") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN long_break_min INTEGER NOT NULL DEFAULT 15") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN rounds INTEGER NOT NULL DEFAULT 4") }
        }
        if (oldVersion < 8) {
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_type TEXT NOT NULL DEFAULT 'NONE'") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_days TEXT NOT NULL DEFAULT ''") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_interval INTEGER NOT NULL DEFAULT 1") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_end TEXT NOT NULL DEFAULT 'NEVER'") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_end_date TEXT") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_end_count INTEGER NOT NULL DEFAULT 0") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN repeat_done_count INTEGER NOT NULL DEFAULT 0") }
        }
        if (oldVersion < 7) {
            runCatching { db.execSQL("ALTER TABLE todo_set ADD COLUMN rest_min INTEGER NOT NULL DEFAULT 5") }
            runCatching { db.execSQL("ALTER TABLE todo_set ADD COLUMN long_rest_min INTEGER NOT NULL DEFAULT 15") }
            runCatching { db.execSQL("ALTER TABLE todo_set ADD COLUMN auto_next INTEGER NOT NULL DEFAULT 0") }
        }
        if (oldVersion < 6) {
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN habit_per_week INTEGER NOT NULL DEFAULT 0") }
        }
        if (oldVersion < 5) {
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN total_rounds INTEGER NOT NULL DEFAULT 0") }
        }
        if (oldVersion < 4) {
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN reminder_enabled INTEGER NOT NULL DEFAULT 0") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN reminder_hour INTEGER NOT NULL DEFAULT 8") }
            runCatching { db.execSQL("ALTER TABLE todo ADD COLUMN reminder_minute INTEGER NOT NULL DEFAULT 0") }
        }
    }
}

/** 所有读写都走这里，UI 层不直接碰 SQL。 */
object TodoStore {

    /** 数据变更版本号：任何增删改都会 +1，界面观察它来刷新（AI 在别的页面改了待办也能同步） */
    val version = androidx.compose.runtime.mutableIntStateOf(0)
    private fun bump() { version.value++ }

    @Volatile
    private var helper: TodoDb? = null

    fun init(context: Context) {
        if (helper == null) {
            synchronized(this) {
                if (helper == null) helper = TodoDb(context.applicationContext)
            }
        }
    }

    private val db: SQLiteDatabase
        get() = requireNotNull(helper) { "TodoStore.init() 未调用" }.writableDatabase


    fun dayKey(date: LocalDate = LocalDate.now()): String = date.format(DAY_FMT)

    fun dayStartMillis(date: LocalDate = LocalDate.now()): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun dayEndMillis(date: LocalDate = LocalDate.now()): Long =
        date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    // ---------- 待办 ----------

    fun todos(setId: Long? = null): List<Todo> {
        val where = if (setId == null) null else "set_id = ?"
        val args = if (setId == null) null else arrayOf(setId.toString())
        val out = mutableListOf<Todo>()
        db.query("todo", null, where, args, null, null, "sort_order ASC, id ASC").use { c ->
            while (c.moveToNext()) out += mapTodo(c)
        }
        return out
    }

    /** 单条待办：以前是全表扫一遍再 firstOrNull，计时/统计高频路径上很浪费 */
    fun todo(id: Long): Todo? =
        db.query("todo", null, "id = ?", arrayOf(id.toString()), null, null, null).use { c ->
            if (c.moveToFirst()) mapTodo(c) else null
        }

    private fun mapTodo(c: android.database.Cursor): Todo =
        Todo(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            title = c.getString(c.getColumnIndexOrThrow("title")),
            kind = runCatching {
                TodoKind.valueOf(c.getString(c.getColumnIndexOrThrow("kind")))
            }.getOrDefault(TodoKind.NORMAL),
            timerMode = runCatching {
                TimerMode.valueOf(c.getString(c.getColumnIndexOrThrow("timer_mode")))
            }.getOrDefault(TimerMode.COUNTDOWN),
            durationMin = c.getInt(c.getColumnIndexOrThrow("duration_min")),
            setId = c.isNull(c.getColumnIndexOrThrow("set_id"))
                .let { if (it) null else c.getLong(c.getColumnIndexOrThrow("set_id")) },
            targetHours = c.getFloat(c.getColumnIndexOrThrow("target_hours")),
            startDate = c.getString(c.getColumnIndexOrThrow("start_date")),
            endDate = c.getString(c.getColumnIndexOrThrow("end_date")),
            dailyMin = c.getInt(c.getColumnIndexOrThrow("daily_min")),
            note = c.getString(c.getColumnIndexOrThrow("note")),
            sortOrder = c.getInt(c.getColumnIndexOrThrow("sort_order")),
            quadrant = c.getInt(c.getColumnIndexOrThrow("quadrant")),
            createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
            bgPath = if (c.isNull(c.getColumnIndexOrThrow("bg_path"))) null
            else c.getString(c.getColumnIndexOrThrow("bg_path")),
            breakMin = c.getInt(c.getColumnIndexOrThrow("break_min")),
            longBreakMin = c.getInt(c.getColumnIndexOrThrow("long_break_min")),
            rounds = c.getInt(c.getColumnIndexOrThrow("rounds")),
            reminderEnabled = c.getInt(c.getColumnIndexOrThrow("reminder_enabled")) != 0,
            reminderHour = c.getInt(c.getColumnIndexOrThrow("reminder_hour")),
            reminderMinute = c.getInt(c.getColumnIndexOrThrow("reminder_minute")),
            totalRounds = c.getInt(c.getColumnIndexOrThrow("total_rounds")),
            habitPerWeek = c.getInt(c.getColumnIndexOrThrow("habit_per_week")),
            repeatType = runCatching {
                RepeatType.valueOf(c.getString(c.getColumnIndexOrThrow("repeat_type")))
            }.getOrDefault(RepeatType.NONE),
            repeatDays = c.getString(c.getColumnIndexOrThrow("repeat_days")) ?: "",
            repeatInterval = c.getInt(c.getColumnIndexOrThrow("repeat_interval")).coerceAtLeast(1),
            repeatEnd = runCatching {
                RepeatEnd.valueOf(c.getString(c.getColumnIndexOrThrow("repeat_end")))
            }.getOrDefault(RepeatEnd.NEVER),
            repeatEndDate = if (c.isNull(c.getColumnIndexOrThrow("repeat_end_date"))) null
            else c.getString(c.getColumnIndexOrThrow("repeat_end_date")),
            repeatEndCount = c.getInt(c.getColumnIndexOrThrow("repeat_end_count")),
            repeatDoneCount = c.getInt(c.getColumnIndexOrThrow("repeat_done_count")),
        )

    private fun todoValues(todo: Todo): ContentValues = ContentValues().apply {
            put("title", todo.title)
            put("kind", todo.kind.name)
            put("timer_mode", todo.timerMode.name)
            put("duration_min", todo.durationMin)
            if (todo.setId != null) put("set_id", todo.setId) else putNull("set_id")
            put("target_hours", todo.targetHours)
            put("start_date", todo.startDate)
            put("end_date", todo.endDate)
            put("daily_min", todo.dailyMin)
            put("note", todo.note)
            // 新建待办排到同组末尾，避免大量 0 导致排序不稳定
            put("sort_order", if (todo.sortOrder != 0) todo.sortOrder else nextSortOrder(todo.setId))
            put("quadrant", todo.quadrant)
            put("created_at", todo.createdAt)
            if (todo.bgPath != null) put("bg_path", todo.bgPath) else putNull("bg_path")
            put("break_min", todo.breakMin)
            put("long_break_min", todo.longBreakMin)
            put("rounds", todo.rounds)
            put("reminder_enabled", if (todo.reminderEnabled) 1 else 0)
            put("reminder_hour", todo.reminderHour)
            put("reminder_minute", todo.reminderMinute)
            put("repeat_type", todo.repeatType.name)
            put("repeat_days", todo.repeatDays)
            put("repeat_interval", todo.repeatInterval)
            put("repeat_end", todo.repeatEnd.name)
            put("repeat_end_date", todo.repeatEndDate)
            put("repeat_end_count", todo.repeatEndCount)
            put("repeat_done_count", todo.repeatDoneCount)
            put("total_rounds", todo.totalRounds)
            put("habit_per_week", todo.habitPerWeek)
    }

    fun insertTodo(todo: Todo): Long {
        val id = db.insert("todo", null, todoValues(todo))
        bump()
        return id
    }

    /** 撤销删除：按原 id 写回（AI 删掉待办后 10 秒内可恢复） */
    fun restoreTodo(todo: Todo): Long {
        val v = todoValues(todo).apply { put("id", todo.id) }
        val id = db.insert("todo", null, v)
        bump()
        return id
    }

    fun updateTodo(todo: Todo) {
        val values = ContentValues().apply {
            put("title", todo.title)
            put("kind", todo.kind.name)
            put("timer_mode", todo.timerMode.name)
            put("duration_min", todo.durationMin)
            if (todo.setId != null) put("set_id", todo.setId) else putNull("set_id")
            put("target_hours", todo.targetHours)
            put("start_date", todo.startDate)
            put("end_date", todo.endDate)
            put("daily_min", todo.dailyMin)
            put("note", todo.note)
            // 注意：这里不能像新建那样补末尾序号，否则编辑一条 sort_order=0 的待办会把它排到最后
            if (todo.sortOrder != 0) put("sort_order", todo.sortOrder)
            put("quadrant", todo.quadrant)
            if (todo.bgPath != null) put("bg_path", todo.bgPath) else putNull("bg_path")
            put("break_min", todo.breakMin)
            put("long_break_min", todo.longBreakMin)
            put("rounds", todo.rounds)
            put("reminder_enabled", if (todo.reminderEnabled) 1 else 0)
            put("reminder_hour", todo.reminderHour)
            put("reminder_minute", todo.reminderMinute)
            put("repeat_type", todo.repeatType.name)
            put("repeat_days", todo.repeatDays)
            put("repeat_interval", todo.repeatInterval)
            put("repeat_end", todo.repeatEnd.name)
            put("repeat_end_date", todo.repeatEndDate)
            put("repeat_end_count", todo.repeatEndCount)
            put("repeat_done_count", todo.repeatDoneCount)
            put("total_rounds", todo.totalRounds)
            put("habit_per_week", todo.habitPerWeek)
        }
        db.update("todo", values, "id = ?", arrayOf(todo.id.toString()))
        bump()
    }

    /** 待办页用：在整张列表里移动（跨清单的子待办也一起参与排序） */
    fun moveTodoAll(todo: Todo, up: Boolean) {
        val list = todos().sortedWith(compareBy({ it.sortOrder }, { it.id }))
        val index = list.indexOfFirst { it.id == todo.id }
        if (index < 0) return
        val target = if (up) index - 1 else index + 1
        if (target !in list.indices) return
        list.forEachIndexed { i, t -> updateOrder(t.id, i) }
        val mutable = list.toMutableList()
        val tmp = mutable[index]
        mutable[index] = mutable[target]
        mutable[target] = tmp
        mutable.forEachIndexed { i, t -> updateOrder(t.id, i) }
    }

    fun moveTodo(todo: Todo, up: Boolean) {
        // 只在同一个清单（setId 相同，含未分组）内部移动，避免跨清单乱序
        val group = todos().filter { it.setId == todo.setId }.sortedWith(
            compareBy({ it.sortOrder }, { it.id })
        )
        val index = group.indexOfFirst { it.id == todo.id }
        if (index < 0) return
        val target = if (up) index - 1 else index + 1
        if (target !in group.indices) return

        // 先把组内 sort_order 归一化成 0..n-1，否则大量 0 值并列时「交换」看不出变化
        group.forEachIndexed { i, t -> updateOrder(t.id, i) }

        val list = group.toMutableList()
        val tmp = list[index]
        list[index] = list[target]
        list[target] = tmp
        list.forEachIndexed { i, t -> updateOrder(t.id, i) }
    }

    private fun nextSortOrder(setId: Long?): Int {
        val t = if (setId == null) "set_id IS NULL" else "set_id = $setId"
        db.rawQuery("SELECT COALESCE(MAX(sort_order), -1) + 1 FROM todo WHERE $t", null).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    private fun updateOrder(id: Long, order: Int) {
        val values = ContentValues().apply { put("sort_order", order) }
        db.update("todo", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteTodo(id: Long) {
        db.delete("todo", "id = ?", arrayOf(id.toString()))
        bump()
        // 记录保留：历史统计不该因为删待办而消失
    }

    // ---------- 待办集 ----------

    fun todoSets(): List<TodoSet> {
        val out = mutableListOf<TodoSet>()
        db.query("todo_set", null, null, null, null, null, "sort_order ASC, id ASC").use { c ->
            while (c.moveToNext()) {
                out += TodoSet(
                    id = c.getLong(c.getColumnIndexOrThrow("id")),
                    name = c.getString(c.getColumnIndexOrThrow("name")),
                    color = c.getInt(c.getColumnIndexOrThrow("color")),
                    sortOrder = c.getInt(c.getColumnIndexOrThrow("sort_order")),
                    restMin = c.getInt(c.getColumnIndexOrThrow("rest_min")),
                    longRestMin = c.getInt(c.getColumnIndexOrThrow("long_rest_min")),
                    autoNext = c.getInt(c.getColumnIndexOrThrow("auto_next")) != 0,
                )
            }
        }
        return out
    }

    fun insertTodoSet(set: TodoSet): Long {
        val values = ContentValues().apply {
            put("name", set.name)
            put("color", set.color)
            put("sort_order", set.sortOrder)
            put("rest_min", set.restMin)
            put("long_rest_min", set.longRestMin)
            put("auto_next", if (set.autoNext) 1 else 0)
        }
        return db.insert("todo_set", null, values)
    }

    fun updateTodoSet(set: TodoSet) {
        val values = ContentValues().apply {
            put("name", set.name)
            put("color", set.color)
            put("sort_order", set.sortOrder)
            put("rest_min", set.restMin)
            put("long_rest_min", set.longRestMin)
            put("auto_next", if (set.autoNext) 1 else 0)
        }
        db.update("todo_set", values, "id = ?", arrayOf(set.id.toString()))
    }

    /** 把已有待办挂到某个集上（setId=null 表示移出） */
    fun assignTodoToSet(todoId: Long, setId: Long?) {
        val values = ContentValues().apply {
            if (setId == null) putNull("set_id") else put("set_id", setId)
        }
        db.update("todo", values, "id = ?", arrayOf(todoId.toString()))
    }

    fun renameTodoSet(id: Long, name: String) {
        val values = ContentValues().apply { put("name", name) }
        db.update("todo_set", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteTodoSet(id: Long) {
        db.delete("todo_set", "id = ?", arrayOf(id.toString()))
        val values = ContentValues().apply { putNull("set_id") }
        db.update("todo", values, "set_id = ?", arrayOf(id.toString()))
    }

    /** 每个待办集里有多少待办：一次 GROUP BY 拿完，列表里不用每条查一次 */
    fun todoCountsBySet(): Map<Long, Int> {
        val out = HashMap<Long, Int>()
        db.rawQuery("SELECT set_id, COUNT(*) FROM todo WHERE set_id IS NOT NULL GROUP BY set_id", null).use { c ->
            while (c.moveToNext()) out[c.getLong(0)] = c.getInt(1)
        }
        return out
    }

    fun countTodoInSet(setId: Long): Int {
        db.rawQuery("SELECT COUNT(*) FROM todo WHERE set_id = ?", arrayOf(setId.toString())).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    // ---------- 专注记录 ----------

    fun insertSession(session: FocusSession): Long {
        val values = ContentValues().apply {
            if (session.todoId != null) put("todo_id", session.todoId) else putNull("todo_id")
            put("title", session.title)
            put("start_ts", session.startTs)
            put("end_ts", session.endTs)
            put("seconds", session.seconds)
            put("kind", session.kind)
            put("abandoned", if (session.abandoned) 1 else 0)
            put("manual", if (session.manual) 1 else 0)
            put("note", session.note)
        }
        return db.insert("session", null, values)
    }

    /** 给最近一次记录补一句备注 */
    fun updateSessionNote(id: Long, note: String) {
        db.update("session", ContentValues().apply { put("note", note) }, "id = ?", arrayOf(id.toString()))
    }

    fun deleteSession(id: Long) {
        db.delete("session", "id = ?", arrayOf(id.toString()))
    }

    fun sessionsBetween(from: Long, to: Long, kind: String? = "focus"): List<FocusSession> {
        val where = StringBuilder("start_ts >= ? AND start_ts < ?")
        val args = mutableListOf(from.toString(), to.toString())
        if (kind != null) {
            where.append(" AND kind = ?")
            args += kind
        }
        val out = mutableListOf<FocusSession>()
        db.query(
            "session", null, where.toString(), args.toTypedArray(), null, null, "start_ts ASC"
        ).use { c ->
            while (c.moveToNext()) {
                out += FocusSession(
                    id = c.getLong(c.getColumnIndexOrThrow("id")),
                    todoId = if (c.isNull(c.getColumnIndexOrThrow("todo_id"))) null
                    else c.getLong(c.getColumnIndexOrThrow("todo_id")),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    startTs = c.getLong(c.getColumnIndexOrThrow("start_ts")),
                    endTs = c.getLong(c.getColumnIndexOrThrow("end_ts")),
                    seconds = c.getInt(c.getColumnIndexOrThrow("seconds")),
                    kind = c.getString(c.getColumnIndexOrThrow("kind")),
                    abandoned = c.getInt(c.getColumnIndexOrThrow("abandoned")) != 0,
                    manual = c.getInt(c.getColumnIndexOrThrow("manual")) != 0,
                    note = c.getString(c.getColumnIndex("note")) ?: "",
                )
            }
        }
        return out
    }

    /** 今天某个待办已经专注的次数 */
    fun todayCount(todoId: Long): Int {
        db.rawQuery(
            "SELECT COUNT(*) FROM session WHERE todo_id = ? AND kind='focus' AND abandoned=0 AND start_ts >= ? AND start_ts < ?",
            arrayOf(todoId.toString(), dayStartMillis().toString(), dayEndMillis().toString())
        ).use { c -> return if (c.moveToFirst()) c.getInt(0) else 0 }
    }

    /** 某个待办累计专注秒数（用于「定目标」剩余时长） */
    fun totalSecondsFor(todoId: Long): Int {
        db.rawQuery(
            "SELECT COALESCE(SUM(seconds),0) FROM session WHERE todo_id = ? AND kind='focus' AND abandoned=0",
            arrayOf(todoId.toString())
        ).use { c -> return if (c.moveToFirst()) c.getInt(0) else 0 }
    }

    fun todaySeconds(todoId: Long): Int {
        db.rawQuery(
            "SELECT COALESCE(SUM(seconds),0) FROM session WHERE todo_id = ? AND kind='focus' AND abandoned=0 AND start_ts >= ? AND start_ts < ?",
            arrayOf(todoId.toString(), dayStartMillis().toString(), dayEndMillis().toString())
        ).use { c -> return if (c.moveToFirst()) c.getInt(0) else 0 }
    }

    data class Summary(val count: Int, val seconds: Int, val abandoned: Int)

    fun summary(from: Long, to: Long, kind: String = "focus"): Summary {
        db.rawQuery(
            "SELECT COUNT(*), COALESCE(SUM(seconds),0), COALESCE(SUM(abandoned),0) FROM session WHERE kind = ? AND start_ts >= ? AND start_ts < ?",
            arrayOf(kind, from.toString(), to.toString())
        ).use { c ->
            return if (c.moveToFirst()) Summary(c.getInt(0), c.getInt(1), c.getInt(2))
            else Summary(0, 0, 0)
        }
    }

    /** 按待办标题汇总时长，用于饼图 */
    fun secondsByTitle(from: Long, to: Long): List<Pair<String, Int>> {
        val out = mutableListOf<Pair<String, Int>>()
        db.rawQuery(
            "SELECT title, SUM(seconds) AS s FROM session WHERE kind='focus' AND abandoned=0 AND start_ts >= ? AND start_ts < ? GROUP BY title ORDER BY s DESC",
            arrayOf(from.toString(), to.toString())
        ).use { c ->
            while (c.moveToNext()) out += c.getString(0) to c.getInt(1)
        }
        return out
    }

    /** 每个小时的专注分钟数（0..23） */
    fun hourlyMinutes(from: Long, to: Long): IntArray {
        val arr = IntArray(24)
        db.rawQuery(
            "SELECT start_ts, seconds FROM session WHERE kind='focus' AND abandoned=0 AND start_ts >= ? AND start_ts < ?",
            arrayOf(from.toString(), to.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val ts = c.getLong(0)
                val sec = c.getInt(1)
                val hour = LocalDateTime.ofInstant(
                    java.time.Instant.ofEpochMilli(ts), ZoneId.systemDefault()
                ).hour
                arr[hour] += sec / 60
            }
        }
        return arr
    }

    /** 有专注记录的天数，用来算日均 */
    fun activeDays(): Int {
        db.rawQuery(
            "SELECT COUNT(DISTINCT date(start_ts/1000, 'unixepoch', 'localtime')) FROM session WHERE kind='focus' AND abandoned=0",
            null
        ).use { c -> return if (c.moveToFirst()) c.getInt(0) else 0 }
    }

    /** 连续专注天数（从今天或昨天往前数） */
    fun streakDays(): Int {
        // 以前每天一次 summary() 查询，最坏几千次；现在一次拿到所有有记录的日期
        val days = HashSet<String>()
        db.rawQuery(
            "SELECT DISTINCT date(start_ts/1000,'unixepoch','localtime') FROM session WHERE kind='focus'",
            null
        ).use { c ->
            while (c.moveToNext()) c.getString(0)?.let { days.add(it) }
        }
        if (days.isEmpty()) return 0
        var day = LocalDate.now()
        // 今天还没专注时，从昨天开始数
        if (day.toString() !in days) day = day.minusDays(1)
        var streak = 0
        while (day.toString() in days && streak < 3650) {
            streak++
            day = day.minusDays(1)
        }
        return streak
    }

    /** 每个待办的累计专注秒数（列表里一次查完，不用每张卡片查一次） */
    fun totalSecondsByTodo(): Map<Long, Int> {
        val out = HashMap<Long, Int>()
        db.rawQuery(
            "SELECT todo_id, COALESCE(SUM(seconds),0) FROM session " +
                "WHERE kind='focus' AND abandoned=0 AND todo_id IS NOT NULL GROUP BY todo_id",
            null
        ).use { c ->
            while (c.moveToNext()) out[c.getLong(0)] = c.getInt(1)
        }
        return out
    }

    /** 今天每个待办的 (秒数, 次数)，一次查询——导出 todo.txt 时不用每条查两次 */
    fun todayStatsByTodo(): Map<Long, Pair<Int, Int>> {
        val out = HashMap<Long, Pair<Int, Int>>()
        db.rawQuery(
            "SELECT todo_id, COALESCE(SUM(seconds),0), COUNT(*) FROM session " +
                "WHERE kind='focus' AND abandoned=0 AND start_ts >= ? AND start_ts < ? GROUP BY todo_id",
            arrayOf(dayStartMillis().toString(), dayEndMillis().toString())
        ).use { c ->
            while (c.moveToNext()) out[c.getLong(0)] = c.getInt(1) to c.getInt(2)
        }
        return out
    }


    /** 某个区间的专注统计（用于本周/上周、本月/上月对比） */
    data class PeriodStat(val seconds: Int, val count: Int)

    fun periodStat(from: LocalDate, toExclusive: LocalDate): PeriodStat {
        val s = summary(dayStartMillis(from), dayStartMillis(toExclusive))
        return PeriodStat(s.seconds, s.count)
    }

    /** 本周（周一起）与上周 */
    fun thisWeekStat(): PeriodStat {
        val today = LocalDate.now()
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        return periodStat(monday, monday.plusDays(7))
    }

    fun lastWeekStat(): PeriodStat {
        val today = LocalDate.now()
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        return periodStat(monday.minusDays(7), monday)
    }

    /** 本月与上月 */
    fun thisMonthStat(): PeriodStat {
        val month = LocalDate.now().withDayOfMonth(1)
        return periodStat(month, month.plusMonths(1))
    }

    fun lastMonthStat(): PeriodStat {
        val month = LocalDate.now().withDayOfMonth(1)
        return periodStat(month.minusMonths(1), month)
    }

    /** 最专注的小时（0-23），没有记录时返回 null */
    fun bestHour(days: Int = 30): Int? {
        val from = LocalDate.now().minusDays((days - 1).toLong())
        val buckets = IntArray(24)
        db.rawQuery(
            "SELECT start_ts, seconds FROM session WHERE kind='focus' AND abandoned=0 AND start_ts >= ?",
            arrayOf(dayStartMillis(from).toString()),
        ).use { c ->
            while (c.moveToNext()) {
                val cal = java.util.Calendar.getInstance()
                cal.timeInMillis = c.getLong(0)
                buckets[cal.get(java.util.Calendar.HOUR_OF_DAY)] += c.getInt(1)
            }
        }
        val best = buckets.indices.maxByOrNull { buckets[it] } ?: return null
        return if (buckets[best] > 0) best else null
    }

    /** 按清单统计最近 n 天的专注秒数 */
    fun secondsBySet(days: Int = 30): List<Triple<String, Int, Int>> {
        val from = dayStartMillis(LocalDate.now().minusDays((days - 1).toLong()))
        val out = mutableListOf<Triple<String, Int, Int>>()
        db.rawQuery(
            """
            SELECT COALESCE(s.name, '未分组') AS setName, SUM(se.seconds) AS total, COUNT(*) AS cnt
            FROM session se
            LEFT JOIN todo t ON se.todo_id = t.id
            LEFT JOIN todo_set s ON t.set_id = s.id
            WHERE se.kind='focus' AND se.start_ts >= ?
            GROUP BY setName
            ORDER BY total DESC
            """.trimIndent(),
            arrayOf(from.toString()),
        ).use { c ->
            while (c.moveToNext()) out += Triple(c.getString(0), c.getInt(1), c.getInt(2))
        }
        return out
    }

    /** 连续专注天数（已有 streakDays，这里给统计页展示用） */
    fun streak(): Int = streakDays()

    /** 最近 n 个月每月专注秒数，index 0 = 最早 */
    fun monthlySeconds(months: Int): List<Pair<String, Int>> {
        val out = mutableListOf<Pair<String, Int>>()
        val today = LocalDate.now()
        for (i in months - 1 downTo 0) {
            val m = today.minusMonths(i.toLong())
            val start = m.withDayOfMonth(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val end = m.withDayOfMonth(1).plusMonths(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            out += "%d-%02d".format(m.year, m.monthValue) to summary(start, end).seconds
        }
        return out
    }

    /** 最近 n 天每天的专注秒数，index 0 = 最早 */
    /** 某一个待办最近几天的专注秒数（todo 详情里的「最近七天」用它） */
    fun dailySecondsFor(todoId: Long, days: Int, endDate: LocalDate = LocalDate.now()): List<Pair<LocalDate, Int>> {
        if (days <= 0) return emptyList()
        val first = endDate.minusDays((days - 1).toLong())
        val byDay = HashMap<String, Int>()
        db.rawQuery(
            "SELECT date(start_ts/1000,'unixepoch','localtime') AS d, COALESCE(SUM(seconds),0) " +
                "FROM session WHERE kind='focus' AND abandoned=0 AND todo_id = ? " +
                "AND start_ts >= ? AND start_ts < ? GROUP BY d",
            arrayOf(todoId.toString(), dayStartMillis(first).toString(), dayEndMillis(endDate).toString())
        ).use { c ->
            while (c.moveToNext()) c.getString(0)?.let { byDay[it] = c.getInt(1) }
        }
        val out = mutableListOf<Pair<LocalDate, Int>>()
        for (i in days - 1 downTo 0) {
            val d = endDate.minusDays(i.toLong())
            out += d to (byDay[d.toString()] ?: 0)
        }
        return out
    }

    /** 区间内每天「没放弃」的专注秒数（和 secondsByTitle 同口径，分享卡片用） */
    fun dailyFocusSeconds(from: LocalDate, to: LocalDate): List<Pair<LocalDate, Int>> {
        if (to.isBefore(from)) return emptyList()
        val byDay = HashMap<String, Int>()
        db.rawQuery(
            "SELECT date(start_ts/1000,'unixepoch','localtime') AS d, COALESCE(SUM(seconds),0) " +
                "FROM session WHERE kind='focus' AND abandoned=0 AND start_ts >= ? AND start_ts < ? GROUP BY d",
            arrayOf(dayStartMillis(from).toString(), dayEndMillis(to).toString())
        ).use { c ->
            while (c.moveToNext()) c.getString(0)?.let { byDay[it] = c.getInt(1) }
        }
        val out = mutableListOf<Pair<LocalDate, Int>>()
        var d = from
        while (!d.isAfter(to)) {
            out += d to (byDay[d.toString()] ?: 0)
            d = d.plusDays(1)
        }
        return out
    }

    /** 区间内「没放弃」的专注次数 */
    fun focusCount(from: Long, to: Long, kind: String = "focus"): Int {
        db.rawQuery(
            "SELECT COUNT(*) FROM session WHERE kind = ? AND abandoned = 0 AND start_ts >= ? AND start_ts < ?",
            arrayOf(kind, from.toString(), to.toString())
        ).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun dailySeconds(days: Int, endDate: LocalDate = LocalDate.now()): List<Pair<LocalDate, Int>> {
        if (days <= 0) return emptyList()
        val first = endDate.minusDays((days - 1).toLong())
        // 以前是循环 days 次调 summary()（30 天就是 30 次查询），现在一条 GROUP BY 拿完
        val byDay = HashMap<String, Int>()
        db.rawQuery(
            "SELECT date(start_ts/1000,'unixepoch','localtime') AS d, COALESCE(SUM(seconds),0) " +
                "FROM session WHERE kind='focus' AND start_ts >= ? AND start_ts < ? GROUP BY d",
            arrayOf(dayStartMillis(first).toString(), dayEndMillis(endDate).toString())
        ).use { c ->
            while (c.moveToNext()) c.getString(0)?.let { byDay[it] = c.getInt(1) }
        }
        val out = mutableListOf<Pair<LocalDate, Int>>()
        for (i in days - 1 downTo 0) {
            val d = endDate.minusDays(i.toLong())
            out += d to (byDay[d.toString()] ?: 0)
        }
        return out
    }
}
