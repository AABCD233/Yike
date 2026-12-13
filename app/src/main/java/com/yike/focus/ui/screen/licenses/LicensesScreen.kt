package com.yike.focus.ui.screen.licenses

import androidx.annotation.StringRes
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.R
import com.yike.focus.ui.navigation3.Navigator
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

private data class Lib(
    val name: String,
    val url: String,
    val license: String,
    val author: String,
    /** 非 0 时优先用作说明文字（需要翻译的条目走资源，静态许可证名走 license） */
    @StringRes val licenseRes: Int = 0,
)

private val libs = listOf(
    Lib("Jetpack Compose", "https://github.com/androidx/androidx", "Apache License 2.0", "Google"),
    Lib("AndroidX", "https://github.com/androidx/androidx", "Apache License 2.0", "Google"),
    Lib("Kotlin", "https://github.com/JetBrains/kotlin", "Apache License 2.0", "JetBrains"),
    Lib("Kotlin Coroutines", "https://github.com/Kotlin/kotlinx.coroutines", "Apache License 2.0", "JetBrains"),
    Lib("Miuix", "https://github.com/miuix-kotlin-multiplatform/miuix", "Apache License 2.0", "Miuix contributors"),
    Lib("OkHttp", "https://github.com/square/okhttp", "Apache License 2.0", "Square"),
    Lib("KernelSU Style UI Kit", "https://github.com/KernelSU-Next/KernelSU-Style-UI-Kit", "GNU GPL v3", "KernelSU contributors"),
    Lib("Shizuku", "https://github.com/RikkaApps/Shizuku", "Apache License 2.0", "RikkaApps"),
    Lib("一刻 (Yike)", "https://github.com/AABCD233/Yike", "GNU GPL v3", "AABCD_"),
)

/** 参考过设计与交互、但没有直接使用其代码的项目（GPL 项目同样遵循开源） */
private val credits = listOf(
    Lib("霜息 (FrostHush)", "https://github.com/Yizhou147/FrostHush", "", "Yizhou147", R.string.licenses_credit_frosthush),
    Lib("Tomato", "https://github.com/nsh07/Tomato", "", "nsh07", R.string.licenses_credit_tomato),
)

/** 数据来源（公开接口，不是开源库） */
private val dataSources = listOf(
    Lib("一言 Hitokoto", "https://hitokoto.cn", "", "Hitokoto OSC", R.string.licenses_hitokoto_source),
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
                Icon(Icons.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = colorScheme.onBackground)
            }
            Text(stringResource(R.string.licenses_title), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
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
                        Text(libLicense(lib), fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)
                    }
                }
            }

            item {
                Text(
                    stringResource(R.string.licenses_section_credits),
                    fontSize = 13.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                )
            }
            items(credits) { lib -> LibCard(lib) { uri.openUri(lib.url) } }

            item {
                Text(
                    stringResource(R.string.licenses_section_data),
                    fontSize = 13.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                )
            }
            items(dataSources) { lib -> LibCard(lib) { uri.openUri(lib.url) } }
        }
    }
}

@Composable
private fun LibCard(lib: Lib, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        onClick = onClick,
        showIndication = true,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(lib.name, fontSize = 15.sp, color = colorScheme.onSurface)
            Spacer(Modifier.height(3.dp))
            Text(lib.author, fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)
            Text(lib.url, fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)
            Text(libLicense(lib), fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary)
        }
    }
}

/** 许可证名 / 参考说明：需要翻译的条目取资源，静态许可证名直接用 license 字段 */
@Composable
private fun libLicense(lib: Lib): String =
    if (lib.licenseRes != 0) stringResource(lib.licenseRes) else lib.license
