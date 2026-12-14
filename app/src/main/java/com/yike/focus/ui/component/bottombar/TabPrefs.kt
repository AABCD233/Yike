package com.yike.focus.ui.component.bottombar

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import com.yike.focus.templateApp

/** 底栏显示哪些页，用户可以自己勾 */
object TabPrefs {

    val version = mutableIntStateOf(0)

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** 新用户默认关掉的页：锁机、待办清单（用不到的人多，底栏更清爽） */
    fun defaultHidden(): Set<String> = setOf(
        BottomBarDestination.Lock.name,
        BottomBarDestination.TodoSet.name,
    )

    fun hidden(): Set<String> = prefs().getStringSet("hidden_tabs", emptySet()) ?: emptySet()

    /**
     * 一次性把默认隐藏项落地。
     * 老用户（走过引导或已经改过底栏）保持原样，绝不能因为更新就把他的底栏改了。
     */
    fun migrateDefaults() {
        val p = prefs()
        if (p.getBoolean("tabs_defaults_v2", false)) return
        val isOldUser = p.getBoolean("onboarded", false) ||
            p.contains("start_tab") ||
            p.contains("hidden_tabs")
        if (!isOldUser) {
            p.edit().putStringSet("hidden_tabs", defaultHidden()).apply()
        }
        p.edit().putBoolean("tabs_defaults_v2", true).apply()
        cached = null
    }

    fun setHidden(value: Set<String>) {
        prefs().edit().putStringSet("hidden_tabs", value).apply()
        version.value++
    }

    private var cached: List<BottomBarDestination>? = null

    /** 「设置」永远在底栏，不参与隐藏；只在 App 启动时算一次，避免运行中改页数导致翻页越界 */
    fun launchVisible(): List<BottomBarDestination> {
        cached?.let { return it }
        val list = BottomBarDestination.entries.filter {
            it == BottomBarDestination.Me || it.name !in hidden()
        }.ifEmpty { listOf(BottomBarDestination.Me) }
        cached = list
        return list
    }

    fun visible(): List<BottomBarDestination> = launchVisible()

    /** 开屏进入哪一页，存 destination name */
    fun startDestination(): BottomBarDestination {
        val name = prefs().getString("start_tab", null)
        val list = launchVisible()
        return list.firstOrNull { it.name == name }
            ?: list.firstOrNull { it == BottomBarDestination.Todo }
            ?: list.first()
    }

    fun setStart(destination: BottomBarDestination) {
        prefs().edit().putString("start_tab", destination.name).apply()
    }

    fun startIndex(): Int = launchVisible().indexOf(startDestination()).coerceAtLeast(0)

    /** 待办页是否用四象限视图（跨页面保持） */
    fun quadrantView(): Boolean = prefs().getBoolean("todo_quadrant", false)

    fun setQuadrantView(value: Boolean) {
        prefs().edit().putBoolean("todo_quadrant", value).apply()
    }

    fun indexOf(destination: BottomBarDestination): Int =
        visible().indexOfFirst { it == destination }.coerceAtLeast(0)
}
