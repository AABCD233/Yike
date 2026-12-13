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
