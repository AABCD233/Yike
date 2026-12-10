package com.yike.focus.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class InstalledApp(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isDual: Boolean,
    val icon: ImageBitmap? = null,
)

object InstalledApps {

    /** 读取可启动的应用（含图标），在 IO 线程调用 */
    fun load(context: Context, withIcons: Boolean = true): List<InstalledApp> {
        val pm = context.packageManager
        return pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
            .map { info ->
                InstalledApp(
                    packageName = info.packageName,
                    label = pm.getApplicationLabel(info).toString(),
                    isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    isDual = android.os.Process.myUid().let { _ ->
                        runCatching { pm.getApplicationInfo(info.packageName, 0).uid / 100000 > 0 }
                            .getOrDefault(false)
                    },
                    icon = if (withIcons) runCatching {
                        val d = pm.getApplicationIcon(info.packageName)
                        val bmp = android.graphics.Bitmap.createBitmap(
                            d.intrinsicWidth.coerceAtLeast(1),
                            d.intrinsicHeight.coerceAtLeast(1),
                            android.graphics.Bitmap.Config.ARGB_8888,
                        )
                        val canvas = android.graphics.Canvas(bmp)
                        d.setBounds(0, 0, canvas.width, canvas.height)
                        d.draw(canvas)
                        bmp.asImageBitmap()
                    }.getOrNull() else null,
                )
            }
            .sortedBy { it.label.lowercase() }
    }
}
