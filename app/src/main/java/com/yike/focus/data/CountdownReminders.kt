package com.yike.focus.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.yike.focus.receiver.CountdownReceiver
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** 倒数日提醒：提前 N 天的固定时刻各排一个精确闹钟 */
object CountdownReminders {

    fun reschedule(context: Context) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        // 先清掉旧的全部
        Countdowns.all().forEach { c -> cancel(context, c) }
        val now = LocalDateTime.now()
        Countdowns.all().forEach { c ->
            val targets = runCatching { listOf(c.nextDate()) }.getOrDefault(emptyList())
            c.reminders.forEach { offset ->
                targets.forEach { date ->
                    val at = date.minusDays(offset.toLong()).atTime(c.hour, c.minute)
                    if (!at.isAfter(now)) return@forEach
                    val intent = Intent(context, CountdownReceiver::class.java).apply {
                        putExtra("title", c.title)
                        putExtra("date", c.date)
                        putExtra("offset", offset)
                    }
                    val pending = PendingIntent.getBroadcast(
                        context,
                        (c.id * 31 + offset).toInt(),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val canExact = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S ||
                        alarm.canScheduleExactAlarms()
                    runCatching {
                        if (canExact) {
                            val show = PendingIntent.getActivity(
                                context,
                                (c.id * 31 + offset).toInt(),
                                Intent(context, com.yike.focus.ui.MainActivity::class.java),
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                            )
                            alarm.setAlarmClock(AlarmManager.AlarmClockInfo(ms, show), pending)
                        } else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pending)
                    }
                }
            }
        }
    }

    fun cancel(context: Context, c: Countdown) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        c.reminders.forEach { offset ->
            val intent = Intent(context, CountdownReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                (c.id * 31 + offset).toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarm.cancel(pending)
        }
    }
}
