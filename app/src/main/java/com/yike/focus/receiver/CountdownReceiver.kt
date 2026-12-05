package com.yike.focus.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.yike.focus.ui.util.Notify
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class CountdownReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: return
        val date = intent.getStringExtra("date") ?: return
        val days = runCatching {
            ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(date))
        }.getOrDefault(0)
        Notify.countdown(context, title, days)
        // 重复的倒数日：把下一次的提醒重新排上
        com.yike.focus.data.CountdownReminders.reschedule(context)
    }
}
