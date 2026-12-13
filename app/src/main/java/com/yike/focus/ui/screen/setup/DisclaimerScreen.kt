package com.yike.focus.ui.screen.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.R
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** 第一次安装时的免责声明页 */
@Composable
fun DisclaimerScreen(onAccept: () -> Unit, onReject: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(com.yike.focus.ui.theme.tpPageBg())
            .padding(20.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.disclaimer_title), fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        Spacer(Modifier.height(16.dp))
        Card(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                Text(
                    stringResource(R.string.disclaimer_about),
                    fontSize = 13.sp,
                    color = colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.disclaimer_ai_generated),
                    fontSize = 13.sp,
                    color = colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.disclaimer_contact),
                    fontSize = 13.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                text = stringResource(R.string.disclaimer_reject),
                onClick = onReject,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = stringResource(R.string.disclaimer_accept),
                onClick = onAccept,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}
