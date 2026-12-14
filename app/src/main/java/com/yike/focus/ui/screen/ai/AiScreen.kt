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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.AiClient
import com.yike.focus.data.AiSettings
import com.yike.focus.data.AiTodo
import com.yike.focus.data.TodoTxt
import com.yike.focus.ui.component.TodoTxtImportDialog
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

private val SYSTEM_PROMPT = """
你是「一刻」App 里的待办助手。用户会用中文描述想做的事，你帮忙整理成待办。
规则：
1. 当用户明确要「生成/整理/拆解待办」时，按 todo.txt 语法输出，每行一条，格式：
   (A) 标题 +清单名 @上下文 due:2026-12-31 dur:25 rounds:4 mode:COUNTDOWN
   - 优先级：重要紧急 (A)、重要不紧急 (B)、不重要紧急 (C)、其他 (D)
   - dur 是分钟，rounds 是轮数，mode 是 COUNTDOWN / COUNTUP / NONE
   - 不确定的项目、日期、上下文就不要写，只写标题和优先级
2. 其它情况（聊天、提问、建议）正常回答，不要硬凑 todo.txt。
3. 用中文，简洁。
""".trimIndent()

private data class Msg(val role: String, val content: String, val pending: Boolean = false)

/** AI 聊天页：聊天 + 一键把 AI 生成的 todo.txt 导成待办 */
@Composable
fun AiScreen(bottomPadding: androidx.compose.ui.unit.Dp = 0.dp) {
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<Msg>() }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var importItems by remember { mutableStateOf<List<TodoTxt.Item>?>(null) }
    val listState = rememberLazyListState()

    fun send(text: String) {
        if (text.isBlank() || sending) return
        messages += Msg("user", text.trim())
        input = ""
        sending = true
        val pending = Msg("assistant", "", pending = true)
        messages += pending
        scope.launch {
            val r = runCatching {
                AiClient.chat(
                    messages = listOf(AiClient.ChatMessage("user", text.trim())),
                    systemPrompt = SYSTEM_PROMPT,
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
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // 从 AI 回复里解析出可导入的待办
    fun tryImport(reply: String) {
        val items = AiTodo.extract(reply)
        if (items.isNotEmpty()) importItems = items
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(com.yike.focus.ui.theme.tpPageBg())
            .padding(bottom = bottomPadding),   // 别让输入框被底栏盖住
    ) {
        // 顶栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 6.dp, end = 16.dp, top = 6.dp),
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
            IconButton(onClick = { showSettings = true }) {
                Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = colorScheme.onBackground)
            }
        }

        if (messages.isEmpty()) {
            // 空状态引导
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("跟我说你想做什么", fontSize = 15.sp, color = colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "比如：帮我安排明天的复习计划\n或者：把「准备六级」拆成几条待办",
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                    )
                    if (!AiSettings.configured()) {
                        Spacer(Modifier.height(16.dp))
                        TextButton(
                            text = "先配置 AI 服务",
                            onClick = { showSettings = true },
                            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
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

    if (showSettings) {
        AiSettingsDialog(onDismiss = { showSettings = false })
    }

    importItems?.let { items ->
        TodoTxtImportDialog(
            items = items,
            onDismiss = { importItems = null },
            onImport = { picked ->
                val n = TodoTxt.import(picked)
                importItems = null
                messages += Msg("assistant", "已导入 $n 条待办，去待办页看看吧。")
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
                    Column {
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
                        if (onImport != null) {
                            val n = AiTodo.extract(msg.content).size
                            if (n > 0) {
                                Spacer(Modifier.height(6.dp))
                                TextButton(
                                    text = "导入这 $n 条待办",
                                    onClick = onImport,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
