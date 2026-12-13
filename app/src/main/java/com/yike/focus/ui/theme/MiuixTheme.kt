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

    // 深色模式下 Miuix 的正文色偏亮，盯着刺眼。用 Colors.copy() 精确覆盖成柔和灰，
    // 不改组件、不逐个界面调（setter 是 internal，copy 是官方给的覆盖入口）。
    val baseColors = controller.currentColors()
    val tunedColors = remember(darkTheme) {
        if (!darkTheme) {
            baseColors
        } else {
            fun soft(c: androidx.compose.ui.graphics.Color, keep: Float) = c.copy(alpha = (c.alpha * keep).coerceIn(0.45f, 0.92f))
            baseColors.copy(
                // 正文/标题：白 → 87% 白（Material 高强调层级）
                onBackground = soft(baseColors.onBackground, 0.87f),
                onSurface = soft(baseColors.onSurface, 0.87f),
                onSurfaceContainer = soft(baseColors.onSurfaceContainer, 0.87f),
                onSurfaceContainerHigh = soft(baseColors.onSurfaceContainerHigh, 0.87f),
                onSurfaceContainerHighest = soft(baseColors.onSurfaceContainerHighest, 0.87f),
                // 次要/说明文字：再低一档，保持层级差
                onBackgroundVariant = soft(baseColors.onBackgroundVariant, 0.90f),
                onSurfaceSecondary = soft(baseColors.onSurfaceSecondary, 0.90f),
                onSurfaceVariantSummary = soft(baseColors.onSurfaceVariantSummary, 0.92f),
                onSurfaceContainerVariant = soft(baseColors.onSurfaceContainerVariant, 0.90f),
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
