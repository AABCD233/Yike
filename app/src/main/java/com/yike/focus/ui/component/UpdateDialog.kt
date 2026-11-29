package com.yike.focus.ui.component

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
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
    val info = UpdateChecker.latest.value ?: return
    val context = LocalContext.current
    val downloading = UpdateChecker.downloading.value
    val progress = UpdateChecker.progress.value
    val error = UpdateChecker.error.value
    var accel by remember { mutableStateOf(UpdateChecker.useAccel) }

    OverlayDialog(
        show = true,
        title = "发现新版本 ${info.tag}",
        summary = "当前版本 ${UpdateChecker.currentVersion()}",
        onDismissRequest = { if (!downloading) UpdateChecker.latest.value = null },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (info.notes.isNotBlank()) {
                Text(
                    info.notes,
                    fontSize = 13.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                        .verticalScroll(rememberScrollState()),
                )
                Spacer(Modifier.height(10.dp))
            }

            if (!downloading) {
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
            }

            if (downloading) {
                Spacer(Modifier.height(12.dp))
                Text(
                    if (progress != null) "下载中 ${(progress * 100).toInt()}%" else "下载中…",
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(6.dp))
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            if (error != null && !downloading) {
                Spacer(Modifier.height(8.dp))
                Text("下载失败：$error", fontSize = 12.sp, color = colorScheme.error)
            }

            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = if (downloading) "下载中" else "取消",
                    onClick = { if (!downloading) UpdateChecker.latest.value = null },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.height(8.dp))
                TextButton(
                    text = "下载并安装",
                    onClick = {
                        if (!downloading) {
                            UpdateChecker.download(context) { msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
