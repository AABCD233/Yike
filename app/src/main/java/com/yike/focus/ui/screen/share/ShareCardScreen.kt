package com.yike.focus.ui.screen.share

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.layer.rememberGraphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.yike.focus.data.Quotes
import com.yike.focus.data.TodoStore
import com.yike.focus.ui.navigation3.Navigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

private val chartColors = listOf(
    Color(0xFFF27FA5), Color(0xFF5B8DEF), Color(0xFF4FC7B0),
    Color(0xFFD08B4E), Color(0xFF9B7BE0), Color(0xFFE8553E),
)

@Composable
fun ShareCardScreen(navController: Navigator) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var date by remember { mutableIntStateOf(LocalDate.now().toEpochDay().toInt()) }
    var range by remember { mutableIntStateOf(0) }

    val d = LocalDate.ofEpochDay(date.toLong())
    val data = remember(date, range) {
        val (from, to) = when (range) {
            0 -> TodoStore.dayStartMillis(d) to TodoStore.dayEndMillis(d)
            1 -> TodoStore.dayStartMillis(d.minusDays(6)) to TodoStore.dayEndMillis(d)
            else -> TodoStore.dayStartMillis(d.withDayOfMonth(1)) to TodoStore.dayEndMillis(d)
        }
        val day = TodoStore.summary(TodoStore.dayStartMillis(d), TodoStore.dayEndMillis(d))
        val rangeSum = TodoStore.summary(from, to)
        ShareData(
            dayCount = day.count,
            daySeconds = day.seconds,
            rangeSeconds = rangeSum.seconds,
            byTitle = TodoStore.secondsByTitle(from, to),
            activeDays = TodoStore.activeDays(),
            streak = TodoStore.streakDays(),
            quote = Quotes.cached(),
        )
    }

    val graphicsLayer = rememberGraphicsLayer()
    val total = data.byTitle.sumOf { it.second }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xCC000000))) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {
                    scope.launch {
                        val bmp = withContext(Dispatchers.Main) { graphicsLayer.toImageBitmap() }
                        saveToGallery(context, bmp)
                    }
                }) {
                    Icon(Icons.Rounded.Download, contentDescription = "保存到相册", tint = Color.White)
                }
                IconButton(onClick = {
                    scope.launch {
                        val bmp = withContext(Dispatchers.Main) { graphicsLayer.toImageBitmap() }
                        shareImage(context, bmp)
                    }
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = "分享", tint = Color.White)
                }
                IconButton(onClick = { navController.pop() }) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = Color.White)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .drawWithContent {
                        graphicsLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(graphicsLayer)
                    }
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF17324F), Color(0xFF10233A), Color(0xFF0B1828))
                        )
                    )
                    .padding(20.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "${d.year}年${d.monthValue}月${d.dayOfMonth}日",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Badge("共专注 ${data.activeDays} 天")
                        Badge("连续专注 ${data.streak} 天")
                    }
                    Spacer(Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(14.dp),
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("当日专注", fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f))
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { date -= 1 }, modifier = Modifier.size(26.dp)) {
                                    Text("‹", fontSize = 18.sp, color = Color.White.copy(alpha = 0.7f))
                                }
                                IconButton(onClick = { date += 1 }, modifier = Modifier.size(26.dp)) {
                                    Text("›", fontSize = 18.sp, color = Color.White.copy(alpha = 0.7f))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Metric("次数", data.dayCount.toString(), "")
                                Metric("时长", (data.daySeconds / 60).toString(), "分钟")
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("日", "周", "月").forEachIndexed { i, label ->
                            val selected = range == i
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) Color.White.copy(alpha = 0.22f)
                                        else Color.White.copy(alpha = 0.08f)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.65f),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(14.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (total == 0) {
                                Text("这段时间还没有专注记录", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                            } else {
                                Donut(
                                    slices = data.byTitle.map { it.second.toFloat() },
                                    modifier = Modifier.size(120.dp),
                                )
                                Spacer(Modifier.height(10.dp))
                                data.byTitle.take(3).forEachIndexed { i, (title, sec) ->
                                    Text(
                                        "$title · ${sec / 60} 分钟",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.8f),
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "总计 ${data.rangeSeconds / 3600} 小时 ${data.rangeSeconds % 3600 / 60} 分钟",
                                    fontSize = 12.sp,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "「${data.quote}」",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "一刻 · 专注记录",
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.35f),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private data class ShareData(
    val dayCount: Int,
    val daySeconds: Int,
    val rangeSeconds: Int,
    val byTitle: List<Pair<String, Int>>,
    val activeDays: Int,
    val streak: Int,
    val quote: String,
)

@Composable
private fun Badge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF27FA5).copy(alpha = 0.9f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text, fontSize = 11.sp, color = Color(0xFF3A1B28))
    }
}

@Composable
private fun Metric(label: String, value: String, unit: String) {
    Column {
        Text(label, fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 26.sp, fontWeight = FontWeight.Light, color = Color.White)
            if (unit.isNotEmpty()) {
                Text(unit, fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f), modifier = Modifier.padding(start = 2.dp, bottom = 4.dp))
            }
        }
    }
}

@Composable
private fun Donut(slices: List<Float>, modifier: Modifier = Modifier) {
    val sum = slices.sum().coerceAtLeast(1f)
    Canvas(modifier = modifier) {
        var start = -90f
        slices.forEachIndexed { i, v ->
            val sweep = v / sum * 360f
            drawArc(
                color = chartColors[i % chartColors.size],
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

private fun saveToGallery(context: Context, bitmap: ImageBitmap) {
    runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "yike_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/一刻")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("无法创建文件")
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        Toast.makeText(context, "已保存到相册", Toast.LENGTH_SHORT).show()
    }.onFailure { Toast.makeText(context, "保存失败：${it.message}", Toast.LENGTH_SHORT).show() }
}

private fun shareImage(context: Context, bitmap: ImageBitmap) {
    runCatching {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "yike_card.png")
        FileOutputStream(file).use { out ->
            bitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "分享打卡卡片").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure { Toast.makeText(context, "分享失败：${it.message}", Toast.LENGTH_SHORT).show() }
}
