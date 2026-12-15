package com.yike.focus.ui.screen.lock

import androidx.activity.ComponentActivity
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.yike.focus.data.LockSettings

/** 透明中转页：给锁机覆盖层调起相册选背景图 */
class LockPickImageActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val launcher = rememberLauncherForActivityResult(
                ActivityResultContracts.GetContent()
            ) { uri ->
                if (uri == null) {
                    finish()
                    return@rememberLauncherForActivityResult
                }
                // 透明中转页：拷贝放后台线程，做完再 finish，别在主线程读大图
                Thread {
                    runCatching {
                        val file = java.io.File(filesDir, "lock_bg_${System.currentTimeMillis()}.jpg")
                        contentResolver.openInputStream(uri)?.use { input ->
                            file.outputStream().use { out -> input.copyTo(out) }
                        }
                        LockSettings.imagePath = file.absolutePath
                    }
                    runOnUiThread { finish() }
                }.start()
            }
            LaunchedEffect(Unit) { launcher.launch("image/*") }
            Box(modifier = Modifier.fillMaxSize().background(Color.Transparent))
        }
    }
}
