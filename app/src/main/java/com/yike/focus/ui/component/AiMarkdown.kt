package com.yike.focus.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/**
 * 聊天用的轻量 Markdown 渲染（不引 WebView，不卡）：
 * 支持 # 标题、``` 代码块、- / 1. 列表、> 引用，以及 **粗体** *斜体* `行内代码` ~~删除线~~。
 * 认不出来的一律按纯文本显示。
 */
private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Code(val text: String) : MdBlock
    data class Bullet(val text: String) : MdBlock
    data class Numbered(val index: String, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
}

private val ORDERED = Regex("""^(\d+)[.、)]\s+(.*)$""")

private fun parseBlocks(src: String): List<MdBlock> {
    val lines = src.replace("\r\n", "\n").split('\n')
    val out = mutableListOf<MdBlock>()
    val para = StringBuilder()
    fun flushPara() {
        if (para.isNotBlank()) out += MdBlock.Paragraph(para.toString().trim())
        para.setLength(0)
    }
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        when {
            trimmed.startsWith("```") -> {
                flushPara()
                val sb = StringBuilder()
                i++
                // 结束标记必须是单独一行 ```（后面不能再有语言名），
                // 否则像 ```python 这种开头会被当成结束，代码块会被劈成两半
                while (i < lines.size) {
                    val t = lines[i].trim()
                    if (t.startsWith("```") && t.removePrefix("```").isBlank()) break
                    sb.append(lines[i]).append('\n')
                    i++
                }
                out += MdBlock.Code(sb.toString().trimEnd())
            }
            trimmed.isEmpty() -> flushPara()
            trimmed.startsWith("#") -> {
                flushPara()
                val level = trimmed.takeWhile { it == '#' }.length.coerceAtMost(3)
                if (level in 1..3 && trimmed.length > level && trimmed[level] == ' ') {
                    out += MdBlock.Heading(level, trimmed.substring(level + 1).trim())
                } else para.append(line).append('\n')
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                flushPara(); out += MdBlock.Bullet(trimmed.substring(2).trim())
            }
            ORDERED.matches(trimmed) -> {
                flushPara()
                val m = ORDERED.find(trimmed)!!
                out += MdBlock.Numbered(m.groupValues[1], m.groupValues[2].trim())
            }
            trimmed.startsWith("> ") -> { flushPara(); out += MdBlock.Quote(trimmed.removePrefix("> ").trim()) }
            else -> para.append(line).append('\n')
        }
        i++
    }
    flushPara()
    return out
}

private val INLINE = Regex("""\*\*(.+?)\*\*|__(.+?)__|`([^`]+)`|~~(.+?)~~|\[(.+?)]\((.+?)\)|\*(.+?)\*|_(.+?)_""")

private fun inline(src: String, linkColor: androidx.compose.ui.graphics.Color): AnnotatedString = buildAnnotatedString {
    var last = 0
    INLINE.findAll(src).forEach { m ->
        append(src.substring(last, m.range.first))
        val g = m.groupValues
        when {
            g[1].isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(g[1]) }
            g[2].isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(g[2]) }
            g[3].isNotEmpty() -> withStyle(
                SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            ) { append(g[3]) }
            g[4].isNotEmpty() -> withStyle(
                SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough)
            ) { append(g[4]) }
            g[5].isNotEmpty() -> withStyle(
                SpanStyle(
                    color = linkColor,
                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                )
            ) { append(g[5]); append("（${g[6]}）") }
            g[7].isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(g[7]) }
            g[8].isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(g[8]) }
            else -> append(m.value)
        }
        last = m.range.last + 1
    }
    append(src.substring(last))
}

@Composable
fun AiMarkdown(text: String, modifier: Modifier = Modifier) {
    val blocks = remember(text) { parseBlocks(text) }
    Column(modifier = modifier) {
        blocks.forEachIndexed { idx, b ->
            when (b) {
                is MdBlock.Code -> {
                    if (idx > 0) Spacer(Modifier.height(6.dp))
                    SelectionContainer {
                        M3Text(
                            text = b.text,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontFamily = FontFamily.Monospace,
                            color = colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colorScheme.surfaceContainer)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }
                is MdBlock.Heading -> {
                    if (idx > 0) Spacer(Modifier.height(8.dp))
                    SelectionContainer {
                        Text(
                            inline(b.text, colorScheme.primary),
                            fontSize = when (b.level) { 1 -> 19.sp; 2 -> 17.sp; else -> 16.sp },
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface,
                        )
                    }
                }
                is MdBlock.Bullet -> {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 3.dp)) {
                        Text("•", fontSize = 15.sp, lineHeight = 23.sp, color = colorScheme.onSurfaceVariantSummary)
                        Spacer(Modifier.width(6.dp))
                        SelectionContainer {
                            Text(inline(b.text, colorScheme.primary), fontSize = 15.sp, lineHeight = 23.sp, color = colorScheme.onSurface)
                        }
                    }
                }
                is MdBlock.Numbered -> {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 3.dp)) {
                        Text(
                            "${b.index}.",
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.width(6.dp))
                        SelectionContainer {
                            Text(inline(b.text, colorScheme.primary), fontSize = 15.sp, lineHeight = 23.sp, color = colorScheme.onSurface)
                        }
                    }
                }
                is MdBlock.Quote -> {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        M3Text(
                            "│",
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            color = colorScheme.primary.copy(alpha = 0.6f),
                        )
                        Spacer(Modifier.width(6.dp))
                        SelectionContainer {
                            Text(
                                inline(b.text, colorScheme.primary),
                                fontSize = 15.sp,
                                lineHeight = 23.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
                is MdBlock.Paragraph -> {
                    if (idx > 0) Spacer(Modifier.height(8.dp))
                    SelectionContainer {
                        Text(inline(b.text, colorScheme.primary), fontSize = 15.sp, lineHeight = 23.sp, color = colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
