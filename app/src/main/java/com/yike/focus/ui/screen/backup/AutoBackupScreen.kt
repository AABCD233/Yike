package com.yike.focus.ui.screen.backup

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
import com.yike.focus.data.WebDav
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** 自动备份：本地轮转 + WebDAV，每天一次 */
@Composable
fun AutoBackupScreen(onBack: () -> Unit, onOpenWebDav: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var localOn by remember { mutableStateOf(AutoBackup.localEnabled) }
    var webdavOn by remember { mutableStateOf(AutoBackup.webdavEnabled) }
    var keep by remember { mutableIntStateOf(AutoBackup.keepCount) }
    var files by remember { mutableStateOf(AutoBackup.localFiles(context)) }
    var tip by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun refresh() {
        files = AutoBackup.localFiles(context)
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
            Text("自动备份", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("本地自动备份", fontSize = 15.sp, color = colorScheme.onSurface)
                                Text(
                                    "打开 App 时每天备份一次，存到应用内部目录",
                                    fontSize = 11.sp,
                                    color = colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            Switch(checked = localOn, onCheckedChange = {
                                localOn = it
                                AutoBackup.localEnabled = it
                            })
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("保留份数", fontSize = 14.sp, color = colorScheme.onSurface)
                            Spacer(Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    keep = (keep - 1).coerceAtLeast(1)
                                    AutoBackup.keepCount = keep
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            AutoBackup.localFiles(context).drop(keep).forEach {
                                                AutoBackup.deleteLocal(it)
                                            }
                                        }
                                        refresh()
                                    }
                                },
                                modifier = Modifier.width(36.dp),
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "减少", tint = colorScheme.primary)
                            }
                            Text("$keep", fontSize = 15.sp, color = colorScheme.onSurface)
                            IconButton(
                                onClick = {
                                    keep = (keep + 1).coerceAtMost(50)
                                    AutoBackup.keepCount = keep
                                },
                                modifier = Modifier.width(36.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "增加", tint = colorScheme.primary)
                            }
                        }
                        Text(
                            "超过份数会自动删掉最旧的备份",
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                text = if (busy) "备份中…" else "立即备份",
                                enabled = !busy,
                                onClick = {
                                    busy = true
                                    tip = null
                                    scope.launch {
                                        val r = withContext(Dispatchers.IO) {
                                            runCatching { AutoBackup.backupLocal(context) }
                                        }
                                        busy = false
                                        refresh()
                                        tip = r.fold({ "已备份 ${it.name}" }, { "备份失败：${it.message}" })
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                            )
                            TextButton(
                                text = "WebDAV 设置",
                                onClick = onOpenWebDav,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        val last = AutoBackup.lastLocalTime()
                        if (last > 0) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "上次本地备份：" + java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
                                    .format(java.util.Date(last)),
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WebDAV 自动备份", fontSize = 15.sp, color = colorScheme.onSurface)
                            Text(
                                if (WebDav.configured()) "每天上传一次到你的网盘（覆盖同名文件）"
                                else "先在「WebDAV 备份」里填好服务器地址",
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Switch(
                            checked = webdavOn,
                            enabled = WebDav.configured(),
                            onCheckedChange = {
                                webdavOn = it
                                AutoBackup.webdavEnabled = it
                            },
                        )
                    }
                }
            }

            if (tip != null) {
                item {
                    Text(tip!!, fontSize = 12.sp, color = colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }

            item {
                Text(
                    "本地备份文件（${files.size}）",
                    fontSize = 13.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp),
                )
            }
            items(files.size) { index ->
                val file = files[index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(file.name, fontSize = 13.sp, color = colorScheme.onSurface)
                        Text(
                            "${file.length() / 1024} KB · " +
                                java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
                                    .format(java.util.Date(file.lastModified())),
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    IconButton(onClick = {
                        AutoBackup.deleteLocal(file)
                        refresh()
                        tip = "已删除 ${file.name}"
                    }) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "删除",
                            tint = Color(0xFFC8432B),
                        )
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
        }
    }
}
