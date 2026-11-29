package com.yike.focus.ui.screen.lock

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yike.focus.ui.MainActivity
import com.yike.focus.ui.component.miuix.ConfirmDialog
import com.yike.focus.ui.theme.TemplateTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** 锁机结束的弹窗页（单独一个透明 Activity，保证能用 Miuix 样式） */
class LockFinishActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TemplateTheme { LockFinishContent(onDone = { close() }) }
        }
    }

    private fun close() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
        finish()
    }
}

@Composable
private fun LockFinishContent(onDone: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.surface.copy(alpha = 0.001f))
            .padding(24.dp),
    )
    ConfirmDialog(
        show = true,
        title = "锁机结束",
        summary = "时间到了，可以拿起手机了。",
        confirmText = "好",
        dismissText = null,
        onConfirm = onDone,
        onDismiss = onDone,
    )
}
