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
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.runtime.saveable.rememberSaveable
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
fun TodoScreen(
    navController: Navigator,
    bottomPadding: Dp,
) {
    val context = LocalContext.current
    var todos by remember { mutableStateOf(TodoStore.todos()) }
    var showAdd by remember { mutableStateOf(false) }
    var quadrantMode by remember {
        mutableStateOf(com.yike.focus.ui.component.bottombar.TabPrefs.quadrantView())
    }
    var editing by remember { mutableStateOf<Todo?>(null) }
    var detailed by remember { mutableStateOf<Todo?>(null) }
    var deleting by remember { mutableStateOf<Todo?>(null) }
    var checkIn by remember { mutableStateOf<Todo?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val repeatVersion = com.yike.focus.data.Repeat.version.value
    androidx.compose.runtime.LaunchedEffect(repeatVersion) { todos = TodoStore.todos() }
    var bgFor by remember { mutableStateOf<Todo?>(null) }
    var bgMenuFor by remember { mutableStateOf<Todo?>(null) }
    var showLog by remember { mutableStateOf(false) }
    val focusState by FocusTimer.state.collectAsState()

    val cropLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val todo = bgFor
        val out = result.data?.getStringExtra(com.yike.focus.ui.screen.crop.CropImageActivity.EXTRA_OUTPUT)
        if (result.resultCode == android.app.Activity.RESULT_OK && todo != null && out != null) {
            todo.bgPath?.takeIf { it != out }?.let { old -> runCatching { File(old).delete() } }
            TodoStore.updateTodo(todo.copy(bgPath = out))
            todos = TodoStore.todos()
        }
        bgFor = null
    }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        val todo = bgFor
        if (uri != null && todo != null) {
            runCatching {
                val dir = File(context.filesDir, "todo_bg").apply { mkdirs() }
                val raw = File(context.cacheDir, "crop_input.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    raw.outputStream().use { output -> input.copyTo(output) }
                }
                val outFile = File(dir, "todo_${todo.id}_${System.currentTimeMillis()}.jpg")
                cropLauncher.launch(
                    android.content.Intent(context, com.yike.focus.ui.screen.crop.CropImageActivity::class.java)
                        .putExtra(com.yike.focus.ui.screen.crop.CropImageActivity.EXTRA_INPUT, raw.absolutePath)
                        .putExtra(com.yike.focus.ui.screen.crop.CropImageActivity.EXTRA_OUTPUT, outFile.absolutePath)
                        .putExtra(
                            com.yike.focus.ui.screen.crop.CropImageActivity.EXTRA_RATIO,
                            com.yike.focus.data.CardRatio.of(todo.id)
                                ?: cardRatio(context),
                        )
                )
            }
            return@rememberLauncherForActivityResult
        }
        bgFor = null
    }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("待办", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
            Spacer(Modifier.width(6.dp))
            IconButton(
                onClick = {
                    quadrantMode = !quadrantMode
                    com.yike.focus.ui.component.bottombar.TabPrefs.setQuadrantView(quadrantMode)
                },
                modifier = Modifier.size(30.dp),
            ) {
                Icon(
                    if (quadrantMode) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                    contentDescription = if (quadrantMode) "列表视图" else "四象限视图",
                    tint = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { showLog = true }) {
                Icon(Icons.Rounded.Edit, contentDescription = "补录专注", tint = colorScheme.onBackground)
            }
            IconButton(onClick = { navController.push(Route.History) }) {
                Icon(Icons.Rounded.History, contentDescription = "专注记录", tint = colorScheme.onBackground)
            }
            IconButton(onClick = { navController.push(Route.Boost) }) {
                Icon(Icons.Rounded.Bolt, contentDescription = "功能增强", tint = colorScheme.onBackground)
            }
            IconButton(onClick = { showAdd = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "添加待办", tint = colorScheme.onBackground)
            }
        }

        focusState?.let { fs ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                onClick = { navController.push(Route.Focus) },
                showIndication = true,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("正在专注：${fs.title}", fontSize = 14.sp, color = colorScheme.primary)
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (fs.isPaused) "已暂停" else "继续",
                        fontSize = 13.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }

        if (todos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("还没有待办，点右上角 + 添加", fontSize = 14.sp, color = colorScheme.onSurfaceVariantSummary)
            }
        } else if (quadrantMode) {
            QuadrantView(
                todos = todos,
                bottomPadding = bottomPadding,
                onStart = { todo ->
                    if (todo.timerMode == TimerMode.NONE) {
                        checkIn = todo
                    } else {
                        com.yike.focus.data.StartTodo.start(todo, fromSet = false)
                        navController.push(Route.Focus)
                    }
                },
                onOpen = { detailed = it },
                isDone = { t ->
                    com.yike.focus.data.FocusFlow.isDone(t) ||
                        com.yike.focus.data.TodoListLogic.isHabitDone(
                            t, TodoStore.todaySeconds(t.id), TodoStore.todayCount(t.id),
                        )
                },
                onMove = { todo, quadrant ->
                    TodoStore.updateTodo(todo.copy(quadrant = quadrant))
                    todos = TodoStore.todos()
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding + 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 列表严格按 sort_order 显示，完成/今天不用做只置灰，不再挪位置，
                // 否则手动排序会看起来「没反应」或「乱套」
                val rows = com.yike.focus.data.TodoListLogic.rows(
                    todos = todos,
                    hideUnscheduled = com.yike.focus.data.Repeat.hideUnscheduled,
                    todaySeconds = { id -> TodoStore.todaySeconds(id) },
                    todayCount = { id -> TodoStore.todayCount(id) },
                )
                items(rows, key = { it.todo.id }) { row ->
                    val todo = row.todo
                    val restDay = row.restDay
                    val dim = row.dimmed
                    Box(modifier = if (dim) Modifier.alpha(0.45f) else Modifier) {
                    TodoCard(
                        todo = todo,
                        refreshKey = refreshKey,
                        running = focusState?.todoId == todo.id,
                        onStart = {
                            if (todo.timerMode == TimerMode.NONE) {
                                checkIn = todo
                            } else if (FocusTimer.state.value != null) {
                                navController.push(Route.Focus)
                            } else {
                                com.yike.focus.data.PomodoroSettings.resetRunRounds(todo.id)
                                com.yike.focus.data.StartTodo.start(todo)
                                navController.push(Route.Focus)
                            }
                        },
                        onLongPress = { detailed = todo },
                        onMenu = { detailed = todo },
                    )
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddTodoDialog(
            onDismiss = { showAdd = false },
            onCreate = { todo ->
                val id = TodoStore.insertTodo(todo)
                if (id <= 0) {
                    // 写库失败一定要说，不要再静默关弹窗
                    android.widget.Toast.makeText(
                        context, "保存失败，请重试（数据库写入出错）", android.widget.Toast.LENGTH_LONG
                    ).show()
                } else {
                    TodoStore.todos().firstOrNull { it.id == id }?.let { Reminders.schedule(context, it) }
                    todos = TodoStore.todos()
                    showAdd = false
                }
            },
        )
    }

    editing?.let { todo ->
        AddTodoDialog(
            onDismiss = { editing = null },
            initial = todo,
            onCreate = { updated ->
                TodoStore.updateTodo(updated)
                Reminders.schedule(context, updated)
                todos = TodoStore.todos()
                editing = null
            },
        )
    }

    detailed?.let { todo ->
        TaskDetailDialog(
            todo = todo,
            quadrantMode = quadrantMode,
            onDismiss = { detailed = null },
            onEdit = { detailed = null; editing = todo },
            onChangeBackground = {
                bgMenuFor = todo
                detailed = null
            },
            onOpenWhitelist = { detailed = null; navController.push(Route.Whitelist) },
            onOpenHistory = { detailed = null; navController.push(Route.History) },
            onMoveUp = {
                TodoStore.moveTodoAll(todo, up = true)
                todos = TodoStore.todos()
            },
            onMoveDown = {
                TodoStore.moveTodoAll(todo, up = false)
                todos = TodoStore.todos()
            },
            onDelete = { detailed = null; deleting = todo },
        )
    }

    checkIn?.let { todo ->
        top.yukonga.miuix.kmp.overlay.OverlayDialog(
            show = true,
            title = "打卡提示",
            summary = "「${todo.title}」是「不计时」类型的待办，确认即完成一次。",
            onDismissRequest = { checkIn = null },
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "取消",
                    onClick = { checkIn = null },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "确定",
                    onClick = {
                        val now = System.currentTimeMillis()
                        TodoStore.insertSession(
                            com.yike.focus.data.FocusSession(
                                todoId = todo.id,
                                title = todo.title,
                                startTs = now,
                                endTs = now,
                                seconds = 0,
                                kind = "focus",
                                abandoned = false,
                            )
                        )
                        com.yike.focus.data.Repeat.markDone(todo)
                        todos = TodoStore.todos()
                        refreshKey++
                        checkIn = null
                    },
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }

    if (showLog) {
        com.yike.focus.ui.component.BackfillStartDialog(
            onDismiss = { showLog = false },
            onStart = { todo, date ->
                showLog = false
                val started = com.yike.focus.data.FocusTimer.startBackfill(todo, date)
                if (started) {
                    navController.push(Route.Focus)
                } else {
                    android.widget.Toast.makeText(
                        context, "已补录（不计时待办）", android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            },
        )
    }

    bgMenuFor?.let { todo ->
        top.yukonga.miuix.kmp.overlay.OverlayDialog(
            show = true,
            title = "待办卡片背景",
            summary = "可以换成自己的图，也可以恢复默认",
            onDismissRequest = { bgMenuFor = null },
        ) {
            Column {
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "从相册选一张图",
                    onClick = {
                        bgFor = todo
                        bgMenuFor = null
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "恢复默认背景",
                    onClick = {
                        todo.bgPath?.let { old -> runCatching { File(old).delete() } }
                        TodoStore.updateTodo(todo.copy(bgPath = null))
                        todos = TodoStore.todos()
                        bgMenuFor = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }

    deleting?.let { todo ->
        com.yike.focus.ui.component.miuix.ConfirmDialog(
            show = true,
            title = "删除待办",
            summary = "删除「${todo.title}」？已经产生的专注记录会保留。",
            confirmText = "删除",
            dismissText = "取消",
            onDismiss = { deleting = null },
            onConfirm = {
                Reminders.cancel(context, todo)
                TodoStore.deleteTodo(todo.id)
                todos = TodoStore.todos()
                deleting = null
            },
        )
    }

    detailed?.let { todo ->
        TaskDetailDialog(
            todo = todo,
            quadrantMode = quadrantMode,
            onDismiss = { detailed = null },
            onEdit = { detailed = null; editing = todo },
            onChangeBackground = {
                bgMenuFor = todo
                detailed = null
            },
            onOpenWhitelist = { detailed = null; navController.push(Route.Whitelist) },
            onOpenHistory = { detailed = null; navController.push(Route.History) },
            onMoveUp = {
                TodoStore.moveTodoAll(todo, up = true)
                todos = TodoStore.todos()
            },
            onMoveDown = {
                TodoStore.moveTodoAll(todo, up = false)
                todos = TodoStore.todos()
            },
            onDelete = { detailed = null; deleting = todo },
        )
    }

    checkIn?.let { todo ->
        top.yukonga.miuix.kmp.overlay.OverlayDialog(
            show = true,
            title = "打卡提示",
            summary = "「${todo.title}」是「不计时」类型的待办，确认即完成一次。",
            onDismissRequest = { checkIn = null },
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "取消",
                    onClick = { checkIn = null },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "确定",
                    onClick = {
                        val now = System.currentTimeMillis()
                        TodoStore.insertSession(
                            com.yike.focus.data.FocusSession(
                                todoId = todo.id,
                                title = todo.title,
                                startTs = now,
                                endTs = now,
                                seconds = 0,
                                kind = "focus",
                                abandoned = false,
                            )
                        )
                        com.yike.focus.data.Repeat.markDone(todo)
                        todos = TodoStore.todos()
                        refreshKey++
                        checkIn = null
                    },
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }


    bgMenuFor?.let { todo ->
        top.yukonga.miuix.kmp.overlay.OverlayDialog(
            show = true,
            title = "待办卡片背景",
            summary = "可以换成自己的图，也可以恢复默认",
            onDismissRequest = { bgMenuFor = null },
        ) {
            Column {
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "从相册选一张图",
                    onClick = {
                        bgFor = todo
                        bgMenuFor = null
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "恢复默认背景",
                    onClick = {
                        todo.bgPath?.let { old -> runCatching { File(old).delete() } }
                        TodoStore.updateTodo(todo.copy(bgPath = null))
                        todos = TodoStore.todos()
                        bgMenuFor = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }

}

/** 长按卡片弹出的任务面板 */
