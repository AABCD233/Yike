package com.yike.focus.ui.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.yike.focus.R
import com.yike.focus.ui.MainActivity

/** 专注结束提醒：一个通知渠道 + 一条通知，不搞推送服务。 */
object Notify {

    private const val CHANNEL_ID = "focus_done"
    private const val CHANNEL_NAME = "专注提醒"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "番茄钟结束、休息结束时的提醒"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    /** 倒数日提醒 */
    fun countdown(context: Context, title: String, daysLeft: Long) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel("countdown") == null) {
            manager.createNotificationChannel(
                NotificationChannel("countdown", "倒数日提醒", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "考试、纪念日等倒数提醒"
                    enableVibration(true)
                }
            )
        }
        val text = when {
            daysLeft > 0 -> "还有 $daysLeft 天"
            daysLeft == 0L -> "就是今天"
            else -> "已经过去 ${-daysLeft} 天"
        }
        val notification = NotificationCompat.Builder(context, "countdown")
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify((title.hashCode() and 0xFFFF) + 1000, notification)
        }
    }

    /** AI 定时提醒：标题是提醒名字，正文是 AI 写的 */
    fun aiReminder(context: Context, title: String, text: String) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel("ai_reminder") == null) {
            manager.createNotificationChannel(
                NotificationChannel("ai_reminder", "AI 定时提醒", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "到点由 AI 写内容发的提醒"
                    enableVibration(true)
                }
            )
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pending = PendingIntent.getActivity(
            context,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, "ai_reminder")
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify((title.hashCode() and 0xFFFF) + 3000, notification)
        }
    }

    fun leavingFocus(context: Context, title: String) {
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("你离开专注页了")
            .setContentText("「$title」还在计时，回来继续")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(1002, notification) }
    }

    fun focusDone(context: Context, title: String, seconds: Int) {
        ensureChannel(context)
        // 不在前台时，借悬浮窗权限把计时页拉起来，让用户看到完成框而不是只有一条通知
        if (!com.yike.focus.data.AppState.foreground && com.yike.focus.data.AppGuard.hasOverlayAccess()) {
            runCatching {
                context.startActivity(
                    android.content.Intent(context, MainActivity::class.java).apply {
                        addFlags(
                            android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                                android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                                android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )
                        putExtra(MainActivity.EXTRA_SHOW_FINISH, true)
                    }
                )
            }
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pending = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val minutes = (seconds / 60).coerceAtLeast(1)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("专注结束")
            .setContentText("「$title」完成了 $minutes 分钟，去记录里看看")
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(1001, notification)
        }
    }
}
