package com.yike.focus.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Process
import android.provider.Settings
import android.text.TextUtils
import com.yike.focus.templateApp

/** 前台应用检测 + 白名单存取。 */
object AppGuard {

    fun hasUsageAccess(): Boolean {
        val context = templateApp
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasOverlayAccess(): Boolean = Settings.canDrawOverlays(templateApp)

    fun openUsageAccessSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openOverlaySettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /** 当前桌面启动器的包名 */
    fun homePackage(): String? {
        val context = templateApp
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return context.packageManager.resolveActivity(homeIntent, 0)?.activityInfo?.packageName
    }

    /** 最近一次切到前台的应用（包名 + 类名），类名用来识别多任务页 */
    fun foregroundApp(): Pair<String, String?>? {
        val context = templateApp
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return null
        val now = System.currentTimeMillis()
        val events = manager.queryEvents(now - 15_000, now)
        var lastPackage: String? = null
        var lastClass: String? = null
        var lastTs = 0L
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND && event.timeStamp >= lastTs) {
                lastTs = event.timeStamp
                lastPackage = event.packageName
                lastClass = event.className
            }
        }
        val pkg = lastPackage ?: return null
        return pkg to lastClass
    }

    /** 当前是不是停在多任务（最近任务）界面 */
    fun isRecents(pkg: String, className: String?): Boolean {
        if (pkg != "com.android.systemui") return false
        val cls = className?.lowercase() ?: return false
        return cls.contains("recents") || cls.contains("overview") || cls.contains("launcherui")
    }

    /** 最近一次切到前台的应用包名 */
    fun foregroundPackage(): String? {
        val context = templateApp
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return null
        val now = System.currentTimeMillis()
        val events = manager.queryEvents(now - 15_000, now)
        var lastPackage: String? = null
        var lastTs = 0L
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND && event.timeStamp >= lastTs) {
                lastTs = event.timeStamp
                lastPackage = event.packageName
            }
        }
        return lastPackage
    }

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** 这些系统组件不拦：拦了会选不了图片、打不开文件选择器 */
    private val defaultWhitelist = setOf(
        "com.android.providers.media",
        "com.android.providers.media.module",
        "com.google.android.providers.media.module",
        "com.android.providers.downloads",
        "com.android.providers.downloads.ui",
        "com.android.documentsui",
        "com.google.android.documentsui",
        "com.android.photopicker",
        "com.google.android.photopicker",
        "com.android.intentresolver",
        "com.google.android.intentresolver",
    )

    /** 系统组件：选文件、拍照、媒体库、权限弹窗，默认放行，但用户可以在列表里取消 */
    // 这个集合要靠 PackageManager 查十几个 Intent，而 GuardService 每 1.2 秒就会问一次
    // （isExempt / whitelist 都会走到这里），不缓存的话一直在后台跑 binder 查询。
    @Volatile
    private var defaultCache: Set<String>? = null

    fun invalidateDefaults() {
        defaultCache = null
    }

    fun defaultPackages(): Set<String> {
        defaultCache?.let { return it }
        val extra = mutableSetOf(
            "com.android.providers.media",
            "com.android.providers.media.module",
            "com.google.android.providers.media.module",
            "com.android.providers.downloads",
            "com.android.providers.downloads.ui",
            "com.android.documentsui",
            "com.google.android.documentsui",
            "com.android.photopicker",
            "com.google.android.photopicker",
            "com.android.intentresolver",
            "com.google.android.intentresolver",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.camera",
            "com.google.android.GoogleCamera",
            "com.android.gallery3d",
            "com.miui.gallery",
            "com.coloros.gallery3d",
        )
        extra += pickerPackages()
        extra += intentHandlerPackages(
            Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE),
            Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE_SECURE),
            Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"),
            Intent(Intent.ACTION_CREATE_DOCUMENT).setType("*/*"),
            Intent(android.provider.MediaStore.ACTION_PICK_IMAGES),
        )
        // 桌面不放进默认白名单，否则「禁止桌面和多任务」会失效
        val home = homePackage()
        if (home != null) extra.remove(home)
        val result = extra.toSet()
        defaultCache = result
        return result
    }

    private fun intentHandlerPackages(vararg intents: Intent): Set<String> {
        val pm = templateApp.packageManager
        val found = mutableSetOf<String>()
        intents.forEach { intent ->
            runCatching {
                pm.queryIntentActivities(intent.addCategory(Intent.CATEGORY_DEFAULT), 0)
                    .forEach { found += it.activityInfo.packageName }
            }
        }
        return found
    }

    /** 动态找出系统里负责「选图片 / 选文件」的应用，各家长得不一样，不能写死包名 */
    private fun pickerPackages(): Set<String> {
        val context = templateApp
        val pm = context.packageManager
        val intents = listOf(
            Intent(Intent.ACTION_PICK).setType("image/*"),
            Intent(Intent.ACTION_GET_CONTENT).setType("image/*"),
            Intent(Intent.ACTION_GET_CONTENT).setType("*/*"),
            Intent("android.provider.action.PICK_IMAGES"),
            Intent("android.provider.action.PICK_IMAGES").setType("image/*"),
        )
        val found = mutableSetOf<String>()
        intents.forEach { intent ->
            runCatching {
                pm.queryIntentActivities(intent.addCategory(Intent.CATEGORY_DEFAULT), 0)
                    .forEach { found += it.activityInfo.packageName }
            }
        }
        return found
    }

    /** 旧的锁定白名单（用于迁移） */
    fun whitelistLegacy(): Set<String> = whitelistAllLegacy()

    private fun whitelistAllLegacy(): Set<String> {
        val user = prefs().getStringSet("guard_whitelist", emptySet()) ?: emptySet()
        val defaults = defaultPackages().filter {
            it !in (prefs().getStringSet("guard_disabled_defaults", emptySet()) ?: emptySet())
        }
        return user + defaults
    }

    fun whitelist(): Set<String> {
        AppSets.whitelistPackages().let { if (it.isNotEmpty()) return it }
        val user = prefs().getStringSet("guard_whitelist", emptySet()) ?: emptySet()
        val disabled = prefs().getStringSet("guard_disabled_defaults", emptySet()) ?: emptySet()
        return (user + defaultPackages()) - disabled
    }

    /** 列表里展示的全部条目：默认项 + 用户加的 */
    fun allWhitelisted(): Set<String> = whitelist()

    fun disabledDefaults(): Set<String> =
        prefs().getStringSet("guard_disabled_defaults", emptySet())?.toSet() ?: emptySet()

    /** 保存用户勾选结果：用户新增写进 guard_whitelist，取消的默认项写进 guard_disabled_defaults */
    fun saveSelection(selected: Set<String>, defaults: Set<String> = defaultPackages()) {
        val userAdded = selected - defaults
        val disabled = defaults - selected
        prefs().edit()
            .putStringSet("guard_whitelist", userAdded)
            .putStringSet("guard_disabled_defaults", disabled)
            .apply()
    }

    /** 只返回用户自己加的，默认白名单不写进设置里 */
    fun userWhitelist(): Set<String> =
        prefs().getStringSet("guard_whitelist", emptySet())?.toSet() ?: emptySet()

    fun setWhitelist(packages: Set<String>) {
        prefs().edit().putStringSet("guard_whitelist", packages).apply()
    }

    /** 我们自己的包、系统界面、桌面启动器都不拦 */
    fun isExempt(pkg: String): Boolean {
        val context = templateApp
        if (pkg == context.packageName) return true
        if (pkg in defaultPackages()) return true
        if (pkg in pickerPackages()) return true
        if (pkg == "com.android.systemui") return true
        val launcher = context.packageManager.getLaunchIntentForPackage(pkg) != null
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val home = context.packageManager.resolveActivity(homeIntent, 0)?.activityInfo?.packageName
        if (home != null && TextUtils.equals(home, pkg)) return true
        return launcher && pkg == home
    }
}
