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
import androidx.compose.material3.AlertDialog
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
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding + 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 列表严格按 sort_order 显示，完成/今天不用做只置灰，不再挪位置，
                // 否则手动排序会看起来「没反应」或「乱套」
                val doneToday = todos.filter { t ->
                    habitDone(t, TodoStore.todaySeconds(t.id), TodoStore.todayCount(t.id))
                }.map { it.id }.toSet()
                val shownTodos = if (com.yike.focus.data.Repeat.hideUnscheduled) {
                    todos.filter { com.yike.focus.data.Repeat.scheduledToday(it) }
                } else todos
                items(shownTodos, key = { it.id }) { todo ->
                    val restDay = !com.yike.focus.data.Repeat.scheduledToday(todo)
                    val dim = restDay || todo.id in doneToday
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

    com.yike.focus.data.RoundEvent.celebrateTitle?.let { name ->
        top.yukonga.miuix.kmp.overlay.OverlayDialog(
            show = true,
            title = "恭喜完成本次专注",
            summary = "「$name」的计划轮数已经完成，真棒！",
            onDismissRequest = { com.yike.focus.data.RoundEvent.celebrateTitle = null },
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "取消",
                    onClick = { com.yike.focus.data.RoundEvent.celebrateTitle = null },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "去打卡分享",
                    onClick = {
                        com.yike.focus.data.RoundEvent.celebrateTitle = null
                        com.yike.focus.data.ShareEvent.show.value = true
                    },
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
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
                com.yike.focus.data.FocusTimer.startBackfill(todo, date)
                navController.push(Route.Focus)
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

    com.yike.focus.data.RoundEvent.celebrateTitle?.let { name ->
        top.yukonga.miuix.kmp.overlay.OverlayDialog(
            show = true,
            title = "恭喜完成本次专注",
            summary = "「$name」的计划轮数已经完成，真棒！",
            onDismissRequest = { com.yike.focus.data.RoundEvent.celebrateTitle = null },
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "取消",
                    onClick = { com.yike.focus.data.RoundEvent.celebrateTitle = null },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "去打卡分享",
                    onClick = {
                        com.yike.focus.data.RoundEvent.celebrateTitle = null
                        com.yike.focus.data.ShareEvent.show.value = true
                    },
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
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
                com.yike.focus.data.FocusTimer.startBackfill(todo, date)
                navController.push(Route.Focus)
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

}

/** 长按卡片弹出的任务面板 */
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
) {
    val count = remember(todo.id) { TodoStore.todayCount(todo.id) }
    val seconds = remember(todo.id) { TodoStore.todaySeconds(todo.id) }
    val week = remember(todo.id) { TodoStore.dailySeconds(7) }

    OverlayDialog(
        show = true,
        title = todo.title,
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PanelAction("编辑", Icons.Rounded.Edit, Modifier.weight(1f), onClick = onEdit)
                PanelAction("更换背景", Icons.Rounded.Image, Modifier.weight(1f), onClick = onChangeBackground)
                PanelAction("白名单", Icons.Rounded.Apps, Modifier.weight(1f), onClick = onOpenWhitelist)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PanelAction("上移", Icons.Rounded.ArrowUpward, Modifier.weight(1f), onClick = onMoveUp)
                PanelAction("下移", Icons.Rounded.ArrowDownward, Modifier.weight(1f), onClick = onMoveDown)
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
                                "${seconds / 60} 分钟",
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
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier,
        onClick = onClick,
        showIndication = true,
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
                Box(
                    modifier = Modifier.matchParentSize().background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.45f))
                        )
                    )
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val titleColor = if (bitmap != null) Color.White else colorScheme.onSurface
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
                                subtitleOf(todo, todaySec, totalSec)
                            todo.kind == TodoKind.HABIT ->
                                subtitleOf(todo, todaySec, totalSec) + repeatHint
                            todo.timerMode == TimerMode.COUNTDOWN && todo.totalRounds > 0 ->
                                "已完成 $roundsDone/${todo.totalRounds} 轮$repeatHint"
                            else -> subtitleOf(todo, todaySec, totalSec) + repeatHint
                        },
                        fontSize = 13.sp,
                        color = if (bitmap != null) Color.White.copy(alpha = 0.85f)
                        else colorScheme.onSurfaceVariantSummary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (running) "进行中" else "开始",
                        fontSize = 15.sp,
                        color = if (bitmap != null) Color.White else colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                    Text(
                        if (todo.totalRounds > 0) "共 ${todo.totalRounds} 轮" else "今日 $count 次",
                        fontSize = 12.sp,
                        color = if (bitmap != null) Color.White.copy(alpha = 0.8f)
                        else colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(end = 12.dp, top = 2.dp),
                    )
                }
                if (onMenu != null) {
                    IconButton(onClick = onMenu, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "更多操作",
                            tint = if (bitmap != null) Color.White else colorScheme.onSurfaceVariantSummary,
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
internal fun habitDone(todo: Todo, todaySeconds: Int, todayCount: Int): Boolean {
    if (todo.kind != TodoKind.HABIT) return false
    return if (todo.timerMode == TimerMode.NONE) todayCount > 0
    else todo.dailyMin > 0 && todaySeconds >= todo.dailyMin * 60
}

internal fun subtitleOf(todo: Todo, todaySeconds: Int, totalSeconds: Int = 0): String = when (todo.kind) {
    TodoKind.GOAL -> {
        val hours = totalSeconds / 3600f
        val deadline = todo.endDate?.substringAfter('-')?.replace("-", "/") ?: ""
        "定目标 · %.1f/%.1f 小时%s".format(
            hours, todo.targetHours, if (deadline.isNotEmpty()) " · 截止 $deadline" else "",
        )
    }
    TodoKind.HABIT -> {
        val min = todaySeconds / 60
        val freq = if (todo.habitPerWeek == 0) "每天" else "每周 ${todo.habitPerWeek} 次"
        "养习惯 · $freq · 今日 $min/${todo.dailyMin} 分钟"
    }
    TodoKind.NORMAL -> when (todo.timerMode) {
        TimerMode.COUNTDOWN -> "${todo.durationMin} 分钟"
        TimerMode.COUNTUP -> "正向计时"
        TimerMode.NONE -> "不计时"
    }
}
