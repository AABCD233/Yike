package com.yike.focus.ui.screen.ai

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.BuildConfig
import com.yike.focus.data.AiExternal
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** 私人构建才显示：本机工具桥设置（正式 release 不显示） */
@Composable
fun AiPrivateAgentSection() {
    if (!BuildConfig.PRIVATE_AGENT) return
    var enabled by remember { mutableStateOf(AiExternal.enabled) }
    var url by remember { mutableStateOf(AiExternal.baseUrl) }
    var token by remember { mutableStateOf(AiExternal.token) }
    var maxRounds by remember { mutableStateOf(AiExternal.maxRounds.toString()) }
    var testing by remember { mutableStateOf(false) }
    var tip by remember { mutableStateOf<String?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(20.dp))
        Text(
            "本机工具（私人构建）",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "让一刻的 AI 自己调用本机 proot 里的命令、文件、网页工具；正式发版不包含这个入口。",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("启用本机工具", fontSize = 13.sp, color = colorScheme.onSurface)
            Spacer(Modifier.weight(1f))
            Switch(
                checked = enabled,
                onCheckedChange = {
                    enabled = it
                    AiExternal.enabled = it
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        Text("工具桥地址", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
        Spacer(Modifier.height(4.dp))
        TextField(
            value = url,
            onValueChange = { url = it },
            label = AiExternal.DEFAULT_URL,
            useLabelAsPlaceholder = url.isBlank(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Text("访问令牌", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
        Spacer(Modifier.height(4.dp))
        TextField(
            value = token,
            onValueChange = { token = it },
            label = "bridge token",
            useLabelAsPlaceholder = token.isBlank(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "令牌保存在本机；桥接服务只在 127.0.0.1 监听。",
            fontSize = 11.sp,
            color = colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(10.dp))
        Text("每轮最多工具次数（0=不限制，默认 40）", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
        Spacer(Modifier.height(4.dp))
        TextField(
            value = maxRounds,
            onValueChange = { maxRounds = it.filter { c -> c.isDigit() }.take(3) },
            label = "40",
            useLabelAsPlaceholder = maxRounds.isBlank(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "填 0 不限制；不限制时模型若反复调用工具会一直耗额度，回复中可以点「停止」。到上限时会先让模型总结当前进展。",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                text = if (testing) "测试中…" else "测试连接",
                enabled = !testing && token.isNotBlank(),
                onClick = {
                    AiExternal.baseUrl = url
                    AiExternal.token = token
                    AiExternal.maxRounds = maxRounds.toIntOrNull() ?: AiExternal.DEFAULT_MAX_ROUNDS
                    testing = true
                    tip = null
                    scope.launch {
                        val r = runCatching { AiExternal.listTools() }
                        testing = false
                        tip = r.fold(
                            { "连接正常，可用工具 ${it.size} 个" },
                            { it.message ?: "连接失败" },
                        )
                        if (r.isSuccess) AiExternal.enabled = enabled
                    }
                },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            TextButton(
                text = "保存本机工具设置",
                onClick = {
                    AiExternal.baseUrl = url
                    AiExternal.token = token
                    AiExternal.enabled = enabled
                    AiExternal.maxRounds = maxRounds.toIntOrNull() ?: AiExternal.DEFAULT_MAX_ROUNDS
                    maxRounds = AiExternal.maxRounds.toString()
                    tip = "已保存"
                },
                modifier = Modifier.weight(1f),
                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
            )
        }
        tip?.let {
            Spacer(Modifier.height(4.dp))
            Text(
                it,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = colorScheme.primary,
            )
        }
    }
}
