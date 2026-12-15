package com.yike.focus.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import com.yike.focus.templateApp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 倒数日 / 纪念日 */
data class Countdown(
    val id: Long,
    val title: String,
    /** yyyy-MM-dd */
    val date: String,
    /** 提醒：提前多少天（0 = 当天），可多选 */
    val reminders: List<Int> = listOf(0, 3),
    /** 提醒时间，默认 9:00 */
    val hour: Int = 9,
    val minute: Int = 0,
    /** 重复：NONE / DAILY / WEEKLY / MONTHLY / YEARLY */
    val repeat: String = "NONE",
    /** 显示：ALWAYS / ON_DAY / BEFORE3 / BEFORE7 / NEVER */
    val showInList: String = "ALWAYS",
    /** 卡片背景图（filesDir 下的绝对路径） */
    val imagePath: String? = null,
    /** 列表顺序 */
    val sortOrder: Int = 0,
) {
    /** 下一次发生的日期（重复规则生效后） */
    fun nextDate(today: LocalDate = LocalDate.now()): LocalDate {
        val base = runCatching { LocalDate.parse(date) }.getOrDefault(today)
        return when (repeat) {
            "DAILY" -> if (base.isBefore(today)) today else base
            "WEEKLY" -> {
                var d = base
                while (d.isBefore(today)) d = d.plusWeeks(1)
                d
            }
            "MONTHLY" -> {
                // 逐月 plusMonths 会在 31 号/2 月被截断后永久漂移（1/31→2/28→3/28），
                // 改成直接按月份差算，并把日期夹到目标月的最后一天
                val months = ChronoUnit.MONTHS.between(base, today).toInt()
                var d = addMonthsKeepingDay(base, months)
                if (d.isBefore(today)) d = addMonthsKeepingDay(base, months + 1)
                d
            }
            "YEARLY" -> {
                val years = ChronoUnit.YEARS.between(base, today).toInt()
                var d = addYearsKeepingDay(base, years)
                if (d.isBefore(today)) d = addYearsKeepingDay(base, years + 1)
                d
            }
            else -> base
        }
    }

    private fun addMonthsKeepingDay(base: LocalDate, months: Int): LocalDate {
        val ym = java.time.YearMonth.from(base).plusMonths(months.toLong())
        return ym.atDay(base.dayOfMonth.coerceAtMost(ym.lengthOfMonth()))
    }

    private fun addYearsKeepingDay(base: LocalDate, years: Int): LocalDate {
        val y = base.year + years
        val m = base.monthValue
        val last = java.time.YearMonth.of(y, m).lengthOfMonth()
        return LocalDate.of(y, m, base.dayOfMonth.coerceAtMost(last))
    }

    fun daysLeft(today: LocalDate = LocalDate.now()): Long =
        runCatching { ChronoUnit.DAYS.between(today, nextDate(today)) }.getOrDefault(0)

    /** 是否已经到了该显示的时候 */
    fun due(today: LocalDate = LocalDate.now()): Boolean {
        val days = daysLeft(today)
        return when (showInList) {
            "NEVER" -> false
            "ON_DAY" -> days == 0L
            "BEFORE3" -> days in 0..3
            "BEFORE7" -> days in 0..7
            else -> true
        }
    }



    fun repeatLabel(): String = when (repeat) {
        "DAILY" -> "每天"
        "WEEKLY" -> "每周"
        "MONTHLY" -> "每月"
        "YEARLY" -> "每年"
        else -> "无"
    }

    fun showLabel(): String = when (showInList) {
        "ON_DAY" -> "当天显示"
        "BEFORE3" -> "提前 3 天显示"
        "BEFORE7" -> "提前 7 天显示"
        "NEVER" -> "不显示"
        else -> "一直显示"
    }
}

object Countdowns {

    private val prefs get() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** 还没到「显示日期」的倒数日：默认隐藏，关掉后变灰置底 */
    var hideFuture: Boolean
        get() = prefs.getBoolean("countdown_hide_future", true)
        set(value) {
            prefs.edit().putBoolean("countdown_hide_future", value).apply()
            version.value++
        }
    val version = mutableIntStateOf(0)

