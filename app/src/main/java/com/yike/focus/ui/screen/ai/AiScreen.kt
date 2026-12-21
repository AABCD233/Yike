package com.yike.focus.ui.screen.ai

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.yike.focus.data.AiExternal
import com.yike.focus.data.AiSettings
import com.yike.focus.data.AiReminders
import com.yike.focus.data.AiTodo
import com.yike.focus.data.AiTools
import com.yike.focus.data.TodoTxt
import com.yike.focus.ui.component.TodoTxtImportDialog
import com.yike.focus.ui.component.miuix.ConfirmDialog
import com.yike.focus.ui.component.miuix.TipDialog
import com.yike.focus.ui.component.miuix.InputDialog
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

private data class Msg(
    val role: String,
    val content: String,
    val pending: Boolean = false,
    /** 附带的文件（文本 / 图片） */
    val files: List<AiChat.FileRef> = emptyList(),
    /** 工具调用卡片（role = tool） */
    val toolName: String = "",
    val toolArgs: String = "",
    val toolStatus: String = "",
    val toolCallId: String = "",
)

/** 底部 10 秒撤销条 */
private class UndoBar(val message: String, val undo: () -> Unit)

/** 等待用户确认的 AI 操作（协程在这一步挂住） */
private class ToolConfirm(val title: String, val summary: String, val deferred: CompletableDeferred<Boolean>)

/** 带进对话的文本文件最多带多少字 */
private const val MAX_ATTACH_CHARS = 20000

/** 工具记录里最多保留多少字的输出（发给模型的完整结果不受影响） */
private const val TOOL_CARD_MAX_CHARS = 4000

private data class Suggestion(val title: String, val desc: String, val prompt: String)

