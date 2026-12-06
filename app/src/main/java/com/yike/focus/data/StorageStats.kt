package com.yike.focus.data

import android.content.Context
import java.io.File

/** 统计 App 各部分占用，并清理缓存 */
object StorageStats {

    data class Item(val label: String, val bytes: Long)

    private fun sizeOf(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun items(context: Context): List<Item> = listOf(
        Item("安装包（APK）", runCatching {
            File(context.packageManager.getPackageInfo(context.packageName, 0).applicationInfo!!.sourceDir).length()
        }.getOrDefault(0L)),
        Item("数据库", sizeOf(File(context.filesDir.parentFile, "databases"))),
        Item("待办卡片背景", sizeOf(File(context.filesDir, "todo_bg"))),
        Item("倒数日卡片背景", sizeOf(File(context.filesDir, "countdown_bg"))),
        Item("缓存（可清理）", sizeOf(context.cacheDir)),
        Item("其他文件", sizeOf(context.filesDir) -
            sizeOf(File(context.filesDir, "todo_bg")) -
            sizeOf(File(context.filesDir, "countdown_bg"))),
    )

    fun total(context: Context): Long = items(context).sumOf { it.bytes }

    fun cleanCache(context: Context): Long {
        val before = sizeOf(context.cacheDir)
        runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
        return before - sizeOf(context.cacheDir)
    }

    /** 删除数据库里已经没有引用的卡片背景图，返回释放的字节数 */
    fun cleanOrphanImages(context: Context): Long {
        val referenced = (TodoStore.todos().mapNotNull { it.bgPath } +
            Countdowns.all().mapNotNull { it.imagePath })
            .map { runCatching { File(it).canonicalPath }.getOrDefault(it) }
            .toSet()
        var freed = 0L
        listOf("todo_bg", "countdown_bg").forEach { dirName ->
            val dir = File(context.filesDir, dirName)
            dir.listFiles()?.forEach { file ->
                val path = runCatching { file.canonicalPath }.getOrDefault(file.absolutePath)
                if (path !in referenced) {
                    val size = file.length()
                    if (runCatching { file.delete() }.getOrDefault(false)) freed += size
                }
            }
        }
        return freed
    }

    fun format(bytes: Long): String = when {
        bytes >= 1024L * 1024 * 1024 -> "%.1f GB".format(bytes / 1024.0 / 1024 / 1024)
        bytes >= 1024L * 1024 -> "%.1f MB".format(bytes / 1024.0 / 1024)
        bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
        else -> "$bytes B"
    }
}
