package com.rnfverse.rnfmusic.ui.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.rnfverse.domain.manager.DataStoreManager
import com.rnfverse.rnfmusic.ui.icon.FormatListBulleted
import com.rnfverse.rnfmusic.ui.icon.GridView
import com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.rnfverse.domain.data.entities.AlbumEntity
import com.rnfverse.domain.data.entities.LocalPlaylistEntity
import com.rnfverse.domain.data.entities.PlaylistEntity
import com.rnfverse.domain.data.entities.PodcastsEntity
import com.rnfverse.domain.data.model.searchResult.playlists.PlaylistsResult
import com.rnfverse.domain.data.type.ChartItem
import com.rnfverse.domain.data.type.MonthlyRecapItem
import com.rnfverse.domain.data.type.PlaylistType
import com.rnfverse.domain.utils.LocalResource
import com.rnfverse.logger.Logger
import com.rnfverse.rnfmusic.expect.ui.DesktopMiniPlayerClearance
import com.rnfverse.rnfmusic.expect.ui.VerticalScrollBar
import com.rnfverse.rnfmusic.extension.angledGradientBackground
import com.rnfverse.rnfmusic.extension.isScrollingUp
import com.rnfverse.rnfmusic.extension.titleMarquee
import com.rnfverse.rnfmusic.ui.icon.Add
import com.rnfverse.rnfmusic.ui.icon.SimpIcons
import com.rnfverse.rnfmusic.ui.navigation.destination.list.AlbumDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.list.PlaylistDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.list.PodcastDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.rnfverse.rnfmusic.ui.screen.library.LibraryDynamicPlaylistType
import com.rnfverse.rnfmusic.ui.theme.seed
import com.rnfverse.rnfmusic.ui.theme.typo
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.create
import kotlin.math.roundToInt

/**
 * Columns for every grid built on [GridLibraryPlaylist] — the Library tabs, Wrapped and Mix for you.
 *
 * The count is whichever brings the artwork closest to 150dp, so every cell on a page is the same
 * size and a wider window adds columns instead of stretching them. `Adaptive(minSize = 120.dp)`
 * treated 120 as a floor instead, which on a 1404dp window meant eleven columns of ~108dp artwork.
 *
 * Never fewer than three: the column count must follow the window, not the device's density, and a
 * 360–412dp phone would otherwise round down to two. Below 480dp this gives exactly the three columns
 * `Adaptive(120.dp)` did, so phones keep the grid they have.
 */
internal object LibraryGridCells : GridCells {
    // The artwork plus the 10dp start + 10dp end padding every item in these grids carries.
    private val TargetCellWidth = 150.dp + 20.dp

