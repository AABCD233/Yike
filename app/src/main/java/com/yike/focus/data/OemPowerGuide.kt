package com.yike.focus.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/** 各家 ROM 的自启动/后台管理入口，找不到就回退到应用详情与电池优化 */
object OemPowerGuide {

    data class Entry(val label: String, val intent: Intent?)

    fun brand(): String = (Build.MANUFACTURER + " " + Build.BRAND).lowercase()

    /** 尽量跳「自启动管理」，跳不过去返回 null */
    fun autoStartIntent(context: Context): Intent? {
        val pkg = context.packageName
        val candidates = mutableListOf<Intent>()
        val b = brand()
        when {
            b.contains("xiaomi") || b.contains("redmi") || b.contains("poco") -> {
                candidates += Intent().setComponent(
                    android.content.ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity"
                    )
                )
                candidates += Intent("miui.intent.action.OP_AUTO_START")
            }
            b.contains("huawei") || b.contains("honor") -> {
                candidates += Intent().setComponent(
                    android.content.ComponentName(
                        "com.huawei.systemmanager",
                        "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                    )
                )
                candidates += Intent().setComponent(
                    android.content.ComponentName(
                        "com.huawei.systemmanager",
                        "com.huawei.systemmanager.optimize.process.ProtectActivity"
                    )
                )
            }
            b.contains("oppo") || b.contains("realme") || b.contains("oneplus") -> {
                candidates += Intent().setComponent(
                    android.content.ComponentName(
                        "com.coloros.safecenter",
                        "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                    )
                )
                candidates += Intent().setComponent(
                    android.content.ComponentName(
                        "com.oplus.safecenter",
                        "com.oplus.safecenter.permission.startup.StartupAppListActivity"
                    )
                )
            }
            b.contains("vivo") || b.contains("iqoo") -> {
                candidates += Intent().setComponent(
                    android.content.ComponentName(
                        "com.vivo.permissionmanager",
                        "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
                    )
                )
                candidates += Intent().setComponent(
                    android.content.ComponentName(
                        "com.iqoo.secure",
                        "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"
                    )
                )
            }
            b.contains("samsung") -> {
                candidates += Intent().setComponent(
                    android.content.ComponentName(
                        "com.samsung.android.lool",
                        "com.samsung.android.sm.ui.battery.BatteryActivity"
                    )
                )
            }
            b.contains("meizu") -> {
                candidates += Intent().setComponent(
                    android.content.ComponentName(
                        "com.meizu.safe",
                        "com.meizu.safe.permission.SmartBGActivity"
                    )
                )
            }
        }
        candidates.forEach { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isSuccess) return intent
        }
        return null
    }

    fun openAppDetails(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openBatteryOptimization(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun isIgnoringBattery(context: Context): Boolean {
        val pm = context.getSystemService(android.os.PowerManager::class.java) ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }
}
