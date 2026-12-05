package com.yike.focus.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.TodoStore
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

@Composable
fun ManualLogDialog(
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

