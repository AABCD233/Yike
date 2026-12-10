package com.yike.focus.data

import android.content.Context
import com.yike.focus.templateApp
import android.content.pm.PackageManager

/**
 * 专注时暂停选定的应用（Shizuku / ADB 权限）。
 * 通过 Shizuku 以 shell 身份执行 `pm suspend/unsuspend`，不依赖隐藏 API 的 AIDL 编译桩。
 */
object AppPause {

    enum class State { NOT_INSTALLED, NO_PERMISSION, READY }

    private fun prefs() = templateApp.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun enabled(): Boolean = prefs().getBoolean("pause_apps_enabled", false)
    fun setEnabled(value: Boolean) = prefs().edit().putBoolean("pause_apps_enabled", value).apply()

    fun selectedLegacy(): Set<String> =
        prefs().getStringSet("pause_apps", emptySet())?.toSet() ?: emptySet()

    /** 当前「专注屏蔽」应用集里的包名 */
    fun selected(): Set<String> =
        AppSets.pauseSet()?.packages
            ?: selectedLegacy()

    fun setSelected(packages: Set<String>) =
        prefs().edit().putStringSet("pause_apps", packages).apply()

    /** Shizuku 是否安装且可用 */
    fun state(): State = runCatching {
        if (!rikka.shizuku.Shizuku.pingBinder()) return State.NOT_INSTALLED
        if (rikka.shizuku.Shizuku.isPreV11()) return State.NOT_INSTALLED
        if (rikka.shizuku.Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            State.READY
        } else {
            State.NO_PERMISSION
        }
    }.getOrDefault(State.NOT_INSTALLED)

    fun requestPermission() {
        runCatching { rikka.shizuku.Shizuku.requestPermission(1001) }
    }

    private fun newProcess(command: String): Process? = runCatching {
        // newProcess 被标注为库内部 API，编译期不可见，运行时反射调用
        val method = rikka.shizuku.Shizuku::class.java.getMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java,
        )
        method.isAccessible = true
        method.invoke(null, arrayOf("sh", "-c", command), null, null) as? Process
    }.getOrNull()

    private fun shell(command: String): Boolean = runCatching {
        newProcess(command)?.waitFor() == 0
    }.getOrDefault(false)

    /** 暂停已选应用，返回成功条数 */
    fun suspendSelected(): Int {
        if (!enabled() || state() != State.READY) return 0
        return selected().count { pkg ->
            shell("pm suspend --user ${android.os.Process.myUid() / 100000} $pkg")
        }
    }

    /** 恢复已选应用，返回成功条数 */
    fun resumeSelected(): Int {
        if (state() != State.READY) return 0
        return selected().count { pkg ->
            shell("pm unsuspend --user ${android.os.Process.myUid() / 100000} $pkg")
        }
    }

    /** 取消所有可能的暂停（退出专注时尽量恢复，避免应用卡在暂停态） */
    fun resumeAllQuietly() {
        if (state() != State.READY) return
        selected().forEach { pkg ->
            shell("pm unsuspend --user ${android.os.Process.myUid() / 100000} $pkg")
        }
    }
}
