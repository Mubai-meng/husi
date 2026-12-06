package com.fr.husi.ui

import androidx.compose.runtime.Composable
import com.fr.husi.ktx.blankAsNull
import com.fr.husi.remote.RemoteState
import com.fr.husi.resources.Res
import com.fr.husi.resources.metacubex
import com.fr.husi.resources.sing_box_icon
import org.koin.compose.koinInject

@Composable
internal fun RemoteAboutBinding() {
    val remote = koinInject<RemoteState>()
    val navigator = LocalNavigator.current
    val version = remote.version.blankAsNull()
    val boxVersionIcon = if (remote.isClash && version?.contains("sing-box", ignoreCase = true) == false) {
        Res.drawable.metacubex
    } else {
        Res.drawable.sing_box_icon
    }
    AboutScreenContent(
        onBackPress = { navigator.popBackStack() },
        onNavigateToLibraries = { navigator.navigateTo(RemoteRoute.Libraries) },
        boxVersion = version,
        boxVersionIcon = boxVersionIcon,
    )
}
