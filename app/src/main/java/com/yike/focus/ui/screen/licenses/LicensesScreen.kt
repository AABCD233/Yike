package com.yike.focus.ui.screen.licenses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.ui.navigation3.Navigator
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

private data class Lib(val name: String, val url: String, val license: String, val author: String)

private val libs = listOf(
    Lib("Jetpack Compose", "https://github.com/androidx/androidx", "Apache License 2.0", "Google"),
    Lib("AndroidX", "https://github.com/androidx/androidx", "Apache License 2.0", "Google"),
    Lib("Kotlin", "https://github.com/JetBrains/kotlin", "Apache License 2.0", "JetBrains"),
    Lib("Kotlin Coroutines", "https://github.com/Kotlin/kotlinx.coroutines", "Apache License 2.0", "JetBrains"),
    Lib("Miuix", "https://github.com/miuix-kotlin-multiplatform/miuix", "Apache License 2.0", "Miuix contributors"),
    Lib("OkHttp", "https://github.com/square/okhttp", "Apache License 2.0", "Square"),
    Lib("KernelSU Style UI Kit", "https://github.com/KernelSU-Next/KernelSU-Style-UI-Kit", "GNU GPL v3", "KernelSU contributors"),
    Lib("Shizuku", "https://github.com/RikkaApps/Shizuku", "Apache License 2.0", "RikkaApps"),
    Lib("Material Icons", "https://fonts.google.com/icons", "Apache License 2.0", "Google"),
    Lib("Hitokoto 一言", "https://github.com/hitokoto-osc/sentences-bundle", "MIT License", "Hitokoto OSC"),
    Lib("Tomato", "https://github.com/nsh07/Tomato", "GNU GPL v3", "nsh07"),
    Lib("霜息 (FrostHush)", "https://github.com/Yizhou147/FrostHush", "GNU GPL v3", "Yizhou147"),
    Lib("一刻 (Yike)", "https://github.com/AABCD233/Yike", "GNU GPL v3", "AABCD_"),
)

@Composable
fun LicensesScreen(navController: Navigator) {
    val uri = LocalUriHandler.current
    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 6.dp, end = 16.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { navController.pop() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = colorScheme.onBackground)
            }
            Text("开源许可证", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        ) {
            items(libs) { lib ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    onClick = { runCatching { uri.openUri(lib.url) } },
                    showIndication = true,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(lib.name, fontSize = 15.sp, color = colorScheme.onSurface)
                        Spacer(Modifier.height(3.dp))
                        Text(lib.author, fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)
                        Text(lib.url, fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)
                        Text(lib.license, fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)
                    }
                }
            }
        }
    }
}
