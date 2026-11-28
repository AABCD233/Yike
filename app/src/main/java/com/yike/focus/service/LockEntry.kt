package com.yike.focus.service

import android.content.Context
import android.content.Intent
import com.yike.focus.ui.screen.lock.LockActivity

/** 统一入口：能画悬浮窗就用常驻覆盖层，否则退回 Activity */
object LockEntry {

    fun start(context: Context) {
        if (android.provider.Settings.canDrawOverlays(context)) {
            LockOverlayService.start(context)
        } else {
            runCatching {
                context.startActivity(
                    Intent(context, LockActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}
