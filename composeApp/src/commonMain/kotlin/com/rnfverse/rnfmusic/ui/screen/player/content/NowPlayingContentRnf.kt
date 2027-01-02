package com.rnfverse.rnfmusic.ui.screen.player.content

import com.rnfverse.common.Config.MAIN_PLAYER
import com.rnfverse.rnfmusic.expect.ui.MediaPlayerView
import com.rnfverse.rnfmusic.expect.ui.MediaPlayerViewWithSubtitle
import com.rnfverse.rnfmusic.ui.component.dominantColors
import com.rnfverse.rnfmusic.expect.ui.layerBackdrop
import com.rnfverse.rnfmusic.expect.ui.rememberBackdrop
import com.rnfverse.rnfmusic.ui.component.LocalRnfGlassBackdrop
import com.rnfverse.rnfmusic.ui.theme.LocalLiquidGlassEnabled
import androidx.compose.runtime.CompositionLocalProvider
import com.rnfverse.rnfmusic.ui.component.rnfGlass
import com.rnfverse.rnfmusic.getPlatform
import com.rnfverse.rnfmusic.Platform
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import com.rnfverse.domain.mediaservice.player.AudioSpectrum
import com.rnfverse.rnfmusic.ui.component.LyricsOffsetBar
import com.rnfverse.rnfmusic.ui.component.LyricsView
import com.rnfverse.rnfmusic.ui.component.hasTiming
import com.rnfverse.rnfmusic.ui.component.lyrics.ShareLyricsSheet
import com.rnfverse.rnfmusic.ui.component.lyrics.toShareLyricsLines
import com.rnfverse.rnfmusic.ui.icon.AvTimer
import com.rnfverse.rnfmusic.ui.icon.Headphones
import com.rnfverse.rnfmusic.ui.screen.player.content.applemusic.AudioOutputSheetHost
import rnfmusic.composeapp.generated.resources.lyrics_offset
import rnfmusic.composeapp.generated.resources.share_lyrics
import kotlin.math.pow
import kotlin.math.roundToInt
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import rnfmusic.composeapp.generated.resources.rnf_np_views
import rnfmusic.composeapp.generated.resources.rnf_np_published
import rnfmusic.composeapp.generated.resources.rnf_np_more
import rnfmusic.composeapp.generated.resources.rnf_np_lyrics_credit
import rnfmusic.composeapp.generated.resources.rnf_np_likes
import rnfmusic.composeapp.generated.resources.rnf_np_less
import rnfmusic.composeapp.generated.resources.rnf_np_description
import rnfmusic.composeapp.generated.resources.rnf_np_artists
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.blur
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rnfverse.domain.mediaservice.handler.RepeatState
import com.rnfverse.rnfmusic.expect.ui.toImageBitmap
import com.rnfverse.rnfmusic.extension.elapsedLabel
import com.rnfverse.rnfmusic.extension.formatDuration
import com.rnfverse.rnfmusic.ui.component.QrShareDialog
import com.rnfverse.rnfmusic.ui.icon.Share
import com.rnfverse.rnfmusic.ui.icon.Favorite
import com.rnfverse.rnfmusic.ui.icon.FavoriteBorder
import com.rnfverse.rnfmusic.ui.icon.Groups
import com.rnfverse.rnfmusic.ui.icon.Info
import com.rnfverse.rnfmusic.ui.icon.IosShare
import com.rnfverse.rnfmusic.ui.icon.Lyrics
import com.rnfverse.rnfmusic.ui.icon.MoreVert
import com.rnfverse.rnfmusic.ui.icon.Pause
import com.rnfverse.rnfmusic.ui.icon.PlayArrow
import com.rnfverse.rnfmusic.ui.icon.PlaylistAdd
import com.rnfverse.rnfmusic.ui.icon.QueueMusic
import com.rnfverse.rnfmusic.ui.icon.CommentOutline
import com.rnfverse.rnfmusic.ui.icon.Repeat
import com.rnfverse.rnfmusic.ui.icon.RepeatOne
import com.rnfverse.rnfmusic.ui.icon.Shuffle
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.icon.SkipNext
import com.rnfverse.rnfmusic.ui.icon.SkipPrevious
import com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.UIEvent
import org.jetbrains.compose.resources.stringResource
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.comments
import rnfmusic.composeapp.generated.resources.rnf_np_lyrics
import rnfmusic.composeapp.generated.resources.rnf_np_no_lyrics
import rnfmusic.composeapp.generated.resources.rnf_np_now_playing
import rnfmusic.composeapp.generated.resources.rnf_np_show
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.math.sin

