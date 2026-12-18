@file:OptIn(ExperimentalCoroutinesApi::class)

package com.fr.husi.ui

import com.fr.husi.Key
import com.fr.husi.database.preference.long
import com.fr.husi.proto.daemon.VPNAuthChallenge
import com.fr.husi.proto.daemon.VPNEndpointStatus
import com.fr.husi.proto.daemon.VPNStatusUpdate
import com.fr.husi.remote.RemoteState
import com.fr.husi.test.FakePreferencesDataStore
import com.fr.husi.test.FakeRemoteClient
import com.fr.husi.test.FakeRemoteServerStore
import com.fr.husi.ui.vpn.RemoteVpnActions
import com.fr.husi.vpn.VPN_ENDPOINT_STATE_AUTH_PENDING
import com.fr.husi.vpn.VPN_ENDPOINT_STATE_CONNECTED
import com.fr.husi.vpn.VPN_ENDPOINT_TYPE_OPENCONNECT
import com.fr.husi.vpn.VPN_ENDPOINT_TYPE_OPENVPN
import com.fr.husi.vpn.vpnAuthChallengeKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RemoteVpnAuthActionsTest {

    @Test
    fun `vpn actions track keys dismiss undismiss activeEndpoint clear and supersede`() = runTest {
        withRemote { remote ->
            val actions = RemoteVpnActions(remote)
            actions.update(
                VPNStatusUpdate(
                    endpoints = listOf(
                        VPNEndpointStatus(
                            endpointTag = "other",
                            endpointType = VPN_ENDPOINT_TYPE_OPENVPN,
                            protocolName = "OpenVPN",
                            state = VPN_ENDPOINT_STATE_CONNECTED,
                        ),
                        VPNEndpointStatus(
                            endpointTag = "office",
                            endpointType = VPN_ENDPOINT_TYPE_OPENCONNECT,
                            protocolName = "OpenConnect",
                            state = VPN_ENDPOINT_STATE_AUTH_PENDING,
                            authChallenge = VPNAuthChallenge(id = "c1"),
                        ),
                    ),
                ),
            )
            assertEquals(setOf(vpnAuthChallengeKey("office", "c1")), actions.pendingChallengeKeys.value)
            assertEquals("c1", actions.pendingDialogAuth.value?.challenge?.id)
            assertEquals("OpenConnect", actions.pendingDialogAuth.value?.protocolName)

            actions.setActiveEndpoint("office")
            assertNull(actions.pendingDialogAuth.value)
            assertEquals(setOf(vpnAuthChallengeKey("office", "c1")), actions.pendingChallengeKeys.value)

            actions.setActiveEndpoint(null)
            assertEquals("c1", actions.pendingDialogAuth.value?.challenge?.id)

            actions.dismissDialog("office", "c1")
            assertNull(actions.pendingDialogAuth.value)
            assertEquals(setOf(vpnAuthChallengeKey("office", "c1")), actions.pendingChallengeKeys.value)

            actions.undismissDialog("office", "c1")
            assertEquals("c1", actions.pendingDialogAuth.value?.challenge?.id)

            // Dismiss old challenge; new challenge supersedes and shows dialog.
            actions.dismissDialog("office", "c1")
            assertNull(actions.pendingDialogAuth.value)
            actions.update(
                VPNStatusUpdate(
                    endpoints = listOf(
                        VPNEndpointStatus(
                            endpointTag = "office",
                            endpointType = VPN_ENDPOINT_TYPE_OPENCONNECT,
                            protocolName = "OpenConnect",
                            state = VPN_ENDPOINT_STATE_AUTH_PENDING,
                            authChallenge = VPNAuthChallenge(id = "c2"),
                        ),
                    ),
                ),
            )
            assertEquals("c2", actions.pendingDialogAuth.value?.challenge?.id)

            actions.dismissDialog("office", "c2")
            assertNull(actions.pendingDialogAuth.value)
            actions.clearDismissed()
            assertEquals("c2", actions.pendingDialogAuth.value?.challenge?.id)
        }
    }

    private suspend fun TestScope.withRemote(block: suspend (RemoteState) -> Unit) {
        val scope = CoroutineScope(backgroundScope.coroutineContext + SupervisorJob())
        val remote = RemoteState(
            scope = scope,
            client = FakeRemoteClient(),
            serverStore = FakeRemoteServerStore(),
            speedInterval = flowOf(1000),
            activeServerId = FakePreferencesDataStore().preferences.long(Key.ACTIVE_REMOTE_SERVER_ID),
        )
        try {
            block(remote)
        } finally {
            remote.close()
        }
    }
}
