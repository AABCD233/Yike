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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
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
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = colorScheme.onBackground)
            }
            Text("权限", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                PermissionRow(
                    icon = Icons.Rounded.Layers,
                    title = "应用列表",
                    summary = "读取「正在使用哪个 App」，硬核模式靠它判断要不要拦",
                    granted = appList,
                    actionText = "去开启",
                    onAction = { AppGuard.openUsageAccessSettings(context) },
                )
            }
            item {
                PermissionRow(
                    icon = Icons.Rounded.PictureInPicture,
                    title = "显示在其他应用上层",
                    summary = "拦截页要盖在其他应用之上",
                    granted = overlay,
                    actionText = "去开启",
                    onAction = { AppGuard.openOverlaySettings(context) },
                )
            }
            item {
                PermissionRow(
                    icon = Icons.Rounded.Notifications,
                    title = "通知",
                    summary = "番茄结束、离开计时页的提醒",
                    granted = notification,
                    actionText = "去开启",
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
                    title = "无障碍（锁机用）",
                    summary = "锁机时拦住返回/主页键，并把锁机页拉回前台",
                    granted = com.yike.focus.service.LockAccessibility.enabled(context),
                    actionText = "去开启",
                    onAction = { com.yike.focus.service.LockAccessibility.openSettings(context) },
                )
            }
            item {
                PermissionRow(
                    icon = Icons.Rounded.NotificationsPaused,
                    title = "勿扰访问",
                    summary = "计时开始自动开勿扰、结束自动关",
                    granted = com.yike.focus.data.Dnd.granted(),
                    actionText = "去开启",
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
                    title = "所有文件访问",
                    summary = "选音乐目录、读取本地音频要用",
                    granted = android.os.Environment.isExternalStorageManager(),
                    actionText = "去开启",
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
                PermissionRow(
                    icon = Icons.Rounded.Notifications,
                    title = "10 秒后测试闹钟",
                    summary = "点完退出 App；10 秒后收到通知=正常。日志见 下载/一刻/alarm_log.txt",
                    granted = null,
                    actionText = "测试",
                    onAction = {
                        val result = runCatching {
                            val alarm = context.getSystemService(android.app.AlarmManager::class.java)
                                ?: error("取不到 AlarmManager")
                            val canExact = android.os.Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms()
                            val pending = android.app.PendingIntent.getBroadcast(
                                context, 999,
                                android.content.Intent(context, com.yike.focus.receiver.TestAlarmReceiver::class.java),
                                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                            )
                            val at = System.currentTimeMillis() + 10_000L
                            val show = android.app.PendingIntent.getActivity(
                                context, 998,
                                android.content.Intent(context, com.yike.focus.ui.MainActivity::class.java),
                                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                            )
                            if (alarm == null) error("AlarmManager 为空")
                            if (!canExact) error("系统没给精确闹钟权限")
                            alarm.setAlarmClock(android.app.AlarmManager.AlarmClockInfo(at, show), pending)
                            val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                                .format(java.util.Date(at))
                            "已排上 $time（精确=$canExact）"
                        }
                        val message = result.getOrElse { "排闹钟失败：${it.message}" }
                        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
                        android.util.Log.i("YikeAlarm", "test schedule: $message")
                        runCatching {
                            java.io.File(context.filesDir, "alarm_log.txt")
                                .appendText(message + "\n")
                        }
                    },
                )
            }
            item {
                PermissionRow(
                    icon = Icons.Rounded.Sync,
                    title = "10 秒后测试后台任务",
                    summary = "点完划掉 App，10 秒后也该收到通知（JobScheduler）",
                    granted = null,
                    actionText = "测试",
                    onAction = {
                        com.yike.focus.data.ReminderJob.scheduleTest(context)
                        android.widget.Toast.makeText(
                            context, "已排后台任务，划掉 App 等 10-30 秒", android.widget.Toast.LENGTH_LONG
                        ).show()
                        runCatching {
                            java.io.File(context.filesDir, "alarm_log.txt")
                                .appendText("已排后台任务测试\n")
                        }
                    },
                )
            }
            item {
                var showLog by remember { mutableStateOf(false) }
                PermissionRow(
                    icon = Icons.Rounded.Description,
                    title = "查看闹钟日志",
                    summary = "看闹钟有没有真的送达",
                    granted = null,
                    actionText = "查看",
                    onAction = { showLog = true },
                )
                if (showLog) {
                    val text = remember { 
                        runCatching {
                            java.io.File(context.filesDir, "alarm_log.txt").readText()
                        }.getOrDefault("还没有日志")
                    }
                    top.yukonga.miuix.kmp.overlay.OverlayDialog(
                        show = true,
                        title = "闹钟日志",
                        onDismissRequest = { showLog = false },
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(text, fontSize = 12.sp, color = colorScheme.onSurface)
                            Spacer(Modifier.height(10.dp))
                            top.yukonga.miuix.kmp.basic.TextButton(
                                text = "关闭",
                                onClick = { showLog = false },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            item {
                var showGuide by remember { mutableStateOf(false) }
                PermissionRow(
                    icon = Icons.Rounded.Bolt,
                    title = "后台保活设置",
                    summary = "关闭电池优化 + 允许自启动 / 锁定后台",
                    granted = com.yike.focus.data.OemPowerGuide.isIgnoringBattery(context),
                    actionText = "去设置",
                    onAction = { showGuide = true },
                )
                if (showGuide) {
                    com.yike.focus.ui.component.BackEndGuideDialog(onDismiss = { showGuide = false })
                }
            }
            item {
                val alarm = context.getSystemService(android.app.AlarmManager::class.java)
                val canExact = alarm == null || android.os.Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms()
                PermissionRow(
                    icon = Icons.Rounded.Schedule,
                    title = "精确闹钟",
                    summary = "每日提醒、定时锁机准点触发；关掉定时锁机也会被系统延后",
                    granted = canExact,
                    actionText = "去设置",
                    onAction = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                    .setData(android.net.Uri.parse("package:${context.packageName}"))
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                )
            }
            item {
                PermissionRow(
                    icon = Icons.Rounded.BatterySaver,
                    title = "忽略电池优化",
                    summary = "后台计时和守护不被系统清理",
                    granted = battery,
                    actionText = "去设置",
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
                            if (granted) "已开启" else "未开启",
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
