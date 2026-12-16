package com.yike.focus.ui.screen.todo

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.FocusTimer
import com.yike.focus.data.Reminders
import com.yike.focus.data.TimerMode
import com.yike.focus.data.Todo
import com.yike.focus.data.TodoKind
import com.yike.focus.data.TodoStore
import com.yike.focus.ui.navigation3.Navigator
import com.yike.focus.ui.navigation3.Route
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import java.io.File

@Composable
internal fun TaskDetailDialog(
    todo: Todo,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onChangeBackground: () -> Unit,
    onOpenWhitelist: () -> Unit,
    onOpenHistory: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onQuadrant: (Int) -> Unit = {},
    quadrantMode: Boolean = false,
) {
    // 一次查完（IO 线程）：以前是组合期同步查 3 次库，而且「最近七天」拿的是全局数据不是这条待办的
    val stats by androidx.compose.runtime.produceState<TaskStats?>(null, todo.id) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            TaskStats(
                count = TodoStore.todayCount(todo.id),
                todaySeconds = TodoStore.todaySeconds(todo.id),
                totalSeconds = TodoStore.totalSecondsFor(todo.id),
                week = TodoStore.dailySecondsFor(todo.id, 7),
            )
        }
    }
    val count = stats?.count ?: 0
    val week = stats?.week ?: emptyList()

    OverlayDialog(
        show = true,
        title = todo.title,
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PanelAction("编辑", Icons.Rounded.Edit, Modifier.weight(1f), onClick = onEdit)
                PanelAction(
                    "更换背景",
                    Icons.Rounded.Image,
                    Modifier.weight(1f),
                    enabled = !quadrantMode,
                    onClick = { if (!quadrantMode) onChangeBackground() },
                )
                PanelAction("白名单", Icons.Rounded.Apps, Modifier.weight(1f), onClick = onOpenWhitelist)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!quadrantMode) {
                    PanelAction("上移", Icons.Rounded.ArrowUpward, Modifier.weight(1f), onClick = onMoveUp)
                    PanelAction("下移", Icons.Rounded.ArrowDownward, Modifier.weight(1f), onClick = onMoveDown)
                }
                PanelAction("删除", Icons.Rounded.DeleteOutline, Modifier.weight(1f), danger = true, onClick = onDelete)
            }
            Spacer(Modifier.height(14.dp))
            Card(modifier = Modifier.fillMaxWidth(), onClick = onOpenHistory, showIndication = true) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text("专注历史记录", fontSize = 15.sp, color = colorScheme.onSurface)
                    Spacer(Modifier.weight(1f))
                    Text("${count} 次", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                }
            }
            Spacer(Modifier.height(10.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    Text("最近七天", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val max = week.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                        week.forEach { (day, sec) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (sec == 0) colorScheme.surfaceContainerHighest
                                            else colorScheme.primary.copy(alpha = 0.35f + 0.65f * (sec.toFloat() / max))
                                        ),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text("${day.dayOfMonth}", fontSize = 10.sp, color = colorScheme.onSurfaceVariantSummary)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("累计专注", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                            Text(
                                "${(stats?.totalSeconds ?: 0) / 60} 分钟",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("今日次数", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                            Text(
                                "$count 次",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = colorScheme.onSurfaceVariantSummary)
                Spacer(Modifier.width(8.dp))
                Text(
                    "定时功能：还没有设置定时提醒",
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun PanelAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier.alpha(if (enabled) 1f else 0.4f),
        onClick = { if (enabled) onClick() },
        showIndication = enabled,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (danger) Color(0xFFC8432B) else colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            Text(label, fontSize = 12.sp, color = if (danger) Color(0xFFC8432B) else colorScheme.onSurface)
        }
    }
}


private data class TaskStats(
    val count: Int,
    val todaySeconds: Int,
    val totalSeconds: Int,
    val week: List<Pair<java.time.LocalDate, Int>>,
)
