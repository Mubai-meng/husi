package com.fr.husi.ui.openconnect

import com.fr.husi.vpn.OpenConnectAuthChallengeState
import com.fr.husi.vpn.OpenConnectBrowserResultState
import com.fr.husi.vpn.OpenConnectEndpointState
import com.fr.husi.vpn.PendingVpnAuth
import kotlinx.coroutines.flow.StateFlow

typealias PendingOpenConnectAuth = PendingVpnAuth<OpenConnectAuthChallengeState>

interface OpenConnectAuthActions {
    val endpoints: StateFlow<List<OpenConnectEndpointState>>
    suspend fun submitAuthChallenge(endpointTag: String, challenge: OpenConnectAuthChallengeState, formValues: Map<String, String>?, browserResult: OpenConnectBrowserResultState?): String?
    suspend fun cancelAuthChallenge(endpointTag: String, challengeId: String): String?
}
