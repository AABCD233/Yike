package com.yike.focus.ui.screen.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import com.yike.focus.ui.component.miuix.ConfirmDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.BuildConfig
import com.yike.focus.data.AiClient
import com.yike.focus.data.AiSettings
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

private val ERROR_RED = Color(0xFFC8432B)

/** AI 服务设置（整页）：协议 / Base URL / 模型 / Key / 人格提示词 */
@Composable
fun AiSettingsScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var protocol by remember { mutableStateOf(AiSettings.protocol) }
    var baseUrl by remember { mutableStateOf(AiSettings.baseUrl) }
    var model by remember { mutableStateOf(AiSettings.model) }
    var apiKey by remember { mutableStateOf(AiSettings.apiKey) }
    var prompt by remember { mutableStateOf(AiSettings.systemPrompt) }
    var promptIsDefault by remember { mutableStateOf(AiSettings.systemPromptIsDefault()) }
    var depth by remember { mutableStateOf(AiSettings.thinkingDepth) }
    var models by remember { mutableStateOf<List<String>?>(null) }
    var fetching by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var tip by remember { mutableStateOf<String?>(null) }
    var tipError by remember { mutableStateOf(false) }
    var profiles by remember { mutableStateOf(AiSettings.profiles()) }
    var activeId by remember { mutableStateOf(AiSettings.activeId) }
    var profName by remember { mutableStateOf(AiSettings.active().name) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun persist() {
        AiSettings.protocol = protocol
        AiSettings.baseUrl = baseUrl
        AiSettings.model = model
        AiSettings.apiKey = apiKey
        AiSettings.thinkingDepth = depth
        if (prompt == AiSettings.defaultSystemPrompt) AiSettings.resetSystemPrompt()
        else AiSettings.systemPrompt = prompt
        baseUrl = AiSettings.baseUrl   // 回填补全后的地址（自动补 /v1）
        promptIsDefault = AiSettings.systemPromptIsDefault()
        val cur = AiSettings.active()
        AiSettings.save(cur.copy(name = profName.trim().ifBlank { cur.name }))
        profiles = AiSettings.profiles()
        profName = AiSettings.active().name
    }

    /** 把当前配置的值填进页面状态（切换配置 / 新建 / 删除后都用它） */
    fun applyActive() {
        val p = AiSettings.active()
        activeId = p.id
        profName = p.name
        protocol = p.protocol
        baseUrl = p.baseUrl
        model = p.model
        apiKey = p.apiKey
        prompt = p.systemPrompt
        promptIsDefault = AiSettings.systemPromptIsDefault()
        depth = p.thinkingDepth
        models = null
        profiles = AiSettings.profiles()
    }

    /** 切换配置前先把当前编辑内容存下来，再读另一套 */
    fun switchTo(id: String) {
        persist()
        AiSettings.activeId = id
        applyActive()
        tip = null
    }

    fun reloadActive() = applyActive()

    fun showTip(text: String, error: Boolean) {
        tip = text
        tipError = error
    }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                persist() // 返回时也算保存，省得用户忘了点
                onBack()
            }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = colorScheme.onBackground)
            }
            Text("AI 助手设置", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            // 配置文件：可以存好几套 API + 提示词，切换用，不用删了重填
            Text("配置文件", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                profiles.forEach { p ->
                    ProfileChip(
                        name = p.name,
                        selected = p.id == activeId,
                        onClick = { if (p.id != activeId) switchTo(p.id) },
                    )
                    Spacer(Modifier.width(8.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = "新建",
                    onClick = {
                        persist()
                        AiSettings.newProfile()
                        reloadActive()
                        showTip("已新建配置，填好点保存", false)
                    },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "复制当前",
                    onClick = {
                        persist()
                        AiSettings.duplicateActive()
                        reloadActive()
                        showTip("已复制当前配置", false)
                    },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "删除",
                    enabled = profiles.size > 1,
                    onClick = { confirmDelete = true },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text("配置名称", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(4.dp))
            TextField(
                value = profName,
                onValueChange = { profName = it },
                label = "比如：DeepSeek / 学校账号",
                useLabelAsPlaceholder = profName.isBlank(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(16.dp))
            // 协议
            Text("接口协议格式", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                ProtocolOption(
                    label = "OpenAI 兼容",
                    selected = protocol == AiSettings.PROTOCOL_OPENAI,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        protocol = AiSettings.PROTOCOL_OPENAI
                        models = null
                    },
                )
                Spacer(Modifier.width(8.dp))
                ProtocolOption(
                    label = "Claude",
                    selected = protocol == AiSettings.PROTOCOL_ANTHROPIC,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        protocol = AiSettings.PROTOCOL_ANTHROPIC
                        models = null
                    },
                )
                Spacer(Modifier.width(8.dp))
                ProtocolOption(
                    label = "Responses",
                    selected = protocol == AiSettings.PROTOCOL_RESPONSES,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        protocol = AiSettings.PROTOCOL_RESPONSES
                        models = null
                    },
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                when (protocol) {
                    AiSettings.PROTOCOL_ANTHROPIC ->
                        "Claude 官方接口，Base URL 填 https://api.anthropic.com/v1，Key 形如 sk-ant-"
                    AiSettings.PROTOCOL_RESPONSES ->
                        "Codex 风格的 /responses 接口（只走流式），Base URL 填到 /v1 就行，请求会自动走 /responses"
                    else ->
                        "DeepSeek、Kimi、通义千问等绝大多数服务都用这个"
                },
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )

            Spacer(Modifier.height(14.dp))
            // Base URL
            Text("API 服务地址 Base URL", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(4.dp))
            TextField(
                value = baseUrl,
                onValueChange = { baseUrl = it; models = null },
                label = "https://api.deepseek.com/v1",
                useLabelAsPlaceholder = baseUrl.isBlank(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "只写域名也行，保存时自动补 /v1",
                fontSize = 11.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )

            Spacer(Modifier.height(14.dp))
            // 模型
            Text("模型名称", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = model,
                    onValueChange = { model = it },
                    label = when (protocol) {
                        AiSettings.PROTOCOL_ANTHROPIC -> "claude-sonnet-4-5"
                        AiSettings.PROTOCOL_RESPONSES -> "gpt-6.1-sol"
                        else -> "deepseek-chat"
                    },
                    useLabelAsPlaceholder = model.isBlank(),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                TextButton(
                    text = if (fetching) "获取中…" else "获取模型",
                    enabled = !fetching && baseUrl.isNotBlank() && apiKey.isNotBlank(),
                    onClick = {
                        // 先按当前填的内容存一下，再去拉列表
                        AiSettings.protocol = protocol
                        AiSettings.baseUrl = baseUrl
                        AiSettings.apiKey = apiKey
                        fetching = true
                        scope.launch {
                            val r = runCatching { AiClient.listModels() }
                            fetching = false
                            r.onSuccess { models = it }
                                .onFailure { models = null; showTip(it.message ?: "获取失败", true) }
                        }
                    },
                )
            }
            models?.let { list ->
                Spacer(Modifier.height(6.dp))
                Text(
                    "点一个填入（共 ${list.size} 个）",
                    fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
                list.take(40).forEach { id ->
                    val picked = id == model
                    Text(
                        id,
                        fontSize = 13.sp,
                        fontWeight = if (picked) FontWeight.Medium else FontWeight.Normal,
                        color = if (picked) colorScheme.primary else colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                model = id
                                models = null
                            }
                            .padding(horizontal = 8.dp, vertical = 9.dp),
                    )
                }
                if (list.size > 40) {
                    Text(
                        "还有 ${list.size - 40} 个没显示，直接手填也行",
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            // 思考深度
            Text("思考深度", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("关闭", "低", "中", "高").forEachIndexed { i, label ->
                    if (i > 0) Spacer(Modifier.width(6.dp))
                    ProtocolOption(
                        label = label,
                        selected = depth == i,
                        modifier = Modifier.weight(1f),
                        onClick = { depth = i },
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "开得越高思考越久、越慢。部分服务商不支持这个参数，会被忽略。",
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )

            Spacer(Modifier.height(14.dp))
            // Key
            Text("API 密钥（API Key）", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(4.dp))
            TextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = "sk-…",
                useLabelAsPlaceholder = apiKey.isBlank(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Key 只存在这台手机上，只会发给你自己填的服务商。",
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )

            Spacer(Modifier.height(16.dp))
            // 人格提示词
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("人格提示词（System Prompt）", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                Spacer(Modifier.weight(1f))
                TextButton(
                    text = "恢复默认",
                    enabled = !promptIsDefault && prompt != AiSettings.defaultSystemPrompt,
                    onClick = {
                        prompt = AiSettings.defaultSystemPrompt
                        promptIsDefault = true
                        showTip("已恢复默认提示词", false)
                    },
                )
            }
            TextField(
                value = prompt,
                onValueChange = {
                    prompt = it
                    promptIsDefault = it == AiSettings.defaultSystemPrompt
                },
                label = "",
                minLines = 6,
                maxLines = 14,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (promptIsDefault) "当前是默认提示词。改完点保存生效。"
                else "已修改。点「恢复默认」可以回到默认提示词。",
                fontSize = 11.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )

            Spacer(Modifier.height(16.dp))
            // 操作
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = if (testing) "测试中…" else "测试连接",
                    enabled = !testing && baseUrl.isNotBlank() && model.isNotBlank() && apiKey.isNotBlank(),
                    onClick = {
                        persist()
                        testing = true
                        tip = null
                        scope.launch {
                            val r = runCatching { AiClient.testConnection() }
                            testing = false
                            showTip(r.fold({ "连接正常" }, { it.message ?: "连接失败" }), r.isFailure)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                TextButton(
                    text = "保存",
                    enabled = !testing,
                    onClick = {
                        persist()
                        models = null
                        showTip("已保存", false)
                    },
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
            tip?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    it,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = if (tipError) ERROR_RED else colorScheme.primary,
                )
            }
            if (BuildConfig.PRIVATE_AGENT) {
                AiPrivateAgentSection()
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        val name = profiles.firstOrNull { it.id == activeId }?.name ?: "这套配置"
        ConfirmDialog(
            show = true,
            title = "删除配置",
            summary = "删除「$name」？里面的地址、密钥和提示词都会一起删掉。",
            confirmText = "删除",
            onConfirm = {
                confirmDelete = false
                AiSettings.delete(activeId)
                reloadActive()
                showTip("已删除", false)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun ProfileChip(name: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        name,
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) colorScheme.primary.copy(alpha = 0.12f)
                else colorScheme.surfaceContainer
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

@Composable
private fun ProtocolOption(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Text(
        label,
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) colorScheme.primary.copy(alpha = 0.12f)
                else colorScheme.surfaceContainer
            )
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
    )
}
