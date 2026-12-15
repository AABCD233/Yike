package com.yike.focus.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.yike.focus.templateApp
import org.json.JSONArray
import org.json.JSONObject

/**
 * 应用集：一组应用包名。
 * purpose：0 普通 / 1 专注白名单（专注时允许）/ 2 专注屏蔽（专注时暂停，需 Shizuku）
 */
data class AppSet(
    val id: Long = 0,
    val name: String,
    val packages: Set<String> = emptySet(),
    val purpose: Int = 0,
)

object AppSets {

    /** 供界面监听：任何增删改都 +1，列表据此刷新 */
    var version by mutableStateOf(0)

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun all(): List<AppSet> {
        val raw = prefs().getString("app_sets", null) ?: return emptyList()
        val parsed = runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                AppSet(
                    id = o.optLong("id"),
                    name = o.optString("name").ifBlank { "未命名" },
                    purpose = o.optInt("purpose", 0),
                    packages = runCatching {
                        val a = o.optJSONArray("packages") ?: return@runCatching emptySet<String>()
                        (0 until a.length()).map { a.getString(it) }.toSet()
                    }.getOrDefault(emptySet()),
                )
            }
        }.getOrDefault(emptyList())
        val fixed = dedupeAppSetIds(parsed)
        // 旧版迁移可能写出重复 id，读到就顺手修好并落盘，避免列表 key 冲突再次崩溃
        if (fixed.size == parsed.size && fixed.indices.any { fixed[it].id != parsed[it].id }) {
            saveAll(fixed)   // 走 saveAll 才会 version++，界面才跟着刷新
        }
        return fixed
    }

    private fun writeRaw(sets: List<AppSet>) {
        val arr = JSONArray()
        sets.forEach { set ->
            arr.put(
                JSONObject().apply {
                    put("id", set.id)
                    put("name", set.name)
                    put("purpose", set.purpose)
                    put("packages", JSONArray(set.packages.toList()))
                }
            )
        }
        prefs().edit().putString("app_sets", arr.toString()).apply()
    }

    fun saveAll(sets: List<AppSet>) {
        writeRaw(sets)
        version++
    }

    fun nextId(): Long = (all().maxOfOrNull { it.id } ?: 0L) + 1

    fun upsert(set: AppSet): AppSet {
        val target = if (set.id == 0L) set.copy(id = nextId()) else set
        val list = all().toMutableList()
        val index = list.indexOfFirst { it.id == target.id }
        if (index >= 0) list[index] = target else list.add(target)
        saveAll(list)
        return target
    }

    fun delete(id: Long) = saveAll(all().filterNot { it.id == id })

    /** 专注屏蔽集合里的所有应用 */
    fun blockPackages(): Set<String> = all().filter { it.purpose == 2 }.flatMap { it.packages }.toSet()

    /** 专注白名单集合里的所有应用（锁机时也沿用） */
    fun whitelistPackages(): Set<String> = all().filter { it.purpose == 1 }.flatMap { it.packages }.toSet()

    /** 没有应用集时，把旧的屏蔽列表/白名单迁移成两个集合 */
    fun migrateIfNeeded() {
        if (all().isNotEmpty()) return
        val pause = AppPause.selectedLegacy()
        val lock = AppGuard.whitelistLegacy()
        if (pause.isEmpty() && lock.isEmpty()) return
        val sets = mutableListOf<AppSet>()
        var next = nextId()
        if (pause.isNotEmpty()) sets += AppSet(next++, "专注屏蔽", pause, purpose = 2)
        if (lock.isNotEmpty()) sets += AppSet(next++, "专注白名单", lock, purpose = 1)
        if (sets.isNotEmpty()) saveAll(sets)
    }
}

/** 保证 id 唯一且非零：重复或为 0 的条目顺延到最大 id 之后。 */
internal fun dedupeAppSetIds(list: List<AppSet>): List<AppSet> {
    if (list.isEmpty()) return list
    val seen = HashSet<Long>()
    var max = list.maxOfOrNull { it.id } ?: 0L
    return list.map { set ->
        if (set.id > 0L && seen.add(set.id)) {
            set
        } else {
            max += 1
            seen.add(max)
            set.copy(id = max)
        }
    }
}
