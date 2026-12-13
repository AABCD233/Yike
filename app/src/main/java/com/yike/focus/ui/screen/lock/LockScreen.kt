package com.yike.focus.ui.screen.lock

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.R
import com.yike.focus.data.FocusTimer
import com.yike.focus.data.LockPeriod
import com.yike.focus.data.ScheduledLock
import com.yike.focus.service.LockAccessibility
import com.yike.focus.ui.navigation3.Navigator
import com.yike.focus.ui.navigation3.Route
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import kotlinx.coroutines.delay

/** 周一…周日：中文是单字，英文用两位缩写，所以走资源而不是写死 */
private val WEEK = listOf(
    R.string.lock_home_week_mon,
    R.string.lock_home_week_tue,
    R.string.lock_home_week_wed,
    R.string.lock_home_week_thu,
    R.string.lock_home_week_fri,
    R.string.lock_home_week_sat,
    R.string.lock_home_week_sun,
)

@Composable
fun LockScreen(navController: Navigator, bottomPadding: Dp) {
    val context = LocalContext.current
    var pickDuration by remember { mutableStateOf(false) }
    var customMinutes by remember { mutableStateOf("") }
    var pendingMinutes by remember { mutableStateOf<Int?>(null) }
    var countdown by remember { mutableStateOf(5) }
    var editingPeriod by remember { mutableStateOf<LockPeriod?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    fun startLockOrAskPermission(minutes: Int) {
        if (!LockAccessibility.enabled(context)) {
            Toast.makeText(context, context.getString(R.string.lock_home_no_accessibility), Toast.LENGTH_LONG).show()
            runCatching {
                context.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return
        }
        FocusTimer.startLock(minutes)
        // 有悬浮窗权限时锁机界面由常驻覆盖层承载，不再拉起 Activity（避免闪一下倒数页）
        com.yike.focus.service.LockEntry.start(context)
    }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.lock_home_title), fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                BannerCard(
                    title = stringResource(R.string.lock_home_breathe_title),
                    subtitle = stringResource(R.string.lock_home_breathe_subtitle),
                    container = colorScheme.primaryContainer,
                    titleColor = colorScheme.onPrimaryContainer,
                    subtitleColor = colorScheme.onSurfaceVariantSummary,
                    onClick = { navController.push(Route.Breathe) },
                )
            }
            item {
                BannerCard(
                    title = stringResource(R.string.lock_home_quick_lock_title),
                    subtitle = stringResource(R.string.lock_home_quick_lock_subtitle),
                    container = colorScheme.secondaryContainer,
                    titleColor = colorScheme.onSecondaryContainer,
                    subtitleColor = colorScheme.onSurfaceVariantSummary,
                    onClick = {
                        if (!LockAccessibility.enabled(context)) {
                            Toast.makeText(context, context.getString(R.string.lock_home_no_accessibility), Toast.LENGTH_LONG).show()
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        } else {
                            pickDuration = true
                        }
                    },
                )
            }
            item {
                BannerCard(
                    title = stringResource(R.string.lock_home_add_period_title),
                    subtitle = stringResource(R.string.lock_home_add_period_subtitle),
                    container = colorScheme.tertiaryContainer,
                    titleColor = colorScheme.onTertiaryContainer,
                    subtitleColor = colorScheme.onSurfaceVariantSummary,
                    onClick = { editingPeriod = LockPeriod() },
                )
            }
            item {
                val periods = remember(refresh) { ScheduledLock.periods() }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(stringResource(R.string.lock_home_periods_title), fontSize = 16.sp, color = colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (periods.isEmpty()) {
                                stringResource(R.string.lock_home_periods_empty)
                            } else {
                                stringResource(R.string.lock_home_periods_count, periods.size)
                            },
                            fontSize = 12.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                        periods.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { editingPeriod = p },
                                ) {
                                    Text(
                                        "${p.startLabel()} - ${p.endLabel()}",
                                        fontSize = 15.sp,
                                        color = colorScheme.onSurface,
                                    )
                                    Text(
                                        if (p.enabled) {
                                            p.daysLabel()
                                        } else {
                                            stringResource(R.string.lock_home_period_disabled, p.daysLabel())
                                        },
                                        fontSize = 12.sp,
                                        color = colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                                Switch(
                                    checked = p.enabled,
                                    onCheckedChange = { on ->
                                        ScheduledLock.upsert(p.copy(enabled = on))
                                        ScheduledLock.schedule(context)
                ScheduledLock.scheduleExact(context)
                                        refresh++
                                    },
                                )
                            }
                        }
                        if (periods.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                stringResource(R.string.lock_home_periods_warning),
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }
        }
    }

    if (pickDuration) {
        OverlayDialog(
            show = true,
            title = stringResource(R.string.lock_home_duration_title),
            summary = stringResource(R.string.lock_home_duration_summary),
            onDismissRequest = { pickDuration = false },
        ) {
            Column {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(15, 25, 45, 60).forEach { min ->
                        Card(
                            onClick = {
                                pickDuration = false
                                countdown = 5
                                pendingMinutes = min
                            },
                            showIndication = true,
                        ) {
                            Text(
                                stringResource(R.string.lock_home_minutes, min),
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                color = colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customMinutes,
                        onValueChange = { customMinutes = it.filter(Char::isDigit) },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        ),
                        placeholder = { androidx.compose.material3.Text(stringResource(R.string.lock_home_custom_minutes)) },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        text = stringResource(R.string.lock_home_start),
                        onClick = {
                            val min = customMinutes.toIntOrNull() ?: return@TextButton
                            if (min in 1..600) {
                                pickDuration = false
                                countdown = 5
                                pendingMinutes = min
                            }
                        },
                        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }

    editingPeriod?.let { period ->
        PeriodEditorDialog(
            initial = period,
            onDismiss = { editingPeriod = null },
            onSave = { p ->
                ScheduledLock.upsert(p)
                ScheduledLock.schedule(context)
                ScheduledLock.scheduleExact(context)
                editingPeriod = null
                refresh++
            },
            onDelete = if (ScheduledLock.periods().any { it.id == period.id }) {
                {
                    ScheduledLock.remove(period.id)
                    ScheduledLock.schedule(context)
                ScheduledLock.scheduleExact(context)
                    editingPeriod = null
                    refresh++
                }
            } else null,
        )
    }

    pendingMinutes?.let { minutes ->
        LaunchedEffect(countdown) {
            if (countdown > 0) {
                delay(1000)
                countdown--
            }
        }
        com.yike.focus.ui.component.miuix.ConfirmDialog(
            show = true,
            title = stringResource(R.string.lock_home_confirm_title),
            summary = if (countdown > 0) {
                stringResource(R.string.lock_home_confirm_counting, countdown, minutes)
            } else {
                stringResource(R.string.lock_home_confirm_ready, minutes)
            },
            confirmText = if (countdown > 0) {
                stringResource(R.string.lock_home_confirm_wait, countdown)
            } else {
                stringResource(R.string.lock_home_confirm_start)
            },
            dismissText = stringResource(R.string.common_cancel),
            onConfirm = {
                if (countdown == 0) {
                    pendingMinutes = null
                    startLockOrAskPermission(minutes)
                }
            },
            onDismiss = { pendingMinutes = null },
        )
    }
}

@Composable
private fun PeriodEditorDialog(
    initial: LockPeriod,
    onDismiss: () -> Unit,
    onSave: (LockPeriod) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val context = LocalContext.current
    var sh by remember { mutableIntStateOf(initial.startHour) }
    var sm by remember { mutableIntStateOf(initial.startMinute) }
    var eh by remember { mutableIntStateOf(initial.endHour) }
    var em by remember { mutableIntStateOf(initial.endMinute) }
    var days by remember { mutableStateOf(initial.days) }

    fun pickTime(hour: Int, minute: Int, set: (Int, Int) -> Unit) {
        android.app.TimePickerDialog(context, { _, h, m -> set(h, m) }, hour, minute, true).show()
    }

    OverlayDialog(
        show = true,
        title = stringResource(R.string.lock_home_editor_title),
        onDismissRequest = onDismiss,
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.lock_home_editor_start), fontSize = 13.sp, color = colorScheme.onSurface, modifier = Modifier.weight(1f))
                TextButton(text = "%02d:%02d".format(sh, sm), onClick = { pickTime(sh, sm) { h, m -> sh = h; sm = m } })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.lock_home_editor_end), fontSize = 13.sp, color = colorScheme.onSurface, modifier = Modifier.weight(1f))
                TextButton(text = "%02d:%02d".format(eh, em), onClick = { pickTime(eh, em) { h, m -> eh = h; em = m } })
            }
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.lock_home_editor_repeat), fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WEEK.forEachIndexed { index, labelRes ->
                    val day = index + 1
                    val selected = day in days
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainer)
                            .clickable {
                                days = if (selected) days - day else days + day
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(labelRes), fontSize = 12.sp, color = colorScheme.onSurface)
                    }
                }
            }
            Text(
                stringResource(R.string.lock_home_editor_overnight_hint),
                fontSize = 11.sp,
                color = colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                if (onDelete != null) {
                    TextButton(text = stringResource(R.string.common_delete), onClick = onDelete, modifier = Modifier.weight(1f))
                } else {
                    TextButton(text = stringResource(R.string.common_cancel), onClick = onDismiss, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.width(12.dp))
                TextButton(
                    text = stringResource(R.string.common_save),
                    onClick = {
                        if (days.isNotEmpty()) {
                            onSave(
                                initial.copy(
                                    startHour = sh, startMinute = sm,
                                    endHour = eh, endMinute = em,
                                    days = days, enabled = true,
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun BannerCard(
    title: String,
    subtitle: String,
    container: Color,
    titleColor: Color,
    subtitleColor: Color,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(color = container),
        onClick = onClick,
        showIndication = true,
        pressFeedbackType = top.yukonga.miuix.kmp.utils.PressFeedbackType.Tilt,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = titleColor)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, fontSize = 13.sp, color = subtitleColor)
        }
    }
}
