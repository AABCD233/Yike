package com.yike.focus.ui.screen.focus

import androidx.activity.compose.BackHandler
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.BoostSettings
import com.yike.focus.data.FocusLook
import com.yike.focus.data.FocusTimer
import com.yike.focus.data.MusicPlaylist
import com.yike.focus.data.MusicPlayer
import com.yike.focus.data.PomodoroSettings
import com.yike.focus.data.TodoStore
import com.yike.focus.data.Quotes
import com.yike.focus.ui.component.FilePickerDialog
import com.yike.focus.ui.component.miuix.ConfirmDialog
import com.yike.focus.ui.navigation3.Navigator
import com.yike.focus.ui.util.Notify
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import kotlinx.coroutines.delay

@Composable
fun FocusScreen(navController: Navigator) {
    val state by FocusTimer.state.collectAsState()
    var tick by remember { mutableIntStateOf(0) }
    var finishedTitle by remember { mutableStateOf<String?>(null) }
    var finishedSeconds by remember { mutableIntStateOf(0) }
    var showBackground by remember { mutableStateOf(false) }
    var showWhitelistTip by remember { mutableStateOf(false) }
    var showMusicPicker by remember { mutableStateOf(false) }
    var musicPath by remember { mutableStateOf(FocusLook.musicPath) }
    var aodMode by remember { mutableStateOf(false) }
    var celebrate by remember { mutableStateOf<String?>(null) }
    var aodOffset by remember { mutableStateOf(androidx.compose.ui.unit.IntOffset(0, 0)) }
    var immersive by remember { mutableStateOf(false) }
    var targetX by remember { mutableStateOf(0f) }
    var targetY by remember { mutableStateOf(0f) }
    val screenPx = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    val density = androidx.compose.ui.platform.LocalDensity.current
    val animX by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetX,
        animationSpec = androidx.compose.animation.core.tween(1800),
        label = "aodX",
    )
    val animY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetY,
        animationSpec = androidx.compose.animation.core.tween(1800),
        label = "aodY",
    )
    val activeTodoId = state?.todoId ?: 0L
    var skipConfirm by remember { mutableStateOf(false) }
    var bgPreset by remember(activeTodoId) { mutableStateOf(FocusLook.presetOf(activeTodoId)) }
    var bgImage by remember(activeTodoId) { mutableStateOf(FocusLook.imageOf(activeTodoId)) }
    val bgBitmap = remember(bgImage) {
        bgImage?.let { path -> runCatching {
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = 2 })
        }.getOrNull()?.asImageBitmap() }
    }
    var quote by remember { mutableStateOf(Quotes.cached()) }
    var quoteFrom by remember { mutableStateOf(Quotes.cachedFrom()) }
    val context = LocalContext.current
    val pickBg = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val file = java.io.File(context.filesDir, "focus_bg_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { out -> input.copyTo(out) }
                }
                FocusLook.setImageOf(activeTodoId, file.absolutePath)
                FocusLook.setPresetOf(activeTodoId, 4)
                bgImage = file.absolutePath
                bgPreset = -1
            }
        }
    }

    LaunchedEffect(aodMode) {
        while (true) {
            delay(if (aodMode) 1000 else 250)
            tick++
        }
    }

    LaunchedEffect(Unit) {
        Quotes.fetch()?.let { (text, from) ->
            quote = text
            quoteFrom = from
        }
    }

    val viewForBars = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(aodMode) {
        val activity = viewForBars.context as? android.app.Activity ?: return@LaunchedEffect
        val window = activity.window
        val controller = androidx.core.view.WindowCompat.getInsetsController(window, viewForBars)
    if (aodMode) {
            controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(immersive) {
        val activity = viewForBars.context as? android.app.Activity ?: return@LaunchedEffect
        val controller = androidx.core.view.WindowCompat.getInsetsController(activity.window, viewForBars)
        if (immersive) {
            controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
    }

    // 熄屏时钟：窗口常亮 + 锁屏上也能显示；防烧屏按设置间隔斜向挪动
    LaunchedEffect(aodMode) {
        val activity = viewForBars.context as? android.app.Activity ?: return@LaunchedEffect
        val window = activity.window
        if (aodMode) {
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    android.view.WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
            )
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                runCatching { activity.setShowWhenLocked(true) }
            }
        } else {
            window.clearFlags(
                android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    android.view.WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
            )
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                runCatching { activity.setShowWhenLocked(false) }
            }
        }
    }

    LaunchedEffect(aodMode) {
        if (!aodMode || !com.yike.focus.data.AodSettings.antiBurn) return@LaunchedEffect
        while (aodMode) {
            delay(com.yike.focus.data.AodSettings.shiftMinutes * 60_000L)
            // 留出数字自身占的空间，保证整块数字都不出屏
            val maxX = with(density) { (screenPx.width / 2 - 150.dp.toPx()).coerceAtLeast(0f) }
            val maxY = with(density) { (screenPx.height / 2 - 90.dp.toPx()).coerceAtLeast(0f) }
            targetX = (kotlin.random.Random.nextFloat() * 2f - 1f) * maxX
            targetY = (kotlin.random.Random.nextFloat() * 2f - 1f) * maxY
        }
    }

    val s = state
    val inSet = s?.fromSet == true && activeTodoId != 0L

    if (s == null) {
        if (finishedTitle == null) {
            LaunchedEffect(Unit) { navController.pop() }
        } else {
            val wasRest = finishedTitle == "休息"
            val active = TodoStore.todo(PomodoroSettings.lastTodoId)
            val rounds = active?.rounds ?: PomodoroSettings.roundsBeforeLong
            val isLongBreak = rounds > 0 && PomodoroSettings.roundIndex % rounds == 0
            val breakMin = if (isLongBreak) {
                active?.longBreakMin ?: PomodoroSettings.longBreakMinutes
            } else {
                active?.breakMin ?: PomodoroSettings.breakMinutes
            }

            if (wasRest) {
                ConfirmDialog(
                    show = true,
                    title = "休息结束",
                    summary = "今天已经完成 ${PomodoroSettings.roundIndex} 个番茄，继续吗？",
                    confirmText = "再来一个",
                    dismissText = "结束",
                    onConfirm = {
                        finishedTitle = null
                        val todo = TodoStore.todo(PomodoroSettings.lastTodoId)
                        if (todo != null) com.yike.focus.data.StartTodo.start(todo) else navController.pop()
                    },
                    onDismiss = { navController.pop() },
                )
            } else {
                FinishDialog(
                    title = finishedTitle ?: "",
                    seconds = finishedSeconds,
                    breakMinutes = breakMin,
                    isLongBreak = isLongBreak,
                    onShare = { com.yike.focus.data.ShareEvent.show.value = true },
                    onBreak = {
                        finishedTitle = null
                        FocusTimer.startRest(
                            breakMin,
                            long = isLongBreak,
                            todoId = PomodoroSettings.lastTodoId.takeIf { it != 0L },
                            todoTitle = finishedTitle ?: "休息",
                            fromSet = FocusTimer.state.value?.fromSet ?: false,
                        )
                    },
                    onClose = { navController.pop() },
                )
            }
        }
        return
    }

    val elapsed = remember(tick, s) { FocusTimer.elapsedSeconds(s) }
    val remaining = remember(tick, s) { FocusTimer.remainingSeconds(s) }
    val total = if (s.isCountdown) s.totalSeconds.coerceAtLeast(1) else 0
    val progress = if (s.isCountdown) {
        (1f - remaining.toFloat() / total).coerceIn(0f, 1f)
    } else {
        ((elapsed % 3600).toFloat() / 3600f)
    }
    val isRest = s.kind == "relax" || s.kind == "rest_long"
    val strictMode = !isRest && BoostSettings.strict

    val presetColor = if (bgPreset in FocusLook.backgroundColors.indices) {
        Color(FocusLook.backgroundColors[bgPreset])
    } else Color.Transparent
    val background = when {
        bgBitmap != null -> Color.Black
        presetColor.alpha == 0f -> colorScheme.background
        else -> presetColor
    }
    val onBackground = if (bgBitmap != null) Color.White
    else if (background.luminance() > 0.55f) Color(0xFF1B1F24) else Color.White

    // 不限轮数的待办没有"跑完"这回事，严格模式会让用户彻底退不出去，所以对它不生效
    val unlimitedRounds = remember(activeTodoId) {
        val t = TodoStore.todo(activeTodoId)
        t != null && t.totalRounds <= 0 && t.setId != null
    }
    val backfillDate = s.backfillDate
    val activeKind = remember(activeTodoId) { TodoStore.todo(activeTodoId)?.kind }
    // 定目标/养习惯时长可能很长，严格模式会把人困住，对它们不生效
    val targetKinds = activeKind == com.yike.focus.data.TodoKind.GOAL || activeKind == com.yike.focus.data.TodoKind.HABIT
    val strictLocked = strictMode && !unlimitedRounds && !targetKinds

    // 严格模式：返回手势也不能退出
    BackHandler(enabled = strictLocked && FocusTimer.state.value?.mode == com.yike.focus.data.TimerMode.COUNTDOWN) { }

    if (skipConfirm) {
        val todo = s.todoId?.let { TodoStore.todo(it) }

        fun markDone(t: com.yike.focus.data.Todo?) {
            if (t == null) return
            val used = FocusTimer.elapsedSeconds(s).coerceAtLeast(1)
            val now = if (s.backfillDate != null) {
                runCatching {
                    java.time.LocalDate.parse(s.backfillDate)
                        .atTime(java.time.LocalTime.now())
                        .atZone(java.time.ZoneId.systemDefault())
                        .toInstant().toEpochMilli()
                }.getOrDefault(System.currentTimeMillis())
            } else System.currentTimeMillis()
            TodoStore.insertSession(
                com.yike.focus.data.FocusSession(
                    todoId = t.id,
                    title = t.title,
                    startTs = now - used * 1000L,
                    endTs = now,
                    seconds = used,
                    kind = "focus",
                    abandoned = false,
                    manual = s.backfillDate != null,
                )
            )
            com.yike.focus.data.Repeat.markDone(t)
        }

        fun isDone(t: com.yike.focus.data.Todo): Boolean {
            // 不限轮数 = 永远不会有"完成"，只能手动停止
            if (t.totalRounds <= 0) return false
            return PomodoroSettings.runRounds(t.id) >= t.totalRounds
        }

        fun nextTodo(t: com.yike.focus.data.Todo?): com.yike.focus.data.Todo? {
            if (!s.fromSet) return null
            val setId = t?.setId ?: return null
            val set = TodoStore.todoSets().firstOrNull { it.id == setId } ?: return null
            if (!set.autoNext) return null
            return TodoStore.todos(setId).firstOrNull { it.id != t.id && !isDone(it) }
        }

        fun goNextOrFinish(t: com.yike.focus.data.Todo?, abandonCurrent: Boolean) {
            FocusTimer.stop(abandoned = abandonCurrent)
            val set = t?.setId?.let { id -> TodoStore.todoSets().firstOrNull { it.id == id } }
            val next = nextTodo(t)
            if (next != null) {
                PomodoroSettings.resetRunRounds(next.id)
                com.yike.focus.data.StartTodo.start(next, fromSet = true)
            } else {
                // 连续执行没开、或者整个清单都做完了：回清单页
                val allDone = set != null && TodoStore.todos(set.id).all { isDone(it) }
                if (allDone && set != null) {
                    com.yike.focus.data.RoundEvent.celebrateTitle = set.name
                }
                if (set != null) com.yike.focus.data.RoundEvent.requestPage = 2
                navController.replaceAll(listOf(com.yike.focus.ui.navigation3.Route.Main))
            }
        }

        fun startRestFor(t: com.yike.focus.data.Todo?) {
            val doneThisRun = t?.let { PomodoroSettings.runRounds(it.id) } ?: 0
            val rounds = t?.rounds ?: PomodoroSettings.roundsBeforeLong
            val long = rounds > 0 && doneThisRun > 0 && doneThisRun % rounds == 0
            val minutes = if (long) t?.longBreakMin ?: PomodoroSettings.longBreakMinutes
            else t?.breakMin ?: PomodoroSettings.breakMinutes
            FocusTimer.startRest(minutes, long = long, todoId = s.todoId, todoTitle = s.title, fromSet = s.fromSet)
        }

        if (isRest) {
            // 休息中：跳过这次休息 / 跳过本次全部
            OverlayDialog(
                show = true,
                title = "跳过休息",
                summary = "要跳过这一次，还是结束整个清单？",
                onDismissRequest = { skipConfirm = false },
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    top.yukonga.miuix.kmp.basic.TextButton(
                        text = "跳过当前休息",
                        onClick = {
                            skipConfirm = false
                            FocusTimer.stop(abandoned = true)
                            val t = s.todoId?.let { TodoStore.todo(it) }
                            when {
                                t == null -> navController.pop()
                                isDone(t) -> goNextOrFinish(t, abandonCurrent = true)
                                else -> com.yike.focus.data.StartTodo.start(t, fromSet = s.fromSet)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    top.yukonga.miuix.kmp.basic.TextButton(
                        text = "跳过往后所有计时",
                        onClick = {
                            skipConfirm = false
                            MusicPlayer.stop()
                            MusicPlaylist.release()
                            FocusTimer.stop(abandoned = true)
                            val set = todo?.setId?.let { id -> TodoStore.todoSets().firstOrNull { it.id == id } }
                            if (set != null) {
                                com.yike.focus.data.RoundEvent.celebrateTitle = set.name
                                com.yike.focus.data.RoundEvent.requestPage = 2
                            }
                            navController.replaceAll(listOf(com.yike.focus.ui.navigation3.Route.Main))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            if (targetKinds) {
                com.yike.focus.ui.component.miuix.ConfirmDialog(
                    show = true,
                    title = "结束计时",
                    summary = "会把已专注的时长记入统计，然后退出。",
                    confirmText = "结束并记录",
                    dismissText = "继续",
                    onConfirm = {
                        skipConfirm = false
                        val used = FocusTimer.elapsedSeconds(s).coerceAtLeast(1)
                        val now = System.currentTimeMillis()
                        val endTs = if (backfillDate != null) {
                            runCatching {
                                java.time.LocalDate.parse(backfillDate)
                                    .atTime(java.time.LocalTime.now())
                                    .atZone(java.time.ZoneId.systemDefault())
                                    .toInstant().toEpochMilli()
                            }.getOrDefault(now)
                        } else now
                        TodoStore.insertSession(
                            com.yike.focus.data.FocusSession(
                                todoId = s.todoId,
                                title = s.title,
                                startTs = endTs - used * 1000L,
                                endTs = endTs,
                                seconds = used,
                                kind = "focus",
                                abandoned = false,
                            )
                        )
                        MusicPlayer.stop()
                        MusicPlaylist.release()
                        FocusTimer.stop(abandoned = false)
                        navController.pop()
                    },
                    onDismiss = { skipConfirm = false },
                )
            } else com.yike.focus.ui.component.miuix.ConfirmDialog(
                show = true,
                title = if (s.isCountdown) "提前完成这一轮" else "结束这段计时",
                summary = if (s.isCountdown) "记为完成，然后进入休息。" else "记为完成并退出，正计时没有休息。",
                confirmText = if (s.isCountdown) "提前完成" else "结束",
                dismissText = "继续专注",
                onConfirm = {
                    skipConfirm = false
                    MusicPlayer.stop()
                    MusicPlaylist.release()
                    markDone(todo)
                    todo?.let { PomodoroSettings.addRunRound(it.id) }
                    FocusTimer.stop(abandoned = true)
                    if (!s.isCountdown) {
                        // 正计时没有休息：完成就直接退出/进入下一个
                        if (todo != null && isDone(todo)) {
                            goNextOrFinish(todo, abandonCurrent = true)
                        } else {
                            navController.pop()
                        }
                    } else if (todo != null && isDone(todo)) {
                        goNextOrFinish(todo, abandonCurrent = true)
                    } else {
                        startRestFor(todo)
                    }
                },
                onDismiss = { skipConfirm = false },
            )
        }
    }

    val countUpTarget = remember(s.todoId, s.isCountdown) {
        TodoStore.todo(s.todoId ?: -1L)?.let { t ->
            if (t.timerMode == com.yike.focus.data.TimerMode.COUNTUP && t.kind == com.yike.focus.data.TodoKind.HABIT) {
                t.dailyMin * 60
            } else 0
        } ?: 0
    }
    LaunchedEffect(elapsed, s.isPaused, countUpTarget) {
        if (!s.isCountdown && !isRest && countUpTarget > 0 && elapsed >= countUpTarget && !s.isPaused) {
            val done = FocusTimer.stop(abandoned = false)
            com.yike.focus.data.SoundFx.done(context)
            MusicPlayer.stop()
            MusicPlaylist.release()
            Notify.focusDone(context, s.title, done?.seconds ?: countUpTarget)
            TodoStore.todo(s.todoId ?: -1L)?.let { t ->
                PomodoroSettings.addRunRound(t.id)
                com.yike.focus.data.Repeat.markDone(t)
            }
            navController.pop()
        }
    }

    LaunchedEffect(s.isCountdown, remaining, s.isPaused) {
        if (s.isCountdown && remaining == 0 && !s.isPaused) {
            val done = FocusTimer.stop(abandoned = false)
            if (!isRest) com.yike.focus.data.SoundFx.done(context)
            MusicPlayer.stop()
            MusicPlaylist.release()
            if (!isRest) {
                Notify.focusDone(context, s.title, done?.seconds ?: s.totalSeconds)
                PomodoroSettings.roundIndex = PomodoroSettings.roundIndex + 1
                TodoStore.todo(PomodoroSettings.lastTodoId)?.let { t ->
                    PomodoroSettings.addRunRound(t.id)
                    if (t.kind == com.yike.focus.data.TodoKind.HABIT) {
                        com.yike.focus.data.Repeat.markDone(t)
                    }
                }
                finishedTitle = s.title
                finishedSeconds = done?.seconds ?: (s.totalSeconds - 1)
                val activeTodo = TodoStore.todo(PomodoroSettings.lastTodoId)
                val doneCount = if (activeTodo != null) TodoStore.todayCount(activeTodo.id) else 0
                val justFinished = activeTodo != null && activeTodo.totalRounds > 0 &&
                    PomodoroSettings.runRounds(activeTodo.id) >= activeTodo.totalRounds
                if (justFinished) {
                    // 这条待办轮数跑满：如果清单开了连续执行，直接接下一个子待办
                    val set = activeTodo?.setId?.let { id ->
                        TodoStore.todoSets().firstOrNull { it.id == id }
                    }
                    val next = if (s.fromSet && set?.autoNext == true) {
                        TodoStore.todos(set.id).firstOrNull { t ->
                            t.id != activeTodo?.id && (t.totalRounds <= 0 ||
                                PomodoroSettings.runRounds(t.id) < t.totalRounds)
                        }
                    } else null
                    if (next != null) {
                        PomodoroSettings.resetRunRounds(next.id)
                        com.yike.focus.data.StartTodo.start(next, fromSet = true)
                    } else {
                        val allDone = set != null && TodoStore.todos(set.id).all { t ->
                            t.totalRounds > 0 && PomodoroSettings.runRounds(t.id) >= t.totalRounds
                        }
                        if (allDone && set != null) {
                            com.yike.focus.data.RoundEvent.celebrateTitle = set.name
                            com.yike.focus.data.RoundEvent.requestPage = 2
                        } else {
                            com.yike.focus.data.RoundEvent.celebrateTitle = activeTodo?.title
                            com.yike.focus.data.RoundEvent.requestPage = 2
                        }
                        navController.replaceAll(listOf(com.yike.focus.ui.navigation3.Route.Main))
                    }
                } else if (PomodoroSettings.autoBreak) {
                    // 开了自动休息：直接进休息倒计时
                    val rounds = activeTodo?.rounds ?: PomodoroSettings.roundsBeforeLong
                    val doneThisRun = activeTodo?.let { PomodoroSettings.runRounds(it.id) } ?: 0
                    val long = rounds > 0 && doneThisRun > 0 && doneThisRun % rounds == 0
                    val breakMin = if (long) {
                        activeTodo?.longBreakMin ?: PomodoroSettings.longBreakMinutes
                    } else {
                        activeTodo?.breakMin ?: PomodoroSettings.breakMinutes
                    }
                    finishedTitle = null
                    FocusTimer.startRest(breakMin, long = long, todoId = s.todoId, todoTitle = s.title, fromSet = s.fromSet)
                }
            } else {
                // 休息结束：开了「自动开始下一个」就直接接着上一个任务
                val lastTodo = TodoStore.todo(PomodoroSettings.lastTodoId)
                if (PomodoroSettings.autoNext && lastTodo != null) {
                    com.yike.focus.data.StartTodo.start(lastTodo)
                } else {
                    finishedTitle = "休息"
                    finishedSeconds = done?.seconds ?: (s.totalSeconds - 1)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background),
    ) {
        bgBitmap?.let { bmp ->
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier.matchParentSize().background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.20f), Color.Black.copy(alpha = 0.55f))
                    )
                ),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                    Text(
                        "“",
                        color = onBackground.copy(alpha = 0.5f),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        quote,
                        color = onBackground.copy(alpha = 0.9f),
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = {
                                val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                                cm?.setPrimaryClip(
                                    android.content.ClipData.newPlainText("quote", quote)
                                )
                                android.widget.Toast.makeText(
                                    context, "已复制格言", android.widget.Toast.LENGTH_SHORT
                                ).show()
                            },
                        ),
                    )
                    quoteFrom?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            "—— $it",
                            color = onBackground.copy(alpha = 0.55f),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                Text(
                    java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),
                    color = onBackground.copy(alpha = 0.45f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 14.dp, end = 4.dp),
                )
                IconButton(onClick = { showBackground = true }) {
                    Icon(Icons.Rounded.Palette, contentDescription = "背景", tint = onBackground.copy(alpha = 0.9f))
                }
                IconButton(onClick = { navController.push(com.yike.focus.ui.navigation3.Route.Music) }) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = "背景音乐", tint = onBackground.copy(alpha = 0.9f))
                }
                IconButton(onClick = { immersive = !immersive }) {
                    Icon(
                        imageVector = if (immersive) ExitFullscreenIcon else EnterFullscreenIcon,
                        contentDescription = if (immersive) "退出全屏" else "全屏",
                        tint = if (immersive) colorScheme.primary else onBackground.copy(alpha = 0.9f),
                    )
                }
                IconButton(onClick = { navController.push(com.yike.focus.ui.navigation3.Route.WhitelistOpen) }) {
                    Icon(Icons.Rounded.Apps, contentDescription = "白名单", tint = onBackground.copy(alpha = 0.9f))
                }
            }

            Spacer(Modifier.weight(1f))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(240.dp)) {
                        val stroke = 6.dp.toPx()
                        val inset = stroke / 2
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        val trackColor = onBackground.copy(alpha = 0.22f)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = onBackground,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        formatClock(if (s.isCountdown) remaining else elapsed),
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Medium,
                        color = onBackground,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { aodMode = true }
                            .padding(8.dp),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(s.title, color = onBackground, fontSize = 17.sp)
                val setInfo = remember(activeTodoId) {
                    TodoStore.todo(activeTodoId)?.setId?.let { id ->
                        TodoStore.todoSets().firstOrNull { it.id == id }
                    }
                }
                if (setInfo != null && s.fromSet) {
                    Text(
                        "清单「${setInfo.name}」" + if (setInfo.autoNext) " · 连续执行" else "",
                        color = onBackground.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        s.isPaused -> "已暂停"
                        s.kind == "rest_long" -> "长休息"
                        isRest -> "短休息"
                        backfillDate != null -> "补录 · 记到 $backfillDate"
                        else -> {
                            val t = TodoStore.todo(activeTodoId)
                            when {
                                t == null -> "专注中"
                                t.kind == com.yike.focus.data.TodoKind.GOAL -> {
                                    val doneH = TodoStore.totalSecondsFor(t.id) / 3600f
                                    "目标 · 已累计 %.1f/%.1f 小时".format(doneH, t.targetHours)
                                }
                                t.kind == com.yike.focus.data.TodoKind.HABIT ->
                                    "今日目标 ${t.dailyMin} 分钟"
                                t.timerMode == com.yike.focus.data.TimerMode.COUNTDOWN && t.totalRounds > 0 -> {
                                    val done = PomodoroSettings.runRounds(t.id)
                                    "第 ${(done + 1).coerceAtMost(t.totalRounds)}/${t.totalRounds} 个番茄"
                                }
                                else -> "今日第 ${TodoStore.todayCount(t.id) + 1} 个番茄"
                            }
                        }
                    },
                    color = onBackground.copy(alpha = 0.65f),
                    fontSize = 13.sp,
                )
            }
            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (targetKinds && !isRest) {
                    // 定目标/养习惯：只保留暂停和「结束并记录」，时长可能很长，不能把人困住
                    TextAction(if (s.isPaused) "继续" else "暂停", onBackground, primary = true) {
                        if (s.isPaused) FocusTimer.resume() else FocusTimer.pause()
                    }
                    Spacer(Modifier.width(10.dp))
                    TextAction("结束并记录", onBackground) { skipConfirm = true }
                } else {
                    if (!strictLocked) {
                        TextAction(if (s.isPaused) "继续" else "暂停", onBackground, primary = true) {
                            if (s.isPaused) FocusTimer.resume() else FocusTimer.pause()
                        }
                        Spacer(Modifier.width(10.dp))
                        TextAction("重开", onBackground) { FocusTimer.restart() }
                        Spacer(Modifier.width(10.dp))
                        TextAction("跳过", onBackground) { skipConfirm = true }
                        Spacer(Modifier.width(10.dp))
                    }
                    TextAction(
                        if (strictLocked && remaining > 0) "严格模式中" else "停止",
                        onBackground,
                    ) {
                        if (!strictLocked || remaining <= 0) {
                            MusicPlayer.stop()
                            MusicPlaylist.release()
                            FocusTimer.stop(abandoned = false)
                            navController.pop()
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    celebrate?.let { name ->
        ConfirmDialog(
            show = true,
            title = "恭喜完成本次专注",
            summary = "「$name」的轮数已经完成，真棒！要看今日专注并分享吗？",
            confirmText = "去打卡分享",
            dismissText = "取消",
            onConfirm = { celebrate = null },
            onDismiss = { celebrate = null; navController.pop() },
        )
    }

    if (aodMode) {
        val enter = remember { androidx.compose.animation.core.Animatable(0f) }
        LaunchedEffect(Unit) {
            enter.animateTo(1f, androidx.compose.animation.core.tween(320))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable { aodMode = false },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                formatClock(if (s.isCountdown) remaining else elapsed),
                color = Color(0xFFE3E3E3),
                fontSize = 96.sp,
                fontWeight = when (com.yike.focus.data.AodSettings.fontWeight) {
                    0 -> FontWeight.Light
                    1 -> FontWeight.Normal
                    2 -> FontWeight.Medium
                    else -> FontWeight.SemiBold
                },
                modifier = Modifier
                    .offset { androidx.compose.ui.unit.IntOffset(animX.toInt(), animY.toInt()) }
                    .graphicsLayer {
                        alpha = enter.value
                        scaleX = 0.82f + 0.18f * enter.value
                        scaleY = 0.82f + 0.18f * enter.value
                    },
            )
        }
    }

    if (showMusicPicker) {
        FilePickerDialog(
            title = "背景音乐",
            onPick = { path ->
                musicPath = path
                FocusLook.musicPath = path
                MusicPlayer.start(path)
                showMusicPicker = false
            },
            onDismiss = { showMusicPicker = false },
        )
    }

    if (showBackground) {
        OverlayDialog(
            show = true,
            title = "背景",

            onDismissRequest = { showBackground = false },
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (bgBitmap != null) colorScheme.primaryContainer else Color.Transparent)
                        .clickable {
                            pickBg.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("从相册选一张图", fontSize = 14.sp, color = colorScheme.onSurface)
                }
                FocusLook.backgroundNames.forEachIndexed { index, name ->
                    val color = Color(FocusLook.backgroundColors[index])
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (index == bgPreset) colorScheme.primaryContainer else Color.Transparent)
                            .clickable {
                                bgPreset = index
                                FocusLook.setPresetOf(activeTodoId, index)
                                FocusLook.setImageOf(activeTodoId, null)
                                bgImage = null
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (color.alpha == 0f) colorScheme.surfaceVariant else color)
                                .border(1.dp, colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(6.dp)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(name, fontSize = 14.sp, color = colorScheme.onSurface)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    ActionPill(text = "关闭", onBackground = colorScheme.onSurface) { showBackground = false }
                }
            }
        }
    }

}

