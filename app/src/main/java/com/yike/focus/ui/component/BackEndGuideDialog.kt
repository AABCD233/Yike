package com.yike.focus.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.OemPowerGuide
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** 后台保活引导：电池优化 + 自启动/锁定后台 */
@Composable
fun BackEndGuideDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val ignoring = OemPowerGuide.isIgnoringBattery(context)

    OverlayDialog(
        show = true,
        title = "让提醒更可靠",
        summary = "请关闭电池优化并锁定后台，否则从最近任务划掉后会收不到提醒。",
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                if (ignoring) "✓ 电池优化已关闭" else "1. 关闭电池优化（还没关）",
                fontSize = 13.sp,
                color = if (ignoring) colorScheme.primary else colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            TextButton(
                text = "去关闭电池优化",
                onClick = { OemPowerGuide.openBatteryOptimization(context) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Text("2. 允许自启动 / 锁定后台", fontSize = 13.sp, color = colorScheme.onSurface)
            Text(
                "不同品牌名字不一样：小米叫「自启动」，华为叫「应用启动管理」，OPPO/vivo 在「后台管理」里",
                fontSize = 11.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
            TextButton(
                text = "去自启动设置",
                onClick = {
                    if (OemPowerGuide.autoStartIntent(context) == null) {
                        OemPowerGuide.openAppDetails(context)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            TextButton(
                text = "打开本应用详情",
                onClick = { OemPowerGuide.openAppDetails(context) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "小提示：多任务里长按一刻的卡片可以「锁定」，锁定后划掉也不会被清理。",
                fontSize = 11.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = "知道了",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
