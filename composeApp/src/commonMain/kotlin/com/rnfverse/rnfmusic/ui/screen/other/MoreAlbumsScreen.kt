package com.rnfverse.rnfmusic.ui.screen.other

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.rnfverse.logger.Logger
import com.rnfverse.rnfmusic.expect.ui.DesktopMiniPlayerClearance
import com.rnfverse.rnfmusic.expect.ui.VerticalScrollBar
import com.rnfverse.rnfmusic.extension.titleMarquee
import com.rnfverse.rnfmusic.extension.ultraThinBarStyle
import com.rnfverse.rnfmusic.ui.component.CenterLoadingBox
import com.rnfverse.rnfmusic.ui.component.EndOfPage
import com.rnfverse.rnfmusic.ui.component.HomeItemContentPlaylist
import com.rnfverse.rnfmusic.ui.component.RippleIconButton
import com.rnfverse.rnfmusic.ui.icon.ArrowBackIosNew
import com.rnfverse.rnfmusic.ui.icon.PlayArrow
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.navigation.destination.list.AlbumDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.list.MoreAlbumsDestination
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.MoreAlbumsUIState
import com.rnfverse.rnfmusic.viewModel.MoreAlbumsViewModel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreAlbumsScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    id: String? = null,
    type: String? = null,
    viewModel: MoreAlbumsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isPreparingPlay by viewModel.isPreparingPlay.collectAsStateWithLifecycle()
    val hazeState = rememberHazeState()

    LaunchedEffect(id, type) {
        Logger.w("MoreAlbumsScreen", "id: $id, type: $type")
        if (id != null) {
            if (type != null) {
                when (type) {
                    MoreAlbumsDestination.ALBUM_TYPE -> {
                        viewModel.getAlbumMore(id)
                    }

                    MoreAlbumsDestination.SINGLE_TYPE -> {
                        viewModel.getSingleMore(id)
                    }
                }
            }
        }
    }

    Crossfade(targetState = uiState) { state ->
        when (state) {
            is MoreAlbumsUIState.Success -> {
                val data = state.albumItems
                val gridState = rememberLazyGridState()
                LazyVerticalGrid(
                    state = gridState,
                    // As many columns as fit, not a fixed two: HomeItemContentPlaylist is a fixed
                    // 180dp wide, so two columns on a wide window left each tile alone in a huge cell.
                    // 170dp rather than 180 keeps two columns on a 360dp phone (2 × 170 + the 10dp
                    // gap fits), where the cells come out exactly as wide as Fixed(2) made them.
                    columns = GridCells.Adaptive(minSize = 170.dp),
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        Spacer(
                            Modifier
                                .size(
                                    innerPadding.calculateTopPadding() + 64.dp,
                                ),
                        )
                    }
                    items(data) { album ->
                        val data = album
                        HomeItemContentPlaylist(
                            data = data,
                            onClick = {
                                navController.navigate(
                                    AlbumDestination(
                                        browseId = album.browseId,
                                    ),
                                )
                            },
                        )
                    }
                    item(
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        EndOfPage()
                    }
                }
                VerticalScrollBar(
                    scrollState = gridState,
                    modifier = Modifier.padding(top = innerPadding.calculateTopPadding() + 64.dp, bottom = DesktopMiniPlayerClearance),
                )
                TopAppBar(
                    modifier =
                        if (com.rnfverse.rnfmusic.ui.theme.LocalLiquidGlassEnabled.current) {
                            Modifier.hazeBlur(HazeInput.Sources(hazeState), ultraThinBarStyle())
                        } else {
                            Modifier.background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                        },
                    title = {
                        Text(
                            text = state.title,
                            style = typo().titleMedium,
                            maxLines = 1,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(
                                        align = Alignment.CenterVertically,
                                    ).titleMarquee(
                                        iterations = Int.MAX_VALUE,
                                        animationMode = MarqueeAnimationMode.Immediately,
                                    ).focusable(),
                        )
                    },
                    navigationIcon = {
                        Box(Modifier.padding(horizontal = 5.dp)) {
                            RippleIconButton(
                                RnfIcons.ArrowBackIosNew,
                                Modifier
                                    .size(32.dp),
                                true,
                                tint = MaterialTheme.colorScheme.onSurface,
                            ) {
                                navController.navigateUp()
                            }
                        }
                    },
                    actions = {
                        Box(Modifier.padding(horizontal = 5.dp)) {
                            if (isPreparingPlay) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp).padding(2.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                RippleIconButton(
                                    RnfIcons.PlayArrow,
                                    Modifier.size(40.dp),
                                    true,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                ) {
                                    viewModel.playDiscography(id)
                                }
                            }
                        }
                    },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            Color.Transparent,
                            Color.Unspecified,
                            Color.Unspecified,
                            Color.Unspecified,
                            Color.Unspecified,
                        ),
                )
            }

            is MoreAlbumsUIState.Error -> {
                viewModel.makeToast(state.message)
            }

            MoreAlbumsUIState.Loading -> {
                CenterLoadingBox(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(15.dp),
                )
            }
        }
    }
}