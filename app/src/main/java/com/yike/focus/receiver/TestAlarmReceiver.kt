package com.yike.focus.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.yike.focus.data.Reminders

/** 诊断用：10 秒后验证闹钟链路是否通 */
class TestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        android.util.Log.i("YikeAlarm", "test alarm received")
        runCatching {
            val dir = java.io.File("/sdcard/Download/一刻").apply { mkdirs() }
            val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                .format(java.util.Date())
            java.io.File(dir, "alarm_log.txt").appendText("收到闹钟 $time\n")
        }
        Reminders.notifyNow(context, 0L, "闹钟测试成功：这条通知说明闹钟能送到")
    }
}
