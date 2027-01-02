package com.rnfverse.rnfmusic.ui.screen.home

import com.rnfverse.rnfmusic.ui.component.PlatformRefreshBox
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import com.rnfverse.rnfmusic.ui.component.SectionHeaderButton
import com.rnfverse.rnfmusic.ui.component.SwitchAccountsDropdown
import com.rnfverse.rnfmusic.ui.icon.ArrowForwardIos
import com.rnfverse.rnfmusic.ui.icon.Person
import com.rnfverse.ktorext.getEngine
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.produceState
import com.rnfverse.rnfmusic.auth.AuthBridge
import com.rnfverse.rnfmusic.ui.component.NightHomeHeader
import com.rnfverse.rnfmusic.ui.component.NightSkyBackdrop
import com.rnfverse.rnfmusic.ui.component.RetroHomeHeader
import com.rnfverse.rnfmusic.ui.component.RetroVinyl
import com.rnfverse.rnfmusic.ui.theme.HomeLook
import com.rnfverse.rnfmusic.ui.theme.HomeLookScope
import com.rnfverse.rnfmusic.ui.theme.LocalHomeLook
import com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.eygraber.uri.Uri
import com.kmpalette.loader.rememberNetworkLoader
import com.kmpalette.rememberDominantColorState
import com.rnfverse.common.CHART_SUPPORTED_COUNTRY
import com.rnfverse.common.Config
import com.rnfverse.domain.data.model.browse.album.Track
import com.rnfverse.domain.utils.Telemetry
import com.rnfverse.domain.data.model.home.HomeItem
import com.rnfverse.domain.data.model.home.chart.Chart
import com.rnfverse.domain.data.model.intent.GenericIntent
import com.rnfverse.domain.data.model.mood.Mood
import com.rnfverse.domain.extension.now
import com.rnfverse.domain.manager.DataStoreManager.Values.TRUE
import com.rnfverse.domain.mediaservice.handler.PlaylistType
import com.rnfverse.domain.mediaservice.handler.QueueData
import com.rnfverse.domain.utils.toSongEntity
import com.rnfverse.domain.utils.toTrack
import com.rnfverse.logger.Logger
import com.rnfverse.rnfmusic.Platform
import com.rnfverse.rnfmusic.expect.openUrl
import com.rnfverse.rnfmusic.expect.ui.DesktopMiniPlayerClearance
import com.rnfverse.rnfmusic.expect.ui.HorizontalScrollBar
import com.rnfverse.rnfmusic.expect.ui.VerticalScrollBar
import com.rnfverse.rnfmusic.expect.ui.layerBackdrop
import com.rnfverse.rnfmusic.expect.ui.rememberBackdrop
import com.rnfverse.rnfmusic.extension.angledGradientBackground
import com.rnfverse.rnfmusic.extension.artworkScrimBrush
import com.rnfverse.rnfmusic.extension.getScreenSizeInfo
import com.rnfverse.rnfmusic.extension.isScrollingUp
import com.rnfverse.rnfmusic.extension.mouseDragScroll
import com.rnfverse.rnfmusic.extension.rgbFactor
import com.rnfverse.rnfmusic.extension.barBlurStyle
import com.rnfverse.rnfmusic.extension.ultraThinBarStyle
import com.rnfverse.rnfmusic.getPlatform
import com.rnfverse.rnfmusic.ui.component.BlogPromoDialog
import com.rnfverse.rnfmusic.ui.component.CenterLoadingBox
import com.rnfverse.rnfmusic.ui.component.Chip
import com.rnfverse.rnfmusic.ui.component.CreateActions
import com.rnfverse.rnfmusic.ui.component.LocalShowShelfAvatar
import com.rnfverse.rnfmusic.ui.component.PickedForYouCard
import com.rnfverse.rnfmusic.expect.ui.PlatformBackdrop
import com.rnfverse.rnfmusic.ui.component.DropdownButton
import com.rnfverse.rnfmusic.ui.component.EndOfPage
import com.rnfverse.rnfmusic.ui.component.ExpandableChip
import com.rnfverse.rnfmusic.ui.component.HelpFeedbackSheet
import com.rnfverse.rnfmusic.ui.component.HomeDiscoverSection
import com.rnfverse.rnfmusic.ui.component.HomeItem
import com.rnfverse.rnfmusic.ui.component.HomeItemContentPlaylist
import com.rnfverse.rnfmusic.ui.component.HomeShimmer
import com.rnfverse.rnfmusic.ui.component.ItemArtistChart
import com.rnfverse.rnfmusic.ui.component.LocalAppDialogOpen
import com.rnfverse.rnfmusic.ui.component.LocalNowPlayingOpen
import com.rnfverse.rnfmusic.ui.component.LocalUserStarted
import com.rnfverse.rnfmusic.ui.component.MoodMomentAndGenreHomeItem
import com.rnfverse.rnfmusic.ui.component.NowPlayingBottomSheet
import com.rnfverse.rnfmusic.ui.component.OfflineErrorState
import com.rnfverse.rnfmusic.ui.component.PromoBanner
import com.rnfverse.rnfmusic.ui.component.PromoBannerData
import com.rnfverse.rnfmusic.ui.component.QuickPicksItem
import com.rnfverse.rnfmusic.ui.component.ReviewDialog
import com.rnfverse.rnfmusic.ui.component.RippleIconButton
import com.rnfverse.rnfmusic.ui.component.ShareSavedLyricsDialog
import com.rnfverse.rnfmusic.ui.component.homeCardAspectRatio
import com.rnfverse.rnfmusic.ui.component.rememberHolderPainter
import com.rnfverse.rnfmusic.ui.icon.Groups
import com.rnfverse.rnfmusic.ui.icon.History
import com.rnfverse.rnfmusic.ui.icon.Help
import com.rnfverse.rnfmusic.ui.icon.Notifications
import com.rnfverse.rnfmusic.ui.icon.Settings
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.navigation.destination.home.HomeDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.MoodDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.NotificationDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.RecentlySongsDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.ProfileDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.SettingsDestination
import com.rnfverse.rnfmusic.ui.component.ProfileAvatar
import com.rnfverse.rnfmusic.viewModel.ProfileViewModel
import com.rnfverse.rnfmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.list.ArtistDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.list.PodcastDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.list.PlaylistDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.login.LoginDestination
import com.rnfverse.rnfmusic.ui.screen.library.LibraryDynamicPlaylistType
import com.rnfverse.rnfmusic.ui.theme.ArtworkShape
import com.rnfverse.rnfmusic.ui.theme.LocalLiquidGlassEnabled
import com.rnfverse.rnfmusic.ui.theme.desktopPanelDark
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.utils.VersionManager
import com.rnfverse.rnfmusic.utils.eligiblePromos
import com.rnfverse.rnfmusic.utils.osRequirementOf
import com.rnfverse.rnfmusic.viewModel.HomeCustomizeViewModel
import com.rnfverse.rnfmusic.viewModel.HomeLocalShelvesViewModel
import com.rnfverse.rnfmusic.viewModel.HomeViewModel
import com.rnfverse.rnfmusic.viewModel.NightHours
import com.rnfverse.rnfmusic.viewModel.NightModeViewModel
import com.rnfverse.rnfmusic.viewModel.HomeViewModel.Companion.HOME_PARAMS_COMMUTE
import com.rnfverse.rnfmusic.viewModel.HomeViewModel.Companion.HOME_PARAMS_ENERGIZE
import com.rnfverse.rnfmusic.viewModel.HomeViewModel.Companion.HOME_PARAMS_FEEL_GOOD
import com.rnfverse.rnfmusic.viewModel.HomeViewModel.Companion.HOME_PARAMS_FOCUS
import com.rnfverse.rnfmusic.viewModel.HomeViewModel.Companion.HOME_PARAMS_PARTY
import com.rnfverse.rnfmusic.viewModel.HomeViewModel.Companion.HOME_PARAMS_RELAX
import com.rnfverse.rnfmusic.viewModel.HomeViewModel.Companion.HOME_PARAMS_ROMANCE
import com.rnfverse.rnfmusic.viewModel.HomeViewModel.Companion.HOME_PARAMS_SAD
import com.rnfverse.rnfmusic.viewModel.HomeViewModel.Companion.HOME_PARAMS_SLEEP
import com.rnfverse.rnfmusic.viewModel.HomeViewModel.Companion.HOME_PARAMS_WORKOUT
import com.rnfverse.rnfmusic.viewModel.ListState
import com.rnfverse.rnfmusic.viewModel.SharedViewModel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.ktor.client.HttpClient
import io.ktor.http.Url
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.ic_youtube_music_wordmark
import rnfmusic.composeapp.generated.resources.ic_youtube_music_mono
import rnfmusic.composeapp.generated.resources.rnf_logo
import rnfmusic.composeapp.generated.resources.all
import rnfmusic.composeapp.generated.resources.app_name
import rnfmusic.composeapp.generated.resources.cancel
import rnfmusic.composeapp.generated.resources.chart
import rnfmusic.composeapp.generated.resources.commute
import rnfmusic.composeapp.generated.resources.do_not_show_again
import rnfmusic.composeapp.generated.resources.energize
import rnfmusic.composeapp.generated.resources.feel_good
import rnfmusic.composeapp.generated.resources.focus
import rnfmusic.composeapp.generated.resources.go_to_log_in_page
import rnfmusic.composeapp.generated.resources.good_afternoon
import rnfmusic.composeapp.generated.resources.good_evening
import rnfmusic.composeapp.generated.resources.good_morning
import rnfmusic.composeapp.generated.resources.good_night
import rnfmusic.composeapp.generated.resources.guest
import rnfmusic.composeapp.generated.resources.let_s_pick_a_playlist_for_you
import rnfmusic.composeapp.generated.resources.let_s_start_with_a_radio
import rnfmusic.composeapp.generated.resources.log_in_to_YouTube
import rnfmusic.composeapp.generated.resources.log_in_warning
import rnfmusic.composeapp.generated.resources.mood
import rnfmusic.composeapp.generated.resources.notification
import rnfmusic.composeapp.generated.resources.help_and_feedback
import rnfmusic.composeapp.generated.resources.party
import rnfmusic.composeapp.generated.resources.play_all
import rnfmusic.composeapp.generated.resources.quick_picks
import rnfmusic.composeapp.generated.resources.relax
import rnfmusic.composeapp.generated.resources.romance
import rnfmusic.composeapp.generated.resources.sad
import rnfmusic.composeapp.generated.resources.sleep
import rnfmusic.composeapp.generated.resources.top_artists
import rnfmusic.composeapp.generated.resources.warning
import rnfmusic.composeapp.generated.resources.welcome_back
import rnfmusic.composeapp.generated.resources.what_is_best_choice_today
import rnfmusic.composeapp.generated.resources.workout

