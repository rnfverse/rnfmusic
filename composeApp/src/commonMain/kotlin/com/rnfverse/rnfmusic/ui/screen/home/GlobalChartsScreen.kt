package com.rnfverse.rnfmusic.ui.screen.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.rnfverse.common.Config
import com.rnfverse.domain.data.model.analytics.GlobalArtistStat
import com.rnfverse.domain.data.model.analytics.GlobalChartPeriod
import com.rnfverse.domain.data.model.analytics.GlobalChartSort
import com.rnfverse.domain.data.model.analytics.GlobalSongStat
import com.rnfverse.domain.data.model.analytics.GlobalStatsSnapshot
import com.rnfverse.domain.data.model.browse.album.Track
import com.rnfverse.domain.data.model.searchResult.songs.Artist
import com.rnfverse.domain.data.model.searchResult.songs.Thumbnail
import com.rnfverse.domain.extension.now
import com.rnfverse.domain.mediaservice.handler.PlaylistType
import com.rnfverse.domain.mediaservice.handler.QueueData
import com.rnfverse.domain.repository.AnalyticsRepository
import com.rnfverse.rnfmusic.Platform
import com.rnfverse.rnfmusic.analytics.GlobalStatsBridge
import com.rnfverse.rnfmusic.expect.saveImageToDevice
import com.rnfverse.rnfmusic.expect.shareImage
import com.rnfverse.rnfmusic.expect.ui.toPngByteArray
import com.rnfverse.rnfmusic.getPlatform
import com.rnfverse.rnfmusic.ui.component.RippleIconButton
import com.rnfverse.rnfmusic.ui.component.capture.capturable
import com.rnfverse.rnfmusic.ui.component.capture.rememberCaptureController
import com.rnfverse.rnfmusic.ui.icon.ArrowBackIosNew
import com.rnfverse.rnfmusic.ui.icon.PlayArrow
import com.rnfverse.rnfmusic.ui.icon.Refresh
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.icon.Share
import com.rnfverse.rnfmusic.ui.icon.Shuffle
import com.rnfverse.rnfmusic.ui.navigation.destination.list.ArtistDestination
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.SharedViewModel
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import multiplatform.network.cmptoast.ToastGravity
import multiplatform.network.cmptoast.showToast
import org.koin.compose.koinInject
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Community-wide anonymous Global Stats & Top 100 Charts:
 * 1. All Time / This Month / Rising Week
 * 2. Play All / Shuffle Top 100
 * 3. Total Time / Most Played / Most Loved sort chips
 * 4. Community comparison ("Your listening vs community average")
 * 5. Populates `GlobalRankCache` so Now Playing shows `#N on RnfMusic Global`
 * 6. Live listener counter (ephemeral heartbeat)
 * 7. Shareable Top 5 Global poster card
 * 8. 24-hour Global Peak Hours chart
 * 9. Global / Region filter chip
 * 10. Rising Stars weekly momentum view
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalChartsScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    sharedViewModel: SharedViewModel = koinInject(),
    analyticsRepository: AnalyticsRepository = koinInject(),
) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) } // 0 = Top 100 Songs, 1 = Top Artists
    var period by remember { mutableStateOf(GlobalChartPeriod.ALL_TIME) }
    var sort by remember { mutableStateOf(GlobalChartSort.TOTAL_TIME) }
    var regionOnly by remember { mutableStateOf(false) }
    var showSharePoster by remember { mutableStateOf(false) }

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var snapshot by remember { mutableStateOf(GlobalStatsSnapshot()) }
    var myMinutesThisYear by remember { mutableStateOf(0L) }

    val myRegion = remember { GlobalStatsBridge.regionCode?.uppercase()?.takeIf { it.length == 2 } }

    fun load() {
        scope.launch {
            loading = true
            error = null
            GlobalStatsBridge
                .fetchTopStats(
                    period = period,
                    sort = sort,
                    countryFilter = if (regionOnly) myRegion else null,
                    songLimit = 100,
                    artistLimit = 50,
                ).onSuccess { snapshot = it }
                .onFailure { error = it.message ?: "Could not load global charts." }
            loading = false
        }
    }

    LaunchedEffect(period, sort, regionOnly) { load() }

    LaunchedEffect(Unit) {
        runCatching {
            val year = now().date.year
            val stats =
                analyticsRepository.getPeriodStats(
                    LocalDate(year, 1, 1).atTime(0, 0),
                    LocalDate(year, 12, 31).atTime(23, 59, 59),
                )
            myMinutesThisYear = stats.listenedSeconds / 60L
        }
    }

    fun playList(
        songs: List<GlobalSongStat>,
        shuffle: Boolean,
    ) {
        if (songs.isEmpty()) return
        val tracks = songs.map { it.toTrack() }
        val ordered = if (shuffle) tracks.shuffled() else tracks
        val first = ordered.first()
        sharedViewModel.setQueueData(
            QueueData.Data(
                listTracks = ArrayList(ordered),
                firstPlayedTrack = first,
                playlistId = "RDAMVM${first.videoId}",
                playlistName = "Global Top 100",
                playlistType = PlaylistType.RADIO,
                continuation = null,
            ),
        )
        sharedViewModel.loadMediaItem(first, Config.SONG_CLICK, 0)
    }

    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to primary.copy(alpha = 0.24f),
                        0.32f to MaterialTheme.colorScheme.background,
                        1f to MaterialTheme.colorScheme.background,
                    ),
                ),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    top = innerPadding.calculateTopPadding() + 68.dp,
                    bottom = innerPadding.calculateBottomPadding() + 140.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "totals") {
                TotalsHeroCard(
                    snapshot = snapshot,
                    myMinutesThisYear = myMinutesThisYear,
                    onSharePoster = { showSharePoster = true },
                )
            }

            if (snapshot.totals.playsByHour.any { it > 0L }) {
                item(key = "peak_hours") {
                    GlobalPeakHoursCard(snapshot.totals.playsByHour)
                }
            }

            item(key = "period_chips") {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlobalChartPeriod.entries.forEach { p ->
                        FilterChip(
                            selected = period == p,
                            onClick = { period = p },
                            label = { Text(p.label) },
                        )
                    }
                    if (myRegion != null) {
                        FilterChip(
                            selected = regionOnly,
                            onClick = { regionOnly = !regionOnly },
                            label = { Text(if (regionOnly) "$myRegion Only" else "Global") },
                        )
                    }
                }
            }

            item(key = "sort_and_tabs") {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        label = { Text("Top 100 Songs") },
                    )
                    FilterChip(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        label = { Text("Top Artists") },
                    )
                    GlobalChartSort.entries.forEach { s ->
                        FilterChip(
                            selected = sort == s,
                            onClick = { sort = s },
                            label = { Text(s.label) },
                        )
                    }
                }
            }

            if (tab == 0 && snapshot.topSongs.isNotEmpty() && !loading) {
                item(key = "actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { playList(snapshot.topSongs, shuffle = false) },
                            modifier = Modifier.weight(1f).height(44.dp),
                        ) {
                            Icon(RnfIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play All")
                        }
                        FilledTonalButton(
                            onClick = { playList(snapshot.topSongs, shuffle = true) },
                            modifier = Modifier.weight(1f).height(44.dp),
                        ) {
                            Icon(RnfIcons.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle")
                        }
                    }
                }
            }

            if (loading) {
                item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (error != null) {
                item(key = "error") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = error.orEmpty(),
                            style = typo().bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else if (tab == 0) {
                if (snapshot.topSongs.isEmpty()) {
                    item(key = "empty_songs") {
                        Text(
                            text = "No song plays recorded for this filter yet. Play music while signed in to build the chart.",
                            style = typo().bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                } else {
                    itemsIndexed(snapshot.topSongs, key = { _, it -> "s_${it.videoId}" }) { index, song ->
                        GlobalSongRow(
                            rank = index + 1,
                            song = song,
                            sort = sort,
                            isRising = period == GlobalChartPeriod.RISING_WEEK && index < 5,
                            onClick = { playList(listOf(song) + snapshot.topSongs.drop(index + 1).take(25), shuffle = false) },
                        )
                    }
                }
            } else {
                if (snapshot.topArtists.isEmpty()) {
                    item(key = "empty_artists") {
                        Text(
                            text = "No artist stats recorded for this filter yet.",
                            style = typo().bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                } else {
                    itemsIndexed(snapshot.topArtists, key = { _, it -> "a_${it.artistId}" }) { index, artist ->
                        GlobalArtistRow(
                            rank = index + 1,
                            artist = artist,
                            sort = sort,
                            onClick = { navController.navigate(ArtistDestination(artist.artistId)) },
                        )
                    }
                }
            }
        }

        TopAppBar(
            title = { Text("Global Charts", style = typo().titleLarge) },
            navigationIcon = {
                Box(Modifier.padding(horizontal = 4.dp)) {
                    RippleIconButton(
                        imageVector = RnfIcons.ArrowBackIosNew,
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = { navController.navigateUp() },
                    )
                }
            },
            actions = {
                if (snapshot.topSongs.isNotEmpty()) {
                    RippleIconButton(
                        imageVector = RnfIcons.Share,
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = { showSharePoster = true },
                    )
                }
                RippleIconButton(
                    imageVector = RnfIcons.Refresh,
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = { load() },
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
    }

    if (showSharePoster && snapshot.topSongs.isNotEmpty()) {
        GlobalPosterDialog(
            snapshot = snapshot,
            periodLabel = if (regionOnly && myRegion != null) "${period.label} · $myRegion" else period.label,
            onDismiss = { showSharePoster = false },
        )
    }
}

@Composable
private fun TotalsHeroCard(
    snapshot: GlobalStatsSnapshot,
    myMinutesThisYear: Long,
    onSharePoster: () -> Unit,
) {
    val totalMinutes = (snapshot.totals.totalListeningMs / 60_000L).coerceAtLeast(1L)
    val mySharePct = ((myMinutesThisYear.toFloat() / totalMinutes.toFloat()) * 100f).coerceIn(0f, 100f)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("COMMUNITY LISTENING", style = typo().labelSmall, color = MaterialTheme.colorScheme.primary)
                if (snapshot.totals.activeListenersNow > 0) {
                    Row(
                        modifier =
                            Modifier
                                .background(Color(0xFF10B981).copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF10B981)))
                        Text(
                            text = "${snapshot.totals.activeListenersNow} listening now",
                            style = typo().labelSmall,
                            color = Color(0xFF6EE7B7),
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(formatDurationCompact(snapshot.totals.totalListeningMs), style = typo().titleLarge, fontWeight = FontWeight.Bold)
                    Text("Total time streamed", style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(snapshot.totals.totalPlays.toString(), style = typo().titleLarge, fontWeight = FontWeight.Bold)
                    Text("Total plays", style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (myMinutesThisYear > 0L && snapshot.totals.totalListeningMs > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Your ${myMinutesThisYear}m is ${(mySharePct * 10f).roundToInt() / 10f}% of total community time",
                        style = typo().bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (snapshot.topSongs.isNotEmpty()) {
                        Text(
                            text = "Share Top 5",
                            style = typo().labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable(onClick = onSharePoster).padding(start = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalPeakHoursCard(playsByHour: List<Long>) {
    val maxCount = (playsByHour.maxOrNull() ?: 1L).coerceAtLeast(1L)
    val peakHour = playsByHour.indices.maxByOrNull { playsByHour[it] } ?: 0
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("COMMUNITY PEAK HOURS", style = typo().labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("Peak: ${formatHour(peakHour)}", style = typo().labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                playsByHour.forEachIndexed { idx, count ->
                    val frac = (count.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f)
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .height((42f * frac).dp)
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                .background(
                                    if (idx == peakHour) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                ),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("12 AM", style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("6 AM", style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("12 PM", style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("6 PM", style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("11 PM", style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun GlobalSongRow(
    rank: Int,
    song: GlobalSongStat,
    sort: GlobalChartSort,
    isRising: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = rank.toString(),
            style = typo().titleSmall,
            color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(32.dp),
        )
        AsyncImage(
            model = song.thumbnail,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(song.title, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (isRising) {
                    Text(
                        text = "RISING",
                        style = typo().labelSmall,
                        color = Color(0xFFFF8A00),
                        modifier = Modifier.background(Color(0xFFFF8A00).copy(alpha = 0.16f), RoundedCornerShape(6.dp)).padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
            Text(song.artist, style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            val primaryLabel =
                when (sort) {
                    GlobalChartSort.MOST_LOVED -> "${song.likes} likes"
                    GlobalChartSort.PLAYS -> "${song.plays} plays"
                    GlobalChartSort.TOTAL_TIME -> formatDurationCompact(song.totalMs)
                }
            val secondaryLabel =
                when (sort) {
                    GlobalChartSort.MOST_LOVED -> "${song.plays} plays"
                    GlobalChartSort.PLAYS -> formatDurationCompact(song.totalMs)
                    GlobalChartSort.TOTAL_TIME -> "${song.plays} plays"
                }
            Text(primaryLabel, style = typo().labelSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(secondaryLabel, style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GlobalArtistRow(
    rank: Int,
    artist: GlobalArtistStat,
    sort: GlobalChartSort,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = rank.toString(),
            style = typo().titleSmall,
            color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(32.dp),
        )
        AsyncImage(
            model = artist.thumbnail,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(artist.name, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${artist.plays} plays · ${artist.likes} likes", style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val metric = if (sort == GlobalChartSort.MOST_LOVED) "${artist.likes} likes" else formatDurationCompact(artist.totalMs)
        Text(metric, style = typo().labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun GlobalPosterDialog(
    snapshot: GlobalStatsSnapshot,
    periodLabel: String,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val capture = rememberCaptureController()
    val fileName = remember { "RnfMusic_GlobalTop5_${Random.nextInt(100_000, 999_999)}.png" }
    val primary = MaterialTheme.colorScheme.primary

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .capturable(capture)
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                0f to androidx.compose.ui.graphics.lerp(primary, Color.Black, 0.42f),
                                0.48f to Color(0xFF14121D),
                                1f to Color(0xFF0A090F),
                            ),
                        ).padding(22.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("RNFMUSIC GLOBAL · ${periodLabel.uppercase()}", style = typo().labelSmall, color = Color.White.copy(alpha = 0.9f))
                    Text("Top 5 Songs", style = typo().titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    snapshot.topSongs.take(5).forEachIndexed { i, song ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("${i + 1}", style = typo().titleMedium, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp))
                            AsyncImage(
                                model = song.thumbnail,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(song.title, style = typo().titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist, style = typo().bodySmall, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Text(
                        text = "${formatDurationCompact(snapshot.totals.totalListeningMs)} streamed · ${snapshot.totals.totalPlays} plays",
                        style = typo().labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = {
                        scope.launch {
                            val bytes = capture.captureAsync().await().toPngByteArray()
                            val ok = bytes != null && saveImageToDevice(bytes, fileName)
                            val msg = if (ok) {
                                if (getPlatform() == Platform.Desktop) "Saved to Downloads" else "Saved to Photos"
                            } else "Could not save poster"
                            showToast(msg, ToastGravity.Bottom)
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Save") }
                Button(
                    onClick = {
                        scope.launch {
                            val bytes = capture.captureAsync().await().toPngByteArray()
                            val ok = bytes != null && shareImage(bytes, fileName, "RnfMusic Global Top 5")
                            if (!ok) showToast("Could not share poster", ToastGravity.Bottom)
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Share") }
            }
        }
    }
}

private fun GlobalSongStat.toTrack(): Track =
    Track(
        album = null,
        artists = listOf(Artist(id = null, name = artist)),
        duration = null,
        durationSeconds = null,
        isAvailable = true,
        isExplicit = false,
        likeStatus = "INDIFFERENT",
        thumbnails = thumbnail?.let { listOf(Thumbnail(240, it, 240)) },
        title = title,
        videoId = videoId,
        videoType = "MUSIC_VIDEO_TYPE_ATV",
        category = null,
        feedbackTokens = null,
        resultType = null,
        year = null,
    )

private fun formatDurationCompact(ms: Long): String {
    val totalMinutes = ms / 60_000L
    val hours = totalMinutes / 60L
    val days = hours / 24L
    return when {
        days >= 1L -> "${days}d ${hours % 24L}h"
        hours >= 1L -> "${hours}h ${totalMinutes % 60L}m"
        else -> "${totalMinutes}m"
    }
}

private fun formatHour(hour: Int): String =
    when {
        hour == 0 -> "12 AM"
        hour < 12 -> "$hour AM"
        hour == 12 -> "12 PM"
        else -> "${hour - 12} PM"
    }
