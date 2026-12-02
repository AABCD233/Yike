package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp

/** 定时任务的保活方式 */
object ScheduleMode {

    /** true = 前台服务常驻（最准，有常驻通知）；false = 精确闹钟 + 兜底轮询 */
    var useService: Boolean
        get() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)
            .getBoolean("schedule_use_service", false)
        set(value) = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)
            .edit().putBoolean("schedule_use_service", value).apply()
}