// DataStore key for blog-promo one-shot dialog. Bump the suffix (v2, v3, …) to re-promote.
private const val BLOG_PROMO_KEY = "blog_promo_v1_seen"

// Launch banner timing: how long Home's own launch dialogs get to settle, and how long the screen must
// stay free of other dialogs before the banner draws.
private const val PROMO_SETTLE_MS = 1_000L
private const val PROMO_CLEAR_MS = 400L

/** The order Home lists its rows in; anything not named here follows, in YouTube's order. */
private val ShelfOrder =
    listOf(
        "listen again",
        "quick pick",
        "picked for you",
        "recent",
        "jump back in",
        "new release",
        "mixed for you",
        "your mix",
        "song mix",
        "supermix",
        "from the community",
        "featured playlist",
        "favourite artist",
        "favorite artist",
        "your playlist",
        "daily discover",
        "trending songs",
        "heard in shorts",
        "music video",
    )

private fun normaliseShelfTitle(title: String): String = title.lowercase().filter { it.isLetterOrDigit() || it == ' ' }.trim()

private fun shelfRank(title: String): Int {
    val clean = normaliseShelfTitle(title)
    val i = ShelfOrder.indexOfFirst { clean.contains(it) }
    return if (i < 0) ShelfOrder.size else i
}

/** A row YouTube makes about one artist: it names them, carries their picture and links to their page. */
private fun HomeItem.isArtistShelf(): Boolean = !channelId.isNullOrEmpty() && !thumbnail.isNullOrEmpty()

/** "Your daily discover" always gets the hero carousel, whatever shape YouTube sends it in. */
private fun HomeItem.isDailyDiscover(): Boolean = normaliseShelfTitle(title).contains("daily discover")

/** The single featured song RnfMusic picks (see HomeLocalShelvesViewModel); YouTube's own shelf of that name keeps its look. */
private fun HomeItem.isPickedForYou(): Boolean =
    contents.size == 1 && !contents[0]?.videoId.isNullOrEmpty() && normaliseShelfTitle(title).contains("picked for you")

/**
 * Keeps the first of every song, album or playlist in a row, judged by id: the same video, playlist or
 * browse id twice is one item. Songs are also one when the title (ignoring "(feat. ...)" and punctuation)
 * and the first named artist match, so "Swear On You" and "Swear On You (feat. Sakshi Holkar)" are one
 * song. Nothing else is dropped: a song and a playlist that share a title, or songs without an artist,
 * all stay, so a shelf never shows fewer items than YouTube sent.
 */
private fun HomeItem.withUniqueContents(): HomeItem {
    val seenIds = HashSet<String>()
    val seenSongs = HashSet<String>()
    val unique =
        contents.filter { c ->
            if (c == null) return@filter true
            val id = c.videoId?.takeIf { it.isNotEmpty() } ?: c.playlistId ?: c.browseId
            if (id != null && !seenIds.add(id)) return@filter false
            if (!c.videoId.isNullOrEmpty()) {
                val title = normaliseContentTitle(c.title)
                val artist = c.artists?.firstOrNull()?.name?.lowercase()?.trim().orEmpty()
                if (title.isNotEmpty() && artist.isNotEmpty() && !seenSongs.add("$title|$artist")) return@filter false
            }
            true
        }
    return if (unique.size == contents.size) this else copy(contents = unique)
}

private fun normaliseContentTitle(title: String): String =
    title
        .lowercase()
        .replace(Regex("\\([^)]*\\)|\\[[^]]*]"), " ")
        .filter { it.isLetterOrDigit() || it == ' ' }
        .replace(Regex("\\s+"), " ")
        .trim()

/** The rows RnfMusic builds itself; a YouTube shelf with the same kind of title is dropped in their favour. */
private val LocalShelfKeys = listOf("quick pick", "recent", "jump back in", "favourite artist", "favorite artist", "your playlist")

private fun localShelfKey(title: String): String? {
    val clean = normaliseShelfTitle(title)
    val key = LocalShelfKeys.firstOrNull { clean.contains(it) } ?: return null
    return if (key == "favorite artist") "favourite artist" else key
}

private fun sameLocalShelf(
    a: String,
    b: String,
): Boolean = localShelfKey(a)?.let { it == localShelfKey(b) } ?: false

// The moods behind the Mood chip, each with the Home params it loads.
private val homeMoods =
    listOf(
        Res.string.relax to HOME_PARAMS_RELAX,
        Res.string.sleep to HOME_PARAMS_SLEEP,
        Res.string.energize to HOME_PARAMS_ENERGIZE,
        Res.string.sad to HOME_PARAMS_SAD,
        Res.string.romance to HOME_PARAMS_ROMANCE,
        Res.string.feel_good to HOME_PARAMS_FEEL_GOOD,
        Res.string.workout to HOME_PARAMS_WORKOUT,
        Res.string.party to HOME_PARAMS_PARTY,
        Res.string.commute to HOME_PARAMS_COMMUTE,
        Res.string.focus to HOME_PARAMS_FOCUS,
    )

private val listOfHomeChip =
    listOf(
        Res.string.all,
        Res.string.relax,
        Res.string.sleep,
        Res.string.energize,
        Res.string.sad,
        Res.string.romance,
        Res.string.feel_good,
        Res.string.workout,
        Res.string.party,
        Res.string.commute,
        Res.string.focus,
    )

@OptIn(ExperimentalMaterial3Api::class)
@ExperimentalFoundationApi
/**
 * Home. Wraps [HomeScreenContent] in the look it should wear: the Night look after dark (21:00 to 05:00,
 * rechecked every minute) unless Settings -> Night theme is off, else Retro when that is the chosen Home
 * style, else the normal theme. Settings -> Preview night theme shows Night in daytime too.
 */
