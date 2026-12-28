package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.DockCustomizeViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.analytics
import rnfmusic.composeapp.generated.resources.customize_dock
import rnfmusic.composeapp.generated.resources.customize_dock_analytics_hint
import rnfmusic.composeapp.generated.resources.customize_dock_mix_hint
import rnfmusic.composeapp.generated.resources.customize_dock_search_note
import rnfmusic.composeapp.generated.resources.customize_sidebar
import rnfmusic.composeapp.generated.resources.customize_sidebar_library_hint
import rnfmusic.composeapp.generated.resources.customize_sidebar_search_note
import rnfmusic.composeapp.generated.resources.home
import rnfmusic.composeapp.generated.resources.library
import rnfmusic.composeapp.generated.resources.mix
import rnfmusic.composeapp.generated.resources.rnfmix_title

/**
 * Choose which tabs the bottom dock shows and in what order. With [forSidebar] (Desktop) the same
 * saved list drives the side bar, so only the wording changes and Library becomes the "Your library" section.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DockCustomizeSheet(
    onDismiss: () -> Unit,
    forSidebar: Boolean = false,
    viewModel: DockCustomizeViewModel = koinViewModel(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val visible by viewModel.tabs.collectAsStateWithLifecycle()
    // Visible tabs first, in their order, then the hidden ones.
    val rows = visible + RnfDock.ALL.filter { it !in visible }
    val labels =
        mapOf(
            RnfDock.HOME to stringResource(Res.string.home),
            RnfDock.MIX to stringResource(Res.string.mix),
            RnfDock.RNFMIX to stringResource(Res.string.rnfmix_title),
            RnfDock.ANALYTICS to stringResource(Res.string.analytics),
            RnfDock.LIBRARY to stringResource(Res.string.library),
        )
    val hints =
        mapOf(
            RnfDock.MIX to stringResource(Res.string.customize_dock_mix_hint),
            RnfDock.ANALYTICS to stringResource(Res.string.customize_dock_analytics_hint),
        ) + if (forSidebar) mapOf(RnfDock.LIBRARY to stringResource(Res.string.customize_sidebar_library_hint)) else emptyMap()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF111114),
        contentColor = Color.White,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        ) {
            item {
                Text(
                    stringResource(if (forSidebar) Res.string.customize_sidebar else Res.string.customize_dock),
                    style = typo().titleLarge,
                )
                Text(
                    stringResource(if (forSidebar) Res.string.customize_sidebar_search_note else Res.string.customize_dock_search_note),
                    style = typo().bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
            }
            items(rows, key = { it }) { key ->
                val isOn = key in visible
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setVisible(key, !isOn) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(labels[key].orEmpty(), style = typo().bodyLarge)
                        hints[key]?.let {
                            Text(it, style = typo().bodySmall, color = Color.White.copy(alpha = 0.6f))
                        }
                    }
                    if (isOn) {
                        IconButton(onClick = { viewModel.move(key, -1) }, enabled = visible.indexOf(key) > 0) {
                            Text("▲", color = Color.White.copy(alpha = if (visible.indexOf(key) > 0) 1f else 0.3f))
                        }
                        IconButton(
                            onClick = { viewModel.move(key, 1) },
                            enabled = visible.indexOf(key) < visible.lastIndex,
                        ) {
                            Text(
                                "▼",
                                color = Color.White.copy(alpha = if (visible.indexOf(key) < visible.lastIndex) 1f else 0.3f),
                            )
                        }
                    }
                    Switch(checked = isOn, onCheckedChange = { viewModel.setVisible(key, it) })
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
