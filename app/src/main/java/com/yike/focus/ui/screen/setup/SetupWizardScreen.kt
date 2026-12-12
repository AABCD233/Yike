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
import androidx.compose.material.icons.rounded.CheckCircle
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

    val totalSteps = 5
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
            Text("一刻", fontSize = 15.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.weight(1f))
            if (step < totalSteps - 1) {
                TextButton(text = "跳过", onClick = onDone)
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
                            "一刻",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onBackground,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "番茄钟 + 待办 + 锁机，数据只存在这台手机里。\n开始使用前，先花一分钟把这些设置过一下。",
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                1 -> item {
                    StepHeader("通知", "专注结束、每日提醒都靠它。关掉就收不到提醒了。")
                    SetupCard(
                        icon = Icons.Rounded.Notifications,
                        title = "通知权限",
                        summary = "允许一刻发送通知",
                        granted = notification,
                        actionText = "去开启",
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
                2 -> item {
                    Column {
                        StepHeader("必要权限", "这几项是锁机和拦截真正生效的前提，都能之后在「我的 → 权限」里补。")
                        SetupCard(
                            icon = Icons.Rounded.Accessibility,
                            title = "无障碍",
                            summary = "锁机时拦住返回和主页键",
                            granted = accessibility,
                            actionText = "去开启",
                        ) { LockAccessibility.openSettings(context) }
                        Spacer(Modifier.height(8.dp))
                        SetupCard(
                            icon = Icons.Rounded.Layers,
                            title = "应用列表",
                            summary = "判断你在用哪个应用（硬核模式）",
                            granted = usage,
                            actionText = "去开启",
                        ) { AppGuard.openUsageAccessSettings(context) }
                        Spacer(Modifier.height(8.dp))
                        SetupCard(
                            icon = Icons.Rounded.PictureInPicture,
                            title = "悬浮窗",
                            summary = "拦截页需要盖在其他应用之上",
                            granted = overlay,
                            actionText = "去开启",
                        ) { AppGuard.openOverlaySettings(context) }
                        Spacer(Modifier.height(8.dp))
                        SetupCard(
                            icon = Icons.Rounded.NotificationsPaused,
                            title = "勿扰访问",
                            summary = "计时时自动开勿扰（可选）",
                            granted = dnd,
                            actionText = "去开启",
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
                            title = "所有文件访问",
                            summary = "选音乐目录、备份到本地（可选）",
                            granted = allFiles,
                            actionText = "去开启",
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
                3 -> item {
                    Column {
                        StepHeader(
                            "Shizuku（可选）",
                            "想让专注时自动暂停分心应用，才需要它。不装也能正常计时。",
                        )
                        SetupCard(
                            icon = Icons.Rounded.Bolt,
                            title = "Shizuku",
                            summary = when (shizuku) {
                                AppPause.State.READY -> "已授权，可在「应用集」里设置要暂停的应用"
                                AppPause.State.NO_PERMISSION -> "已安装，点一下申请授权"
                                else -> "未安装或未启动（可选，跳过也没关系）"
                            },
                            granted = shizuku == AppPause.State.READY,
                            actionText = "申请授权",
                        ) {
                            when (shizuku) {
                                AppPause.State.READY -> Unit
                                AppPause.State.NO_PERMISSION -> AppPause.requestPermission()
                                else -> android.widget.Toast.makeText(
                                    context,
                                    "未安装 Shizuku：装好并启动后再回来授权即可",
                                    android.widget.Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    }
                }
                4 -> item {
                    Column {
                        StepHeader("省电与自启动", "未豁免时深度休眠会延迟提醒，建议设为「无限制」。")
                        SetupCard(
                            icon = Icons.Rounded.Bolt,
                            title = "省电策略",
                            summary = "允许后台常驻，提醒才准",
                            granted = battery,
                            actionText = "去设置",
                        ) { OemPowerGuide.openBatteryOptimization(context) }
                        Spacer(Modifier.height(8.dp))
                        SetupCard(
                            icon = Icons.Rounded.Bolt,
                            title = "自启动权限",
                            summary = "系统不提供查询接口，请去系统设置里确认允许",
                            granted = null,
                            actionText = "前往设置",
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
                        Text("一切就绪", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
                        Spacer(Modifier.height(4.dp))
                        Text("确认下面各项状态，之后都能在设置里调整。", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                        Spacer(Modifier.height(10.dp))
                        CheckRow("通知权限", notification)
                        CheckRow("应用列表", usage)
                        CheckRow("悬浮窗", overlay)
                        CheckRow("省电策略", battery)
                        CheckRow("Shizuku（可选）", shizuku == AppPause.State.READY)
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
                        text = "上一步",
                        onClick = { step-- },
                        modifier = Modifier.weight(1f),
                    )
                }
                TextButton(
                    text = if (step == totalSteps - 1) {
                        if (readyAll) "开始使用" else "开始使用（可稍后补）"
                    } else "下一步",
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
                        if (granted) "已开启" else "未开启",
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
            if (ok) "已完成" else "未完成",
            fontSize = 12.sp,
            color = if (ok) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
        )
    }
}
