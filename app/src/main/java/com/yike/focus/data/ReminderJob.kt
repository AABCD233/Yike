package com.yike.focus.data

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import com.yike.focus.receiver.ReminderJobService

/**
 * 闹钟兜底：用系统 JobScheduler 每 15 分钟检查一次到点提醒。
 * 不引入额外依赖，系统级调度，比 WorkManager 轻。
 */
object ReminderJob {

    private const val JOB_ID = 1001

    /** 诊断用：10 秒后触发一次后台任务 */
    fun scheduleTest(context: Context) {
        runCatching {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            val component = ComponentName(context, ReminderJobService::class.java)
            val info = JobInfo.Builder(1002, component)
                .setMinimumLatency(10_000L)
                .setOverrideDeadline(30_000L)
                .build()
            scheduler.schedule(info)
            android.util.Log.i("YikeAlarm", "test job scheduled")
        }
    }

    fun schedule(context: Context) {
        runCatching {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            if (scheduler.getPendingJob(JOB_ID) != null) return
            val component = ComponentName(context, ReminderJobService::class.java)
            val info = JobInfo.Builder(JOB_ID, component)
                .setPeriodic(15 * 60 * 1000L)
                .setPersisted(true)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_NONE)
                .build()
            scheduler.schedule(info)
            android.util.Log.i("YikeAlarm", "job scheduled")
        }
    }
}
