package com.yike.focus.ui.screen.calendar

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.CalendarLogic
import com.yike.focus.data.FocusFlow
import com.yike.focus.data.FocusSession
import com.yike.focus.data.Repeat
import com.yike.focus.data.StartTodo
import com.yike.focus.data.TimerMode
import com.yike.focus.data.Todo
import com.yike.focus.data.TodoKind
import com.yike.focus.data.TodoListLogic
import com.yike.focus.data.TodoStore
import com.yike.focus.ui.screen.todo.AddTodoDialog
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

private val WEEKDAY_LABELS = listOf("一", "二", "三", "四", "五", "六", "日")

/** 月份 -> pager index，用固定基准月避免负数 */
private val BASE_MONTH = YearMonth.of(2000, 1)
private val BASE_MONDAY = LocalDate.of(2000, 1, 3) // 周一

private fun monthIndexOf(m: YearMonth) =
    ((m.year - BASE_MONTH.year) * 12 + (m.monthValue - BASE_MONTH.monthValue))

private fun monthAt(index: Int) = BASE_MONTH.plusMonths(index.toLong())

private fun weekIndexOf(d: LocalDate) =
    ((d.toEpochDay() - BASE_MONDAY.toEpochDay()) / 7).toInt()

private fun weekAt(index: Int) = BASE_MONDAY.plusDays(index.toLong() * 7)

