@file:OptIn(ExperimentalComposeUiApi::class)

package com.fr.husi

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.fr.husi.di.browserPlatformModule
import com.fr.husi.di.remoteApplicationModule
import com.fr.husi.ui.WebApp
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

fun main() {
    ComposeViewport {
        KoinApplication(
            configuration = koinConfiguration(
                declaration = {
                    modules(
                        browserPlatformModule,
                        remoteApplicationModule
                    )
                }
            ),
            content = {
                WebApp()
            }
        )
    }
}
