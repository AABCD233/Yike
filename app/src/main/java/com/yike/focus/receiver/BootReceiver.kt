package com.yike.focus.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.yike.focus.data.Reminders

/** 开机后把已开启的每日提醒重新排上 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Reminders.start(context)
            com.yike.focus.data.ScheduledLock.schedule(context)
            com.yike.focus.data.ScheduledLock.scheduleExact(context)
            com.yike.focus.data.CountdownReminders.reschedule(context)
            if (com.yike.focus.data.ScheduleMode.useService) {
                com.yike.focus.service.ReminderService.start(context)
            }
        }
    }
}
