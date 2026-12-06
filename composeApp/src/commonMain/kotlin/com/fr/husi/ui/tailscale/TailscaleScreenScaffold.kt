package com.fr.husi.ui.tailscale

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.fr.husi.compose.BoxedVerticalScrollbar
import com.fr.husi.compose.CapsuleActionsScope
import com.fr.husi.compose.CapsuleTopBar
import com.fr.husi.compose.ProvidePreferenceLocals
import com.fr.husi.compose.SimpleIconButton
import com.fr.husi.compose.fadingEdge
import com.fr.husi.compose.material3.Text
import com.fr.husi.compose.safeDrawingInsets
import com.fr.husi.compose.scaffoldContentWindowInsets
import com.fr.husi.compose.theme.HusiScrollbarDefaults
import com.fr.husi.compose.withNavigation
import com.fr.husi.resources.Res
import com.fr.husi.resources.arrow_back
import com.fr.husi.resources.back
import io.github.oikvpqya.compose.fastscroller.rememberScrollbarAdapter
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
internal fun TailscaleScreenScaffold(
    title: String,
    onBackPress: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable CapsuleActionsScope.() -> Unit = {},
    contentModifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val hazeState = rememberHazeState()
    val windowInsets = safeDrawingInsets()
    val listState = rememberLazyListState()

    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = scaffoldContentWindowInsets(),
        topBar = {
            CapsuleTopBar(
                hazeState = hazeState,
                navigationIcon = {
                    SimpleIconButton(
                        imageVector = vectorResource(Res.drawable.arrow_back),
                        contentDescription = stringResource(Res.string.back),
                        onClick = onBackPress,
                    )
                },
                title = { Text(title) },
                actions = actions,
                windowInsets =
                    windowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        ProvidePreferenceLocals {
            val contentPadding = innerPadding.withNavigation()
            Row(
                modifier = Modifier.fillMaxSize().then(contentModifier).hazeSource(hazeState),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxHeight().fadingEdge(listState),
                    contentPadding = contentPadding,
                    content = content,
                )
                BoxedVerticalScrollbar(
                    modifier = Modifier.padding(contentPadding).fillMaxHeight(),
                    adapter = rememberScrollbarAdapter(scrollState = listState),
                    style = HusiScrollbarDefaults.style(),
                )
            }
        }
    }
}
