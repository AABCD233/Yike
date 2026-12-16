package com.yike.focus.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults.flingBehavior
import androidx.compose.foundation.pager.PagerDefaults.pageNestedScrollConnection
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import com.yike.focus.ui.component.bottombar.BottomBar
import com.yike.focus.ui.component.bottombar.MainPagerState
import com.yike.focus.ui.component.bottombar.SideRail
import com.yike.focus.ui.component.bottombar.rememberMainPagerState
import com.yike.focus.ui.component.bottombar.useNavigationRail
import com.yike.focus.ui.navigation3.LocalNavigator
import com.yike.focus.ui.navigation3.Navigator
import com.yike.focus.ui.navigation3.Route
import com.yike.focus.ui.navigation3.rememberNavigator
import com.yike.focus.ui.screen.about.AboutScreen
import com.yike.focus.ui.screen.colorpalette.ColorPaletteScreen
import com.yike.focus.ui.screen.boost.BoostScreen
import com.yike.focus.ui.screen.breathe.BreatheScreen
import com.yike.focus.ui.screen.locksettings.LockSettingsScreen
import com.yike.focus.ui.screen.finish.FinishScreen
import com.yike.focus.ui.screen.focussettings.FocusSettingsScreen
import com.yike.focus.ui.screen.focus.FocusScreen
import com.yike.focus.ui.screen.history.HistoryScreen
import com.yike.focus.ui.screen.lock.LockActiveScreen
import com.yike.focus.ui.screen.lock.LockScreen
import com.yike.focus.ui.screen.me.MeScreen
import com.yike.focus.ui.screen.music.MusicScreen
import com.yike.focus.ui.screen.stats.StatsScreen
import com.yike.focus.ui.screen.whitelist.WhitelistOpenScreen
import com.yike.focus.ui.screen.whitelist.WhitelistScreen
import com.yike.focus.ui.screen.todo.TodoScreen
import com.yike.focus.ui.screen.todoset.TodoSetScreen
import com.yike.focus.ui.screen.permission.PermissionScreen
import com.yike.focus.ui.screen.settings.SettingPager
import com.yike.focus.ui.theme.TemplateTheme
import com.yike.focus.ui.theme.LocalColorMode
import com.yike.focus.ui.theme.LocalEnableBlur
import com.yike.focus.ui.theme.LocalEnableFloatingBottomBar
import com.yike.focus.ui.theme.LocalEnableFloatingBottomBarBlur
import com.yike.focus.ui.util.rememberBlurBackdrop
import com.yike.focus.ui.util.rememberContentReady
import com.yike.focus.ui.viewmodel.MainActivityViewModel
import com.yike.focus.data.FocusTimer
import com.yike.focus.ui.util.Notify
import com.yike.focus.ui.viewmodel.MainPagerConfig
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerInterceptionMode
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_FOCUS = "open_focus"
        const val EXTRA_SHOW_FINISH = "show_finish"
    }

    private val intentState = MutableStateFlow(0)

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val appContext = LocalContext.current
            var onboarded by remember {
                mutableStateOf(
                    appContext.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
                        .getBoolean("onboarded", false)
                )
            }
            var disclaimerOk by remember {
                mutableStateOf(
                    appContext.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
                        .getBoolean("disclaimer_accepted", false)
                )
            }
            var showSponsor by remember { mutableStateOf(false) }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                if (com.yike.focus.data.SponsorPrompt.shouldShow()) showSponsor = true
            }
            if (!onboarded && !disclaimerOk) {
                com.yike.focus.ui.theme.TemplateTheme {
                    com.yike.focus.ui.screen.setup.DisclaimerScreen(
                        onAccept = {
                            appContext.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
                                .edit().putBoolean("disclaimer_accepted", true).apply()
                            disclaimerOk = true
                        },
                        onReject = { (appContext as? android.app.Activity)?.finish() },
                    )
                }
                return@setContent
            }
            if (!onboarded) {
                com.yike.focus.ui.theme.TemplateTheme {
                    com.yike.focus.ui.screen.setup.SetupWizardScreen(
                        onDone = {
                            appContext.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
                                .edit().putBoolean("onboarded", true).apply()
                            onboarded = true
                        },
                    )
                }
                return@setContent
            }
            RequestNotificationPermission()
            LaunchedEffect(Unit) {
                com.yike.focus.data.UpdateChecker.cleanup(appContext)
                if (com.yike.focus.data.UpdateChecker.autoCheck) {
                    com.yike.focus.data.UpdateChecker.check(silent = true) { }
                }
            }
            FocusLeavingReminder()
            DesktopGuard()
            AppForegroundTracker()
            AutoBackupCheck()
            val viewModel = viewModel<MainActivityViewModel>()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val selectedMainPage by viewModel.selectedMainPage.collectAsStateWithLifecycle()
            val appSettings = uiState.appSettings
            val uiMode = uiState.uiMode
            val darkMode = appSettings.colorMode.isDark || (appSettings.colorMode.isSystem && isSystemInDarkTheme())

            DisposableEffect(darkMode) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { darkMode },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { darkMode },
                )
                window.isNavigationBarContrastEnforced = false
                onDispose { }
            }

            val navigator = rememberNavigator(Route.Main)
            // 从别的应用切回来时，返回动画还没走完就弹窗会把动画卡住，所以延后一拍再弹
            var celebrateReady by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
            var goalReady by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
            // 完成提示也要等页面切换动画结束再弹
            var finishReady by remember { androidx.compose.runtime.mutableStateOf<com.yike.focus.data.RoundEvent.FinishInfo?>(null) }
            val finishPending = com.yike.focus.data.RoundEvent.finish
            androidx.compose.runtime.LaunchedEffect(finishPending) {
                if (finishPending == null) {
                    finishReady = null
                } else {
                    finishReady = null
                    kotlinx.coroutines.delay(600)
                    finishReady = finishPending
                }
            }
            val celebratePending = com.yike.focus.data.RoundEvent.celebrateTitle
            androidx.compose.runtime.LaunchedEffect(celebratePending) {
                if (celebratePending == null) {
                    celebrateReady = null
                } else {
                    celebrateReady = null
                    kotlinx.coroutines.delay(600)
                    celebrateReady = celebratePending
                }
            }
            val goalPending = com.yike.focus.data.RoundEvent.goalReached
            androidx.compose.runtime.LaunchedEffect(goalPending) {
                if (goalPending == null) {
                    goalReady = null
                } else {
                    goalReady = null
                    kotlinx.coroutines.delay(600)
                    goalReady = goalPending
                }
            }
            // 用 intentState 当 key：onNewIntent 里 setIntent 之后要重新读，
            // 以前读的是普通变量，第二次通知点进来不会再跳转（而且 extra 没清会重复触发）
            val intentTick by intentState.collectAsStateWithLifecycle()
            LaunchedEffect(intentTick) {
                val i = intent ?: return@LaunchedEffect
                if (i.getBooleanExtra(EXTRA_OPEN_FOCUS, false)) {
                    i.removeExtra(EXTRA_OPEN_FOCUS)
                    navigator.push(Route.Focus)
                }
                if (i.getBooleanExtra(EXTRA_SHOW_FINISH, false)) {
                    i.removeExtra(EXTRA_SHOW_FINISH)
                    navigator.push(Route.Finish)
                }
            }
            val runningFocus by FocusTimer.state.collectAsStateWithLifecycle()
            val context = LocalContext.current
            LaunchedEffect(runningFocus != null, runningFocus?.kind) {
                val running = runningFocus
                if (running != null && (running.kind == "focus" || running.kind == "lock")) {
                    if (com.yike.focus.data.BoostSettings.dnd) com.yike.focus.data.Dnd.enable()
                } else {
                    com.yike.focus.data.Dnd.disable()
                }
                val active = runningFocus?.kind == "focus"
                if (active) {
                    com.yike.focus.service.FloatingBubbleService.start(context)
                } else {
                    com.yike.focus.service.FloatingBubbleService.stop(context)
                }
                runCatching {
                    val am = context.getSystemService(android.app.ActivityManager::class.java)
                    am?.appTasks?.firstOrNull()
                        ?.setExcludeFromRecents(active && com.yike.focus.data.BoostSettings.hideRecents)
                }
                val locking = running?.kind == "lock"
                if (locking) {
                    com.yike.focus.service.LockOverlayService.start(context)
                } else {
                    com.yike.focus.service.LockOverlayService.stop(context)
                }
                if (locking || (active && (com.yike.focus.data.BoostSettings.hardcore || com.yike.focus.data.BoostSettings.blockDesktop))) {
                    com.yike.focus.service.GuardService.start(context)
                } else {
                    com.yike.focus.service.GuardService.stop(context)
                }
            }
            val systemDensity = LocalDensity.current
            val density = remember(systemDensity, uiState.pageScale) {
                // pageScale 存在 prefs 里，加个范围保护，异常值会把整个界面撑爆/缩没
                Density(systemDensity.density * uiState.pageScale.coerceIn(0.5f, 2f), systemDensity.fontScale)
            }

            CompositionLocalProvider(
                LocalNavigator provides navigator,
                LocalDensity provides density,
                LocalColorMode provides appSettings.colorMode.value,
                LocalEnableBlur provides uiState.enableBlur,
                LocalEnableFloatingBottomBar provides uiState.enableFloatingBottomBar,
                LocalEnableFloatingBottomBarBlur provides uiState.enableFloatingBottomBarBlur,
                LocalUiMode provides uiMode,
            ) {
                TemplateTheme(appSettings = appSettings, uiMode = uiMode) {
                    val swipeDismiss = if (uiState.enableSwipeDismiss) {
                        if (LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl) {
                            NavSwipeDirection.RightToLeft
                        } else {
                            NavSwipeDirection.LeftToRight
                        }
                    } else {
                        NavSwipeDirection.None
                    }
                    val mainScreenEntry = @Composable {
                        MainScreen(
                            initialPage = selectedMainPage,
                            pagerInterceptionMode = uiState.pagerInterceptionMode,
                            onPageChanged = viewModel::setSelectedMainPage,
                        )
                    }

                    val navDisplay = @Composable {
                        NavDisplay(
                            backStack = navigator.backStack,
                            effects = NavDisplayEffects(cornerClipRadius = rememberNavSystemCornerRadius()),
                            onBack = {
                                navigator.pop()
                            },
                        ) {
                            entry<Route.Main>(swipeDismiss = swipeDismiss) { mainScreenEntry() }
                            entry<Route.AiSettings>(swipeDismiss = swipeDismiss) {
                                com.yike.focus.ui.screen.ai.AiSettingsScreen(onBack = { navigator.pop() })
                            }
                            entry<Route.About>(swipeDismiss = swipeDismiss) { AboutScreen() }
                            entry<Route.ColorPalette>(swipeDismiss = swipeDismiss) { ColorPaletteScreen() }
                            entry<Route.Permissions>(swipeDismiss = swipeDismiss) { PermissionScreen() }
                            entry<Route.Home>(swipeDismiss = swipeDismiss) { mainScreenEntry() }
                            entry<Route.Settings>(swipeDismiss = swipeDismiss) { SettingPager(navigator, androidx.compose.ui.unit.Dp(0f)) }
                            entry<Route.Focus>(swipeDismiss = NavSwipeDirection.None) { FocusScreen(navigator) }
                            entry<Route.History>(swipeDismiss = swipeDismiss) { HistoryScreen(navigator) }
                            entry<Route.Licenses>(swipeDismiss = swipeDismiss) {
                                com.yike.focus.ui.screen.licenses.LicensesScreen(navigator)
                            }
                            entry<Route.TabSettings>(swipeDismiss = swipeDismiss) {
                                com.yike.focus.ui.screen.tabsettings.TabSettingsScreen(navigator)
                            }
                            entry<Route.Countdown>(swipeDismiss = swipeDismiss) { com.yike.focus.ui.screen.countdown.CountdownScreen(navigator) }
                            entry<Route.LockActive>(swipeDismiss = NavSwipeDirection.None) { LockActiveScreen(onExit = { navigator.pop() }) }
                            entry<Route.Whitelist>(swipeDismiss = swipeDismiss) { WhitelistScreen(navigator) }
                            entry<Route.WhitelistOpen>(swipeDismiss = swipeDismiss) { WhitelistOpenScreen(navigator) }
                            entry<Route.Boost>(swipeDismiss = swipeDismiss) { BoostScreen() }
                            entry<Route.BackupPage>(swipeDismiss = swipeDismiss) {
                                com.yike.focus.ui.screen.backup.BackupScreen(onBack = { navigator.pop() })
                            }
                            entry<Route.SetupWizard>(swipeDismiss = swipeDismiss) {
                                com.yike.focus.ui.screen.setup.SetupWizardScreen(
                                    onDone = { navigator.pop() },
                                )
                            }
                            entry<Route.AppSets>(swipeDismiss = swipeDismiss) {
                                com.yike.focus.ui.screen.appsets.AppSetsScreen(
                                    onBack = { navigator.pop() },
                                    onNew = {
                                        com.yike.focus.ui.screen.appsets.AppSetDraft.reset()
                                        navigator.push(Route.AppSetEdit)
                                    },
                                    onEdit = { set ->
                                        com.yike.focus.ui.screen.appsets.AppSetDraft.load(set)
                                        navigator.push(Route.AppSetEdit)
                                    },
                                )
                            }
                            entry<Route.AppSetEdit>(swipeDismiss = swipeDismiss) {
                                com.yike.focus.ui.screen.appsets.AppSetEditScreen(
                                    onBack = { navigator.pop() },
                                    onPickApps = { navigator.push(Route.AppSetPicker) },
                                    onDone = { navigator.pop() },
                                )
                            }
                            entry<Route.AppSetPicker>(swipeDismiss = swipeDismiss) {
                                com.yike.focus.ui.screen.appsets.AppSetPickerScreen(onBack = { navigator.pop() })
                            }
                            entry<Route.Music>(swipeDismiss = swipeDismiss) { MusicScreen(navigator) }
                            entry<Route.Finish>(swipeDismiss = NavSwipeDirection.None) { FinishScreen(navigator) }
                            entry<Route.FocusSettings>(swipeDismiss = swipeDismiss) { FocusSettingsScreen() }
                            entry<Route.Breathe>(swipeDismiss = swipeDismiss) { BreatheScreen(navigator) }
                            entry<Route.LockSettingsRoute>(swipeDismiss = swipeDismiss) { LockSettingsScreen() }
                        }
                    }

                    when (uiMode) {
                        UiMode.Material -> androidx.compose.material3.Scaffold {
                            navDisplay()
                            com.yike.focus.ui.component.UpdateDialog()
                            if (showSponsor) {
                                com.yike.focus.ui.component.SponsorDialog(
                                    title = "如果您觉得「一刻」不错，不妨赞助开发者吧(T_T)",
                                    summary = "自愿赞助，本app不强制收费",
                                    onDismiss = {
                                        showSponsor = false
                                        com.yike.focus.data.SponsorPrompt.markShown()
                                    },
                                )
                            }
                            com.yike.focus.ui.component.ShareCardDialog()
                            finishReady?.let { info ->
                                com.yike.focus.ui.component.miuix.ConfirmDialog(
                                    show = true,
                                    title = if (info.isRest) "休息结束" else "完成一个番茄",
                                    summary = if (info.isRest) {
                                        "今天已经完成 ${com.yike.focus.data.PomodoroSettings.roundIndex} 个番茄，继续吗？"
                                    } else {
                                        "「${info.title}」专注 ${info.seconds / 60} 分钟，今日第 ${com.yike.focus.data.TodoStore.todayCount(com.yike.focus.data.PomodoroSettings.lastTodoId)} 个"
                                    },
                                    confirmText = if (info.isRest) "再来一个" else "休息 ${info.breakMinutes} 分钟",
                                    dismissText = "结束",
                                    onConfirm = {
                                        com.yike.focus.data.RoundEvent.finish = null
                                        if (info.isRest) {
                                            com.yike.focus.data.TodoStore.todo(com.yike.focus.data.PomodoroSettings.lastTodoId)
                                                ?.let { com.yike.focus.data.StartTodo.start(it) }
                                            navigator.push(Route.Focus)
                                        } else {
                                            com.yike.focus.data.FocusTimer.startRest(
                                                info.breakMinutes,
                                                long = info.isLongBreak,
                                                todoId = com.yike.focus.data.PomodoroSettings.lastTodoId.takeIf { it != 0L },
                                                todoTitle = info.title,
                                            )
                                            navigator.push(Route.Focus)
                                        }
                                    },
                                    onDismiss = {
                                        com.yike.focus.data.RoundEvent.finish = null
                                    },
                                )
                            }
                            // 定目标做满总时长时的提示（和恭喜弹窗错开，别叠在一起）
                            goalReady?.let { name ->
                                if (celebrateReady == null) {
                                    com.yike.focus.ui.component.miuix.ConfirmDialog(
                                        show = true,
                                        title = "目标达成",
                                        summary = "「$name」的目标时长已经做满，厉害！",
                                        confirmText = "去打卡分享",
                                        dismissText = "关闭",
                                        onConfirm = {
                                            com.yike.focus.data.RoundEvent.goalReached = null
                                            com.yike.focus.data.ShareEvent.show.value = true
                                        },
                                        onDismiss = {
                                            com.yike.focus.data.RoundEvent.goalReached = null
                                        },
                                    )
                                }
                            }
                            // 完成待办/清单的恭喜弹窗：等页面切换动画结束再显示，避免把返回动画卡住
                            celebrateReady?.let { name ->
                                com.yike.focus.ui.component.miuix.ConfirmDialog(
                                    show = true,
                                    title = "恭喜完成本次专注",
                                    summary = "「$name」的计划轮数已经完成，真棒！",
                                    confirmText = "去打卡分享",
                                    dismissText = "关闭",
                                    onConfirm = {
                                        com.yike.focus.data.RoundEvent.celebrateTitle = null
                                        com.yike.focus.data.ShareEvent.show.value = true
                                    },
                                    onDismiss = {
                                        com.yike.focus.data.RoundEvent.celebrateTitle = null
                                    },
                                )
                            }
                            com.yike.focus.data.Repeat.finishedEvent.value?.let { done ->
                                com.yike.focus.ui.component.miuix.ConfirmDialog(
                                    show = true,
                                    title = "习惯完成",
                                    summary = "「${done.title}」已经做满 ${done.repeatEndCount} 次，这条习惯可以毕业了。",
                                    confirmText = "删除待办",
                                    dismissText = "先留着",
                                    onConfirm = {
                                        com.yike.focus.data.TodoStore.deleteTodo(done.id)
                                        com.yike.focus.data.Repeat.finishedEvent.value = null
                                        com.yike.focus.data.Repeat.version.value++
                                    },
                                    onDismiss = {
                                        com.yike.focus.data.Repeat.finishedEvent.value = null
                                    },
                                )
                            }
                        }
                        UiMode.Miuix -> Scaffold {
                            navDisplay()
                            com.yike.focus.ui.component.UpdateDialog()
                            if (showSponsor) {
                                com.yike.focus.ui.component.SponsorDialog(
                                    title = "如果您觉得「一刻」不错，不妨赞助开发者吧(T_T)",
                                    summary = "自愿赞助，本app不强制收费",
                                    onDismiss = {
                                        showSponsor = false
                                        com.yike.focus.data.SponsorPrompt.markShown()
                                    },
                                )
                            }
                            com.yike.focus.ui.component.ShareCardDialog()
                            finishReady?.let { info ->
                                com.yike.focus.ui.component.miuix.ConfirmDialog(
                                    show = true,
                                    title = if (info.isRest) "休息结束" else "完成一个番茄",
                                    summary = if (info.isRest) {
                                        "今天已经完成 ${com.yike.focus.data.PomodoroSettings.roundIndex} 个番茄，继续吗？"
                                    } else {
                                        "「${info.title}」专注 ${info.seconds / 60} 分钟，今日第 ${com.yike.focus.data.TodoStore.todayCount(com.yike.focus.data.PomodoroSettings.lastTodoId)} 个"
                                    },
                                    confirmText = if (info.isRest) "再来一个" else "休息 ${info.breakMinutes} 分钟",
                                    dismissText = "结束",
                                    onConfirm = {
                                        com.yike.focus.data.RoundEvent.finish = null
                                        if (info.isRest) {
                                            com.yike.focus.data.TodoStore.todo(com.yike.focus.data.PomodoroSettings.lastTodoId)
                                                ?.let { com.yike.focus.data.StartTodo.start(it) }
                                            navigator.push(Route.Focus)
                                        } else {
                                            com.yike.focus.data.FocusTimer.startRest(
                                                info.breakMinutes,
                                                long = info.isLongBreak,
                                                todoId = com.yike.focus.data.PomodoroSettings.lastTodoId.takeIf { it != 0L },
                                                todoTitle = info.title,
                                            )
                                            navigator.push(Route.Focus)
                                        }
                                    },
                                    onDismiss = {
                                        com.yike.focus.data.RoundEvent.finish = null
                                    },
                                )
                            }
                            // 定目标做满总时长时的提示（和恭喜弹窗错开，别叠在一起）
                            goalReady?.let { name ->
                                if (celebrateReady == null) {
                                    com.yike.focus.ui.component.miuix.ConfirmDialog(
                                        show = true,
                                        title = "目标达成",
                                        summary = "「$name」的目标时长已经做满，厉害！",
                                        confirmText = "去打卡分享",
                                        dismissText = "关闭",
                                        onConfirm = {
                                            com.yike.focus.data.RoundEvent.goalReached = null
                                            com.yike.focus.data.ShareEvent.show.value = true
                                        },
                                        onDismiss = {
                                            com.yike.focus.data.RoundEvent.goalReached = null
                                        },
                                    )
                                }
                            }
                            // 完成待办/清单的恭喜弹窗：等页面切换动画结束再显示，避免把返回动画卡住
                            celebrateReady?.let { name ->
                                com.yike.focus.ui.component.miuix.ConfirmDialog(
                                    show = true,
                                    title = "恭喜完成本次专注",
                                    summary = "「$name」的计划轮数已经完成，真棒！",
                                    confirmText = "去打卡分享",
                                    dismissText = "关闭",
                                    onConfirm = {
                                        com.yike.focus.data.RoundEvent.celebrateTitle = null
                                        com.yike.focus.data.ShareEvent.show.value = true
                                    },
                                    onDismiss = {
                                        com.yike.focus.data.RoundEvent.celebrateTitle = null
                                    },
                                )
                            }
                            com.yike.focus.data.Repeat.finishedEvent.value?.let { done ->
                                com.yike.focus.ui.component.miuix.ConfirmDialog(
                                    show = true,
                                    title = "习惯完成",
                                    summary = "「${done.title}」已经做满 ${done.repeatEndCount} 次，这条习惯可以毕业了。",
                                    confirmText = "删除待办",
                                    dismissText = "先留着",
                                    onConfirm = {
                                        com.yike.focus.data.TodoStore.deleteTodo(done.id)
                                        com.yike.focus.data.Repeat.finishedEvent.value = null
                                        com.yike.focus.data.Repeat.version.value++
                                    },
                                    onDismiss = {
                                        com.yike.focus.data.Repeat.finishedEvent.value = null
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Increment intentState to trigger LaunchedEffect re-execution
        intentState.value += 1
    }
}

@Composable
private fun RequestNotificationPermission() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

/**
 * 每次回到前台都检查一下自动备份：
 * 之前只在进程启动时跑一遍（后台挂着不动的日子就漏了），现在重新打开 App 也会补一次。
 * 失败会提示一句，并记在备份页里。
 */
@Composable
private fun AutoBackupCheck() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event != Lifecycle.Event.ON_START) return@LifecycleEventObserver
            scope.launch {
                val msg = runCatching { com.yike.focus.data.AutoBackup.runIfDue(context) }.getOrNull()
                    ?: return@launch
                if (msg.contains("失败")) {
                    android.widget.Toast.makeText(
                        context, "自动备份没成功：$msg", android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
}

@Composable
private fun AppForegroundTracker() {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> com.yike.focus.data.AppState.foreground = true
                Lifecycle.Event.ON_STOP -> com.yike.focus.data.AppState.foreground = false
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        com.yike.focus.data.AppState.foreground = true
        onDispose { lifecycle.removeObserver(observer) }
    }
}

/**
 * 「禁止桌面和多任务」：页面一停就延迟 800ms 看一眼前台，
 * 不是白名单应用就把自己拉回来。依赖悬浮窗权限，Android 10+ 才允许后台启动 Activity。
 */
@Composable
private fun DesktopGuard() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val handler = androidx.compose.runtime.remember {
        android.os.Handler(android.os.Looper.getMainLooper())
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event != Lifecycle.Event.ON_STOP) return@LifecycleEventObserver
            val running = FocusTimer.state.value ?: return@LifecycleEventObserver
            if (running.kind != "focus" || running.isPaused) return@LifecycleEventObserver
            if (!com.yike.focus.data.BoostSettings.blockDesktop) return@LifecycleEventObserver
            handler.removeCallbacksAndMessages(null)   // 上一次的还没跑就丢掉，避免重复
            handler.postDelayed({
                val foreground = com.yike.focus.data.AppGuard.foregroundApp() ?: return@postDelayed
                val pkg = foreground.first
                val onHome = pkg == com.yike.focus.data.AppGuard.homePackage()
                val allowed = pkg == context.packageName ||
                    (com.yike.focus.data.AppGuard.isExempt(pkg) && !onHome) ||
                    com.yike.focus.data.AppGuard.whitelist().contains(pkg)
                if (allowed) return@postDelayed
                runCatching {
                    context.startActivity(
                        android.content.Intent(context, MainActivity::class.java).apply {
                            addFlags(
                                android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                                    android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                                    android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
                            )
                        }
                    )
                }
            }, 800)
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            handler.removeCallbacksAndMessages(null)
        }
    }
}

/** 学霸模式的「提醒模式」：计时中离开应用就推一条通知 */
@Composable
private fun FocusLeavingReminder() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val handler = androidx.compose.runtime.remember {
        android.os.Handler(android.os.Looper.getMainLooper())
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val running = FocusTimer.state.value
                if (running != null && running.kind == "focus" && !running.isPaused) {
                    // 20 秒后再看一眼前台应用：如果用户在白名单应用里，就别打扰
                    handler.removeCallbacksAndMessages(null)
                    handler.postDelayed({
                        val pkg = com.yike.focus.data.AppGuard.foregroundPackage()
                        val allowed = pkg == null ||
                            com.yike.focus.data.AppGuard.isExempt(pkg) ||
                            com.yike.focus.data.AppGuard.whitelist().contains(pkg)
                        if (!allowed) Notify.leavingFocus(context, running.title)
                    }, 20_000)
                }
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            handler.removeCallbacksAndMessages(null)
        }
    }
}