@Composable
fun HomeScreen(
    onScrolling: (onTop: Boolean) -> Unit = {},
    viewModel: HomeViewModel =
        koinViewModel(),
    sharedViewModel: SharedViewModel =
        koinInject(),
    navController: NavController,
    localShelvesViewModel: HomeLocalShelvesViewModel = koinViewModel(),
) {
    val nightViewModel: NightModeViewModel = koinViewModel()
    val homeCustomize: HomeCustomizeViewModel = koinViewModel()
    val retroOn by homeCustomize.retroLook.collectAsStateWithLifecycle()
    val nightThemeOn by nightViewModel.themeEnabled.collectAsStateWithLifecycle()
    val isNightHour by produceState(NightHours.isNight(now().hour)) {
        while (true) {
            delay(60_000)
            value = NightHours.isNight(now().hour)
        }
    }
    val look =
        when {
            nightThemeOn && (isNightHour || RnfUiPrefs.nightPreview) -> HomeLook.NIGHT
            retroOn -> HomeLook.RETRO
            else -> HomeLook.DEFAULT
        }
    HomeLookScope(look) {
        HomeScreenContent(onScrolling, viewModel, sharedViewModel, navController, localShelvesViewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun HomeScreenContent(
    onScrolling: (onTop: Boolean) -> Unit = {},
    viewModel: HomeViewModel =
        koinViewModel(),
    sharedViewModel: SharedViewModel =
        koinInject(),
    navController: NavController,
    localShelvesViewModel: HomeLocalShelvesViewModel = koinViewModel(),
) {
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberLazyListState()
    val isScrollingUp by scrollState.isScrollingUp()
    val accountInfo by viewModel.accountInfo.collectAsStateWithLifecycle()
    val params by viewModel.params.collectAsStateWithLifecycle()
    val youtubeHomeData by viewModel.homeItemList.collectAsStateWithLifecycle()
    val newRelease by viewModel.newRelease.collectAsStateWithLifecycle()
    // Rows YouTube Music has no equivalent of (Quick picks, Recents, Jump back in, Your favourite artists,
    // Your playlists) are built from your own listening and library, then mixed into YouTube's list. Where
    // YouTube also sends one of them, YouTube's own is shown and ours is left out.
    val localShelves by localShelvesViewModel.shelves.collectAsStateWithLifecycle()
    // A mood chosen on Home shows YouTube's own mood home untouched: no filtering, no
    // rows of ours, and the round logo beside each shelf title.
    val moodActive = params != null
    val homeData =
        remember(youtubeHomeData, localShelves, moodActive) {
            val base =
                if (moodActive) {
                    youtubeHomeData
                } else {
                    youtubeHomeData + localShelves.filter { local -> youtubeHomeData.none { yt -> sameLocalShelf(local.title, yt.title) } }
                }
            // The same song, album or playlist twice in one row reads as a bug: keep the first of each.
            base.map { it.withUniqueContents() }
        }
    // Sections the user switched off in Settings -> Customize home screen.
    val homeCustomize: HomeCustomizeViewModel = koinViewModel()
    val hiddenSections by homeCustomize.hidden.collectAsStateWithLifecycle()
    val homeStyle by homeCustomize.homeStyle.collectAsStateWithLifecycle()
    androidx.compose.runtime.SideEffect {
        com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.homeRnf = homeStyle != HomeCustomizeViewModel.STYLE_CLASSIC
    }
    val shownSections by homeCustomize.shown.collectAsStateWithLifecycle()
    // Shelves that are song cards ("Picked for you", "Your daily discover") are wanted whatever YouTube calls them.
    // Song-card rows, and rows made for one artist (titled with the artist's name, with their picture), are wanted too.
    val autoShelfTitles = remember(homeData) { homeData.filter { it.isSongCardShelf() || it.isArtistShelf() }.map { it.title }.toSet() }
    val visibleHomeData =
        remember(homeData, hiddenSections, shownSections, autoShelfTitles, moodActive, newRelease) {
            if (moodActive) {
                homeData
            } else {
                // New release is its own request, not part of YouTube's feed. It joins the shelves here (and takes
                // its place in the fixed order) instead of waiting at the very bottom, which was only drawn after
                // every page of the feed had been scrolled through.
                val newReleaseShelves =
                    if (HomeCustomizeViewModel.isVisible(HomeCustomizeViewModel.KEY_NEW_RELEASES, hiddenSections, shownSections)) {
                        newRelease.filter { nr ->
                            nr.contents.isNotEmpty() &&
                                // YouTube's own feed may carry a shelf of the same name: one of them is enough.
                                homeData.none { normaliseShelfTitle(it.title) == normaliseShelfTitle(nr.title) }
                        }
                    } else {
                        emptyList()
                    }
                (
                    homeData.filter { HomeCustomizeViewModel.isVisible(it.title, hiddenSections, shownSections, autoShelfTitles) } +
                        newReleaseShelves
                // Stable: shelves that are not named in the fixed order keep the order YouTube sent them in.
                ).sortedBy { shelfRank(it.title) }
            }
        }
    LaunchedEffect(homeData, moodActive) { if (!moodActive) homeCustomize.rememberShelfTitles(homeData.map { it.title }, homeData.filter { it.isSongCardShelf() || it.isArtistShelf() }.map { it.title }) }
    // Night mode: when the app opens at night, ask which kind of music to play.
    val nightViewModel: NightModeViewModel = koinViewModel()
    // The look (night, retro or neither) is decided by the HomeScreen wrapper above and dresses this whole screen:
    // the palette, the background behind it and the frames on the chips and tiles.
    val homeLook = LocalHomeLook.current
    val retroTheme = homeLook == HomeLook.RETRO
    val nightTheme = homeLook == HomeLook.NIGHT
    val nightProfileViewModel: ProfileViewModel = koinInject()
    val nightChosenName by nightProfileViewModel.name.collectAsStateWithLifecycle()
    val nightAuthUser by AuthBridge.user.collectAsStateWithLifecycle()
    // First word of the name chosen on the Profile page, else the app account's, else the YouTube one.
    val greetingName =
        nightChosenName
            .ifBlank { nightAuthUser?.name.orEmpty() }
            .ifBlank { accountInfo?.first.orEmpty() }
            .trim()
            .substringBefore(' ')
    LaunchedEffect(Unit) { if (nightViewModel.shouldPrompt()) com.rnfverse.rnfmusic.ui.component.NightMoodPanel.visible = true }
    val chart by viewModel.chart.collectAsStateWithLifecycle()
    val moodMomentAndGenre by viewModel.exploreMoodItem.collectAsStateWithLifecycle()
    val chartLoading by viewModel.loadingChart.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    var accountShow by rememberSaveable {
        mutableStateOf(false)
    }
    val offlineOnly by viewModel.offlineOnly.collectAsStateWithLifecycle()
    val regionChart by viewModel.regionCodeChart.collectAsStateWithLifecycle()
    val reloadDestination by sharedViewModel.reloadDestination.collectAsStateWithLifecycle()
    val pullToRefreshState = rememberPullToRefreshState()
    var isRefreshing by remember { mutableStateOf(false) }
    val chipRowState = rememberScrollState()
    val homeListState by viewModel.homeListState.collectAsStateWithLifecycle()
    val continuation by viewModel.continuation.collectAsStateWithLifecycle()

    val shouldShowLogInAlert by viewModel.showLogInAlert.collectAsStateWithLifecycle()

    val openAppTime by sharedViewModel.openAppTime.collectAsStateWithLifecycle()
    val shareLyricsPermissions by sharedViewModel.shareSavedLyrics.collectAsStateWithLifecycle()

    // Launch banner inputs. App.kt's own dialogs, its Now Playing sheet and whether the user has
    // started using the app come down from App.kt; Home's dialogs are read where the banner is drawn.
    val appDialogOpen = LocalAppDialogOpen.current
    val nowPlayingOpen = LocalNowPlayingOpen.current
    val userStarted by rememberUpdatedState(LocalUserStarted.current)
    // Home's own lifecycle: RESUMED only while it is the screen in front (not mid-transition to another
    // tab, not behind a system prompt). On Desktop STARTED means its window is showing.
    val homeLifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    // The language part of the BCP 47 tag: Android's Locale.language still reports the legacy "in"
    // for Indonesian and "iw" for Hebrew, while the config is keyed "id" and "he".
    val language = Locale.current.toLanguageTag().substringBefore('-')

    val backgroundColor = MaterialTheme.colorScheme.background
    val isLightTheme = backgroundColor.luminance() > 0.5f
    // What is ACTUALLY painted behind this screen. The desktop shell wraps content in a rounded
    // panel (App.kt: surfaceContainer on light, desktopPanelDark on dark) — deliberately not
    // colorScheme.background — so a gradient tail aimed at colorScheme.background ends on the
    // wrong colour and draws a seam where the first item stops. Same light check as App.kt's
    // isLightScheme.
    val pageBackground =
        if (getPlatform() == Platform.Desktop) {
            if (isLightTheme) MaterialTheme.colorScheme.surfaceContainer else desktopPanelDark
        } else {
            backgroundColor
        }
    var topHeaderColor by remember {
        mutableStateOf(backgroundColor)
    }
    val animatedColor by animateColorAsState(topHeaderColor, tween(500))
    val mainHomeThumbnail by viewModel.mainHomeThumbnail.collectAsStateWithLifecycle()
    // YouTube's Home backdrop, drawn over the tint taken from the first card's artwork. A response
    // that carries none keeps the tint alone, and a failed load drops the image and its scrim,
    // leaving the tint as it was.
    val headerImage by viewModel.homeBackground.collectAsStateWithLifecycle()
    var headerImageFailed by remember(headerImage) { mutableStateOf(false) }
    val networkLoader = rememberNetworkLoader(HttpClient(getEngine()))
    val dominantColorState =
        rememberDominantColorState(
            defaultColor = backgroundColor,
            defaultOnColor = backgroundColor,
            loader = networkLoader,
        )

    LaunchedEffect(mainHomeThumbnail) {
        mainHomeThumbnail?.let {
            dominantColorState.updateFrom(Url(it))
        }
    }

    LaunchedEffect(dominantColorState, isLightTheme) {
        snapshotFlow { dominantColorState.color }.collect {
            // Light theme: pull the artwork color toward white for a soft pastel header;
            // dark theme keeps the original darkened tone.
            topHeaderColor = if (isLightTheme) lerp(it, Color.White, 0.85f) else it.rgbFactor(0.3f)
        }
    }

    var showReviewDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showRequestShareLyricsPermissions by rememberSaveable {
        mutableStateOf(false)
    }
    var showBlogPromoDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showFootgunsDialog by rememberSaveable {
        mutableStateOf(false)
    }
    // Decided once per launch (saveable, so a rotation does not count as a new launch).
    var promoLaunchDecided by rememberSaveable {
        mutableStateOf(false)
    }
    var promoBanner by remember {
        mutableStateOf<PromoBannerData?>(null)
    }
    // The banner that has gone a moment with nothing keeping it off screen; see where it is drawn.
    var promoClearFor by remember {
        mutableStateOf<PromoBannerData?>(null)
    }

    var topAppBarHeightPx by rememberSaveable {
        mutableIntStateOf(0)
    }

    var moodExpanded by rememberSaveable {
        mutableStateOf(false)
    }
    // Derived, so scrolling recomposes only when the page reaches or leaves its very top.
    val atTop by remember {
        derivedStateOf { scrollState.firstVisibleItemIndex == 0 && scrollState.firstVisibleItemScrollOffset == 0 }
    }
    val hazeState =
        rememberHazeState()
    // The floating chip row refracts the page scrolling under it, so the page is the glass source and
    // the row its sibling (nesting the row inside the source is the RuntimeShader feedback loop).
    val chipBackdrop = rememberBackdrop(MaterialTheme.colorScheme.background)

    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.firstVisibleItemIndex }
            .collect {
                if (it <= 1) {
                    onScrolling.invoke(true)
                } else {
                    onScrolling.invoke(isScrollingUp)
                }
            }
    }

    val onRefresh: () -> Unit = {
        isRefreshing = true
        viewModel.getHomeItemList(params)
        Logger.w("HomeScreen", "onRefresh")
    }
    LaunchedEffect(key1 = reloadDestination) {
        if (reloadDestination == HomeDestination::class) {
            if (scrollState.firstVisibleItemIndex > 1) {
                Logger.w("HomeScreen", "scrollState.firstVisibleItemIndex: ${scrollState.firstVisibleItemIndex}")
                scrollState.animateScrollToItem(0)
                sharedViewModel.reloadDestinationDone()
            } else {
                Logger.w("HomeScreen", "scrollState.firstVisibleItemIndex: ${scrollState.firstVisibleItemIndex}")
                onRefresh.invoke()
            }
        }
    }
    LaunchedEffect(key1 = loading) {
        if (!loading) {
            isRefreshing = false
            sharedViewModel.reloadDestinationDone()
            coroutineScope.launch {
                pullToRefreshState.animateToHidden()
            }
        }
    }
    LaunchedEffect(key1 = homeData) {
        accountShow = homeData.find { it.subtitle == accountInfo?.first } == null
    }
    LaunchedEffect(openAppTime, shareLyricsPermissions) {
        Logger.w("HomeScreen", "openAppTime: $openAppTime, shareLyricsPermissions: $shareLyricsPermissions")
        // RnfMusic: no upstream promo prompts (review, blog, GitHub star, lyrics-sharing request).
        showReviewDialog = false
        showBlogPromoDialog = false
        showFootgunsDialog = false
        showRequestShareLyricsPermissions = false
    }

    val shouldStartPaginate =
        remember {
            derivedStateOf {
                homeListState != ListState.PAGINATION_EXHAUST &&
                    (
                        scrollState.layoutInfo.visibleItemsInfo
                            .lastOrNull()
                            ?.index ?: -9
                    ) >= (scrollState.layoutInfo.totalItemsCount - 1)
            }
        }

    // Keyed on the list size and the loader's state too: with most shelves filtered out the end of the list is
    // already on screen, so "reached the end" never changes and, keyed on that alone, only one page would ever load.
    LaunchedEffect(shouldStartPaginate.value, homeListState, homeData.size) {
        Logger.d("HomeScreen", "shouldStartPaginate: ${shouldStartPaginate.value}")
        Logger.d("HomeScreen", "homeListState: $homeListState")
        Logger.d("HomeScreen", "Continuation: $continuation")
        if (shouldStartPaginate.value && homeListState == ListState.IDLE) {
            viewModel.getContinueHomeItem(
                continuation,
            )
        }
    }

//    if (shouldShowGetDataSyncIdBottomSheet) {
//        GetDataSyncIdBottomSheet(
//            cookie = youTubeCookie,
//            onDismissRequest = {
//                shouldShowGetDataSyncIdBottomSheet = false
//            },
//        )
//    }

    if (showReviewDialog) {
        ReviewDialog(
            onDismissRequest = {
                sharedViewModel.onDoneReview(
                    isDismissOnly = true,
                )
                showReviewDialog = false
            },
            onDoneReview = {
                sharedViewModel.onDoneReview(
                    isDismissOnly = false,
                )
                showReviewDialog = false
            },
        )
    }

    if (showBlogPromoDialog) {
        BlogPromoDialog(
            onDismissRequest = {
                sharedViewModel.putString(BLOG_PROMO_KEY, "true")
                showBlogPromoDialog = false
            },
            onVisitBlog = {
                sharedViewModel.putString(BLOG_PROMO_KEY, "true")
                showBlogPromoDialog = false
            },
        )
    }

    if (showRequestShareLyricsPermissions) {
        ShareSavedLyricsDialog(
            onDismissRequest = {
                showRequestShareLyricsPermissions = false
                sharedViewModel.onDoneReview(
                    isDismissOnly = true,
                )
            },
            onConfirm = { contributor ->
                sharedViewModel.onDoneRequestingShareLyrics(
                    contributor,
                )
            },
        )
    }

    val otherDialogOpen =
        appDialogOpen || showReviewDialog || showRequestShareLyricsPermissions || showBlogPromoDialog ||
            showFootgunsDialog || shouldShowLogInAlert
    // The launch banner, decided once per launch. It waits for Home to settle on its own dialogs (the
    // open count and the lyrics-sharing flag load just after the first frame) and for the update check
    // started at launch, however long that takes, so an update dialog comes first. Then it takes the
    // first banner this version has not shown yet.
    LaunchedEffect(Unit) {
        if (promoLaunchDecided) return@LaunchedEffect
        // Marked at the start, not the end: leaving Home cancels this for good (by then the user is
        // busy elsewhere), and a value written while Home is being left would not be saved.
        promoLaunchDecided = true
        snapshotFlow { openAppTime }.first { it > 0 }
        delay(PROMO_SETTLE_MS)
        sharedViewModel.isCheckingUpdate.first { !it }
        if (userStarted) {
            Logger.i("Promo", "Skipped: the user started before the banner's turn")
            return@LaunchedEffect
        }
        val localTracking = sharedViewModel.getLocalTrackingEnabled().first() == TRUE
        val youTubeLoggedIn = sharedViewModel.getYouTubeLoggedIn().first() == TRUE
        val shown = sharedViewModel.shownPromos()
        val promos = sharedViewModel.cachedPromos().first()
        val eligible =
            eligiblePromos(
                promos,
                VersionManager.getVersionName(),
                language,
                localTracking,
                youTubeLoggedIn,
                os = osRequirementOf(getPlatform().osName()),
            )
        val banner =
            eligible
                .firstOrNull { (promo, _) -> promo.id.orEmpty() !in shown }
                ?.let { (promo, url) -> PromoBannerData(id = promo.id.orEmpty(), imageUrl = url, link = promo.link.orEmpty()) }
        when {
            banner == null ->
                Logger.i(
                    "Promo",
                    "Nothing to show: ${eligible.size} of ${promos.size} banners usable here " +
                        "(local tracking ${if (localTracking) "on" else "off"}, " +
                        "YouTube ${if (youTubeLoggedIn) "signed in" else "signed out"}), " +
                        "already shown in ${VersionManager.getVersionName()}: $shown",
                )

            userStarted -> Logger.i("Promo", "Skipped ${banner.id}: the user started before its turn")

            else -> {
                Logger.i("Promo", "Picked ${banner.id}, waiting for its turn")
                promoBanner = banner
            }
        }
    }
    // Everything that keeps the banner off screen: any other dialog (it waits its turn behind them),
    // Now Playing, and Home not being in front. On Desktop that only asks for a showing window: one
    // opened from a terminal or an IDE may start without focus, and the click that focuses it would
    // count as the user starting, so the banner would never get its turn.
    val homeInFront =
        homeLifecycle.isAtLeast(
            if (getPlatform() == Platform.Desktop) Lifecycle.State.STARTED else Lifecycle.State.RESUMED,
        )
    val promoBlocked = otherDialogOpen || nowPlayingOpen || !homeInFront
    // It draws only once the banner has gone a moment unblocked since it was decided. The wait belongs
    // to that banner, so nothing left over from before it arrived can let it through early: it never
    // flashes in the gap between two dialogs, and the update dialog, raised a frame after its check
    // ends, still gets there first.
    LaunchedEffect(promoBlocked, promoBanner) {
        val banner = promoBanner
        promoClearFor = null
        if (!promoBlocked && banner != null) {
            delay(PROMO_CLEAR_MS)
            promoClearFor = banner
        }
    }
    // Whatever the user starts before the banner's turn puts it off to a later launch, uncounted.
    LaunchedEffect(userStarted) {
        val pending = promoBanner
        if (userStarted && pending != null) {
            Logger.i("Promo", "Put off ${pending.id}: the user started before its turn")
            promoBanner = null
        }
    }
    promoBanner?.takeIf { it == promoClearFor && !promoBlocked }?.let { banner ->
        LaunchedEffect(banner.id) {
            Logger.i("Promo", "On screen: ${banner.id}")
            Telemetry.event("promo", "id" to banner.id, "action" to "shown")
        }
        PromoBanner(
            banner = banner,
            onOpen = {
                Logger.i("Promo", "Opened ${banner.id}: ${banner.link}")
                Telemetry.event("promo", "id" to banner.id, "action" to "opened")
                promoBanner = null
                sharedViewModel.markPromoShown(banner.id)
                val link = banner.link
                when {
                    // The same router as links from the web and the widgets.
                    link.startsWith("rnfmusic://") -> {
                        runCatching { Uri.parse(link) }.getOrNull()?.let {
                            sharedViewModel.setIntent(GenericIntent(data = it))
                        }
                    }

                    // openUrl rather than LocalUriHandler, which throws where no browser answers.
                    link.startsWith("https://", ignoreCase = true) -> {
                        runCatching { openUrl(link) }
                    }
                    // Anything else is a mistake in the config: ignoring it beats crashing on a tap.
                }
            },
            onClose = {
                Logger.i("Promo", "Closed ${banner.id}")
                Telemetry.event("promo", "id" to banner.id, "action" to "closed")
                promoBanner = null
                sharedViewModel.markPromoShown(banner.id)
            },
            // No picture, no banner: closed without counting, so a later launch tries again.
            onFailed = {
                Logger.w("Promo", "Picture failed to load for ${banner.id}; closed without counting it")
                promoBanner = null
            },
        )
    }

    if (shouldShowLogInAlert) {
        var doNotShowAgain by rememberSaveable {
            mutableStateOf(false)
        }
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { viewModel.doneShowLogInAlert() },
        ) {
            val cardShape = RoundedCornerShape(28.dp)
            val connectRed = Color(0xFFE53935)
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(Color(0xFF15151C))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), cardShape)
                        .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painterResource(Res.drawable.ic_youtube_music_wordmark),
                    contentDescription = "YouTube Music",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(40.dp),
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Connect to YouTube",
                    style = typo().titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Connect your YouTube Music account to unlock your playlists, liked songs, and personalized recommendations.",
                    style = typo().bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { doNotShowAgain = !doNotShowAgain }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Checkbox(
                        checked = doNotShowAgain,
                        onCheckedChange = { doNotShowAgain = it },
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(Res.string.do_not_show_again),
                        color = Color.White.copy(alpha = 0.8f),
                        style = typo().bodySmall,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(connectRed, Color(0xFFFF1744))))
                            .clickable {
                                viewModel.doneShowLogInAlert(doNotShowAgain)
                                navController.navigate(LoginDestination)
                            },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Image(
                            painterResource(Res.drawable.ic_youtube_music_mono),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Connect",
                            color = Color.White,
                            style = typo().titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = { viewModel.doneShowLogInAlert(doNotShowAgain) },
                ) {
                    Text("Not now", color = Color.White.copy(alpha = 0.65f))
                }
            }
        }
    }

    var profileMenuOpen by remember { mutableStateOf(false) }
    var showProfileHelp by remember { mutableStateOf(false) }
    var showProfileSwitchAccounts by remember { mutableStateOf(false) }
    var profileAnchorOffset by remember { mutableStateOf<androidx.compose.ui.unit.IntOffset?>(null) }
    val homeProfileVm: ProfileViewModel = koinInject()
    val homeProfilePhoto by homeProfileVm.photo.collectAsStateWithLifecycle()
    val homeChosenName by homeProfileVm.name.collectAsStateWithLifecycle()
    Box {
        PlatformRefreshBox(
            modifier =
                Modifier
                    .then(if (LocalLiquidGlassEnabled.current) Modifier.layerBackdrop(chipBackdrop) else Modifier)
                    .hazeSource(hazeState),
            state = pullToRefreshState,
            onRefresh = onRefresh,
            isRefreshing = isRefreshing,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshing,
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(
                                top =
                                    with(LocalDensity.current) {
                                        topAppBarHeightPx.toDp()
                                    },
                            ),
                    containerColor = PullToRefreshDefaults.indicatorContainerColor,
                    color = PullToRefreshDefaults.indicatorColor,
                    maxDistance = PullToRefreshDefaults.PositionalThreshold,
                )
            },
        ) {
            Crossfade(targetState = loading && !offlineOnly, label = "Home Shimmer") { loading ->
                if (!loading) {
                    if (homeData.isEmpty() || offlineOnly) {
                        OfflineErrorState(
                            offlineOnly = offlineOnly,
                            onRetry = if (offlineOnly) viewModel::turnOffOfflineOnly else onRefresh,
                            onOpenDownloaded = {
                                navController.navigate(
                                    LibraryDynamicPlaylistDestination(
                                        type = LibraryDynamicPlaylistType.Downloaded.toStringParams(),
                                    ),
                                )
                            },
                        )
                        return@Crossfade
                    }
                    LazyColumn(
                        state = scrollState,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Position plus title: unique, and cheap. hashCode() of a whole shelf (every item in it, every
                        // thumbnail) was recomputed for each row on every layout pass while scrolling.
                        itemsIndexed(visibleHomeData, key = { index, item -> "$index:${item.title}" }) { index, item ->
                            Box {
                                if (index == 0) {
                                    Box(
                                        modifier =
                                            Modifier
                                                // matchParentSize, not height(300.dp): 300 is the
                                                // height of this shelf ON A PHONE. On a desktop
                                                // window the first item is taller, the gradient
                                                // stopped mid-item and everything below it fell
                                                // back to the flat background — a hard colour seam
                                                // straight across Home. Sized by the item, the
                                                // bottom scrim always lands on the item's edge.
                                                .matchParentSize()
                                                .then(
                                                    if (nightTheme || retroTheme) Modifier else Modifier.angledGradientBackground(listOf(animatedColor, pageBackground), 25f),
                                                ),
                                    ) {
                                        if (nightTheme) {
                                            NightSkyBackdrop(
                                                topInset = with(LocalDensity.current) { topAppBarHeightPx.toDp() },
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        if (retroTheme) {
                                            RetroVinyl(
                                                topInset = with(LocalDensity.current) { topAppBarHeightPx.toDp() },
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        if (headerImage != null && !headerImageFailed && !nightTheme && !retroTheme) {
                                            AsyncImage(
                                                model =
                                                    ImageRequest
                                                        .Builder(LocalPlatformContext.current)
                                                        .data(headerImage)
                                                        .crossfade(550)
                                                        .build(),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                onError = { headerImageFailed = true },
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            // Always over the image, which can be very bright: a layer of the
                                            // page's own colour tones it down in either theme and fades it
                                            // into the page along the tint's own 25° line, not in a flat
                                            // band at the bottom.
                                            Box(
                                                Modifier
                                                    .fillMaxSize()
                                                    .angledGradientBackground(listOf(pageBackground.copy(alpha = 0.6f), pageBackground), 25f),
                                            )
                                        }
                                        if (!nightTheme && !retroTheme) {
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height(180.dp)
                                                        .align(Alignment.BottomCenter)
                                                        .background(artworkScrimBrush(pageBackground)),
                                            )
                                        }
                                    }
                                }
                                Column {
                                    if (index == 0) {
                                        // The header's own height plus 8dp, so the first row does not sit under
                                        // the chips. The RnfMix / Listening Today tiles live here, inside the
                                        // first item, so the tinted glow behind this item covers them too.
                                        Spacer(
                                            Modifier.height(
                                                with(LocalDensity.current) { topAppBarHeightPx.toDp() } + 8.dp,
                                            ),
                                        )
                                        if (retroTheme) {
                                            RetroHomeHeader(name = greetingName)
                                        }
                                        if (nightTheme) {
                                            NightHomeHeader(
                                                name = greetingName,
                                                onNightMood = { com.rnfverse.rnfmusic.ui.component.NightMoodPanel.visible = true },
                                            )
                                        }
                                        if (com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.homeRnf) {
                                            com.rnfverse.rnfmusic.ui.component.RnfHomeHeader(
                                                onOpenRnfMix = { navController.navigate(com.rnfverse.rnfmusic.ui.navigation.destination.library.RnfMixDestination) },
                                                onOpenAnalytics = { navController.navigate(com.rnfverse.rnfmusic.ui.navigation.destination.home.AnalyticsDestination) },
                                            )
                                        }
                                    }
                                Column(
                                    modifier =
                                        Modifier
                                            .padding(horizontal = 15.dp),
                                ) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (index == 0 && accountInfo != null && accountShow) {
                                        AccountLayout(
                                            accountName = accountInfo?.first ?: "",
                                            url = accountInfo?.second ?: "",
                                        )
                                        Spacer(Modifier.height(8.dp))
                                    }
                                    if (item.title == stringResource(Res.string.quick_picks)) {
                                        AnimatedVisibility(
                                            visible =
                                                homeData.find {
                                                    it.title ==
                                                        stringResource(
                                                            Res.string.quick_picks,
                                                        )
                                                } != null,
                                        ) {
                                            QuickPicks(
                                                homeItem =
                                                    (
                                                        homeData.find {
                                                            it.title ==
                                                                stringResource(
                                                                    Res.string.quick_picks,
                                                                )
                                                        } ?: return@AnimatedVisibility
                                                    ).let { content ->
                                                        content.copy(
                                                            contents =
                                                                content.contents.mapNotNull { ct ->
                                                                    ct?.copy(
                                                                        artists =
                                                                            ct.artists?.let { art ->
                                                                                if (art.size > 1) {
                                                                                    art.dropLast(1)
                                                                                } else {
                                                                                    art
                                                                                }
                                                                            },
                                                                    )
                                                                },
                                                        )
                                                    },
                                                navController = navController,
                                                viewModel = viewModel,
                                            )
                                        }
                                    } else if (item.isPickedForYou()) {
                                        PickedForYouCard(data = item, navController = navController)
                                    } else if (item.isDailyDiscover() || (item.isSongCardShelf() && localShelfKey(item.title) == null)) {
                                        // The big carousel is "Your daily discover"'s look. Recents and the other rows RnfMusic builds
                                        // are plain rows, even when they happen to hold only songs.
                                        HomeDiscoverSection(
                                            data = item,
                                            navController = navController,
                                            homeViewModel = viewModel,
                                        )
                                    } else {
                                        androidx.compose.runtime.CompositionLocalProvider(LocalShowShelfAvatar provides moodActive) {
                                            HomeItem(
                                                navController = navController,
                                                data = item,
                                            )
                                        }
                                    }
                                }
                                }
                            }
                        }
                        item {
                            AnimatedVisibility(
                                homeListState == ListState.PAGINATING,
                                enter = expandVertically() + expandVertically(),
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                CenterLoadingBox(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .height(200.dp),
                                )
                            }
                        }
                        if (homeListState == ListState.PAGINATION_EXHAUST) {
                            item {
                                AnimatedVisibility(
                                    visible = moodMomentAndGenre != null && HomeCustomizeViewModel.isVisible(HomeCustomizeViewModel.KEY_MOODS, hiddenSections, shownSections),
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .padding(horizontal = 15.dp),
                                    ) {
                                        moodMomentAndGenre?.let {
                                            MoodMomentAndGenre(
                                                mood = it,
                                                navController = navController,
                                            )
                                        }
                                    }
                                }
                            }
                            if (HomeCustomizeViewModel.isVisible(HomeCustomizeViewModel.KEY_CHARTS, hiddenSections, shownSections)) item {
                                Column(
                                    Modifier
                                        .padding(vertical = 10.dp)
                                        .padding(horizontal = 15.dp),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    ChartTitle()
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Crossfade(targetState = regionChart) {
                                        if (it != null) {
                                            DropdownButton(
                                                items = CHART_SUPPORTED_COUNTRY.itemsData.toList(),
                                                defaultSelected =
                                                    CHART_SUPPORTED_COUNTRY.itemsData.getOrNull(
                                                        CHART_SUPPORTED_COUNTRY.items.indexOf(it),
                                                    )
                                                        ?: CHART_SUPPORTED_COUNTRY.itemsData[1],
                                            ) {
                                                viewModel.exploreChart(
                                                    CHART_SUPPORTED_COUNTRY.items[
                                                        CHART_SUPPORTED_COUNTRY.itemsData.indexOf(
                                                            it,
                                                        ),
                                                    ],
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Crossfade(
                                        targetState = chartLoading,
                                        label = "Chart",
                                    ) { loading ->
                                        if (!loading) {
                                            chart?.let {
                                                ChartData(
                                                    chart = it,
                                                    navController = navController,
                                                )
                                            }
                                        } else {
                                            CenterLoadingBox(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height(400.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            EndOfPage()
                        }
                    }
                    VerticalScrollBar(
                        scrollState = scrollState,
                        modifier =
                            Modifier.padding(
                                top = with(LocalDensity.current) { topAppBarHeightPx.toDp() },
                                bottom = DesktopMiniPlayerClearance,
                            ),
                    )
                } else {
                    Column {
                        Spacer(
                            Modifier.height(
                                with(LocalDensity.current) {
                                    topAppBarHeightPx.toDp()
                                },
                            ),
                        )
                        HomeShimmer()
                    }
                }
            }
        }
        // Spotify's header: the avatar, the chips and Create on one row, with no app bar. At the
        // top of the page it sits straight on the artwork glow; once the page scrolls under it, the blurred
        // bar fades in behind it.
        AnimatedContent(
            targetState = atTop,
            transitionSpec = {
                fadeIn(tween(300)).togetherWith(fadeOut(tween(300)))
            },
        ) { target ->
            Column(
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .then(
                            if (target) {
                                Modifier.background(Color.Transparent)
                            } else {
                                if (LocalLiquidGlassEnabled.current) {
                                    Modifier.hazeBlur(HazeInput.Sources(hazeState), ultraThinBarStyle())
                                } else {
                                    Modifier.background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                                }
                            },
                        ).onGloballyPositioned { coordinates ->
                            topAppBarHeightPx = coordinates.size.height
                        },
            ) {
                Spacer(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.statusBars,
                            ),
                )
                // The avatar stays put and the chips scroll only to its right, clipped there instead of
                // passing over it, each end faded while chips wait past that edge. On a phone held
                // upright Create rides at the end of the chip row: the row is at least as wide as its
                // strip, so at rest Create sits at the right edge, and a Mood that opens wide pushes it
                // along instead of sliding under it. On Desktop and in landscape Create stays put at the
                // right edge, like the avatar.
                val createPinned = getPlatform() == Platform.Desktop || getScreenSizeInfo().let { it.wDP >= it.hDP }
                val chipHeadFade by animateFloatAsState(if (chipRowState.canScrollBackward) 1f else 0f)
                val chipTailFade by animateFloatAsState(if (chipRowState.canScrollForward) 1f else 0f)
                // Notifications moved into the avatar menu, Listen Together into the Create sheet.
                val createActions: @Composable () -> Unit = {
                    CreateActions(
                        backdrop = chipBackdrop,
                        navController = navController,
                        onSettings = { navController.navigate(SettingsDestination) },
                    )
                }
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .padding(start = 16.dp, end = 8.dp)
                            .onGloballyPositioned { coords ->
                                val pos = coords.localToWindow(androidx.compose.ui.geometry.Offset.Zero)
                                profileAnchorOffset =
                                    androidx.compose.ui.unit.IntOffset(
                                        pos.x.toInt(),
                                        (pos.y + coords.size.height).toInt(),
                                    )
                            },
                    ) {
                        HomeAccountButton(
                            accountName = accountInfo?.first,
                            thumbnailUrl = accountInfo?.second,
                            navController = navController,
                            onOpenMenu = { profileMenuOpen = true },
                            onOpenSwitchAccounts = { showProfileSwitchAccounts = true },
                        )
                    }
                    BoxWithConstraints(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxHeight()
                                    .chipStripEdgeFades(32.dp, start = { chipHeadFade }, end = { chipTailFade })
                                    .mouseDragScroll(chipRowState)
                                    .horizontalScroll(chipRowState)
                                    .widthIn(min = maxWidth)
                                    .padding(end = if (createPinned) 0.dp else 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Chip(
                                    isAnimated = loading,
                                    isSelected = params == null && !moodExpanded,
                                    text = stringResource(Res.string.all),
                                    backdrop = chipBackdrop,
                                ) {
                                    moodExpanded = false
                                    viewModel.setParams(null)
                                }
                                ExpandableChip(
                                    text = stringResource(Res.string.mood),
                                    options = homeMoods.map { stringResource(it.first) },
                                    selectedIndex = homeMoods.indexOfFirst { it.second == params }.takeIf { it >= 0 },
                                    expanded = moodExpanded,
                                    onExpandedChange = { moodExpanded = it },
                                    onSelect = { index ->
                                        moodExpanded = false
                                        viewModel.setParams(homeMoods[index].second)
                                    },
                                    isAnimated = loading,
                                    backdrop = chipBackdrop,
                                )
                            }
                            if (!createPinned) {
                                Box(Modifier.padding(start = 8.dp)) { createActions() }
                            }
                        }
                    }
                    if (createPinned) {
                        Box(Modifier.padding(start = 8.dp, end = 16.dp)) { createActions() }
                    }
                }
            }
        }
        if (profileMenuOpen) {
            val signedIn = !accountInfo?.first.isNullOrBlank()
            val displayName = homeChosenName.ifBlank { if (signedIn) accountInfo?.first.orEmpty() else stringResource(Res.string.guest) }
            val hour = remember { now().time.hour }
            val greeting =
                stringResource(
                    when (hour) {
                        in 6..12 -> Res.string.good_morning
                        in 13..17 -> Res.string.good_afternoon
                        in 18..23 -> Res.string.good_evening
                        else -> Res.string.good_night
                    },
                )
            val popScale = remember { androidx.compose.animation.core.Animatable(0.84f) }
            val popAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.coroutineScope {
                    launch { popScale.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.56f, stiffness = 460f)) }
                    launch { popAlpha.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 520f)) }
                }
            }
            // Transparent outside tap catcher — zero blur and zero dim on the page behind.
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = { profileMenuOpen = false },
                    ),
            )
            val menuShape = RoundedCornerShape(24.dp)
            Column(
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(start = 16.dp, top = 56.dp)
                        .widthIn(min = 240.dp, max = 280.dp)
                        .graphicsLayer {
                            scaleX = popScale.value
                            scaleY = popScale.value
                            alpha = popAlpha.value
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.1f, 0f)
                        }.clip(menuShape)
                        .then(
                            if (LocalLiquidGlassEnabled.current) {
                                Modifier
                                    // Slight frosted blur strictly inside the dropdown card background only.
                                    .hazeBlur(HazeInput.Sources(hazeState), barBlurStyle(Color(0xFF141520), 0.36f))
                                    .background(Color(0xFF141520).copy(alpha = 0.52f))
                            } else {
                                Modifier.background(Color(0xFF181922))
                            },
                        )
                        .border(
                            1.2.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.12f),
                                    Color.White.copy(alpha = 0.28f),
                                ),
                            ),
                            menuShape,
                        ).clickable(enabled = false) {}
                        .padding(vertical = 10.dp),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                profileMenuOpen = false
                                showProfileSwitchAccounts = true
                            }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AccountAvatar(
                        signedIn = signedIn,
                        thumbnailUrl = accountInfo?.second,
                        profilePhoto = homeProfilePhoto,
                        size = 40.dp,
                        contentDescription = null,
                    )
                    Column(Modifier.weight(1f)) {
                        Text(text = displayName, style = typo().titleSmall, color = Color.White, maxLines = 1)
                        Text(text = greeting, style = typo().bodySmall, color = Color.White.copy(alpha = 0.68f))
                    }
                    Icon(
                        imageVector = RnfIcons.ArrowForwardIos,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp),
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.16f)),
                )
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                profileMenuOpen = false
                                navController.navigate(NotificationDestination)
                            }.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(RnfIcons.Notifications, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Text(stringResource(Res.string.notification), style = typo().bodyMedium, color = Color.White)
                }
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                profileMenuOpen = false
                                showProfileHelp = true
                            }.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(RnfIcons.Help, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Text(stringResource(Res.string.help_and_feedback), style = typo().bodyMedium, color = Color.White)
                }
                if (!signedIn) {
                    Button(
                        onClick = {
                            profileMenuOpen = false
                            navController.navigate(LoginDestination)
                        },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(stringResource(Res.string.log_in_to_YouTube), color = LocalContentColor.current)
                    }
                }
            }
        }
        if (showProfileHelp) HelpFeedbackSheet(onDismiss = { showProfileHelp = false })
        val profileSignedIn = !accountInfo?.first.isNullOrBlank()
        val profileDisplayName = homeChosenName.ifBlank { if (profileSignedIn) accountInfo?.first.orEmpty() else stringResource(Res.string.guest) }
        SwitchAccountsDropdown(
            expanded = showProfileSwitchAccounts,
            activeDisplayName = profileDisplayName,
            activePhoto = homeProfilePhoto,
            anchorOffset = profileAnchorOffset,
            onDismiss = { showProfileSwitchAccounts = false },
            onManageAccounts = { navController.navigate(ProfileDestination) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTopAppBar(
    navController: NavController,
    backdrop: PlatformBackdrop,
) {
    val hour =
        remember {
            val date = now().time
            date.hour
        }
    TopAppBar(
        windowInsets =
            TopAppBarDefaults.windowInsets.exclude(
                TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Start),
            ),
        title = {
            Column {
                Text(
                    text = stringResource(Res.string.app_name),
                    style = typo().titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                Text(
                    text =
                        when (hour) {
                            in 6..12 -> {
                                stringResource(Res.string.good_morning)
                            }

                            in 13..17 -> {
                                stringResource(Res.string.good_afternoon)
                            }

                            in 18..23 -> {
                                stringResource(Res.string.good_evening)
                            }

                            else -> {
                                stringResource(Res.string.good_night)
                            }
                        },
                    style = typo().bodySmall,
                )
            }
        },
        actions = {
            RippleIconButton(imageVector = RnfIcons.Notifications, tint = MaterialTheme.colorScheme.onBackground) {
                navController.navigate(NotificationDestination)
            }
            RippleIconButton(imageVector = RnfIcons.History, tint = MaterialTheme.colorScheme.onBackground) {
                navController.navigate(RecentlySongsDestination)
            }
            // Fourth button, immediately before Settings — the position the design canvas fixes.
            RippleIconButton(imageVector = RnfIcons.Settings, tint = MaterialTheme.colorScheme.onBackground) {
                navController.navigate(SettingsDestination)
            }
        },
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
            ),
    )
}

@Composable
fun AccountLayout(
    accountName: String,
    url: String,
) {
    Column {
        Text(
            text = stringResource(Res.string.welcome_back),
            style = typo().bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 3.dp),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp),
        ) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(url)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(url)
                        .crossfade(true)
                        .build(),
                placeholder = rememberHolderPainter(),
                error = rememberHolderPainter(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .size(40.dp)
                        .clip(
                            CircleShape,
                        ),
            )
            Text(
                text = accountName,
                style = typo().headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier =
                    Modifier
                        .padding(start = 8.dp),
            )
        }
    }
}

