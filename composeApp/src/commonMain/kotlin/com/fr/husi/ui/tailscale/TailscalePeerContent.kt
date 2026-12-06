package com.fr.husi.ui.tailscale

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import com.fr.husi.compose.IconMaskColors
import com.fr.husi.compose.IconMaskShapes
import com.fr.husi.compose.MaskedIcon
import com.fr.husi.compose.Preference
import com.fr.husi.compose.SimpleIconButton
import com.fr.husi.compose.material3.Text
import com.fr.husi.compose.preferenceGroup
import com.fr.husi.compose.setPlainText
import com.fr.husi.ktx.formatBytes
import com.fr.husi.resources.Res
import com.fr.husi.resources.action_copy
import com.fr.husi.resources.active
import com.fr.husi.resources.computer_cancel
import com.fr.husi.resources.content_copy
import com.fr.husi.resources.copy_success
import com.fr.husi.resources.details
import com.fr.husi.resources.dns
import com.fr.husi.resources.ipv4
import com.fr.husi.resources.ipv6
import com.fr.husi.resources.person
import com.fr.husi.resources.send
import com.fr.husi.resources.tailscale_exit_node
import com.fr.husi.resources.tailscale_expired
import com.fr.husi.resources.tailscale_hostname
import com.fr.husi.resources.tailscale_key_expiry
import com.fr.husi.resources.tailscale_last_seen
import com.fr.husi.resources.tailscale_logout
import com.fr.husi.resources.tailscale_magic_dns
import com.fr.husi.resources.tailscale_os
import com.fr.husi.resources.tailscale_reauthenticate
import com.fr.husi.resources.tailscale_received
import com.fr.husi.resources.tailscale_shared_in
import com.fr.husi.resources.tailscale_ssh
import com.fr.husi.resources.tailscale_ssh_summary
import com.fr.husi.resources.tailscale_transmitted
import com.fr.husi.resources.terminal
import com.fr.husi.resources.tools_network
import com.fr.husi.resources.vpn_key
import com.fr.husi.tailscale.TAILSCALE_STATE_RUNNING
import com.fr.husi.tailscale.TailscaleEndpointState
import com.fr.husi.tailscale.TailscalePeerState
import com.fr.husi.tailscale.TailscalePingState
import com.fr.husi.compose.LocalSnackbarEmitter
import com.fr.husi.ui.StringOrRes
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

