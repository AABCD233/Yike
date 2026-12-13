package com.yike.focus.receiver

import android.content.Context
import android.content.res.Configuration
import android.widget.RemoteViews
import com.yike.focus.R

/**
 * 小组件的配色：跟着系统的明暗走，也尊重 App 里手动选的主题。
 * RemoteViews 拿不到 Compose 的 colorScheme，所以这里直接用两套固定色。
 */
internal object WidgetStyle {

    data class Colors(
        val background: Int,
        val ghostPill: Int,
        val bar: Int,
        val barHighlight: Int,
        val primaryText: Int,
        val secondaryText: Int,
        val mutedText: Int,
    )

    private val dark = Colors(
        background = R.drawable.widget_bg_dark,
        ghostPill = R.drawable.widget_pill_ghost_dark,
        bar = R.drawable.widget_bar_dark,
        barHighlight = R.drawable.widget_bar_highlight_dark,
        primaryText = 0xFFFFFFFF.toInt(),
        secondaryText = 0xFFB9C2CB.toInt(),
        mutedText = 0xFF8B959E.toInt(),
    )

    private val light = Colors(
        background = R.drawable.widget_bg_light,
        ghostPill = R.drawable.widget_pill_ghost_light,
        bar = R.drawable.widget_bar_light,
        barHighlight = R.drawable.widget_bar_highlight_light,
        primaryText = 0xFF1B1F23.toInt(),
        secondaryText = 0xFF4E5A63.toInt(),
        mutedText = 0xFF7C8890.toInt(),
    )

    fun isDark(context: Context): Boolean {
        // color_mode: 0=跟随系统 1=浅色 2=深色（Miuix ColorMode 的取值）
        val mode = runCatching {
            context.getSharedPreferences("settings", Context.MODE_PRIVATE).getInt("color_mode", 0)
        }.getOrDefault(0)
        if (mode == 2) return true
        if (mode == 1) return false
        val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return night == Configuration.UI_MODE_NIGHT_YES
    }

    fun colors(context: Context): Colors = if (isDark(context)) dark else light

    /** 统一套一遍背景与文字色，省得每个组件都写一遍 */
    fun apply(views: RemoteViews, colors: Colors, bgViewId: Int = -1) {
        views.setInt(bgViewId, "setBackgroundResource", colors.background)
    }
}