@Composable
private fun TextAction(
    text: String,
    onBackground: Color,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    Text(
        text,
        color = if (primary) (if (onBackground.luminance() > 0.5f) colorScheme.onPrimary else Color.White)
        else onBackground.copy(alpha = 0.85f),
        fontSize = 14.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (primary) colorScheme.primary else onBackground.copy(alpha = 0.10f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    )
}

@Composable
private fun ActionPill(
    text: String,
    onBackground: Color,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    val light = onBackground.luminance() < 0.5f
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (primary) onBackground else onBackground.copy(alpha = 0.14f))
            .clickable { onClick() }
            .padding(horizontal = 22.dp, vertical = 12.dp),
    ) {
        Text(
            text,
            color = if (primary) (if (light) Color.White else Color(0xFF1B1F24)) else onBackground,
            fontSize = 15.sp,
        )
    }
}

private fun formatClock(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

@Composable
private fun FinishDialog(
    title: String,
    seconds: Int,
    breakMinutes: Int,
    isLongBreak: Boolean,
    onShare: () -> Unit,
    onBreak: () -> Unit,
    onClose: () -> Unit,
) {
    val todayCount = TodoStore.todayCount(PomodoroSettings.lastTodoId)
    OverlayDialog(
        show = true,
        title = "完成一个番茄",
        summary = "「$title」专注 ${seconds / 60} 分钟，今日第 $todayCount 个",
        onDismissRequest = {},
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                if (isLongBreak) "这一轮结束了，建议来一次长休息（$breakMinutes 分钟）"
                else "接下来是 $breakMinutes 分钟休息",
                fontSize = 13.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "结束",
                    onClick = onClose,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "休息 $breakMinutes 分钟",
                    onClick = onBreak,
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "去打卡分享",
                    onClick = onShare,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** 四角括号（进入全屏）：用填充矩形画，不依赖 stroke 渲染 */
private val EnterFullscreenIcon: androidx.compose.ui.graphics.vector.ImageVector
    get() = fullscreenIcon(
        "EnterFullscreen",
        "M3,9 V3 H9 V5 H5 V9 Z M15,3 H21 V9 H19 V5 H15 Z M21,15 V21 H15 V19 H19 V15 Z M3,15 H5 V19 H9 V21 H3 Z",
    )

/** 四角向内的箭头（退出全屏） */
private val ExitFullscreenIcon: androidx.compose.ui.graphics.vector.ImageVector
    get() = fullscreenIcon(
        "ExitFullscreen",
        "M9,3 V9 H3 V7 H7 V3 Z M15,3 H17 V7 H21 V9 H15 Z M21,15 V17 H17 V21 H15 V15 Z M3,15 H9 V21 H7 V17 H3 Z",
    )

private fun fullscreenIcon(name: String, pathData: String): androidx.compose.ui.graphics.vector.ImageVector =
    androidx.compose.ui.graphics.vector.ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(pathData).toNodes(),
            fill = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Black),
        )
    }.build()