val LocalMainPagerState = staticCompositionLocalOf<MainPagerState> { error("LocalMainPagerState not provided") }

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun MainScreen(
    initialPage: Int = 0,
    pagerInterceptionMode: Int = PagerInterceptionMode.CrossAxisInterceptor.ordinal,
    onPageChanged: (Int) -> Unit = {},
) {
    val navController = LocalNavigator.current
    val enableBlur = LocalEnableBlur.current
    val enableFloatingBottomBar = LocalEnableFloatingBottomBar.current
    val enableFloatingBottomBarBlur = LocalEnableFloatingBottomBarBlur.current
    val useNavigationRail = useNavigationRail(enableFloatingBottomBar)
    val visibleDestinations = remember {
        com.yike.focus.ui.component.bottombar.TabPrefs.launchVisible()
    }
    val resolvedInitialPage = if (initialPage >= 0) {
        initialPage.coerceAtMost(visibleDestinations.lastIndex)
    } else {
        com.yike.focus.ui.component.bottombar.TabPrefs.startIndex()
            .coerceAtMost(visibleDestinations.lastIndex)
    }
    val pagerState = rememberPagerState(
        initialPage = resolvedInitialPage,
        pageCount = { visibleDestinations.size },
    )

    val mainPagerState = rememberMainPagerState(pagerState, animatePageChanges = !useNavigationRail)
    val pagerMode = PagerInterceptionMode.entries.getOrElse(pagerInterceptionMode) { PagerInterceptionMode.Native }
    val interceptPagerGestures = pagerMode == PagerInterceptionMode.CrossAxisInterceptor
    val uiMode = LocalUiMode.current
    val surfaceColor = when (uiMode) {
        UiMode.Material -> MaterialTheme.colorScheme.surface // Blur is not used in Material, this is just a placeholder
        UiMode.Miuix -> MiuixTheme.colorScheme.surface
    }
    val blurBackdrop = rememberBlurBackdrop(enableBlur)

    val backdrop = rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }

    LaunchedEffect(com.yike.focus.data.RoundEvent.requestPage) {
        com.yike.focus.data.RoundEvent.requestPage?.let { page ->
            mainPagerState.animateToPage(
                com.yike.focus.ui.component.bottombar.TabPrefs.indexOf(
                    com.yike.focus.ui.component.bottombar.BottomBarDestination.TodoSet
                )
            )
            com.yike.focus.data.RoundEvent.requestPage = null
        }
    }

    val settledPage = mainPagerState.pagerState.settledPage
    // 日历页自己要用左右滑翻月/翻周，所以这一页让外层 pager 走原生手势：
    // Miuix 的 CrossAxisInterceptor 会在 Initial pass 先消费水平拖动，日历里的子节点永远抢不到
    val onCalendarPage = visibleDestinations.getOrNull(settledPage) ==
        com.yike.focus.ui.component.bottombar.BottomBarDestination.Calendar
    // 四象限里要横拖卡片，这一页同样走原生手势（PagerSwipeLock 由 TodoScreen 按是否四象限设置）。
    // 注意：不能在拖动过程中去改这个状态，改外层 pager 的参数会让重组把手势取消掉，卡片反而拖不动。
    val onTodoPage = visibleDestinations.getOrNull(settledPage) ==
        com.yike.focus.ui.component.bottombar.BottomBarDestination.Todo
    val rawGesturePage = onCalendarPage ||
        (onTodoPage && com.yike.focus.ui.component.bottombar.PagerSwipeLock.blocked)

    LaunchedEffect(settledPage) {
        onPageChanged(settledPage)
    }

    val currentPage = mainPagerState.pagerState.currentPage
    LaunchedEffect(currentPage) {
        mainPagerState.syncPage()
    }

    MainScreenBackHandler(mainPagerState, navController)

    CompositionLocalProvider(
        LocalMainPagerState provides mainPagerState
    ) {
        val contentReady = rememberContentReady()
        val pagerContent = @Composable { bottomInnerPadding: Dp ->
            Box(modifier = if (blurBackdrop != null) Modifier.layerBackdrop(blurBackdrop) else Modifier) {
                HorizontalPager(
                    modifier = Modifier
                        .pagerGestureOverride(
                            pagerState = mainPagerState.pagerState,
                            mode = pagerMode,
                            enabled = !rawGesturePage,
                        )
                        .then(if (enableFloatingBottomBar && enableFloatingBottomBarBlur) Modifier.layerBackdrop(backdrop) else Modifier),
                    state = mainPagerState.pagerState,
                    beyondViewportPageCount = if (contentReady) 1 else 0,
                    overscrollEffect = null,
                    userScrollEnabled = !interceptPagerGestures || rawGesturePage,
                    pageNestedScrollConnection = if (interceptPagerGestures && !rawGesturePage) {
                        PagerGestureNestedScrollConnection
                    } else {
                        pageNestedScrollConnection(
                            state = mainPagerState.pagerState,
                            orientation = androidx.compose.foundation.gestures.Orientation.Horizontal,
                        )
                    },
                    flingBehavior = flingBehavior(
                        state = mainPagerState.pagerState,
                        snapAnimationSpec = PagerNavigationSpringSpec,
                    ),
                ) { page ->
                    val isCurrentPage = page == settledPage
                    val destinations = visibleDestinations
                    when (destinations.getOrNull(page)) {
                        com.yike.focus.ui.component.bottombar.BottomBarDestination.Lock ->
                            if (isCurrentPage || contentReady) LockScreen(navController, bottomInnerPadding)
                        com.yike.focus.ui.component.bottombar.BottomBarDestination.Todo ->
                            if (isCurrentPage || contentReady) TodoScreen(navController, bottomInnerPadding)
                        com.yike.focus.ui.component.bottombar.BottomBarDestination.Calendar ->
                            if (isCurrentPage || contentReady) {
                                com.yike.focus.ui.screen.calendar.CalendarScreen(
                                    onStartFocus = { navController.push(Route.Focus) },
                                )
                            }
                        com.yike.focus.ui.component.bottombar.BottomBarDestination.TodoSet ->
                            if (isCurrentPage || contentReady) TodoSetScreen(navController, bottomInnerPadding)
                        com.yike.focus.ui.component.bottombar.BottomBarDestination.Stats ->
                            if (isCurrentPage || contentReady) StatsScreen(navController, bottomInnerPadding)
                        com.yike.focus.ui.component.bottombar.BottomBarDestination.Ai ->
                            if (isCurrentPage || contentReady) {
                                com.yike.focus.ui.screen.ai.AiScreen(bottomInnerPadding, onOpenSettings = { navController.push(Route.AiSettings) })
                            }
                        com.yike.focus.ui.component.bottombar.BottomBarDestination.Countdown ->
                            if (isCurrentPage || contentReady) com.yike.focus.ui.screen.countdown.CountdownScreen(navController)
                        com.yike.focus.ui.component.bottombar.BottomBarDestination.Me ->
                            if (isCurrentPage || contentReady) MeScreen(navController, bottomInnerPadding)
                        null -> Unit
                    }
                }
            }
        }

        if (useNavigationRail) {
            val startInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Start)
            val navBarBottomPadding = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()

            when (uiMode) {
                UiMode.Material -> androidx.compose.material3.Scaffold {
                    Row {
                        SideRail()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .consumeWindowInsets(startInsets)
                        ) {
                            pagerContent(navBarBottomPadding)
                        }
                    }
                }

                UiMode.Miuix -> Scaffold { _ ->
                    Row {
                        SideRail()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .consumeWindowInsets(startInsets)
                        ) {
                            pagerContent(navBarBottomPadding)
                        }
                    }
                }
            }
        } else {
            val bottomBar = @Composable {
                Box(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BottomBar(
                        blurBackdrop = blurBackdrop,
                        backdrop = backdrop,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }

            when (uiMode) {
                UiMode.Material -> androidx.compose.material3.Scaffold(bottomBar = bottomBar) { innerPadding ->
                    pagerContent(innerPadding.calculateBottomPadding())
                }

                UiMode.Miuix -> Scaffold(bottomBar = bottomBar) { innerPadding ->
                    pagerContent(innerPadding.calculateBottomPadding())
                }
            }
        }
    }
}

@Composable
private fun MainScreenBackHandler(
    mainState: MainPagerState,
    navController: Navigator,
) {
    val isPagerBackHandlerEnabled by remember {
        derivedStateOf {
            navController.current() is Route.Main && navController.backStackSize() == 1 && mainState.selectedPage != 0
        }
    }

    val navEventState = rememberNavigationEventState(NavigationEventInfo.None)

    NavigationBackHandler(
        state = navEventState,
        isBackEnabled = isPagerBackHandlerEnabled,
        onBackCompleted = {
            mainState.animateToPage(0)
        }
    )
}
