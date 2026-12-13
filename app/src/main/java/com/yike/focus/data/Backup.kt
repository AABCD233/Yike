package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * 本地备份：
 * - 新格式 .zip = backup.json + images/（卡片背景图），适合功能变多后的完整备份
 * - 旧的单文件 .json 仍然可以导入
 */
object Backup {

    private const val VERSION = 1

    fun exportJson(): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val setsArray = JSONArray()
        TodoStore.todoSets().forEach { set ->
            setsArray.put(
                JSONObject().apply {
                    put("id", set.id)
                    put("name", set.name)
                    put("color", set.color)
                    put("sortOrder", set.sortOrder)
                    put("restMin", set.restMin)
                    put("longRestMin", set.longRestMin)
                    put("autoNext", set.autoNext)
                }
            )
        }
        root.put("sets", setsArray)

        val todosArray = JSONArray()
        TodoStore.todos().forEach { todo ->
            todosArray.put(
                JSONObject().apply {
                    put("title", todo.title)
                    put("kind", todo.kind.name)
                    put("timerMode", todo.timerMode.name)
                    put("durationMin", todo.durationMin)
                    put("setId", todo.setId ?: JSONObject.NULL)
                    put("targetHours", todo.targetHours.toDouble())
                    put("startDate", todo.startDate ?: JSONObject.NULL)
                    put("endDate", todo.endDate ?: JSONObject.NULL)
                    put("dailyMin", todo.dailyMin)
                    put("note", todo.note)
                    put("createdAt", todo.createdAt)
                    put("bgPath", todo.bgPath ?: JSONObject.NULL)
                    put("sortOrder", todo.sortOrder)
                    put("quadrant", todo.quadrant)
                    put("breakMin", todo.breakMin)
                    put("longBreakMin", todo.longBreakMin)
                    put("rounds", todo.rounds)
                    put("totalRounds", todo.totalRounds)
                    put("habitPerWeek", todo.habitPerWeek)
                    put("reminderEnabled", todo.reminderEnabled)
                    put("reminderHour", todo.reminderHour)
                    put("reminderMinute", todo.reminderMinute)
                    put("repeatType", todo.repeatType.name)
                    put("repeatDays", todo.repeatDays)
                    put("repeatInterval", todo.repeatInterval)
                    put("repeatEnd", todo.repeatEnd.name)
                    put("repeatEndDate", todo.repeatEndDate ?: JSONObject.NULL)
                    put("repeatEndCount", todo.repeatEndCount)
                    put("repeatDoneCount", todo.repeatDoneCount)
                }
            )
        }
        root.put("todos", todosArray)

