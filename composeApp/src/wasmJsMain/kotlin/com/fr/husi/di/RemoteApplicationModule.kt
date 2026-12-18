@file:OptIn(KoinExperimentalAPI::class)

package com.fr.husi.di

import com.fr.husi.bg.BrowserNotificationClient
import com.fr.husi.bg.RemoteNotificationWatcher
import com.fr.husi.bg.WebBrowserNotificationClient
import com.fr.husi.compose.material3.PlatformMaterialApi
import com.fr.husi.compose.material3.standardPlatformMaterialApi
import com.fr.husi.compose.theme.PlatformThemeApi
import com.fr.husi.compose.theme.standardPlatformThemeApi
import com.fr.husi.database.IndexedDbRemoteServerStore
import com.fr.husi.database.RemoteServerStore
import com.fr.husi.remote.BrowserClient
import com.fr.husi.remote.RemoteClient
import com.fr.husi.remote.RemoteState
import com.fr.husi.repository.Repository
import com.fr.husi.repository.WebRepository
import com.fr.husi.tailscale.RemoteInboxModel
import com.fr.husi.tailscale.RemotePeerModel
import com.fr.husi.tailscale.RemoteSshSessions
import com.fr.husi.tailscale.RemoteUploads
import com.fr.husi.tailscale.dashboardNoticeCounts
import com.fr.husi.ui.clash.ClashRulesBinding
import com.fr.husi.ui.clash.ClashProvidersBinding
import com.fr.husi.ui.clash.ClashSmartBinding
import com.fr.husi.ui.clash.ClashDnsBinding
import com.fr.husi.ui.LibrariesScreen
import com.fr.husi.ui.LocalNavigator
import com.fr.husi.ui.MainScreenScope
import com.fr.husi.ui.RemoteAboutBinding
import com.fr.husi.ui.RemoteRoute
import com.fr.husi.compose.SnackbarEmitter
import com.fr.husi.ui.dashboard.DashboardNoticeTracker
import com.fr.husi.ui.dashboard.DashboardPage
import com.fr.husi.ui.dashboard.RemoteDashboardBinding
import com.fr.husi.ui.dashboard.RemoteDashboardPresenter
import com.fr.husi.ui.dashboard.asNoticeCounts
import com.fr.husi.ui.log.RemoteLogBinding
import com.fr.husi.ui.log.RemoteLogViewModel
import com.fr.husi.ui.remote.RemoteServerEditor
import com.fr.husi.ui.remote.RemoteServerEditorBinding
import com.fr.husi.ui.remote.RemoteServersBinding
import com.fr.husi.ui.remote.RemoteSetupBinding
import com.fr.husi.ui.settings.GeneralSettingsScreen
import com.fr.husi.ui.settings.SettingsScreen
import com.fr.husi.ui.tailscale.RemoteEndpointBinding
import com.fr.husi.ui.tailscale.RemoteExitNodeBinding
import com.fr.husi.ui.tailscale.RemoteInboxBinding
import com.fr.husi.ui.tailscale.RemotePeerBinding
import com.fr.husi.ui.tailscale.RemoteSshBinding
import com.fr.husi.ui.tools.BackupViewModel
import com.fr.husi.ui.tools.RemoteBackupBinding
import com.fr.husi.ui.tools.RemoteNetworkBinding
import com.fr.husi.ui.tools.RemoteNetworkQualityPresenter
import com.fr.husi.ui.tools.RemoteQualityBinding
import com.fr.husi.ui.tools.RemoteStunBinding
import com.fr.husi.ui.tools.RemoteStunPresenter
import com.fr.husi.ui.vpn.RemoteVpnEndpointBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.module.dsl.scopedOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation
import org.koin.dsl.onClose

/** The services that reach the browser; tests replace them with fakes. */
internal val browserPlatformModule = module {
    single<Repository> { WebRepository() }
    single<RemoteClient> { BrowserClient() }
    single<RemoteServerStore> { IndexedDbRemoteServerStore() } onClose { it?.close() }
    single<BrowserNotificationClient> { WebBrowserNotificationClient() } onClose { it?.close() }
}

