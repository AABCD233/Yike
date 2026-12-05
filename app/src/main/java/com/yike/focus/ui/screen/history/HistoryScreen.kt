package com.yike.focus.ui.screen.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.FocusSession
import com.yike.focus.data.TodoStore
import com.yike.focus.ui.navigation3.Navigator
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun HistoryScreen(navController: Navigator) {
    var refresh by remember { mutableStateOf(0) }
    var showLog by remember { mutableStateOf(false) }
    val sessions = remember(refresh) {
        TodoStore.sessionsBetween(0L, Long.MAX_VALUE / 2).sortedByDescending { it.startTs }
    }
    val byDay = remember(refresh, sessions) {
        sessions.groupBy { Instant.ofEpochMilli(it.startTs).atZone(ZoneId.systemDefault()).toLocalDate() }
    }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 6.dp, end = 16.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { navController.pop() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = colorScheme.onBackground)
            }
            Text("专注记录", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
            Spacer(Modifier.weight(1f))
            top.yukonga.miuix.kmp.basic.TextButton(
                text = "补录",
                onClick = { showLog = true },
            )
        }

        if (showLog) {
            ManualLogDialog(onDismiss = { showLog = false }, onSaved = { showLog = false; refresh++ })
        }

        if (sessions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("还没有专注记录", fontSize = 14.sp, color = colorScheme.onSurfaceVariantSummary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                byDay.forEach { (day, list) ->
                    item(key = "h-$day") {
                        DayHeader(day, list)
                    }
                    items(list) { session ->
                        SessionRow(session) {
                            TodoStore.deleteSession(session.id)
                            refresh++
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualLogDialog(
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val todos = remember { TodoStore.todos() }
    var selectedTodo by remember { mutableStateOf<com.yike.focus.data.Todo?>(null) }
    var minutesText by remember { mutableStateOf("25") }
    var dayOffset by remember { mutableIntStateOf(0) }

    top.yukonga.miuix.kmp.overlay.OverlayDialog(
        show = true,
        title = "补录专注",
        summary = "没开计时也补上，只计时长，不算轮数",
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text("哪一天", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "今天", 1 to "昨天", 2 to "前天").forEach { (offset, label) ->
                    val selected = dayOffset == offset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh)
                            .clickable { dayOffset = offset }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) { Text(label, fontSize = 12.sp, color = colorScheme.onSurface) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("哪条待办（可不选）", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(6.dp))
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(todos.size + 1) { index ->
                    val t = if (index == 0) null else todos[index - 1]
                    val selected = selectedTodo?.id == t?.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh)
                            .clickable { selectedTodo = t }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) { Text(t?.title ?: "不选", fontSize = 12.sp, color = colorScheme.onSurface) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("多久", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 45, 60).forEach { value ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (minutesText == value.toString()) colorScheme.primaryContainer
                                else colorScheme.surfaceContainerHigh
                            )
                            .clickable { minutesText = value.toString() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) { Text("$value", fontSize = 12.sp, color = colorScheme.onSurface) }
                }
                top.yukonga.miuix.kmp.basic.TextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter(Char::isDigit) },
                    modifier = Modifier.width(90.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                top.yukonga.miuix.kmp.basic.TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f))
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "保存",
                    onClick = {
                        val minutes = minutesText.toIntOrNull() ?: 0
                        if (minutes <= 0) return@TextButton
                        val day = java.time.LocalDate.now().minusDays(dayOffset.toLong())
                        val end = day.atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                        TodoStore.insertSession(
                            com.yike.focus.data.FocusSession(
                                todoId = selectedTodo?.id,
                                title = selectedTodo?.title ?: "补录专注",
                                startTs = end - minutes * 60_000L,
                                endTs = end,
                                seconds = minutes * 60,
                                kind = "focus",
                                abandoned = false,
                                manual = true,
                            )
                        )
                        onSaved()
                    },
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun DayHeader(day: LocalDate, list: List<FocusSession>) {
    val total = list.filter { !it.abandoned }.sumOf { it.seconds }
    Text(
        "$day · ${list.count { !it.abandoned }} 次 · ${total / 60} 分钟",
        fontSize = 12.sp,
        color = colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
    )
}

@Composable
private fun SessionRow(session: FocusSession, onDelete: () -> Unit) {
    val start = Instant.ofEpochMilli(session.startTs).atZone(ZoneId.systemDefault())
    val end = Instant.ofEpochMilli(session.endTs).atZone(ZoneId.systemDefault())
    val kindLabel = when (session.kind) {
        "lock" -> "锁机"
        "relax" -> "休息"
        else -> "专注"
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("$kindLabel · ${session.title}", fontSize = 15.sp, color = colorScheme.onSurface)
                Spacer(Modifier.height(3.dp))
                Text(
                    "%02d:%02d - %02d:%02d · %d 分钟%s".format(
                        start.hour, start.minute, end.hour, end.minute,
                        session.seconds / 60,
                        when {
                            session.manual -> " · 补录"
                            session.abandoned -> " · 已放弃"
                            else -> ""
                        },
                    ),
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除记录", tint = colorScheme.onSurfaceVariantSummary)
            }
        }
    }
}