internal fun LazyListScope.tailscalePeerContent(
    endpoint: TailscaleEndpointState,
    peer: TailscalePeerState,
    ping: TailscalePingState,
    supportsReauthenticate: Boolean,
    canSSH: Boolean,
    canSend: Boolean,
    dragging: Boolean,
    dropModifier: Modifier,
    onStartPing: () -> Unit,
    onStopPing: () -> Unit,
    onSsh: () -> Unit,
    onSendFiles: () -> Unit,
    onReauthenticate: () -> Unit,
    onLogout: () -> Unit,
    sendSessions: LazyListScope.() -> Unit = {},
) {
    val isSelf = endpoint.selfPeer?.id == peer.id
    preferenceGroup(key = "identity") {
        if (isSelf && endpoint.networkName.isNotEmpty()) {
            Preference(
                title = { Text(stringResource(Res.string.tools_network)) },
                summary = { Text(endpoint.networkName) },
                icon = {
                    MaskedIcon(
                        resource = Res.drawable.dns,
                        color = IconMaskColors.IconLightBlue,
                    )
                },
            )
        }
        if (peer.dnsName.isNotEmpty()) {
            Preference(
                title = { Text(stringResource(Res.string.tailscale_magic_dns)) },
                summary = { Text(peer.dnsName) },
                widgetContainer = { CopyButton(peer.dnsName) },
                icon = {
                    MaskedIcon(
                        resource = Res.drawable.dns,
                        color = IconMaskColors.IconCyan,
                    )
                },
            )
        }
        if (peer.hostName.isNotEmpty()) {
            Preference(
                title = { Text(stringResource(Res.string.tailscale_hostname)) },
                summary = { Text(peer.hostName) },
                widgetContainer = { CopyButton(peer.hostName) },
                icon = {
                    MaskedIcon(
                        resource = Res.drawable.person,
                        color = IconMaskColors.IconWarmGray,
                    )
                },
            )
        }
    }
    if (peer.tailscaleIps.isNotEmpty()) {
        preferenceGroup(key = "addresses") {
            for (address in peer.tailscaleIps) {
                val label =
                    stringResource(
                        if (address.contains(':')) {
                            Res.string.ipv6
                        } else {
                            Res.string.ipv4
                        },
                    )
                Preference(
                    title = { Text(label) },
                    summary = { Text(address) },
                    icon = {
                        MaskedIcon(
                            resource = Res.drawable.dns,
                            color = IconMaskColors.IconLightBlue,
                        )
                    },
                    widgetContainer = { CopyButton(address) },
                )
            }
        }
    }
    if (!isSelf) {
        item(key = "ping") {
            PingCard(
                ping = ping,
                enabled = peer.tailscaleIps.isNotEmpty(),
                onStart = onStartPing,
                onStop = onStopPing,
            )
        }
    }
    if (canSSH) {
        preferenceGroup(key = "ssh") {
            Preference(
                title = { Text(stringResource(Res.string.tailscale_ssh)) },
                summary = { Text(stringResource(Res.string.tailscale_ssh_summary)) },
                icon = {
                    MaskedIcon(
                        resource = Res.drawable.terminal,
                        color = IconMaskColors.IconLightGreen,
                    )
                },
                onClick = onSsh,
            )
        }
    }
    if (canSend) {
        item(key = "send") {
            SendFilesCard(
                peerName = peer.displayName,
                dragging = dragging,
                onClick = onSendFiles,
                modifier = dropModifier,
            )
        }
        sendSessions()
    }
    preferenceGroup(key = "details") {
        if (peer.operatingSystem.isNotEmpty()) {
            Preference(
                title = { Text(stringResource(Res.string.tailscale_os)) },
                summary = { Text(peer.operatingSystem) },
                icon = {
                    MaskedIcon(
                        resource = Res.drawable.person,
                        color = IconMaskColors.IconWarmGray,
                    )
                },
            )
        }
        Preference(
            title = { Text(stringResource(Res.string.tailscale_key_expiry)) },
            summary = {
                Text(
                    text = tailscaleKeyExpiryText(peer),
                    color =
                        if (peer.expired) {
                            MaterialTheme.colorScheme.error
                        } else {
                            Color.Unspecified
                        },
                )
            },
            icon = {
                MaskedIcon(
                    resource = Res.drawable.computer_cancel,
                    color =
                        if (peer.expired) IconMaskColors.IconCoral
                        else IconMaskColors.IconLightOrange,
                )
            },
        )
        if (!peer.online && peer.lastSeen > 0L) {
            Preference(
                title = { Text(stringResource(Res.string.tailscale_last_seen)) },
                summary = { Text(tailscaleSeenText(peer.lastSeen)) },
                icon = {
                    MaskedIcon(
                        resource = Res.drawable.person,
                        color = IconMaskColors.IconWarmGray,
                    )
                },
            )
        }
        if (!isSelf) {
            Preference(
                title = { Text(stringResource(Res.string.tailscale_received)) },
                summary = { Text(peer.receivedBytes.formatBytes()) },
                icon = {
                    MaskedIcon(
                        resource = Res.drawable.send,
                        color = IconMaskColors.IconLightGreen,
                    )
                },
            )
            Preference(
                title = { Text(stringResource(Res.string.tailscale_transmitted)) },
                summary = { Text(peer.transmittedBytes.formatBytes()) },
                icon = {
                    MaskedIcon(
                        resource = Res.drawable.send,
                        color = IconMaskColors.IconLightBlue,
                    )
                },
            )
        }
        peerBadgeSummary(peer)?.let { summary ->
            Preference(
                title = { Text(stringResource(Res.string.details)) },
                summary = { Text(summary) },
                icon = {
                    MaskedIcon(
                        resource = Res.drawable.person,
                        color = IconMaskColors.IconLavender,
                    )
                },
            )
        }
        val interactiveAuth = isSelf
            && !endpoint.keyAuth
            && endpoint.backendState == TAILSCALE_STATE_RUNNING
        if (interactiveAuth && supportsReauthenticate) {
            Preference(
                title = { Text(stringResource(Res.string.tailscale_reauthenticate)) },
                icon = {
                    MaskedIcon(
                        resource = Res.drawable.vpn_key,
                        color = IconMaskColors.IconLavender,
                        shape = IconMaskShapes.credential(),
                    )
                },
                onClick = onReauthenticate,
            )
        }
        if (interactiveAuth) {
            Preference(
                title = {
                    Text(
                        text = stringResource(Res.string.tailscale_logout),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                icon = {
                    MaskedIcon(
                        resource = Res.drawable.computer_cancel,
                        color = IconMaskColors.IconCoral,
                    )
                },
                onClick = onLogout,
            )
        }
    }
}

@Composable
private fun peerBadgeSummary(peer: TailscalePeerState): String? {
    val parts = buildList {
        if (peer.exitNode) add(stringResource(Res.string.tailscale_exit_node))
        if (peer.active) add(stringResource(Res.string.active))
        if (peer.expired) add(stringResource(Res.string.tailscale_expired))
        if (peer.shareeNode) add(stringResource(Res.string.tailscale_shared_in))
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(separator = " · ")
}

@Composable
private fun CopyButton(text: String) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val snackbar = LocalSnackbarEmitter.current
    SimpleIconButton(
        imageVector = vectorResource(Res.drawable.content_copy),
        contentDescription = stringResource(Res.string.action_copy),
        onClick = {
            scope.launch { clipboard.setPlainText(text) }
            snackbar.show(StringOrRes.Res(Res.string.copy_success))
        },
    )
}
