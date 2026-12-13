package com.yike.focus.ui.screen.todo

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import com.yike.focus.ui.component.CardScrim
import com.yike.focus.ui.component.CardScrimLight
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
internal fun TodoCard(
    todo: Todo,
    running: Boolean,
    onStart: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    refreshKey: Int = 0,
) {
    val today = java.time.LocalDate.now().toString()
    val count = remember(todo.id, todo.title, today, refreshKey) { TodoStore.todayCount(todo.id) }
    val todaySec = remember(todo.id, todo.title, today, refreshKey) { TodoStore.todaySeconds(todo.id) }
    val roundsDone = remember(todo.id, refreshKey, today) { com.yike.focus.data.PomodoroSettings.runRounds(todo.id) }
    val finished = if (todo.timerMode == TimerMode.NONE) {
        count >= 1
    } else {
        todo.totalRounds > 0 && count >= todo.totalRounds
    }
    val bitmap = rememberBitmap(todo.bgPath)
    val brightness = rememberBrightness(todo.bgPath)
    val scrimOn = com.yike.focus.data.ScrimPrefs.todoCard
    // 关掉遮罩时按背景明暗自动选黑字/白字，别让白字糊在亮图上看不见
    val onImageText = if (scrimOn) Color.White else com.yike.focus.ui.component.textColorFor(brightness)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val w = coords.size.width.toFloat()
                val h = coords.size.height.toFloat()
                if (w > 0 && h > 0) com.yike.focus.data.CardRatio.remember(todo.id, w / h)
            }
            .combinedClickable(onClick = onStart, onLongClick = { onLongPress?.invoke() }),
        showIndication = true,
        pressFeedbackType = top.yukonga.miuix.kmp.utils.PressFeedbackType.Tilt,
    ) {
        Box {
            bitmap?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                // 自定义背景图上压一层遮罩，可在显示设置里关掉
                if (com.yike.focus.data.ScrimPrefs.version.intValue >= 0) {
                    if (scrimOn) CardScrim(com.yike.focus.data.ScrimPrefs.strength)
                    else CardScrimLight()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val titleColor = if (bitmap != null) onImageText else colorScheme.onSurface
                    Text(
                        todo.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor,
                        maxLines = 2,
                        modifier = Modifier.drawWithContent {
                            drawContent()
                            if (finished) {
                                // 用自绘线代替 textDecoration：默认的太细，看不清
                                drawLine(
                                    color = titleColor,
                                    start = androidx.compose.ui.geometry.Offset(0f, size.height * 0.55f),
                                    end = androidx.compose.ui.geometry.Offset(size.width, size.height * 0.55f),
                                    strokeWidth = 1.6.dp.toPx(),
                                )
                            }
                        },
                    )
                    Spacer(Modifier.height(4.dp))
                    val repeatHint = when {
                        todo.kind == TodoKind.HABIT && habitDone(todo, todaySec, count) -> " · 今日已完成"
                        todo.repeatType != com.yike.focus.data.RepeatType.NONE &&
                            !com.yike.focus.data.Repeat.scheduledToday(todo) -> " · 今天不用做"
                        else -> ""
                    }
                    val totalSec = remember(todo.id, refreshKey) { TodoStore.totalSecondsFor(todo.id) }
                    Text(
                        when {
                            todo.kind == TodoKind.GOAL ->
                                subtitleOf(todo, todaySec, totalSec, count)
                            todo.kind == TodoKind.HABIT ->
                                subtitleOf(todo, todaySec, totalSec, count) + repeatHint
                            todo.timerMode == TimerMode.COUNTDOWN && todo.totalRounds > 0 ->
                                "已完成 $roundsDone/${todo.totalRounds} 轮$repeatHint"
                            else -> subtitleOf(todo, todaySec, totalSec, count) + repeatHint
                        },
                        fontSize = 13.sp,
                        color = if (bitmap != null) onImageText.copy(alpha = 0.85f)
                        else colorScheme.onSurfaceVariantSummary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    // 「开始」做成看得见的按钮，别只是文字
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                            .background(
                                if (bitmap != null) onImageText.copy(alpha = 0.18f) else colorScheme.primary
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            if (running) "进行中" else "开始",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (bitmap != null) onImageText else colorScheme.onPrimary,
                        )
                    }
                    val rightInfo = when {
                        todo.kind == TodoKind.NORMAL &&
                            todo.timerMode == TimerMode.COUNTDOWN && todo.totalRounds > 0 ->
                            "共 ${todo.totalRounds} 轮"
                        count > 0 -> "今日 $count 次"
                        else -> null
                    }
                    if (rightInfo != null) Text(
                        rightInfo,
                        fontSize = 12.sp,
                        color = if (bitmap != null) onImageText.copy(alpha = 0.8f)
                        else colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(end = 12.dp, top = 2.dp),
                    )
                }
                if (onMenu != null) {
                    IconButton(onClick = onMenu, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "更多操作",
                            tint = if (bitmap != null) onImageText else colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
    }
}

/** 兜底估算：屏宽减左右边距 ÷ 约 100dp 的卡高 */
internal fun cardRatio(context: android.content.Context): Float {
    val screenW = context.resources.configuration.screenWidthDp.toFloat()
    return ((screenW - 32f) / 100f).coerceIn(1.2f, 40f)
}

@Composable
private fun rememberBrightness(path: String?): Float {
    return remember(path) {
        if (path == null) 0.5f else runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 256) sample *= 2
            BitmapFactory.decodeFile(
                path,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )?.let { bmp ->
                val b = com.yike.focus.ui.component.brightnessOf(bmp)
                bmp.recycle()
                b
            } ?: 0.5f
        }.getOrDefault(0.5f)
    }
}

@Composable
private fun rememberBitmap(path: String?): ImageBitmap? {
    return remember(path) {
        if (path == null) null else runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            // 卡片铺满屏宽，至少保留 2560 宽再缩，避免显示时被放大发糊
            while (bounds.outWidth / sample > 2560) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
        }.getOrNull()
    }
}

/** 习惯今天是否已经做够目标（不计时算打卡一次，倒计时算时长） */
/** 兼容旧调用点：逻辑已收口到 TodoListLogic，避免两处实现漂移 */
internal fun habitDone(todo: Todo, todaySeconds: Int, todayCount: Int): Boolean =
    com.yike.focus.data.TodoListLogic.isHabitDone(todo, todaySeconds, todayCount)

internal fun subtitleOf(
    todo: Todo,
    todaySeconds: Int,
    totalSeconds: Int = 0,
    todayCount: Int = 0,
): String = when (todo.kind) {
    TodoKind.GOAL -> {
        val hours = totalSeconds / 3600f
        val deadline = todo.endDate?.substringAfter('-')?.replace("-", "/") ?: ""
        "定目标 · %.1f/%.1f 小时%s".format(
            hours, todo.targetHours, if (deadline.isNotEmpty()) " · 截止 $deadline" else "",
        )
    }
    TodoKind.HABIT -> {
        val freq = if (todo.habitPerWeek == 0) "每天" else "每周 ${todo.habitPerWeek} 次"
        if (todo.timerMode == TimerMode.NONE) {
            "养习惯 · $freq · 今日${if (todayCount > 0) "已打卡" else "未打卡"}"
        } else {
            val min = todaySeconds / 60
            "养习惯 · $freq · 今日 $min/${todo.dailyMin} 分钟"
        }
    }
    TodoKind.NORMAL -> when (todo.timerMode) {
        TimerMode.COUNTDOWN -> "${todo.durationMin} 分钟"
        TimerMode.COUNTUP -> "正向计时"
        TimerMode.NONE -> "不计时"
    }
}
