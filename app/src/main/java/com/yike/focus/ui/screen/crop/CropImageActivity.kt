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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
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
        val ratio = intent.getFloatExtra(EXTRA_RATIO, com.yike.focus.data.CardRatio.value)
        val input = intent.getStringExtra(EXTRA_INPUT)
        val output = intent.getStringExtra(EXTRA_OUTPUT)
        if (input == null || output == null) {
            finish()
            return
        }
        val bitmap = runCatching {
            BitmapFactory.decodeFile(input, BitmapFactory.Options().apply { inSampleSize = 2 })
        }.getOrNull()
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

    private fun saveCrop(source: Bitmap, src: Rect, outputPath: String): Boolean {
        val outW = 1080
        val outH = (outW * src.height().toFloat() / src.width()).toInt().coerceAtLeast(1)
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawBitmap(source, src, Rect(0, 0, outW, outH), Paint(Paint.FILTER_BITMAP_FLAG))
        File(outputPath).parentFile?.mkdirs()
        FileOutputStream(outputPath).use { out.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        return true
    }

    companion object {
        const val EXTRA_INPUT = "input"
        const val EXTRA_OUTPUT = "output"
        const val EXTRA_RATIO = "ratio"
    }
}

/** 卡片比例（宽:高），和卡片视觉接近 */


@Composable
private fun CropScreen(
    source: Bitmap,
    ratio: Float,
    onCancel: () -> Unit,
    onDone: (Rect) -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val density = androidx.compose.ui.platform.LocalDensity.current

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF101214))) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(text = "取消", onClick = onCancel)
            Text("裁剪背景", color = Color.White, fontSize = 16.sp)
            Spacer(Modifier.width(56.dp))
        }
        BoxWithConstraints(modifier = Modifier.fillMaxSize().weight(1f)) {
            val maxWpx = with(density) { maxWidth.toPx() }
            val maxHpx = with(density) { maxHeight.toPx() }
            val winW = maxWpx * 0.92f
            val winH = winW / ratio.coerceIn(1.2f, 8f)
            val imgW = source.width.toFloat()
            val imgH = source.height.toFloat()
            val baseScale = maxOf(winW / imgW, winH / imgH)
            val total = baseScale * scale
            val drawW = imgW * total
            val drawH = imgH * total
            val left = (maxWpx - drawW) / 2f + offset.x
            val top = (maxHpx - drawH) / 2f + offset.y
            val winLeft = (maxWpx - winW) / 2f
            val winTop = (maxHpx - winH) / 2f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            offset += pan
                        }
                    },
            ) {
                ComposeCanvas(modifier = Modifier.fillMaxSize()) {
                    val image = source.asImageBitmap()
                    drawImage(
                        image = image,
                        dstOffset = androidx.compose.ui.unit.IntOffset(left.toInt(), top.toInt()),
                        dstSize = androidx.compose.ui.unit.IntSize(drawW.toInt(), drawH.toInt()),
                    )
                    val mask = Color.Black.copy(alpha = 0.6f)
                    val x0 = winLeft
                    val y0 = winTop
                    val x1 = x0 + winW
                    val y1 = y0 + winH
                    drawRect(mask, Offset(0f, 0f), Size(size.width, y0))
                    drawRect(mask, Offset(0f, y1), Size(size.width, size.height - y1))
                    drawRect(mask, Offset(0f, y0), Size(x0, y1 - y0))
                    drawRect(mask, Offset(x1, y0), Size(size.width - x1, y1 - y0))
                    drawRect(
                        color = Color.White.copy(alpha = 0.9f),
                        topLeft = Offset(x0, y0),
                        size = Size(x1 - x0, y1 - y0),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f),
                    )
                }
            }

            Row(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(text = "取消", onClick = onCancel, modifier = Modifier.weight(1f))
                TextButton(
                    text = "使用这张图",
                    onClick = {
                        val sx = ((winLeft - left) / total).toInt().coerceIn(0, source.width - 1)
                        val sy = ((winTop - top) / total).toInt().coerceIn(0, source.height - 1)
                        val sw = (winW / total).toInt().coerceIn(1, source.width - sx)
                        val sh = (winH / total).toInt().coerceIn(1, source.height - sy)
                        onDone(Rect(sx, sy, sx + sw, sy + sh))
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
        Spacer(Modifier.height(12.dp).navigationBarsPadding())
    }
}
