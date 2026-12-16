package com.yike.focus.data

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import com.yike.focus.receiver.ReminderJobService

/**
 * 闹钟兜底：用系统 JobScheduler 每 15 分钟检查一次到点提醒。
 * 不引入额外依赖，系统级调度，比 WorkManager 轻。
 * 同一个 Job 里也顺带跑自动备份的检查（AutoBackup.runIfDue），所以 App 没开也能备份。
 */
object ReminderJob {

    private const val JOB_ID = 1001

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
