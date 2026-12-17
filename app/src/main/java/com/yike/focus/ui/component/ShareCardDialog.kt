package com.yike.focus.ui.component

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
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
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * 打卡分享卡片。
 * 版式和数值都按 Claude 给的规格来做：
 *  - 交互控件（换日期 / 切范围）不进图，卡片里只有静态内容
 *  - 单一底色 + 留白 + 1dp 分隔线，不要再叠色块
 *  - 主数字最大，成就行（连续天数 + 7 天点阵）第二
 *  - 分布用横向条（只有一条数据时也不会变形）
 *  - 周/月 用自己的形态：周 7 根柱，月 30 个小格
 *  - 导出宽度固定 320dp，3 倍密度（960px），高度自适应
 */
@Composable
fun ShareCardDialog() {
    if (!ShareEvent.show.value) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var date by remember { mutableIntStateOf(LocalDate.now().toEpochDay().toInt()) }
    var range by remember { mutableIntStateOf(0) }

    val d = LocalDate.ofEpochDay(date.toLong())

    val dataState by produceState<CardData?>(null, date, range) {
        value = withContext(Dispatchers.IO) {
            val today = LocalDate.now()
            val (from, to) = when (range) {
                0 -> d to d
                1 -> {
                    val mon = d.minusDays((d.dayOfWeek.value - 1).toLong())
                    mon to mon.plusDays(6)
                }
                else -> {
                    val ym = YearMonth.from(d)
                    ym.atDay(1) to ym.atEndOfMonth()
                }
            }
            val fromMs = TodoStore.dayStartMillis(from)
            val toMs = TodoStore.dayEndMillis(to)
            val byTitle = TodoStore.secondsByTitle(fromMs, toMs)
            CardData(
                totalSeconds = byTitle.sumOf { it.second },
                count = TodoStore.focusCount(fromMs, toMs),
                byTitle = byTitle,
                activeDays = TodoStore.activeDays(),
                streak = TodoStore.streakDays(),
                days = if (range == 0) emptyList() else TodoStore.dailyFocusSeconds(from, to),
                last7 = TodoStore.dailyFocusSeconds(today.minusDays(6), today).map { it.second > 0 },
            )
        }
    }
    val data = dataState ?: EMPTY_CARD

    val graphicsLayer = rememberGraphicsLayer()

    OverlayDialog(
        show = true,
        title = "打卡分享",
        onDismissRequest = { ShareEvent.show.value = false },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            // ---------- 控件区（不进图） ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("日", "周", "月").forEachIndexed { i, label ->
                    val on = range == i
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (on) colorScheme.primary else colorScheme.surfaceContainerHigh)
                            .clickable { range = i }
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                    ) {
                        Text(
                            label,
                            fontSize = 12.sp,
                            color = if (on) colorScheme.onPrimary else colorScheme.onSurface,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                NavButton("‹") { date -= if (range == 1) 7 else 1 }
                NavButton("›") { date += if (range == 1) 7 else 1 }
            }
            Spacer(Modifier.height(10.dp))

            // ---------- 卡片本体（录制进图） ----------
            // 导出尺寸固定 320dp 宽 × 3 倍密度 = 960px；弹窗只有 ~420dp 宽，放不下，
            // 所以显示时按比例缩小（布局尺寸一起缩），点保存时抓的还是 960px 的原图。
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val previewScale = constraints.maxWidth / (320f * 3f)
                CompositionLocalProvider(LocalDensity provides Density(3f, 1f)) {
                    Box(
                        modifier = Modifier.layout { measurable, _ ->
                            val placeable = measurable.measure(Constraints())
                            val w = (placeable.width * previewScale).toInt().coerceAtLeast(1)
                            val h = (placeable.height * previewScale).toInt().coerceAtLeast(1)
                            layout(w, h) {
                                placeable.placeWithLayer(0, 0) {
                                    scaleX = previewScale
                                    scaleY = previewScale
                                    transformOrigin = TransformOrigin(0f, 0f)
                                }
                            }
                        },
                    ) {
                        Box(
                            modifier = Modifier
                                .width(320.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .drawWithContent {
                                    graphicsLayer.record { this@drawWithContent.drawContent() }
                                    drawLayer(graphicsLayer)
                                }
                                .background(colorScheme.surfaceContainer)
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                        ) {
                            CardBody(d = d, range = range, data = data)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---------- 按钮 ----------
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    text = "保存到相册",
                    onClick = {
                        scope.launch {
                            val bmp = withContext(Dispatchers.Main) { graphicsLayer.toImageBitmap() }
                            val msg = withContext(Dispatchers.IO) { saveToGallery(context, bmp) }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
                                Toast.makeText(context, "分享失败：${r.exceptionOrNull()?.message}", Toast.LENGTH_SHORT).show()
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

@Composable
private fun NavButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(start = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colorScheme.surfaceContainerHigh)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 2.dp),
    ) {
        Text(label, fontSize = 16.sp, color = colorScheme.onSurface)
    }
}

// ---------- 卡片内容 ----------

@Composable
private fun CardBody(d: LocalDate, range: Int, data: CardData) {
    val hairline = colorScheme.onSurface.copy(alpha = 0.06f)
    val sub = colorScheme.onSurfaceVariantSummary

    Column(modifier = Modifier.fillMaxWidth()) {
        // 顶行：状态 + 日期
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (range == 0) {
                    if (data.totalSeconds > 0) "今日已专注" else "今日还未专注"
                } else {
                    if (data.totalSeconds > 0) {
                        if (range == 1) "本周专注" else "本月专注"
                    } else {
                        if (range == 1) "本周还没专注" else "本月还没专注"
                    }
                },
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                color = sub,
            )
            Spacer(Modifier.weight(1f))
            Text(
                rangeLabel(d, range),
                fontSize = 12.sp,
                color = sub,
            )
        }
        Spacer(Modifier.height(6.dp))

        // 主数字
        BigDuration(data.totalSeconds)
        Spacer(Modifier.height(4.dp))
        Text(
            if (data.count > 0) "${data.count} 次专注" else "还没有专注记录",
            fontSize = 12.sp,
            color = sub,
        )

        Spacer(Modifier.height(20.dp))

        // 成就行：连续天数 + 最近 7 天点阵 + 累计
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "连续 ${data.streak} 天",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                data.last7.forEach { on ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (on) colorScheme.primary else colorScheme.onSurface.copy(alpha = 0.12f)),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (data.streak > 0 && data.streak in MILESTONES) {
                Text(
                    "连续 ${data.streak} 天",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text("累计 ${data.activeDays} 天", fontSize = 12.sp, color = sub)
        }

        // 分隔线
        Spacer(Modifier.height(20.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(hairline))
        Spacer(Modifier.height(16.dp))

        // 分区：日 = 时间分布条；周 = 7 根柱；月 = 小格
        when (range) {
            0 -> Distribution(data)
            1 -> WeekBars(data)
            else -> MonthGrid(data)
        }

        // 格言
        Spacer(Modifier.height(20.dp))
        Text(
            "「${quoteOf(d)}」",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = sub.copy(alpha = 0.7f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        // 落款
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(hairline))
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(12.dp)
                    .height(2.dp)
                    .background(colorScheme.primary.copy(alpha = 0.7f))
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "一刻 · 专注记录",
                fontSize = 11.sp,
                color = sub.copy(alpha = 0.5f),
            )
        }
    }
}

@Composable
private fun BigDuration(seconds: Int) {
    val mins = seconds / 60
    Row(verticalAlignment = Alignment.Bottom) {
        if (mins < 60) {
            Num(mins.toString())
            UnitText("分钟")
        } else {
            Num((mins / 60).toString())
            UnitText("小时")
            Spacer(Modifier.width(2.dp))
            Num((mins % 60).toString())
            UnitText("分")
        }
    }
}

@Composable
private fun Num(t: String) {
    Text(
        t,
        fontSize = 44.sp,
        lineHeight = 46.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-1).sp,
        color = colorScheme.onSurface,
    )
}

@Composable
private fun UnitText(t: String) {
    Text(
        t,
        fontSize = 14.sp,
        color = colorScheme.onSurfaceVariantSummary.copy(alpha = 0.7f),
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
    )
}

/** 日：按待办标题的横向分布条，最多 3 条，其余合并成「其他 N 项」 */
@Composable
private fun Distribution(data: CardData) {
    val total = data.totalSeconds
    val sub = colorScheme.onSurfaceVariantSummary

    Text("时间分布", fontSize = 12.sp, color = sub)
    Spacer(Modifier.height(8.dp))

    if (total <= 0) {
        Text("这一天还没有专注记录", fontSize = 12.sp, color = sub)
        return
    }
    val items = mergeTitles(data.byTitle)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (title, sec) ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(durText(sec), fontSize = 12.sp, color = sub)
                }
                Spacer(Modifier.height(4.dp))
                val frac = (sec.toFloat() / total).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colorScheme.onSurface.copy(alpha = 0.06f)),
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(min = 3.dp)
                            .fillMaxWidth(frac.coerceAtLeast(0.01f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(colorScheme.primary),
                    )
                }
            }
        }
    }
}

