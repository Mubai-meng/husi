package com.fr.husi.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fr.husi.bg.BrowserNotificationClient
import com.fr.husi.bg.BrowserNotificationPermission
import com.fr.husi.compose.IconMaskColors
import com.fr.husi.compose.IconMaskShapes
import com.fr.husi.compose.MaskedIcon
import com.fr.husi.compose.Preference
import com.fr.husi.compose.PreferenceCategory
import com.fr.husi.compose.SwitchPreference
import com.fr.husi.compose.collectAsStateWithLifecycle
import com.fr.husi.compose.material3.Text
import com.fr.husi.compose.preferenceGroup
import com.fr.husi.database.DataStore
import com.fr.husi.remote.RemoteState
import com.fr.husi.resources.Res
import com.fr.husi.resources.backup
import com.fr.husi.resources.clash
import com.fr.husi.resources.clash_providers
import com.fr.husi.resources.clash_rules
import com.fr.husi.resources.clash_smart
import com.fr.husi.resources.file_export
import com.fr.husi.resources.general_settings
import com.fr.husi.resources.info
import com.fr.husi.resources.layers
import com.fr.husi.resources.legend_toggle
import com.fr.husi.resources.menu_about
import com.fr.husi.resources.more
import com.fr.husi.resources.notifications
import com.fr.husi.resources.phonelink_ring
import com.fr.husi.resources.remote_control
import com.fr.husi.resources.route
import com.fr.husi.resources.settings
import com.fr.husi.resources.tools_network
import com.fr.husi.resources.web_browser_notifications
import com.fr.husi.resources.web_browser_notifications_denied
import com.fr.husi.resources.web_browser_notifications_disabled
import com.fr.husi.resources.web_browser_notifications_enabled
import com.fr.husi.resources.web_browser_notifications_unsupported
import com.fr.husi.resources.wifi
import com.fr.husi.ui.LocalNavigator
import com.fr.husi.ui.RemoteRoute
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun SettingsScreen() {
    val remote = koinInject<RemoteState>()
    val navigator = LocalNavigator.current
    SettingsPage(title = Res.string.settings) {
        preferenceGroup {
            Preference(
                title = { Text(stringResource(Res.string.general_settings)) },
                icon = { MaskedIcon(Res.drawable.settings, color = IconMaskColors.IconLightBlue) },
                onClick = { navigator.navigateTo(RemoteRoute.GeneralSettings) },
            )
        }
        if (remote.isClash) {
            item {
                PreferenceCategory(
                    text = { Text(stringResource(Res.string.clash)) },
                )
            }
            preferenceGroup {
                Preference(
                    title = { Text(stringResource(Res.string.clash_rules)) },
                    icon = {
                        MaskedIcon(
                            resource =  Res.drawable.route,
                            color = IconMaskColors.IconLightBlue,
                            shape = IconMaskShapes.route(),
                        )
                    },
                    onClick = { navigator.navigateTo(RemoteRoute.Rules) },
                )
                Preference(
                    title = { Text(stringResource(Res.string.clash_providers)) },
                    icon = { MaskedIcon(Res.drawable.layers, IconMaskColors.IconCyan) },
                    onClick = { navigator.navigateTo(RemoteRoute.Providers) },
                )
                Preference(
                    title = { Text(stringResource(Res.string.clash_smart)) },
                    icon = { MaskedIcon(Res.drawable.legend_toggle, IconMaskColors.IconLightGreen) },
                    onClick = { navigator.navigateTo(RemoteRoute.Smart) },
                )
            }
        }
        item { PreferenceCategory(text = { Text(stringResource(Res.string.more)) }) }
        preferenceGroup {
            Preference(
                title = { Text(stringResource(Res.string.remote_control)) },
                icon = { MaskedIcon(Res.drawable.phonelink_ring, IconMaskColors.IconCyan) },
                onClick = { navigator.navigateTo(RemoteRoute.Servers) },
            )
            Preference(
                title = { Text(stringResource(Res.string.tools_network)) },
                icon = { MaskedIcon(Res.drawable.wifi, IconMaskColors.IconLightBlue) },
                onClick = { navigator.navigateTo(RemoteRoute.Tools) },
            )
            Preference(
                title = { Text(stringResource(Res.string.backup)) },
                icon = { MaskedIcon(Res.drawable.file_export, IconMaskColors.IconLightYellow) },
                onClick = { navigator.navigateTo(RemoteRoute.Backup) },
            )
            Preference(
                title = { Text(stringResource(Res.string.menu_about)) },
                icon = { MaskedIcon(Res.drawable.info, IconMaskColors.IconLavender) },
                onClick = { navigator.navigateTo(RemoteRoute.About) },
            )
        }
    }
}

