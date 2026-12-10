package com.yike.focus.ui.screen.appsets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import top.yukonga.miuix.kmp.overlay.OverlayDialog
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
import com.yike.focus.data.InstalledApp
import com.yike.focus.data.InstalledApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** 选择应用（对应霜息的「选择应用」页） */
@Composable
fun AppSetPickerScreen(onBack: () -> Unit) {
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("user") }
    var selected by remember { mutableStateOf(AppSetDraft.packages) }
    var warnSystem by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(5) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { InstalledApps.load(com.yike.focus.templateApp) }
    }

    val filtered = remember(apps, query, filter) {
        apps.filter { app ->
            val matchFilter = when (filter) {
                "user" -> !app.isSystem
                "system" -> app.isSystem
                "dual" -> app.isDual
                else -> true
            }
            matchFilter && (query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true))
        }
    }
    val selectedApps = remember(apps, selected) {
        apps.filter { it.packageName in selected }.sortedBy { it.label.lowercase() }
    }
    val otherApps = remember(filtered, selected) {
        filtered.filter { it.packageName !in selected }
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
            Text("选择应用", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        }

        MiuixTextField(
            value = query,
            onValueChange = { query = it },
            label = "搜索名称或包名",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("user" to "用户应用", "dual" to "双开应用", "system" to "系统应用").forEach { (key, label) ->
                val active = filter == key
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (active) colorScheme.primary.copy(alpha = 0.15f)
                            else colorScheme.surfaceContainerHigh
                        )
                        .clickable { filter = key }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        label,
                        fontSize = 12.sp,
                        color = if (active) colorScheme.primary else colorScheme.onSurface,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("已选应用（${selected.size}）", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.weight(1f))
            TextButton(
                text = "全选",
                onClick = { selected = selected + filtered.map { it.packageName } },
            )
            TextButton(text = "清空", onClick = { selected = emptySet() })
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, bottom = 8.dp,
            ),
        ) {
            if (selectedApps.isNotEmpty()) {
                item {
                    Text(
                        "已选应用（${selectedApps.size}）",
                        fontSize = 12.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
                items(selectedApps, key = { it.packageName }) { app ->
                    AppPickRow(app, checked = true) {
                        selected = selected - app.packageName
                    }
                }
                item {
                    Text(
                        "全部应用",
                        fontSize = 12.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
                    )
                }
            }
            items(otherApps, key = { it.packageName }) { app ->
                AppPickRow(app, checked = false) {
                    selected = selected + app.packageName
                }
            }
        }
        TextButton(
            text = "确定（${selected.size}）",
            onClick = {
                val systemSelected = apps.filter { it.isSystem && it.packageName in selected }
                if (systemSelected.isNotEmpty()) {
                    countdown = 5
                    warnSystem = true
                } else {
                    AppSetDraft.packages = selected
                    onBack()
                }
            },
            enabled = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
        )
    }

    if (warnSystem) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            while (countdown > 0) {
                kotlinx.coroutines.delay(1000)
                countdown--
            }
        }
        OverlayDialog(
            show = true,
            title = "包含系统应用",
            summary = "系统应用被暂停/限制后可能影响手机正常使用（如设置、电话、桌面）。请确认你了解风险。",
            onDismissRequest = { warnSystem = false },
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = "取消",
                    onClick = { warnSystem = false },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = if (countdown > 0) "确定（${countdown}）" else "确定",
                    onClick = {
                        if (countdown == 0) {
                            AppSetDraft.packages = selected
                            warnSystem = false
                            onBack()
                        }
                    },
                    enabled = countdown == 0,
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}


@Composable
private fun AppPickRow(app: InstalledApp, checked: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon,
                contentDescription = null,
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)),
            )
        } else {
            Spacer(Modifier.size(36.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                app.label,
                fontSize = 14.sp,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                app.packageName,
                fontSize = 10.sp,
                color = colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            if (checked) "✓" else "○",
            fontSize = 18.sp,
            color = if (checked) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
        )
    }
}
