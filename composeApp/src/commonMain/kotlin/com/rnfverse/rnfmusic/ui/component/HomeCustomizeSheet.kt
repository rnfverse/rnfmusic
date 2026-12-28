package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.HomeCustomizeViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.customize_home
import rnfmusic.composeapp.generated.resources.customize_home_charts
import rnfmusic.composeapp.generated.resources.customize_home_moods
import rnfmusic.composeapp.generated.resources.customize_home_new_releases
import rnfmusic.composeapp.generated.resources.customize_home_sections
import rnfmusic.composeapp.generated.resources.customize_home_shelves
import rnfmusic.composeapp.generated.resources.customize_home_shelves_hint
import rnfmusic.composeapp.generated.resources.customize_home_style
import rnfmusic.composeapp.generated.resources.home_style_classic
import rnfmusic.composeapp.generated.resources.home_style_retro
import rnfmusic.composeapp.generated.resources.home_style_rnf

/** Switches for what appears on the Home screen. Changes apply the next time Home is shown. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeCustomizeSheet(
    onDismiss: () -> Unit,
    viewModel: HomeCustomizeViewModel = koinViewModel(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hidden by viewModel.hidden.collectAsStateWithLifecycle()
    val shown by viewModel.shown.collectAsStateWithLifecycle()
    val auto by viewModel.autoShown.collectAsStateWithLifecycle()
    val shelves by viewModel.shelfTitles.collectAsStateWithLifecycle()
    val homeStyle by viewModel.homeStyle.collectAsStateWithLifecycle()
    val fixed =
        listOf(
            HomeCustomizeViewModel.KEY_NEW_RELEASES to stringResource(Res.string.customize_home_new_releases),
        )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF111114),
        contentColor = Color.White,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        ) {
            item {
                Text(stringResource(Res.string.customize_home), style = typo().titleLarge)
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(Res.string.customize_home_style),
                    style = typo().titleSmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
                listOf(
                    HomeCustomizeViewModel.STYLE_RNF to stringResource(Res.string.home_style_rnf),
                    HomeCustomizeViewModel.STYLE_CLASSIC to stringResource(Res.string.home_style_classic),
                    HomeCustomizeViewModel.STYLE_RETRO to stringResource(Res.string.home_style_retro),
                ).forEach { (style, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setHomeStyle(style) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = homeStyle == style, onClick = { viewModel.setHomeStyle(style) })
                        Text(label, style = typo().bodyMedium)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(Res.string.customize_home_sections),
                    style = typo().titleSmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
            items(fixed, key = { it.first }) { (key, label) ->
                val locked = HomeCustomizeViewModel.isMandatory(key)
                SectionSwitch(
                    label = label,
                    visible = HomeCustomizeViewModel.isVisible(key, hidden, shown, auto),
                    locked = locked,
                ) { viewModel.setVisible(key, it) }
            }
            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(Res.string.customize_home_shelves),
                    style = typo().titleSmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
                if (shelves.isEmpty()) {
                    Text(
                        stringResource(Res.string.customize_home_shelves_hint),
                        style = typo().bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            items(shelves, key = { "shelf:$it" }) { title ->
                val locked = HomeCustomizeViewModel.isMandatory(title)
                SectionSwitch(
                    label = title,
                    visible = HomeCustomizeViewModel.isVisible(title, hidden, shown, auto),
                    locked = locked,
                ) { viewModel.setVisible(title, it) }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SectionSwitch(
    label: String,
    visible: Boolean,
    locked: Boolean = false,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = !locked) { onChange(!visible) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = typo().bodyMedium,
            color = if (locked) Color.White.copy(alpha = 0.85f) else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (locked) {
            Text(
                "Fixed",
                style = typo().bodySmall,
                color = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.padding(end = 10.dp),
            )
        }
        Switch(
            checked = if (locked) true else visible,
            enabled = !locked,
            onCheckedChange = { if (!locked) onChange(it) },
        )
    }
}
