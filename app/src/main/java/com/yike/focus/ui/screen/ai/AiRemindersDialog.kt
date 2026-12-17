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
import androidx.compose.foundation.verticalScroll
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
    val context = androidx.compose.ui.platform.LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var prompt by remember { mutableStateOf(initial?.prompt ?: "") }
    var hour by remember { mutableIntStateOf(initial?.hour ?: 8) }
    var minute by remember { mutableIntStateOf(initial?.minute ?: 0) }
    var repeat by remember { mutableStateOf(initial?.repeat?.uppercase() ?: "DAILY") }
    var days by remember { mutableStateOf(initial?.days ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: java.time.LocalDate.now().toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    var pickDate by remember { mutableStateOf(false) }

    fun daySet(): Set<Int> = days.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()

    fun save() {
        if (prompt.isBlank()) {
            error = "先写一句到点要发给 AI 的提示词"
            return
        }
        if (repeat == "WEEKLY" && daySet().isEmpty()) {
            error = "每周模式要点一下星期几"
            return
        }
        AiReminders.upsert(
            (initial ?: AiReminders.Item(name = "", prompt = "")).copy(
                name = name.trim().ifEmpty { "AI 提醒" },
                prompt = prompt.trim(),
                hour = hour,
                minute = minute,
                repeat = repeat,
                days = if (repeat == "WEEKLY") daySet().sorted().joinToString(",") else "",
                date = if (repeat == "ONCE") date else null,
            )
        )
        onDismiss()
    }

    OverlayDialog(
        show = true,
        title = if (initial == null) "新建 AI 提醒" else "编辑 AI 提醒",
        onDismissRequest = onDismiss,
    ) {
        // 内容多了要能滚：滚的是字段区，下面按钮固定不动
        val maxH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.6f).dp
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxH)
                    .verticalScroll(androidx.compose.foundation.rememberScrollState())
            ) {
            Caption("通知标题")
            TextField(
                value = name,
                onValueChange = { name = it },
                label = "例如：早读提醒",
                useLabelAsPlaceholder = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Caption("提示词（到点把这句话发给 AI，它写的内容就是通知正文）")
            TextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = "例如：用一句话提醒我今天最重要的一件事",
                useLabelAsPlaceholder = true,
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                maxLines = 4,
            )
            Spacer(Modifier.height(10.dp))
            Caption("提醒时间")
            PickerRow("%02d:%02d".format(hour, minute)) {
                com.yike.focus.ui.component.showSystemTimePicker(context, hour, minute) { h, m ->
                    hour = h
                    minute = m
                }
            }
            Spacer(Modifier.height(6.dp))
            Caption("重复")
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
                Spacer(Modifier.height(10.dp))
                Caption("星期几")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { d ->
                        val on = d in daySet()
                        Text(
                            listOf("一", "二", "三", "四", "五", "六", "日")[d - 1],
                            fontSize = 13.sp,
                            color = if (on) colorScheme.onPrimary else colorScheme.onSurface,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (on) colorScheme.primary else colorScheme.surfaceContainer)
                                .clickable {
                                    val cur = daySet().toMutableSet()
                                    if (on) cur.remove(d) else cur.add(d)
                                    days = cur.sorted().joinToString(",")
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                        )
                    }
                }
            }
            if (repeat == "ONCE") {
                Spacer(Modifier.height(10.dp))
                Caption("哪一天")
                PickerRow(date) { pickDate = true }
            }
            error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, fontSize = 12.sp, color = androidx.compose.ui.graphics.Color(0xFFC8432B))
            }
            }

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(),
                )
                Spacer(Modifier.width(16.dp))
                TextButton(
                    text = "保存",
                    onClick = { save() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }

    if (pickDate) {
        com.yike.focus.ui.component.YikeDatePickerDialog(
            onDismiss = { pickDate = false },
            onPick = { date = it },
        )
    }
}

/** 字段上方的小字说明 */
@Composable
private fun Caption(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        color = colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(start = 2.dp, bottom = 4.dp),
    )
}

/** 点开系统选择器的一行 */
@Composable
private fun PickerRow(value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colorScheme.surfaceContainer)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(value, fontSize = 14.sp, color = colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text("›", fontSize = 16.sp, color = colorScheme.onSurfaceVariantSummary)
    }
}