        val sessionsArray = JSONArray()
        TodoStore.sessionsBetween(0L, Long.MAX_VALUE / 2, kind = null).forEach { s ->
            sessionsArray.put(
                JSONObject().apply {
                    put("title", s.title)
                    put("startTs", s.startTs)
                    put("endTs", s.endTs)
                    put("seconds", s.seconds)
                    put("kind", s.kind)
                    put("abandoned", s.abandoned)
                    put("manual", s.manual)
                }
            )
        }
        root.put("sessions", sessionsArray)
        root.put("countdowns", Countdowns.exportJson())
        // 应用集（专注白名单 / 专注屏蔽）
        val appSetsArray = JSONArray()
        AppSets.all().forEach { set ->
            appSetsArray.put(
                JSONObject().apply {
                    put("id", set.id)
                    put("name", set.name)
                    put("purpose", set.purpose)
                    put("packages", JSONArray(set.packages.toList()))
                }
            )
        }
        root.put("appSets", appSetsArray)
        // 计时页背景图（全局 + 按待办），存的是 filesDir 下的绝对路径
        val focusArray = JSONArray()
        val focusPrefs = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)
        focusPrefs.all.forEach { (key, value) ->
            val isBgKey = key.startsWith("focus_bg_image") || key == "lock_bg_image"
            if (isBgKey && value is String && value.isNotBlank()) {
                val file = File(value)
                if (file.exists()) {
                    focusArray.put(JSONObject().apply {
                        put("key", key)
                        put("image", value)
                    })
                }
            }
        }
        root.put("focusBgs", focusArray)
        return root.toString(2)
    }

    /** 导出专注记录为 CSV，方便用表格软件做自己的统计 */
    fun exportCsv(): String {
        val sb = StringBuilder()
        sb.append("日期,开始时间,结束时间,时长分钟,类型,待办,是否放弃\n")
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val hm = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        TodoStore.sessionsBetween(0L, Long.MAX_VALUE / 2, kind = null)
            .sortedBy { it.startTs }
            .forEach { session ->
                val title = session.title.replace(",", "，").replace("\n", " ")
                sb.append(fmt.format(java.util.Date(session.startTs))).append(',')
                    .append(hm.format(java.util.Date(session.startTs))).append(',')
                    .append(hm.format(java.util.Date(session.endTs))).append(',')
                    .append(session.seconds / 60).append(',')
                    .append(session.kind).append(',')
                    .append(title).append(',')
                    .append(if (session.abandoned) "是" else "否").append('\n')
            }
        return sb.toString()
    }

    data class ImportResult(val sets: Int, val todos: Int, val sessions: Int, val images: Int = 0)

    /** 导出 zip：JSON + 卡片背景图 + 应用集 */
    fun exportZip(context: Context, out: OutputStream): Int {
        val root = JSONObject(exportJson())
        var images = 0

        // 注意：必须先把所有图片路径改写成 images/xxx，再写 backup.json，
        // 否则备份里留下的是本机绝对路径，换设备恢复后图片加载不出来。
        root.optJSONArray("focusBgs")?.let { arr ->
            val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            val editor = prefs.edit()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val key = o.optString("key")
                if (key.isBlank()) continue
                val name = o.optString("image")
                val src = extracted[name.removePrefix("images/fg_")]?.let { it }
                    ?: extracted[name.removePrefix("images/")]
                if (src != null) {
                    val target = File(
                        context.filesDir,
                        "focus_bg_restore_${System.currentTimeMillis()}_${File(src).name}",
                    )
                    if (runCatching { File(src).copyTo(target, overwrite = true) }.isSuccess) {
                        editor.putString(key, target.absolutePath)
                    }
                } else {
                    editor.remove(key)
                }
            }
            editor.apply()
        }

        val todos = root.optJSONArray("todos")
        if (todos != null) {
            for (i in 0 until todos.length()) {
                val o = todos.getJSONObject(i)
                val raw = o.optString("bgPath")
                if (raw.isBlank() || raw == "null") continue
                val file = File(raw)
                if (!file.exists()) continue
                o.put("bgPath", "images/" + file.name)
            }
        }
        val cds = root.optJSONArray("countdowns")
        if (cds != null) {
            for (i in 0 until cds.length()) {
                val o = cds.getJSONObject(i)
                val raw = o.optString("image")
                if (raw.isBlank() || raw == "null") continue
                val file = File(raw)
                if (!file.exists()) continue
                // 加前缀避免和待办背景图重名
                o.put("image", "images/cd_" + file.name)
            }
        }

        val focusBgs = root.optJSONArray("focusBgs")
        if (focusBgs != null) {
            for (i in 0 until focusBgs.length()) {
                val o = focusBgs.getJSONObject(i)
                val raw = o.optString("image")
                if (raw.isBlank()) continue
                val file = File(raw)
                if (!file.exists()) continue
                o.put("image", "images/fg_" + file.name)
            }
        }

        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("backup.json"))
            zip.write(root.toString(2).toByteArray())
            zip.closeEntry()

            if (todos != null) {
                for (i in 0 until todos.length()) {
                    val name = todos.getJSONObject(i).optString("bgPath")
                    if (!name.startsWith("images/")) continue
                    val src = File(context.filesDir, "todo_bg/" + name.removePrefix("images/"))
                    if (!src.exists()) continue
                    zip.putNextEntry(ZipEntry(name))
                    src.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    images++
                }
            }
            if (focusBgs != null) {
                for (i in 0 until focusBgs.length()) {
                    val o = focusBgs.getJSONObject(i)
                    val name = o.optString("image")
                    if (!name.startsWith("images/fg_")) continue
                    // zip 里是 images/fg_原文件名，源文件在 filesDir 下没有 fg_ 前缀
                    val src = File(context.filesDir, name.removePrefix("images/fg_"))
                    if (!src.exists()) continue
                    zip.putNextEntry(ZipEntry(name))
                    src.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    images++
                }
            }
            if (cds != null) {
                for (i in 0 until cds.length()) {
                    val name = cds.getJSONObject(i).optString("image")
                    if (!name.startsWith("images/")) continue
                    val src = File(context.filesDir, "countdown_bg/" + name.removePrefix("images/cd_"))
                    if (!src.exists()) continue
                    zip.putNextEntry(ZipEntry(name))
                    src.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    images++
                }
            }
        }
        return images
    }

    /** 导入 zip 或旧的 json，自动识别 */
    fun importAny(context: Context, input: InputStream): ImportResult {
        val bytes = input.readBytes()
        val isZip = bytes.size > 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
        if (!isZip) {
            return importJson(bytes.toString(Charsets.UTF_8))
        }
        var json: String? = null
        var images = 0
        val dir = File(context.filesDir, "todo_bg").apply { mkdirs() }
        ZipInputStream(bytes.inputStream()).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                when {
                    entry.name == "backup.json" -> {
                        val out = ByteArrayOutputStream()
                        zip.copyTo(out)
                        json = out.toString("UTF-8")
                    }
                    entry.name.startsWith("images/") && !entry.isDirectory -> {
                        val name = entry.name.removePrefix("images/")
                        val target = File(dir, "restore_${System.currentTimeMillis()}_$name")
                        target.outputStream().use { out -> zip.copyTo(out) }
                        extracted[name] = target.absolutePath
                        images++
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val text = json ?: error("压缩包里没有 backup.json")
        val root = JSONObject(text)
        val cdsJson = root.optJSONArray("countdowns")
        if (cdsJson != null) {
            val dir = File(context.filesDir, "countdown_bg").apply { mkdirs() }
            for (i in 0 until cdsJson.length()) {
                val o = cdsJson.getJSONObject(i)
                val name = o.optString("image")
                if (!name.startsWith("images/")) continue
                val src = extracted[name.removePrefix("images/fg_")]?.let { it }
                    ?: extracted[name.removePrefix("images/")]
                if (src != null) {
                    val target = File(dir, "restore_${System.currentTimeMillis()}_${File(src).name}")
                    runCatching { File(src).copyTo(target, overwrite = true) }
                    o.put("image", target.absolutePath)
                } else {
                    o.remove("image")
                }
            }
        }
        root.optJSONArray("focusBgs")?.let { arr ->
            val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            val editor = prefs.edit()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val key = o.optString("key")
                if (key.isBlank()) continue
                val name = o.optString("image")
                val src = extracted[name.removePrefix("images/fg_")]?.let { it }
                    ?: extracted[name.removePrefix("images/")]
                if (src != null) {
                    val target = File(
                        context.filesDir,
                        "focus_bg_restore_${System.currentTimeMillis()}_${File(src).name}",
                    )
                    if (runCatching { File(src).copyTo(target, overwrite = true) }.isSuccess) {
                        editor.putString(key, target.absolutePath)
                    }
                } else {
                    editor.remove(key)
                }
            }
            editor.apply()
        }

        val todos = root.optJSONArray("todos")
        if (todos != null) {
            for (i in 0 until todos.length()) {
                val o = todos.getJSONObject(i)
                val name = o.optString("bgPath")
                if (name.startsWith("images/")) {
                    val path = extracted[name.removePrefix("images/")]
                    if (path != null) o.put("bgPath", path) else o.remove("bgPath")
                }
            }
        }
        extracted.clear()
        return importJson(root.toString()).copy(images = images)
    }

    private val extracted = mutableMapOf<String, String>()

    /** 恢复时按名字合并待办集，待办和记录直接追加 */
    fun importJson(text: String): ImportResult {
        val root = JSONObject(text)
        var sets = 0
        var todos = 0
        var sessions = 0

        val nameToId = TodoStore.todoSets().associate { it.name to it.id }.toMutableMap()
        val oldSetToNew = mutableMapOf<Long, Long>()
        val setsJson = root.optJSONArray("sets") ?: JSONArray()
        for (i in 0 until setsJson.length()) {
            val o = setsJson.getJSONObject(i)
            val name = o.optString("name").ifBlank { "未命名集合" }
            val existing = nameToId[name]
            if (existing != null) {
                oldSetToNew[o.optLong("id", -1)] = existing
                continue
            }
            val id = TodoStore.insertTodoSet(
                TodoSet(
                    name = name,
                    color = o.optInt("color", 0),
                    sortOrder = o.optInt("sortOrder", 0),
                    restMin = o.optInt("restMin", 5),
                    longRestMin = o.optInt("longRestMin", 15),
                    autoNext = o.optBoolean("autoNext", false),
                )
            )
            oldSetToNew[o.optLong("id", -1)] = id
            nameToId[name] = id
            sets++
        }

        val todosJson = root.optJSONArray("todos") ?: JSONArray()
        for (i in 0 until todosJson.length()) {
            val o = todosJson.getJSONObject(i)
            val title = o.optString("title")
            if (title.isBlank()) continue
            todoStoreInsert(title, o, oldSetToNew)
            todos++
        }

        // 应用集：按名字合并，已存在的追加包名
        root.optJSONArray("appSets")?.let { arr ->
            val existing = AppSets.all().toMutableList()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val name = o.optString("name").ifBlank { "未命名应用集" }
                val purpose = o.optInt("purpose", 0)
                val pkgs = runCatching {
                    val a = o.optJSONArray("packages") ?: return@runCatching emptySet<String>()
                    (0 until a.length()).map { a.getString(it) }.toSet()
                }.getOrDefault(emptySet())
                val idx = existing.indexOfFirst { it.name == name }
                if (idx >= 0) {
                    existing[idx] = existing[idx].copy(packages = existing[idx].packages + pkgs)
                } else {
                    existing += AppSet(id = AppSets.nextId(), name = name, packages = pkgs, purpose = purpose)
                }
            }
            AppSets.saveAll(existing)
        }

        Countdowns.importJson(root.optJSONArray("countdowns"))

        val sessionsJson = root.optJSONArray("sessions") ?: JSONArray()
        for (i in 0 until sessionsJson.length()) {
            val o = sessionsJson.getJSONObject(i)
            TodoStore.insertSession(
                FocusSession(
                    todoId = null,
                    title = o.optString("title"),
                    startTs = o.optLong("startTs"),
                    endTs = o.optLong("endTs"),
                    seconds = o.optInt("seconds"),
                    kind = o.optString("kind", "focus"),
                    abandoned = o.optBoolean("abandoned", false),
                    manual = o.optBoolean("manual", false),
                )
            )
            sessions++
        }
        return ImportResult(sets, todos, sessions)
    }

    private fun todoStoreInsert(
        title: String,
        o: JSONObject,
        oldSetToNew: Map<Long, Long> = emptyMap(),
    ) {
        TodoStore.insertTodo(
            Todo(
                title = title,
                kind = runCatching { TodoKind.valueOf(o.optString("kind", "NORMAL")) }
                    .getOrDefault(TodoKind.NORMAL),
                timerMode = runCatching { TimerMode.valueOf(o.optString("timerMode", "COUNTDOWN")) }
                    .getOrDefault(TimerMode.COUNTDOWN),
                durationMin = o.optInt("durationMin", 25),
                setId = o.optLong("setId", -1L).takeIf { it > 0 }?.let { old ->
                    oldSetToNew[old]
                },
                targetHours = o.optDouble("targetHours", 0.0).toFloat(),
                startDate = o.optString("startDate").takeIf { it.isNotBlank() && it != "null" },
                endDate = o.optString("endDate").takeIf { it.isNotBlank() && it != "null" },
                dailyMin = o.optInt("dailyMin", 0),
                note = o.optString("note"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                bgPath = o.optString("bgPath").takeIf { it.isNotBlank() && it != "null" },
                sortOrder = o.optInt("sortOrder", 0),
                quadrant = o.optInt("quadrant", 3),
                breakMin = o.optInt("breakMin", 5),
                longBreakMin = o.optInt("longBreakMin", 15),
                rounds = o.optInt("rounds", 4),
                totalRounds = o.optInt("totalRounds", 2),
                habitPerWeek = o.optInt("habitPerWeek", 0),
                reminderEnabled = o.optBoolean("reminderEnabled", false),
                reminderHour = o.optInt("reminderHour", 9),
                reminderMinute = o.optInt("reminderMinute", 0),
                repeatType = runCatching { RepeatType.valueOf(o.optString("repeatType", "NONE")) }
                    .getOrDefault(RepeatType.NONE),
                repeatDays = o.optString("repeatDays", ""),
                repeatInterval = o.optInt("repeatInterval", 1),
                repeatEnd = runCatching { RepeatEnd.valueOf(o.optString("repeatEnd", "NEVER")) }
                    .getOrDefault(RepeatEnd.NEVER),
                repeatEndDate = o.optString("repeatEndDate").takeIf { it.isNotBlank() && it != "null" },
                repeatEndCount = o.optInt("repeatEndCount", 0),
                repeatDoneCount = o.optInt("repeatDoneCount", 0),
            )
        )
    }
}