/** Keeps a palette colour bright enough to glow on the dark player. */
private fun glowColor(c: Color): Color = if (c.luminance() < 0.28f) lerp(c, Color.White, 0.38f) else lerp(c, Color.White, 0.1f)

/**
 * The RnfMusic Now Playing style. An aurora in the two main colours of the cover glows around the
 * artwork, the sung lyric line sits right under it, the seek bar runs from one cover colour to the
 * other, and a lyrics panel and a moving sound-wave close the page.
 */
@Composable
fun NowPlayingContentRnf(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    val data = state.screenData
    val controls = state.controllerState
    // The cover's colours are read at their target, so they change the instant a song starts instead of
    // fading in over the palette animation.
    // Taken from the cover itself: the colour that fills most of it, then the next most common.
    var main by remember { mutableStateOf<Pair<Color, Color>?>(null) }
    val c1 = glowColor(main?.first ?: state.startColor.targetValue)
    val c2 = glowColor(main?.second ?: state.endColor.targetValue)
    val accent = lerp(main?.first ?: state.startColor.targetValue, Color.White, 0.6f)
    var showShareLyricsSheet by rememberSaveable { mutableStateOf(false) }
    var showShareSongQr by rememberSaveable { mutableStateOf(false) }
    var showOutputSheet by rememberSaveable { mutableStateOf(false) }
    var showLyricsOffsetBar by rememberSaveable { mutableStateOf(false) }
    val currentVideoId = state.artworkQueue.getOrNull(state.currentOrderIndex.coerceAtLeast(0))?.videoId.orEmpty()
    // Prefer animated artwork / Spotify Canvas over the music video whenever available.
    val hasFullscreenCanvas = data.canvasData != null
    val isDesktopPlayer = getPlatform() == Platform.Desktop
    val muted = Color.White.copy(alpha = 0.72f)
    // The lyrics style reads these, so the sung line is painted in the cover's colours too.
    SideEffect {
        RnfUiPrefs.coverStart = c1
        RnfUiPrefs.coverEnd = c2
    }

    val glass = rememberBackdrop(PlayerBackdropColor)
    val glassOn = LocalLiquidGlassEnabled.current
    CompositionLocalProvider(LocalRnfGlassBackdrop provides glass) {
    Box(Modifier.fillMaxSize().background(PlayerBackdropColor)) {
        // Backdrop layer: fullscreen animated artwork / canvas when available, otherwise aurora glow.
        Box(Modifier.fillMaxSize().then(if (glassOn) Modifier.layerBackdrop(glass) else Modifier)) {
            if (hasFullscreenCanvas) {
                val canvas = data.canvasData!!
                Crossfade(targetState = canvas.isVideo, label = "rnfCanvasBackdrop") { isVideo ->
                    if (isVideo) {
                        MediaPlayerView(url = canvas.url, modifier = Modifier.fillMaxSize(), cropToBounds = true)
                    } else {
                        AsyncImage(
                            model =
                                ImageRequest
                                    .Builder(LocalPlatformContext.current)
                                    .data(canvas.url)
                                    .crossfade(450)
                                    .build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                // Scrim keeps controls, lyric line, and song title readable over bright animated artwork.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.42f),
                                0.35f to Color.Transparent,
                                0.60f to Color.Black.copy(alpha = 0.55f),
                                1.0f to PlayerBackdropColor.copy(alpha = 0.96f),
                            ),
                        ),
                )
            } else {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.radialGradient(
                            listOf(c1.copy(alpha = 0.55f), Color.Transparent),
                            center = Offset(size.width * 0.05f, size.height * 0.30f),
                            radius = size.width * 0.85f,
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            listOf(c2.copy(alpha = 0.5f), Color.Transparent),
                            center = Offset(size.width * 0.98f, size.height * 0.28f),
                            radius = size.width * 0.8f,
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            listOf(c1.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.78f),
                            radius = size.width,
                        ),
                    )
                }
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            // Top bar
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = actions.onDismiss) {
                    Icon(state.dismissIcon, contentDescription = null, tint = Color.White)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(Res.string.rnf_np_now_playing),
                        style = typo().bodySmall,
                        color = Color.White,
                        fontSize = 10.sp,
                    )
                    Text(
                        data.playlistName,
                        style = typo().titleSmall,
                        fontSize = 12.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = actions.onShowMoreSheet) {
                    Icon(RnfIcons.MoreVert, contentDescription = null, tint = Color.White)
                }
            }

            Spacer(Modifier.height(18.dp))

            // Cover (swipe to change song) with its glow — morphs to a rectangular frame for videos.
            val repeatOne = controls.repeatState == RepeatState.One
            val isVideoFrame = data.isVideo && state.shouldShowVideo
            val targetAspect = if (isVideoFrame) state.videoAspectRatio.coerceIn(1.2f, 2.2f) else 1f
            HorizontalPager(
                state = state.artworkPagerState,
                modifier = Modifier.fillMaxWidth().aspectRatio(targetAspect),
                pageSpacing = 20.dp,
                beyondViewportPageCount = 1,
                userScrollEnabled = !repeatOne && state.artworkQueue.size > 1,
                key = { idx -> "rnf_${state.artworkQueue.getOrNull(idx)?.videoId.orEmpty()}_$idx" },
            ) { page ->
                val isCurrent = page == state.currentOrderIndex.coerceAtLeast(0)
                val url =
                    if (isCurrent) {
                        data.thumbnailURL
                    } else {
                        state.artworkQueue
                            .getOrNull(page)
                            ?.thumbnails
                            ?.maxByOrNull { it.width * it.height }
                            ?.url
                    }
                val shape = RoundedCornerShape(30.dp)
                var loadedCover by remember(url) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
                // The colours follow the song the moment its cover is the current one, however it got there
                // (swipe, next button, queue), instead of waiting for the screen to be reopened.
                LaunchedEffect(isCurrent, loadedCover) {
                    if (isCurrent) {
                        loadedCover?.let { bitmap ->
                            actions.onArtworkBitmap(bitmap)
                            bitmap.dominantColors()?.let { main = it }
                        }
                    }
                }
                if (isCurrent && data.isVideo && state.shouldShowVideo) {
                    // Music video: rectangular glowing frame matching the video's natural aspect ratio.
                    val videoShape = RoundedCornerShape(18.dp)
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(vertical = 4.dp)
                            .clip(videoShape)
                            .background(Color.Black)
                            .border(1.5.dp, Brush.linearGradient(listOf(c1.copy(alpha = 0.9f), c2.copy(alpha = 0.9f))), videoShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        MediaPlayerViewWithSubtitle(
                            playerName = MAIN_PLAYER,
                            modifier = Modifier.fillMaxSize(),
                            shouldShowSubtitle = true,
                            shouldPip = false,
                            shouldScaleDownSubtitle = true,
                            timelineState = state.timelineState,
                            lyricsData = data.lyricsData?.lyrics,
                            translatedLyricsData = data.lyricsData?.translatedLyrics?.first,
                            isInPipMode = state.isInPipMode,
                            mainTextStyle = typo().bodyLarge,
                            translatedTextStyle = typo().bodyMedium,
                        )
                    }
                    // Hidden loader keeps palette colours synced to the track thumbnail.
                    AsyncImage(
                        model = ImageRequest.Builder(LocalPlatformContext.current).data(url).build(),
                        contentDescription = null,
                        modifier = Modifier.size(1.dp),
                        onSuccess = { loadedCover = it.result.image.toImageBitmap() },
                    )
                } else if (isCurrent && hasFullscreenCanvas) {
                    // Fullscreen animated artwork is already playing behind the player; keep this slot open.
                    AsyncImage(
                        model = ImageRequest.Builder(LocalPlatformContext.current).data(url).build(),
                        contentDescription = null,
                        modifier = Modifier.size(1.dp),
                        onSuccess = { loadedCover = it.result.image.toImageBitmap() },
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .clip(shape)
                            .border(1.5.dp, Brush.linearGradient(listOf(c1.copy(alpha = 0.9f), c2.copy(alpha = 0.9f))), shape),
                    ) {
                        AsyncImage(
                            model =
                                ImageRequest
                                    .Builder(LocalPlatformContext.current)
                                    .data(url)
                                    .crossfade(300)
                                    .build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            onSuccess = { loadedCover = it.result.image.toImageBitmap() },
                        )
                    }
                }
            }

            // The sung line, right under the cover (tap for the full lyrics)
            val lyrics = data.lyricsData?.lyrics
            val synced = lyrics != null && lyrics.syncType != null && lyrics.syncType != "UNSYNCED" && lyrics.lines != null
            fun lineAt(i: Int): String =
                lyrics
                    ?.lines
                    ?.getOrNull(i)
                    ?.words
                    ?.stripRichSyncTimestamps()
                    .orEmpty()
            val line = if (synced && state.currentLyricLineIndex >= 0) lineAt(state.currentLyricLineIndex) else ""
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clickable(enabled = lyrics != null) { actions.onShowFullscreenLyrics() },
                contentAlignment = Alignment.CenterStart,
            ) {
                Crossfade(targetState = line, label = "rnfLyricLine") { text ->
                    Text(
                        text,
                        style = typo().titleLarge,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Title, artist, add and like
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        data.nowPlayingTitle,
                        style = typo().titleMedium,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        data.artistName,
                        style = typo().bodySmall,
                        fontSize = 12.sp,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { actions.onNavigateToArtist() },
                    )
                }
                IconButton(onClick = actions.onShowAddToPlaylist) {
                    Icon(RnfIcons.PlaylistAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = { actions.onUIEvent(UIEvent.ToggleLike) }) {
                    Icon(
                        if (state.likeStatus) RnfIcons.Favorite else RnfIcons.FavoriteBorder,
                        contentDescription = null,
                        tint = if (state.likeStatus) c2 else Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // On Desktop the player bar at the bottom already has the seek bar and the transport buttons, so
            // this panel leaves them out (like the classic style), and shows just the cover, title and actions.
            if (!isDesktopPlayer) {
                // Seek bar from one cover colour to the other, with times
                GradientSeekBar(
                    value = state.sliderValue,
                    from = c1,
                    to = c2,
                    onChange = actions.onSliderChange,
                    onFinished = actions.onSliderChangeFinished,
                )
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        state.timelineState.elapsedLabel(state.sliderValue / 100f),
                        style = typo().bodyMedium,
                        color = muted,
                        modifier = Modifier.weight(1f),
                    )
                    val remaining = (state.timelineState.total * (1f - state.sliderValue / 100f)).roundToLong().coerceAtLeast(0L)
                    Text(
                        "-" + formatDuration(remaining),
                        style = typo().bodyMedium,
                        color = muted,
                        textAlign = TextAlign.End,
                    )
                }

                // Transport
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { actions.onUIEvent(UIEvent.Shuffle) }) {
                        Icon(
                            RnfIcons.Shuffle,
                            contentDescription = null,
                            tint = if (controls.isShuffle) accent else muted,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    IconButton(
                        onClick = { actions.onUIEvent(UIEvent.Previous) },
                        enabled = controls.isPreviousAvailable,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Icon(
                            RnfIcons.SkipPrevious,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = if (controls.isPreviousAvailable) 1f else 0.4f),
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    // Play: a ring with a clean soft glow (no elevation shadow dot inside translucent circle).
                    Box(Modifier.size(100.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(
                                brush =
                                    Brush.radialGradient(
                                        colors = listOf(c1.copy(alpha = 0.34f), c2.copy(alpha = 0.16f), Color.Transparent),
                                        center = center,
                                        radius = size.minDimension / 2f,
                                    ),
                            )
                        }
                        Box(
                            Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(2.dp, Brush.sweepGradient(listOf(c1, c2, c1)), CircleShape)
                                .clickable { actions.onUIEvent(UIEvent.PlayPause) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.timelineState.loading) {
                                CircularProgressIndicator(Modifier.size(34.dp), color = Color.White, strokeWidth = 3.dp)
                            } else {
                                Icon(
                                    if (controls.isPlaying) RnfIcons.Pause else RnfIcons.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { actions.onUIEvent(UIEvent.Next) },
                        enabled = controls.isNextAvailable,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Icon(
                            RnfIcons.SkipNext,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = if (controls.isNextAvailable) 1f else 0.4f),
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    IconButton(onClick = { actions.onUIEvent(UIEvent.Repeat) }) {
                        Icon(
                            if (repeatOne) RnfIcons.RepeatOne else RnfIcons.Repeat,
                            contentDescription = null,
                            tint = if (controls.repeatState != RepeatState.None) accent else muted,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

            }

            // Info and listen together on the left, lyrics and queue on the right
            Row(
                Modifier.fillMaxWidth().rnfGlass(RoundedCornerShape(28.dp)).padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row {
                    IconButton(onClick = actions.onShowInfo) {
                        Icon(RnfIcons.Info, contentDescription = null, tint = Color.White)
                    }
                    IconButton(onClick = { showOutputSheet = true }) {
                        Icon(RnfIcons.Headphones, contentDescription = null, tint = Color.White)
                    }
                    IconButton(onClick = actions.onShowComments) {
                        Icon(
                            RnfIcons.CommentOutline,
                            contentDescription = stringResource(Res.string.comments),
                            tint = Color.White,
                        )
                    }
                }
                Row {
                    IconButton(onClick = { showShareSongQr = true }, enabled = currentVideoId.isNotBlank()) {
                        Icon(
                            RnfIcons.Share,
                            contentDescription = "Share",
                            tint = Color.White.copy(alpha = if (currentVideoId.isNotBlank()) 1f else 0.4f),
                        )
                    }
                    IconButton(onClick = actions.onShowQueue) {
                        Icon(RnfIcons.QueueMusic, contentDescription = null, tint = Color.White)
                    }
                }
            }

            // Sound-wave
            WaveBars(active = controls.isPlaying, a = c1, b = c2)

            // Lyrics panel
            val panelShape = RoundedCornerShape(26.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .rnfGlass(panelShape, rim = Brush.linearGradient(listOf(c1.copy(alpha = 0.7f), c2.copy(alpha = 0.7f))))
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.rnf_np_lyrics),
                        style = typo().titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    // Lyrics delay, only for lyrics that carry timing (same control as the classic style).
                    if (data.lyricsData.hasTiming()) {
                        IconButton(onClick = { showLyricsOffsetBar = !showLyricsOffsetBar }) {
                            Icon(
                                RnfIcons.AvTimer,
                                contentDescription = stringResource(Res.string.lyrics_offset),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    // The box-and-arrow icon shares the lyrics.
                    IconButton(onClick = { showShareLyricsSheet = true }, enabled = lyrics != null) {
                        Icon(
                            RnfIcons.IosShare,
                            contentDescription = stringResource(Res.string.share_lyrics),
                            tint = Color.White.copy(alpha = if (lyrics != null) 1f else 0.4f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        stringResource(Res.string.rnf_np_show),
                        style = typo().titleMedium,
                        color = Color.White,
                        modifier = Modifier.clickable(enabled = lyrics != null) { actions.onShowFullscreenLyrics() }.padding(8.dp),
                    )
                }
                AnimatedVisibility(visible = showLyricsOffsetBar && data.lyricsData.hasTiming()) {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
                        LyricsOffsetBar(
                            offsetMs = state.lyricsOffsetMs.toInt(),
                            onOffsetChange = actions.onLyricsOffsetChange,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                val lyricsForPanel = data.lyricsData
                if (lyrics == null || lyricsForPanel == null) {
                    Text(stringResource(Res.string.rnf_np_no_lyrics), style = typo().bodyMedium, color = muted)
                } else {
                    // The same animated lyrics the classic style shows: the line being sung scrolls to the
                    // middle and lights up (word by word for word-synced lyrics), the rest dim around it.
                    Box(Modifier.fillMaxWidth().height(300.dp)) {
                        LyricsView(
                            lyricsData = lyricsForPanel,
                            timeLine = state.timelineFlow,
                            onLineClick = { f -> actions.onUIEvent(UIEvent.UpdateProgress(f)) },
                        )
                    }
                    val syncLabel =
                        when (lyrics.syncType) {
                            "RICH_SYNCED" -> "Word Synced"
                            "LINE_SYNCED" -> "Line Synced"
                            else -> "Unsynced"
                        }
                    val provider =
                        when (val p = data.lyricsData?.lyricsProvider?.toString().orEmpty()) {
                            "RNFMUSIC" -> "RnfMusic"
                            "LRCLIB" -> "LRCLIB"
                            else -> p.lowercase().replaceFirstChar { it.uppercase() }
                        }
                    Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.End) {
                        Text(syncLabel, style = typo().bodySmall, color = muted, fontSize = 11.sp)
                        if (provider.isNotBlank()) {
                            Text(stringResource(Res.string.rnf_np_lyrics_credit, provider), style = typo().bodySmall, color = muted, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Artists card: the uploader's picture, name and subscribers
            val info = data.songInfoData
            if (info != null && (!info.author.isNullOrBlank() || !info.authorThumbnail.isNullOrBlank())) {
                Spacer(Modifier.height(16.dp))
                val cardShape = RoundedCornerShape(26.dp)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .rnfGlass(cardShape)
                        .clickable { actions.onNavigateToArtist() },
                ) {
                    Box(Modifier.fillMaxWidth().height(230.dp)) {
                        AsyncImage(
                            model = info.authorThumbnail,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Text(
                            stringResource(Res.string.rnf_np_artists),
                            style = typo().titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Text(info.author.orEmpty(), style = typo().titleLarge, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (!info.subscribers.isNullOrBlank()) {
                            Text(info.subscribers.orEmpty(), style = typo().bodyMedium, color = muted)
                        }
                    }
                }
            }

            // Info card: published date, views, likes and the description
            if (info != null && (info.uploadDate != null || info.viewCount != null || !info.description.isNullOrBlank())) {
                Spacer(Modifier.height(16.dp))
                var expanded by remember { mutableStateOf(false) }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .rnfGlass(RoundedCornerShape(26.dp))
                        .padding(20.dp),
                ) {
                    info.uploadDate?.let {
                        Text(stringResource(Res.string.rnf_np_published, it), style = typo().titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                    info.viewCount?.let {
                        Text(stringResource(Res.string.rnf_np_views, groupDigits(it.toLong())), style = typo().titleLarge, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(top = 6.dp))
                    }
                    if (info.like != null || info.dislike != null) {
                        Text(
                            stringResource(Res.string.rnf_np_likes, info.like ?: 0, info.dislike ?: 0),
                            style = typo().bodyMedium,
                            color = muted,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    if (!info.description.isNullOrBlank()) {
                        Text(stringResource(Res.string.rnf_np_description), style = typo().titleMedium, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(top = 14.dp))
                        Text(
                            info.description.orEmpty(),
                            style = typo().bodyMedium,
                            color = muted,
                            maxLines = if (expanded) Int.MAX_VALUE else 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Text(
                            stringResource(if (expanded) Res.string.rnf_np_less else Res.string.rnf_np_more),
                            style = typo().titleSmall,
                            color = Color.White,
                            modifier = Modifier.clickable { expanded = !expanded }.padding(top = 8.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
    }

    data.lyricsData?.let { lyricsData ->
        if (showShareLyricsSheet) {
            ShareLyricsSheet(
                lines = lyricsData.toShareLyricsLines(),
                songTitle = data.nowPlayingTitle,
                artistName = data.artistName,
                artwork = data.bitmap,
                seedColor = state.startColor.targetValue,
                initialLineIndex = state.currentLyricLineIndex,
                onDismiss = { showShareLyricsSheet = false },
            )
        }
    }
    if (showShareSongQr && currentVideoId.isNotBlank()) {
        QrShareDialog(
            title = data.nowPlayingTitle,
            payload = "https://music.youtube.com/watch?v=$currentVideoId",
            coverUrls = listOf("https://i.ytimg.com/vi/$currentVideoId/hqdefault.jpg"),
            onDismiss = { showShareSongQr = false },
        )
    }
    if (showOutputSheet) {
        AudioOutputSheetHost(
            castState = state.castState,
            onDismiss = { showOutputSheet = false },
        )
    }
}

/** A seek bar that runs from one cover colour to the other, with a glowing thumb. Drag or tap to seek. */
@Composable
private fun GradientSeekBar(
    value: Float,
    from: Color,
    to: Color,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit,
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val fraction = (value / 100f).coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    onChange((pos.x / widthPx * 100f).coerceIn(0f, 100f))
                    onFinished()
                }
            }.pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { onFinished() },
                    onDragCancel = { onFinished() },
                ) { change, _ ->
                    change.consume()
                    onChange((change.position.x / widthPx * 100f).coerceIn(0f, 100f))
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height / 2f
            val stroke = 5.dp.toPx()
            val x = size.width * fraction
            drawLine(Color.White.copy(alpha = 0.16f), Offset(0f, y), Offset(size.width, y), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(
                Brush.horizontalGradient(listOf(from, to), startX = 0f, endX = max(x, 1f)),
                Offset(0f, y),
                Offset(x, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawCircle(to.copy(alpha = 0.35f), 15.dp.toPx(), Offset(x, y))
            drawCircle(to, 8.dp.toPx(), Offset(x, y))
        }
    }
}

/**
 * Thin bars that follow the music: each one is a slice of the song's live spectrum, bass in the middle and
 * treble toward the edges, so a kick drum punches the centre and hi-hats flutter the sides. Where no
 * measurement is available (Desktop) it falls back to the old gentle wave.
 */
@Composable
private fun WaveBars(
    active: Boolean,
    a: Color,
    b: Color,
) {
    val live by AudioSpectrum.live.collectAsState()
    if (!live) {
        WaveBarsIdle(active, a, b)
        return
    }
    val spectrum = AudioSpectrum.bands.collectAsState()
    val shown = remember { FloatArray(AudioSpectrum.BANDS) }
    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(active) {
        while (true) {
            withFrameNanos { }
            val target = spectrum.value
            for (i in shown.indices) {
                val t = if (active) target.getOrElse(i) { 0f } else 0f
                // Rise quickly, fall more slowly: the beat is felt, the bars do not flicker.
                shown[i] += (t - shown[i]) * (if (t > shown[i]) 0.65f else 0.16f)
            }
            frame++
        }
    }
    Canvas(Modifier.fillMaxWidth().height(60.dp).padding(vertical = 6.dp)) {
        // Reading the frame counter here makes the bars redraw every frame without recomposing anything.
        if (frame < 0L) return@Canvas
        val bars = 72
        val gap = size.width / bars
        val brush = Brush.verticalGradient(listOf(a, b))
        val half = (bars - 1) / 2f
        for (i in 0 until bars) {
            val distance = abs(i - half) / half
            // The full spread of bands runs from the middle (bass) to both edges (treble), so the bars use the lyrics
            // box's whole width.
            val band = (distance * (AudioSpectrum.BANDS - 1)).roundToInt().coerceIn(0, AudioSpectrum.BANDS - 1)
            val level = shown[band]
            val h = size.height * (0.06f + 0.94f * level.pow(1.15f))
            val x = gap * i + gap / 2f
            drawLine(brush, Offset(x, size.height - h), Offset(x, size.height), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

/** The old made-up wave, kept for platforms that cannot measure the audio. */
@Composable
private fun WaveBarsIdle(
    active: Boolean,
    a: Color,
    b: Color,
) {
    val transition = rememberInfiniteTransition(label = "rnfWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "rnfWavePhase",
    )
    Canvas(Modifier.fillMaxWidth().height(60.dp).padding(vertical = 6.dp)) {
        val bars = 72
        val gap = size.width / bars
        val brush = Brush.verticalGradient(listOf(a, b))
        for (i in 0 until bars) {
            val envelope = 1f - abs(i - bars / 2f) / (bars / 2f)
            val wave = (sin(i * 0.42f + phase * 2f * PI.toFloat()) + 1f) / 2f
            val h = size.height * (0.1f + 0.9f * envelope * envelope * (if (active) wave else 0.18f))
            val x = gap * i + gap / 2f
            drawLine(brush, Offset(x, size.height - h), Offset(x, size.height), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

/** 10344216 -> "10,344,216". */
private fun groupDigits(n: Long): String = n.toString().reversed().chunked(3).joinToString(",").reversed()