    override fun Density.calculateCrossAxisCellSizes(
        availableSize: Int,
        spacing: Int,
    ): List<Int> {
        val target = TargetCellWidth.roundToPx() + spacing
        val count = ((availableSize + spacing).toFloat() / target).roundToInt().coerceAtLeast(3)
        // The same split GridCells.Fixed makes: leftover pixels go one each to the first columns.
        val usable = availableSize - spacing * (count - 1)
        return List(count) { usable / count + if (it < usable % count) 1 else 0 }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal inline fun <reified T> GridLibraryPlaylist(
    navController: NavController,
    contentPadding: PaddingValues,
    data: LocalResource<List<T>>,
    emptyText: StringResource,
    // Hoisted so a caller can read the scroll position itself — Mix for you derives its
    // top-bar frost from `index == 0 && offset == 0`, which the coarse onScrolling below
    // cannot say.
    state: LazyGridState = rememberLazyGridState(),
    noinline onScrolling: (onTop: Boolean) -> Unit = { _ -> },
    // A full-width block above the tiles, as a real grid item spanning every column — the same
    // mechanism the create tile and the chart button below already use. A caller drawing it in a
    // Box over the grid instead has to reserve its height in contentPadding and translate it by
    // the scroll offset by hand, which is what left a screen-tall hole above the Wrapped tab.
    noinline header: (@Composable () -> Unit)? = null,
    noinline createNewPlaylist: (() -> Unit)? = null,
    noinline onReload: () -> Unit,
) {
    Logger.w("GridLibraryPlaylist", "Generic Type: ${T::class.simpleName}")
    val isScrollingUp by state.isScrollingUp()

    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex }
            .collect {
                if (it <= 1) {
                    onScrolling.invoke(true)
                } else {
                    onScrolling.invoke(isScrollingUp)
                }
            }
    }
    val pullToRefreshState = rememberPullToRefreshState()
    val dataStoreManager: DataStoreManager = koinInject()
    val gridScope = rememberCoroutineScope()
    val isGrid = RnfUiPrefs.libraryGridMode
    val toggleView: () -> Unit = {
        val next = !RnfUiPrefs.libraryGridMode
        RnfUiPrefs.libraryGridMode = next
        gridScope.launch {
            dataStoreManager.putString(RnfUiPrefs.LIBRARY_GRID_MODE_KEY, if (next) DataStoreManager.TRUE else DataStoreManager.FALSE)
        }
    }
    val openItem: (PlaylistType) -> Unit = { item ->
        when (item) {
            is ChartItem -> navController.navigate(PlaylistDestination(playlistId = item.ytPlaylistId, isYourYouTubePlaylist = false))
            is LocalPlaylistEntity -> navController.navigate(LocalPlaylistDestination(item.id))
            is PlaylistsResult -> navController.navigate(PlaylistDestination(item.browseId, isYourYouTubePlaylist = true))
            is AlbumEntity -> navController.navigate(AlbumDestination(item.browseId))
            is PlaylistEntity -> navController.navigate(PlaylistDestination(item.id))
            is PodcastsEntity -> navController.navigate(PodcastDestination(podcastId = item.podcastId))
            is MonthlyRecapItem ->
                navController.navigate(
                    LibraryDynamicPlaylistDestination(
                        type = LibraryDynamicPlaylistType.MonthlyRecap(year = item.year, month = item.month).toStringParams(),
                    ),
                )
        }
    }
    PlatformRefreshBox(
        modifier = Modifier.fillMaxSize(),
        state = pullToRefreshState,
        onRefresh = onReload,
        isRefreshing = data is LocalResource.Loading,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullToRefreshState,
                isRefreshing = data is LocalResource.Loading,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(
                            top = contentPadding.calculateTopPadding(),
                        ),
                containerColor = PullToRefreshDefaults.indicatorContainerColor,
                color = PullToRefreshDefaults.indicatorColor,
                maxDistance = PullToRefreshDefaults.PositionalThreshold,
            )
        },
    ) {
        Crossfade(targetState = data) { data ->
            val list = (data as? LocalResource.Success)?.data ?: emptyList()
            // A header counts as content: a tab whose list is empty but whose header is the
            // point of the tab must not fall through to the empty text and hide it.
            if ((data is LocalResource.Success && list.isNotEmpty()) || createNewPlaylist != null || header != null) {
                val listState = rememberLazyListState()
                if (!isGrid) {
                    LazyColumn(
                        contentPadding = contentPadding,
                        state = listState,
                    ) {
                        if (header != null) {
                            item { header() }
                        }
                        item {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End,
                            ) {
                                RippleIconButton(
                                    SimpIcons.GridView,
                                    Modifier.size(36.dp),
                                    false,
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    onClick = toggleView,
                                )
                            }
                        }
                        if (createNewPlaylist != null) {
                            item {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { createNewPlaylist() }
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .angledGradientBackground(colors = listOf(seed, Color.White.copy(alpha = 0.8f)), degrees = 45f),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(SimpIcons.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(stringResource(Res.string.create), style = typo().titleSmall, color = MaterialTheme.colorScheme.onBackground)
                                }
                            }
                        }
                        lazyItems(list) { item ->
                            if (item !is PlaylistType) return@lazyItems
                            val (itemTitle, itemSubtitle, itemThumb) =
                                when (item) {
                                    is ChartItem -> Triple(item.name, "", null)
                                    is LocalPlaylistEntity -> Triple(item.title, "${item.tracks?.size ?: 0} tracks", item.thumbnail)
                                    is PlaylistsResult -> Triple(item.title, item.author, item.thumbnails.lastOrNull()?.url)
                                    is AlbumEntity -> Triple(item.title, item.artistName?.joinToString(", ").orEmpty(), item.thumbnails)
                                    is PlaylistEntity -> Triple(item.title, item.author.orEmpty(), item.thumbnails)
                                    is PodcastsEntity -> Triple(item.title, item.authorName, item.thumbnail)
                                    is MonthlyRecapItem -> Triple(item.title, "${item.year}", null)
                                    else -> Triple("", "", null)
                                }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { openItem(item) }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsyncImage(
                                    model = itemThumb,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = itemTitle,
                                        style = typo().titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (itemSubtitle.isNotBlank()) {
                                        Text(
                                            text = itemSubtitle,
                                            style = typo().bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        item { EndOfPage() }
                    }
                    VerticalScrollBar(
                        scrollState = listState,
                        modifier = Modifier.padding(top = contentPadding.calculateTopPadding(), bottom = DesktopMiniPlayerClearance),
                    )
                } else {
                LazyVerticalGrid(
                    columns = LibraryGridCells,
                    contentPadding = contentPadding,
                    state = state,
                ) {
                    if (header != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            header()
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                        ) {
                            RippleIconButton(
                                SimpIcons.FormatListBulleted,
                                Modifier.size(36.dp),
                                false,
                                tint = MaterialTheme.colorScheme.onBackground,
                                onClick = toggleView,
                            )
                        }
                    }
                    if (createNewPlaylist != null) {
                        item {
                            Box(
                                modifier =
                                    Modifier.clickable {
                                        createNewPlaylist()
                                    },
                            ) {
                                Column(
                                    modifier =
                                        Modifier
                                            .padding(10.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .angledGradientBackground(
                                                colors =
                                                    listOf(
                                                        seed,
                                                        Color.White.copy(alpha = 0.8f),
                                                    ),
                                                degrees = 45f,
                                            ),
                                        Alignment.Center,
                                    ) {
                                        Icon(
                                            modifier = Modifier.size(84.dp),
                                            imageVector = SimpIcons.Add,
                                            tint = Color.White,
                                            contentDescription = null,
                                        )
                                    }
                                    Text(
                                        text = stringResource(Res.string.create),
                                        style = typo().titleSmall,
                                        // Sits on the page background, not on the tile, so it has
                                        // to follow the theme — hard-coded white vanished in light
                                        // theme while every other tile label stayed readable.
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .wrapContentHeight(align = Alignment.CenterVertically)
                                                .padding(top = 8.dp)
                                                .titleMarquee(
                                                    iterations = Int.MAX_VALUE,
                                                    animationMode = MarqueeAnimationMode.Immediately,
                                                ).focusable(),
                                    )
                                }
                            }
                        }
                    }
                    items(list) { item ->
                        if (item !is PlaylistType) {
                            return@items
                        }
                        HomeItemContentPlaylist(
                            onClick = {
                                when (item) {
                                    is ChartItem -> {
                                        navController.navigate(
                                            PlaylistDestination(
                                                playlistId = item.ytPlaylistId,
                                                isYourYouTubePlaylist = false,
                                            ),
                                        )
                                    }

                                    is LocalPlaylistEntity -> {
                                        navController.navigate(
                                            LocalPlaylistDestination(
                                                item.id,
                                            ),
                                        )
                                    }

                                    is PlaylistsResult -> {
                                        navController.navigate(
                                            PlaylistDestination(
                                                item.browseId,
                                                isYourYouTubePlaylist = true,
                                            ),
                                        )
                                    }

                                    is AlbumEntity -> {
                                        navController.navigate(
                                            AlbumDestination(
                                                item.browseId,
                                            ),
                                        )
                                    }

                                    is PlaylistEntity -> {
                                        navController.navigate(
                                            PlaylistDestination(
                                                item.id,
                                            ),
                                        )
                                    }

                                    is PodcastsEntity -> {
                                        navController.navigate(
                                            PodcastDestination(
                                                podcastId = item.podcastId,
                                            ),
                                        )
                                    }

                                    // The recap is not a stored playlist — it is a query over
                                    // `playback_event` — so it opens the dynamic playlist screen,
                                    // which rebuilds it from the year and month carried here.
                                    is MonthlyRecapItem -> {
                                        navController.navigate(
                                            LibraryDynamicPlaylistDestination(
                                                type =
                                                    LibraryDynamicPlaylistType
                                                        .MonthlyRecap(
                                                            year = item.year,
                                                            month = item.month,
                                                        ).toStringParams(),
                                            ),
                                        )
                                    }
                                }
                            },
                            data = item,
                            thumbSize = 132.dp,
                            // The cell decides the width now, so the artwork follows it instead of
                            // being pinned to thumbSize and cropped by a narrower cell.
                            fillMaxWidth = true,
                        )
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EndOfPage()
                    }
                }
                VerticalScrollBar(
                    scrollState = state,
                    modifier = Modifier.padding(top = contentPadding.calculateTopPadding(), bottom = DesktopMiniPlayerClearance),
                )
                }
            } else if (data is LocalResource.Loading) {
                CenterLoadingBox(
                    Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(emptyText),
                        style = typo().bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}