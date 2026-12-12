package com.yike.focus.ui.screen.me

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.Backup
import com.yike.focus.data.TodoStore
import com.yike.focus.ui.navigation3.Navigator
import com.yike.focus.ui.navigation3.Route
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

@Composable
fun MeScreen(navController: Navigator, bottomPadding: Dp) {
    var tip by remember { mutableStateOf<String?>(null) }
    var backupTip by remember { mutableStateOf<String?>(null) }
    var showStorage by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    var txtItems by remember { mutableStateOf<List<com.yike.focus.data.TodoTxt.Item>?>(null) }
    val txtLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text ->
                val parsed = com.yike.focus.data.TodoTxt.parse(text)
                if (parsed.isEmpty()) {
                    backupTip = "没解析到任务，检查一下文件格式"
                } else {
                    txtItems = parsed
                }
            }
        }
    }

    txtItems?.let { items ->
        com.yike.focus.ui.component.TodoTxtImportDialog(
            items = items,
            onDismiss = { txtItems = null },
            onImport = { picked ->
                val n = com.yike.focus.data.TodoTxt.import(picked)
                txtItems = null
                backupTip = "已导入 $n 条待办。时长、轮数、象限等具体设置请自行查看并调整。"
            },
        )
    }

    val totalSeconds = remember(refreshKey) { TodoStore.summary(0L, Long.MAX_VALUE / 2).seconds }
    val totalDays = remember(refreshKey) {
        TodoStore.sessionsBetween(0L, Long.MAX_VALUE / 2)
            .map { it.startTs / 86_400_000L }
            .distinct()
            .size
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                var images = 0
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    images = Backup.exportZip(context, out)
                }
                images
            }.onSuccess { backupTip = "已导出压缩包，包含 $it 张卡片背景" }
                .onFailure { backupTip = "导出失败：${it.message}" }
        }
    }

    val txtExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(com.yike.focus.data.TodoTxt.export().toByteArray())
                }
            }.onSuccess { backupTip = "已导出 todo.txt" }
                .onFailure { backupTip = "导出失败：${'$'}{it.message}" }
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(Backup.exportCsv().toByteArray())
                }
            }.onSuccess { backupTip = "已导出 CSV" }
                .onFailure { backupTip = "导出失败：${it.message}" }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val data = context.contentResolver.openInputStream(uri)
                    ?: error("读不到文件")
                data.use { Backup.importAny(context, it) }
            }.onSuccess { r ->
                backupTip = "恢复完成：待办集 ${r.sets}，待办 ${r.todos}，记录 ${r.sessions}，图片 ${r.images}"
                refreshKey++
            }.onFailure { backupTip = "恢复失败：${it.message}" }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg()),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("设置", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
            }
        }

        item {
            Card {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("累计专注", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                        Text(
                            "${totalSeconds / 3600} 小时",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("专注天数", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                        Text(
                            "$totalDays 天",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        item {
            Card {
                ArrowPreference(
                    title = "专注设置",
                    summary = "自动休息、休息后自动继续",
                    startAction = { PrefIcon(Icons.Rounded.Timer) },
                    onClick = { navController.push(Route.FocusSettings) },
                )
                ArrowPreference(
                    title = "锁机设置",
                    summary = "白名单入口、锁机背景与音乐",
                    startAction = { PrefIcon(Icons.Rounded.Security) },
                    onClick = { navController.push(Route.LockSettingsRoute) },
                )
                ArrowPreference(
                    title = "专注记录",
                    summary = "每一次专注都会存档",
                    startAction = { PrefIcon(Icons.Rounded.History) },
                    onClick = { navController.push(Route.History) },
                )
            }
        }

        item {
            Card {
                ArrowPreference(
                    title = "备份到文件",
                    summary = "导出待办和专注记录",
                    startAction = { PrefIcon(Icons.Rounded.Backup) },
                    onClick = { exportLauncher.launch("yike-backup.zip") },
                )
                ArrowPreference(
                    title = "导出 CSV",
                    summary = "专注记录导出成表格，方便自己算",
                    startAction = { PrefIcon(Icons.Rounded.Backup) },
                    onClick = { csvLauncher.launch("yike-sessions.csv") },
                )
                ArrowPreference(
                    title = "从文件恢复",
                    summary = "从备份文件导入数据",
                    startAction = { PrefIcon(Icons.Rounded.Restore) },
                    onClick = { importLauncher.launch(arrayOf("application/zip", "application/json", "text/plain", "*/*")) },
                )
                ArrowPreference(
                    title = "自动备份",
                    summary = "本地轮转 + WebDAV，每天一次",
                    startAction = { PrefIcon(Icons.Rounded.Autorenew) },
                    onClick = { navController.push(com.yike.focus.ui.navigation3.Route.AutoBackupPage) },
                )
                ArrowPreference(
                    title = "WebDAV 备份",
                    summary = "备份到你自己的网盘，换机可恢复",
                    startAction = { PrefIcon(Icons.Rounded.CloudUpload) },
                    onClick = { navController.push(com.yike.focus.ui.navigation3.Route.WebDavBackup) },
                )
                ArrowPreference(
                    title = "导出 todo.txt",
                    summary = "把所有待办导出成 todo.txt，可带到别的应用",
                    startAction = { PrefIcon(Icons.Rounded.UploadFile) },
                    onClick = { txtExportLauncher.launch("yike-todo.txt") },
                )
                ArrowPreference(
                    title = "导入 todo.txt",
                    summary = "从 todo.txt 批量导入待办，可先预览勾选",
                    startAction = { PrefIcon(Icons.Rounded.UploadFile) },
                    onClick = { txtLauncher.launch(arrayOf("text/plain", "text/*", "*/*")) },
                )
            }
        }

        item {
            Card {
                ArrowPreference(
                    title = "存储空间",
                    summary = "共占用 " + com.yike.focus.data.StorageStats.format(
                        com.yike.focus.data.StorageStats.total(context)
                    ),
                    startAction = { PrefIcon(Icons.Rounded.Storage) },
                    onClick = { showStorage = true },
                )
                ArrowPreference(
                    title = "显示设置",
                    summary = "底栏页、习惯与倒数日的显示方式",
                    startAction = { PrefIcon(Icons.Rounded.Tune) },
                    onClick = { navController.push(com.yike.focus.ui.navigation3.Route.TabSettings) },
                )
                ArrowPreference(
                    title = "设置",
                    summary = "界面、主题、更新检查",
                    startAction = { PrefIcon(Icons.Rounded.Settings) },
                    onClick = { navController.push(Route.Settings) },
                )
                ArrowPreference(
                    title = "权限",
                    summary = "通知、悬浮窗、电池优化",
                    startAction = { PrefIcon(Icons.Rounded.Security) },
                    onClick = { navController.push(Route.Permissions) },
                )
                ArrowPreference(
                    title = "关于",
                    summary = "版本信息与开源许可",
                    startAction = { PrefIcon(Icons.Rounded.Info) },
                    onClick = { navController.push(Route.About) },
                )
            }
        }
    }

    if (showStorage) {
        val items = remember(refreshKey) { com.yike.focus.data.StorageStats.items(context) }
        top.yukonga.miuix.kmp.overlay.OverlayDialog(
            show = true,
            title = "存储空间",
            summary = "这里能算到的共 " + com.yike.focus.data.StorageStats.format(items.sumOf { it.bytes }) +
                "；系统设置里的数字还包含 ART 编译产物与系统缓存",
            onDismissRequest = { showStorage = false },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Text(item.label, fontSize = 14.sp, color = colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Text(
                            com.yike.focus.data.StorageStats.format(item.bytes),
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "清理无用图片",
                    onClick = {
                        val freed = com.yike.focus.data.StorageStats.cleanOrphanImages(context)
                        backupTip = "已清理无用图片 " + com.yike.focus.data.StorageStats.format(freed)
                        refreshKey++
                        showStorage = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "清理缓存",
                    onClick = {
                        val freed = com.yike.focus.data.StorageStats.cleanCache(context)
                        backupTip = "已清理 " + com.yike.focus.data.StorageStats.format(freed)
                        refreshKey++
                        showStorage = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }

    backupTip?.let { text ->
        com.yike.focus.ui.component.miuix.ConfirmDialog(
            show = true,
            title = "提示",
            summary = text,
            confirmText = "好",
            dismissText = null,
            onConfirm = { backupTip = null },
            onDismiss = { backupTip = null },
        )
    }

    tip?.let { text ->
        com.yike.focus.ui.component.miuix.ConfirmDialog(
            show = true,
            title = "提示",
            summary = text,
            confirmText = "知道了",
            dismissText = null,
            onConfirm = { tip = null },
            onDismiss = { tip = null },
        )
    }
}

@Composable
private fun PrefIcon(icon: ImageVector) {
    Icon(
        icon,
        contentDescription = null,
        tint = colorScheme.onSurface,
        modifier = Modifier.padding(end = 6.dp).size(22.dp),
    )
}
