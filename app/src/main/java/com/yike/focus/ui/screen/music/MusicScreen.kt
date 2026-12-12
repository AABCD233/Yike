package com.yike.focus.ui.screen.music

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.AppGuard
import com.yike.focus.data.MusicPlaylist
import com.yike.focus.ui.component.FolderPickerDialog
import com.yike.focus.ui.navigation3.Navigator
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

@Composable
fun MusicScreen(navController: Navigator) {
    var showPicker by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    // 松手后播放器位置还没追上时，先显示目标位置，避免闪回
    var pendingFraction by remember { mutableStateOf<Float?>(null) }
    val current = MusicPlaylist.current()

    androidx.compose.runtime.LaunchedEffect(MusicPlaylist.tracks.size) {
        while (MusicPlaylist.tracks.isNotEmpty()) {
            kotlinx.coroutines.delay(100)
            tick++
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 6.dp, end = 8.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { navController.pop() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = colorScheme.onBackground)
            }
            Text("背景音乐", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { showPicker = true }) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "选择目录", tint = colorScheme.onBackground)
            }
        }

        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    current?.title ?: "还没有选目录",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                )
                Text(
                    if (MusicPlaylist.tracks.isEmpty()) "选一个放歌的文件夹，里面的音频会排成播放列表"
                    else "第 ${MusicPlaylist.index + 1} / ${MusicPlaylist.tracks.size} 首 · ${MusicPlaylist.mode.label}",
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
                if (MusicPlaylist.tracks.isNotEmpty()) {
                    val dur = remember(tick, current?.path) { MusicPlaylist.durationMs() }
                    val pos = remember(tick, current?.path) { MusicPlaylist.positionMs() }
                    val playingFraction = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
                    val shown = dragFraction ?: pendingFraction ?: playingFraction
                    androidx.compose.runtime.LaunchedEffect(playingFraction, pendingFraction) {
                        val p = pendingFraction
                        if (p != null && kotlin.math.abs(playingFraction - p) < 0.02f) pendingFraction = null
                    }
                    androidx.compose.runtime.LaunchedEffect(pendingFraction) {
                        if (pendingFraction != null) {
                            kotlinx.coroutines.delay(1500)
                            pendingFraction = null
                        }
                    }
                    androidx.compose.material3.Slider(
                        value = shown,
                        onValueChange = { f -> dragFraction = f },
                        onValueChangeFinished = {
                            dragFraction?.let { f ->
                                if (dur > 0) {
                                    MusicPlaylist.seekTo((dur * f).toInt())
                                    pendingFraction = f
                                }
                            }
                            dragFraction = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        @Suppress("NAME_SHADOWING")
                        val pos = if (shown != playingFraction && dur > 0) (dur * shown).toInt() else pos
                        Text(fmtMs(pos), fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)
                        Text(fmtMs(dur), fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ControlIcon(Icons.Rounded.SkipPrevious, "上一首") { MusicPlaylist.previous() }
                    Spacer(Modifier.size(18.dp))
                    ControlIcon(
                        if (MusicPlaylist.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        "播放/暂停",
                        large = true,
                    ) { MusicPlaylist.toggle() }
                    Spacer(Modifier.size(18.dp))
                    ControlIcon(Icons.Rounded.SkipNext, "下一首") { MusicPlaylist.next() }
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MusicPlaylist.Mode.entries.forEach { m ->
                        val selected = MusicPlaylist.mode == m
                        Card(
                            modifier = Modifier,
                            onClick = { MusicPlaylist.changeMode(m) },
                            showIndication = true,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    if (m == MusicPlaylist.Mode.SHUFFLE) Icons.Rounded.Shuffle else Icons.Rounded.Repeat,
                                    contentDescription = null,
                                    tint = if (selected) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    m.label,
                                    fontSize = 11.sp,
                                    color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (MusicPlaylist.tracks.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "选目录时会扫描该目录和它的一层子目录。\n读不到文件的话，先去「我的 → 权限」把「所有文件访问」打开。",
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(12.dp))
                Card(onClick = { showPicker = true }, showIndication = true) {
                    Text(
                        "选择音乐目录",
                        fontSize = 14.sp,
                        color = colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(MusicPlaylist.tracks) { i, track ->
                    val selected = i == MusicPlaylist.index
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { MusicPlaylist.playAt(i) },
                        showIndication = true,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                track.title,
                                fontSize = 14.sp,
                                color = if (selected) colorScheme.primary else colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            if (selected) {
                                Text("正在播放", fontSize = 11.sp, color = colorScheme.primary)
                            }
                            IconButton(
                                onClick = { MusicPlaylist.removeAt(i) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.Rounded.Close,
                                    contentDescription = "从列表移除",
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

    if (showPicker) {
        FolderPickerDialog(
            title = "选择音乐目录",
            onPick = { path ->
                MusicPlaylist.setDirectory(path)
                MusicPlaylist.saveDirectory(path)
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }
}

private fun fmtMs(ms: Int): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
private fun ControlIcon(icon: ImageVector, description: String, large: Boolean = false, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(if (large) 64.dp else 46.dp)) {
        Icon(
            icon,
            contentDescription = description,
            tint = colorScheme.onSurface,
            modifier = Modifier.size(if (large) 40.dp else 28.dp),
        )
    }
}
