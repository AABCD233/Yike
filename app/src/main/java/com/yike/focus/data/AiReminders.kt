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

    /** 存之前把不合法的值收拾干净：重复类型只认三种、时间夹到范围、一次性必须有合法日期 */
    private fun normalize(item: Item): Item {
        val r = when (item.repeat.uppercase()) {
            "WEEKLY" -> "WEEKLY"
            "ONCE" -> "ONCE"
            else -> "DAILY"
        }
        var it2 = item.copy(
            hour = item.hour.coerceIn(0, 23),
            minute = item.minute.coerceIn(0, 59),
            repeat = r,
        )
        if (r == "ONCE") {
            val ok = it2.date?.let { d -> runCatching { LocalDate.parse(d) }.getOrNull() } != null
            if (!ok) it2 = it2.copy(date = LocalDate.now().toString())
        }
        if (r == "WEEKLY") {
            val days = it2.days.split(',').mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..7 }.distinct().sorted()
            it2 = it2.copy(days = days.joinToString(","))
        }
        return it2
    }

    fun upsert(raw: Item): Item {
        val item = normalize(raw)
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
        // 日期非法就当不响（以前字符串比不出来会静默失效，至少别让它崩）
        "ONCE" -> item.date?.let { runCatching { LocalDate.parse(it) }.getOrNull() } == today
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

    /** 正在发的（防止 ReminderService 和 JobScheduler 同时抢同一条） */
    private val inFlight = mutableSetOf<Long>()

    /**
     * 现在该发的提醒。**不标记已发**，发完由 [finishFire] 标记——这样中途出错还能重试。
     * 日期和时间取自同一个 now，跨午夜也不会错配。
     */
    @Synchronized
    fun dueNow(now: java.time.LocalDateTime = java.time.LocalDateTime.now()): List<Item> {
        val today = now.toLocalDate()
        val nowMin = now.hour * 60 + now.minute
        val hit = dueAmong(all(), today, nowMin) { id -> firedToday(id, today) || id in inFlight }
        hit.forEach { inFlight += it.id }
        return hit
    }

    /** 发完了：ok=true 才记「今天已发」，失败的下次 tick 还会重试 */
    @Synchronized
    fun finishFire(id: Long, ok: Boolean, today: LocalDate = LocalDate.now()) {
        inFlight -= id
        if (!ok) return
        prefs().edit().putBoolean(firedKey(id, today), true).apply()
        val once = all().firstOrNull { it.id == id }?.repeat?.equals("ONCE", true) == true
        if (once) save(all().map { if (it.id == id) it.copy(enabled = false) else it })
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
