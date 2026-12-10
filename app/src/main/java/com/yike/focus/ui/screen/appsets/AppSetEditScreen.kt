package com.yike.focus.ui.screen.appsets

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import com.yike.focus.data.AppPause
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
    var purpose by remember { mutableStateOf(AppSetDraft.purpose) }
    val packages = AppSetDraft.packages
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { InstalledApps.load(com.yike.focus.templateApp) }
    }
    val selectedApps = remember(packages, apps) {
        apps.filter { it.packageName in packages }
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
            Text(
                if (AppSetDraft.id == 0L) "新建应用集" else "编辑应用集",
                fontSize = 22.sp,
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
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("用途", fontSize = 14.sp, color = colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0 to "普通", 1 to "专注白名单", 2 to "专注屏蔽").forEach { (value, label) ->
                                val active = purpose == value
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            if (active) colorScheme.primary.copy(alpha = 0.15f)
                                            else colorScheme.surfaceContainerHigh
                                        )
                                        .clickable { purpose = value }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        label,
                                        fontSize = 12.sp,
                                        color = if (active) colorScheme.primary else colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "专注屏蔽会在开始专注时暂停这些应用；专注白名单则作为允许使用的应用。",
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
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
                        if (app.icon != null) {
                            androidx.compose.foundation.Image(
                                bitmap = app.icon,
                                contentDescription = null,
                                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            Spacer(Modifier.width(10.dp))
                        }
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
                if (name.isBlank()) {
                    android.widget.Toast.makeText(
                        com.yike.focus.templateApp,
                        "先给应用集起个名字",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                    return@TextButton
                }
                val saved = AppSets.upsert(
                    com.yike.focus.data.AppSet(
                        id = AppSetDraft.id,
                        name = name.trim(),
                        packages = AppSetDraft.packages,
                        purpose = purpose,
                    )
                )
                AppSetDraft.id = saved.id
                AppSetDraft.purpose = purpose
                if (purpose == 2) {
                    if (AppPause.state() == AppPause.State.NOT_INSTALLED) {
                        android.widget.Toast.makeText(
                            com.yike.focus.templateApp,
                            "未安装 Shizuku：应用集会保存，但暂时无法暂停应用",
                            android.widget.Toast.LENGTH_LONG,
                        ).show()
                    } else if (AppPause.state() == AppPause.State.NO_PERMISSION) {
                        AppPause.requestPermission()
                    } else {
                        AppPause.setEnabled(true)
                    }
                }
                onDone()
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
        )
    }
}
