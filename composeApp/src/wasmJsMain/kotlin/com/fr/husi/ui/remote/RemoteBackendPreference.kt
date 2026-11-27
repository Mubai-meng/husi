package com.fr.husi.ui.remote

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import com.fr.husi.compose.IconMaskColors
import com.fr.husi.compose.ListPreference
import com.fr.husi.compose.MaskedIcon
import com.fr.husi.compose.material3.Text
import com.fr.husi.database.RemoteBackend
import com.fr.husi.resources.Res
import com.fr.husi.resources.remote_backend
import com.fr.husi.resources.remote_backend_auto
import com.fr.husi.resources.settings
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RemoteBackendPreference(
    value: RemoteBackend,
    onValueChange: (RemoteBackend) -> Unit,
    modifier: Modifier = Modifier,
) {
    ListPreference(
        modifier = modifier,
        value = value,
        onValueChange = onValueChange,
        values = RemoteBackend.entries,
        title = { Text(stringResource(Res.string.remote_backend)) },
        summary = { Text(remoteBackendLabel(value)) },
        valueToText = { AnnotatedString(remoteBackendLabel(it)) },
        icon = { MaskedIcon(Res.drawable.settings, IconMaskColors.IconLightBlue) },
    )
}

@Composable
internal fun remoteBackendLabel(value: RemoteBackend): String =
    when (value) {
        RemoteBackend.AUTO -> stringResource(Res.string.remote_backend_auto)
        RemoteBackend.SING_BOX -> "sing-box"
        RemoteBackend.CLASH -> "Clash"
    }
