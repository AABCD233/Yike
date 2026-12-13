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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.R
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
                    backupTip = context.getString(R.string.backup_import_nothing_parsed)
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
                backupTip = context.getString(R.string.backup_import_done, n)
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
            }.onSuccess { backupTip = context.getString(R.string.me_export_zip_done, it) }
                .onFailure { backupTip = context.getString(R.string.backup_export_failed, it.message) }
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
            }.onSuccess { backupTip = context.getString(R.string.backup_export_todotxt_done) }
                .onFailure { backupTip = context.getString(R.string.backup_export_failed, it.message) }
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
            }.onSuccess { backupTip = context.getString(R.string.backup_export_csv_done) }
                .onFailure { backupTip = context.getString(R.string.backup_export_failed, it.message) }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val data = context.contentResolver.openInputStream(uri)
                    ?: error(context.getString(R.string.backup_import_read_failed))
                data.use { Backup.importAny(context, it) }
            }.onSuccess { r ->
                backupTip = context.getString(R.string.me_restore_done, r.sets, r.todos, r.sessions, r.images)
                refreshKey++
            }.onFailure { backupTip = context.getString(R.string.backup_restore_failed, it.message) }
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
                Text(stringResource(R.string.me_page_title), fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
            }
        }

        item {
            Card {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.me_stat_total_focus), fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                        Text(
                            stringResource(R.string.me_stat_hours, totalSeconds / 3600),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.me_stat_focus_days), fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                        Text(
                            stringResource(R.string.me_stat_days, totalDays),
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
                    title = stringResource(R.string.me_row_focus_settings),
                    summary = stringResource(R.string.me_row_focus_settings_summary),
                    startAction = { PrefIcon(Icons.Rounded.Timer) },
                    onClick = { navController.push(Route.FocusSettings) },
                )
                ArrowPreference(
                    title = stringResource(R.string.me_row_lock_settings),
                    summary = stringResource(R.string.me_row_lock_settings_summary),
                    startAction = { PrefIcon(Icons.Rounded.Security) },
                    onClick = { navController.push(Route.LockSettingsRoute) },
                )
                ArrowPreference(
                    title = stringResource(R.string.me_row_history),
                    summary = stringResource(R.string.me_row_history_summary),
                    startAction = { PrefIcon(Icons.Rounded.History) },
                    onClick = { navController.push(Route.History) },
                )
            }
        }

        item {
            Card {
                ArrowPreference(
                    title = stringResource(R.string.backup_title),
                    summary = stringResource(R.string.me_row_backup_summary),
                    startAction = { PrefIcon(Icons.Rounded.Backup) },
                    onClick = { navController.push(com.yike.focus.ui.navigation3.Route.BackupPage) },
                )
                ArrowPreference(
                    title = stringResource(R.string.me_row_storage),
                    summary = stringResource(
                        R.string.me_row_storage_summary,
                        com.yike.focus.data.StorageStats.format(com.yike.focus.data.StorageStats.total(context)),
                    ),
                    startAction = { PrefIcon(Icons.Rounded.Storage) },
                    onClick = { showStorage = true },
                )
                ArrowPreference(
                    title = stringResource(R.string.me_row_display),
                    summary = stringResource(R.string.me_row_display_summary),
                    startAction = { PrefIcon(Icons.Rounded.Tune) },
                    onClick = { navController.push(com.yike.focus.ui.navigation3.Route.TabSettings) },
                )
                ArrowPreference(
                    title = stringResource(R.string.me_row_settings),
                    summary = stringResource(R.string.me_row_settings_summary),
                    startAction = { PrefIcon(Icons.Rounded.Settings) },
                    onClick = { navController.push(Route.Settings) },
                )
                ArrowPreference(
                    title = stringResource(R.string.me_row_permissions),
                    summary = stringResource(R.string.me_row_permissions_summary),
                    startAction = { PrefIcon(Icons.Rounded.Security) },
                    onClick = { navController.push(Route.Permissions) },
                )
                ArrowPreference(
                    title = stringResource(R.string.me_row_about),
                    summary = stringResource(R.string.me_row_about_summary),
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
            title = stringResource(R.string.me_row_storage),
            summary = stringResource(
                R.string.me_storage_dialog_summary,
                com.yike.focus.data.StorageStats.format(items.sumOf { it.bytes }),
            ),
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
                    text = stringResource(R.string.me_storage_clean_images),
                    onClick = {
                        val freed = com.yike.focus.data.StorageStats.cleanOrphanImages(context)
                        backupTip = context.getString(
                            R.string.me_storage_images_freed,
                            com.yike.focus.data.StorageStats.format(freed),
                        )
                        refreshKey++
                        showStorage = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = stringResource(R.string.me_storage_clean_cache),
                    onClick = {
                        val freed = com.yike.focus.data.StorageStats.cleanCache(context)
                        backupTip = context.getString(
                            R.string.me_storage_cache_freed,
                            com.yike.focus.data.StorageStats.format(freed),
                        )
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
            title = stringResource(R.string.common_notice),
            summary = text,
            confirmText = stringResource(R.string.common_ok),
            dismissText = null,
            onConfirm = { backupTip = null },
            onDismiss = { backupTip = null },
        )
    }

    tip?.let { text ->
        com.yike.focus.ui.component.miuix.ConfirmDialog(
            show = true,
            title = stringResource(R.string.common_notice),
            summary = text,
            confirmText = stringResource(R.string.common_got_it),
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
