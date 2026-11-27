package com.fr.husi

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.fr.husi.compose.LocalFlagEmojiTextStyler
import com.fr.husi.compose.WindowsFlagEmojiText
import com.fr.husi.database.DataStore
import com.fr.husi.database.preference.getBlocking
import com.fr.husi.platform.PlatformInfo

@Composable
internal fun ProvideDesktopEnvironment(content: @Composable () -> Unit) {
    installAppLanguageEnvironment { DataStore.appLanguage.getBlocking() }

    val appLanguageTag by DataStore.appLanguage.flow()
        .collectAsState("")

    if (PlatformInfo.isWindows) {
        CompositionLocalProvider(LocalFlagEmojiTextStyler provides WindowsFlagEmojiText) {
            ProvideAppLanguageEnvironment(appLanguageTag, content)
        }
    } else {
        ProvideAppLanguageEnvironment(appLanguageTag, content)
    }
}
