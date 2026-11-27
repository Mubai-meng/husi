package com.fr.husi.ui

import androidx.compose.runtime.Composable
import com.fr.husi.ktx.blankAsNull
import com.fr.husi.remote.RemoteState
import org.koin.compose.koinInject

@Composable
internal fun RemoteAboutBinding() {
    val remote = koinInject<RemoteState>()
    val navigator = LocalNavigator.current
    AboutScreenContent(
        onBackPress = { navigator.popBackStack() },
        onNavigateToLibraries = { navigator.navigateTo(RemoteRoute.Libraries) },
        boxVersion = remote.version.blankAsNull(),
    )
}
