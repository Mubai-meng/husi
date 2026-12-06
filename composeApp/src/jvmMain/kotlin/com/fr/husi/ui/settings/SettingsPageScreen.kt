package com.fr.husi.ui.settings

import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.fr.husi.bg.Executable
import com.fr.husi.compose.preferenceGroup
import com.fr.husi.database.DataStore
import com.fr.husi.database.SagerDatabase
import com.fr.husi.ktx.restartApplication
import com.fr.husi.ktx.runOnDefaultDispatcher
import com.fr.husi.repository.resolveRepository
import com.fr.husi.resources.Res
import com.fr.husi.resources.app_update_settings
import com.fr.husi.resources.apply
import com.fr.husi.resources.cag_dns
import com.fr.husi.resources.cag_misc
import com.fr.husi.resources.general_settings
import com.fr.husi.resources.inbound_settings
import com.fr.husi.resources.need_reload
import com.fr.husi.resources.need_restart
import com.fr.husi.resources.ntp_category
import com.fr.husi.resources.protocol_settings
import com.fr.husi.resources.route_options
import com.fr.husi.resources.speed_test_settings
import com.fr.husi.resources.system_daemon
import com.fr.husi.compose.LocalSnackbarEmitter
import com.fr.husi.ui.NavRoutes
import com.fr.husi.ui.PlatformDaemonSettingsGroup
import com.fr.husi.ui.StringOrRes
import com.fr.husi.ui.platformAppUpdateSettings
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun SettingsPageScreen(
    kind: NavRoutes.SettingsPage.Kind,
    onBackPress: () -> Unit,
    openAppManager: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = LocalSnackbarEmitter.current

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            DataStore.initGlobal()
        }
    }

    fun needReload() {
        if (!DataStore.serviceState.started) return
        snackbar.show(
            StringOrRes.Res(Res.string.need_reload),
            StringOrRes.Res(Res.string.apply),
        ) { result ->
            if (result == SnackbarResult.Dismissed) return@show
            resolveRepository().reloadService()
        }
    }

    fun needRestart() {
        snackbar.show(
            StringOrRes.Res(Res.string.need_restart),
            StringOrRes.Res(Res.string.apply),
        ) { result ->
            if (result == SnackbarResult.Dismissed) return@show
            resolveRepository().stopService()
            runOnDefaultDispatcher {
                delay(500.milliseconds)
                SagerDatabase.instance.close()
                Executable.killAll(true)
                restartApplication()
            }
        }
    }

    val title = when (kind) {
        NavRoutes.SettingsPage.Kind.General -> Res.string.general_settings
        NavRoutes.SettingsPage.Kind.Daemon -> Res.string.system_daemon
        NavRoutes.SettingsPage.Kind.Route -> Res.string.route_options
        NavRoutes.SettingsPage.Kind.Protocol -> Res.string.protocol_settings
        NavRoutes.SettingsPage.Kind.Dns -> Res.string.cag_dns
        NavRoutes.SettingsPage.Kind.Inbound -> Res.string.inbound_settings
        NavRoutes.SettingsPage.Kind.Misc -> Res.string.cag_misc
        NavRoutes.SettingsPage.Kind.Ntp -> Res.string.ntp_category
        NavRoutes.SettingsPage.Kind.AppUpdate -> Res.string.app_update_settings
        NavRoutes.SettingsPage.Kind.SpeedTest -> Res.string.speed_test_settings
    }

    SettingsPage(title = title, modifier = modifier, onBackPress = onBackPress) {
        when (kind) {
            NavRoutes.SettingsPage.Kind.General -> preferenceGroup {
                GeneralSettingsGroup(
                    needReload = { needReload() },
                    needRestart = { needRestart() },
                    showMessage = { message ->
                        snackbar.show(StringOrRes.Direct(message))
                    },
                )
            }
            NavRoutes.SettingsPage.Kind.Daemon -> preferenceGroup {
                PlatformDaemonSettingsGroup(
                    showMessage = { message ->
                        snackbar.show(StringOrRes.Direct(message))
                    },
                )
            }
            NavRoutes.SettingsPage.Kind.Route -> preferenceGroup {
                RouteSettingsGroup(
                    needReload = { needReload() },
                    openAppManager = openAppManager,
                )
            }
            NavRoutes.SettingsPage.Kind.Protocol -> preferenceGroup {
                ProtocolSettingsGroup(
                    needReload = { needReload() },
                )
            }
            NavRoutes.SettingsPage.Kind.Dns -> preferenceGroup {
                DnsSettingsGroup(
                    needReload = { needReload() },
                )
            }
            NavRoutes.SettingsPage.Kind.Inbound -> preferenceGroup {
                InboundSettingsGroup(
                    needReload = { needReload() },
                )
            }
            NavRoutes.SettingsPage.Kind.Misc -> preferenceGroup {
                MiscSettingsGroup(
                    needReload = { needReload() },
                    needRestart = { needRestart() },
                )
            }
            NavRoutes.SettingsPage.Kind.Ntp -> preferenceGroup {
                NtpSettingsGroup(
                    needReload = { needReload() },
                )
            }
            NavRoutes.SettingsPage.Kind.AppUpdate -> platformAppUpdateSettings()
            // 带宽测速设置：只读写测速专属 DataStore，改完即时生效
            // （下一轮测速开始时取快照），不需要 reload 服务。
            NavRoutes.SettingsPage.Kind.SpeedTest -> preferenceGroup {
                SpeedTestSettingsGroup()
            }
        }
    }
}
