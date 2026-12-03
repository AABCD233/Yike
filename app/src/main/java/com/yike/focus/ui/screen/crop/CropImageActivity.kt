package com.yike.focus.ui.screen.crop

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.ui.theme.TemplateTheme
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import java.io.File
import java.io.FileOutputStream

/** 待办卡片背景裁剪：按卡片比例框选、可拖动缩放 */
class CropImageActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val input = intent.getStringExtra(EXTRA_INPUT)
        val output = intent.getStringExtra(EXTRA_OUTPUT)
        val ratio = intent.getFloatExtra(EXTRA_RATIO, com.yike.focus.ui.screen.todo.cardRatio(this))
        android.util.Log.i("YikeCrop", "crop ratio=$ratio")
        if (input == null || output == null) {
            finish()
            return
        }
        val bitmap = decodeCapped(input)
        if (bitmap == null) {
            Toast.makeText(this, "图片读取失败", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContent {
            TemplateTheme {
                CropScreen(
                    source = bitmap,
                    ratio = ratio,
                    onCancel = { setResult(Activity.RESULT_CANCELED); finish() },
                    onDone = { srcRect ->
                        val ok = runCatching { saveCrop(bitmap, srcRect, output) }.isSuccess
                        if (ok) {
                            setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_OUTPUT, output))
                        } else {
                            Toast.makeText(this, "保存失败", Toast.LENGTH_SHORT).show()
                        }
                        finish()
                    },
                )
            }
        }
    }

    /** 全尺寸解码，只在超过 4096 时按比例缩，避免裁出来发糊 */
    private fun decodeCapped(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        val longSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (longSide / sample > 4096) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return runCatching { BitmapFactory.decodeFile(path, opts) }.getOrNull()
    }

    private fun saveCrop(source: Bitmap, src: Rect, outputPath: String): Boolean {
        // 按裁剪区域原尺寸输出，只在超过 3840 时等比缩小；不要无脑压到 1080，
        // 否则铺到卡片（屏幕宽度近 2000px）上会被放大发虚
        val outW = minOf(src.width(), 3840)
        val outH = (outW * src.height().toFloat() / src.width()).toInt().coerceAtLeast(1)
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawBitmap(source, src, Rect(0, 0, outW, outH), Paint(Paint.FILTER_BITMAP_FLAG))
        File(outputPath).parentFile?.mkdirs()
        FileOutputStream(outputPath).use { out.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        return true
    }

    companion object {
        const val EXTRA_INPUT = "input"
        const val EXTRA_OUTPUT = "output"
        const val EXTRA_RATIO = "ratio"
    }
}

@Composable
private fun CropScreen(
    source: Bitmap,
    ratio: Float,
    onCancel: () -> Unit,
    onDone: (Rect) -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val screenW = LocalConfiguration.current.screenWidthDp.dp
    val screenH = LocalConfiguration.current.screenHeightDp.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101214))
            .onSizeChanged { canvasSize = it },
    ) {
        // 裁剪窗口尺寸（dp）
        val winW = screenW * 0.9f
        val winH = winW / ratio.coerceIn(1.2f, 40f)

        ComposeCanvas(modifier = Modifier.fillMaxSize()) {
            val winWpx = winW.toPx()
            val winHpx = winH.toPx()
            val imgW = source.width.toFloat()
            val imgH = source.height.toFloat()
            val baseScale = maxOf(winWpx / imgW, winHpx / imgH)
            val total = baseScale * scale
            val drawW = imgW * total
            val drawH = imgH * total
            val left = (size.width - drawW) / 2f + offset.x
            val top = (size.height - drawH) / 2f + offset.y
            val winLeft = (size.width - winWpx) / 2f
            val winTop = (size.height - winHpx) / 2f

            drawImage(
                image = source.asImageBitmap(),
                dstOffset = IntOffset(left.toInt(), top.toInt()),
                dstSize = IntSize(drawW.toInt().coerceAtLeast(1), drawH.toInt().coerceAtLeast(1)),
            )

            val mask = Color.Black.copy(alpha = 0.62f)
            val x0 = winLeft.coerceAtLeast(0f)
            val y0 = winTop.coerceAtLeast(0f)
            val x1 = (winLeft + winWpx).coerceAtMost(size.width)
            val y1 = (winTop + winHpx).coerceAtMost(size.height)
            if (y0 > 0f) drawRect(mask, Offset(0f, 0f), androidx.compose.ui.geometry.Size(size.width, y0))
            if (y1 < size.height) drawRect(mask, Offset(0f, y1), androidx.compose.ui.geometry.Size(size.width, size.height - y1))
            if (x0 > 0f && y1 > y0) drawRect(mask, Offset(0f, y0), androidx.compose.ui.geometry.Size(x0, y1 - y0))
            if (x1 < size.width && y1 > y0) drawRect(mask, Offset(x1, y0), androidx.compose.ui.geometry.Size(size.width - x1, y1 - y0))

            drawRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(x0, y0),
                size = androidx.compose.ui.geometry.Size(x1 - x0, y1 - y0),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f),
            )

        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 6f)
                        offset += pan
                    }
                },
        )

        Text(
            "裁剪背景",
            color = Color.White,
            fontSize = 16.sp,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 14.dp),
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(text = "取消", onClick = onCancel, modifier = Modifier.weight(1f))
            TextButton(
                text = "使用这张图",
                onClick = {
                    if (canvasSize.width == 0) return@TextButton
                    val winWpx = with(density) { winW.toPx() }
                    val winHpx = with(density) { winH.toPx() }
                    val imgW = source.width.toFloat()
                    val imgH = source.height.toFloat()
                    val baseScale = maxOf(winWpx / imgW, winHpx / imgH)
                    val total = baseScale * scale
                    val left = (canvasSize.width - imgW * total) / 2f + offset.x
                    val top = (canvasSize.height - imgH * total) / 2f + offset.y
                    val winLeft = (canvasSize.width - winWpx) / 2f
                    val winTop = (canvasSize.height - winHpx) / 2f
                    val sx = ((winLeft - left) / total).toInt().coerceIn(0, source.width - 1)
                    val sy = ((winTop - top) / total).toInt().coerceIn(0, source.height - 1)
                    val sw = (winWpx / total).toInt().coerceIn(1, source.width - sx)
                    val sh = (winHpx / total).toInt().coerceIn(1, source.height - sy)
                    onDone(Rect(sx, sy, sx + sw, sy + sh))
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}
