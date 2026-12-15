package com.yike.focus.ui.screen.about

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import com.yike.focus.BuildConfig
import com.yike.focus.R
import com.yike.focus.ui.LocalUiMode
import com.yike.focus.ui.UiMode
import com.yike.focus.ui.navigation3.LocalNavigator

@Composable
fun AboutScreen() {
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val htmlString = stringResource(
        id = R.string.about_source_link,
        "<b><a href=\"https://github.com/AABCD233/Yike\">Github</a></b>"
    )
    val state = AboutUiState(
        title = stringResource(R.string.about),
        appName = stringResource(R.string.app_name),
        versionName = BuildConfig.VERSION_NAME,
        // Html.fromHtml 每次重组都解析一遍，结果不会变，缓存一下
        links = androidx.compose.runtime.remember(htmlString) { extractLinks(htmlString) },
    )
    val actions = AboutScreenActions(
        onBack = dropUnlessResumed { navigator.pop() },
        onOpenLink = uriHandler::openUri,
    )

    when (LocalUiMode.current) {
        UiMode.Miuix -> AboutScreenMiuix(state, actions)
        UiMode.Material -> AboutScreenMiuix(state, actions)
    }
}
