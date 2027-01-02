package com.rnfverse.rnfmusic.ui.screen.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.rnfverse.common.Config
import com.rnfverse.domain.data.entities.AlbumEntity
import com.rnfverse.domain.data.entities.ArtistEntity
import com.rnfverse.domain.data.entities.PlaylistEntity
import com.rnfverse.domain.data.entities.SongEntity
import com.rnfverse.domain.mediaservice.handler.PlaylistType
import com.rnfverse.domain.mediaservice.handler.QueueData
import com.rnfverse.domain.utils.toTrack
import com.rnfverse.rnfmusic.extension.ultraThinBarStyle
import com.rnfverse.rnfmusic.ui.component.AddToPlaylistModalBottomSheet
import com.rnfverse.rnfmusic.ui.component.ArtistFullWidthItems
import com.rnfverse.rnfmusic.ui.component.CenterLoadingBox
import com.rnfverse.rnfmusic.ui.component.EndOfPage
import com.rnfverse.rnfmusic.ui.component.PlaylistFullWidthItems
import com.rnfverse.rnfmusic.ui.component.RippleIconButton
import com.rnfverse.rnfmusic.ui.component.SongFullWidthItems
import com.rnfverse.rnfmusic.ui.component.selection.SelectedSongsBottomSheet
import com.rnfverse.rnfmusic.ui.component.selection.SongSelectionAction
import com.rnfverse.rnfmusic.ui.component.selection.SongSelectionTopAppBar
import com.rnfverse.rnfmusic.ui.component.selection.rememberSongSelectionState
import com.rnfverse.rnfmusic.ui.icon.ArrowBackIosNew
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.navigation.destination.list.AlbumDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.list.ArtistDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.list.PlaylistDestination
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.ui.icon.Delete
import rnfmusic.composeapp.generated.resources.remove_from_history
import rnfmusic.composeapp.generated.resources.removed_from_history
import com.rnfverse.rnfmusic.viewModel.RecentlySongsViewModel
import com.rnfverse.rnfmusic.viewModel.SharedViewModel
import com.rnfverse.rnfmusic.viewModel.SongSelectionViewModel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.error
import rnfmusic.composeapp.generated.resources.recently_added

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentlySongsScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    viewModel: RecentlySongsViewModel = koinViewModel(),
    sharedViewModel: SharedViewModel = koinInject(),
) {
    val hazeState = rememberHazeState()

    val selectionState = rememberSongSelectionState()
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    var showSelectionSheet by rememberSaveable { mutableStateOf(false) }
    var showSelectionAddToPlaylist by rememberSaveable { mutableStateOf(false) }
    var vaporizingIds by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var pendingHistoryDelete by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(pendingHistoryDelete) {
        val action = pendingHistoryDelete ?: return@LaunchedEffect
        val maxDelay = vaporizingIds.values.maxOrNull() ?: 0L
        kotlinx.coroutines.delay(maxDelay + 840L)
        action()
        vaporizingIds = emptyMap()
        pendingHistoryDelete = null
    }

    val recentlyItems = viewModel.recentlySongs.collectAsLazyPagingItems()
    val playingTrack by sharedViewModel.nowPlayingState.map { it?.songEntity }.collectAsState(initial = null)
    val isPlaying by sharedViewModel.controllerState.map { it.isPlaying }.collectAsState(initial = false)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState),
        ) {
            item {
                Spacer(
                    Modifier.size(
                        innerPadding.calculateTopPadding() + 64.dp,
                    ),
                )
            }

            items(
                count = recentlyItems.itemCount,
                key = { index ->
                    val item = recentlyItems[index]
                    when (item) {
                        is SongEntity -> "song_${item.videoId}_$index"
                        is AlbumEntity -> "album_${item.browseId}_$index"
                        is PlaylistEntity -> "playlist_${item.id}_$index"
                        is ArtistEntity -> "artist_${item.channelId}_$index"
                        else -> index.toString()
                    }
                },
            ) { index ->
                val item = recentlyItems[index]
                when (item) {
                    is SongEntity -> {
                        val recentlyAddedString = stringResource(Res.string.recently_added)
                        val delayMs = vaporizingIds[item.videoId]
                        com.rnfverse.rnfmusic.ui.component.VaporizeDeleteBox(
                            trigger = delayMs != null,
                            staggerDelayMs = delayMs ?: 0L,
                            onFinished = {},
                            modifier = Modifier.animateItem(),
                        ) {
                            SongFullWidthItems(
                                songEntity = item,
                                isPlaying = playingTrack?.videoId == item.videoId && isPlaying,
                                onClickListener = { videoId ->
                                    val firstQueue = item.toTrack()
                                    viewModel.setQueueData(
                                        QueueData.Data(
                                            listTracks = arrayListOf(firstQueue),
                                            firstPlayedTrack = firstQueue,
                                            playlistId = "RDAMVM$videoId",
                                            playlistName = recentlyAddedString,
                                            playlistType = PlaylistType.RADIO,
                                            continuation = null,
                                        ),
                                    )
                                    viewModel.loadMediaItem(
                                        firstQueue,
                                        Config.SONG_CLICK,
                                        0,
                                    )
                                },
                                onAddToQueue = {
                                    sharedViewModel.addListToQueue(
                                        arrayListOf(item.toTrack()),
                                    )
                                },
                                selectionMode = selectionState.isActive,
                                isSelected = selectionState.isSelected(item.videoId),
                                onLongClick = { selectionState.start(it) },
                                onSelectToggle = { selectionState.toggle(it) },
                                modifier = Modifier,
                            )
                        }
                    }

                    is AlbumEntity -> {
                        PlaylistFullWidthItems(
                            data = item,
                            onClickListener = {
                                navController.navigate(
                                    AlbumDestination(
                                        item.browseId,
                                    ),
                                )
                            },
                            modifier = Modifier.animateItem(),
                        )
                    }

                    is PlaylistEntity -> {
                        PlaylistFullWidthItems(
                            data = item,
                            onClickListener = {
                                navController.navigate(
                                    PlaylistDestination(
                                        item.id,
                                    ),
                                )
                            },
                            modifier = Modifier.animateItem(),
                        )
                    }

                    is ArtistEntity -> {
                        ArtistFullWidthItems(
                            data = item,
                            onClickListener = {
                                navController.navigate(
                                    ArtistDestination(
                                        item.channelId,
                                    ),
                                )
                            },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }

            // Loading state
            recentlyItems.apply {
                when {
                    loadState.refresh is LoadState.Loading || loadState.append is LoadState.Loading -> {
                        item {
                            CenterLoadingBox(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                            )
                        }
                    }

                    loadState.refresh is LoadState.Error || loadState.append is LoadState.Error -> {
                        item {
                            val error =
                                (loadState.refresh as? LoadState.Error)?.error?.message
                                    ?: (loadState.append as? LoadState.Error)?.error?.message
                                    ?: stringResource(Res.string.error)
                            LaunchedEffect(error) {
                                viewModel.makeToast(error)
                            }
                        }
                    }
                }
            }

            item {
                EndOfPage()
            }
        }

        // Top App Bar with haze effect
        TopAppBar(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .hazeBlur(HazeInput.Sources(hazeState), ultraThinBarStyle()),
            title = {
                Text(
                    text = stringResource(Res.string.recently_added),
                    style = typo().titleMedium,
                )
            },
            navigationIcon = {
                Box(Modifier.padding(horizontal = 5.dp)) {
                    RippleIconButton(
                        RnfIcons.ArrowBackIosNew,
                        Modifier.size(32.dp),
                        true,
                        tint = MaterialTheme.colorScheme.onSurface,
                    ) {
                        navController.navigateUp()
                    }
                }
            },
            actions = {},
            colors =
                TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
        )
        if (selectionState.isActive) {
            SongSelectionTopAppBar(
                state = selectionState,
                onSelectAll = {
                    selectionState.toggleSelectAll(
                        (0 until recentlyItems.itemCount).mapNotNull {
                            (recentlyItems.peek(it) as? SongEntity)?.videoId
                        },
                    )
                },
                onOpenActions = { showSelectionSheet = true },
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = Color.Black,
            )
        }
    }
    if (showSelectionSheet) {
        val selectedIds = selectionState.selected.toList()
        val removeLabel = stringResource(Res.string.remove_from_history)
        val removedMessage = stringResource(Res.string.removed_from_history)
        SelectedSongsBottomSheet(
            count = selectedIds.size,
            onDismiss = { showSelectionSheet = false },
            extraActions =
                listOf(
                    SongSelectionAction(
                        icon = RnfIcons.Delete,
                        label = removeLabel,
                        tint = Color(0xFFFF6B6B),
                        onClick = {
                            showSelectionSheet = false
                            vaporizingIds =
                                selectedIds
                                    .mapIndexed { idx, id -> id to (idx * 55L).coerceAtMost(440L) }
                                    .toMap()
                            pendingHistoryDelete = {
                                viewModel.deleteFromHistory(selectedIds) {
                                    recentlyItems.refresh()
                                    viewModel.makeToast(removedMessage)
                                }
                            }
                            selectionState.exit()
                        },
                    ),
                ),
            onPlayNext = {
                selectionViewModel.playNext(selectedIds)
                selectionState.exit()
            },
            onAddToQueue = {
                selectionViewModel.addToQueue(selectedIds)
                selectionState.exit()
            },
            onAddToPlaylist = { showSelectionAddToPlaylist = true },
            onDownload = {
                selectionViewModel.download(selectedIds)
                selectionState.exit()
            },
            onAddToFavorite = {
                selectionViewModel.addToFavorite(selectedIds)
                selectionState.exit()
            },
        )
    }
    if (showSelectionAddToPlaylist) {
        val selectedIds = selectionState.selected.toList()
        val localPlaylists by selectionViewModel.listLocalPlaylist.collectAsStateWithLifecycle()
        AddToPlaylistModalBottomSheet(
            isBottomSheetVisible = true,
            listLocalPlaylist = localPlaylists,
            listYouTubePlaylist = emptyList(),
            onDismiss = { showSelectionAddToPlaylist = false },
            onClick = { playlist ->
                selectionViewModel.addToPlaylist(playlist.id, selectedIds)
                selectionState.exit()
            },
            onYTPlaylistClick = {},
        )
    }
}