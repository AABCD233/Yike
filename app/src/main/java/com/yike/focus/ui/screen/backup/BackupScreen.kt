package com.yike.focus.ui.screen.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.AutoBackup
import com.yike.focus.data.Backup
import com.yike.focus.data.TodoTxt
import com.yike.focus.data.WebDav
import com.yike.focus.ui.component.TodoTxtImportDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** 统一的「备份与恢复」页：本地备份 / WebDAV / 手动导入导出 */
@Composable
fun BackupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tip by remember { mutableStateOf<String?>(null) }
    var localTip by remember { mutableStateOf<String?>(null) }
    var localTipError by remember { mutableStateOf(false) }
    var davTip by remember { mutableStateOf<String?>(null) }
    var davError by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    // 本地
    var localOn by remember { mutableStateOf(AutoBackup.localEnabled) }
    var localDays by remember { mutableIntStateOf(AutoBackup.localDays) }
    var keep by remember { mutableIntStateOf(AutoBackup.keepCount) }
    var files by remember { mutableStateOf(AutoBackup.localFiles(context)) }

    // WebDAV
    var url by remember { mutableStateOf(WebDav.url) }
    var user by remember { mutableStateOf(WebDav.user) }
    var password by remember { mutableStateOf(WebDav.password) }
    var fileName by remember { mutableStateOf(WebDav.fileName) }
    var davOn by remember { mutableStateOf(AutoBackup.webdavEnabled) }
    var davDays by remember { mutableIntStateOf(AutoBackup.webdavDays) }
    var txtItems by remember { mutableStateOf<List<TodoTxt.Item>?>(null) }

    fun persistDav() {
        WebDav.url = url.trim()
        WebDav.user = user.trim()
        WebDav.password = password
        WebDav.fileName = fileName.trim().ifBlank { "yike-backup.zip" }
    }

    fun refresh() {
        files = AutoBackup.localFiles(context)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { Backup.importAny(context, it) }
                    ?: error("无法读取文件")
            }.onSuccess { res ->
                tip = "已恢复：待办 ${res.todos} 条、记录 ${res.sessions} 条"
            }.onFailure { tip = "恢复失败：${it.message}" }
            refresh()
        }
    }
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(Backup.exportCsv().toByteArray()) }
            }.onSuccess { tip = "已导出 CSV" }.onFailure { tip = "导出失败：${it.message}" }
        }
    }
    val txtExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(TodoTxt.export().toByteArray()) }
            }.onSuccess { tip = "已导出 todo.txt" }.onFailure { tip = "导出失败：${it.message}" }
        }
    }
    val txtImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text ->
                val parsed = TodoTxt.parse(text)
                if (parsed.isEmpty()) tip = "没解析到任务，检查一下文件格式" else txtItems = parsed
            }
        }
    }

    txtItems?.let { items ->
        TodoTxtImportDialog(
            items = items,
            onDismiss = { txtItems = null },
            onImport = { picked ->
                val n = TodoTxt.import(picked)
                txtItems = null
                tip = "已导入 $n 条待办。时长、轮数、象限等具体设置请自行查看并调整。"
            },
        )
    }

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
            Text("备份与恢复", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // ---------- 本地备份 ----------
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        SectionTitle("本地备份", "保存到「下载/${AutoBackup.FOLDER}」，卸载 App 也不会丢")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("自动备份", fontSize = 14.sp, color = colorScheme.onSurface)
                            Spacer(Modifier.weight(1f))
                            Switch(checked = localOn, onCheckedChange = {
                                localOn = it
                                AutoBackup.localEnabled = it
                            })
                        }
                        Spacer(Modifier.height(6.dp))
                        NumberRow(
                            label = "每几天备份一次",
                            value = localDays,
                            suffix = "天",
                            min = 1,
                            max = 30,
                            onChange = { localDays = it; AutoBackup.localDays = it },
                        )
                        NumberRow(
                            label = "保留份数",
                            value = keep,
                            suffix = "份",
                            min = 1,
                            max = 50,
                            onChange = {
                                keep = it
                                AutoBackup.keepCount = it
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        AutoBackup.localFiles(context).drop(it).forEach { f ->
                                            AutoBackup.deleteLocal(context, f)
                                        }
                                    }
                                    refresh()
                                }
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            text = if (busy) "备份中…" else "立即备份",
                            enabled = !busy,
                            onClick = {
                                busy = true
                                localTip = null
                                scope.launch {
                                    val r = withContext(Dispatchers.IO) {
                                        runCatching { AutoBackup.backupLocal(context) }
                                    }
                                    busy = false
                                    localTipError = r.isFailure
                                    localTip = r.fold({ "已备份 $it" }, { "备份失败：${it.message}" })
                                    refresh()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                        )
                        localTip?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                it,
                                fontSize = 12.sp,
                                color = if (localTipError) Color(0xFFC8432B) else colorScheme.primary,
                            )
                        }
                        val last = AutoBackup.lastLocalTime()
                        if (last > 0) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "上次自动备份：" + java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
                                    .format(java.util.Date(last)),
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    "本地备份文件（${files.size}）",
                    fontSize = 13.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            }
            items(files.size) { index ->
                val f = files[index]
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(f.name, fontSize = 13.sp, color = colorScheme.onSurface)
                        Text(
                            "${f.size / 1024} KB · " + java.text.SimpleDateFormat(
                                "MM-dd HH:mm", java.util.Locale.getDefault()
                            ).format(java.util.Date(f.modified)),
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    IconButton(onClick = {
                        AutoBackup.deleteLocal(context, f)
                        refresh()
                        tip = "已删除 ${f.name}"
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = Color(0xFFC8432B))
                    }
                }
            }
            if (files.isEmpty()) {
                item {
                    Text(
                        "还没有本地备份",
                        fontSize = 12.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }

            // ---------- WebDAV ----------
            item {
                Card(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        SectionTitle("WebDAV 备份", "存到你自己的网盘（坚果云、Nextcloud 等）")
                        TextField(
                            value = url,
                            onValueChange = { url = it; persistDav() },
                            label = "服务器地址（含目录）",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        TextField(
                            value = user,
                            onValueChange = { user = it; persistDav() },
                            label = "用户名",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        TextField(
                            value = password,
                            onValueChange = { password = it; persistDav() },
                            label = "密码 / 应用密码",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        TextField(
                            value = fileName,
                            onValueChange = { fileName = it; persistDav() },
                            label = "备份文件名",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("自动备份", fontSize = 14.sp, color = colorScheme.onSurface)
                            Spacer(Modifier.weight(1f))
                            Switch(
                                checked = davOn,
                                enabled = WebDav.configured(),
                                onCheckedChange = {
                                    davOn = it
                                    AutoBackup.webdavEnabled = it
                                },
                            )
                        }
                        NumberRow(
                            label = "每几天备份一次",
                            value = davDays,
                            suffix = "天",
                            min = 1,
                            max = 30,
                            onChange = { davDays = it; AutoBackup.webdavDays = it },
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                text = "测试连接",
                                enabled = !busy && url.isNotBlank(),
                                onClick = {
                                    persistDav()
                                    busy = true
                                    davTip = null
                                    scope.launch {
                                        val r = withContext(Dispatchers.IO) { WebDav.test() }
                                        busy = false
                                        davError = r.isFailure
                                        davTip = r.fold({ it }, { it.message ?: "连接失败" })
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = "立即上传",
                                enabled = !busy && url.isNotBlank(),
                                onClick = {
                                    persistDav()
                                    busy = true
                                    davTip = null
                                    scope.launch {
                                        val r = withContext(Dispatchers.IO) { WebDav.upload() }
                                        busy = false
                                        davError = r.isFailure
                                        davTip = r.fold({ it }, { it.message ?: "上传失败" })
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            text = "从服务器恢复",
                            enabled = !busy && url.isNotBlank(),
                            onClick = {
                                persistDav()
                                busy = true
                                davTip = null
                                scope.launch {
                                    val r = withContext(Dispatchers.IO) { WebDav.downloadAndRestore(context) }
                                    busy = false
                                    davError = r.isFailure
                                    davTip = r.fold(
                                        { res -> "已恢复：待办 ${res.todos} 条、记录 ${res.sessions} 条、清单 ${res.sets} 个" },
                                        { it.message ?: "恢复失败" },
                                    )
                                    refresh()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "坚果云：https://dav.jianguoyun.com/dav/目录，密码用「应用密码」。\n" +
                                "Nextcloud：https://域名/remote.php/dav/files/用户名/目录。",
                            fontSize = 11.sp,
                            lineHeight = 17.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                        davTip?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                it,
                                fontSize = 12.sp,
                                color = if (davError) Color(0xFFC8432B) else colorScheme.primary,
                            )
                        }
                    }
                }
            }

            // ---------- 手动导入导出 ----------
            item {
                Card(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        SectionTitle("手动导入导出", "想自己存到别处时用")
                        ManualRow("从文件恢复", "选择 zip 或旧版 JSON 备份") {
                            importLauncher.launch(arrayOf("application/zip", "application/json", "text/plain", "*/*"))
                        }
                        ManualRow("导出 CSV", "专注记录导出成表格") {
                            csvLauncher.launch("yike-sessions.csv")
                        }
                        ManualRow("导出 todo.txt", "把所有待办导出成 todo.txt") {
                            txtExportLauncher.launch("yike-todo.txt")
                        }
                        ManualRow("导入 todo.txt", "从 todo.txt 批量导入，可预览勾选") {
                            txtImportLauncher.launch(arrayOf("text/plain", "text/*", "*/*"))
                        }
                    }
                }
            }

            tip?.let {
                item {
                    Text(it, fontSize = 12.sp, color = colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, summary: String) {
    Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface)
    Spacer(Modifier.height(2.dp))
    Text(summary, fontSize = 11.sp, lineHeight = 16.sp, color = colorScheme.onSurfaceVariantSummary)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun NumberRow(
    label: String,
    value: Int,
    suffix: String,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, color = colorScheme.onSurface)
        Spacer(Modifier.weight(1f))
        IconButton(
            onClick = { onChange((value - 1).coerceAtLeast(min)) },
            modifier = Modifier.width(36.dp),
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "减少", tint = colorScheme.primary)
        }
        Text("$value$suffix", fontSize = 14.sp, color = colorScheme.onSurface)
        IconButton(
            onClick = { onChange((value + 1).coerceAtMost(max)) },
            modifier = Modifier.width(36.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "增加", tint = colorScheme.primary)
        }
    }
}

@Composable
private fun ManualRow(title: String, summary: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = colorScheme.onSurface)
            Text(summary, fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)
        }
        TextButton(text = "执行", onClick = onClick)
    }
}
