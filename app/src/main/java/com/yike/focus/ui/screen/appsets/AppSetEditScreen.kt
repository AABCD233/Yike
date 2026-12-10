package com.yike.focus.ui.screen.appsets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.AppSets
import com.yike.focus.data.InstalledApp
import com.yike.focus.data.InstalledApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** 新建 / 编辑应用集（对应霜息的「新建应用集」页） */
@Composable
fun AppSetEditScreen(
    onBack: () -> Unit,
    onPickApps: () -> Unit,
    onDone: () -> Unit,
) {
    var name by remember { mutableStateOf(AppSetDraft.name) }
    var isDefault by remember { mutableStateOf(AppSetDraft.isPauseDefault) }
    val packages = AppSetDraft.packages
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { InstalledApps.load(com.yike.focus.templateApp, withIcons = false) }
    }
    val selectedApps = remember(packages, apps) {
        apps.filter { it.packageName in packages }
    }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = colorScheme.onBackground)
            }
            Text(
                if (AppSetDraft.id == 0L) "新建应用集" else "编辑应用集",
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onBackground,
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                MiuixTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        AppSetDraft.name = it
                    },
                    label = "应用集名称",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("设为专注屏蔽默认", fontSize = 14.sp, color = colorScheme.onSurface)
                            Text(
                                "开始专注时暂停这个集合",
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Switch(checked = isDefault, onCheckedChange = { isDefault = it })
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onPickApps,
                    showIndication = true,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("选择应用（${packages.size}）", fontSize = 14.sp, color = colorScheme.onSurface)
                        Spacer(Modifier.weight(1f))
                        Text(">", fontSize = 14.sp, color = colorScheme.onSurfaceVariantSummary)
                    }
                }
            }
            if (selectedApps.isEmpty()) {
                item {
                    Text(
                        "尚未选择应用，点上面的「选择应用」添加",
                        fontSize = 12.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            } else {
                items(selectedApps, key = { it.packageName }) { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, fontSize = 14.sp, color = colorScheme.onSurface, maxLines = 1)
                            Text(
                                app.packageName,
                                fontSize = 10.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        TextButton(
            text = "确定",
            onClick = {
                if (name.isBlank()) return@TextButton
                val saved = AppSets.upsert(
                    com.yike.focus.data.AppSet(
                        id = AppSetDraft.id,
                        name = name.trim(),
                        packages = AppSetDraft.packages,
                    )
                )
                if (isDefault) AppSets.setPauseSet(saved.id)
                AppSetDraft.id = saved.id
                AppSetDraft.isPauseDefault = isDefault
                onDone()
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
        )
    }
}
