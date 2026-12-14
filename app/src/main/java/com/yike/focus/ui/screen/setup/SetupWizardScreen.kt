package com.yike.focus.ui.screen.setup

import android.content.Context
import android.os.PowerManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.yike.focus.R
import com.yike.focus.data.AppGuard
import com.yike.focus.data.AppPause
import com.yike.focus.data.Dnd
import com.yike.focus.service.LockAccessibility
import com.yike.focus.data.OemPowerGuide
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/**
 * 首次启动向导：欢迎 → 通知 → 必要权限 → Shizuku（可选） → 省电与自启动 → 一切就绪。
 * 每项都显示当前状态，可随时返回再查；右上角可跳过。
 */
@Composable
fun SetupWizardScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    var hiddenTabs by remember {
        mutableStateOf(com.yike.focus.ui.component.bottombar.TabPrefs.hidden())
    }
    var themeMode by remember {
        mutableIntStateOf(
            context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
                .getInt("color_mode", 0)
        )
    }
    // 直接写偏好，MainActivity 在监听 color_mode，改完立刻生效
    fun applyTheme(mode: Int) {
        context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
            .edit().putInt("color_mode", mode).apply()
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }

    val notification = remember(tick) {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val usage = remember(tick) { AppGuard.hasUsageAccess() }
    val overlay = remember(tick) { AppGuard.hasOverlayAccess() }
    val accessibility = remember(tick) { LockAccessibility.enabled(context) }
    val dnd = remember(tick) { Dnd.granted(context) }
    val allFiles = remember(tick) { android.os.Environment.isExternalStorageManager() }
    val battery = remember(tick) { OemPowerGuide.isIgnoringBattery(context) }
    val shizuku = remember(tick) { AppPause.state() }

    val totalSteps = 7
    val readyAll = notification && usage && overlay && battery

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(com.yike.focus.ui.theme.tpPageBg()),
    ) {
        // 顶部：应用标识 + 跳过
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_about_a1),
                contentDescription = null,
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.app_name), fontSize = 15.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.weight(1f))
            if (step < totalSteps - 1) {
                TextButton(text = stringResource(R.string.setup_wizard_skip), onClick = onDone)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (step) {
                0 -> item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(40.dp))
                        Image(
                            painter = painterResource(id = R.drawable.ic_about_a1),
                            contentDescription = null,
                            modifier = Modifier.size(96.dp).align(Alignment.CenterHorizontally),
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            stringResource(R.string.app_name),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onBackground,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.setup_wizard_welcome_body),
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(26.dp))
                        WelcomeFeature(
                            icon = Icons.Rounded.Timer,
                            title = stringResource(R.string.setup_wizard_feature_timer_title),
                            summary = stringResource(R.string.setup_wizard_feature_timer_summary),
                        )
                        WelcomeFeature(
                            icon = Icons.Rounded.Checklist,
                            title = stringResource(R.string.setup_wizard_feature_todo_title),
                            summary = stringResource(R.string.setup_wizard_feature_todo_summary),
                        )
                        WelcomeFeature(
                            icon = Icons.Rounded.Lock,
                            title = stringResource(R.string.setup_wizard_feature_lock_title),
                            summary = stringResource(R.string.setup_wizard_feature_lock_summary),
                        )
                        WelcomeFeature(
                            icon = Icons.Rounded.Insights,
                            title = stringResource(R.string.setup_wizard_feature_stats_title),
                            summary = stringResource(R.string.setup_wizard_feature_stats_summary),
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            stringResource(R.string.setup_wizard_welcome_hint),
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                1 -> item {
                    Column {
                        StepHeader(
                            stringResource(R.string.setup_wizard_theme_title),
                            stringResource(R.string.setup_wizard_theme_summary),
                        )
                        ThemeOption(
                            label = stringResource(R.string.setup_wizard_theme_system),
                            selected = themeMode == 0,
                        ) { themeMode = 0; applyTheme(0) }
                        ThemeOption(
                            label = stringResource(R.string.setup_wizard_theme_light),
                            selected = themeMode == 1,
                        ) { themeMode = 1; applyTheme(1) }
                        ThemeOption(
                            label = stringResource(R.string.setup_wizard_theme_dark),
                            selected = themeMode == 2,
                        ) { themeMode = 2; applyTheme(2) }
                    }
                }

                2 -> item {
                    Column {
                        StepHeader(
                            stringResource(R.string.setup_wizard_tabs_title),
                            stringResource(R.string.setup_wizard_tabs_summary),
                        )
                        listOf(
                            com.yike.focus.ui.component.bottombar.BottomBarDestination.Lock,
                            com.yike.focus.ui.component.bottombar.BottomBarDestination.Todo,
                            com.yike.focus.ui.component.bottombar.BottomBarDestination.Calendar,
                            com.yike.focus.ui.component.bottombar.BottomBarDestination.TodoSet,
                            com.yike.focus.ui.component.bottombar.BottomBarDestination.Stats,
                            com.yike.focus.ui.component.bottombar.BottomBarDestination.Countdown,
                            com.yike.focus.ui.component.bottombar.BottomBarDestination.Ai,
                        ).forEach { dest ->
                            val shown = dest.name !in hiddenTabs
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                onClick = {
                                    hiddenTabs = if (shown) hiddenTabs + dest.name
                                    else hiddenTabs - dest.name
                                    com.yike.focus.ui.component.bottombar.TabPrefs.setHidden(hiddenTabs)
                                },
                                showIndication = true,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        dest.icon,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        stringResource(dest.label),
                                        fontSize = 15.sp,
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (shown) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    } else {
                                        Icon(
                                            Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = colorScheme.onSurfaceVariantSummary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            stringResource(R.string.setup_wizard_tabs_hint),
                            fontSize = 11.sp,
                            lineHeight = 17.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }

                3 -> item {
                    StepHeader(
                        stringResource(R.string.setup_wizard_step_notification_title),
                        stringResource(R.string.setup_wizard_step_notification_summary),
                    )
                    SetupCard(
                        icon = Icons.Rounded.Notifications,
                        title = stringResource(R.string.permission_notification),
                        summary = stringResource(R.string.setup_wizard_permission_notification_summary),
                        granted = notification,
                        actionText = stringResource(R.string.setup_wizard_action_enable),
                    ) {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS
                                ).putExtra(
                                    android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName
                                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                }
                4 -> item {
                    Column {
                        StepHeader(
                            stringResource(R.string.setup_wizard_step_permissions_title),
                            stringResource(R.string.setup_wizard_step_permissions_summary),
                        )
                        SetupCard(
                            icon = Icons.Rounded.Accessibility,
                            title = stringResource(R.string.setup_wizard_permission_accessibility_title),
                            summary = stringResource(R.string.setup_wizard_permission_accessibility_summary),
                            granted = accessibility,
                            actionText = stringResource(R.string.setup_wizard_action_enable),
                        ) { LockAccessibility.openSettings(context) }
                        Spacer(Modifier.height(8.dp))
                        SetupCard(
                            icon = Icons.Rounded.Layers,
                            title = stringResource(R.string.setup_wizard_permission_usage_title),
                            summary = stringResource(R.string.setup_wizard_permission_usage_summary),
                            granted = usage,
                            actionText = stringResource(R.string.setup_wizard_action_enable),
                        ) { AppGuard.openUsageAccessSettings(context) }
                        Spacer(Modifier.height(8.dp))
                        SetupCard(
                            icon = Icons.Rounded.PictureInPicture,
                            title = stringResource(R.string.permission_overlay),
                            summary = stringResource(R.string.setup_wizard_permission_overlay_summary),
                            granted = overlay,
                            actionText = stringResource(R.string.setup_wizard_action_enable),
                        ) { AppGuard.openOverlaySettings(context) }
                        Spacer(Modifier.height(8.dp))
                        SetupCard(
                            icon = Icons.Rounded.NotificationsPaused,
                            title = stringResource(R.string.setup_wizard_permission_dnd_title),
                            summary = stringResource(R.string.setup_wizard_permission_dnd_summary),
                            granted = dnd,
                            actionText = stringResource(R.string.setup_wizard_action_enable),
                        ) {
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(
                                        android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
                                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        SetupCard(
                            icon = Icons.Rounded.Folder,
                            title = stringResource(R.string.setup_wizard_permission_all_files_title),
                            summary = stringResource(R.string.setup_wizard_permission_all_files_summary),
                            granted = allFiles,
                            actionText = stringResource(R.string.setup_wizard_action_enable),
                        ) {
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(
                                        android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
                                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    }
                }
                5 -> item {
                    Column {
                        StepHeader(
                            stringResource(R.string.setup_wizard_permission_shizuku_title),
                            stringResource(R.string.setup_wizard_permission_shizuku_summary),
                        )
                        SetupCard(
                            icon = Icons.Rounded.Bolt,
                            title = "Shizuku",
                            summary = when (shizuku) {
                                AppPause.State.READY -> stringResource(R.string.setup_wizard_shizuku_state_ready)
                                AppPause.State.NO_PERMISSION -> stringResource(R.string.setup_wizard_shizuku_state_no_permission)
                                else -> stringResource(R.string.setup_wizard_shizuku_state_missing)
                            },
                            granted = shizuku == AppPause.State.READY,
                            actionText = stringResource(R.string.setup_wizard_action_grant),
                        ) {
                            when (shizuku) {
                                AppPause.State.READY -> Unit
                                AppPause.State.NO_PERMISSION -> AppPause.requestPermission()
                                else -> android.widget.Toast.makeText(
                                    context,
                                    context.getString(R.string.setup_wizard_shizuku_not_installed),
                                    android.widget.Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    }
                }
                6 -> item {
                    Column {
                        StepHeader(
                            stringResource(R.string.setup_wizard_step_power_title),
                            stringResource(R.string.setup_wizard_step_power_summary),
                        )
                        SetupCard(
                            icon = Icons.Rounded.Bolt,
                            title = stringResource(R.string.setup_wizard_battery_title),
                            summary = stringResource(R.string.setup_wizard_battery_summary),
                            granted = battery,
                            actionText = stringResource(R.string.setup_wizard_action_settings),
                        ) { OemPowerGuide.openBatteryOptimization(context) }
                        Spacer(Modifier.height(8.dp))
                        SetupCard(
                            icon = Icons.Rounded.Bolt,
                            title = stringResource(R.string.setup_wizard_autostart_title),
                            summary = stringResource(R.string.setup_wizard_autostart_summary),
                            granted = null,
                            actionText = stringResource(R.string.setup_wizard_action_settings),
                        ) {
                            val intent = OemPowerGuide.autoStartIntent(context)
                            val ok = intent != null && runCatching {
                                context.startActivity(
                                    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }.isSuccess
                            if (!ok) OemPowerGuide.openAppDetails(context)
                        }

                        Spacer(Modifier.height(18.dp))
                        Text(stringResource(R.string.setup_wizard_ready_title), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.setup_wizard_ready_summary), fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                        Spacer(Modifier.height(10.dp))
                        CheckRow(stringResource(R.string.permission_notification), notification)
                        CheckRow(stringResource(R.string.setup_wizard_permission_usage_title), usage)
                        CheckRow(stringResource(R.string.permission_overlay), overlay)
                        CheckRow(stringResource(R.string.setup_wizard_battery_title), battery)
                        CheckRow(stringResource(R.string.setup_wizard_permission_shizuku_title), shizuku == AppPause.State.READY)
                    }
                }
            }
        }

        // 底部：进度点 + 上一步/下一步
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(totalSteps) { i ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = if (i == step) 18.dp else 6.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (i == step) colorScheme.primary else colorScheme.onSurfaceVariantSummary.copy(alpha = 0.3f)
                            ),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) {
                    TextButton(
                        text = stringResource(R.string.setup_wizard_prev),
                        onClick = { step-- },
                        modifier = Modifier.weight(1f),
                    )
                }
                TextButton(
                    text = if (step == totalSteps - 1) {
                        if (readyAll) {
                            stringResource(R.string.setup_wizard_start)
                        } else {
                            stringResource(R.string.setup_wizard_start_anyway)
                        }
                    } else stringResource(R.string.setup_wizard_next),
                    onClick = {
                        if (step == totalSteps - 1) onDone() else step++
                    },
                    modifier = Modifier.weight(if (step > 0) 1f else 2f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun StepHeader(title: String, summary: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 6.dp)) {
        Text(title, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        Spacer(Modifier.height(6.dp))
        Text(summary, fontSize = 13.sp, lineHeight = 20.sp, color = colorScheme.onSurfaceVariantSummary)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SetupCard(
    icon: ImageVector,
    title: String,
    summary: String,
    granted: Boolean?,
    actionText: String,
    onAction: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), onClick = onAction, showIndication = true) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (granted == true) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, color = colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(summary, fontSize = 12.sp, lineHeight = 18.sp, color = colorScheme.onSurfaceVariantSummary)
                if (granted != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (granted) stringResource(R.string.setup_wizard_status_on) else stringResource(R.string.setup_wizard_status_off),
                        fontSize = 11.sp,
                        color = if (granted) colorScheme.primary else Color(0xFFC8432B),
                    )
                }
            }
            if (granted != true) {
                Spacer(Modifier.width(8.dp))
                Text(actionText, fontSize = 12.sp, color = colorScheme.primary)
            }
        }
    }
}

@Composable
private fun CheckRow(label: String, ok: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Notifications,
            contentDescription = null,
            tint = if (ok) colorScheme.primary else colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 14.sp, color = colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text(
            if (ok) stringResource(R.string.setup_wizard_check_done) else stringResource(R.string.setup_wizard_check_pending),
            fontSize = 12.sp,
            color = if (ok) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun ThemeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        onClick = onClick,
        showIndication = true,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, fontSize = 15.sp, color = colorScheme.onSurface, modifier = Modifier.weight(1f))
            if (selected) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun WelcomeFeature(icon: ImageVector, title: String, summary: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier.size(20.dp).padding(top = 1.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colorScheme.onSurface)
            Text(summary, fontSize = 12.sp, lineHeight = 17.sp, color = colorScheme.onSurfaceVariantSummary)
        }
    }
}
