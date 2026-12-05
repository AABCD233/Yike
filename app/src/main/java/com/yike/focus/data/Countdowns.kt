package com.yike.focus.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import com.yike.focus.templateApp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 倒计时日子：考试、纪念日这种「还有几天」 */
data class Countdown(
    val id: Long,
    val title: String,
    /** yyyy-MM-dd */
    val date: String,
) {
    fun daysLeft(today: LocalDate = LocalDate.now()): Long =
        runCatching { ChronoUnit.DAYS.between(today, LocalDate.parse(date)) }.getOrDefault(0)
}

object Countdowns {

    private val prefs get() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)
    val version = mutableIntStateOf(0)

    fun all(): List<Countdown> {
        val raw = prefs.getString("countdowns", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Countdown(o.optLong("id"), o.optString("title"), o.optString("date"))
            }
        }.getOrDefault(emptyList()).sortedBy { it.date }
    }

    fun save(list: List<Countdown>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("title", c.title)
                put("date", c.date)
            })
        }
        prefs.edit().putString("countdowns", arr.toString()).apply()
        version.value++
    }

    fun upsert(item: Countdown) {
        val list = all().toMutableList()
        val index = list.indexOfFirst { it.id == item.id }
        if (index >= 0) list[index] = item else list.add(item.copy(id = nextId()))
        save(list)
    }

    fun delete(id: Long) = save(all().filterNot { it.id == id })

    private fun nextId(): Long = (all().maxOfOrNull { it.id } ?: 0L) + 1L

    /** 备份导出用 */
    fun exportJson(): JSONArray = JSONArray().apply {
        all().forEach { c ->
            put(JSONObject().apply { put("title", c.title); put("date", c.date) })
        }
    }

    /** 备份导入用：同日同名去重 */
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
            list += Countdown(++maxId, title, date)
            added++
        }
        if (added > 0) save(list)
        return added
    }
}