/** 周：7 根柱（周一 → 周日），当天高亮 */
@Composable
private fun WeekBars(data: CardData) {
    val sub = colorScheme.onSurfaceVariantSummary
    Text("每天的时间", fontSize = 12.sp, color = sub)
    Spacer(Modifier.height(8.dp))
    val max = data.days.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    val today = LocalDate.now()
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        data.days.forEach { (day, sec) ->
            val isToday = day == today
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((48f * sec / max).dp.coerceAtLeast(if (sec > 0) 3.dp else 2.dp))
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                when {
                                    sec <= 0 -> colorScheme.onSurface.copy(alpha = 0.08f)
                                    isToday -> colorScheme.primary
                                    else -> colorScheme.primary.copy(alpha = 0.4f)
                                }
                            ),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    listOf("一", "二", "三", "四", "五", "六", "日")[day.dayOfWeek.value - 1],
                    fontSize = 10.sp,
                    color = sub,
                )
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    val active = data.days.count { it.second > 0 }
    Text("专注 $active/${data.days.size} 天", fontSize = 12.sp, color = sub)
}

/** 月：一个小格一天，有专注高亮 */
@Composable
private fun MonthGrid(data: CardData) {
    val sub = colorScheme.onSurfaceVariantSummary
    Text("每一天", fontSize = 12.sp, color = sub)
    Spacer(Modifier.height(8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        data.days.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { (_, sec) ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (sec > 0) colorScheme.primary else colorScheme.onSurface.copy(alpha = 0.08f)
                            ),
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    val active = data.days.count { it.second > 0 }
    Text("专注 $active 天", fontSize = 12.sp, color = sub)
}

// ---------- 数据 / 文案 ----------

private val MILESTONES = setOf(7, 14, 21, 30, 60, 100, 365)

private val EMPTY_CARD = CardData(0, 0, emptyList(), 0, 0, emptyList(), List(7) { false })

private data class CardData(
    val totalSeconds: Int,
    val count: Int,
    val byTitle: List<Pair<String, Int>>,
    val activeDays: Int,
    val streak: Int,
    /** 周 / 月：每天秒数 */
    val days: List<Pair<LocalDate, Int>>,
    /** 最近 7 天是否有专注（点阵） */
    val last7: List<Boolean>,
)

/** 时长文案：不足 60 分钟写「45 分钟」，否则「1 小时 39 分」 */
private fun durText(seconds: Int): String {
    val mins = seconds / 60
    return if (mins < 60) "$mins 分钟" else "${mins / 60} 小时 ${mins % 60} 分"
}

/** 标题清洗 + 长尾合并：最多 3 条，其余算「其他 N 项」 */
private fun mergeTitles(list: List<Pair<String, Int>>): List<Pair<String, Int>> {
    val clean = list
        .map { (rawTitle, sec) ->
            val t = rawTitle.trim().ifEmpty { "未命名" }.let { if (it == "正计时") "自由专注" else it }
            t to sec
        }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }
    if (clean.size <= 3) return clean
    val head = clean.take(3)
    val restSeconds = clean.drop(3).sumOf { it.second }
    return head + ("其他 ${clean.size - 3} 项" to restSeconds)
}

private fun rangeLabel(d: LocalDate, range: Int): String = when (range) {
    1 -> {
        val mon = d.minusDays((d.dayOfWeek.value - 1).toLong())
        val sun = mon.plusDays(6)
        "%d.%d - %d.%d".format(mon.monthValue, mon.dayOfMonth, sun.monthValue, sun.dayOfMonth)
    }
    2 -> "${d.year}.%02d".format(d.monthValue)
    else -> d.format(DateTimeFormatter.ofPattern("yyyy.MM.dd")) + " " +
        listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[d.dayOfWeek.value - 1]
}

/** 内置格言：按日期取，同一天永远是同一句（不再调一言接口） */
private val QUOTES = listOf(
    "专注不是熬时间，是让每一分钟都算数",
    "先开始五分钟，剩下的路会自己亮起来",
    "一次只做一件事，就是最快的捷径",
    "把手机放远一点，把目标放近一点",
    "今天完成的，是昨天那个你没想到的",
    "不为昨天懊悔，先为此刻定心",
    "慢一点没关系，别停就好",
    "每一次开始，都是在给自己攒底气",
    "专注的尽头，是更从容的自己",
    "手头这一件事，值得你的全部注意力",
    "心不静，多半是想得太多做得太少",
    "做完了再说累，现在先动手",
    "时间的质感，取决于你怎么用它",
    "不必很厉害才开始，但要开始才会厉害",
    "一步一步来，路会越走越宽",
    "别等状态好，让状态跟着动作走",
    "今天多做一点，明天多一分选择",
    "专注是把注意力还给自己",
    "想清楚，然后开始，剩下的交给时间",
    "你现在做的事，会变成将来的你",
    "沉住气，把眼前这一小段做完",
    "一小时的高效，胜过一天的忙乱",
    "别把今天交给明天的焦虑",
    "安静下来，事情就简单了",
    "完成的快乐，配得上此刻这点辛苦",
    "每一天都在积累，只是你还看不见",
    "心无旁骛，是这个时代最稀缺的能力",
    "先做完，再做好",
    "你的注意力，就是你的人生",
    "认真做一件事的样子，很好看",
)

private fun quoteOf(d: LocalDate): String = QUOTES[Math.floorMod(d.toEpochDay(), QUOTES.size.toLong()).toInt()]

// ---------- 导出 ----------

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
    // 卡片按 3 倍密度渲染（24dp 圆角 = 72px）
    val roundedBmp = rounded(bitmap, 24 * 3f)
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
    val roundedBmp = rounded(bitmap, 24 * 3f)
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