@Composable
internal fun GeneralSettingsScreen() {
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val notifications = koinInject<BrowserNotificationClient>()
    val appTheme by DataStore.appTheme.collectAsStateWithLifecycle()
    val nightTheme by DataStore.nightTheme.collectAsStateWithLifecycle()
    val appLanguage by DataStore.appLanguage.collectAsStateWithLifecycle()
    val speedInterval by DataStore.speedInterval.collectAsStateWithLifecycle()
    val logTerminalMode by DataStore.logTerminalMode.collectAsStateWithLifecycle()
    val browserNotificationsEnabled by DataStore.browserNotifications.collectAsStateWithLifecycle()
    val notificationPermission by notifications.permission.collectAsStateWithLifecycle()

    LaunchedEffect(notifications) {
        notifications.refreshPermission()
    }

    val notificationsChecked =
        browserNotificationsEnabled && notificationPermission == BrowserNotificationPermission.GRANTED
    val notificationsAvailable =
        notificationPermission != BrowserNotificationPermission.UNSUPPORTED &&
            notificationPermission != BrowserNotificationPermission.DENIED
    val notificationSummary = when {
        notificationPermission == BrowserNotificationPermission.UNSUPPORTED ->
            Res.string.web_browser_notifications_unsupported

        notificationPermission == BrowserNotificationPermission.DENIED ->
            Res.string.web_browser_notifications_denied

        notificationsChecked -> Res.string.web_browser_notifications_enabled
        else -> Res.string.web_browser_notifications_disabled
    }

    SettingsPage(
        title = Res.string.general_settings,
        onBackPress = { navigator.popBackStack() },
    ) {
        preferenceGroup {
            AppearanceSettingsGroup(
                appTheme = appTheme,
                onAppThemeChange = { scope.launch { DataStore.appTheme.set(it) } },
                nightTheme = nightTheme,
                onNightThemeChange = { scope.launch { DataStore.nightTheme.set(it) } },
                appLanguage = appLanguage,
                onAppLanguageChange = { scope.launch { DataStore.appLanguage.set(it) } },
                nightModes = listOf(0, 1, 2),
            )
            SpeedIntervalPreference(
                value = speedInterval,
                onValueChange = { scope.launch { DataStore.speedInterval.set(it) } },
            )
            LogTerminalModePreference(
                value = logTerminalMode,
                onValueChange = { scope.launch { DataStore.logTerminalMode.set(it) } },
            )
            SwitchPreference(
                value = notificationsChecked,
                onValueChange = { target ->
                    if (!target) {
                        scope.launch { DataStore.browserNotifications.set(false) }
                    } else if (notificationPermission == BrowserNotificationPermission.GRANTED) {
                        scope.launch { DataStore.browserNotifications.set(true) }
                    } else {
                        notifications.requestPermission { result ->
                            scope.launch {
                                DataStore.browserNotifications.set(
                                    result == BrowserNotificationPermission.GRANTED,
                                )
                            }
                        }
                    }
                },
                enabled = notificationsAvailable,
                title = { Text(stringResource(Res.string.web_browser_notifications)) },
                icon = {
                    MaskedIcon(
                        Res.drawable.notifications,
                        color = IconMaskColors.IconLightYellow,
                    )
                },
                summary = { Text(stringResource(notificationSummary)) },
            )
        }
    }
}
