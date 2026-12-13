package com.yike.focus.receiver

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.yike.focus.R
import com.yike.focus.data.TodoStore
import com.yike.focus.ui.MainActivity

/** 今日待办小组件：列出前三条待办，点任意一条进 App 开始 */
class YikeTodoWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> manager.updateAppWidget(id, build(context)) }
    }

    companion object {

        fun refresh(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, YikeTodoWidgetProvider::class.java)
                )
                if (ids.isEmpty()) return
                val views = build(context)
                ids.forEach { manager.updateAppWidget(it, views) }
            }
        }

        private fun build(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_yike_todos)
            val c = WidgetStyle.colors(context)
            views.setInt(R.id.widget_root, "setBackgroundResource", c.background)
            views.setTextColor(R.id.todo_widget_count, c.mutedText)
            views.setTextColor(R.id.todo_widget_empty, c.mutedText)
            intArrayOf(
                R.id.todo_widget_title_0, R.id.todo_widget_title_1, R.id.todo_widget_title_2,
            ).forEach { views.setTextColor(it, c.primaryText) }
            intArrayOf(
                R.id.todo_widget_sub_0, R.id.todo_widget_sub_1, R.id.todo_widget_sub_2,
            ).forEach { views.setTextColor(it, c.secondaryText) }
            val todos = runCatching { TodoStore.todos() }.getOrDefault(emptyList())
            views.setTextViewText(R.id.todo_widget_count, "${todos.size} 条")

            val rowIds = intArrayOf(
                R.id.todo_widget_row_0, R.id.todo_widget_row_1, R.id.todo_widget_row_2,
            )
            val titleIds = intArrayOf(
                R.id.todo_widget_title_0, R.id.todo_widget_title_1, R.id.todo_widget_title_2,
            )
            val subIds = intArrayOf(
                R.id.todo_widget_sub_0, R.id.todo_widget_sub_1, R.id.todo_widget_sub_2,
            )

            val openApp = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            rowIds.forEachIndexed { i, rowId ->
                val todo = todos.getOrNull(i)
                if (todo == null) {
                    views.setViewVisibility(rowId, View.GONE)
                } else {
                    views.setViewVisibility(rowId, View.VISIBLE)
                    views.setTextViewText(titleIds[i], todo.title)
                    views.setTextViewText(subIds[i], subtitleOf(todo))
                    views.setOnClickPendingIntent(rowId, openApp)
                }
            }
            views.setViewVisibility(
                R.id.todo_widget_empty,
                if (todos.isEmpty()) View.VISIBLE else View.GONE,
            )
            return views
        }

        private fun subtitleOf(todo: com.yike.focus.data.Todo): String = when (todo.kind) {
            com.yike.focus.data.TodoKind.GOAL -> "定目标 · 共 %.0f 小时".format(todo.targetHours)
            com.yike.focus.data.TodoKind.HABIT -> "每天 ${todo.dailyMin} 分钟"
            else -> when (todo.timerMode) {
                com.yike.focus.data.TimerMode.COUNTUP -> "正向计时"
                com.yike.focus.data.TimerMode.NONE -> "不计时"
                else -> "${todo.durationMin} 分钟 · ${todo.totalRounds} 轮"
            }
        }
    }
}
