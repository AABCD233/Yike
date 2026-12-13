package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp

/** 有背景图的卡片是否压一层遮罩，两个开关放在「显示设置」里 */
object ScrimPrefs {

    /** 改了开关要能让界面重组 */
    val version = androidx.compose.runtime.mutableIntStateOf(0)

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** 待办卡片遮罩 */
    var todoCard: Boolean
        get() = prefs().getBoolean("scrim_todo_card", true)
        set(value) = prefs().edit().putBoolean("scrim_todo_card", value).apply()

    /** 倒数日卡片遮罩 */
    var countdown: Boolean
        get() = prefs().getBoolean("scrim_countdown", true)
        set(value) = prefs().edit().putBoolean("scrim_countdown", value).apply()

    /** 遮罩强度（0.20–0.75），默认 0.45 */
    var strength: Float
        get() = prefs().getFloat("scrim_strength", 0.45f).coerceIn(0.15f, 0.75f)
        set(value) = prefs().edit().putFloat("scrim_strength", value.coerceIn(0.15f, 0.75f)).apply()
}
