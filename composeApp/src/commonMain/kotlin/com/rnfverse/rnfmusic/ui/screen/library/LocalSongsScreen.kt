package com.rnfverse.rnfmusic.ui.screen.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.unit.Dp
import com.rnfverse.rnfmusic.ui.icon.GridView
import com.rnfverse.rnfmusic.ui.icon.FormatListBulleted
import androidx.compose.foundation.lazy.LazyListScope
import rnfmusic.composeapp.generated.resources.local_songs_header
import rnfmusic.composeapp.generated.resources.local_songs_search
import com.rnfverse.rnfmusic.ui.icon.Search
import com.rnfverse.rnfmusic.ui.icon.Close
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.platform.LocalDensity
import com.rnfverse.rnfmusic.ui.component.RippleIconButton
import com.rnfverse.rnfmusic.extension.ultraThinBarStyle
import com.rnfverse.rnfmusic.ui.icon.Add
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import rnfmusic.composeapp.generated.resources.local_songs_menu_queue
import rnfmusic.composeapp.generated.resources.local_songs_menu_play
import rnfmusic.composeapp.generated.resources.local_songs_menu_delete
import rnfmusic.composeapp.generated.resources.local_songs_added_queue
import com.rnfverse.rnfmusic.ui.icon.MoreVert
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.rnfverse.rnfmusic.expect.ui.localSongsPicker
import com.rnfverse.rnfmusic.extension.formatDuration
import com.rnfverse.rnfmusic.ui.icon.ArrowBackIosNew
import com.rnfverse.rnfmusic.ui.icon.Delete
import com.rnfverse.rnfmusic.ui.icon.PlayArrow
import com.rnfverse.rnfmusic.ui.icon.Shuffle
import com.rnfverse.rnfmusic.ui.icon.SimpIcons
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.LocalSongsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.local_songs_add
import rnfmusic.composeapp.generated.resources.local_songs_empty
import rnfmusic.composeapp.generated.resources.local_songs_play_all
import rnfmusic.composeapp.generated.resources.local_songs_shuffle
import rnfmusic.composeapp.generated.resources.local_songs_subtitle
import rnfmusic.composeapp.generated.resources.local_songs_title

/** The entry shown in the Library: songs stored on the phone. */
@Composable
fun LocalSongsCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f))
            .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Text(stringResource(Res.string.local_songs_title), style = typo().titleMedium, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
        Text(stringResource(Res.string.local_songs_subtitle), style = typo().bodySmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
    }
}

/**
 * Songs from your phone: add audio files, play them as a list, remove them. Built like the other Library pages
 * (Favourites, Downloaded, Most played): a transparent top bar that blurs the list behind it, the title and a back
 * arrow, and the list scrolling underneath on the app's normal background.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalSongsScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    viewModel: LocalSongsViewModel = koinViewModel(),
) {
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val adding by viewModel.isAdding.collectAsStateWithLifecycle()
    val picker = localSongsPicker { viewModel.addUris(it) }
    val queuedMessage = stringResource(Res.string.local_songs_added_queue)
    val hazeState = rememberHazeState()
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val grid by viewModel.gridMode.collectAsStateWithLifecycle()
    val shown = remember(songs, query) { if (query.isBlank()) songs else songs.filter { it.title.contains(query, true) || it.artist.contains(query, true) } }
    val topBarSpace = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() } + 64.dp

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = localSongColumns(maxWidth)
        LazyColumn(
            modifier = Modifier.hazeSource(hazeState),
            contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 24.dp),
        ) {
            item { Spacer(Modifier.height(topBarSpace)) }
            localSongsItems(songs, viewModel, searching, { searching = it }, query, { query = it }, queuedMessage, grid, { viewModel.setGridMode(it) }, columns)
        }
        TopAppBar(
            title = { Text(stringResource(Res.string.local_songs_title), style = typo().titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                Box(Modifier.padding(horizontal = 5.dp)) {
                    RippleIconButton(
                        SimpIcons.ArrowBackIosNew,
                        Modifier.size(32.dp),
                        true,
                        tint = MaterialTheme.colorScheme.onBackground,
                    ) { navController.navigateUp() }
                }
            },
            actions = {
                if (adding) {
                    CircularProgressIndicator(Modifier.padding(end = 12.dp).size(24.dp), strokeWidth = 2.dp)
                } else {
                    RippleIconButton(
                        SimpIcons.Add,
                        Modifier.padding(end = 4.dp).size(32.dp),
                        true,
                        tint = MaterialTheme.colorScheme.onBackground,
                    ) { picker.launch() }
                }
            },
            modifier = Modifier.hazeBlur(HazeInput.Sources(hazeState), ultraThinBarStyle()),
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
    }
}

/**
 * The local songs list: a "Local Songs" header with a small round play button, shuffle, search and a list/grid
 * switch, then the songs, as rows or, in grid mode, as covers [columns] to a line. Shared by the Local songs page
 * and the Library's "Your Local Songs" tab, which shows it inline like the other tabs. Adding songs is the + in the
 * bar above, not a button in the list.
 */
