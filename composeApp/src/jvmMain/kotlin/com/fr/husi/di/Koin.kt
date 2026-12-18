package com.fr.husi.di

import com.fr.husi.PLUGIN_CA_FILE
import com.fr.husi.bg.AppUpdateAutoChecker
import com.fr.husi.bg.GitHubApi
import com.fr.husi.compose.material3.PlatformMaterialApi
import com.fr.husi.compose.theme.PlatformThemeApi
import com.fr.husi.core.CoreClient
import com.fr.husi.core.CoreVersionCache
import com.fr.husi.core.WireCoreClient
import com.fr.husi.core.remote.RemoteControlManager
import com.fr.husi.database.SagerDatabase
import com.fr.husi.group.OpenOnlineConfigApi
import com.fr.husi.group.SIP008Api
import com.fr.husi.ikev2.IKEv2StatusRepository
import com.fr.husi.net.AppHttpClient
import com.fr.husi.net.HttpFetcher
import com.fr.husi.net.RawHttpApi
import com.fr.husi.net.RetrofitHttpFetcher
import com.fr.husi.net.RetrofitWebDAVClient
import com.fr.husi.net.WebDAVApi
import com.fr.husi.net.WebDAVClient
import com.fr.husi.net.createAppRetrofit
import com.fr.husi.repository.LocalRepository
import com.fr.husi.repository.Repository
import com.fr.husi.tailscale.TaildropSendManager
import com.fr.husi.tailscale.TailscaleSSHSessionManager
import com.fr.husi.tailscale.TailscaleStatusRepository
import com.fr.husi.tailscale.dashboardNoticeCounts
import com.fr.husi.ui.ImportLinkInteractor
import com.fr.husi.ui.dashboard.DashboardNoticeTracker
import com.fr.husi.ui.dashboard.asNoticeCounts
import com.fr.husi.ui.openconnect.OpenConnectAuthController
import com.fr.husi.ui.openvpn.OpenVPNAuthController
import io.github.vinceglb.filekit.resolve
import kotlinx.coroutines.flow.map
import okhttp3.Call
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.create

private fun commonUiModule() = module {
    single<Repository> { get<LocalRepository>() }
    single<PlatformMaterialApi> { platformMaterialApi() }
    single<PlatformThemeApi> { platformThemeApi() }
    // Resolve the socket base path on channel open so CoreHostController can
    // switch between the session working dir and the system daemon path.
    single<CoreClient> {
        val repository = get<LocalRepository>()
        WireCoreClient.local { coreClientBasePath(repository) }
    }
    single {
        val repository = get<LocalRepository>()
        AppHttpClient(
            repository.externalAssetsDir.resolve(PLUGIN_CA_FILE),
            ::prepareHttpRoots,
            platformDirectCallFactory(repository),
        )
    }
    single {
        createAppRetrofit(callFactory = get<AppHttpClient>())
    }
    single<RawHttpApi> { get<Retrofit>().create() }
    single<WebDAVApi> { get<Retrofit>().create() }
    single<GitHubApi> { get<Retrofit>().create() }
    single<SIP008Api> { get<Retrofit>().create() }
    single<OpenOnlineConfigApi> { get<Retrofit>().create() }
    single<HttpFetcher> { RetrofitHttpFetcher(get()) }
    single<WebDAVClient> { RetrofitWebDAVClient(get()) }
    single { CoreVersionCache(coreClient = get()) }
    single {
        // Written at startup from the user's certificate provider: by loadCA() on Android, by
        // the core host controller on desktop.
        val rootCertificates = get<LocalRepository>().externalAssetsDir.resolve(PLUGIN_CA_FILE)
        RemoteControlManager(
            localClient = get(),
            dao = SagerDatabase.remoteServerDao,
            remoteClientFactory = { url, secret ->
                WireCoreClient.remote(url, secret, roots = rootCertificates)
            },
        )
    }
    single { AppUpdateAutoChecker() }
    singleOf(::ImportLinkInteractor)
    single { OpenConnectAuthController(targets = get<RemoteControlManager>().runningTarget) }
    single { OpenVPNAuthController(targets = get<RemoteControlManager>().runningTarget) }
    single { IKEv2StatusRepository(targets = get<RemoteControlManager>().runningTarget) }
    single {
        DashboardNoticeTracker(
            noticeCounts = listOf(
                get<OpenConnectAuthController>().pendingChallengeKeys.map { it.asNoticeCounts() },
                get<OpenVPNAuthController>().pendingChallengeKeys.map { it.asNoticeCounts() },
                get<TailscaleStatusRepository>().snapshot.map { it.endpoints.dashboardNoticeCounts() },
            ),
        )
    }
    single { TailscaleStatusRepository(targets = get<RemoteControlManager>().runningTarget) }
    single { TaildropSendManager(targets = get<RemoteControlManager>().runningTarget) }
    single { TailscaleSSHSessionManager(targets = get<RemoteControlManager>().runningTarget) }
}

/**
 * Directory that holds `api.sock` for [WireCoreClient] (or, for the Windows daemon, the pipe
 * path itself). Android: the files dir, which `initCore` makes the core's internal assets path.
 * Desktop: the session host working dir under the data directory, or the daemon's.
 */
internal expect fun coreClientBasePath(repository: LocalRepository): String

internal expect suspend fun prepareHttpRoots()
internal expect fun platformDirectCallFactory(repository: LocalRepository): suspend (isHttps: Boolean) -> Call.Factory?

internal expect fun platformMaterialApi(): PlatformMaterialApi
internal expect fun platformThemeApi(): PlatformThemeApi
internal expect fun platformRepositoryModule(repository: LocalRepository): Module
internal expect fun platformKoinModules(): List<Module>

fun initHusiKoin(repository: LocalRepository) {
    if (GlobalContext.getOrNull() != null) return
    startKoin {
        modules(
            listOf(platformRepositoryModule(repository), commonUiModule(), commonNavigationModule) +
                platformKoinModules(),
        )
    }
}
