package com.yike.focus.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * 有背景图的卡片统一的压暗层：整体压一层 + 上浅下深的渐变。
 * 待办卡片和倒数日共用，强度一致；是否启用由「显示设置」里的开关决定。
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
