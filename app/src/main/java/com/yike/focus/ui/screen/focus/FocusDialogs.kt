package com.yike.focus.ui.screen.focus

import androidx.activity.compose.BackHandler
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.data.BoostSettings
import com.yike.focus.data.FocusLook
import com.yike.focus.data.FocusTimer
import com.yike.focus.data.MusicPlaylist
import com.yike.focus.data.MusicPlayer
import com.yike.focus.data.PomodoroSettings
import com.yike.focus.data.TodoStore
import com.yike.focus.data.Quotes
import com.yike.focus.ui.component.FilePickerDialog
import com.yike.focus.ui.component.miuix.ConfirmDialog
import com.yike.focus.ui.navigation3.Navigator
import com.yike.focus.ui.util.Notify
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import kotlinx.coroutines.delay

@Composable
internal fun TextAction(
    text: String,
    onBackground: Color,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    Text(
        text,
        color = if (primary) (if (onBackground.luminance() > 0.5f) colorScheme.onPrimary else Color.White)
        else onBackground.copy(alpha = 0.85f),
        fontSize = 14.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (primary) colorScheme.primary else onBackground.copy(alpha = 0.10f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    )
}

@Composable
internal fun ActionPill(
    text: String,
    onBackground: Color,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    val light = onBackground.luminance() < 0.5f
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (primary) onBackground else onBackground.copy(alpha = 0.14f))
            .clickable { onClick() }
            .padding(horizontal = 22.dp, vertical = 12.dp),
    ) {
        Text(
            text,
            color = if (primary) (if (light) Color.White else Color(0xFF1B1F24)) else onBackground,
            fontSize = 15.sp,
        )
    }
}

internal fun formatClock(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

@Composable
internal fun FinishDialog(
    title: String,
    seconds: Int,
    breakMinutes: Int,
    isLongBreak: Boolean,
    onShare: () -> Unit,
    onBreak: () -> Unit,
    onClose: () -> Unit,
) {
    val todayCount = TodoStore.todayCount(PomodoroSettings.lastTodoId)
    OverlayDialog(
        show = true,
        title = "完成一个番茄",
        summary = "「$title」专注 ${seconds / 60} 分钟，今日第 $todayCount 个",
        onDismissRequest = {},
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                if (isLongBreak) "这一轮结束了，建议来一次长休息（$breakMinutes 分钟）"
                else "接下来是 $breakMinutes 分钟休息",
                fontSize = 13.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "结束",
                    onClick = onClose,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "休息 $breakMinutes 分钟",
                    onClick = onBreak,
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "去打卡分享",
                    onClick = onShare,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** 四角括号（进入全屏）：用填充矩形画，不依赖 stroke 渲染 */
internal val EnterFullscreenIcon: androidx.compose.ui.graphics.vector.ImageVector
    get() = fullscreenIcon(
        "EnterFullscreen",
        "M3,9 V3 H9 V5 H5 V9 Z M15,3 H21 V9 H19 V5 H15 Z M21,15 V21 H15 V19 H19 V15 Z M3,15 H5 V19 H9 V21 H3 Z",
    )

/** 四角向内的箭头（退出全屏） */
internal val ExitFullscreenIcon: androidx.compose.ui.graphics.vector.ImageVector
    get() = fullscreenIcon(
        "ExitFullscreen",
        "M9,3 V9 H3 V7 H7 V3 Z M15,3 H17 V7 H21 V9 H15 Z M21,15 V17 H17 V21 H15 V15 Z M3,15 H9 V21 H7 V17 H3 Z",
    )

private fun fullscreenIcon(name: String, pathData: String): androidx.compose.ui.graphics.vector.ImageVector =
    androidx.compose.ui.graphics.vector.ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(pathData).toNodes(),
            fill = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Black),
        )
    }.build()
