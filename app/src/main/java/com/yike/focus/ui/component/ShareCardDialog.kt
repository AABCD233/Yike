package com.yike.focus.ui.component

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.yike.focus.data.Quotes
import com.yike.focus.data.ShareEvent
import com.yike.focus.data.TodoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

@Composable
fun ShareCardDialog() {
    if (!ShareEvent.show.value) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var date by remember { mutableIntStateOf(LocalDate.now().toEpochDay().toInt()) }
    var range by remember { mutableIntStateOf(0) }
    var quote by remember { mutableStateOf("有志者事竟成") }

    LaunchedEffect(Unit) { quote = Quotes.fetchShort(28) }

    val d = LocalDate.ofEpochDay(date.toLong())
    // 统计查询放 IO 线程：以前是在 remember 里查库（6 次查询全在主线程）
    val dataState by produceState<CardData?>(null, date, range) {
        value = withContext(Dispatchers.IO) {
            val (from, to) = when (range) {
                0 -> TodoStore.dayStartMillis(d) to TodoStore.dayEndMillis(d)
                1 -> TodoStore.dayStartMillis(d.minusDays(6)) to TodoStore.dayEndMillis(d)
                else -> TodoStore.dayStartMillis(d.withDayOfMonth(1)) to TodoStore.dayEndMillis(d)
            }
            val day = TodoStore.summary(TodoStore.dayStartMillis(d), TodoStore.dayEndMillis(d))
            val rangeSum = TodoStore.summary(from, to)
            CardData(
                dayCount = day.count,
                daySeconds = day.seconds,
                rangeSeconds = rangeSum.seconds,
                byTitle = TodoStore.secondsByTitle(from, to),
                activeDays = TodoStore.activeDays(),
                streak = TodoStore.streakDays(),
            )
        }
    }
    val data = dataState ?: EMPTY_CARD

    val graphicsLayer = rememberGraphicsLayer()
    val total = data.byTitle.sumOf { it.second }

    OverlayDialog(
        show = true,
        title = "打卡分享",
        onDismissRequest = { ShareEvent.show.value = false },
    ) {
        Column(modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState())) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .drawWithContent {
                        graphicsLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(graphicsLayer)
                    }
                    .background(colorScheme.surfaceContainer)
                    .padding(14.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "${d.year}年${d.monthValue}月${d.dayOfMonth}日",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("共专注 ${data.activeDays} 天")
                        Chip("连续专注 ${data.streak} 天")
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colorScheme.primaryContainer.copy(alpha = 0.55f))
                            .padding(12.dp),
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("当日专注", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "‹",
                                    fontSize = 18.sp,
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.clickable { date -= 1 }.padding(horizontal = 8.dp),
                                )
                                Text(
                                    "›",
                                    fontSize = 18.sp,
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.clickable { date += 1 }.padding(horizontal = 8.dp),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Stat("次数", data.dayCount.toString(), "")
                                Stat("时长", (data.daySeconds / 60).toString(), "分钟")
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("日", "周", "月").forEachIndexed { i, label ->
                            val selected = range == i
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) colorScheme.primary
                                        else colorScheme.surfaceContainerHigh
                                    )
                                    .clickable { range = i }
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    color = if (selected) colorScheme.onPrimary else colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colorScheme.surfaceContainerHigh)
                            .padding(12.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (total == 0) {
                                Text("这段时间还没有专注记录", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                            } else {
                                Donut(data.byTitle.map { it.second.toFloat() }, Modifier.size(104.dp))
                                Spacer(Modifier.height(8.dp))
                                data.byTitle.take(3).forEach { (title, sec) ->
                                    Text("$title · ${sec / 60} 分钟", fontSize = 11.sp, color = colorScheme.onSurface)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "总计 ${data.rangeSeconds / 3600} 小时 ${data.rangeSeconds % 3600 / 60} 分钟",
                                    fontSize = 12.sp,
                                    color = colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("「$quote」", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                    Spacer(Modifier.height(2.dp))
                    Text("一刻 · 专注记录", fontSize = 10.sp, color = colorScheme.onSurfaceVariantSummary.copy(alpha = 0.6f))
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = "保存到相册",
                    onClick = {
                        scope.launch {
                            val bmp = withContext(Dispatchers.Main) { graphicsLayer.toImageBitmap() }
                            // 裁圆角/PNG 压缩/写文件都比较重，放 IO 线程；Toast 必须回主线程
                            val msg = withContext(Dispatchers.IO) { saveToGallery(context, bmp) }
                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "分享",
                    onClick = {
                        scope.launch {
                            val bmp = withContext(Dispatchers.Main) { graphicsLayer.toImageBitmap() }
                            val r = withContext(Dispatchers.IO) { shareImage(context, bmp) }
                            val intent = r.getOrNull()
                            if (intent != null) {
                                context.startActivity(intent)
                            } else {
                                android.widget.Toast.makeText(
                                    context, "分享失败：${r.exceptionOrNull()?.message}",
                                    android.widget.Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

private val EMPTY_CARD = CardData(0, 0, 0, emptyList(), 0, 0)

private data class CardData(
    val dayCount: Int,
    val daySeconds: Int,
    val rangeSeconds: Int,
    val byTitle: List<Pair<String, Int>>,
    val activeDays: Int,
    val streak: Int,
)

@Composable
private fun Chip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colorScheme.primary.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text, fontSize = 11.sp, color = colorScheme.onSurface)
    }
}

@Composable
private fun Stat(label: String, value: String, unit: String) {
    Column {
        Text(label, fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Light, color = colorScheme.onSurface)
            if (unit.isNotEmpty()) {
                Text(unit, fontSize = 10.sp, color = colorScheme.onSurfaceVariantSummary, modifier = Modifier.padding(start = 2.dp, bottom = 3.dp))
            }
        }
    }
}

@Composable
private fun Donut(slices: List<Float>, modifier: Modifier = Modifier) {
    val sum = slices.sum().coerceAtLeast(1f)
    val palette = listOf(
        colorScheme.primary,
        colorScheme.secondary,
        colorScheme.secondaryContainer,
        colorScheme.primaryContainer,
    )
    Canvas(modifier = modifier) {
        var start = -90f
        slices.forEachIndexed { i, v ->
            val sweep = v / sum * 360f
            drawArc(
                color = palette[i % palette.size],
                startAngle = start,
                sweepAngle = sweep,
                useCenter = true,
                size = Size(size.width, size.height),
                topLeft = Offset.Zero,
            )
            start += sweep
        }
    }
}

/** 把截图像素裁成圆角，避免分享出去是直角 */
private fun rounded(bitmap: ImageBitmap, radiusPx: Float): Bitmap {
    val raw = bitmap.asAndroidBitmap()
    // toImageBitmap() 给的是 HARDWARE 位图，BitmapShader 不支持，先拷贝成 ARGB_8888
    val src = if (raw.config == Bitmap.Config.HARDWARE) {
        raw.copy(Bitmap.Config.ARGB_8888, false) ?: raw
    } else raw
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.BitmapShader(
            src, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP
        )
    }
    val rect = android.graphics.RectF(0f, 0f, src.width.toFloat(), src.height.toFloat())
    canvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
    return out
}

/** 返回给用户看的结果文字（Toast 由调用方在主线程弹，IO 线程弹 Toast 会崩） */
private fun saveToGallery(context: Context, bitmap: ImageBitmap): String = runCatching {
    val roundedBmp = rounded(bitmap, with(context.resources.displayMetrics) { 20 * density })
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "yike_${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/一刻")
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("无法创建文件")
    context.contentResolver.openOutputStream(uri)?.use { out ->
        roundedBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    "已保存到相册"
}.getOrElse { "保存失败：${it.message}" }

/** 准备好分享用的 Intent（startActivity 交给主线程做） */
private fun shareImage(context: Context, bitmap: ImageBitmap): Result<Intent> = runCatching {
    val roundedBmp = rounded(bitmap, with(context.resources.displayMetrics) { 20 * density })
    val dir = File(context.cacheDir, "share").apply { mkdirs() }
    val file = File(dir, "yike_card.png")
    FileOutputStream(file).use { out ->
        roundedBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    Intent.createChooser(intent, "分享打卡卡片").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
