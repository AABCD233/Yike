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
            }
        }

        private fun build(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_yike)
            val today = LocalDate.now()
            val summary = runCatching {
                TodoStore.summary(TodoStore.dayStartMillis(today), TodoStore.dayEndMillis(today))
            }.getOrNull()
            val seconds = summary?.seconds ?: 0
            val count = summary?.count ?: 0
            val pendingTodos = runCatching { TodoStore.todos().size }.getOrDefault(0)

            views.setTextViewText(R.id.widget_minutes, minutesLabel(seconds))
            views.setTextViewText(
                R.id.widget_detail,
                when {
                    count > 0 -> "今日 $count 次 · 待办 $pendingTodos 条"
                    pendingTodos > 0 -> "今天还没开始 · 待办 $pendingTodos 条"
                    else -> "今天还没开始"
                },
            )

            val openApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_title, openApp)
            views.setOnClickPendingIntent(R.id.widget_brand, openApp)
            views.setOnClickPendingIntent(R.id.widget_minutes, openApp)
            views.setOnClickPendingIntent(R.id.widget_detail, openApp)

            // 两颗按钮都打开 App；专注页由 App 内部决定从哪进入，避免小组件直接起服务
            views.setOnClickPendingIntent(R.id.widget_action_todo, openApp)
            views.setOnClickPendingIntent(R.id.widget_action_focus, openApp)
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