// Portrait fills the width with one column (the next one peeking in). On a landscape window that one
// column stretched across the whole screen, so every row there is capped instead.
/**
 * The avatar at the start of Home's header. It opens a menu: the picture and name at the top open
 * the Profile page, then come Notifications, and signed out there is a YouTube log-in button. The
 * avatar shows the photo chosen on the Profile page, else the YouTube account's picture when signed
 * in, else a person glyph.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeAccountButton(
    accountName: String?,
    thumbnailUrl: String?,
    navController: NavController,
    onOpenMenu: () -> Unit,
    onOpenSwitchAccounts: () -> Unit,
    profileViewModel: ProfileViewModel = koinInject(),
) {
    val profilePhoto by profileViewModel.photo.collectAsStateWithLifecycle()
    val chosenName by profileViewModel.name.collectAsStateWithLifecycle()
    // Sign-out blanks the stored account name, so a blank name is the signed-out state.
    val signedIn = !accountName.isNullOrBlank()
    val displayName = chosenName.ifBlank { if (signedIn) accountName.orEmpty() else stringResource(Res.string.guest) }
    Box {
        AccountAvatar(
            signedIn = signedIn,
            thumbnailUrl = thumbnailUrl,
            profilePhoto = profilePhoto,
            // The Create pill's height, as Apple sizes an avatar like the glass buttons beside it.
            size = 44.dp,
            contentDescription = displayName,
            modifier =
                Modifier.combinedClickable(
                    onClick = onOpenMenu,
                    onLongClick = onOpenSwitchAccounts,
                    onDoubleClick = {
                        val vault = com.rnfverse.rnfmusic.auth.AccountVaultBridge.controller
                        val list = vault?.accounts?.value.orEmpty()
                        if (vault != null && list.size > 1) {
                            val idx = list.indexOfFirst { it.isCurrent }.coerceAtLeast(0)
                            val next = list[(idx + 1) % list.size]
                            if (next.id != list[idx].id) vault.switchTo(next.id)
                        } else {
                            onOpenSwitchAccounts()
                        }
                    },
                ),
        )
    }
}

@Composable
private fun AccountAvatar(
    signedIn: Boolean,
    thumbnailUrl: String?,
    profilePhoto: String,
    size: Dp,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    // A photo chosen on the Profile page wins over the YouTube account's picture.
    if (profilePhoto.isNotBlank()) {
        ProfileAvatar(photo = profilePhoto, size = size, modifier = modifier)
        return
    }
    val avatarModifier =
        Modifier
            .size(size)
            .clip(CircleShape)
            .then(modifier)
    if (signedIn && !thumbnailUrl.isNullOrBlank()) {
        AsyncImage(
            model =
                ImageRequest
                    .Builder(LocalPlatformContext.current)
                    .data(thumbnailUrl)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .diskCacheKey(thumbnailUrl)
                    .crossfade(true)
                    .build(),
            placeholder = rememberHolderPainter(),
            error = rememberHolderPainter(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = avatarModifier,
        )
    } else {
        Box(
            modifier = avatarModifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = RnfIcons.Person,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size * 0.6f),
            )
        }
    }
}

// Portrait fills the width with one column (the next one peeking in). On a landscape window that one
// column stretched across the whole screen, so every row there is capped instead.
private val LandscapeGridItemMaxWidth = 400.dp

// A card shelf of songs only that leads to no page of its own ("Your daily discover"). List shelves
// (Quick picks, Heard in Shorts) carry itemsPerColumn and keep their own look; a shelf with a More
// page (Listen again can be all songs) keeps its cards; videos draw as wide cards, so never match.
private fun HomeItem.isSongCardShelf(): Boolean =
    itemsPerColumn == null &&
        moreEndpoint == null &&
        contents.isNotEmpty() &&
        contents.all { it != null && !it.videoId.isNullOrEmpty() && it.homeCardAspectRatio() == 1f }

@ExperimentalFoundationApi
@Composable
fun QuickPicks(
    homeItem: HomeItem,
    navController: NavController,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val lazyListState = rememberLazyGridState()
    val snapperFlingBehavior = rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyGridState = lazyListState, snapPosition = SnapPosition.Start))
    val isPortrait = getScreenSizeInfo().let { it.wDP < it.hDP }
    val density = LocalDensity.current
    var widthDp by remember {
        mutableStateOf(0.dp)
    }
    var bottomSheetShow by remember { mutableStateOf(false) }
    var track by remember { mutableStateOf<Track?>(null) }

    if (bottomSheetShow) {
        NowPlayingBottomSheet(
            onDismiss = { bottomSheetShow = false },
            song = track?.toSongEntity(),
            navController = navController,
        )
    }

    // Quick picks draws its own header, and its 8dp around the block and 5dp around the title are
    // gaps no other shelf has: on Android they stood it 8dp further off the shelf above than the rest.
    val compact = getPlatform() == Platform.Android
    Column(
        Modifier
            .padding(vertical = if (compact) 0.dp else 8.dp)
            .onGloballyPositioned { coordinates ->
                with(density) {
                    widthDp = (coordinates.size.width).toDp()
                }
            },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.let_s_start_with_a_radio),
                    style = typo().bodySmall,
                )
                Text(
                    text = stringResource(Res.string.quick_picks),
                    style = typo().headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (compact) 0.dp else 5.dp),
                )
            }
            if (homeItem.playAllEndpoint != null) {
                TextButton(
                    onClick = { viewModel.playAll(homeItem) },
                    colors =
                        ButtonDefaults
                            .textButtonColors()
                            .copy(contentColor = MaterialTheme.colorScheme.onSurface),
                ) {
                    Text(stringResource(Res.string.play_all), style = typo().bodySmall)
                }
            }
        }
        LazyHorizontalGrid(
            rows = GridCells.Fixed(4),
            modifier = Modifier.height(256.dp),
            state = lazyListState,
            flingBehavior = snapperFlingBehavior,
        ) {
            // The key is an id plus the position, never hashCode(): that walks the whole item on every pass
            // and gives two empty entries the same key.
            items(
                count = homeItem.contents.size,
                key = { index ->
                    val c = homeItem.contents[index]
                    "${c?.videoId ?: c?.playlistId ?: c?.browseId ?: c?.title.orEmpty()}#$index"
                },
            ) { index ->
                val it = homeItem.contents[index]
                if (it != null) {
                    QuickPicksItem(
                        onClick = {
                            val firstQueue: Track = it.toTrack()
                            viewModel.setQueueData(
                                QueueData.Data(
                                    listTracks = arrayListOf(firstQueue),
                                    firstPlayedTrack = firstQueue,
                                    playlistId = "RDAMVM${it.videoId}",
                                    playlistName = "\"${it.title}\" Radio",
                                    playlistType = PlaylistType.RADIO,
                                    continuation = null,
                                ),
                            )
                            viewModel.loadMediaItem(
                                firstQueue,
                                type = Config.SONG_CLICK,
                            )
                        },
                        onLongClick = {
                            track = it.toTrack()
                            bottomSheetShow = true
                        },
                        data = it,
                        widthDp = if (isPortrait) widthDp else minOf(widthDp, LandscapeGridItemMaxWidth + 30.dp),
                    )
                }
            }
        }
        HorizontalScrollBar(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            scrollState = lazyListState,
            flingBehavior = snapperFlingBehavior,
        )
    }
}

@Composable
fun MoodMomentAndGenre(
    mood: Mood,
    navController: NavController,
) {
    Column(
        Modifier
            .padding(vertical = 8.dp),
    ) {
        Text(
            text = stringResource(Res.string.let_s_pick_a_playlist_for_you),
            style = typo().bodyMedium,
        )
        // One block per section YouTube returned, headed by ITS OWN title. Hard-coding
        // "Moods & moment" / "Genre" here (and reading mood.moodsMoments / mood.genres by
        // index) mislabelled every row as soon as a signed-in account got an extra
        // "For you" section, and hid the real Genres section altogether.
        mood.sections.forEach { section ->
            val gridState = rememberLazyGridState()
            val flingBehavior = rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyGridState = gridState))
            Text(
                text = section.title,
                style = typo().headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
            )
            LazyHorizontalGrid(
                rows = GridCells.Fixed(3),
                modifier = Modifier.height(210.dp),
                state = gridState,
                flingBehavior = flingBehavior,
            ) {
                items(
                    count = section.items.size,
                    key = { index -> "${section.items[index].params}#$index" },
                ) { index ->
                    val item = section.items[index]
                    MoodMomentAndGenreHomeItem(
                        title = item.title,
                        stripeColor = item.stripeColor,
                    ) {
                        navController.navigate(
                            MoodDestination(
                                item.params,
                            ),
                        )
                    }
                }
            }
            HorizontalScrollBar(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                scrollState = gridState,
                flingBehavior = flingBehavior,
            )
        }
    }
}

@Composable
fun ChartTitle() {
    Column {
        Text(
            text = stringResource(Res.string.what_is_best_choice_today),
            style = typo().bodyMedium,
        )
        Text(
            text = stringResource(Res.string.chart),
            style = typo().headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
        )
    }
}

@Composable
fun ChartData(
    chart: Chart,
    navController: NavController,
) {
    var gridWidthDp by remember {
        mutableStateOf(0.dp)
    }
    val density = LocalDensity.current

    val lazyListState2 = rememberLazyGridState()
    val snapperFlingBehavior2 = rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyGridState = lazyListState2))
    val isPortrait = getScreenSizeInfo().let { it.wDP < it.hDP }

    Column(
        Modifier.onGloballyPositioned { coordinates ->
            with(density) {
                gridWidthDp = (coordinates.size.width).toDp()
            }
        },
    ) {
        chart.listChartItem.forEach { item ->
            Text(
                text = item.title,
                style = typo().headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
            )
            val lazyListState = rememberLazyListState()
            val snapperFlingBehavior = rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyListState = lazyListState))
            LazyRow(flingBehavior = snapperFlingBehavior) {
                items(item.playlists.size, key = { index ->
                    val data = item.playlists[index]
                    data.id + data.title + index
                }) {
                    HomeItemContentPlaylist(
                        onClick = {
                            navController.navigate(
                                PlaylistDestination(
                                    playlistId = item.playlists[it].id,
                                    isYourYouTubePlaylist = false,
                                ),
                            )
                        },
                        data = item.playlists[it],
                    )
                }
            }
        }
        Text(
            text = stringResource(Res.string.top_artists),
            style = typo().headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
        )
        LazyHorizontalGrid(
            rows = GridCells.Fixed(3),
            modifier = Modifier.height(240.dp),
            state = lazyListState2,
            flingBehavior = snapperFlingBehavior2,
        ) {
            items(chart.artists.itemArtists.size, key = { index ->
                val item = chart.artists.itemArtists[index]
                item.title + item.browseId + index
            }) {
                val data = chart.artists.itemArtists[it]
                ItemArtistChart(
                    onClick = {
                        navController.navigate(
                            ArtistDestination(
                                channelId = data.browseId,
                            ),
                        )
                    },
                    data = data,
                    widthDp = if (isPortrait) gridWidthDp else minOf(gridWidthDp, LandscapeGridItemMaxWidth),
                )
            }
        }
        HorizontalScrollBar(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            scrollState = lazyListState2,
            flingBehavior = snapperFlingBehavior2,
        )
        // Ranked podcast shows, laid out exactly like the artist chart above.
        chart.podcasts?.let { podcasts ->
            Text(
                text = podcasts.title,
                style = typo().headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
            )
            val podcastGridState = rememberLazyGridState()
            val podcastFlingBehavior = rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyGridState = podcastGridState))
            LazyHorizontalGrid(
                rows = GridCells.Fixed(3),
                modifier = Modifier.height(240.dp),
                state = podcastGridState,
                flingBehavior = podcastFlingBehavior,
            ) {
                items(podcasts.shows.size, key = { index -> podcasts.shows[index].browseId + index }) {
                    val data = podcasts.shows[it]
                    ItemArtistChart(
                        onClick = { navController.navigate(PodcastDestination(podcastId = data.browseId)) },
                        data = data,
                        widthDp = if (isPortrait) gridWidthDp else minOf(gridWidthDp, LandscapeGridItemMaxWidth),
                        thumbnailShape = ArtworkShape,
                        subtitle = data.subscribers,
                    )
                }
            }
            HorizontalScrollBar(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                scrollState = podcastGridState,
                flingBehavior = podcastFlingBehavior,
            )
        }
    }
}