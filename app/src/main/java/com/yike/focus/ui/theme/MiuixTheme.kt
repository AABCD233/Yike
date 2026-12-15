package com.yike.focus.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat
import com.materialkolor.dynamiccolor.ColorSpec
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

@Composable
fun MiuixTemplateTheme(
    appSettings: AppSettings,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDarkTheme = isSystemInDarkTheme()
    val darkTheme = appSettings.colorMode.isDark || (appSettings.colorMode.isSystem && systemDarkTheme)
    val colorStyle = appSettings.paletteStyle
    val colorSpec = appSettings.colorSpec

    val miuixPaletteStyle = try {
        ThemePaletteStyle.valueOf(colorStyle.name)
    } catch (_: Exception) {
        ThemePaletteStyle.TonalSpot
    }

    val miuixColorSpec = if (colorSpec == ColorSpec.SpecVersion.SPEC_2025) {
        ThemeColorSpec.Spec2025
    } else {
        ThemeColorSpec.Spec2021
    }

    val controller = ThemeController(
        when (appSettings.colorMode) {
            ColorMode.SYSTEM -> ColorSchemeMode.System
            ColorMode.LIGHT -> ColorSchemeMode.Light
            ColorMode.DARK -> ColorSchemeMode.Dark
            ColorMode.MONET_SYSTEM -> ColorSchemeMode.MonetSystem
            ColorMode.MONET_LIGHT -> ColorSchemeMode.MonetLight
            ColorMode.MONET_DARK, ColorMode.DARK_AMOLED -> ColorSchemeMode.MonetDark
        },
        keyColor = if (appSettings.keyColor == 0) null else Color(appSettings.keyColor),
        isDark = darkTheme,
        paletteStyle = miuixPaletteStyle,
        colorSpec = miuixColorSpec,
    )

    // 深色模式下 Miuix 的正文色偏亮，盯着刺眼。
    // 用 Colors.copy() 覆盖（setter 是 internal，copy 是官方给的覆盖入口），
    // 覆盖所有「压在深色/中性底上的文字」令牌，避免还有漏网的白字。
    val baseColors = controller.currentColors()
    // 注意：这里必须把 appSettings 也当 key。只按 darkTheme 缓存的话，
    // 切换 monet / 换主色 / 换配色风格时颜色不会重算，界面要等重启才变。
    val tunedColors = remember(darkTheme, appSettings) {
        if (!darkTheme) {
            baseColors
        } else {
            // 接近纯白的直接换成柔和灰；本来就是彩色的只把透明度降一点点
            fun soft(c: androidx.compose.ui.graphics.Color): androidx.compose.ui.graphics.Color =
                if (c.luminance() > 0.85f) androidx.compose.ui.graphics.Color(0xFFE2E2E4)
                else c.copy(alpha = (c.alpha * 0.94f).coerceIn(0.45f, 1f))
            baseColors.copy(
                onBackground = soft(baseColors.onBackground),
                onBackgroundVariant = soft(baseColors.onBackgroundVariant),
                onSurface = soft(baseColors.onSurface),
                onSurfaceSecondary = soft(baseColors.onSurfaceSecondary),
                onSurfaceVariantSummary = soft(baseColors.onSurfaceVariantSummary),
                onSurfaceVariantActions = soft(baseColors.onSurfaceVariantActions),
                onSurfaceContainer = soft(baseColors.onSurfaceContainer),
                onSurfaceContainerVariant = soft(baseColors.onSurfaceContainerVariant),
                onSurfaceContainerHigh = soft(baseColors.onSurfaceContainerHigh),
                onSurfaceContainerHighest = soft(baseColors.onSurfaceContainerHighest),
                onSecondary = soft(baseColors.onSecondary),
                onSecondaryVariant = soft(baseColors.onSecondaryVariant),
                onSecondaryContainer = soft(baseColors.onSecondaryContainer),
                onSecondaryContainerVariant = soft(baseColors.onSecondaryContainerVariant),
                onPrimaryVariant = soft(baseColors.onPrimaryVariant),
                onPrimaryContainer = soft(baseColors.onPrimaryContainer),
                onTertiaryContainer = soft(baseColors.onTertiaryContainer),
            )
        }
    }

    MiuixTheme(
        colors = tunedColors,
        content = {
            LaunchedEffect(darkTheme) {
                val window = (context as? Activity)?.window ?: return@LaunchedEffect
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            val miuixColors = MiuixTheme.colorScheme
            // Material3 组件（对话框、输入框、下拉菜单）也套一层同色系的 MaterialTheme，
            // 否则在 Miuix 模式下会掉回 Material 默认配色，看着很割裂。
            MaterialTheme(
                colorScheme = if (darkTheme) {
                    darkColorScheme(
                        primary = miuixColors.primary,
                        onPrimary = miuixColors.onPrimary,
                        primaryContainer = miuixColors.primaryContainer,
                        onPrimaryContainer = miuixColors.onPrimaryContainer,
                        secondaryContainer = miuixColors.secondaryContainer,
                        onSecondaryContainer = miuixColors.onSecondaryContainer,
                        background = miuixColors.background,
                        onBackground = miuixColors.onBackground,
                        surface = miuixColors.surface,
                        onSurface = miuixColors.onSurface,
                        surfaceVariant = miuixColors.surfaceContainer,
                        onSurfaceVariant = miuixColors.onSurfaceVariantSummary,
                        outline = miuixColors.outline,
                    )
                } else {
                    lightColorScheme(
                        primary = miuixColors.primary,
                        onPrimary = miuixColors.onPrimary,
                        primaryContainer = miuixColors.primaryContainer,
                        onPrimaryContainer = miuixColors.onPrimaryContainer,
                        secondaryContainer = miuixColors.secondaryContainer,
                        onSecondaryContainer = miuixColors.onSecondaryContainer,
                        background = miuixColors.background,
                        onBackground = miuixColors.onBackground,
                        surface = miuixColors.surface,
                        onSurface = miuixColors.onSurface,
                        surfaceVariant = miuixColors.surfaceContainer,
                        onSurfaceVariant = miuixColors.onSurfaceVariantSummary,
                        outline = miuixColors.outline,
                    )
                },
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides miuixColors.onBackground,
                ) {
                    content()
                }
            }
        }
    )
}
