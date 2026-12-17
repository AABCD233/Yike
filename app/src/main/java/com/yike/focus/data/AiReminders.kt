package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

/**
 * 「AI 定时提醒」：到点把 prompt 发给 AI，AI 写的几句话直接变成一条通知。
 * 参考倒数日：有固定时间点 + 重复（每天 / 每周指定几天 / 只一次）。
 */
object AiReminders {

    data class Item(
        val id: Long = 0,
        val name: String,
        val prompt: String,
        val hour: Int = 8,
        val minute: Int = 0,
        /** DAILY / WEEKLY / ONCE */
        val repeat: String = "DAILY",
        /** WEEKLY 用：1=周一…7=周日，逗号分隔 */
        val days: String = "",
        /** ONCE 用：yyyy-MM-dd */
        val date: String? = null,
        val enabled: Boolean = true,
    ) {
        fun timeText(): String = "%02d:%02d".format(hour, minute)

        fun repeatText(): String = when (repeat.uppercase()) {
            "WEEKLY" -> {
                val names = days.split(',').mapNotNull { it.trim().toIntOrNull() }
                    .filter { it in 1..7 }
                    .map { "周" + listOf("一", "二", "三", "四", "五", "六", "日")[it - 1] }
                if (names.isEmpty()) "每周" else names.joinToString("、")
            }
            "ONCE" -> (date ?: "") + " 一次"
            else -> "每天"
        }
    }

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun all(): List<Item> = parse(prefs().getString("ai_reminders", null))

    fun parse(raw: String?): List<Item> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<Item>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name").ifBlank { "AI 提醒" }
            val prompt = o.optString("prompt")
            if (prompt.isBlank()) continue
            out += Item(
                id = o.optLong("id", 0L),
                name = name,
                prompt = prompt,
                hour = o.optInt("hour", 8).coerceIn(0, 23),
                minute = o.optInt("minute", 0).coerceIn(0, 59),
                repeat = o.optString("repeat", "DAILY").ifBlank { "DAILY" },
                days = o.optString("days"),
                date = o.optString("date").ifBlank { null },
                enabled = o.optBoolean("enabled", true),
            )
        }
        return out
    }

    fun save(list: List<Item>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("name", r.name)
                    .put("prompt", r.prompt)
                    .put("hour", r.hour)
                    .put("minute", r.minute)
                    .put("repeat", r.repeat)
                    .put("days", r.days)
                    .put("date", r.date ?: "")
                    .put("enabled", r.enabled)
            )
        }
        prefs().edit().putString("ai_reminders", arr.toString()).apply()
        version.value++
    }

    /** 界面刷新用 */
    val version = androidx.compose.runtime.mutableIntStateOf(0)

    fun upsert(item: Item): Item {
        val list = all().toMutableList()
        val idx = if (item.id != 0L) list.indexOfFirst { it.id == item.id } else -1
        val saved = if (item.id == 0L) item.copy(id = (list.maxOfOrNull { it.id } ?: 0L) + 1) else item
        if (idx >= 0) list[idx] = saved else list += saved
        save(list)
        return saved
    }

    fun delete(id: Long) {
        save(all().filter { it.id != id })
    }

    fun setEnabled(id: Long, on: Boolean) {
        save(all().map { if (it.id == id) it.copy(enabled = on) else it })
    }

    /** 今天该不该响（纯函数，便于单测） */
    fun scheduledOn(item: Item, today: LocalDate): Boolean = when (item.repeat.uppercase()) {
        "ONCE" -> item.date == today.toString()
        "WEEKLY" -> item.days.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .contains(today.dayOfWeek.value)
        else -> true
    }

    private fun firedKey(id: Long, day: LocalDate): String = "ai_rem_fired_${id}_$day"

    private fun firedToday(id: Long, day: LocalDate): Boolean = prefs().getBoolean(firedKey(id, day), false)

    /**
     * 到点的提醒（同时打个「今天已发」标记，避免重复发）。
     * 只做日期/时间判断，真正调 AI 由调用方做。
     */
    /** 纯函数：哪些提醒该响（不碰 prefs，方便单测） */
    fun dueAmong(
        items: List<Item>,
        today: LocalDate,
        nowMinutes: Int,
        firedToday: (Long) -> Boolean,
    ): List<Item> = items.filter { item ->
        item.enabled &&
            scheduledOn(item, today) &&
            nowMinutes >= item.hour * 60 + item.minute &&
            !firedToday(item.id)
    }

    @Synchronized
    fun dueNow(today: LocalDate = LocalDate.now(), now: LocalTime = LocalTime.now()): List<Item> {
        val nowMin = now.hour * 60 + now.minute
        val hit = dueAmong(all(), today, nowMin) { firedToday(it, today) }
        val keys = hit.map { firedKey(it.id, today) }
        var onceFired = false
        for (item in hit) {
            if (item.repeat.equals("ONCE", true)) onceFired = true
        }
        if (keys.isNotEmpty()) {
            val e = prefs().edit()
            keys.forEach { e.putBoolean(it, true) }
            e.apply()
        }
        if (onceFired) {
            // 一次性的响过就关掉，免得留在列表里
            val ids = hit.filter { it.repeat.equals("ONCE", true) }.map { it.id }.toSet()
            save(all().map { if (it.id in ids) it.copy(enabled = false) else it })
        }
        return hit
    }

    /** 把过期的「已发」标记清掉（只保留今天的），别让 prefs 越堆越多 */
    fun pruneFired(keepDay: LocalDate = LocalDate.now()) {
        val p = prefs()
        val allKeys = p.all.keys.filter { it.startsWith("ai_rem_fired_") }
        val stale = allKeys.filter { !it.endsWith("_$keepDay") }
        if (stale.isNotEmpty()) {
            val e = p.edit()
            stale.forEach { e.remove(it) }
            e.apply()
        }
    }
}
