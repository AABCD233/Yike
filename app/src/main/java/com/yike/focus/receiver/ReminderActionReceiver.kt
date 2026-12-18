package com.yike.focus.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import com.yike.focus.data.Reminders

/** 待办提醒通知上的按钮：完成 / 10 分钟后 */
class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val todoId = intent.getLongExtra("todoId", 0L)
        when (intent.action) {
            Reminders.ACTION_COMPLETE -> {
                val title = runCatching { Reminders.completeFromNotification(todoId) }.getOrNull()
                Toast.makeText(
                    context,
                    if (title != null) "已完成「$title」" else "这条待办不能直接打卡，点开 App 看看",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            Reminders.ACTION_SNOOZE -> {
                runCatching { Reminders.snooze(todoId) }
                Toast.makeText(context, "10 分钟后再提醒你", Toast.LENGTH_SHORT).show()
            }
        }
        // 点了按钮就把这条通知收掉
        runCatching {
            NotificationManagerCompat.from(context).cancel(Reminders.notificationId(todoId))
        }
    }
}
