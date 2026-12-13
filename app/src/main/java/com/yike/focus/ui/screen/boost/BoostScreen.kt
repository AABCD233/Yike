package com.yike.focus.ui.screen.boost

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yike.focus.R
import com.yike.focus.data.AppGuard
import com.yike.focus.data.BoostSettings
import com.yike.focus.ui.navigation3.LocalNavigator
import com.yike.focus.ui.navigation3.Route
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

@Composable
fun BoostScreen() {
    val navigator = LocalNavigator.current
    var hardcore by remember { mutableStateOf(BoostSettings.hardcore) }
    var strict by remember { mutableStateOf(BoostSettings.strict) }
    var dnd by remember { mutableStateOf(BoostSettings.dnd) }
    var blockDesktop by remember { mutableStateOf(BoostSettings.blockDesktop) }
    var hideRecents by remember { mutableStateOf(BoostSettings.hideRecents) }

    Column(modifier = Modifier.fillMaxSize().background(com.yike.focus.ui.theme.tpPageBg())) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 6.dp, end = 16.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { navigator.pop() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = colorScheme.onBackground)
            }
            Text(stringResource(R.string.boost_title), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onBackground)
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    SwitchPreference(
                        title = stringResource(R.string.boost_hardcore_title),
                        summary = stringResource(R.string.boost_hardcore_summary),
                        startAction = { BoostIcon(Icons.Rounded.Block) },
                        checked = hardcore,
                        onCheckedChange = {
                            hardcore = it
                            BoostSettings.hardcore = it
                            if (it && (!AppGuard.hasUsageAccess() || !AppGuard.hasOverlayAccess())) {
                                navigator.push(Route.Permissions)
                            }
                        },
                    )
                    SwitchPreference(
                        title = stringResource(R.string.boost_strict_title),
                        summary = stringResource(R.string.boost_strict_summary),
                        startAction = { BoostIcon(Icons.Rounded.Lock) },
                        checked = strict,
                        onCheckedChange = { strict = it; BoostSettings.strict = it },
                    )
                    SwitchPreference(
                        title = stringResource(R.string.boost_block_desktop_title),
                        summary = if (!AppGuard.hasUsageAccess() || !AppGuard.hasOverlayAccess()) {
                            stringResource(R.string.boost_block_desktop_needs_permission)
                        } else {
                            stringResource(R.string.boost_block_desktop_summary)
                        },
                        startAction = { BoostIcon(Icons.Rounded.Block) },
                        checked = blockDesktop,
                        onCheckedChange = { on ->
                            blockDesktop = on
                            BoostSettings.blockDesktop = on
                            if (on && (!AppGuard.hasUsageAccess() || !AppGuard.hasOverlayAccess())) {
                                navigator.push(Route.Permissions)
                            }
                        },
                    )
                    SwitchPreference(
                        title = stringResource(R.string.boost_hide_recents_title),
                        summary = stringResource(R.string.boost_hide_recents_summary),
                        startAction = { BoostIcon(Icons.Rounded.Apps) },
                        checked = hideRecents,
                        onCheckedChange = { hideRecents = it; BoostSettings.hideRecents = it },
                    )
                    SwitchPreference(
                        title = stringResource(R.string.boost_dnd_title),
                        summary = if (com.yike.focus.data.Dnd.granted()) {
                            stringResource(R.string.boost_dnd_summary)
                        } else {
                            stringResource(R.string.boost_dnd_needs_permission)
                        },
                        startAction = { BoostIcon(Icons.Rounded.NotificationsOff) },
                        checked = dnd,
                        onCheckedChange = { dnd = it; BoostSettings.dnd = it },
                    )
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = stringResource(R.string.app_sets_title),
                        summary = stringResource(R.string.app_sets_summary),
                        startAction = { BoostIcon(Icons.Rounded.Apps) },
                        onClick = { navigator.push(Route.AppSets) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BoostIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(end = 8.dp),
    )
}
