package com.yike.focus.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box as LBox
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.yike.focus.R
import com.yike.focus.data.FocusLook
import com.yike.focus.data.FocusTimer
import com.yike.focus.data.LockSettings
import com.yike.focus.data.MusicPlaylist
import com.yike.focus.ui.MainActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Text

/**
 * 锁机覆盖层：锁机一开始就常驻，盖住一切（含状态栏区域），
 * 界面本身带右上角图标，所以手势回桌面时看到的仍是锁机界面。
 */
class LockOverlayService : Service() {

    private var composeView: ComposeView? = null
    private val watchdog = android.os.Handler(android.os.Looper.getMainLooper())
    private val watchdogTask = object : Runnable {
        override fun run() {
            val st = FocusTimer.state.value
            val expired = st == null || (st.isCountdown && FocusTimer.remainingSeconds(st) <= 0)
            if (expired) {
                if (st != null) {
                    FocusTimer.stop(abandoned = false)
                    com.yike.focus.data.SoundFx.done(this@LockOverlayService)
                    showDoneNotification()
                    // 先拆掉覆盖层，否则提示页会被压在下面看不见
                    composeView?.let { v ->
                        runCatching {
                            (getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v)
                        }
                    }
                    composeView = null
                    runCatching {
                        startActivity(
                            Intent(this@LockOverlayService, com.yike.focus.ui.screen.lock.LockFinishActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
                stopSelf()
                return
            }
            watchdog.postDelayed(this, 1000)
        }
    }
    private val owner = OverlayLifecycleOwner()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTI_ID, buildNotification())
        owner.onCreate()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!android.provider.Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        // 进程被杀后 START_STICKY 会用空 intent 拉起服务，但此时计时状态已经没了，
        // 直接再挂一层黑覆盖层没有意义（会闪一下才被看门狗收掉）
        if (FocusTimer.state.value == null && composeView == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (composeView == null) show()
        watchdog.removeCallbacks(watchdogTask)
        watchdog.post(watchdogTask)
        return START_STICKY
    }

    private fun show() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setBackgroundColor(Color.BLACK)
            setContent {
                LockOverlayUi(
                    onQuit = {
                        FocusTimer.stop(abandoned = true)
                        stopSelf()
                        runCatching {
                            startActivity(
                                Intent(this@LockOverlayService, MainActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            )
                        }
                    },
                )
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.OPAQUE,
        ).apply { gravity = Gravity.TOP or Gravity.START }

        runCatching {
            wm.addView(view, params)
            // 把状态栏和导航栏一起藏掉，避免锁机页顶部漏出系统栏
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                view.windowInsetsController?.let { c ->
                    c.systemBarsBehavior =
                        android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    c.hide(android.view.WindowInsets.Type.systemBars())
                }
            }
            composeView = view
            owner.onResume()
        }
    }

    override fun onDestroy() {
        watchdog.removeCallbacks(watchdogTask)
        composeView?.let { v ->
            runCatching {
                (getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v)
            }
        }
        composeView = null
        owner.onPause()
        owner.onDestroy()
        super.onDestroy()
    }

    private fun showFinishDialog() {
        runCatching {
            val dialog = android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("锁机结束")
                .setMessage("时间到了，可以拿起手机了。")
                .setCancelable(false)
                .setPositiveButton("好") { d, _ ->
                    d.dismiss()
                    stopSelf()
                    runCatching {
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        )
                    }
                }
                .create()
            dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
            dialog.show()
        }
    }

    private fun showDoneNotification() {
        runCatching {
            val manager = getSystemService(NotificationManager::class.java)
            val ch = "lock_done"
            if (manager.getNotificationChannel(ch) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(ch, "锁机完成", NotificationManager.IMPORTANCE_HIGH)
                )
            }
            val pending = PendingIntent.getActivity(
                this, 1,
                Intent(this, com.yike.focus.ui.screen.lock.LockFinishActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            manager.notify(2005, NotificationCompat.Builder(this, ch)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("锁机结束")
                .setContentText("时间到了，可以拿起手机了")
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build())
        }
    }

    private fun buildNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "锁机", NotificationManager.IMPORTANCE_MIN).apply {
                    setShowBadge(false)
                    setSound(null, null)
                }
            )
        }
        val pending = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("锁机进行中")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(pending)
            .build()
    }

    companion object {
        private const val CHANNEL = "lock_overlay"
        private const val NOTI_ID = 2004

        fun start(context: Context) {
            if (!android.provider.Settings.canDrawOverlays(context)) return
            runCatching { context.startForegroundService(Intent(context, LockOverlayService::class.java)) }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, LockOverlayService::class.java)) }
        }
    }
}

