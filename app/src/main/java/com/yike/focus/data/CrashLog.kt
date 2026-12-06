package com.yike.focus.data

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 崩溃时把堆栈写到「下载/一刻/crash_*.txt」，方便用户在打不开 App 时也能取日志 */
object CrashLog {

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { write(app, throwable) }
            previous?.uncaughtException(thread, throwable)
        }
        // 启动成功也留一条，方便判断是启动后崩溃还是根本没起来
        runCatching {
            File(dir(), "started.txt").writeText(
                "启动成功 " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            )
        }
    }

    private fun dir(): File {
        val candidates = listOf(
            File("/sdcard/Download/一刻"),
            File("/storage/emulated/0/Download/一刻"),
        )
        candidates.forEach { d ->
            if (d.exists() || d.mkdirs()) return d
        }
        return File("/data/local/tmp")
    }

    private fun write(context: Context, throwable: Throwable) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val text = buildString {
            append("time: ").append(Date()).append('\n')
            append("version: ").append(runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }.getOrDefault("?")).append('\n')
            append("thread: ").append(Thread.currentThread().name).append('\n')
            append(android.util.Log.getStackTraceString(throwable))
        }
        File(dir(), "crash_$stamp.txt").writeText(text)
    }
}
