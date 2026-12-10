package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp

/** 赞助弹窗：最多一个月弹一次 */
object SponsorPrompt {

    private const val INTERVAL = 30L * 24 * 60 * 60 * 1000

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun shouldShow(): Boolean {
        val last = prefs().getLong("sponsor_last_shown", 0L)
        return System.currentTimeMillis() - last >= INTERVAL
    }

    fun markShown() {
        prefs().edit().putLong("sponsor_last_shown", System.currentTimeMillis()).apply()
    }
}