@Composable
private fun LockOverlayUi(onQuit: () -> Unit) {
    var bgIndex by remember { mutableIntStateOf(LockSettings.bgPreset) }
    var showBg by remember { mutableStateOf(false) }
    var bgImage by remember { mutableStateOf(LockSettings.imagePath) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var clock by remember { mutableStateOf(now()) }
    var dateLine by remember { mutableStateOf(dateText()) }
    var period by remember { mutableStateOf(periodText()) }
    var remain by remember { mutableStateOf(remainText()) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            val st = FocusTimer.state.value
            // 到期由服务层的看门狗统一处理（播提示音、发通知、开完成页），这里只管刷新界面
            if (st == null) return@LaunchedEffect
            clock = now()
            dateLine = dateText()
            period = periodText()
            remain = remainText()
            bgImage = LockSettings.imagePath
        }
    }

    val bitmap = remember(bgImage) {
        bgImage?.let { path ->
            runCatching {
                android.graphics.BitmapFactory.decodeFile(
                    path, android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }
                )?.asImageBitmap()
            }.getOrNull()
        }
    }

    val raw = FocusLook.backgroundColors.getOrElse(bgIndex) { 0xFF15171C }
    val safe = if ((raw ushr 24) == 0L) 0xFF15171C else raw

    Box(modifier = Modifier.fillMaxSize().background(ComposeColor(safe.toInt()))) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(modifier = Modifier.fillMaxSize().background(ComposeColor.Black.copy(alpha = 0.35f)))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (LockSettings.allowQuit) {
                    OverlayIcon(
                        icon = Icons.Rounded.Close,
                        onClick = onQuit,
                    )
                }

            }
            Spacer(Modifier.height(10.dp))
            Text("锁机中 · 剩余 $remain", fontSize = 13.sp, color = ComposeColor.White.copy(alpha = 0.7f))
            Spacer(Modifier.weight(1f))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(clock, fontSize = 52.sp, fontWeight = FontWeight.Light, color = ComposeColor.White)
                Spacer(Modifier.height(6.dp))
                Text(dateLine, fontSize = 14.sp, color = ComposeColor.White.copy(alpha = 0.8f))
                Spacer(Modifier.height(18.dp))
                Text("本次锁机时间", fontSize = 12.sp, color = ComposeColor.White.copy(alpha = 0.55f))
                Text(period, fontSize = 14.sp, color = ComposeColor.White.copy(alpha = 0.9f))
            }
            Spacer(Modifier.weight(1f))
            Text(
                "放下手机，做点别的事；这期间退出会回到这里",
                fontSize = 11.sp,
                color = ComposeColor.White.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
        }
    }

    if (showBg) {
        top.yukonga.miuix.kmp.overlay.OverlayDialog(
            show = true,
            title = "锁机背景",
            summary = "选一个纯色，或者用自己的图片",
            onDismissRequest = { showBg = false },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FocusLook.backgroundColors.forEachIndexed { index, value ->
                        Box(
                            modifier = Modifier
                                .size(if (index == bgIndex) 36.dp else 30.dp)
                                .clip(CircleShape)
                                .background(ComposeColor(if ((value ushr 24) == 0L) 0xFF3A3A42 else value))
                                .clickable {
                                    bgIndex = index
                                    LockSettings.bgPreset = index
                                    LockSettings.imagePath = null
                                    bgImage = null
                                },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                top.yukonga.miuix.kmp.basic.TextButton(
                    text = "从相册选图",
                    onClick = {
                        showBg = false
                        runCatching {
                            ctx.startActivity(
                                Intent(ctx, com.yike.focus.ui.screen.lock.LockPickImageActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun OverlayIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .padding(start = 10.dp)
            .size(38.dp)
            .clip(CircleShape)
            .background(
                if (active) ComposeColor.White.copy(alpha = 0.30f)
                else ComposeColor.White.copy(alpha = 0.14f)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ComposeColor.White.copy(alpha = if (active) 1f else 0.85f),
        )
    }
}

// 这几个每秒都会被重组调用一次，别每次都 new 格式化器；
// DateTimeFormatter 是不可变的，线程安全，可以当常量放着
private val TIME_FMT = java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")
private val DATE_FMT = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd EEEE", java.util.Locale.CHINA)
private val HHMM_FMT = java.time.format.DateTimeFormatter.ofPattern("HH:mm")

private fun now(): String = java.time.LocalTime.now().format(TIME_FMT)

private fun dateText(): String = java.time.LocalDate.now().format(DATE_FMT)

private fun periodText(): String {
    val st = FocusTimer.state.value ?: return ""
    val zone = java.time.ZoneId.systemDefault()
    val start = java.time.Instant.ofEpochMilli(st.startWall).atZone(zone)
    val end = java.time.Instant.ofEpochMilli(st.startWall + st.totalSeconds * 1000L).atZone(zone)
    return "${start.format(HHMM_FMT)} - ${end.format(HHMM_FMT)}"
}

private fun remainText(): String {
    val st = FocusTimer.state.value ?: return "00:00"
    val r = FocusTimer.remainingSeconds(st).coerceAtLeast(0)
    return "%02d:%02d".format(r / 60, r % 60)
}

private class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val savedController = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val viewModelStore = ViewModelStore()
    override val savedStateRegistry: SavedStateRegistry get() = savedController.savedStateRegistry

    fun onCreate() {
        savedController.performRestore(null)
        registry.currentState = Lifecycle.State.CREATED
    }

    fun onResume() {
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun onPause() {
        registry.currentState = Lifecycle.State.CREATED
    }

    fun onDestroy() {
        registry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}
