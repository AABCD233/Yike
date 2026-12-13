package com.yike.focus.ui.screen.tabsettings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import top.yukonga.miuix.kmp.preference.ArrowPreference
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.R
import com.yike.focus.data.Countdowns
import com.yike.focus.data.Repeat
import com.yike.focus.ui.component.bottombar.BottomBarDestination
import com.yike.focus.ui.component.bottombar.TabPrefs
import com.yike.focus.ui.navigation3.Navigator
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

@Composable
fun TabSettingsScreen(navController: Navigator) {
    val context = LocalContext.current
    var hidden by remember { mutableStateOf(TabPrefs.hidden()) }
    var hideHabits by remember { mutableStateOf(Repeat.hideUnscheduled) }
    var hideFuture by remember { mutableStateOf(Countdowns.hideFuture) }
    var scrimTodo by remember { mutableStateOf(com.yike.focus.data.ScrimPrefs.todoCard) }
    var scrimCountdown by remember { mutableStateOf(com.yike.focus.data.ScrimPrefs.countdown) }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 6.dp, end = 16.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { navController.pop() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = colorScheme.onBackground)
            }
            Text(stringResource(R.string.me_row_display), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        }

        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(stringResource(R.string.tabsettings_section_bottom_bar), fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(6.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    BottomBarDestination.entries.forEach { destination ->
                        val shown = destination == BottomBarDestination.Me || destination.name !in hidden
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (destination == BottomBarDestination.Me) {
                                    stringResource(
                                        R.string.tabsettings_fixed_label,
                                        stringResource(destination.label),
                                    )
                                } else {
                                    stringResource(destination.label)
                                },
                                fontSize = 15.sp,
                                color = colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = shown,
                                enabled = destination != BottomBarDestination.Me,
                                onCheckedChange = { on ->
                                    val next = if (on) hidden - destination.name else hidden + destination.name
                                    if (BottomBarDestination.entries.count {
                                            it == BottomBarDestination.Me || it.name !in next
                                        } < 2
                                    ) {
                                        Toast.makeText(context, context.getString(R.string.tabsettings_keep_two), Toast.LENGTH_SHORT).show()
                                    } else {
                                        hidden = next
                                        TabPrefs.setHidden(next)
                                        Toast.makeText(
                                            context, context.getString(R.string.tabsettings_saved_restart), Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.tabsettings_section_startup), fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(6.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                var showPicker by remember { mutableStateOf(false) }
                ArrowPreference(
                    title = stringResource(R.string.tabsettings_start_page),
                    summary = stringResource(TabPrefs.startDestination().label),
                    onClick = { showPicker = true },
                )
                if (showPicker) {
                    top.yukonga.miuix.kmp.overlay.OverlayDialog(
                        show = true,
                        title = stringResource(R.string.tabsettings_start_page_dialog),
                        onDismissRequest = { showPicker = false },
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            TabPrefs.launchVisible().forEach { destination ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                                        .clickable {
                                            TabPrefs.setStart(destination)
                                            showPicker = false
                                            Toast.makeText(context, context.getString(R.string.tabsettings_start_set_restart), Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        stringResource(destination.label),
                                        fontSize = 14.sp,
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (destination == TabPrefs.startDestination()) {
                                        Text("✓", fontSize = 16.sp, color = colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.tabsettings_section_display), fontSize = 13.sp, color = colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(6.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.tabsettings_hide_habits_title), fontSize = 15.sp, color = colorScheme.onSurface)
                            Text(
                                stringResource(R.string.tabsettings_hide_habits_summary),
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Switch(checked = hideHabits, onCheckedChange = {
                            hideHabits = it
                            Repeat.hideUnscheduled = it
                            Repeat.version.value++
                        })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.tabsettings_hide_future_title), fontSize = 15.sp, color = colorScheme.onSurface)
                            Text(
                                stringResource(R.string.tabsettings_hide_future_summary),
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Switch(checked = hideFuture, onCheckedChange = {
                            hideFuture = it
                            Countdowns.hideFuture = it
                        })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.tabsettings_scrim_todo_title), fontSize = 15.sp, color = colorScheme.onSurface)
                            Text(
                                stringResource(R.string.tabsettings_scrim_todo_summary),
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Switch(
                            checked = scrimTodo,
                            onCheckedChange = {
                                scrimTodo = it
                                com.yike.focus.data.ScrimPrefs.todoCard = it
                                com.yike.focus.data.ScrimPrefs.version.intValue++
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.tabsettings_scrim_countdown_title), fontSize = 15.sp, color = colorScheme.onSurface)
                            Text(
                                stringResource(R.string.tabsettings_scrim_countdown_summary),
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Switch(
                            checked = scrimCountdown,
                            onCheckedChange = {
                                scrimCountdown = it
                                com.yike.focus.data.ScrimPrefs.countdown = it
                                com.yike.focus.data.ScrimPrefs.version.intValue++
                            },
                        )
                    }
                }
            }
        }
    }
}
