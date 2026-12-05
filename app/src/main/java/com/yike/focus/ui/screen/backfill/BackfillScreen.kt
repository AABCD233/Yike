package com.yike.focus.ui.screen.backfill

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.TodoStore
import com.yike.focus.ui.navigation3.Navigator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** 补录计时：正常计时，停止后把这段时长记到选定那天 */
@Composable
fun BackfillScreen(
    navController: Navigator,
    date: String,
    todoId: Long?,
    title: String,
) {
    val startAt = remember { System.currentTimeMillis() }
    var now by remember { mutableLongStateOf(startAt) }
    var confirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val elapsed = ((now - startAt) / 1000L).toInt()

    Box(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 6.dp, end = 16.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { navController.pop() }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = colorScheme.onBackground)
                }
                Column {
                    Text("补录 · $date", fontSize = 15.sp, color = colorScheme.onBackground)
                    Text(title.ifBlank { "未选待办" }, fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                }
            }

            Spacer(Modifier.weight(1f))
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "%02d:%02d".format(elapsed / 60, elapsed % 60),
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Light,
                    color = colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                Text("停止后保存到 $date", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            }
            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "取消", onClick = { navController.pop() }, modifier = Modifier.weight(1f)
                )
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "停止并保存",
                    onClick = { confirm = true },
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }

    if (confirm) {
        val minutes = (elapsed / 60).coerceAtLeast(if (elapsed > 0) 1 else 0)
        OverlayDialog(
            show = true,
            title = "保存补录",
            summary = "把 $minutes 分钟记到 $date？",
            onDismissRequest = { confirm = false },
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "继续计时", onClick = { confirm = false }, modifier = Modifier.weight(1f)
                )
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "保存",
                    onClick = {
                        val seconds = elapsed.coerceAtLeast(1)
                        val endLocal = runCatching { java.time.LocalDate.parse(date) }
                            .getOrDefault(java.time.LocalDate.now())
                            .atTime(java.time.LocalTime.now())
                            .atZone(java.time.ZoneId.systemDefault())
                            .toInstant().toEpochMilli()
                        TodoStore.insertSession(
                            com.yike.focus.data.FocusSession(
                                todoId = todoId,
                                title = title.ifBlank { "补录专注" },
                                startTs = endLocal - seconds * 1000L,
                                endTs = endLocal,
                                seconds = seconds,
                                kind = "focus",
                                abandoned = false,
                                manual = true,
                            )
                        )
                        confirm = false
                        navController.pop()
                    },
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
