package com.yike.focus.ui.screen.ai

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.AiChat
import com.yike.focus.data.AiClient
import com.yike.focus.data.AiSettings
import com.yike.focus.data.AiTodo
import com.yike.focus.data.TodoTxt
import com.yike.focus.ui.component.TodoTxtImportDialog
import com.yike.focus.ui.component.miuix.ConfirmDialog
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

private data class Msg(val role: String, val content: String, val pending: Boolean = false)

private data class Suggestion(val title: String, val desc: String, val prompt: String)

private val SUGGESTIONS = listOf(
    Suggestion(
        "规划今天的时间表",
        "结合我的待办和时间，排一份今天能照着执行的计划",
        "帮我规划今天的时间表，结合我的待办，给一份能照着执行的计划",
    ),
    Suggestion(
        "拆解一个大任务",
        "把一件拖了很久的事拆成马上能开始的小步骤",
        "我有个任务一直拖着：{自己补充}。帮我拆成马上能开始的小步骤",
    ),
    Suggestion(
        "复盘这周的学习",
        "问问这周做得怎么样，给我几条具体建议",
        "帮我复盘这周的学习状态，给我几条具体可执行的改进建议",
    ),
    Suggestion(
        "给我打打气",
        "现在有点想摆烂，先给我一句实在的",
        "我现在有点想摆烂，帮我提提劲，给一个马上能做的第一步",
    ),
)

/** AI 聊天页：带上下文的对话 + 一键把 AI 生成的 todo.txt 导成待办 */
@Composable
fun AiScreen(bottomPadding: androidx.compose.ui.unit.Dp = 0.dp, onOpenSettings: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    val messages = remember {
        mutableStateListOf<Msg>().apply {
            addAll(AiChat.load().map { Msg(it.role, it.content) })
        }
    }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var importItems by remember { mutableStateOf<List<TodoTxt.Item>?>(null) }
    var trimNote by remember { mutableStateOf<String?>(null) }
    var confirmNewChat by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // 从设置页回来时刷新「有没有配置」
    var configured by remember { mutableStateOf(AiSettings.configured()) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        configured = AiSettings.configured()
        onPauseOrDispose { }
    }

    fun persist() {
        AiChat.save(messages.filter { !it.pending }.map { AiChat.Msg(it.role, it.content) })
    }

    fun send(text: String) {
        if (text.isBlank() || sending) return
        messages += Msg("user", text.trim())
        input = ""
        persist()
        sending = true
        val pending = Msg("assistant", "", pending = true)
        messages += pending
        scope.launch {
            // 带上下文：把本地对话记录一起发过去；太长就先裁掉最早的
            val all = messages.filter { !it.pending }.map { AiChat.Msg(it.role, it.content) }
            val (trimmedMsgs, dropped) = AiChat.trim(all)
            val trimmed = trimmedMsgs.map { AiClient.ChatMessage(it.role, it.content) }
            trimNote = if (dropped > 0) "上下文较长，已省略最早的 $dropped 条消息" else null
            val r = runCatching {
                AiClient.chat(
                    messages = trimmed,
                    systemPrompt = AiSettings.systemPrompt,
                )
            }
            sending = false
            val idx = messages.indexOf(pending)
            if (idx >= 0) messages.removeAt(idx)
            r.onSuccess { reply ->
                messages += Msg("assistant", reply)
            }.onFailure { e ->
                messages += Msg("assistant", e.message ?: "出错了")
            }
            persist()
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    fun tryImport(reply: String) {
        val items = AiTodo.extract(reply)
        if (items.isNotEmpty()) importItems = items
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(com.yike.focus.ui.theme.tpPageBg())
            .padding(bottom = bottomPadding),
    ) {
        // 顶栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 6.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("AI 助手", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
            Spacer(Modifier.weight(1f))
            if (messages.isNotEmpty()) {
                TextButton(text = "新对话", onClick = { confirmNewChat = true })
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = colorScheme.onBackground)
            }
        }

        trimNote?.let {
            Text(
                it,
                fontSize = 11.sp,
                color = colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 2.dp),
            )
        }

        if (messages.isEmpty()) {
            // 空状态：图标 + 标题 + 4 张建议卡
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(46.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text("有什么可以帮你的？", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    "点下面的建议，或者直接说想做什么",
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(18.dp))
                SUGGESTIONS.forEach { s ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        onClick = {
                            if (!configured) onOpenSettings() else send(s.prompt)
                        },
                        showIndication = true,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text(s.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colorScheme.onSurface)
                            Spacer(Modifier.height(3.dp))
                            Text(s.desc, fontSize = 12.sp, lineHeight = 17.sp, color = colorScheme.onSurfaceVariantSummary)
                        }
                    }
                }
                if (!configured) {
                    TextButton(
                        text = "先配置 AI 服务",
                        onClick = onOpenSettings,
                        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(messages.size) { i ->
                    val m = messages[i]
                    Bubble(
                        msg = m,
                        onImport = if (m.role == "assistant" && !m.pending) {
                            { tryImport(m.content) }
                        } else null,
                    )
                }
            }
        }

        // 输入区
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    label = "随便问点什么",
                    useLabelAsPlaceholder = true,
                    modifier = Modifier.weight(1f),
                    singleLine = false,
                    maxLines = 4,
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = { send(input) },
                    enabled = !sending && input.isNotBlank(),
                ) {
                    Icon(
                        Icons.Rounded.Send,
                        contentDescription = "发送",
                        tint = if (!sending && input.isNotBlank()) colorScheme.primary
                        else colorScheme.onSurfaceVariantSummary.copy(alpha = 0.4f),
                    )
                }
            }
        }
    }

    if (confirmNewChat) {
        ConfirmDialog(
            show = true,
            title = "开始新对话",
            summary = "当前对话的记录会被清空，AI 也会忘掉之前聊过的内容。",
            confirmText = "清空并新对话",
            onConfirm = {
                confirmNewChat = false
                messages.clear()
                trimNote = null
                AiChat.clear()
            },
            onDismiss = { confirmNewChat = false },
        )
    }

    importItems?.let { items ->
        TodoTxtImportDialog(
            items = items,
            onDismiss = { importItems = null },
            onImport = { picked ->
                val n = TodoTxt.import(picked)
                importItems = null
                messages += Msg("assistant", "已导入 $n 条待办，去待办页看看吧。")
                persist()
            },
        )
    }
}

@Composable
private fun Bubble(msg: Msg, onImport: (() -> Unit)?) {
    if (msg.role == "user") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                msg.content,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = colorScheme.onPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp, 4.dp, 18.dp, 18.dp))
                    .background(colorScheme.primary)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (msg.pending) {
                    Text(
                        "思考中…",
                        fontSize = 13.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            msg.content,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = colorScheme.onSurface,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp))
                                .background(colorScheme.surfaceContainer)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                        // 待办导入：做成独立的实心按钮，跟 AI 的文字明显分开
                        if (onImport != null) {
                            val n = AiTodo.extract(msg.content).size
                            if (n > 0) {
                                Spacer(Modifier.height(8.dp))
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = onImport,
                                    showIndication = true,
                                    cornerRadius = 12.dp,
                                    insideMargin = PaddingValues(0.dp),
                                ) {
                                    Text(
                                        "＋ 导入这 $n 条待办",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colorScheme.onPrimary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(colorScheme.primary)
                                            .padding(vertical = 11.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
