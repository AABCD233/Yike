package com.yike.focus.ui.screen.permission

import android.content.Context
import android.os.PowerManager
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.yike.focus.R
import com.yike.focus.data.AppGuard
import com.yike.focus.ui.navigation3.LocalNavigator
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import kotlinx.coroutines.delay

/** 权限页：只放这个 App 真正用到的四项 */
@Composable
fun PermissionScreen() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1200)
            tick++
        }
    }

    val appList = remember(tick) { AppGuard.hasUsageAccess() }
    val overlay = remember(tick) { AppGuard.hasOverlayAccess() }
    val notification = remember(tick) {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val battery = remember(tick) {
        (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .isIgnoringBatteryOptimizations(context.packageName)
    }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 6.dp, end = 16.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { navigator.pop() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = colorScheme.onBackground)
            }
            Text(stringResource(R.string.permission_page_title), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                PermissionRow(
                    icon = Icons.Rounded.Layers,
                    title = stringResource(R.string.setup_wizard_permission_usage_title),
                    summary = stringResource(R.string.permission_page_usage_summary),
                    granted = appList,
                    actionText = stringResource(R.string.setup_wizard_action_enable),
                    onAction = { AppGuard.openUsageAccessSettings(context) },
                )
            }
            item {
                PermissionRow(
                    icon = Icons.Rounded.PictureInPicture,
                    title = stringResource(R.string.permission_page_overlay_title),
                    summary = stringResource(R.string.setup_wizard_permission_overlay_summary),
                    granted = overlay,
                    actionText = stringResource(R.string.setup_wizard_action_enable),
                    onAction = { AppGuard.openOverlaySettings(context) },
                )
            }
            item {
                val shizukuState = remember(tick) { com.yike.focus.data.AppPause.state() }
                PermissionRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.setup_wizard_permission_shizuku_title),
                    summary = stringResource(R.string.permission_page_shizuku_summary),
                    granted = shizukuState == com.yike.focus.data.AppPause.State.READY,
                    actionText = stringResource(R.string.setup_wizard_action_grant),
                    onAction = {
                        when (com.yike.focus.data.AppPause.state()) {
                            com.yike.focus.data.AppPause.State.READY -> Unit
                            com.yike.focus.data.AppPause.State.NO_PERMISSION ->
                                com.yike.focus.data.AppPause.requestPermission()
                            else -> android.widget.Toast.makeText(
                                context,
                                context.getString(R.string.permission_page_shizuku_not_installed),
                                android.widget.Toast.LENGTH_LONG,
                            ).show()
                        }
                    },
                )
            }
            item {
                PermissionRow(
                    icon = Icons.Rounded.Notifications,
                    title = stringResource(R.string.permission_notification),
                    summary = stringResource(R.string.permission_page_notification_summary),
                    granted = notification,
                    actionText = stringResource(R.string.setup_wizard_action_enable),
                    onAction = {
                        val intent = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                    },
                )
            }
            item {
                PermissionRow(
                    icon = Icons.Rounded.Accessibility,
                    title = stringResource(R.string.permission_page_accessibility_title),
                    summary = stringResource(R.string.permission_page_accessibility_summary),
                    granted = com.yike.focus.service.LockAccessibility.enabled(context),
                    actionText = stringResource(R.string.setup_wizard_action_enable),
                    onAction = { com.yike.focus.service.LockAccessibility.openSettings(context) },
                )
            }
            item {
                PermissionRow(
                    icon = Icons.Rounded.NotificationsPaused,
                    title = stringResource(R.string.setup_wizard_permission_dnd_title),
                    summary = stringResource(R.string.permission_page_dnd_summary),
                    granted = com.yike.focus.data.Dnd.granted(),
                    actionText = stringResource(R.string.setup_wizard_action_enable),
                    onAction = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                )
            }
            item {
                PermissionRow(
                    icon = Icons.Rounded.FolderOpen,
                    title = stringResource(R.string.setup_wizard_permission_all_files_title),
                    summary = stringResource(R.string.permission_page_all_files_summary),
                    granted = android.os.Environment.isExternalStorageManager(),
                    actionText = stringResource(R.string.setup_wizard_action_enable),
                    onAction = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                                    .setData(android.net.Uri.parse("package:${context.packageName}"))
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                )
            }



            item {
                var showGuide by remember { mutableStateOf(false) }
                PermissionRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.permission_page_keepalive_title),
                    summary = stringResource(R.string.permission_page_keepalive_summary),
                    granted = com.yike.focus.data.OemPowerGuide.isIgnoringBattery(context),
                    actionText = stringResource(R.string.setup_wizard_action_settings),
                    onAction = { showGuide = true },
                )
                if (showGuide) {
                    com.yike.focus.ui.component.BackEndGuideDialog(onDismiss = { showGuide = false })
                }
            }

            item {
                PermissionRow(
                    icon = Icons.Rounded.BatterySaver,
                    title = stringResource(R.string.permission_page_battery_title),
                    summary = stringResource(R.string.permission_page_battery_summary),
                    granted = battery,
                    actionText = stringResource(R.string.setup_wizard_action_settings),
                    onAction = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    summary: String,
    granted: Boolean?,
    actionText: String,
    onAction: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(end = 12.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontSize = 15.sp, color = colorScheme.onSurface)
                    Spacer(Modifier.padding(start = 6.dp))
                    if (granted != null) {
                        Text(
                            if (granted) stringResource(R.string.setup_wizard_status_on) else stringResource(R.string.setup_wizard_status_off),
                            fontSize = 11.sp,
                            color = if (granted) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(summary, fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            }
            if (granted != true) {
                Card(onClick = onAction, showIndication = true) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(actionText, fontSize = 13.sp, color = colorScheme.primary)
                    }
                }
            }
        }
    }
}
