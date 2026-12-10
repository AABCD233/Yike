package com.yike.focus.ui.screen.appsets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
    val version = AppSets.version
    val sets = remember(version) { AppSets.all() }
    var deleting by remember { mutableStateOf<AppSet?>(null) }
    var shizuku by remember { mutableStateOf(AppPause.state()) }
    var pauseEnabled by remember { mutableStateOf(AppPause.enabled()) }
    var pausedCount by remember { mutableStateOf(AppPause.pausedCount()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        pausedCount = AppPause.pausedCount()
        // 申请授权后 Shizuku 是异步回结果的，这里轮询刷新状态
        while (true) {
            kotlinx.coroutines.delay(1200)
            shizuku = AppPause.state()
            pausedCount = AppPause.pausedCount()
        }
    }
    val hasBlockSet = sets.any { it.purpose == 2 }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 6.dp, end = 16.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = colorScheme.onBackground)
            }
            Text("应用集", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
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
            if (hasBlockSet) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Text(
                                "专注屏蔽需要 Shizuku（可选高级功能）",
                                fontSize = 13.sp,
                                color = colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                when (shizuku) {
                                    AppPause.State.READY -> "Shizuku：已授权"
                                    AppPause.State.NO_PERMISSION -> "Shizuku：未授权"
                                    else -> "Shizuku：未安装或未启动"
                                },
                                fontSize = 12.sp,
                                color = if (shizuku == AppPause.State.READY) colorScheme.primary
                                else colorScheme.onSurfaceVariantSummary,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val granted = shizuku == AppPause.State.READY
                                TextButton(
                                    text = if (granted) "已授权" else "申请授权",
                                    enabled = !granted,
                                    onClick = {
                                        AppPause.requestPermission()
                                        shizuku = AppPause.state()
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = if (!granted) top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary()
                                    else top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColors(),
                                )
                                TextButton(
                                    text = if (pauseEnabled) "已开启暂停" else "开启暂停",
                                    enabled = pauseEnabled || granted,
                                    onClick = {
                                        pauseEnabled = !pauseEnabled
                                        AppPause.setEnabled(pauseEnabled)
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = if (!pauseEnabled && granted) top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary()
                                    else top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColors(),
                                )
                                TextButton(
                                    text = "恢复全部${if (pausedCount > 0) "($pausedCount)" else ""}",
                                    enabled = pausedCount > 0,
                                    onClick = {
                                        AppPause.resumeAllQuietly()
                                        pausedCount = AppPause.pausedCount()
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    set.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface,
                                )
                                if (set.purpose != 0) {
                                    Spacer(Modifier.padding(horizontal = 3.dp))
                                    Text(
                                        if (set.purpose == 2) "专注屏蔽" else "专注白名单",
                                        fontSize = 10.sp,
                                        color = colorScheme.primary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(colorScheme.primary.copy(alpha = 0.12f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${set.packages.size} 个应用",
                                fontSize = 12.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Text(
                            "删除",
                            fontSize = 12.sp,
                            color = androidx.compose.ui.graphics.Color(0xFFC8432B),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { deleting = set }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (sets.isEmpty()) {
                item {
                    Text(
                        "还没有应用集，点右上角 + 新建",
                        fontSize = 13.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 24.dp),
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
                TextButton(
                    text = "取消",
                    onClick = { deleting = null },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "删除",
                    onClick = {
                        AppSets.delete(set.id)
                        deleting = null
                    },
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
