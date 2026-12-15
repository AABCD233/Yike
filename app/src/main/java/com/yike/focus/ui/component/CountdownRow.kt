package com.yike.focus.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.Countdown
import com.yike.focus.data.Countdowns
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** 待办页顶部的倒计时卡片，点一下可编辑 */
@Composable
fun CountdownRow(onChanged: () -> Unit) {
    val list = remember(Countdowns.version.value) { Countdowns.all() }
    var editing by remember { mutableStateOf<Countdown?>(null) }
    var creating by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        list.forEach { item ->
            val days = item.daysLeft()
            Card(
                modifier = Modifier.width(132.dp),
                onClick = { editing = item },
                showIndication = true,
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(item.title, fontSize = 13.sp, color = colorScheme.onSurface, maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        when {
                            days > 0 -> "还有 $days 天"
                            days == 0L -> "就是今天"
                            else -> "已过去 ${-days} 天"
                        },
                        fontSize = 15.sp,
                        color = if (days in 0..3) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
        Card(
            modifier = Modifier.width(92.dp),
            onClick = { creating = true },
            showIndication = true,
        ) {
            Box(modifier = Modifier.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                Text("+ 倒计时", fontSize = 12.sp, color = colorScheme.primary)
            }
        }
    }

    val target = editing
    if (creating || target != null) {
        CountdownEditor(
            initial = target,
            onDismiss = { creating = false; editing = null },
            onSave = { item ->
                Countdowns.upsert(item)
                creating = false
                editing = null
                onChanged()
            },
            onDelete = {
                target?.let { Countdowns.delete(it.id) }
                creating = false
                editing = null
                onChanged()
            },
        )
    }
}

@Composable
private fun CountdownEditor(
    initial: Countdown?,
    onDismiss: () -> Unit,
    onSave: (Countdown) -> Unit,
    onDelete: () -> Unit,
) {
    // 必须按 initial.id 做 key：不然编辑下一条时会沿用上一条的标题/日期
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var date by remember(initial?.id) {
        mutableStateOf(initial?.date ?: java.time.LocalDate.now().plusDays(30).toString())
    }

    OverlayDialog(
        show = true,
        title = if (initial == null) "添加倒计时" else "编辑倒计时",
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Text("名称，比如「期末考试」", fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(10.dp))
            TextField(
                value = date,
                onValueChange = { date = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(7L to "+7 天", 30L to "+30 天", 100L to "+100 天").forEach { (days, label) ->
                    val selected = date == java.time.LocalDate.now().plusDays(days).toString()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh)
                            .clickable { date = java.time.LocalDate.now().plusDays(days).toString() }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) { Text(label, fontSize = 11.sp, color = colorScheme.onSurface) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                if (initial != null) {
                    TextButton(text = "删除", onClick = onDelete, modifier = Modifier.weight(1f))
                } else {
                    TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f))
                }
                TextButton(
                    text = "保存",
                    onClick = {
                        if (title.isNotBlank() && date.isNotBlank()) {
                            onSave(Countdown(initial?.id ?: 0L, title.trim(), date.trim()))
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
