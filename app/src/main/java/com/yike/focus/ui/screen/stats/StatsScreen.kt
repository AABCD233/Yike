package com.yike.focus.ui.screen.stats

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.TodoStore
import com.yike.focus.ui.navigation3.Navigator
import com.yike.focus.ui.navigation3.Route
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import java.time.LocalDate

@Composable
fun StatsScreen(navController: Navigator, bottomPadding: Dp) {
    var range by remember { mutableIntStateOf(0) }
    var dayOffset by remember { mutableIntStateOf(0) }

    val date = LocalDate.now().minusDays(dayOffset.toLong())
    val (from, to) = when (range) {
        0 -> TodoStore.dayStartMillis(date) to TodoStore.dayEndMillis(date)
        1 -> TodoStore.dayStartMillis(date.minusDays(6)) to TodoStore.dayEndMillis(date)
        else -> TodoStore.dayStartMillis(date.withDayOfMonth(1)) to TodoStore.dayEndMillis(date)
    }

    // 统计查询全部放 IO 线程。以前是在 remember 里同步查库，
    // 切本周/本月或翻日期时会卡一下（十几次 SQLite 查询都在主线程）。
    val bundle by produceState<StatsBundle?>(null, range, dayOffset) {
        value = withContext(Dispatchers.IO) {
            StatsBundle(
                data = StatsData(
                    all = TodoStore.summary(0L, Long.MAX_VALUE / 2),
                    daily = TodoStore.summary(from, to),
                    lock = TodoStore.summary(from, to, kind = "lock"),
                    byTitle = TodoStore.secondsByTitle(from, to),
                    hourly = TodoStore.hourlyMinutes(from, to),
                    last7 = TodoStore.dailySeconds(7),
                    activeDays = TodoStore.activeDays(),
                    monthly = TodoStore.monthlySeconds(6),
                ),
                week = TodoStore.thisWeekStat(),
                lastWeek = TodoStore.lastWeekStat(),
                month = TodoStore.thisMonthStat(),
                lastMonth = TodoStore.lastMonthStat(),
                bestHour = TodoStore.bestHour(30),
                streak = TodoStore.streak(),
                bySet = TodoStore.secondsBySet(30),
                yearDays = TodoStore.dailySeconds(364),
            )
        }
    }
    val data = bundle?.data ?: EMPTY_STATS
    val all = data.all
    val daily = data.daily
    val lockSummary = data.lock
    val byTitle = data.byTitle
    val totalSeconds = byTitle.sumOf { it.second }
    val hourly = data.hourly
    val last7 = data.last7
    val activeDays = data.activeDays
    val monthly = data.monthly

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg()),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("统计数据", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { com.yike.focus.data.ShareEvent.show.value = true }) {
                    Icon(
                        androidx.compose.material.icons.Icons.Rounded.Share,
                        contentDescription = "分享打卡卡片",
                        tint = colorScheme.onBackground,
                    )
                }
            }
        }

        // 本周 / 本月回顾：和上一周期对比 + 最专注时段 + 连续天数
        item {
            val week = bundle?.week ?: TodoStore.PeriodStat(0, 0)
            val lastWeek = bundle?.lastWeek ?: TodoStore.PeriodStat(0, 0)
            val month = bundle?.month ?: TodoStore.PeriodStat(0, 0)
            val lastMonth = bundle?.lastMonth ?: TodoStore.PeriodStat(0, 0)
            val bestHour = bundle?.bestHour
            val streak = bundle?.streak ?: 0
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("回顾", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                    Spacer(Modifier.height(10.dp))
                    PeriodRow("本周", week.seconds, week.count, lastWeek.seconds, "上周")
                    Spacer(Modifier.height(8.dp))
                    PeriodRow("本月", month.seconds, month.count, lastMonth.seconds, "上月")
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Metric("连续专注", streak.toString(), "天")
                        Metric(
                            "最专注时段",
                            bestHour?.let { "%02d-%02d".format(it, (it + 1) % 24) } ?: "--",
                            if (bestHour != null) "点" else "",
                        )
                        Metric("本周次数", week.count.toString(), "次")
                    }
                }
            }
        }

        // 按清单统计（最近 30 天）
        item {
            val bySet = bundle?.bySet ?: emptyList()
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("按清单（最近 30 天）", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                    Spacer(Modifier.height(10.dp))
                    if (bySet.isEmpty()) {
                        Text("这段时间还没有专注记录", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                    } else {
                        val maxSec = bySet.maxOf { it.second }.coerceAtLeast(1)
                        bySet.take(6).forEach { (name, sec, cnt) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    name,
                                    fontSize = 12.sp,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.width(88.dp),
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(10.dp)
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(5.dp))
                                        .background(colorScheme.surfaceContainerHighest),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth((sec.toFloat() / maxSec).coerceIn(0.03f, 1f))
                                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(5.dp))
                                            .background(colorScheme.primary),
                                    )
                                }
                                Text(
                                    "${sec / 60} 分 · ${cnt} 次",
                                    fontSize = 10.sp,
                                    color = colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("累计专注", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Metric("次数", all.count.toString(), "")
                        Metric("时长", (all.seconds / 3600).toString(), "小时")
                        Metric(
                            "日均",
                            if (activeDays > 0) (all.seconds / 60 / activeDays).toString() else "0",
                            if (activeDays > 0) "分钟" else "",
                        )
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("当日专注", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { dayOffset++ }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "前一天", tint = colorScheme.onSurfaceVariantSummary)
                        }
                        Text(date.toString(), fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                        IconButton(onClick = { if (dayOffset > 0) dayOffset-- }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "后一天", tint = colorScheme.onSurfaceVariantSummary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Metric("次数", daily.count.toString(), "")
                        Metric("时长", (daily.seconds / 60).toString(), "分钟")
                        Metric("放弃", daily.abandoned.toString(), "次")
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("专注时长分布", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("日", "周", "月").forEachIndexed { index, label ->
                            TabPill(label, range == index) { range = index }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (totalSeconds == 0) {
                        Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            Text("这段时间还没有专注记录", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            PieChart(
                                slices = byTitle.map { it.second.toFloat() },
                                modifier = Modifier.size(140.dp),
                            )
                            Spacer(Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                byTitle.take(6).forEachIndexed { i, (title, sec) ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier.size(8.dp).clip(CircleShape)
                                                .background(chartColor(i)),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            title,
                                            fontSize = 12.sp,
                                            color = colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                        )
                                        Text(
                                            "${(sec * 100 / totalSeconds)}%",
                                            fontSize = 12.sp,
                                            color = colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "总计 ${totalSeconds / 3600} 小时 ${totalSeconds % 3600 / 60} 分钟",
                                fontSize = 13.sp,
                                color = colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            top.yukonga.miuix.kmp.basic.TextButton(
                                text = "查看专注记录",
                                onClick = { navController.push(Route.History) },
                            )
                        }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("专注时段分布", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                    Spacer(Modifier.height(10.dp))
                    val maxVal = hourly.maxOrNull()?.coerceAtLeast(1) ?: 1
                    Row(
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        hourly.forEach { minutes ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((72 * minutes / maxVal).coerceAtLeast(if (minutes > 0) 3 else 0).dp)
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                                    .background(if (minutes > 0) colorScheme.primary else Color.Transparent),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("0", "6", "12", "18", "23").forEach {
                            Text(it, fontSize = 10.sp, color = colorScheme.onSurfaceVariantSummary)
                        }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("月度趋势", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                    Spacer(Modifier.height(10.dp))
                    val maxMonth = monthly.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                    Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                        val n = monthly.size
                        if (n < 2) return@Canvas
                        val stepX = size.width / (n - 1)
                        val points = monthly.mapIndexed { i, (_, sec) ->
                            Offset(i * stepX, size.height - (size.height * sec / maxMonth) * 0.9f - 6f)
                        }
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
                        }
                        drawPath(
                            path,
                            color = Color(0xFF4D8DB0),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f * density),
                        )
                        points.forEach { p ->
                            drawCircle(Color(0xFF4D8DB0), radius = 3.5f * density, center = p)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        monthly.forEach { (label, sec) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(shortDuration(sec), fontSize = 9.sp, color = colorScheme.onSurfaceVariantSummary)
                                Text(label.substring(5).trimStart('0') + "月", fontSize = 9.sp, color = colorScheme.onSurfaceVariantSummary)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("年度热力图", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                    Spacer(Modifier.height(10.dp))
                    val yearDays = bundle?.yearDays ?: emptyList()
                    val startOffset = remember(yearDays) {
                        // 从第一天的星期几开始，让每一列是同一周
                        val first = yearDays.firstOrNull()?.first ?: java.time.LocalDate.now()
                        first.dayOfWeek.value - 1
                    }
                    val maxDay = remember(yearDays) { yearDays.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1 }
                    val cols = ((yearDays.size + startOffset) + 6) / 7
                    val heatColor = colorScheme.primary
                    Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                        val gap = 2.dp.toPx()
                        val cell = minOf(
                            (size.width - gap * (cols - 1)) / cols,
                            (size.height - gap * 6) / 7,
                        )
                        yearDays.forEachIndexed { i, (_, sec) ->
                            val idx = i + startOffset
                            val col = idx / 7
                            val row = idx % 7
                            val alpha = if (sec <= 0) 0.12f else (0.25f + 0.75f * (sec.toFloat() / maxDay)).coerceIn(0.25f, 1f)
                            drawRoundRect(
                                color = heatColor.copy(alpha = alpha),
                                topLeft = Offset(col * (cell + gap), row * (cell + gap)),
                                size = androidx.compose.ui.geometry.Size(cell, cell),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * 0.25f),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("少", fontSize = 10.sp, color = colorScheme.onSurfaceVariantSummary)
                        listOf(0.1f, 0.35f, 0.55f, 0.8f, 1f).forEach { a ->
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colorScheme.primary.copy(alpha = a)),
                            )
                        }
                        Text("多", fontSize = 10.sp, color = colorScheme.onSurfaceVariantSummary)
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("最近七天", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                    Spacer(Modifier.height(10.dp))
                    val maxVal = last7.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                    Row(
                        modifier = Modifier.fillMaxWidth().height(96.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        last7.forEach { (day, sec) ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                Text("${sec / 60}", fontSize = 10.sp, color = colorScheme.onSurfaceVariantSummary)
                                Spacer(Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((60 * sec / maxVal).coerceAtLeast(if (sec > 0) 3 else 0).dp)
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                                        .background(colorScheme.primaryContainer),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text("${day.dayOfMonth}", fontSize = 10.sp, color = colorScheme.onSurfaceVariantSummary)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("锁机", fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Metric("次数", lockSummary.count.toString(), "")
                        Metric("时长", (lockSummary.seconds / 60).toString(), "分钟")
                        Metric("提前结束", lockSummary.abandoned.toString(), "次")
                    }
                }
            }
        }

        item {
            Card(onClick = { navController.push(Route.History) }, showIndication = true) {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text("查看专注记录", fontSize = 14.sp, color = colorScheme.primary)
                }
            }
        }
    }
}

private data class StatsBundle(
    val data: StatsData,
    val week: TodoStore.PeriodStat,
    val lastWeek: TodoStore.PeriodStat,
    val month: TodoStore.PeriodStat,
    val lastMonth: TodoStore.PeriodStat,
    val bestHour: Int?,
    val streak: Int,
    val bySet: List<Triple<String, Int, Int>>,
    val yearDays: List<Pair<LocalDate, Int>>,
)

private val EMPTY_STATS = StatsData(
    activeDays = 0,
    monthly = emptyList(),
    all = TodoStore.Summary(0, 0, 0),
    daily = TodoStore.Summary(0, 0, 0),
    lock = TodoStore.Summary(0, 0, 0),
    byTitle = emptyList(),
    hourly = IntArray(24),
    last7 = emptyList(),
)

private data class StatsData(
    val activeDays: Int,
    val monthly: List<Pair<String, Int>>,
    val all: TodoStore.Summary,
    val daily: TodoStore.Summary,
    val lock: TodoStore.Summary,
    val byTitle: List<Pair<String, Int>>,
    val hourly: IntArray,
    val last7: List<Pair<LocalDate, Int>>,
)

@Composable
private fun Metric(label: String, value: String, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Medium, color = colorScheme.onSurface)
            if (unit.isNotEmpty()) {
                Text(unit, fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
    }
}

@Composable
private fun TabPill(text: String, selected: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        showIndication = true,
    ) {
        Text(
            text,
            fontSize = 13.sp,
            color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
    }
}

private fun chartColor(index: Int): Color {
    val cs = listOf(
        Color(0xFFF0697F), Color(0xFF7FD3D8), Color(0xFFF3B45A), Color(0xFF4B9CFF),
        Color(0xFFB79CFF), Color(0xFF23BFA3), Color(0xFFFF7B6B),
    )
    return cs[((index % cs.size) + cs.size) % cs.size]
}

@Composable
private fun PieChart(slices: List<Float>, modifier: Modifier = Modifier) {
    val total = slices.sum().coerceAtLeast(1f)
    Canvas(modifier = modifier) {
        var start = -90f
        val pad = 4.dp.toPx()
        val sizeArc = Size(size.width - pad * 2, size.height - pad * 2)
        slices.forEachIndexed { index, value ->
            val sweep = 360f * (value / total)
            drawArc(
                color = chartColor(index),
                startAngle = start,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = Offset(pad, pad),
                size = sizeArc,
            )
            start += sweep
        }
    }
}


@Composable
private fun PeriodRow(label: String, seconds: Int, count: Int, prevSeconds: Int, prevLabel: String) {
    val diff = seconds - prevSeconds
    val pct = if (prevSeconds > 0) (diff * 100f / prevSeconds).toInt() else if (seconds > 0) 100 else 0
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 13.sp, color = colorScheme.onSurface, modifier = Modifier.width(44.dp))
        Text(
            "${shortDuration(seconds)} · ${count} 次",
            fontSize = 13.sp,
            color = colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            buildString {
                append(if (diff >= 0) "+" else "")
                append(pct).append("%")
                append(" vs ").append(prevLabel)
            },
            fontSize = 11.sp,
            color = if (diff >= 0) colorScheme.primary else Color(0xFFC8432B),
        )
    }
}


/** 秒 → 「3 小时 33 分」这类人能直接读的写法 */
private fun shortDuration(seconds: Int): String {
    if (seconds <= 0) return "0"
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    return when {
        h > 0 && m > 0 -> "${h}小时${m}分"
        h > 0 -> "${h}小时"
        else -> "${m}分"
    }
}