internal val remoteApplicationModule = module {
    single<PlatformMaterialApi> { standardPlatformMaterialApi() }
    single<PlatformThemeApi> { standardPlatformThemeApi() }
    scope<MainScreenScope> {
        scoped { CoroutineScope(SupervisorJob() + Dispatchers.Default) } onClose { it?.cancel() }
        scoped { RemoteState(get(), get(), get()) } onClose { it?.close() }
        scoped {
            DashboardNoticeTracker(
                noticeCounts = listOf(
                    get<RemoteState>().vpnActions.pendingChallengeKeys.map { it.asNoticeCounts() },
                    get<RemoteState>().tailscaleEndpoints.map { it.dashboardNoticeCounts() },
                ),
            )
        }
        scoped {
            RemoteNotificationWatcher(
                scope = get(),
                remote = get(),
                notifications = get(),
                repository = get(),
            )
        } onClose { it?.close() }
        scoped { RemoteDashboardPresenter(get(), get()) }
        scopedOf(::SnackbarEmitter)
        scopedOf(::RemoteUploads)
        scopedOf(::RemoteSshSessions) onClose { it?.dispose() }
        viewModel { parameters -> RemoteServerEditor(parameters.getOrNull(), get()) }
        viewModel { RemoteLogViewModel(get()) }
        viewModel { RemoteStunPresenter(get()) }
        viewModel { RemoteNetworkQualityPresenter(get()) }
        viewModel { BackupViewModel(remote = get()) }
        viewModel { parameters -> RemotePeerModel(parameters.get(), get()) }
        viewModel { parameters -> RemoteInboxModel(parameters.get(), get()) }

        navigation<RemoteRoute.Setup> { RemoteSetupBinding() }
        navigation<RemoteRoute.Stats> { RemoteDashboardBinding(DashboardPage.Stats) }
        navigation<RemoteRoute.ProxySet> { RemoteDashboardBinding(DashboardPage.ProxySet) }
        navigation<RemoteRoute.Connections> { RemoteDashboardBinding(DashboardPage.Connections) }
        navigation<RemoteRoute.Logs> { RemoteLogBinding() }
        navigation<RemoteRoute.Rules> { ClashRulesBinding() }
        navigation<RemoteRoute.Providers> { ClashProvidersBinding() }
        navigation<RemoteRoute.Smart> { ClashSmartBinding() }
        navigation<RemoteRoute.Dns> { ClashDnsBinding() }
        navigation<RemoteRoute.Tools> { RemoteNetworkBinding() }
        navigation<RemoteRoute.Backup> { RemoteBackupBinding() }
        navigation<RemoteRoute.Settings> { SettingsScreen() }
        navigation<RemoteRoute.GeneralSettings> { GeneralSettingsScreen() }
        navigation<RemoteRoute.About> { RemoteAboutBinding() }
        navigation<RemoteRoute.Libraries> {
            val navigator = LocalNavigator.current
            LibrariesScreen(onBackPress = { navigator.popBackStack() })
        }
        navigation<RemoteRoute.Servers> { RemoteServersBinding() }
        navigation<RemoteRoute.ServerEdit> { RemoteServerEditorBinding(it.id) }
        navigation<RemoteRoute.Stun> { RemoteStunBinding() }
        navigation<RemoteRoute.NetworkQuality> { RemoteQualityBinding() }
        navigation<RemoteRoute.Endpoint> { RemoteEndpointBinding(it.tag) }
        navigation<RemoteRoute.Peer> { RemotePeerBinding(it.tag, it.id) }
        navigation<RemoteRoute.ExitNode> { RemoteExitNodeBinding(it.tag) }
        navigation<RemoteRoute.Inbox> { RemoteInboxBinding(it.tag) }
        navigation<RemoteRoute.VpnEndpoint> { RemoteVpnEndpointBinding(it.tag) }
        navigation<RemoteRoute.Ssh> { RemoteSshBinding() }
    }
}
