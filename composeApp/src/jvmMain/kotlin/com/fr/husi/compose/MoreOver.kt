package com.fr.husi.compose

import androidx.compose.material3.AppBarMenuState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.fr.husi.compose.material3.Icon
import com.fr.husi.compose.material3.Text
import com.fr.husi.resources.Res
import com.fr.husi.resources.expand
import com.fr.husi.resources.more
import com.fr.husi.resources.more_vert
import com.fr.husi.resources.navigate_next
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun ExpandableDropdownMenuItem(
    text: String,
    shape: Shape = MenuDefaults.shape,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        onClick = onClick,
        text = { Text(text) },
        shape = shape,
        modifier = modifier,
        trailingContent = {
            Icon(
                imageVector = vectorResource(Res.drawable.navigate_next),
                contentDescription = stringResource(Res.string.expand),
            )
        },
    )
}

@Composable
fun MoreOverIcon(menuState: AppBarMenuState) {
    SimpleIconButton(
        imageVector = vectorResource(Res.drawable.more_vert),
        contentDescription = stringResource(Res.string.more),
        onClick = menuState::show,
    )
}
