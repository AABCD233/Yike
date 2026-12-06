package com.yike.focus.ui.component.bottombar

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import com.yike.focus.templateApp

/** 底栏显示哪些页，用户可以自己勾 */
object TabPrefs {

    val version = mutableIntStateOf(0)

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun hidden(): Set<String> = prefs().getStringSet("hidden_tabs", emptySet()) ?: emptySet()

    fun setHidden(value: Set<String>) {
        prefs().edit().putStringSet("hidden_tabs", value).apply()
        version.value++
    }

    /** 「设置」永远在底栏，不参与隐藏 */
    fun visible(): List<BottomBarDestination> =
        BottomBarDestination.entries.filter {
            it == BottomBarDestination.Me || it.name !in hidden()
        }.ifEmpty { listOf(BottomBarDestination.Me) }

    fun indexOf(destination: BottomBarDestination): Int =
        visible().indexOfFirst { it == destination }.coerceAtLeast(0)
}
