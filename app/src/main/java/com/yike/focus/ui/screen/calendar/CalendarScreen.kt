package com.yike.focus.ui.screen.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.CalendarLogic
import com.yike.focus.data.StartTodo
import com.yike.focus.data.Todo
import com.yike.focus.data.TodoKind
import com.yike.focus.data.TodoStore
import com.yike.focus.data.TimerMode
import com.yike.focus.data.Reminders
import com.yike.focus.ui.screen.todo.AddTodoDialog
import java.time.LocalDate
import java.time.YearMonth
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** 日历：月视图 / 周视图，点某天看当天待办，右下角新建 */
@Composable
fun CalendarScreen(onStartFocus: () -> Unit) {
    val context = LocalContext.current
    var refreshKey by remember { mutableIntStateOf(0) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var weekMode by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }

    val todos = remember(refreshKey) { TodoStore.todos() }
    val secondsByDay = remember(refreshKey, month) {
        // 取当前月份范围内的每日专注秒数，用来在格子上打点
        val start = month.atDay(1)
        val end = month.atEndOfMonth().plusDays(1)
        val out = mutableMapOf<LocalDate, Int>()
        TodoStore.dailySeconds(
            (end.toEpochDay() - start.toEpochDay()).toInt(),
            endDate = month.atEndOfMonth(),
        ).forEach { (d, s) -> out[d] = s }
        out
    }

    val dayTodos = remember(refreshKey, selected) { CalendarLogic.todosOn(todos, selected) }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        // 标题栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("日历", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
            Spacer(Modifier.weight(1f))
            TextButton(
                text = if (weekMode) "月视图" else "周视图",
                onClick = { weekMode = !weekMode },
            )
        }

        // 月份切换
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { month = month.minusMonths(1) }) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "上个月", tint = colorScheme.onSurfaceVariantSummary)
            }
            Text(
                "${month.year} 年 ${month.monthValue} 月",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
            )
            IconButton(onClick = { month = month.plusMonths(1) }) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "下个月", tint = colorScheme.onSurfaceVariantSummary)
            }
            Spacer(Modifier.weight(1f))
            TextButton(
                text = "今天",
                onClick = {
                    month = YearMonth.now()
                    selected = LocalDate.now()
                },
            )
        }

        if (!weekMode) {
            WeekdayHeader()
            MonthGrid(
                month = month,
                selected = selected,
                secondsByDay = secondsByDay,
                onSelect = { selected = it },
            )
        } else {
            WeekStrip(
                selected = selected,
                secondsByDay = secondsByDay,
                onSelect = { selected = it },
            )
        }

        // 当天待办
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${selected.monthValue} 月 ${selected.dayOfMonth} 日",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (dayTodos.isEmpty()) "没有待办" else "${dayTodos.size} 项",
                fontSize = 12.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.weight(1f))
            val sec = secondsByDay[selected] ?: 0
            if (sec > 0) {
                Text(
                    "专注 ${sec / 60} 分钟",
                    fontSize = 12.sp,
                    color = colorScheme.primary,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (dayTodos.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "这天没有安排，点右下角 + 加一条",
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
            items(dayTodos, key = { it.id }) { todo ->
                DayTodoRow(todo) {
                    StartTodo.start(todo)
                    onStartFocus()
                }
            }
        }
    }

    // 右下角新建
    Box(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        contentAlignment = Alignment.BottomEnd,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(colorScheme.primary)
                .clickable { showAdd = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "新建待办", tint = colorScheme.onPrimary)
        }
    }

    if (showAdd) {
        AddTodoDialog(
            onDismiss = { showAdd = false },
            onCreate = { todo ->
                val id = TodoStore.insertTodo(todo)
                if (id <= 0) {
                    android.widget.Toast.makeText(
                        context, "保存失败，请重试", android.widget.Toast.LENGTH_LONG
                    ).show()
                } else {
                    TodoStore.todos().firstOrNull { it.id == id }?.let { Reminders.schedule(context, it) }
                    showAdd = false
                    refreshKey++
                }
            },
        )
    }
}

@Composable
private fun WeekdayHeader() {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
            Text(
                label,
                fontSize = 11.sp,
                color = colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selected: LocalDate,
    secondsByDay: Map<LocalDate, Int>,
    onSelect: (LocalDate) -> Unit,
) {
    val cells = remember(month) { CalendarLogic.monthGrid(month) }
    val today = LocalDate.now()
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(modifier = Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                isSelected = date == selected,
                                isToday = date == today,
                                hasRecord = CalendarLogic.hasRecord(secondsByDay, date),
                                onClick = { onSelect(date) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    hasRecord: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (isSelected) colorScheme.primary else Color.Transparent)
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(1.dp, colorScheme.primary, CircleShape)
                } else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "${date.dayOfMonth}",
            fontSize = 14.sp,
            color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurface,
        )
        if (hasRecord) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .size(3.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colorScheme.onPrimary else colorScheme.primary),
            )
        }
    }
}

@Composable
private fun WeekStrip(
    selected: LocalDate,
    secondsByDay: Map<LocalDate, Int>,
    onSelect: (LocalDate) -> Unit,
) {
    val days = remember(selected) { CalendarLogic.weekOf(selected) }
    val today = LocalDate.now()
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        days.forEach { date ->
            val isSelected = date == selected
            Card(
                modifier = Modifier.weight(1f),
                onClick = { onSelect(date) },
                showIndication = true,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        listOf("一", "二", "三", "四", "五", "六", "日")[date.dayOfWeek.value - 1],
                        fontSize = 11.sp,
                        color = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${date.dayOfMonth}",
                        fontSize = 16.sp,
                        fontWeight = if (isSelected || date == today) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) colorScheme.primary
                        else if (date == today) colorScheme.onSurface
                        else colorScheme.onSurface.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (CalendarLogic.hasRecord(secondsByDay, date)) colorScheme.primary
                                else Color.Transparent
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayTodoRow(todo: Todo, onStart: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), onClick = onStart, showIndication = true) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(todo.title, fontSize = 15.sp, color = colorScheme.onSurface)
                Spacer(Modifier.height(3.dp))
                Text(
                    when (todo.kind) {
                        TodoKind.GOAL -> "定目标 · 共 %.0f 小时".format(todo.targetHours)
                        TodoKind.HABIT -> "养习惯 · 每天 ${todo.dailyMin} 分钟"
                        else -> when (todo.timerMode) {
                            TimerMode.COUNTUP -> "正向计时"
                            TimerMode.NONE -> "不计时"
                            else -> "${todo.durationMin} 分钟 · ${todo.totalRounds} 轮"
                        }
                    },
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
            }
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = "开始",
                tint = colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