fun LazyListScope.localSongsItems(
    songs: List<LocalSongsViewModel.Item>,
    viewModel: LocalSongsViewModel,
    searching: Boolean,
    onSearching: (Boolean) -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    queuedMessage: String,
    grid: Boolean,
    onGrid: (Boolean) -> Unit,
    columns: Int,
) {
    val shown = if (query.isBlank()) songs else songs.filter { it.title.contains(query, true) || it.artist.contains(query, true) }
    if (songs.isEmpty()) {
        item {
            Text(
                stringResource(Res.string.local_songs_empty),
                style = typo().bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp),
            )
        }
    } else {
        item {
            // "Local Songs" with, on the right, a small round play button, shuffle, search and the list/grid switch.
            Row(
                Modifier.fillMaxWidth().padding(start = 22.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (searching) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { onQuery(it) },
                        singleLine = true,
                        placeholder = { Text(stringResource(Res.string.local_songs_search)) },
                        trailingIcon = {
                            RippleIconButton(SimpIcons.Close, Modifier.size(28.dp), true, tint = MaterialTheme.colorScheme.onBackground) {
                                onQuery("")
                                onSearching(false)
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    val tint = MaterialTheme.colorScheme.onBackground
                    Text(
                        stringResource(Res.string.local_songs_header),
                        style = typo().titleMedium,
                        color = tint.copy(alpha = 0.75f),
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(tint)
                            .clickable { viewModel.play(0) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(SimpIcons.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.background, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(2.dp))
                    // Plain 24dp icons in 36dp buttons.
                    RippleIconButton(SimpIcons.Shuffle, Modifier.size(36.dp), false, tint = tint) { viewModel.play(0, shuffle = true) }
                    RippleIconButton(SimpIcons.Search, Modifier.size(36.dp), false, tint = tint) { onSearching(true) }
                    RippleIconButton(
                        if (grid) SimpIcons.FormatListBulleted else SimpIcons.GridView,
                        Modifier.size(36.dp),
                        false,
                        tint = tint,
                    ) { onGrid(!grid) }
                }
            }
        }
        if (grid) {
            itemsIndexed(shown.chunked(columns), key = { _, line -> line.first().id }) { _, line ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    line.forEach { song ->
                        // Playing from a filtered list still plays the full list, starting at this song.
                        LocalSongGridCell(song, songs.indexOf(song).coerceAtLeast(0), viewModel, queuedMessage, Modifier.weight(1f))
                    }
                    repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        } else {
            itemsIndexed(shown, key = { _, s -> s.id }) { _, song ->
                // Playing from a filtered list still plays the full list, starting at this song.
                val index = songs.indexOf(song).coerceAtLeast(0)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.play(index) }
                        .padding(start = 22.dp, end = 18.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LocalSongCover(song, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(song.title, style = typo().titleSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            song.artist + if (song.durationMs > 0) "  \u2022  " + formatDuration(song.durationMs) else "",
                            style = typo().bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    var menuOpen by remember { mutableStateOf(false) }
                    Box {
                        RippleIconButton(SimpIcons.MoreVert, Modifier.size(32.dp), true, tint = MaterialTheme.colorScheme.onBackground) { menuOpen = true }
                        LocalSongMenu(menuOpen, { menuOpen = false }, song, index, viewModel, queuedMessage)
                    }
                }
            }
        }
        item { com.rnfverse.rnfmusic.ui.component.EndOfPage() }
    }
}

/** How many covers fit across in grid mode: about 130dp each, at least 3 and at most 8. */
private fun localSongColumns(width: Dp): Int = (width.value / 130f).toInt().coerceIn(3, 8)

@Composable
private fun LocalSongCover(
    song: LocalSongsViewModel.Item,
    modifier: Modifier,
) {
    Box(modifier.background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))) {
        AsyncImage(
            model = song.artwork,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** A cover with the title and artist under it, for grid mode. Tap plays, long press or the dots open the menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LocalSongGridCell(
    song: LocalSongsViewModel.Item,
    index: Int,
    viewModel: LocalSongsViewModel,
    queuedMessage: String,
    modifier: Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Column(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(onClick = { viewModel.play(index) }, onLongClick = { menuOpen = true }),
    ) {
        LocalSongCover(song, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(top = 6.dp)) {
                Text(song.title, style = typo().titleSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    song.artist,
                    style = typo().bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                RippleIconButton(SimpIcons.MoreVert, Modifier.size(28.dp), true, tint = MaterialTheme.colorScheme.onBackground) { menuOpen = true }
                LocalSongMenu(menuOpen, { menuOpen = false }, song, index, viewModel, queuedMessage)
            }
        }
    }
}

/** Play, add to the queue, or remove a local song: the menu behind a row's dots and a grid cell's long press. */
@Composable
private fun LocalSongMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    song: LocalSongsViewModel.Item,
    index: Int,
    viewModel: LocalSongsViewModel,
    queuedMessage: String,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.local_songs_menu_play)) },
            onClick = {
                onDismiss()
                viewModel.play(index)
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.local_songs_menu_queue)) },
            onClick = {
                onDismiss()
                viewModel.addToQueue(index)
                viewModel.makeToast(queuedMessage)
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.local_songs_menu_delete), color = Color(0xFFFF6B6B)) },
            leadingIcon = { Icon(SimpIcons.Delete, contentDescription = null, tint = Color(0xFFFF6B6B)) },
            onClick = {
                onDismiss()
                viewModel.remove(song.id)
            },
        )
    }
}

/** "Your Local Songs" shown inside the Library like its other tabs (Wrapped, playlists, podcasts), not as a separate page. */
@Composable
fun LocalSongsInline(
    innerPadding: PaddingValues,
    viewModel: LocalSongsViewModel = koinViewModel(),
) {
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val grid by viewModel.gridMode.collectAsStateWithLifecycle()
    val queuedMessage = stringResource(Res.string.local_songs_added_queue)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = localSongColumns(maxWidth)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = innerPadding.calculateTopPadding(), bottom = innerPadding.calculateBottomPadding() + 24.dp),
        ) {
            localSongsItems(songs, viewModel, searching, { searching = it }, query, { query = it }, queuedMessage, grid, { viewModel.setGridMode(it) }, columns)
        }
    }
}

@Composable
private fun RoundButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f))
            .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}
