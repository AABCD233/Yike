package com.yike.focus.receiver

import android.app.job.JobParameters
import android.app.job.JobService
import kotlin.concurrent.thread
import com.yike.focus.data.CountdownReminders
import com.yike.focus.data.FocusTimer
import com.yike.focus.data.Reminders

/** 定时检查每日提醒，补发被系统吞掉的通知 */
class ReminderJobService : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        thread {
            runCatching {
                if (params?.jobId == 1002) {
                    val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                        .format(java.util.Date())
                    runCatching {
                        java.io.File(filesDir, "alarm_log.txt").appendText("收到后台任务 $time\n")
                    }
                    Reminders.notifyNow(this, 0L, "后台任务测试成功（划掉 App 也能跑）")
                    jobFinished(params, false)
                    return@thread
                }
                val running = FocusTimer.state.value
                val busy = running != null && !running.isPaused &&
                    (running.kind == "focus" || running.kind == "lock")
                if (!busy) {
                    Reminders.dueNow().forEach { todo ->
                        Reminders.notifyNow(this, todo.id, todo.title)
                        Reminders.markFired(todo.id)
                        android.util.Log.i("YikeAlarm", "job fired reminder for ${todo.title}")
                    }
                }
                Reminders.rescheduleAll(this)
                CountdownReminders.reschedule(this)
                // 顺手检查自动备份：这个 Job 每 15 分钟跑一次（App 没开也会被系统叫起来），
                // 不额外加依赖/闹钟，就能做到「不开 App 也备份」
                runCatching { kotlinx.coroutines.runBlocking { com.yike.focus.data.AutoBackup.runIfDue(this@ReminderJobService) } }
            }
            params?.let { jobFinished(it, false) }   // params 可能为 null，直接传会崩
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = true
}
