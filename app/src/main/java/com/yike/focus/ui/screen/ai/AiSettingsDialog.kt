package com.yike.focus.ui.screen.ai

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.AiClient
import com.yike.focus.data.AiSettings
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** AI 服务设置：OpenAI 兼容格式，填 Base URL / 模型 / Key，测试连接 + 保存 */
@Composable
fun AiSettingsDialog(onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var baseUrl by remember { mutableStateOf(AiSettings.baseUrl) }
    var model by remember { mutableStateOf(AiSettings.model) }
    var apiKey by remember { mutableStateOf(AiSettings.apiKey) }
    var testing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var resultError by remember { mutableStateOf(false) }

    fun persist() {
        AiSettings.baseUrl = baseUrl
        AiSettings.model = model
        AiSettings.apiKey = apiKey
    }

    OverlayDialog(
        show = true,
        title = "AI 助手服务设置",
        summary = "支持 OpenAI 兼容格式：DeepSeek、Kimi、通义千问等",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            Field(
                label = "Base URL",
                value = baseUrl,
                placeholder = "https://api.deepseek.com/v1",
                onChange = { baseUrl = it },
            )
            Field(
                label = "模型名称",
                value = model,
                placeholder = "deepseek-chat",
                onChange = { model = it },
            )
            Field(
                label = "API Key",
                value = apiKey,
                placeholder = "sk-…",
                secret = true,
                onChange = { apiKey = it },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Key 只存在这台手机上，只会发给你自己填的服务商。",
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
            result?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    it,
                    fontSize = 12.sp,
                    color = if (resultError) androidx.compose.ui.graphics.Color(0xFFC8432B)
                    else colorScheme.primary,
                )
            }
        }
        // 按钮固定在内容外层，不随滚动走
        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                text = if (testing) "测试中…" else "测试连接",
                enabled = !testing && baseUrl.isNotBlank() && model.isNotBlank() && apiKey.isNotBlank(),
                onClick = {
                    persist()
                    testing = true
                    result = null
                    scope.launch {
                        val r = runCatching { AiClient.testConnection() }
                        testing = false
                        resultError = r.isFailure
                        result = r.fold({ "连接正常" }, { it.message ?: "连接失败" })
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
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    placeholder: String,
    secret: Boolean = false,
    onChange: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Text(label, fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
        Spacer(Modifier.height(4.dp))
        TextField(
            value = value,
            onValueChange = onChange,
            label = if (value.isBlank()) placeholder else label,
            useLabelAsPlaceholder = true,
            singleLine = true,
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
