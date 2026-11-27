package com.fr.husi.ui.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.fr.husi.compose.IconMaskColors
import com.fr.husi.compose.MaskedIcon
import com.fr.husi.compose.Preference
import com.fr.husi.compose.material3.Text
import com.fr.husi.compose.preferenceGroup
import com.fr.husi.ktx.Logs
import com.fr.husi.remote.RemoteState
import com.fr.husi.remote.responses
import com.fr.husi.resources.Res
import com.fr.husi.resources.clash_dns
import com.fr.husi.resources.tools_network
import com.fr.husi.resources.wifi
import com.fr.husi.ui.LocalNavigator
import com.fr.husi.ui.RemoteRoute
import com.fr.husi.ui.remote.RemoteMenu
import com.fr.husi.ui.settings.SettingsPage
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun RemoteNetworkBinding() {
    val navigator = LocalNavigator.current
    val remote = koinInject<RemoteState>()
    if (remote.isClash) {
        SettingsPage(Res.string.tools_network, onBackPress = { navigator.popBackStack() }) {
            preferenceGroup {
                Preference(title = { Text(stringResource(Res.string.clash_dns)) },
                    icon = { MaskedIcon(Res.drawable.wifi, IconMaskColors.IconLightBlue) },
                    onClick = { navigator.navigateTo(RemoteRoute.Dns) })
            }
        }
        return
    }
    NetworkToolsContent(
        onBackPress = { navigator.popBackStack() },
        onOpenStun = { navigator.navigateTo(RemoteRoute.Stun) },
        onOpenNetworkQuality = { navigator.navigateTo(RemoteRoute.NetworkQuality) },
    )
}

@Composable
internal fun RemoteStunBinding() {
    val remote = koinInject<RemoteState>()
    val presenter = koinViewModel<RemoteStunPresenter>()
    val navigator = LocalNavigator.current
    LifecycleStartEffect(presenter) {
        onStopOrDispose { presenter.cancel() }
    }
    StunScreenContent(
        presenter,
        remote.connected,
        { navigator.popBackStack() },
        { RemoteMenu(1, it) },
        { value, select, modifier -> RemoteOutboundBinding(value, select, modifier) },
    )
}

@Composable
internal fun RemoteQualityBinding() {
    val remote = koinInject<RemoteState>()
    val presenter = koinViewModel<RemoteNetworkQualityPresenter>()
    val navigator = LocalNavigator.current
    LifecycleStartEffect(presenter) {
        onStopOrDispose { presenter.cancel() }
    }
    NetworkQualityScreenContent(
        presenter,
        remote.connected,
        { navigator.popBackStack() },
        { RemoteMenu(1, it) },
        { value, select, modifier -> RemoteOutboundBinding(value, select, modifier) },
    )
}

@Composable
private fun RemoteOutboundBinding(value: String, select: (String) -> Unit, modifier: Modifier) {
    val remote = koinInject<RemoteState>()
    val lifecycleOwner = LocalLifecycleOwner.current
    var tags by remember(remote.selected) { mutableStateOf(listOf("")) }
    LaunchedEffect(lifecycleOwner, remote.selected) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                remote.client.service.SubscribeOutbounds().responses().collect { update ->
                    tags = listOf("") + update.outbounds.map { it.tag }
                }
            } catch (failure: Exception) {
                if (failure is CancellationException) throw failure
                Logs.w("RemoteToolBindings operation failed", failure)
            }
        }
    }
    OutboundSelector(value, select, tags, modifier)
}
