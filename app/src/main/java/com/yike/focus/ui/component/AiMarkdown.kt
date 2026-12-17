package com.yike.focus.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/**
 * 聊天用的轻量 Markdown 渲染（不引 WebView，不卡）。
 * 支持：# 标题、``` 代码块（带语言名也行）、- / 1. 列表、> 引用、--- 分隔线、| 表格，
 * 以及 **粗体** *斜体* `行内代码` ~~删除线~~ [链接](url)。
 * 另外：模型经常把整篇回答包在 ```markdown ... ``` 里，这种会拆开当 Markdown 渲染，而不是显示成一整块代码。
 */
private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Code(val text: String) : MdBlock
    data class Bullet(val text: String) : MdBlock
    data class Numbered(val index: String, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Table(val header: List<String>, val rows: List<List<String>>) : MdBlock
    data object Divider : MdBlock
}

private val ORDERED = Regex("""^(\d+)[.、)]\s+(.*)$""")
private val TABLE_SEP = Regex("""^:?-{2,}:?$""")

private fun splitRow(line: String): List<String> =
    line.trim().trim('|').split('|').map { it.trim() }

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
        val t = line.trim()
        when {
            t.startsWith("```") -> {
                flushPara()
                val lang = t.removePrefix("```").trim().lowercase()
                val sb = StringBuilder()
                i++
                // 收尾必须是单独一行 ```（后面不能再跟语言名），否则 ```python 会被当成结束
                while (i < lines.size) {
                    val x = lines[i].trim()
                    if (x.startsWith("```") && x.removePrefix("```").isBlank()) break
                    sb.append(lines[i]).append('\n')
                    i++
                }
                i++ // 跳过收尾的 ```
                val body = sb.toString().trimEnd()
                // ```markdown / ```md 包起来的整篇回答：拆开当 Markdown 渲染
                if (lang == "markdown" || lang == "md") out += parseBlocks(body)
                else if (body.isNotBlank()) out += MdBlock.Code(body)
                continue
            }
            t.isEmpty() -> flushPara()
            t == "---" || t == "***" || t == "___" -> {
                flushPara(); out += MdBlock.Divider
            }
            t.startsWith("#") -> {
                flushPara()
                val level = t.takeWhile { it == '#' }.length.coerceAtMost(4)
                if (t.length > level && t[level] == ' ') {
                    out += MdBlock.Heading(level, t.substring(level + 1).trim())
                } else para.append(line).append('\n')
            }
            t.startsWith("- ") || t.startsWith("* ") || t.startsWith("• ") -> {
                flushPara(); out += MdBlock.Bullet(t.substring(2).trim())
            }
            t.startsWith("+ ") -> {
                flushPara(); out += MdBlock.Bullet(t.substring(2).trim())
            }
            ORDERED.matches(t) -> {
                flushPara()
                val m = ORDERED.find(t)!!
                out += MdBlock.Numbered(m.groupValues[1], m.groupValues[2].trim())
            }
            t.startsWith("> ") -> {
                flushPara(); out += MdBlock.Quote(t.removePrefix("> ").trim())
            }
            t.startsWith("|") && t.count { it == '|' } >= 2 -> {
                flushPara()
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trim().startsWith("|")) {
                    rows += splitRow(lines[i])
                    i++
                }
                val sepIdx = rows.indexOfFirst { r -> r.isNotEmpty() && r.all { TABLE_SEP.matches(it) } }
                val data = rows.filterIndexed { idx, r -> idx != sepIdx && r.any { it.isNotBlank() } }
                if (data.isNotEmpty()) {
                    val header = if (sepIdx > 0) data.first() else emptyList()
                    val body = if (sepIdx > 0) data.drop(1) else data
                    out += MdBlock.Table(header, body)
                }
                continue
            }
            else -> para.append(line).append('\n')
        }
        i++
    }
    flushPara()
    return out
}

private val INLINE = Regex("""\*\*(.+?)\*\*|__(.+?)__|`([^`]+)`|~~(.+?)~~|\[(.+?)]\((.+?)\)|\*(.+?)\*|_(.+?)_""")

private fun inline(src: String, linkColor: Color): AnnotatedString = buildAnnotatedString {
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
                SpanStyle(textDecoration = TextDecoration.LineThrough)
            ) { append(g[4]) }
            g[5].isNotEmpty() -> withStyle(
                SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
            ) {
                append(g[5])
                append("（${g[6]}）")
            }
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
    val linkColor = colorScheme.primary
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
                            inline(b.text, linkColor),
                            fontSize = when (b.level) {
                                1 -> 19.sp; 2 -> 17.sp; 3 -> 16.sp; else -> 15.sp
                            },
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
                            Text(
                                inline(b.text, linkColor),
                                fontSize = 15.sp,
                                lineHeight = 23.sp,
                                color = colorScheme.onSurface,
                            )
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
                            Text(
                                inline(b.text, linkColor),
                                fontSize = 15.sp,
                                lineHeight = 23.sp,
                                color = colorScheme.onSurface,
                            )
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
                                inline(b.text, linkColor),
                                fontSize = 15.sp,
                                lineHeight = 23.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
                is MdBlock.Table -> {
                    if (idx > 0) Spacer(Modifier.height(8.dp))
                    val cols = maxOf(b.header.size, b.rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colorScheme.surfaceContainer)
                            .padding(vertical = 4.dp),
                    ) {
                        if (b.header.isNotEmpty()) {
                            Row(Modifier.fillMaxWidth()) {
                                for (c in 0 until cols) {
                                    Text(
                                        inline(b.header.getOrElse(c) { "" }, linkColor),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                                    .height(1.dp)
                                    .background(colorScheme.onSurfaceVariantSummary.copy(alpha = 0.25f))
                            )
                        }
                        b.rows.forEach { row ->
                            Row(Modifier.fillMaxWidth()) {
                                for (c in 0 until cols) {
                                    Text(
                                        inline(row.getOrElse(c) { "" }, linkColor),
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                MdBlock.Divider -> {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .height(1.dp)
                            .background(colorScheme.onSurfaceVariantSummary.copy(alpha = 0.25f))
                    )
                }
                is MdBlock.Paragraph -> {
                    if (idx > 0) Spacer(Modifier.height(8.dp))
                    SelectionContainer {
                        Text(
                            inline(b.text, linkColor),
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            color = colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
