package com.yike.focus.ui.screen.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** 第一次安装时的免责声明页 */
@Composable
fun DisclaimerScreen(onAccept: () -> Unit, onReject: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(com.yike.focus.ui.theme.tpPageBg())
            .padding(20.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text("使用前请阅读", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        Spacer(Modifier.height(16.dp))
        Card(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                Text(
                    "「一刻」是一款独立开发的效率工具。功能设计参考了经典的番茄工作法，以及行业内同类应用的通用交互逻辑。",
                    fontSize = 13.sp,
                    color = colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "本项目的代码（除明确标注的第三方开源库外）、界面与图标均由 AI 辅助完成。",
                    fontSize = 13.sp,
                    color = colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "如你觉得本项目的设计有何不妥，请通过 Issue 联系开发者。",
                    fontSize = 13.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                text = "不同意",
                onClick = onReject,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "同意并继续",
                onClick = onAccept,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}