/** 日历：同一套格子，可折叠成周视图，支持左右滑动翻页 */
@Composable
fun CalendarScreen(onStartFocus: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var refreshKey by remember { mutableIntStateOf(0) }
    // 待办数据变了（比如 AI 助手改了待办）就整体刷新
    val storeVersion = TodoStore.version.value
    androidx.compose.runtime.LaunchedEffect(storeVersion) { refreshKey++ }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var expanded by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var checkIn by remember { mutableStateOf<Todo?>(null) }

    val todos = remember(refreshKey) { TodoStore.todos() }
    // 只查一次库，把「已完成」的待办 id 记下来，避免每个格子都去查 SQLite
    val doneIds: Set<Long> = remember(refreshKey) {
        todos.filter { t ->
            FocusFlow.isDone(t) ||
                TodoListLogic.isHabitDone(t, TodoStore.todaySeconds(t.id), TodoStore.todayCount(t.id))
        }.map { it.id }.toSet()
    }
    val doneOf: (Todo) -> Boolean = remember(doneIds) { { t: Todo -> t.id in doneIds } }

    // 月份范围里的专注记录，用于格子上的小点
    val recordedDays = remember(refreshKey, selected.year, selected.monthValue) {
        val month = YearMonth.from(selected)
        val days = TodoStore.dailySeconds(
            month.lengthOfMonth(),
            endDate = month.atEndOfMonth(),
        )
        days.filter { it.second > 0 }.map { it.first }.toSet()
    }

    val prepared = remember(refreshKey) { CalendarLogic.prepare(todos) }
    val dayTodos = remember(prepared, selected) { CalendarLogic.todosOnPrepared(prepared, selected) }

    // 展开时按「月」翻页，折叠时按「周」翻页
    val pagerCount = if (expanded) 600 else 600 * 4
    val initialPage = if (expanded) monthIndexOf(YearMonth.from(selected)) else weekIndexOf(selected)
    val pagerState = rememberPagerState(initialPage = initialPage) { pagerCount }

    // 展开/折叠会改变「一页」的含义：先对齐到当前选中日期所在页，再监听翻页
    LaunchedEffect(pagerState, expanded) {
        val target = if (expanded) monthIndexOf(YearMonth.from(selected)) else weekIndexOf(selected)
        if (target != pagerState.currentPage) pagerState.scrollToPage(target)
        snapshotFlow { pagerState.currentPage }.collect { page ->
            val today = LocalDate.now()
            selected = if (expanded) {
                val m = monthAt(page)
                if (YearMonth.from(today) == m) today else m.atDay(1)
            } else {
                val monday = weekAt(page)
                if (!today.isBefore(monday) && !today.isAfter(monday.plusDays(6))) today else monday
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        // 顶栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val weekDays = remember(selected) { CalendarLogic.weekOf(selected) }
            Text(
                if (expanded) {
                    "${selected.year} 年 ${selected.monthValue} 月"
                } else {
                    val a = weekDays.first()
                    val b = weekDays.last()
                    if (a.monthValue == b.monthValue) "${a.monthValue} 月 ${a.dayOfMonth}–${b.dayOfMonth} 日"
                    else "${a.monthValue}/${a.dayOfMonth} – ${b.monthValue}/${b.dayOfMonth}"
                },
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onBackground,
            )
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = {
                expanded = !expanded
            }) {
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "收起到周" else "展开整月",
                    tint = colorScheme.onSurfaceVariantSummary,
                )
            }
            Spacer(Modifier.weight(1f))
            TextButton(
                text = "今天",
                onClick = {
                    val today = LocalDate.now()
                    selected = today
                    scope.launch {
                        val target = if (expanded) monthIndexOf(YearMonth.from(today)) else weekIndexOf(today)
                        pagerState.animateScrollToPage(target)
                    }
                },
            )
        }

        WeekdayHeader()

        // 日历本体：展开=整月，折叠=一周，左右滑动翻页
        // 每行高度取「格子宽度」和 52dp 的较小值：平板上按宽度算会高得离谱，日期会被挤到屏幕外
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val cellW = (maxWidth - 20.dp) / 7
            val rowH = minOf(cellW, 52.dp)
            val gridHeight by animateDpAsState(
                targetValue = rowH * (if (expanded) 6 else 1),
                animationSpec = tween(200),
                label = "gridHeight",
            )
            // 只有日历这块区域响应左右滑：消费掉手势，外层底栏翻页就收不到
            val swipeScope = rememberCoroutineScope()
            val swipeThreshold = with(androidx.compose.ui.platform.LocalDensity.current) { 56.dp.toPx() }
            var dragAccum by remember { mutableStateOf(0f) }
            HorizontalPager(
                state = pagerState,
                // 手势由下面的 pointerInput 接管：只有日历这块区域吞掉滑动，别处照常翻底栏
                userScrollEnabled = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight)
                    .draggable(
                        orientation = androidx.compose.foundation.gestures.Orientation.Horizontal,
                        state = rememberDraggableState { delta -> dragAccum += delta },
                        onDragStarted = { dragAccum = 0f },
                        onDragStopped = {
                            if (dragAccum <= -swipeThreshold) {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            } else if (dragAccum >= swipeThreshold) {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                            dragAccum = 0f
                        },
                    ),

                pageSpacing = 0.dp,
            ) { page ->
                val rows = if (expanded) {
                    CalendarLogic.monthGrid(monthAt(page)).chunked(7)
                } else {
                    listOf(CalendarLogic.weekOf(weekAt(page)))
                }
                // 这一页所有日期的待办数/完成数，一次算完，格子只查 map
                val pageMarks = remember(prepared, doneIds, page, expanded) {
                    rows.flatten().filterNotNull().associateWith { d ->
                        val list = CalendarLogic.todosOnPrepared(prepared, d)
                        CalendarLogic.DayMark(list.size, list.count { it.id in doneIds })
                    }
                }
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                    rows.forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth().height(rowH)) {
                            week.forEach { date ->
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (date != null) {
                                        DayCell(
                                            date = date,
                                            isSelected = date == selected,
                                            isToday = date == LocalDate.now(),
                                            mark = pageMarks[date] ?: CalendarLogic.DayMark(0, 0),
                                            hasRecord = date in recordedDays,
                                            onClick = { selected = date },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 当天待办
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "今天".takeIf { selected == LocalDate.now() }
                    ?: "${selected.monthValue} 月 ${selected.dayOfMonth} 日",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    dayTodos.isEmpty() -> "没有安排"
                    else -> "${dayTodos.count { !doneOf(it) }}/${dayTodos.size} 待完成"
                },
                fontSize = 12.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.weight(1f))
            TextButton(text = "添加", onClick = { showAdd = true })
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (dayTodos.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 36.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "这天没有待办",
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
            items(dayTodos, key = { it.id }) { todo ->
                DayTodoRow(
                    todo = todo,
                    done = doneOf(todo),
                    onClick = {
                        when {
                            todo.timerMode == TimerMode.NONE -> checkIn = todo
                            else -> {
                                StartTodo.start(todo, fromSet = false)
                                onStartFocus()
                            }
                        }
                    },
                )
            }
        }
    }

    if (showAdd) {
        AddTodoDialog(
            onDismiss = { showAdd = false },
            onCreate = { todo ->
                val id = TodoStore.insertTodo(todo)
                if (id <= 0) {
                    android.widget.Toast.makeText(context, "保存失败，请重试", android.widget.Toast.LENGTH_LONG).show()
                } else {
                    TodoStore.todos().firstOrNull { it.id == id }
                        ?.let { com.yike.focus.data.Reminders.schedule(context, it) }
                    showAdd = false
                    refreshKey++
                }
            },
        )
    }

    // 不计时的待办：点一下就是打卡，不进计时页
    checkIn?.let { todo ->
        OverlayDialog(
            show = true,
            title = "打卡",
            summary = "「${todo.title}」是不计时的待办，确认即算完成一次。",
            onDismissRequest = { checkIn = null },
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(text = "取消", onClick = { checkIn = null }, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                TextButton(
                    text = "确定",
                    onClick = {
                        val now = System.currentTimeMillis()
                        TodoStore.insertSession(
                            FocusSession(
                                todoId = todo.id,
                                title = todo.title,
                                startTs = now,
                                endTs = now,
                                seconds = 0,
                                kind = "focus",
                                abandoned = false,
                            )
                        )
                        Repeat.markDone(todo)
                        checkIn = null
                        refreshKey++
                    },
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun WeekdayHeader() {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp)) {
        WEEKDAY_LABELS.forEach { label ->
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
private fun DayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    mark: CalendarLogic.DayMark,
    hasRecord: Boolean,
    onClick: () -> Unit,
) {
    val allDone = mark.total > 0 && mark.done == mark.total
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (isSelected) colorScheme.primary else Color.Transparent)
            .then(
                if (isToday && !isSelected) Modifier.border(1.dp, colorScheme.primary, CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${date.dayOfMonth}",
                fontSize = 14.sp,
                color = when {
                    isSelected -> colorScheme.onPrimary
                    date.dayOfWeek.value >= 6 -> colorScheme.onSurface.copy(alpha = 0.55f)
                    else -> colorScheme.onSurface
                },
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                // 有待办就显示小点（最多 3 个）；全部完成则变淡
                if (mark.total > 0) {
                    val dots = mark.total.coerceAtMost(3)
                    repeat(dots) { i ->
                        val done = i < mark.done
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> colorScheme.onPrimary.copy(alpha = if (done) 0.4f else 0.95f)
                                        allDone -> colorScheme.primary.copy(alpha = 0.35f)
                                        else -> colorScheme.primary
                                    }
                                ),
                        )
                    }
                } else if (hasRecord) {
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) colorScheme.onPrimary.copy(alpha = 0.5f)
                                else colorScheme.primary.copy(alpha = 0.5f)
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayTodoRow(todo: Todo, done: Boolean, onClick: () -> Unit) {
    val titleColor = if (done) colorScheme.onSurface.copy(alpha = 0.45f) else colorScheme.onSurface
    Card(modifier = Modifier.fillMaxWidth(), onClick = onClick, showIndication = true) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    todo.title,
                    fontSize = 15.sp,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.drawWithContent {
                        drawContent()
                        if (done) {
                            drawLine(
                                color = titleColor,
                                start = androidx.compose.ui.geometry.Offset(0f, size.height * 0.55f),
                                end = androidx.compose.ui.geometry.Offset(size.width, size.height * 0.55f),
                                strokeWidth = 1.4.dp.toPx(),
                            )
                        }
                    },
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    when (todo.kind) {
                        TodoKind.GOAL -> "定目标 · 共 %.0f 小时".format(todo.targetHours)
                        TodoKind.HABIT -> "养习惯 · 每天 ${todo.dailyMin} 分钟"
                        else -> when (todo.timerMode) {
                            TimerMode.COUNTUP -> "正向计时"
                            TimerMode.NONE -> "不计时 · 点一下打卡"
                            else -> "${todo.durationMin} 分钟 · ${todo.totalRounds} 轮"
                        }
                    },
                    fontSize = 12.sp,
                    color = if (done) colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f)
                    else colorScheme.onSurfaceVariantSummary,
                )
            }
            Icon(
                if (done) Icons.Rounded.Check else Icons.Rounded.PlayArrow,
                contentDescription = if (done) "已完成" else "开始",
                tint = if (done) colorScheme.onSurfaceVariantSummary.copy(alpha = 0.4f) else colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
