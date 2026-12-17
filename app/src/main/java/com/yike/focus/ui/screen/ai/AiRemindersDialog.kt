package com.yike.focus.ui.screen.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.yike.focus.data.AiReminders
import com.yike.focus.ui.component.miuix.ConfirmDialog
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** AI 定时提醒列表：到点会把提示词发给 AI，用它写的字发通知 */
@Composable
fun AiRemindersDialog(onDismiss: () -> Unit) {
    val version = AiReminders.version.value
    val items = remember(version) { AiReminders.all() }
    var editing by remember { mutableStateOf<AiReminders.Item?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AiReminders.Item?>(null) }

    OverlayDialog(
        // 编辑 / 新建 / 删除确认 的时候先收起列表，别两个框叠着
        show = editing == null && !creating && deleting == null,
        title = "AI 定时提醒",
        summary = if (items.isEmpty()) "到点把提示词发给 AI，AI 写的几句话直接变成通知" else "共 ${items.size} 条 · 到点发通知",
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                text = "＋ 新建提醒",
                onClick = { creating = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            if (items.isEmpty()) {
                Text(
                    "还没有定时提醒。\n也可以直接在对话里说「每天早上 8 点提醒我今天最重要的事」，AI 会自己建一条。",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                    items(items.size) { i ->
                        val r = items[i]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .padding(start = 6.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).clickable { editing = r }) {
                                Text(
                                    r.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${r.timeText()} · ${r.repeatText()}",
                                    fontSize = 11.sp,
                                    color = if (r.enabled) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            Switch(
                                checked = r.enabled,
                                onCheckedChange = { AiReminders.setEnabled(r.id, it) },
                            )
                            IconButton(onClick = { editing = r }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "编辑",
                                    tint = colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(onClick = { deleting = r }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "删除",
                                    tint = colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating) {
        AiReminderEditDialog(initial = null, onDismiss = { creating = false })
    }
    editing?.let { item ->
        AiReminderEditDialog(initial = item, onDismiss = { editing = null })
    }
    deleting?.let { item ->
        ConfirmDialog(
            show = true,
            title = "删除提醒",
            summary = "删除「${item.name}」（${item.timeText()} · ${item.repeatText()}）？",
            confirmText = "删除",
            onConfirm = {
                AiReminders.delete(item.id)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

/** 新建 / 编辑一条 AI 定时提醒 */
@Composable
fun AiReminderEditDialog(initial: AiReminders.Item?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var prompt by remember { mutableStateOf(initial?.prompt ?: "") }
    var hourText by remember { mutableStateOf((initial?.hour ?: 8).toString()) }
    var minuteText by remember { mutableStateOf((initial?.minute ?: 0).let { "%02d".format(it) }) }
    var repeat by remember { mutableStateOf(initial?.repeat?.uppercase() ?: "DAILY") }
    var days by remember { mutableStateOf(initial?.days ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    fun save() {
        val hour = hourText.toIntOrNull()
        val minute = minuteText.toIntOrNull()
        if (prompt.isBlank()) {
            error = "先写一句到点要发给 AI 的提示词"
            return
        }
        if (hour == null || hour !in 0..23 || minute == null || minute !in 0..59) {
            error = "时间填 0-23 时、0-59 分"
            return
        }
        if (repeat == "WEEKLY" && days.split(',').mapNotNull { it.trim().toIntOrNull() }.none { it in 1..7 }) {
            error = "每周模式要填 1-7，比如 1,3,5"
            return
        }
        if (repeat == "ONCE" && date.isBlank()) {
            error = "只一次要填日期，比如 2026-12-20"
            return
        }
        AiReminders.upsert(
            (initial ?: AiReminders.Item(name = "", prompt = "")).copy(
                name = name.trim().ifEmpty { "AI 提醒" },
                prompt = prompt.trim(),
                hour = hour,
                minute = minute,
                repeat = repeat,
                days = if (repeat == "WEEKLY") days.trim() else "",
                date = if (repeat == "ONCE") date.trim() else null,
            )
        )
        onDismiss()
    }

    OverlayDialog(
        show = true,
        title = if (initial == null) "新建 AI 提醒" else "编辑 AI 提醒",
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TextField(
                value = name,
                onValueChange = { name = it },
                label = "提醒名字（通知标题）",
                useLabelAsPlaceholder = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            TextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = "到点发给 AI 的提示词",
                useLabelAsPlaceholder = true,
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                maxLines = 4,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("时间", fontSize = 13.sp, color = colorScheme.onSurface)
                Spacer(Modifier.width(10.dp))
                TextField(
                    value = hourText,
                    onValueChange = { new ->
                        if (new.length <= 2 && new.all { it.isDigit() }) hourText = new
                    },
                    modifier = Modifier.width(80.dp),
                    singleLine = true,
                )
                Text(" : ", fontSize = 15.sp, color = colorScheme.onSurface)
                TextField(
                    value = minuteText,
                    onValueChange = { new ->
                        if (new.length <= 2 && new.all { it.isDigit() }) minuteText = new
                    },
                    modifier = Modifier.width(80.dp),
                    singleLine = true,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DAILY" to "每天", "WEEKLY" to "每周", "ONCE" to "只一次").forEach { (key, label) ->
                    val on = repeat == key
                    Text(
                        label,
                        fontSize = 13.sp,
                        color = if (on) colorScheme.onPrimary else colorScheme.onSurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (on) colorScheme.primary else colorScheme.surfaceContainer)
                            .clickable { repeat = key }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
            if (repeat == "WEEKLY") {
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = days,
                    onValueChange = { days = it },
                    label = "星期几（1=周一 … 7=周日，逗号分隔）",
                    useLabelAsPlaceholder = true,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
            if (repeat == "ONCE") {
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = date,
                    onValueChange = { date = it },
                    label = "日期（yyyy-MM-dd）",
                    useLabelAsPlaceholder = true,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
            error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, fontSize = 12.sp, color = androidx.compose.ui.graphics.Color(0xFFC8432B))
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(20.dp))
                TextButton(
                    text = "保存",
                    onClick = { save() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
