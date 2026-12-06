package com.yike.focus.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.yike.focus.data.Reminders

/** 诊断用：10 秒后验证闹钟链路是否通 */
class TestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        android.util.Log.i("YikeAlarm", "test alarm received")
        Reminders.notifyNow(context, 0L, "闹钟测试成功：这条通知说明闹钟能送到")
    }
}
