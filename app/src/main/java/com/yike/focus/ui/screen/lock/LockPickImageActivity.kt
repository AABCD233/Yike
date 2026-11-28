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
                runCatching {
                    val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    if (bytes != null) {
                        val file = java.io.File(filesDir, "lock_bg_${System.currentTimeMillis()}.jpg")
                        file.writeBytes(bytes)
                        LockSettings.imagePath = file.absolutePath
                    }
                }
                finish()
            }
            LaunchedEffect(Unit) { launcher.launch("image/*") }
            Box(modifier = Modifier.fillMaxSize().background(Color.Transparent))
        }
    }
}
