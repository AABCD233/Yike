package com.yike.focus.ui.screen.webdav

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.yike.focus.data.WebDav
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** WebDAV 备份：自填服务器，上传 / 恢复 zip 备份 */
@Composable
fun WebDavScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(WebDav.url) }
    var user by remember { mutableStateOf(WebDav.user) }
    var password by remember { mutableStateOf(WebDav.password) }
    var fileName by remember { mutableStateOf(WebDav.fileName) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun persist() {
        WebDav.url = url.trim()
        WebDav.user = user.trim()
        WebDav.password = password
        WebDav.fileName = fileName.trim().ifBlank { "yike-backup.zip" }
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
            Text("WebDAV 备份", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(
                            "把备份存到你自己的网盘（支持 WebDAV，例如坚果云、Nextcloud）",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.height(10.dp))
                        TextField(
                            value = url,
                            onValueChange = { url = it; persist() },
                            label = "服务器地址（含目录）",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        TextField(
                            value = user,
                            onValueChange = { user = it; persist() },
                            label = "用户名",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        TextField(
                            value = password,
                            onValueChange = { password = it; persist() },
                            label = "密码 / 应用密码",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        TextField(
                            value = fileName,
                            onValueChange = { fileName = it; persist() },
                            label = "备份文件名",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                text = if (busy) "处理中…" else "测试连接",
                                enabled = !busy && url.isNotBlank(),
                                onClick = {
                                    persist()
                                    busy = true
                                    message = null
                                    error = null
                                    scope.launch {
                                        val r = withContext(Dispatchers.IO) { WebDav.test() }
                                        busy = false
                                        r.onSuccess { message = it }
                                            .onFailure { error = it.message ?: "连接失败" }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = if (busy) "上传中…" else "立即上传",
                                enabled = !busy && url.isNotBlank(),
                                onClick = {
                                    persist()
                                    busy = true
                                    message = null
                                    error = null
                                    scope.launch {
                                        val r = withContext(Dispatchers.IO) { WebDav.upload() }
                                        busy = false
                                        r.onSuccess { message = it }
                                            .onFailure { error = it.message ?: "上传失败" }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            text = if (busy) "恢复中…" else "从服务器恢复",
                            enabled = !busy && url.isNotBlank(),
                            onClick = {
                                persist()
                                busy = true
                                message = null
                                error = null
                                scope.launch {
                                    val r = withContext(Dispatchers.IO) { WebDav.downloadAndRestore(context) }
                                    busy = false
                                    r.onSuccess { res ->
                                        message = "已恢复：待办 ${res.todos} 条、记录 ${res.sessions} 条、清单 ${res.sets} 个"
                                    }.onFailure { error = it.message ?: "恢复失败" }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                message?.let {
                    Text(it, fontSize = 12.sp, color = colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
                }
                error?.let {
                    Text(it, fontSize = 12.sp, color = Color(0xFFC8432B), modifier = Modifier.padding(horizontal = 4.dp))
                }
                val last = WebDav.lastSyncAt
                if (last > 0) {
                    Text(
                        "上次上传：" + java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
                            .format(java.util.Date(last)),
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("怎么填", fontSize = 13.sp, color = colorScheme.onSurface)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "坚果云：地址填 https://dav.jianguoyun.com/dav/你的目录，用户名是账号邮箱，密码用「应用密码」。\n" +
                                "Nextcloud：地址填 https://你的域名/remote.php/dav/files/用户名/目录。\n" +
                                "目录需要提前在网盘里建好；恢复会覆盖同名待办与清单，专注记录是追加。",
                            fontSize = 11.sp,
                            lineHeight = 17.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
    }
}
