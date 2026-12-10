package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp
import org.json.JSONArray
import org.json.JSONObject

/**
 * 应用集：一组应用包名，可用于「专注屏蔽」或「锁机白名单」。
 * 存 SharedPreferences JSON，不再单独维护两份列表。
 */
data class AppSet(
    val id: Long = 0,
    val name: String,
    val packages: Set<String> = emptySet(),
)

object AppSets {

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun all(): List<AppSet> {
        val raw = prefs().getString("app_sets", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                AppSet(
                    id = o.optLong("id"),
                    name = o.optString("name").ifBlank { "未命名" },
                    packages = runCatching {
                        val a = o.optJSONArray("packages") ?: return@runCatching emptySet()
                        (0 until a.length()).map { a.getString(it) }.toSet()
                    }.getOrDefault(emptySet()),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveAll(sets: List<AppSet>) {
        val arr = JSONArray()
        sets.forEach { set ->
            arr.put(
                JSONObject().apply {
                    put("id", set.id)
                    put("name", set.name)
                    put("packages", JSONArray(set.packages.toList()))
                }
            )
        }
        prefs().edit().putString("app_sets", arr.toString()).apply()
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

    fun delete(id: Long) {
        saveAll(all().filterNot { it.id == id })
        if (pauseSetId() == id) prefs().edit().remove("pause_set_id").apply()
        if (lockSetId() == id) prefs().edit().remove("lock_set_id").apply()
    }

    fun pauseSetId(): Long = prefs().getLong("pause_set_id", 0L)
    fun lockSetId(): Long = prefs().getLong("lock_set_id", 0L)
    fun setPauseSet(id: Long) = prefs().edit().putLong("pause_set_id", id).apply()
    fun setLockSet(id: Long) = prefs().edit().putLong("lock_set_id", id).apply()

    fun pauseSet(): AppSet? = all().firstOrNull { it.id == pauseSetId() }
    fun lockSet(): AppSet? = all().firstOrNull { it.id == lockSetId() }

    /** 没有应用集时，把旧的屏蔽列表/白名单迁移成两个集合 */
    fun migrateIfNeeded() {
        if (all().isNotEmpty()) return
        val pause = AppPause.selectedLegacy()
        val lock = AppGuard.whitelistLegacy()
        if (pause.isEmpty() && lock.isEmpty()) return
        val sets = mutableListOf<AppSet>()
        val pauseSet = AppSet(nextId(), "专注屏蔽", pause)
        saveAll(listOf(pauseSet))
        setPauseSet(pauseSet.id)
        if (lock.isNotEmpty()) {
            val lockSet = AppSet(nextId(), "锁机白名单", lock)
            saveAll(listOf(pauseSet, lockSet))
            setLockSet(lockSet.id)
        }
    }
}
