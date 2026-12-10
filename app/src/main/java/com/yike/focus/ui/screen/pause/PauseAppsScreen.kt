package com.yike.focus.ui.screen.pause

import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.AppPause
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

private data class AppEntry(val pkg: String, val label: String)

/** 专注时暂停选定的应用（Shizuku） */
@Composable
fun PauseAppsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var selected by remember { mutableStateOf(AppPause.selected()) }
    var enabled by remember { mutableStateOf(AppPause.enabled()) }
    var state by remember { mutableStateOf(AppPause.state()) }
    var tip by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
                .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
                .map { AppEntry(it.packageName, pm.getApplicationLabel(it).toString()) }
                .sortedBy { it.label.lowercase() }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = colorScheme.onBackground)
            }
            Text("专注屏蔽", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                Text(
                    when (state) {
                        AppPause.State.READY -> "Shizuku：已授权"
                        AppPause.State.NO_PERMISSION -> "Shizuku：未授权"
                        else -> "Shizuku：未安装或未运行"
                    },
                    fontSize = 14.sp,
                    color = if (state == AppPause.State.READY) colorScheme.primary else colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "开始专注时会暂停下面选中的应用，结束或休息时自动恢复。" +
                        "需要先安装并启动 Shizuku（或通过 ADB 授权）。",
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        text = "申请 Shizuku 授权",
                        onClick = {
                            AppPause.requestPermission()
                            state = AppPause.state()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (enabled) {
                        TextButton(
                            text = "已开启暂停",
                            onClick = {
                                enabled = false
                                AppPause.setEnabled(false)
                            },
                            modifier = Modifier.weight(1f),
                            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                        )
                    } else {
                        TextButton(
                            text = "开关：关闭",
                            onClick = {
                                enabled = true
                                AppPause.setEnabled(true)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        if (tip != null) {
            Text(
                tip!!,
                fontSize = 12.sp,
                color = colorScheme.primary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp,
            ),
        ) {
            items(apps, key = { it.pkg }) { app ->
                val checked = app.pkg in selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selected = if (checked) selected - app.pkg else selected + app.pkg
                            AppPause.setSelected(selected)
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (checked) "✓" else "○",
                        fontSize = 16.sp,
                        color = if (checked) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.width(26.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            app.label,
                            fontSize = 14.sp,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            app.pkg,
                            fontSize = 10.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(
                text = "暂停所选",
                onClick = {
                    val n = AppPause.suspendSelected()
                    tip = "已暂停 $n 个应用"
                },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "恢复所选",
                onClick = {
                    val n = AppPause.resumeSelected()
                    tip = "已恢复 $n 个应用"
                },
                modifier = Modifier.weight(1f),
                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}
