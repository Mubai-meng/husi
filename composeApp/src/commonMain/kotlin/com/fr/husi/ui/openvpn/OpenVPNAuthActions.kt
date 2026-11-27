package com.fr.husi.ui.openvpn

import com.fr.husi.vpn.OpenVPNChallengeState
import com.fr.husi.vpn.OpenVPNEndpointState
import com.fr.husi.vpn.PendingVpnAuth
import kotlinx.coroutines.flow.StateFlow

typealias PendingOpenVPNAuth = PendingVpnAuth<OpenVPNChallengeState>

interface OpenVPNAuthActions {
    val endpoints: StateFlow<List<OpenVPNEndpointState>>
    suspend fun submitAuthChallenge(endpointTag: String, challenge: OpenVPNChallengeState, username: String, password: String, secret: String): String?
    suspend fun cancelAuthChallenge(endpointTag: String, challengeId: String): String?
}
