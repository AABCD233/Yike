package com.yike.focus.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.TodoTxt
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/** todo.txt 导入预览：默认勾选未完成项，可逐条取消 */
@Composable
fun TodoTxtImportDialog(
    items: List<TodoTxt.Item>,
    onDismiss: () -> Unit,
    onImport: (List<TodoTxt.Item>) -> Unit,
) {
    val selected = remember(items) {
        mutableStateListOf<Boolean>().apply {
            items.forEach { add(!it.completed) }
        }
    }
    val count = selected.count { it }
    // 对话框内容区在平板上会被裁到窗口 2/3 高，条目一多就把按钮挤出去了。
    // 列表高度按屏幕比例封顶，按钮始终留在可见区域。
    val screenH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
    val listMax = (screenH * 0.32f).coerceIn(180.dp, 360.dp)

    OverlayDialog(
        show = true,
        title = "导入 todo.txt",
        summary = "共 ${items.size} 条，已选 $count 条（默认跳过已完成）",
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = listMax)) {
                items(items.size) { index ->
                    val item = items[index]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selected[index] = !selected[index] }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (selected[index]) "✓" else "○",
                            fontSize = 16.sp,
                            color = if (selected[index]) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.width(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                buildString {
                                    append(com.yike.focus.ui.screen.todo.quadrantNames[item.quadrant])
                                    item.project?.let { append(" · ").append(it) }
                                    append(" · ${item.durationMin} 分钟")
                                    if (item.completed) append(" · 已完成")
                                },
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = if (count == items.size) "全不选" else "全选",
                    onClick = {
                        val target = count != items.size
                        for (i in selected.indices) selected[i] = target
                    },
                    modifier = Modifier.weight(1f),
                )
                TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f))
                TextButton(
                    text = "导入 $count",
                    onClick = {
                        onImport(items.filterIndexed { i, _ -> selected[i] })
                    },
                    enabled = count > 0,
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