private data class PreparedContext(val messages: List<AiChat.Msg>, val summary: String, val compressedCount: Int)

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
        "让它帮我建待办",
        "说一句要做啥，AI 直接建好，还能改、能删",
        "看看我的待办，帮我建两条今天要做的，短一点",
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
    val messages = remember { mutableStateListOf<Msg>() }
    var sessionId by remember { mutableStateOf("") }
    var sessions by remember { mutableStateOf<List<AiChat.Session>>(emptyList()) }
    var showSessions by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<AiChat.Session?>(null) }
    var deleting by remember { mutableStateOf<AiChat.Session?>(null) }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var importItems by remember { mutableStateOf<List<TodoTxt.Item>?>(null) }
    var trimNote by remember { mutableStateOf<String?>(null) }
    var summaryText by remember { mutableStateOf<String?>(null) }
    var compressing by remember { mutableStateOf(false) }
    var extStatus by remember { mutableStateOf("") }
    var streamingText by remember { mutableStateOf("") }
    var replyJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var confirmNewChat by remember { mutableStateOf(false) }
    var depth by remember { mutableStateOf(AiSettings.thinkingDepth) }
    var undoBar by remember { mutableStateOf<UndoBar?>(null) }
    var confirmReq by remember { mutableStateOf<ToolConfirm?>(null) }
    var showReminders by remember { mutableStateOf(false) }
    var tip by remember { mutableStateOf<String?>(null) }
    var attachments by remember { mutableStateOf<List<AiChat.FileRef>>(emptyList()) }
    val listState = rememberLazyListState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)

    fun loadSession(id: String) {
        sessionId = id
        messages.clear()
        streamingText = ""
        AiChat.find(id)?.messages?.forEach {
            messages += Msg(
                role = it.role,
                content = it.content,
                files = it.files,
                toolName = it.toolName,
                toolArgs = it.toolArgs,
                toolStatus = it.toolStatus,
                toolCallId = it.toolCallId,
            )
        }
        trimNote = null
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        val s = AiChat.activeOrNew()
        loadSession(s.id)
        sessions = AiChat.sessions()
    }

    // 会话数据在别处变了（比如定时提醒把内容写进了当前会话）就刷新一下
    val chatVersion = AiChat.version.value
    androidx.compose.runtime.LaunchedEffect(chatVersion) {
        if (sending || sessionId.isBlank()) return@LaunchedEffect
        val fresh = AiChat.find(sessionId)?.messages ?: return@LaunchedEffect
        val cur = messages.filter { !it.pending }
        val same = fresh.size == cur.size &&
            fresh.zip(cur).all { (a, b) -> a.role == b.role && a.content == b.content }
        if (!same) loadSession(sessionId)
        sessions = AiChat.sessions()
    }

    // 从设置页回来时刷新「有没有配置」
    var configured by remember { mutableStateOf(AiSettings.configured()) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        configured = AiSettings.configured()
        depth = AiSettings.thinkingDepth   // 设置页改过要同步回来
        onPauseOrDispose { }
    }

    // 选文本文件（可以多选）：复制一份到 filesDir，对话里只显示文件名，发请求时才把内容带上
    val pickFile = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                var skipped = 0
                val added = mutableListOf<AiChat.FileRef>()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    uris.forEach { uri ->
                        val name = queryDisplayName(context, uri)
                        val bytes = runCatching {
                            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        }.getOrNull()
                        if (bytes == null || bytes.isEmpty() || bytes.size > 3 * 1024 * 1024) {
                            skipped++
                            return@forEach
                        }
                        // 二进制文件（图片 / pdf 之类）不当文本读
                        val head = bytes.copyOfRange(0, minOf(bytes.size, 4096))
                        if (head.any { it == 0.toByte() }) { skipped++; return@forEach }
                        val f = java.io.File(
                            context.filesDir,
                            "ai_file_${System.currentTimeMillis()}_${added.size}.txt",
                        )
                        f.writeBytes(bytes)
                        added += AiChat.FileRef(name, f.absolutePath, "text")
                    }
                }
                if (skipped > 0) tip = "有 $skipped 个文件不是纯文本（图片请用右边的图片按钮）"
                if (added.isNotEmpty()) attachments = attachments + added
                if (added.isNotEmpty() && attachments.size > 8) {
                    attachments = attachments.take(8)
                    tip = "一次最多带 8 个文件"
                }
            }
        }
    }

    // 选图片发给 AI 看（需要模型支持视觉）
    val pickImage = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val added = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val out = mutableListOf<AiChat.FileRef>()
                    uris.forEachIndexed { idx, uri ->
                        val raw = queryDisplayName(context, uri)
                        // 相册 Uri 的 DISPLAY_NAME 常常是一串数字，界面上不好看
                        val name = if (raw.isBlank() || raw.all { it.isDigit() }) {
                            "图片 ${attachments.size + idx + 1}"
                        } else raw
                        val f = java.io.File(context.filesDir, "ai_img_${System.currentTimeMillis()}_$idx.jpg")
                        val ok = runCatching {
                            val src = context.contentResolver.openInputStream(uri)?.use { input ->
                                android.graphics.BitmapFactory.decodeStream(input)
                            } ?: return@runCatching false
                            // 缩到长边 1536 再存：省流量也省 token
                            val scale = minOf(1f, 1536f / maxOf(src.width, src.height))
                            val dst = if (scale < 1f) {
                                android.graphics.Bitmap.createScaledBitmap(
                                    src,
                                    maxOf(1, (src.width * scale).toInt()),
                                    maxOf(1, (src.height * scale).toInt()),
                                    true,
                                )
                            } else src
                            java.io.FileOutputStream(f).use {
                                dst.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, it)
                            }
                            out += AiChat.FileRef(name, f.absolutePath, "image")
                            true
                        }.getOrDefault(false)
                        if (!ok) runCatching { f.delete() }
                    }
                    out
                }
                if (added.isNotEmpty()) attachments = attachments + added else tip = "这张图片读不出来"
            }
        }
    }

    fun persist() {
        if (sessionId.isBlank()) return
        AiChat.saveMessages(
            sessionId,
            messages.filter { !it.pending }.map {
                AiChat.Msg(
                    role = it.role,
                    content = it.content,
                    files = it.files,
                    toolName = it.toolName,
                    toolArgs = it.toolArgs,
                    toolStatus = it.toolStatus,
                    toolCallId = it.toolCallId,
                )
            },
        )
        sessions = AiChat.sessions()
    }

    fun startNewSession() {
        val s = AiChat.newSession()
        loadSession(s.id)
        sessions = AiChat.sessions()
    }

    fun switchSession(id: String) {
        if (id == sessionId) return
        AiChat.setActive(id)
        loadSession(id)
        sessions = AiChat.sessions()
    }

    fun systemWithTime(summary: String = "", externalTools: Boolean = false): String {
        val base = AiSettings.systemPrompt.trim()
        val summaryPart = summary.trim().takeIf { it.isNotBlank() }?.let {
            "此前对话摘要（完整历史仍保存在本地）：\n$it"
        }
        val now = java.time.LocalDateTime.now()
        val wd = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[now.dayOfWeek.value - 1]
        val stamp = now.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        // 时间放末尾（放最前面会破坏服务商的提示词缓存，省钱）
        val extra = "当前时间：$stamp $wd。" +
            "你可以用工具查看 / 新建 / 修改 / 删除待办、看专注统计，还能新建「AI 定时提醒」" +
            "（到点把你写的 prompt 发给 AI 生成通知）。" +
            "改或删之前先用 list_todos 拿到 id；删除会被用户确认一次，别重复尝试。" +
            "建一次性提醒时 date 要填准确日期（用上面这个当前时间算）。" +
            "回答直接写 Markdown 正文，不要把整段回答包在代码块里；代码块只在确实给代码时用。" +
            if (externalTools) "另外，你可以调用 ext_ 开头的本机工具（在 proot 里执行命令、读写文件、抓网页、搜索或通过 ADB 操控手机）。危险操作会先让用户确认；不要编造工具结果。" else ""
        val prompt = listOfNotNull(base.takeIf { it.isNotBlank() }, summaryPart).joinToString("\n\n")
        return if (prompt.isBlank()) extra else prompt + "\n\n" + extra
    }

    suspend fun askConfirm(summary: String, title: String = "AI 想改动你的待办"): Boolean {
        val d = CompletableDeferred<Boolean>()
        confirmReq = ToolConfirm(title, summary, d)
        val r = try {
            d.await()
        } catch (ce: kotlinx.coroutines.CancellationException) {
            confirmReq = null
            throw ce
        } catch (_: Throwable) {
            false
        }
        confirmReq = null
        return r
    }

    suspend fun prepareContext(): PreparedContext {
        // 工具卡片只用于展示/存档，不进入模型上下文
        val all = messages.filter { !it.pending && (it.role == "user" || it.role == "assistant") }
            .map { AiChat.Msg(it.role, it.content, it.files) }
        val stored = AiChat.find(sessionId)
        val plan = AiChat.contextPlan(
            messages = all,
            summary = stored?.summary.orEmpty(),
            summarizedMessages = stored?.summarizedMessages ?: 0,
        )
        var rollingSummary = stored?.summary.orEmpty()
        if (plan.toSummarize.isNotEmpty()) {
            var offset = 0
            while (offset < plan.toSummarize.size) {
                var end = offset
                var chars = 0
                while (end < plan.toSummarize.size &&
                    (end == offset || chars + plan.toSummarize[end].content.length <= AiChat.SUMMARY_BATCH_CHARS)
                ) {
                    chars += plan.toSummarize[end].content.length
                    end++
                }
                val batch = plan.toSummarize.subList(offset, end)
                val source = AiChat.summarySource(rollingSummary, batch)
                val next = AiClient.chat(
                    messages = listOf(AiClient.ChatMessage("user", source)),
                    systemPrompt = "你负责压缩一段聊天记录。请用中文写一份准确、紧凑的工作摘要，保留用户明确的需求、偏好、已做决定、关键事实、待办和未解决问题。不要编造，不要寒暄，不要丢掉数字、名称和限制条件。只输出摘要正文。",
                ).trim()
                if (next.isBlank()) error("模型没有返回上下文摘要")
                rollingSummary = next.take(AiChat.MAX_SUMMARY_CHARS)
                offset = end
            }
            AiChat.saveSummary(sessionId, rollingSummary, plan.summarizedMessages)
            trimNote = "已压缩最早的 ${plan.toSummarize.size} 条消息，完整记录仍保留"
        } else if (plan.hasSummary) {
            trimNote = "已使用会话摘要，完整记录仍保留"
        } else {
            trimNote = null
        }
        // 极端情况下摘要可能覆盖到不留剩余窗口（比如重新生成删掉最后一条），至少保留最后一条消息。
        val recent = if (plan.recent.isEmpty() && all.isNotEmpty()) all.takeLast(1) else plan.recent
        return PreparedContext(recent, rollingSummary, plan.toSummarize.size)
    }

    /** 更新/追加一张工具调用卡片。cardId 带本次请求前缀，避免和上一次调用的卡片撞。 */
    fun upsertToolCard(id: String, name: String, args: String, status: String, content: String? = null) {
        if (id.isBlank() || name.isBlank()) return
        val idx = messages.indexOfLast { it.role == "tool" && it.toolCallId == id }
        if (idx >= 0) {
            messages[idx] = messages[idx].copy(
                toolName = name,
                toolArgs = args,
                toolStatus = status,
                content = content ?: messages[idx].content,
            )
        } else {
            messages += Msg(
                role = "tool",
                content = content.orEmpty(),
                toolName = name,
                toolArgs = args,
                toolStatus = status,
                toolCallId = id,
            )
        }
    }

    /** 停止当前这一轮回复；已经跑过的工具卡片保留。 */
    fun stopReply() {
        replyJob?.cancel()
        replyJob = null
        sending = false
        streamingText = ""
        confirmReq?.let { it.deferred.complete(false) }
        confirmReq = null
        for (i in messages.indices) {
            val m = messages[i]
            if (m.role == "tool" && m.toolStatus in listOf("calling", "confirm", "running")) {
                messages[i] = m.copy(toolStatus = "stopped", content = m.content.ifBlank { "已停止" })
            }
        }
        persist()
    }

    fun requestReply() {
        sending = true
        streamingText = ""
        replyJob = scope.launch {
            var answer: String? = null
            var failure: String? = null
            val undos = mutableListOf<AiTools.Undo>()
            val requestTag = System.currentTimeMillis().toString(36)
            val requestStart = messages.size
            fun cardId(id: String) = "$requestTag:$id"
            try {
                val prepared = prepareContext()
                val externalTools = if (AiExternal.available && AiExternal.configured()) {
                    runCatching { AiExternal.listTools() }.getOrElse { e ->
                        extStatus = "本机工具桥：${e.message ?: "连接失败"}"
                        emptyList()
                    }
                } else emptyList()
                if (externalTools.isNotEmpty()) extStatus = "本机工具：${externalTools.size} 个"
                val toolSpecs = AiTools.specs() + externalTools.map {
                    AiTools.Spec(it.name, it.description, it.parameters)
                }
                // 把最近消息的附件展开成模型能看的内容：文本拼进正文，图片转 base64。
                val contextMessages = prepared.messages
                var turns: List<AiClient.ChatMessage> =
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        contextMessages.map { m ->
                            if (m.files.isEmpty()) {
                                AiClient.ChatMessage(m.role, m.content)
                            } else {
                                val sb = StringBuilder()
                                val imgs = mutableListOf<String>()
                                m.files.forEach { f ->
                                    if (f.kind == "image") {
                                        runCatching {
                                            val bytes = java.io.File(f.path).readBytes()
                                            "data:image/jpeg;base64," +
                                                android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                                        }.getOrNull()?.let { imgs += it }
                                    } else {
                                        val t = runCatching { java.io.File(f.path).readText() }.getOrNull()
                                        if (!t.isNullOrBlank()) {
                                            sb.append("【文件：${f.name}】\n")
                                                .append(t.take(MAX_ATTACH_CHARS))
                                                .append("\n【文件结束】\n")
                                        }
                                    }
                                }
                                sb.append(m.content)
                                AiClient.ChatMessage(m.role, sb.toString(), images = imgs)
                            }
                        }
                    }
                val sys = systemWithTime(prepared.summary, externalTools.isNotEmpty())
                // 只转发正文与工具调用；思考/推理块在 AiClient 里丢弃，不显示。
                val streamCallbacks = AiClient.StreamCallbacks(
                    onText = { delta ->
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
                            streamingText += delta
                        }
                    },
                    onToolCall = { id, name, args, _ ->
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
                            if (name.isNotBlank()) upsertToolCard(cardId(id), name, args, "calling")
                        }
                    },
                )
                var text = ""
                var round = 0
                while (true) {
                    val reply = AiClient.chatWithTools(
                        messages = turns,
                        systemPrompt = sys,
                        tools = toolSpecs,
                        stream = streamCallbacks,
                    )
                    if (reply.toolCalls.isEmpty()) {
                        text = reply.text
                        break
                    }
                    // 工具轮里模型可能先说了句过渡话；这里只保留工具卡片，最终回答在最后一轮流式显示。
                    streamingText = ""
                    turns = turns + AiClient.ChatMessage("assistant", reply.text, toolCalls = reply.toolCalls)
                    val results = mutableListOf<AiClient.ChatMessage>()
                    for (call in reply.toolCalls) {
                        val argsText = call.args.toString()
                        val cid = cardId(call.id)
                        upsertToolCard(cid, call.name, argsText, "calling")
                        var out: String
                        var uiText = ""
                        var uiStatus = "ok"
                        if (AiExternal.isExternal(call.name)) {
                            val meta = externalTools.firstOrNull { it.name == call.name }
                            val reason = AiExternal.dangerReason(call.name, call.args)
                            val needConfirm = meta?.danger == true || reason != null
                            val ok = if (needConfirm) {
                                upsertToolCard(cid, call.name, argsText, "confirm")
                                askConfirm(
                                    AiExternal.describe(call.name, call.args),
                                    "AI 想执行本机操作" + (reason?.let { "（$it）" } ?: ""),
                                )
                            } else true
                            if (!ok) {
                                out = org.json.JSONObject()
                                    .put("ok", false)
                                    .put("error", "用户取消了这一步，不要重复这个操作")
                                    .toString()
                                uiStatus = "denied"
                                uiText = "已取消，没有执行。"
                            } else {
                                upsertToolCard(cid, call.name, argsText, "running")
                                val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    runCatching { AiExternal.call(call.name, call.args) }
                                }
                                out = r.fold(
                                    { org.json.JSONObject().put("ok", true).put("content", it).toString() },
                                    { org.json.JSONObject().put("ok", false)
                                        .put("error", it.message ?: "本机工具执行失败").toString() },
                                )
                                uiStatus = if (r.isSuccess) "ok" else "error"
                                uiText = r.fold({ it }, { it.message ?: "执行失败" })
                            }
                        } else if (AiTools.needsConfirm(call.name)) {
                            val desc = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                AiTools.describe(call.name, call.args)
                            }
                            upsertToolCard(cid, call.name, argsText, "confirm")
                            val ok = askConfirm(desc)
                            if (!ok) {
                                out = org.json.JSONObject()
                                    .put("ok", false)
                                    .put("error", "用户取消了这一步，不要重复这个操作")
                                    .toString()
                                uiStatus = "denied"
                                uiText = "已取消，没有执行。"
                            } else {
                                upsertToolCard(cid, call.name, argsText, "running")
                                val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    runCatching { AiTools.execute(call.name, call.args) }
                                }
                                out = r.getOrNull()?.first ?: org.json.JSONObject()
                                    .put("ok", false).put("error", "执行失败").toString()
                                r.getOrNull()?.second?.let { undos += it }
                                uiStatus = if (r.isSuccess && r.getOrNull() != null) "ok" else "error"
                                uiText = r.getOrNull()?.first ?: r.exceptionOrNull()?.message ?: "执行失败"
                            }
                        } else {
                            upsertToolCard(cid, call.name, argsText, "running")
                            val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                runCatching { AiTools.execute(call.name, call.args) }
                            }
                            out = r.getOrNull()?.first ?: org.json.JSONObject()
                                .put("ok", false).put("error", "执行失败").toString()
                            r.getOrNull()?.second?.let { undos += it }
                            uiStatus = if (r.isSuccess && r.getOrNull() != null) "ok" else "error"
                            uiText = r.getOrNull()?.first ?: r.exceptionOrNull()?.message ?: "执行失败"
                        }
                        val shown = if (uiText.length > TOOL_CARD_MAX_CHARS) {
                            uiText.take(TOOL_CARD_MAX_CHARS) + "\n…（输出较长，已截断）"
                        } else uiText
                        upsertToolCard(cid, call.name, argsText, uiStatus, shown)
                        results += AiClient.ChatMessage("tool", out, toolCallId = call.id)
                    }
                    turns = turns + results
                    round++
                    val maxRounds = if (AiExternal.available && AiExternal.configured()) AiExternal.maxRounds else AiTools.MAX_ROUNDS
                    if (maxRounds > 0 && round >= maxRounds) {
                        // 不再把整轮进展丢掉：用现有工具结果让模型写一份阶段性总结。
                        val summaryPrompt = "本轮工具调用次数达到上限（$maxRounds 次）。请基于上面已有的工具结果，用中文简洁总结：已完成的进展、关键发现、下一步；不要编造，不要调用工具。"
                        val summaryTurns = turns +
                            AiClient.ChatMessage("assistant", "（本轮工具调用达到上限，下面转入总结。）") +
                            AiClient.ChatMessage("user", summaryPrompt)
                        val progress = runCatching {
                            AiClient.chat(messages = summaryTurns, systemPrompt = sys)
                        }.getOrNull()?.trim()
                        text = progress?.takeIf { it.isNotBlank() }
                            ?: "（这一轮工具步骤较多，先停一下。已执行的工具结果没有保存；你可以把当前进展告诉我，或说「继续」。）"
                        break
                    }
                }
                answer = text
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                failure = t.message ?: "出错了"
            }
            sending = false
            streamingText = ""
            if (failure != null) {
                // 中途失败时把仍在运行的工具卡片标成中断，避免保存一堆"运行中"
                for (i in requestStart until messages.size) {
                    val m = messages[i]
                    if (m.role == "tool" && m.toolStatus in listOf("calling", "confirm", "running")) {
                        messages[i] = m.copy(toolStatus = "error", content = "请求中断：${failure.take(200)}")
                    }
                }
                messages += Msg("assistant", failure)
            } else {
                messages += Msg("assistant", answer?.takeIf { it.isNotBlank() } ?: "（没返回内容）")
            }
            persist()
            if (undos.isNotEmpty() && failure == null) {
                val list = undos.toList()
                undoBar = UndoBar(list.joinToString("；") { it.message }) { list.forEach { it.run() } }
            }
            replyJob = null
        }
    }

    fun send(text: String) {
        if (text.isBlank() || sending) return
        messages += Msg("user", text.trim(), files = attachments)
        input = ""
        attachments = emptyList()
        persist()
        requestReply()
    }

    // 重新生成：把最后一条助手回复（以及它前面的工具卡片）拿掉，重发上一条用户消息
    fun regenerate() {
        if (sending) return
        while (messages.isNotEmpty() && messages.last().role != "user") {
            messages.removeAt(messages.size - 1)
        }
        if (messages.isEmpty()) return
        persist()
        requestReply()
    }

    // 消息、工具卡片或流式文字变化时滚到底（流式文字每 80 字触发一次，避免每个字都滚）
    LaunchedEffect(messages.size, messages.lastOrNull()?.content, streamingText.length / 80) {
        if (messages.isNotEmpty()) {
            if (sending) listState.scrollToItem(messages.size)
            else listState.animateScrollToItem(messages.size - 1)
        }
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
            IconButton(onClick = {
                if (!AiSettings.configured()) {
                    tip = "还没配置 AI 服务，先去右边设置里填一下；定时提醒要到点调 AI 写内容"
                } else {
                    showReminders = true
                }
            }) {
                Icon(Icons.Rounded.Alarm, contentDescription = "AI 定时提醒", tint = colorScheme.onBackground)
            }
            IconButton(onClick = { sessions = AiChat.sessions(); showSessions = true }) {
                Icon(Icons.Rounded.History, contentDescription = "对话记录", tint = colorScheme.onBackground)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = colorScheme.onBackground)
            }
        }

        if (trimNote != null || messages.isNotEmpty()) {
            val note = trimNote ?: "需要时自动压缩上下文"
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    note,
                    fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.clickable {
                        summaryText = AiChat.find(sessionId)?.summary?.takeIf { it.isNotBlank() }
                            ?: "当前会话还没有摘要。"
                    },
                )
                if (!sending && !compressing) {
                    TextButton(
                        text = "立即压缩",
                        onClick = {
                            if (!configured) {
                                tip = "还没配置 AI 服务，先去设置里填一下"
                            } else {
                                compressing = true
                                scope.launch {
                                    try {
                                        val result = prepareContext()
                                        tip = if (result.compressedCount > 0) {
                                            "已压缩 ${result.compressedCount} 条消息"
                                        } else {
                                            "当前没有需要压缩的旧消息"
                                        }
                                    } catch (t: Throwable) {
                                        tip = "上下文压缩失败：${t.message ?: "请稍后重试"}"
                                    } finally {
                                        compressing = false
                                    }
                                }
                            }
                        },
                        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
        if (extStatus.isNotBlank()) {
            Text(
                extStatus,
                fontSize = 10.sp,
                color = colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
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
                    val isLast = i == messages.size - 1
                    Bubble(
                        msg = m,
                        onImport = if (m.role == "assistant" && !m.pending) {
                            { tryImport(m.content) }
                        } else null,
                        onCopy = if (m.role == "assistant" && !m.pending) {
                            {
                                clipboard.setPrimaryClip(
                                    android.content.ClipData.newPlainText("ai", m.content)
                                )
                                android.widget.Toast.makeText(context, "已复制", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        } else null,
                        onRegenerate = if (isLast && m.role == "assistant" && !m.pending && !sending) {
                            { regenerate() }
                        } else null,
                    )
                }
                if (sending) {
                    item(key = "ai-streaming") {
                        if (streamingText.isNotBlank()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                com.yike.focus.ui.component.AiMarkdown(streamingText)
                            }
                        } else {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TypingDots()
                            }
                        }
                    }
                }
            }
        }

        // 10 秒撤销条：AI 动过待办后底部弹一条，可撤销、可关闭
        undoBar?.let { bar ->
            var left by remember(bar) { mutableIntStateOf(10) }
            LaunchedEffect(bar) {
                while (left > 0) {
                    kotlinx.coroutines.delay(1000)
                    left--
                }
                if (undoBar === bar) undoBar = null
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorScheme.surfaceContainer),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    bar.message,
                    fontSize = 12.sp,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                )
                Text(
                    "${left}s",
                    fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
                TextButton(
                    text = "撤销",
                    onClick = {
                        bar.undo()
                        undoBar = null
                    },
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
                TextButton(
                    text = "关闭",
                    onClick = { undoBar = null },
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColors(),
                )
            }
        }

        // 输入区（DS 风格：一个大圆角容器，底部一行放思考开关和发送）
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                if (attachments.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                        attachments.forEach { f ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    if (f.kind == "image") Icons.Rounded.Image else Icons.Rounded.AttachFile,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    f.name,
                                    fontSize = 12.sp,
                                    color = colorScheme.primary,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { attachments = attachments - f },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "移除",
                                        tint = colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    label = "随便问点什么",
                    useLabelAsPlaceholder = true,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 5,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 思考深度快捷开关：点一下在 关/低/中/高 之间切
                    val depthLabel = when (depth) {
                        0 -> "深度思考 关"
                        1 -> "深度思考 低"
                        2 -> "深度思考 中"
                        else -> "深度思考 高"
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (depth > 0) colorScheme.primary.copy(alpha = 0.12f)
                                else colorScheme.surfaceContainer
                            )
                            .clickable {
                                depth = (depth + 1) % 4
                                AiSettings.thinkingDepth = depth
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = if (depth > 0) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            depthLabel,
                            fontSize = 12.sp,
                            fontWeight = if (depth > 0) FontWeight.Medium else FontWeight.Normal,
                            color = if (depth > 0) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = {
                        pickFile.launch(
                            arrayOf("text/*", "text/plain", "text/markdown", "text/csv",
                                "application/json", "application/xml", "*/*")
                        )
                    }) {
                        Icon(
                            Icons.Rounded.AttachFile,
                            contentDescription = "发送文件",
                            tint = colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = {
                        pickImage.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    }) {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = "发送图片",
                            tint = colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (sending) {
                        TextButton(
                            text = "停止",
                            onClick = { stopReply() },
                            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                    val canSend = !sending && input.isNotBlank()
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) colorScheme.primary
                                else colorScheme.onSurfaceVariantSummary.copy(alpha = 0.22f)
                            )
                            .clickable(enabled = canSend) { send(input) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Send,
                            contentDescription = "发送",
                            tint = if (canSend) colorScheme.onPrimary else colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    confirmReq?.let { req ->
        ConfirmDialog(
            show = true,
            title = req.title,
            summary = req.summary,
            confirmText = "确认",
            dismissText = "不用",
            onConfirm = { req.deferred.complete(true) },
            onDismiss = { req.deferred.complete(false) },
        )
    }

    tip?.let { msg ->
        TipDialog(show = true, text = msg, onDismiss = { tip = null })
    }

    summaryText?.let { text ->
        TipDialog(
            show = true,
            text = "会话摘要\n\n$text",
            onDismiss = { summaryText = null },
        )
    }

    if (showReminders) {
        AiRemindersDialog(onDismiss = { showReminders = false })
    }

    if (showSessions) {
        SessionListDialog(
            sessions = sessions,
            activeId = sessionId,
            onDismiss = { showSessions = false },
            onPick = { switchSession(it); showSessions = false },
            onNew = { startNewSession(); showSessions = false },
            onRename = { renaming = it },
            onDelete = { deleting = it },
        )
    }

    renaming?.let { s ->
        InputDialog(
            show = true,
            title = "重命名对话",
            initial = s.title,
            onConfirm = { name ->
                AiChat.rename(s.id, name)
                sessions = AiChat.sessions()
                renaming = null
            },
            onDismiss = { renaming = null },
        )
    }

    deleting?.let { s ->
        ConfirmDialog(
            show = true,
            title = "删除对话",
            summary = "删除「${s.title}」？里面的聊天记录会一起删掉。",
            confirmText = "删除",
            onConfirm = {
                AiChat.delete(s.id)
                sessions = AiChat.sessions()
                if (s.id == sessionId) {
                    val next = AiChat.sessions().firstOrNull()
                    if (next != null) loadSession(next.id) else startNewSession()
                }
                deleting = null
            },
            onDismiss = { deleting = null },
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
private fun Bubble(
    msg: Msg,
    onImport: (() -> Unit)?,
    onCopy: (() -> Unit)?,
    onRegenerate: (() -> Unit)?,
) {
    if (msg.role == "tool") {
        ToolCallCard(msg)
        return
    }
    if (msg.role == "user") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Column(horizontalAlignment = Alignment.End) {
                // 附件只显示文件名，不把内容铺在消息里
                msg.files.forEach { f ->
                    Row(
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colorScheme.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (f.kind == "image") Icons.Rounded.Image else Icons.Rounded.AttachFile,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            f.name,
                            fontSize = 12.sp,
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 200.dp),
                        )
                    }
                }
                if (msg.content.isNotBlank()) {
                    // 长按可以选中文字
                    SelectionContainer {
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
                }
            }
        }
    } else {
        // DS 风格：助手回复直接铺文字，不套气泡
        Column(modifier = Modifier.fillMaxWidth()) {
            if (msg.pending) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TypingDots()
                }
            } else {
                // 轻量 Markdown 渲染（标题 / 代码块 / 列表 / 粗体…）
                com.yike.focus.ui.component.AiMarkdown(msg.content)
                // 待办导入：独立的实心主色按钮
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
                // 底部操作：复制 / 重新生成（图标，跟 DS 一样）
                if (onCopy != null || onRegenerate != null) {
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onCopy != null) {
                            IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "复制",
                                    tint = colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                        if (onRegenerate != null) {
                            IconButton(onClick = onRegenerate, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "重新生成",
                                    tint = colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 工具调用卡片：运行状态、参数摘要和输出记录（可展开） */
@Composable
private fun ToolCallCard(msg: Msg) {
    var expanded by remember(msg.toolCallId) { mutableStateOf(false) }
    val statusText = when (msg.toolStatus) {
        "calling" -> "调用中…"
        "confirm" -> "等待确认"
        "running" -> "运行中…"
        "ok" -> "完成"
        "error" -> "失败"
        "denied" -> "已取消"
        "stopped" -> "已停止"
        else -> ""
    }
    val statusColor = when (msg.toolStatus) {
        "error" -> colorScheme.error
        "denied" -> colorScheme.onSurfaceVariantSummary
        else -> colorScheme.primary
    }
    val args = toolArgSummary(msg.toolName, msg.toolArgs)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colorScheme.surfaceContainer)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.Build,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                msg.toolName,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            if (statusText.isNotBlank()) {
                Text(statusText, fontSize = 11.sp, color = statusColor)
            }
        }
        if (args.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                args,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = colorScheme.onSurfaceVariantSummary,
                maxLines = if (expanded) 8 else 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
        if (msg.content.isNotBlank()) {
            Spacer(Modifier.height(5.dp))
            Text(
                msg.content,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = colorScheme.onSurfaceVariantSummary,
                maxLines = if (expanded) Int.MAX_VALUE else 4,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            if (msg.content.length > 150 || msg.content.count { it == '\n' } > 3) {
                TextButton(
                    text = if (expanded) "收起" else "查看输出",
                    onClick = { expanded = !expanded },
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

/** 工具参数里最适合给用户看的一行 */
private fun toolArgSummary(name: String, args: String): String {
    if (args.isBlank()) return ""
    val o = runCatching { org.json.JSONObject(args) }.getOrNull() ?: return args.take(600)
    val raw = when (name) {
        "ext_bash", "ext_phone_adb" -> o.optString("command")
        "ext_read_file", "ext_write_file", "ext_replace_in_file", "ext_list_dir", "ext_glob" ->
            o.optString("path").ifBlank { o.optString("pattern") }
        "ext_grep" -> o.optString("pattern")
        "ext_web_fetch" -> o.optString("url")
        "ext_web_search" -> o.optString("query")
        "list_todos" -> o.optString("filter")
        "create_todo" -> o.optString("title")
        "update_todo" -> listOf(o.optString("id"), o.optString("title")).filter { it.isNotBlank() }.joinToString(" ")
        "delete_todo" -> o.optString("id")
        "query_stats" -> "最近 " + o.optString("days").ifBlank { "7" } + " 天"
        "create_reminder" -> o.optString("name")
        "delete_reminder" -> o.optString("id")
        else -> ""
    }
    return raw.ifBlank { args }.take(600)
}

/** DS 那种三个跳动的点，比「思考中…」文字轻 */
@Composable
private fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "dots")
    Row(
        modifier = Modifier.padding(start = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(0, 1, 2).forEach { i ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 600, delayMillis = i * 120),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "dot$i",
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(colorScheme.onSurfaceVariantSummary.copy(alpha = alpha)),
            )
        }
    }
}


/** 会话列表：新建 / 切换 / 重命名 / 删除（每行有显式小按钮，不靠长按） */
@Composable
private fun SessionListDialog(
    sessions: List<AiChat.Session>,
    activeId: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    onNew: () -> Unit,
    onRename: (AiChat.Session) -> Unit,
    onDelete: (AiChat.Session) -> Unit,
) {
    OverlayDialog(
        show = true,
        title = "对话记录",
        summary = "共 ${sessions.size} 个对话，点一条切换",
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                text = "＋ 新建对话",
                onClick = onNew,
                modifier = Modifier.fillMaxWidth(),
                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
            )
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                items(sessions.size) { i ->
                    val sess = sessions[i]
                    val active = sess.id == activeId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPick(sess.id) }
                            .padding(start = 8.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                sess.title,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                                color = if (active) colorScheme.primary else colorScheme.onSurface,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            Text(
                                "${sess.messages.size} 条 · ${sessionTime(sess.updatedAt)}",
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        IconButton(onClick = { onRename(sess) }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "重命名",
                                tint = colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        IconButton(onClick = { onDelete(sess) }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "删除",
                                tint = colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun sessionTime(ts: Long): String {
    if (ts <= 0) return ""
    val zdt = java.time.Instant.ofEpochMilli(ts).atZone(java.time.ZoneId.systemDefault())
    return if (zdt.toLocalDate() == java.time.LocalDate.now()) {
        zdt.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
    } else {
        zdt.format(java.time.format.DateTimeFormatter.ofPattern("M月d日"))
    }
}


/** 取系统文件选择返回的显示名 */
private fun queryDisplayName(context: android.content.Context, uri: Uri): String =
    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(c.getColumnIndexOrThrow(android.provider.OpenableColumns.DISPLAY_NAME)) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "文件"
