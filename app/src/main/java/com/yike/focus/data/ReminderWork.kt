package com.yike.focus.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * 闹钟兜底：有些 ROM 会把 AlarmManager 的闹钟直接吞掉，
 * 这里每 15 分钟醒一次，检查有没有到点的每日提醒，有就补发通知。
 */
class ReminderWork(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val context = applicationContext
        runCatching {
            val running = FocusTimer.state.value
            val busy = running != null && !running.isPaused &&
                (running.kind == "focus" || running.kind == "lock")
            if (!busy) {
                Reminders.dueNow().forEach { todo ->
                    Reminders.notifyNow(context, todo.id, todo.title)
                    Reminders.markFired(todo.id)
                    android.util.Log.i("YikeAlarm", "worker fired reminder for ${todo.title}")
                }
            }
            Reminders.rescheduleAll(context)
            CountdownReminders.reschedule(context)
        }
        return Result.success()
    }

    companion object {
        private const val NAME = "yike_reminder_watch"

        fun ensure(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<ReminderWork>(15, TimeUnit.MINUTES).build()
                WorkManager.getInstance(context)
                    .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
            }
        }
    }
}
