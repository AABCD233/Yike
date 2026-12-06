package com.yike.focus.ui.screen.countdown

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.Countdown
import com.yike.focus.data.Countdowns
import com.yike.focus.ui.navigation3.Navigator
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

@Composable
fun CountdownScreen(navController: Navigator) {
    var version by remember { mutableIntStateOf(0) }
    val list = remember(version, Countdowns.version.value) {
        Countdowns.all()
            .filter { it.due() || (!Countdowns.hideFuture && it.showInList != "NEVER") }
            .sortedBy { if (it.due()) 0 else 1 }
    }
    var editing by remember { mutableStateOf<Countdown?>(null) }
    var creating by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 6.dp, end = 8.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { navController.pop() }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = colorScheme.onBackground)
                }
                Text("倒数日", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { creating = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "添加", tint = colorScheme.onBackground)
                }
            }

            if (list.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("还没有该显示的倒数日", fontSize = 14.sp, color = colorScheme.onSurfaceVariantSummary)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(list, key = { it.id }) { item ->
                        Box(modifier = if (item.due()) Modifier else Modifier.alpha(0.45f)) {
                            CountdownCard(item) { editing = item }
                        }
                    }
                }
            }
        }

    }

    val target = editing
    if (creating || target != null) {
        CountdownEditDialog(
            initial = target,
            onDismiss = { creating = false; editing = null },
            onSave = { item ->
                Countdowns.upsert(item)
                version++
                creating = false
                editing = null
            },
            onDelete = {
                target?.let { Countdowns.delete(it.id) }
                version++
                creating = false
                editing = null
            },
        )
    }
}

