package com.yike.focus.ui.screen.appsets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.AppPause
import com.yike.focus.data.AppSet
import com.yike.focus.data.AppSets
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

@Composable
fun AppSetsScreen(
    onBack: () -> Unit,
    onNew: () -> Unit,
    onEdit: (AppSet) -> Unit,
) {
    var sets by remember { mutableStateOf(AppSets.all()) }
    var pauseId by remember { mutableStateOf(AppSets.pauseSetId()) }
    var lockId by remember { mutableStateOf(AppSets.lockSetId()) }
    var pauseEnabled by remember { mutableStateOf(AppPause.enabled()) }
    var shizuku by remember { mutableStateOf(AppPause.state()) }
    var pickFor by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<AppSet?>(null) }

    fun refresh() {
        sets = AppSets.all()
        pauseId = AppSets.pauseSetId()
        lockId = AppSets.lockSetId()
    }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = colorScheme.onBackground)
            }
            Text("应用集", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onNew) {
                Icon(Icons.Rounded.Add, contentDescription = "新建应用集", tint = colorScheme.onBackground)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(
                            when (shizuku) {
                                AppPause.State.READY -> "Shizuku：已授权"
                                AppPause.State.NO_PERMISSION -> "Shizuku：未授权"
                                else -> "Shizuku：未安装或未运行"
                            },
                            fontSize = 14.sp,
                            color = if (shizuku == AppPause.State.READY) colorScheme.primary else colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "开始专注时暂停「专注屏蔽」集合里的应用，结束或休息时自动恢复",
                            fontSize = 12.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                text = "申请授权",
                                onClick = {
                                    AppPause.requestPermission()
                                    shizuku = AppPause.state()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            if (pauseEnabled) {
                                TextButton(
                                    text = "已开启暂停",
                                    onClick = {
                                        pauseEnabled = false
                                        AppPause.setEnabled(false)
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                                )
                            } else {
                                TextButton(
                                    text = "开启暂停",
                                    onClick = {
                                        pauseEnabled = true
                                        AppPause.setEnabled(true)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    UsageRow(
                        label = "专注屏蔽",
                        value = sets.firstOrNull { it.id == pauseId }?.name ?: "未选择",
                        onClick = { pickFor = "pause" },
                    )
                    UsageRow(
                        label = "锁机白名单",
                        value = sets.firstOrNull { it.id == lockId }?.name ?: "未选择",
                        onClick = { pickFor = "lock" },
                    )
                }
            }

            items(sets, key = { it.id }) { set ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onEdit(set) },
                    showIndication = true,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(set.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                buildString {
                                    append("${set.packages.size} 个应用")
                                    if (set.id == pauseId) append(" · 专注屏蔽")
                                    if (set.id == lockId) append(" · 锁机白名单")
                                },
                                fontSize = 12.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        TextButton(text = "删除", onClick = { deleting = set })
                    }
                }
            }
        }
    }

    pickFor?.let { kind ->
        OverlayDialog(
            show = true,
            title = if (kind == "pause") "选择专注屏蔽应用集" else "选择锁机白名单应用集",
            onDismissRequest = { pickFor = null },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                sets.forEach { set ->
                    TextButton(
                        text = set.name + "（${set.packages.size}）",
                        onClick = {
                            if (kind == "pause") AppSets.setPauseSet(set.id) else AppSets.setLockSet(set.id)
                            refresh()
                            pickFor = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = if ((kind == "pause" && set.id == pauseId) || (kind == "lock" && set.id == lockId)) {
                            top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary()
                        } else {
                            top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColors()
                        },
                    )
                }
            }
        }
    }

    deleting?.let { set ->
        OverlayDialog(
            show = true,
            title = "删除应用集",
            summary = "删除「${set.name}」？应用本身不会被卸载。",
            onDismissRequest = { deleting = null },
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(text = "取消", onClick = { deleting = null }, modifier = Modifier.weight(1f))
                TextButton(
                    text = "删除",
                    onClick = {
                        AppSets.delete(set.id)
                        refresh()
                        deleting = null
                    },
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun UsageRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 14.sp, color = colorScheme.onSurface)
        Spacer(Modifier.weight(1f))
        Text(value, fontSize = 13.sp, color = colorScheme.primary)
    }
}
