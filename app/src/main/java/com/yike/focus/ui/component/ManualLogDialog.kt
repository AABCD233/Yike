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
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/**
 * 补录第一步：选待办、选日期，然后进入补录计时。
 * 真正的时长来自计时页，停止时保存到选定那天。
 */
@Composable
fun BackfillStartDialog(
    onDismiss: () -> Unit,
    onStart: (todo: com.yike.focus.data.Todo, date: String) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    // 查库放 IO，别在组合期同步读
    val todosState by androidx.compose.runtime.produceState<List<com.yike.focus.data.Todo>>(emptyList()) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { TodoStore.todos() }
    }
    val todos = todosState
    var selected by remember { mutableStateOf<com.yike.focus.data.Todo?>(null) }
    var dayOffset by remember { mutableIntStateOf(0) }

    OverlayDialog(
        show = true,
        title = "补录专注",
        summary = "和平时一样计时，停止时把这段时长记到选定的那天",
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text("记到哪一天", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "今天", 1 to "昨天", 2 to "前天").forEach { (offset, label) ->
                    val isSelected = dayOffset == offset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh
                            )
                            .clickable { dayOffset = offset }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) { Text(label, fontSize = 12.sp, color = colorScheme.onSurface) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("哪条待办", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(todos.size) { index ->
                    val t = todos[index]
                    val isSelected = selected?.id == t?.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh
                            )
                            .clickable { selected = t }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) { Text(t.title, fontSize = 12.sp, color = colorScheme.onSurface) }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f))
                TextButton(
                    text = "开始补录",
                    onClick = {
                        val todo = selected
                        if (todo == null) {
                            android.widget.Toast.makeText(
                                context, "先选一条待办", android.widget.Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            val date = java.time.LocalDate.now().minusDays(dayOffset.toLong()).toString()
                            onStart(todo, date)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
