package com.yike.focus.ui.screen.todo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.MoreVert
import com.yike.focus.data.Todo
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import kotlin.math.roundToInt

/** 四象限名称，索引即 Todo.quadrant */
val quadrantNames = listOf("重要且紧急", "重要不紧急", "不重要但紧急", "不重要不紧急")

/**
 * 四象限视图：2×2 网格，长按卡片可以拖到别的象限。
 */
@Composable
fun QuadrantView(
    todos: List<Todo>,
    bottomPadding: Dp,
    onStart: (Todo) -> Unit,
    onOpen: (Todo) -> Unit,
    onMove: (Todo, Int) -> Unit,
    isDone: (Todo) -> Boolean = { false },
) {
    val rootOrigin = remember { mutableStateOf(Offset.Zero) }
    // 万一拖动被系统打断没走到 onDragEnd，离开页面时也把底栏手势放开
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { com.yike.focus.ui.component.bottombar.PagerSwipeLock.blocked = false }
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val ghostHalfW = with(density) { 75.dp.toPx() }
    val ghostHalfH = with(density) { 24.dp.toPx() }
    val cells = remember { mutableStateListOf<Rect>() }
    val cardOrigins = remember { mutableMapOf<Long, Offset>() }
    var drag by remember { mutableStateOf<Todo?>(null) }
    var ghost by remember { mutableStateOf(Offset.Zero) }

    fun reset() {
        drag = null
        ghost = Offset.Zero
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOrigin.value = it.boundsInRoot().topLeft },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp, top = 6.dp)
                .padding(bottom = bottomPadding + 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (row in 0..1) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (col in 0..1) {
                        val index = row * 2 + col
                        QuadrantCell(
                            index = index,
                            todos = todos.filter { it.quadrant == index },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .onGloballyPositioned { coords ->
                                    val rect = coords.boundsInRoot()
                                    while (cells.size <= index) cells.add(Rect.Zero)
                                    cells[index] = rect
                                },
                            onStart = onStart,
                            onOpen = onOpen,
                            isDone = isDone,
                            onDragStart = { todo, offset ->
                                drag = todo
                                ghost = (cardOrigins[todo.id] ?: Offset.Zero) + offset
                            },
                            onDragMove = { delta -> ghost += delta },
                            onDragEnd = { todo ->
                                val target = cells.indexOfFirst { it.contains(ghost) }
                                if (target in 0..3 && todo.quadrant != target) onMove(todo, target)
                                reset()
                            },
                            onCardPositioned = { todo, pos -> cardOrigins[todo.id] = pos },
                        )
                    }
                }
            }
        }

        drag?.let { todo ->
            val origin = rootOrigin.value
            Box(
                modifier = Modifier
                    .size(width = 150.dp, height = 48.dp)
                    .offset {
                        IntOffset(
                            (ghost.x - origin.x - ghostHalfW).roundToInt(),
                            (ghost.y - origin.y - ghostHalfH).roundToInt(),
                        )
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorScheme.primary.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(todo.title, fontSize = 13.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun QuadrantCell(
    index: Int,
    todos: List<Todo>,
    modifier: Modifier = Modifier,
    onStart: (Todo) -> Unit,
    onOpen: (Todo) -> Unit,
    isDone: (Todo) -> Boolean,
    onDragStart: (Todo, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: (Todo) -> Unit,
    onCardPositioned: (Todo, Offset) -> Unit,
) {
    val cellTint = when (index) {
        0 -> Color(0xFFE8553E)
        1 -> Color(0xFF3E8EE8)
        2 -> Color(0xFFE8A33E)
        else -> Color(0xFF6B7280)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(cellTint.copy(alpha = 0.10f))
            .padding(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(quadrantNames[index], fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cellTint)
            Text(" ${todos.size}", fontSize = 12.sp, color = cellTint.copy(alpha = 0.8f))
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (todos.isEmpty()) {
                Text(
                    "长按卡片拖到这里",
                    fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            todos.forEach { todo ->
                val done = isDone(todo)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (done) 0.45f else 1f)
                        .onGloballyPositioned { onCardPositioned(todo, it.boundsInRoot().topLeft) }
                        .clip(RoundedCornerShape(10.dp))
                        .background(colorScheme.surface)
                        .pointerInput(todo.id, todo.quadrant) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    // 拖动期间把底栏翻页手势关掉，免得横拖时被当成翻页
                                    com.yike.focus.ui.component.bottombar.PagerSwipeLock.blocked = true
                                    onDragStart(todo, it)
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    onDragMove(amount)
                                },
                                onDragEnd = {
                                    com.yike.focus.ui.component.bottombar.PagerSwipeLock.blocked = false
                                    onDragEnd(todo)
                                },
                                onDragCancel = {
                                    com.yike.focus.ui.component.bottombar.PagerSwipeLock.blocked = false
                                    onDragEnd(todo)
                                },
                            )
                        }
                        .clickable { onStart(todo) }
                        .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                todo.title,
                                fontSize = 13.sp,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textDecoration = if (done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                            )
                            Text(
                                subtitleOf(todo, 0, 0),
                                fontSize = 10.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        androidx.compose.material3.IconButton(
                            onClick = { onOpen(todo) },
                            modifier = Modifier.size(28.dp),
                        ) {
                            androidx.compose.material3.Icon(
                                androidx.compose.material.icons.Icons.Rounded.MoreVert,
                                contentDescription = "详情",
                                tint = colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
