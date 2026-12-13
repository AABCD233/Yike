package com.yike.focus.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * 有背景图的卡片统一的压暗层：整体压一层 + 顶部略轻、底部略重的纵向渐变。
 * 待办卡片和倒数日卡片共用，保证两处观感一致。
 */
@Composable
fun BoxScope.CardScrim(strength: Float) {
    val base = strength.coerceIn(0.15f, 0.75f)
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(Color.Black.copy(alpha = base)),
    )
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = base * 0.35f),
                        Color.Transparent,
                        Color.Black.copy(alpha = base * 0.55f),
                    )
                )
            ),
    )
}

/**
 * 取图片左上区域（文字所在位置）的平均亮度，用来决定压白字还是黑字。
 * 0 = 全黑，1 = 全白。采样到 24×24 就够了，别为了这个解码大图。
 */
fun brightnessOf(bitmap: android.graphics.Bitmap): Float {
    return runCatching {
        val small = android.graphics.Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        var sum = 0.0
        var count = 0
        val px = IntArray(24 * 12)
        small.getPixels(px, 0, 24, 0, 0, 24, 12) // 只取上半部分，文字在这
        px.forEach { c ->
            val r = (c shr 16 and 0xFF) / 255f
            val g = (c shr 8 and 0xFF) / 255f
            val b = (c and 0xFF) / 255f
            sum += (0.2126 * r + 0.7152 * g + 0.0722 * b)
            count++
        }
        if (small !== bitmap) small.recycle()
        if (count == 0) 0.5f else (sum / count).toFloat()
    }.getOrDefault(0.5f)
}

/** 背景偏亮时用深色文字，偏暗时用白字 */
fun textColorFor(brightness: Float): Color =
    if (brightness > 0.55f) Color(0xFF1B1F23) else Color.White

/** 关掉遮罩时的保底：只在底部压很轻的一层，避免文字飘在亮图上 */
@Composable
fun BoxScope.CardScrimLight() {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.28f))
                )
            ),
    )
}
