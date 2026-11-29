package com.yike.focus.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.UpdateChecker
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

@Composable
fun UpdateDialog() {
    val info = UpdateChecker.dialogState.value ?: return
    val context = LocalContext.current
    var accel by remember { mutableStateOf(UpdateChecker.useAccel) }

    OverlayDialog(
        show = true,
        title = "发现新版本 ${info.version}",
        summary = "当前 ${UpdateChecker.currentVersion()}",
        onDismissRequest = {
            UpdateChecker.skipped = info.version
            UpdateChecker.dialogState.value = null
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (info.notes.isNotBlank()) {
                Text(
                    info.notes,
                    fontSize = 13.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                )
                Spacer(Modifier.height(12.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("使用 GitHub 加速下载", fontSize = 14.sp, color = colorScheme.onSurface)
                    Text(
                        "走国内镜像，下载更稳；失败可以关掉再试",
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                    )
                }
                Switch(checked = accel, onCheckedChange = {
                    accel = it
                    UpdateChecker.useAccel = it
                })
            }
            val progress = UpdateChecker.downloadProgress.value
            androidx.compose.runtime.LaunchedEffect(progress) {
                if (progress != null) {
                    while (UpdateChecker.downloadProgress.value != null) {
                        kotlinx.coroutines.delay(700)
                        UpdateChecker.refreshDownload(context)
                    }
                }
            }
            if (progress != null) {
                Spacer(Modifier.height(12.dp))
                Text("下载中 $progress%", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { (progress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = "稍后",
                    onClick = {
                        UpdateChecker.skipped = info.version
                        UpdateChecker.dialogState.value = null
                    },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.height(8.dp))
                TextButton(
                    text = "下载",
                    onClick = {
                        UpdateChecker.openDownload(context, info)
                        UpdateChecker.dialogState.value = null
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