    fun all(): List<Countdown> {
        val raw = prefs.getString("countdowns", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Countdown(
                    id = o.optLong("id"),
                    title = o.optString("title"),
                    date = o.optString("date"),
                    reminders = runCatching {
                        val a = o.optJSONArray("reminders") ?: JSONArray()
                        (0 until a.length()).map { idx -> a.getInt(idx) }
                    }.getOrDefault(listOf(0, 3)),
                    hour = o.optInt("hour", 9),
                    minute = o.optInt("minute", 0),
                    repeat = o.optString("repeat", "NONE"),
                    showInList = o.optString("showInList", "ALWAYS"),
                    imagePath = o.optString("image").takeIf { it.isNotBlank() && it != "null" },
                    sortOrder = o.optInt("sortOrder", 0),
                )
            }
        }.getOrDefault(emptyList()).sortedWith(compareBy({ it.sortOrder }, { it.id }))
    }

    fun save(list: List<Countdown>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("title", c.title)
                put("date", c.date)
                put("reminders", JSONArray(c.reminders))
                put("hour", c.hour)
                put("minute", c.minute)
                put("repeat", c.repeat)
                put("showInList", c.showInList)
                put("image", c.imagePath ?: "")
                put("sortOrder", c.sortOrder)
            })
        }
        prefs.edit().putString("countdowns", arr.toString()).apply()
        version.value++
        runCatching { CountdownReminders.reschedule(templateApp) }
    }

    fun upsert(item: Countdown) {
        val list = all().toMutableList()
        val index = list.indexOfFirst { it.id == item.id }
        if (index >= 0) {
            list[index] = item
        } else {
            val order = (list.maxOfOrNull { it.sortOrder } ?: -1) + 1
            list.add(item.copy(id = nextId(), sortOrder = order))
        }
        save(list)
    }

    /** 上移 / 下移一项 */
    fun move(item: Countdown, up: Boolean) {
        val list = all().toMutableList()
        val index = list.indexOfFirst { it.id == item.id }
        if (index < 0) return
        val target = if (up) index - 1 else index + 1
        if (target !in list.indices) return
        list.forEachIndexed { i, c -> list[i] = c.copy(sortOrder = i) }
        val a = list[index]
        list[index] = list[target]
        list[target] = a
        list.forEachIndexed { i, c -> list[i] = c.copy(sortOrder = i) }
        save(list)
    }

    fun delete(id: Long) = save(all().filterNot { it.id == id })

    private fun nextId(): Long = (all().maxOfOrNull { it.id } ?: 0L) + 1L

    /** 到点但还没提醒过的倒数日（常驻服务用） */
    fun dueNow(today: LocalDate = LocalDate.now()): List<Pair<Countdown, Int>> {
        val now = java.time.LocalTime.now()
        val result = mutableListOf<Pair<Countdown, Int>>()
        val firedKeys = mutableListOf<String>()
        // 用显式循环：原来两层 forEach 里都写 return@forEach，很难看出跳的是哪一层
        for (c in all()) {
            val base = runCatching { LocalDate.parse(c.date) }.getOrNull() ?: continue
            val fireDate = if (c.repeat == "NONE") base else c.nextDate(today)
            for (offset in c.reminders) {
                if (fireDate.minusDays(offset.toLong()) != today) continue
                if (now.hour * 60 + now.minute < c.hour * 60 + c.minute) continue
                val key = "cd_fired_${c.id}_${offset}_$today"
                if (prefs.getBoolean(key, false)) continue
                firedKeys += key
                result += c to offset
            }
        }
        // 批量写一次，别每个提醒 edit().apply() 一次
        if (firedKeys.isNotEmpty()) {
            val e = prefs.edit()
            firedKeys.forEach { e.putBoolean(it, true) }
            e.apply()
        }
        return result
    }

    fun reminderLabel(c: Countdown): String {
        if (c.reminders.isEmpty()) return "无"
        val labels = c.reminders.sortedDescending().map {
            if (it == 0) "当天" else if (it % 7 == 0) "提前 ${it / 7} 周" else "提前 $it 天"
        }
        return labels.joinToString("，")
    }

    fun exportJson(): JSONArray = JSONArray().apply {
        all().forEach { c ->
            put(JSONObject().apply {
                put("title", c.title)
                put("date", c.date)
                put("reminders", JSONArray(c.reminders))
                put("hour", c.hour)
                put("minute", c.minute)
                put("repeat", c.repeat)
                put("showInList", c.showInList)
                put("image", c.imagePath ?: "")
                put("sortOrder", c.sortOrder)
            })
        }
    }

    fun importJson(arr: JSONArray?): Int {
        if (arr == null) return 0
        val list = all().toMutableList()
        var maxId = list.maxOfOrNull { it.id } ?: 0L
        var added = 0
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val title = o.optString("title").ifBlank { "倒计时" }
            val date = o.optString("date")
            if (date.isBlank()) continue
            if (list.any { it.title == title && it.date == date }) continue
            val reminders = runCatching {
                val a = o.optJSONArray("reminders") ?: JSONArray()
                (0 until a.length()).map { i -> a.getInt(i) }
            }.getOrDefault(listOf(0))
            list += Countdown(
                id = ++maxId,
                title = title,
                date = date,
                reminders = reminders,
                hour = o.optInt("hour", 9),
                minute = o.optInt("minute", 0),
                repeat = o.optString("repeat", "NONE"),
                showInList = o.optString("showInList", "ALWAYS"),
                imagePath = o.optString("image").takeIf { it.isNotBlank() },
            )
            added++
        }
        if (added > 0) save(list)
        return added
    }
}
