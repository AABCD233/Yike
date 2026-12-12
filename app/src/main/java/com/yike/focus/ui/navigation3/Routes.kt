package com.yike.focus.ui.navigation3

import android.os.Parcelable
import top.yukonga.miuix.kmp.nav.core.NavKey
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

/**
 * Type-safe navigation keys for miuix-nav.
 * Each destination is a NavKey (data object/data class) and can be saved/restored in the back stack.
 */
@Serializable
sealed interface Route : NavKey, Parcelable {
    @Parcelize
    @Serializable
    data object Main : Route

    @Parcelize
    @Serializable
    data object Home : Route

    @Parcelize
    @Serializable
    data object Settings : Route

    @Parcelize
    @Serializable
    data object About : Route

    @Parcelize
    @Serializable
    data object ColorPalette : Route

    @Parcelize
    @Serializable
    data object Permissions : Route

    @Parcelize
    @Serializable
    data object Focus : Route

    @Parcelize
    @Serializable
    data object Licenses : Route

    @Parcelize
    @Serializable
    data object TabSettings : Route

    @Parcelize
    @Serializable
    data object Countdown : Route

    @Parcelize
    @Serializable
    data object History : Route

    @Parcelize
    @Serializable
    data object LockActive : Route

    @Parcelize
    @Serializable
    data object Whitelist : Route

    @Parcelize
    @Serializable
    data object WhitelistOpen : Route

    @Parcelize
    @Serializable
    data object Boost : Route

    @Parcelize
    @Serializable
    data object PauseApps : Route

    @Parcelize
    @Serializable
    data object AppSets : Route

    @Parcelize
    @Serializable
    data object SetupWizard : Route

    @Parcelize
    @Serializable
    data object BackupPage : Route

    @Deprecated("已合并到 BackupPage")
    data object WebDavBackup : Route

    @Parcelize
    @Serializable
    data object AutoBackupPage : Route

    @Parcelize
    @Serializable
    data object AppSetEdit : Route

    @Parcelize
    @Serializable
    data object AppSetPicker : Route

    @Parcelize
    @Serializable
    data object Music : Route

    @Parcelize
    @Serializable
    data object Finish : Route

    @Parcelize
    @Serializable
    data object FocusSettings : Route

    @Parcelize
    @Serializable
    data object Breathe : Route

    @Parcelize
    @Serializable
    data object LockSettingsRoute : Route


}