@Composable
private fun CountdownCard(item: Countdown, onClick: () -> Unit) {
    val days = item.daysLeft()
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        showIndication = true,
        pressFeedbackType = top.yukonga.miuix.kmp.utils.PressFeedbackType.Tilt,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, fontSize = 16.sp, color = colorScheme.onSurface)
                Spacer(Modifier.height(3.dp))
                Text(
                    buildString {
                        append(item.date)
                        if (item.repeat != "NONE") append(" · ").append(item.repeatLabel())
                        if (!item.due()) append(" · 未到显示日期")
                    },
                    fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    when {
                        days > 0 -> days.toString()
                        days == 0L -> "今天"
                        else -> (-days).toString()
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (days in 0..7) colorScheme.primary else colorScheme.onSurface,
                )
                Text(
                    if (days < 0) "已过去" else "剩余天数",
                    fontSize = 10.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun CountdownEditDialog(
    initial: Countdown?,
    onDismiss: () -> Unit,
    onSave: (Countdown) -> Unit,
    onDelete: () -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: "") }
    var reminders by remember { mutableStateOf(initial?.reminders ?: listOf(0)) }
    var reminderOn by remember { mutableStateOf((initial?.reminders ?: listOf(0)).isNotEmpty()) }
    var reminderOn by remember { mutableStateOf((initial?.reminders ?: listOf(0)).isNotEmpty()) }
    var hour by remember { mutableIntStateOf(initial?.hour ?: 9) }
    var minute by remember { mutableIntStateOf(initial?.minute ?: 0) }
    var repeat by remember { mutableStateOf(initial?.repeat ?: "NONE") }
    var showInList by remember { mutableStateOf(initial?.showInList ?: "ALWAYS") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showReminderPicker by remember { mutableStateOf(false) }
    var showRepeatPicker by remember { mutableStateOf(false) }
    var showShowPicker by remember { mutableStateOf(false) }
    val context = LocalContext.current

    OverlayDialog(
        show = true,
        title = if (initial == null) "添加" else "编辑",
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Text("名称", fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)

            Spacer(Modifier.height(12.dp))
            SettingRow("日期", date.ifBlank { "选择日期" }) { showDatePicker = true }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("提醒", fontSize = 14.sp, color = colorScheme.onSurface, modifier = Modifier.weight(1f))
                androidx.compose.material3.Switch(
                    checked = reminderOn,
                    onCheckedChange = { on ->
                        reminderOn = on
                        if (on && reminders.isEmpty()) reminders = listOf(0)
                    },
                )
            }
            if (reminderOn) {
                SettingRow("提醒时机", remindersLabel(reminders)) { showReminderPicker = true }
                SettingRow("提醒时间", "%02d:%02d".format(hour, minute)) {
                    android.app.TimePickerDialog(context, { _, h, m ->
                        hour = h
                        minute = m
                    }, hour, minute, true).show()
                }
            }
            SettingRow("重复", Countdown(0, "", "", repeat = repeat).repeatLabel()) {
                showRepeatPicker = true
            }
            if (repeat != "NONE") {
                Text(
                    "到日子后自动滚到下一次，适合生日、纪念日这种周期日子",
                    fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                )
            }
            SettingRow("显示", Countdown(0, "", "", showInList = showInList).showLabel()) {
                showShowPicker = true
            }

            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                if (initial != null) {
                    TextButton(text = "删除", onClick = onDelete, modifier = Modifier.weight(1f))
                } else {
                    TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f))
                }
                TextButton(
                    text = "保存",
                    onClick = {
                        if (title.isBlank()) {
                            android.widget.Toast.makeText(
                                context, "先给倒数日起个名字", android.widget.Toast.LENGTH_SHORT
                            ).show()
                            return@TextButton
                        }
                        if (date.isBlank()) {
                            android.widget.Toast.makeText(
                                context, "先选一个日期", android.widget.Toast.LENGTH_SHORT
                            ).show()
                            return@TextButton
                        }
                        onSave(
                            Countdown(
                                id = initial?.id ?: 0L,
                                title = title.trim(),
                                date = date,
                                reminders = if (reminderOn) reminders else emptyList(),
                                hour = hour,
                                minute = minute,
                                repeat = repeat,
                                showInList = showInList,
                            )
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }

    if (showDatePicker) {
        val state = androidx.compose.material3.rememberDatePickerState()
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        date = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) { androidx.compose.material3.Text("确定") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDatePicker = false }) {
                    androidx.compose.material3.Text("取消")
                }
            },
        ) { androidx.compose.material3.DatePicker(state = state) }
    }

    if (showReminderPicker) {
        var draft by remember { mutableStateOf(reminders) }
        OverlayDialog(
            show = true,
            title = "提醒",
            summary = "提醒时间 %02d:%02d".format(hour, minute),
            onDismissRequest = { showReminderPicker = false },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                listOf(0, 1, 3, 7).forEach { d ->
                    val selected = d in draft
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { draft = if (selected) draft - d else draft + d }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (d == 0) "当天" else "提前 $d 天",
                            fontSize = 14.sp,
                            color = colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) Text("✓", color = colorScheme.primary, fontSize = 16.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        text = "取消", onClick = { showReminderPicker = false }, modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        text = "确定",
                        onClick = { reminders = draft.sorted(); showReminderPicker = false },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }

    if (showRepeatPicker) {
        PickerDialog(
            title = "重复",
            options = listOf(
                "NONE" to "无", "DAILY" to "每天", "WEEKLY" to "每周",
                "MONTHLY" to "每月", "YEARLY" to "每年",
            ),
            selected = repeat,
            onDismiss = { showRepeatPicker = false },
            onPick = { repeat = it; showRepeatPicker = false },
        )
    }

    if (showShowPicker) {
        PickerDialog(
            title = "显示",
            options = listOf(
                "ALWAYS" to "一直显示", "ON_DAY" to "当天显示",
                "BEFORE3" to "提前 3 天显示", "BEFORE7" to "提前 7 天显示",
                "NEVER" to "不显示",
            ),
            selected = showInList,
            onDismiss = { showShowPicker = false },
            onPick = { showInList = it; showShowPicker = false },
        )
    }
}

private fun remindersLabel(reminders: List<Int>): String {
    if (reminders.isEmpty()) return "无"
    return reminders.sortedDescending().joinToString("，") {
        if (it == 0) "当天" else if (it % 7 == 0) "提前 ${it / 7} 周" else "提前 $it 天"
    }
}

@Composable
private fun PickerDialog(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    OverlayDialog(show = true, title = title, onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            options.forEach { (value, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPick(value) }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, fontSize = 14.sp, color = colorScheme.onSurface, modifier = Modifier.weight(1f))
                    if (value == selected) Text("✓", fontSize = 16.sp, color = colorScheme.primary)
                }
            }
            Spacer(Modifier.height(6.dp))
            TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SettingRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 14.sp, color = colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text(value, fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
        Spacer(Modifier.width(4.dp))
        Text("›", fontSize = 16.sp, color = colorScheme.onSurfaceVariantSummary)
    }
}
