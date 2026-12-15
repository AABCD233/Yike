package com.yike.focus.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.yike.focus.data.FocusTimer
import com.yike.focus.ui.screen.lock.LockActivity

/**
 * 锁机用的无障碍服务：
 * 1. 过滤 HOME / BACK 键，锁机期间按了也不生效；
 * 2. 一旦切到别的应用（包括桌面上滑），立刻把锁机页拉回前台。
 */
class LockAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    private var lastActionAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) return
        // 事件很密（一次切应用能打好几个），不加节流会反复拉锁机页造成闪烁
        val now = System.currentTimeMillis()
        if (now - lastActionAt < 500) return
        lastActionAt = now

        val locking = isLocking()
        val focusGuard = !locking &&
            com.yike.focus.data.BoostSettings.blockDesktop &&
            FocusTimer.state.value?.kind == "focus"
        if (!locking && !focusGuard) return

        val pkg = event.packageName?.toString()
        if (pkg == null) {
            // 有些 ROM 不给包名，只能凭自己的前后台状态判断
            if (locking && !com.yike.focus.data.AppState.foreground) {
                    bringBackLock()
            }
            return
        }
        if (pkg == packageName) {
            return
        }
        if (com.yike.focus.data.AppGuard.whitelist().contains(pkg) &&
            com.yike.focus.data.LockSettings.allowWhitelist
        ) return
        if (com.yike.focus.data.AppGuard.isExempt(pkg)) return

        if (locking) {
            // 一刻自己在前台时不要挂遮罩，否则会盖住锁机页的按钮
            if (com.yike.focus.data.AppState.foreground) {
                return
            }
            bringBackLock()
        } else {
            bringBackTimer()
        }
    }

    private fun bringBackTimer() {
        runCatching {
            startActivity(
                Intent(this, com.yike.focus.ui.MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                    putExtra(com.yike.focus.ui.MainActivity.EXTRA_OPEN_FOCUS, true)
                }
            )
        }
    }

    private fun bringBackLock() {
        // 覆盖层已经盖住了，能画悬浮窗时不用再拉 Activity
        if (android.provider.Settings.canDrawOverlays(this)) {
            com.yike.focus.service.LockOverlayService.start(this)
            return
        }
        runCatching {
            startActivity(
                Intent(this, LockActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            )
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!isLocking()) return false
        return when (event.keyCode) {
            KeyEvent.KEYCODE_HOME -> {
                // 锁机时按 HOME 直接跳到白名单应用，而不是回桌面
                openFirstWhitelistApp()
                true
            }
            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_APP_SWITCH -> true
            else -> false
        }
    }

    private fun openFirstWhitelistApp() {
        if (!com.yike.focus.data.LockSettings.allowWhitelist) return
        val target = com.yike.focus.data.AppGuard.whitelist()
            .firstOrNull { it != packageName && packageManager.getLaunchIntentForPackage(it) != null }
            ?: return
        runCatching {
            startActivity(
                packageManager.getLaunchIntentForPackage(target)!!.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    private fun isLocking(): Boolean = FocusTimer.state.value?.kind == "lock"

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: LockAccessibilityService? = null
    }
}

/** 检查并跳转无障碍设置 */
object LockAccessibility {

    private const val SERVICE_CLASS = "com.yike.focus.service.LockAccessibilityService"

    fun enabled(context: Context = com.yike.focus.templateApp): Boolean {
        val expected = ComponentName(context.packageName, SERVICE_CLASS).flattenToString()
        val current = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        return current.split(':').any { it.equals(expected, true) }
    }

    fun openSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
