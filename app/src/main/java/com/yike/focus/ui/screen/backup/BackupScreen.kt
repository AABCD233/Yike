package com.yike.focus.ui.screen.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.R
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
                    ?: error(context.getString(R.string.backup_import_read_failed))
            }.onSuccess { res ->
                tip = context.getString(R.string.backup_import_restored, res.todos, res.sessions, res.aiChats)
            }.onFailure { tip = context.getString(R.string.backup_restore_failed, it.message) }
            refresh()
        }
    }
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(Backup.exportCsv().toByteArray()) }
            }.onSuccess { tip = context.getString(R.string.backup_export_csv_done) }
                .onFailure { tip = context.getString(R.string.backup_export_failed, it.message) }
        }
    }
    val txtExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(TodoTxt.export().toByteArray()) }
            }.onSuccess { tip = context.getString(R.string.backup_export_todotxt_done) }
                .onFailure { tip = context.getString(R.string.backup_export_failed, it.message) }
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
                if (parsed.isEmpty()) tip = context.getString(R.string.backup_import_nothing_parsed) else txtItems = parsed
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
                tip = context.getString(R.string.backup_import_done, n)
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
                Icon(Icons.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = colorScheme.onBackground)
            }
            Text(stringResource(R.string.backup_title), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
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
                        SectionTitle(
                            stringResource(R.string.backup_local_section_title),
                            stringResource(R.string.backup_local_section_summary, AutoBackup.FOLDER),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.backup_auto_backup_label), fontSize = 14.sp, color = colorScheme.onSurface)
                            Spacer(Modifier.weight(1f))
                            Switch(checked = localOn, onCheckedChange = {
                                localOn = it
                                AutoBackup.localEnabled = it
                            })
                        }
                        Spacer(Modifier.height(6.dp))
                        NumberRow(
                            labelTemplate = R.string.backup_auto_interval_days,
                            value = localDays,
                            min = 1,
                            max = 30,
                            onChange = { localDays = it; AutoBackup.localDays = it },
                        )
                        NumberRow(
                            labelTemplate = R.string.backup_local_keep_count,
                            value = keep,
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
                            text = if (busy) stringResource(R.string.backup_local_backing_up) else stringResource(R.string.backup_local_backup_now),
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
                                    localTip = r.fold(
                                        { context.getString(R.string.backup_local_done, it) },
                                        { context.getString(R.string.backup_local_failed, it.message) },
                                    )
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
                                stringResource(
                                    R.string.backup_local_last_time,
                                    java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
                                        .format(java.util.Date(last)),
                                ),
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        // 上次自动检查的结果（成功/失败），失败用红字，方便看出来没备份上
                        AutoBackup.lastRunMessage?.let { msg ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                stringResource(R.string.backup_last_run, msg),
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = if (AutoBackup.lastRunFailed()) Color(0xFFC8432B)
                                else colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    stringResource(R.string.backup_local_files_title, files.size),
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
                        tip = context.getString(R.string.backup_local_deleted, f.name)
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.common_delete), tint = Color(0xFFC8432B))
                    }
                }
            }
            if (files.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.backup_local_empty),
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
                        SectionTitle(
                            stringResource(R.string.backup_dav_section_title),
                            stringResource(R.string.backup_dav_section_summary),
                        )
                        TextField(
                            value = url,
                            onValueChange = { url = it; persistDav() },
                            label = stringResource(R.string.backup_dav_url_label),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        TextField(
                            value = user,
                            onValueChange = { user = it; persistDav() },
                            label = stringResource(R.string.backup_dav_user_label),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        TextField(
                            value = password,
                            onValueChange = { password = it; persistDav() },
                            label = stringResource(R.string.backup_dav_password_label),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        TextField(
                            value = fileName,
                            onValueChange = { fileName = it; persistDav() },
                            label = stringResource(R.string.backup_dav_filename_label),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.backup_auto_backup_label), fontSize = 14.sp, color = colorScheme.onSurface)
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
                            labelTemplate = R.string.backup_auto_interval_days,
                            value = davDays,
                            min = 1,
                            max = 30,
                            onChange = { davDays = it; AutoBackup.webdavDays = it },
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                text = stringResource(R.string.backup_dav_test),
                                enabled = !busy && url.isNotBlank(),
                                onClick = {
                                    persistDav()
                                    busy = true
                                    davTip = null
                                    scope.launch {
                                        val r = withContext(Dispatchers.IO) { WebDav.test() }
                                        busy = false
                                        davError = r.isFailure
                                        davTip = r.fold({ it }, { it.message ?: context.getString(R.string.backup_dav_test_failed) })
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = stringResource(R.string.backup_dav_upload),
                                enabled = !busy && url.isNotBlank(),
                                onClick = {
                                    persistDav()
                                    busy = true
                                    davTip = null
                                    scope.launch {
                                        val r = withContext(Dispatchers.IO) { WebDav.upload() }
                                        busy = false
                                        davError = r.isFailure
                                        davTip = r.fold({ it }, { it.message ?: context.getString(R.string.backup_dav_upload_failed) })
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            text = stringResource(R.string.backup_dav_restore),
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
                                        { res ->
                                            context.getString(
                                                R.string.backup_dav_restored,
                                                res.todos,
                                                res.sessions,
                                                res.sets,
                                                res.aiChats,
                                            )
                                        },
                                        { it.message ?: context.getString(R.string.backup_dav_restore_failed) },
                                    )
                                    refresh()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(R.string.backup_dav_hint),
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
                        val lastDav = AutoBackup.lastWebDavTime()
                        if (lastDav > 0) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                stringResource(
                                    R.string.backup_dav_last_time,
                                    java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
                                        .format(java.util.Date(lastDav)),
                                ),
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }

            // ---------- 手动导入导出 ----------
            item {
                Card(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        SectionTitle(
                            stringResource(R.string.backup_manual_section_title),
                            stringResource(R.string.backup_manual_section_summary),
                        )
                        ManualRow(
                            stringResource(R.string.backup_manual_restore_title),
                            stringResource(R.string.backup_manual_restore_summary),
                        ) {
                            importLauncher.launch(arrayOf("application/zip", "application/json", "text/plain", "*/*"))
                        }
                        ManualRow(
                            stringResource(R.string.backup_manual_csv_title),
                            stringResource(R.string.backup_manual_csv_summary),
                        ) {
                            csvLauncher.launch("yike-sessions.csv")
                        }
                        ManualRow(
                            stringResource(R.string.backup_manual_todotxt_export_title),
                            stringResource(R.string.backup_manual_todotxt_export_summary),
                        ) {
                            txtExportLauncher.launch("yike-todo.txt")
                        }
                        ManualRow(
                            stringResource(R.string.backup_manual_todotxt_import_title),
                            stringResource(R.string.backup_manual_todotxt_import_summary),
                        ) {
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
    @StringRes labelTemplate: Int,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // 中文是「标签」+「数字+量词」两段拼接，英文要整句模板（%1$d），数字并入句子
        Text(stringResource(labelTemplate, value), fontSize = 14.sp, color = colorScheme.onSurface)
        Spacer(Modifier.weight(1f))
        IconButton(
            onClick = { onChange((value - 1).coerceAtLeast(min)) },
            modifier = Modifier.width(36.dp),
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.common_decrease), tint = colorScheme.primary)
        }
        IconButton(
            onClick = { onChange((value + 1).coerceAtMost(max)) },
            modifier = Modifier.width(36.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.common_increase), tint = colorScheme.primary)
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
        TextButton(text = stringResource(R.string.backup_manual_run), onClick = onClick)
    }
}
