package com.yike.focus.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.yike.focus.R
import com.yike.focus.data.AppGuard
import com.yike.focus.data.BoostSettings
import com.yike.focus.data.FocusTimer
import com.yike.focus.data.Reminders
import com.yike.focus.ui.MainActivity

/** 收到闹钟：挑出今天该提醒的待办，发通知，然后排下一次 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // 专注中就别再推每日提醒了，免得打扰
        val running = FocusTimer.state.value
        val busy = running != null && !running.isPaused &&
            (running.kind == "focus" || running.kind == "lock")

        if (!busy) {
            Reminders.dueNow().forEach { todo ->
                Reminders.notifyNow(context, todo.id, todo.title)
                Reminders.markFired(todo.id)
            }
            // 点了「10 分钟后」的也一起补上
            Reminders.snoozedDue().forEach { todo ->
                Reminders.notifyNow(context, todo.id, todo.title)
            }
        }
        Reminders.rescheduleAll(context)
    }

    private companion object {
        const val CHANNEL_ID = "todo_reminder"
    }
}
