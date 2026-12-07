package com.yike.focus.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.yike.focus.receiver.ReminderReceiver
import com.yike.focus.templateApp
import java.time.LocalDate
import java.util.Calendar

/**
 * 每日定时提醒。
 * 双保险：精确闹钟负责准点提醒；另外每 10 分钟做一次自检，
 * 系统把精确闹钟吞掉或手机重启后也能补上一次。
 * 全部走广播，不起常驻服务。
 */
object Reminders {

    private const val CHECK_INTERVAL_MS = 10 * 60 * 1000L

    fun start(context: Context) {
        scheduleCheck(context)
        TodoStore.todos().filter { it.reminderEnabled }.forEach { schedule(context, it) }
    }

    fun schedule(context: Context, todo: Todo) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = exactIntent(context, todo)
        if (!todo.reminderEnabled) {
            alarmManager.cancel(pending)
            return
        }
        val trigger = nextTrigger(todo)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        android.util.Log.i(
            "YikeAlarm",
            "schedule '${todo.title}' at ${java.util.Date(trigger)} canExact=$canExact"
        )
        runCatching {
            if (canExact) {
                // setAlarmClock 会走系统闹钟通道，最不容易被省电策略吞掉
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(trigger, showIntent(context, todo)),
                    pending,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        }
    }

    fun cancel(context: Context, todo: Todo) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(exactIntent(context, todo))
    }

    fun rescheduleAll(context: Context) = start(context)

    /** 每 10 分钟自检一次，成本只有一次广播 */
    private fun scheduleCheck(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + CHECK_INTERVAL_MS,
                CHECK_INTERVAL_MS,
                checkIntent(context),
            )
        }
    }

    private fun showIntent(context: Context, todo: Todo): PendingIntent {
        val launch = android.content.Intent(context, com.yike.focus.ui.MainActivity::class.java)
        return PendingIntent.getActivity(
            context,
            todo.id.toInt(),
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun exactIntent(context: Context, todo: Todo): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_EXACT
            putExtra("todoId", todo.id)
        }
        return PendingIntent.getBroadcast(
            context,
            (todo.id % 100000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun checkIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_CHECK
        }
        return PendingIntent.getBroadcast(
            context,
            999_001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** 今天该提醒、还没提醒过的待办 */
    fun dueNow(): List<Todo> {
        val now = Calendar.getInstance()
        val today = LocalDate.now().toString()
        return TodoStore.todos().filter { todo ->
            if (!todo.reminderEnabled) return@filter false
            // 重复待办只在「今天有安排」的那天提醒
            if (todo.repeatType != RepeatType.NONE && !Repeat.scheduledToday(todo)) return@filter false
            val due = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE) >=
                todo.reminderHour * 60 + todo.reminderMinute
            due && firedOn(todo.id) != today
        }
    }

    fun notifyNow(context: android.content.Context, todoId: Long, title: String) {
        val manager = context.getSystemService(android.app.NotificationManager::class.java) ?: return
        val channelId = "todo_reminder"
        if (manager.getNotificationChannel(channelId) == null) {
            manager.createNotificationChannel(
                android.app.NotificationChannel(
                    channelId, "每日提醒", android.app.NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val pending = android.app.PendingIntent.getActivity(
            context, 0,
            android.content.Intent(context, com.yike.focus.ui.MainActivity::class.java).apply {
                flags = android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP or android.content.Intent.FLAG_ACTIVITY_NEW_TASK
            },
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setSmallIcon(com.yike.focus.R.drawable.ic_launcher_foreground)
            .setContentTitle("今天的待办")
            .setContentText(title)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        runCatching {
            androidx.core.app.NotificationManagerCompat.from(context)
                .notify(todoId.toInt().let { if (it <= 0) 3001 else it }, notification)
        }
    }

    fun markFired(todoId: Long) {
        val prefs = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)
        prefs.edit().putString("fired_$todoId", LocalDate.now().toString()).apply()
    }

    private fun firedOn(todoId: Long): String? =
        templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)
            .getString("fired_$todoId", null)

    /** 重复待办只在有安排的那天响，最多往后找 60 天 */
    private fun nextTrigger(todo: Todo): Long {
        val hour = todo.reminderHour
        val minute = todo.reminderMinute
        val base = nextTrigger(hour, minute)
        if (todo.repeatType == RepeatType.NONE) return base
        val now = java.time.LocalDateTime.now()
        for (offset in 0..60) {
            val date = now.toLocalDate().plusDays(offset.toLong())
            if (!Repeat.scheduledOn(todo, date)) continue
            val candidate = date.atTime(hour, minute)
            if (candidate.isAfter(now)) {
                return candidate.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        }
        return base
    }

    private fun nextTrigger(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) target.add(Calendar.DAY_OF_YEAR, 1)
        return target.timeInMillis
    }

    const val ACTION_EXACT = "com.yike.focus.REMIND_EXACT"
    const val ACTION_CHECK = "com.yike.focus.REMIND_CHECK"
}
