package com.yike.focus.receiver

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.yike.focus.R
import com.yike.focus.data.TodoStore
import com.yike.focus.ui.MainActivity
import java.time.LocalDate

/**
 * 桌面小组件：今日专注时长 + 今日次数/待办数，点按钮可直接进待办或打开始计时。
 * 用 RemoteViews，不引新依赖；数据靠系统周期性刷新 + App 内主动刷新两路。
 */
class YikeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> manager.updateAppWidget(id, build(context)) }
    }

    companion object {

        /** 刷新所有已放置的小组件；在记录写入、App 回前台时调用 */
        fun refresh(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, YikeWidgetProvider::class.java)
                )
                if (ids.isEmpty()) return
                val views = build(context)
                ids.forEach { manager.updateAppWidget(it, views) }
                YikeTodoWidgetProvider.refresh(context)
            }
        }

        private fun build(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_yike)
            val c = WidgetStyle.colors(context)
            views.setInt(R.id.widget_root, "setBackgroundResource", c.background)
            views.setInt(R.id.widget_action_todo, "setBackgroundResource", c.ghostPill)
            views.setTextColor(R.id.widget_brand, c.primaryText)
            views.setTextColor(R.id.widget_date, c.mutedText)
            views.setTextColor(R.id.widget_minutes, c.primaryText)
            views.setTextColor(R.id.widget_unit, c.secondaryText)
            views.setTextColor(R.id.widget_times, c.secondaryText)
            views.setTextColor(R.id.widget_week_label, c.mutedText)
            views.setTextColor(R.id.widget_action_todo, c.primaryText)
            views.setTextColor(R.id.widget_action_focus, 0xFFFFFFFF.toInt())
            val today = LocalDate.now()
            val summary = runCatching {
                TodoStore.summary(TodoStore.dayStartMillis(today), TodoStore.dayEndMillis(today))
            }.getOrNull()
            val seconds = summary?.seconds ?: 0
            val count = summary?.count ?: 0

            // 主数字：不足 1 小时显示分钟，超过 1 小时显示「1.5 小时」这种更好读的写法
            if (seconds >= 3600) {
                views.setTextViewText(R.id.widget_minutes, "%.1f".format(seconds / 3600f))
                views.setTextViewText(R.id.widget_unit, "小时")
            } else {
                views.setTextViewText(R.id.widget_minutes, (seconds / 60).toString())
                views.setTextViewText(R.id.widget_unit, "分钟")
            }
            views.setTextViewText(R.id.widget_times, "今日 $count 次")
            views.setTextViewText(
                R.id.widget_date,
                "%d月%d日".format(today.monthValue, today.dayOfMonth),
            )

            // 最近七天柱状：用 setViewLayoutHeight 直接改高度（minSdk 31 可用）
            val week = runCatching { TodoStore.dailySeconds(7) }.getOrDefault(emptyList())
            val maxSec = week.maxOfOrNull { it.second }?.coerceAtLeast(60) ?: 60
            val barIds = intArrayOf(
                R.id.widget_bar_0, R.id.widget_bar_1, R.id.widget_bar_2, R.id.widget_bar_3,
                R.id.widget_bar_4, R.id.widget_bar_5, R.id.widget_bar_6,
            )
            barIds.forEachIndexed { i, id ->
                val sec = week.getOrNull(i)?.second ?: 0
                views.setInt(
                    id, "setBackgroundResource",
                    if (i == 6) c.barHighlight else c.bar,
                )
                val h = if (sec <= 0) 4 else (4 + 38 * sec / maxSec).coerceIn(6, 42)
                views.setViewLayoutHeight(id, h.toFloat(), android.util.TypedValue.COMPLEX_UNIT_DIP)
            }
            val weekTotal = week.sumOf { it.second }
            views.setTextViewText(
                R.id.widget_week_label,
                if (weekTotal > 0) "最近七天 ${weekTotal / 3600} 小时 ${weekTotal % 3600 / 60} 分"
                else "最近七天还没有记录",
            )

            val openTodo = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            // 「开始专注」直接带参数进 App，App 里再决定开哪一条
            val openFocus = PendingIntent.getActivity(
                context, 1,
                Intent(context, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_OPEN_FOCUS, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            views.setOnClickPendingIntent(R.id.widget_brand, openTodo)
            views.setOnClickPendingIntent(R.id.widget_minutes, openTodo)
            views.setOnClickPendingIntent(R.id.widget_unit, openTodo)
            views.setOnClickPendingIntent(R.id.widget_times, openTodo)
            views.setOnClickPendingIntent(R.id.widget_action_todo, openTodo)
            views.setOnClickPendingIntent(R.id.widget_action_focus, openFocus)
            return views
        }

        private fun minutesLabel(seconds: Int): String {
            if (seconds <= 0) return "0 分钟"
            val h = seconds / 3600
            val m = (seconds % 3600) / 60
            return when {
                h > 0 && m > 0 -> "${h} 小时 ${m} 分"
                h > 0 -> "${h} 小时"
                else -> "${m} 分钟"
            }
        }
    }
}
