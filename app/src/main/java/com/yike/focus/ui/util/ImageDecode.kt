package com.yike.focus.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlin.math.max

/**
 * 按屏幕实际像素算采样率解码背景图。
 * 以前写死 inSampleSize = 2：4000 宽的图只剩 2000 宽，高分屏上会发糊；
 * 现在以「屏幕长边」为目标，解到够铺满屏幕就停，既清楚又不浪费内存。
 */
object ImageDecode {

    /** 解码到长边不低于 maxSide（原图比它小就原样解） */
    fun decodeForScreen(path: String, context: Context): Bitmap? {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? android.view.WindowManager
        val bounds = android.graphics.Rect()
        wm?.currentWindowMetrics?.getBounds(bounds)
        val maxSide = max(bounds.width(), bounds.height()).takeIf { it > 0 }
            ?: context.resources.displayMetrics.let { max(it.widthPixels, it.heightPixels) }
        return decode(path, maxSide)
    }

    fun decode(path: String, maxSide: Int): Bitmap? {
        val probe = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, probe)
        if (probe.outWidth <= 0 || probe.outHeight <= 0) return null
        var sample = 1
        while (max(probe.outWidth, probe.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return runCatching { BitmapFactory.decodeFile(path, opts) }.getOrNull()
    }
}
