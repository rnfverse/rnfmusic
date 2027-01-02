package com.rnfverse.rnfmusic

import com.rnfverse.rnfmusic.ui.navigation.destination.login.LoginDestination
import kotlinx.coroutines.delay
import com.rnfverse.rnfmusic.ui.component.NightModeSheet
import com.rnfverse.rnfmusic.ui.component.NightMoodPanel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import com.rnfverse.common.LibraryChipType
import com.rnfverse.domain.data.player.GenericMediaItem
import com.rnfverse.domain.manager.DataStoreManager
import com.rnfverse.domain.manager.DataStoreManager.Values.TRUE
import com.rnfverse.logger.Logger
import com.rnfverse.rnfmusic.expect.Orientation
import com.rnfverse.rnfmusic.expect.currentOrientation
import com.rnfverse.rnfmusic.expect.openUrl
import com.rnfverse.rnfmusic.expect.ui.LocalAppWindowHeight
import com.rnfverse.rnfmusic.expect.ui.layerBackdrop
import com.rnfverse.rnfmusic.expect.ui.LocalAppBackdrop
import com.rnfverse.rnfmusic.expect.ui.rememberBackdrop
import com.rnfverse.rnfmusic.extension.copy
import com.rnfverse.rnfmusic.ui.component.AppBottomNavigationBar
import com.rnfverse.rnfmusic.ui.component.AppNavigationRail
import com.rnfverse.rnfmusic.ui.component.DesktopSidebar
import com.rnfverse.rnfmusic.ui.component.LiquidGlassAppBottomNavigationBar
import com.rnfverse.rnfmusic.ui.component.LiquidGlassLook
import com.rnfverse.rnfmusic.ui.component.LocalAppDialogOpen
import com.rnfverse.rnfmusic.ui.component.LocalNowPlayingOpen
import com.rnfverse.rnfmusic.ui.component.LocalUserStarted
import com.rnfverse.rnfmusic.ui.icon.ArrowForwardIos
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.navigation.destination.home.AnalyticsDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.HomeDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.NotificationDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.WrappedDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.library.LibraryDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.library.MixForYouDestination
import com.rnfverse.rnfmusic.viewModel.DockCustomizeViewModel
import com.rnfverse.rnfmusic.viewModel.OnboardingViewModel
import com.rnfverse.rnfmusic.ui.screen.onboarding.OnboardingFlow
import com.rnfverse.rnfmusic.ui.component.RnfDock
import org.koin.compose.viewmodel.koinViewModel
import com.rnfverse.rnfmusic.ui.navigation.destination.list.AlbumDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.list.ArtistDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.list.PlaylistDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.player.FullscreenDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.search.SearchDestination
import com.rnfverse.rnfmusic.ui.navigation.graph.AppNavigationGraph
import com.rnfverse.rnfmusic.ui.screen.MiniPlayer
import com.rnfverse.rnfmusic.ui.screen.other.UnofficialBuildScreen
import com.rnfverse.rnfmusic.ui.screen.player.NowPlayingScreen
import com.rnfverse.rnfmusic.ui.screen.player.NowPlayingScreenContent
import com.rnfverse.rnfmusic.ui.theme.AppTheme
import com.rnfverse.rnfmusic.ui.theme.ForceDarkContent
import com.rnfverse.rnfmusic.ui.theme.TextSize
import com.rnfverse.rnfmusic.ui.theme.desktopPanelDark
import com.rnfverse.rnfmusic.ui.theme.desktopWindowDark
import com.rnfverse.rnfmusic.ui.theme.desktopWindowLight
import com.rnfverse.rnfmusic.ui.theme.fontFamily
import com.rnfverse.rnfmusic.ui.theme.parseThemeColorHex
import com.rnfverse.rnfmusic.ui.theme.scaledSp
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.utils.VersionManager
import com.rnfverse.rnfmusic.utils.usageScreenName
import com.rnfverse.domain.utils.Telemetry
import androidx.navigation.toRoute
import com.rnfverse.rnfmusic.utils.isAppLinkAvailable
import com.rnfverse.rnfmusic.utils.libraryTabOf
import com.rnfverse.rnfmusic.viewModel.SharedViewModel
import kotlinx.coroutines.flow.firstOrNull
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownTypography
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.cancel
import rnfmusic.composeapp.generated.resources.do_not_show_again
import rnfmusic.composeapp.generated.resources.download
import rnfmusic.composeapp.generated.resources.good_night
import rnfmusic.composeapp.generated.resources.notification
import rnfmusic.composeapp.generated.resources.settings
import rnfmusic.composeapp.generated.resources.sleep_timer_off
import rnfmusic.composeapp.generated.resources.this_app_needs_to_access_your_notification
import rnfmusic.composeapp.generated.resources.this_link_is_not_supported
import rnfmusic.composeapp.generated.resources.unknown
import rnfmusic.composeapp.generated.resources.update_available
import rnfmusic.composeapp.generated.resources.update_message
import rnfmusic.composeapp.generated.resources.yes
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class, ExperimentalFoundationApi::class)
@Composable
fun App(
    viewModel: SharedViewModel = koinInject(),
    showDesktopNotificationPermissionDialog: Boolean = false,
    onDismissDesktopNotificationPermissionDialog: (doNotShowAgain: Boolean) -> Unit = {},
    onOpenDesktopNotificationSettings: (doNotShowAgain: Boolean) -> Unit = {},
    // The gap above the Desktop panels. macOS passes 0 while its system title bar shows: the bar
    // already leaves room above the panels, and 8dp more under it put twice the space below the
    // title as above it.
    desktopPanelTop: Dp = 8.dp,
) {
    val windowSize = currentWindowAdaptiveInfo().windowSizeClass
    val navController = rememberNavController()
    val isDesktopShell = getPlatform() == Platform.Desktop

    val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    val nowPlayingData by viewModel.nowPlayingState.collectAsStateWithLifecycle()
    val updateData by viewModel.updateResponse.collectAsStateWithLifecycle()
    val intent by viewModel.intent.collectAsStateWithLifecycle()
    val showNotificationPermissionDialog by viewModel.showNotificationPermissionDialog.collectAsStateWithLifecycle()

    val isLiquidGlassEnabled by viewModel.getEnableLiquidGlass().collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val titleMarquee by viewModel.getTitleMarquee().collectAsStateWithLifecycle(true)
    val liquidGlassTint by viewModel.getLiquidGlassTint().collectAsStateWithLifecycle(LiquidGlassLook.DEFAULT)
    // Keyed on the stored value only: the Settings slider writes LiquidGlassLook live while dragged,
    // and an App recomposition meanwhile must not snap it back to what is stored.
    LaunchedEffect(liquidGlassTint) { LiquidGlassLook.tint = liquidGlassTint }
    val appDataStore: DataStoreManager = koinInject()
    val savedNavRound by appDataStore.getString(com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.NAV_BAR_ROUNDNESS_KEY).collectAsStateWithLifecycle(null)
    val savedMiniRound by appDataStore.getString(com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.MINI_PLAYER_ROUNDNESS_KEY).collectAsStateWithLifecycle(null)
    val savedLibraryGrid by appDataStore.getString(com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.LIBRARY_GRID_MODE_KEY).collectAsStateWithLifecycle(null)
    val savedDynamicLibrary by appDataStore.getString(com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.DYNAMIC_LIBRARY_KEY).collectAsStateWithLifecycle(null)
    LaunchedEffect(savedNavRound) {
        savedNavRound?.toFloatOrNull()?.takeIf { it.isFinite() }?.let {
            com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.navBarRoundness = it.coerceIn(0f, 1f)
        }
    }
    LaunchedEffect(savedMiniRound) {
        savedMiniRound?.toFloatOrNull()?.takeIf { it.isFinite() }?.let {
            com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.miniPlayerRoundness = it.coerceIn(0f, 1f)
        }
    }
    LaunchedEffect(savedLibraryGrid) {
        savedLibraryGrid?.let {
            com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.libraryGridMode = it != DataStoreManager.FALSE
        }
    }
    LaunchedEffect(savedDynamicLibrary) {
        savedDynamicLibrary?.let {
            com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.dynamicLibrary = it != DataStoreManager.FALSE
        }
    }
    // Automatically restore cloud library, settings, and profile the instant a user signs in to RnfMusic.
    val cloudLibrary: com.rnfverse.domain.repository.CloudLibraryRepository = koinInject()
    val signedInRnfUser by com.rnfverse.rnfmusic.auth.AuthBridge.user.collectAsStateWithLifecycle()
    LaunchedEffect(signedInRnfUser?.email, signedInRnfUser?.photoUrl, signedInRnfUser?.name) {
        val currentUser = signedInRnfUser
        val vault = com.rnfverse.rnfmusic.auth.AccountVaultBridge.controller
        vault?.syncActiveUser(currentUser)
        if (currentUser == null) return@LaunchedEffect
        // Guard against global Firebase Auth leaking another account's name/photo into Guest or another slot.
        if (vault?.isCurrentGuest() == true || vault?.isEmailAlreadyLoggedIn(currentUser.email) == true) return@LaunchedEffect
        val currentSlotEmail = vault?.accounts?.value?.firstOrNull { it.isCurrent }?.email.orEmpty()
        if (currentSlotEmail.isNotBlank() && !currentSlotEmail.equals(currentUser.email, ignoreCase = true)) {
            return@LaunchedEffect
        }
        // Auto-fill name & profile picture from Google (or Firebase profile) when this account slot is still blank.
        val existingName = appDataStore.getString("profile_name").firstOrNull().orEmpty()
        if (existingName.isBlank() && currentUser.name.isNotBlank()) {
            appDataStore.putString("profile_name", currentUser.name)
            vault?.updateActiveProfile(name = currentUser.name)
        }
        val existingPhoto = appDataStore.getString("profile_photo").firstOrNull().orEmpty()
        if (existingPhoto.isBlank() && currentUser.photoUrl.isNotBlank()) {
            appDataStore.putString("profile_photo", currentUser.photoUrl)
            vault?.updateActiveProfile(photoPath = currentUser.photoUrl)
        }
        val store = com.rnfverse.rnfmusic.auth.CloudBridge.store ?: return@LaunchedEffect
        val uid = store.userId() ?: return@LaunchedEffect
        // If user just restored a backup and chose "Sync later", do not auto-overwrite it on login/open.
        val syncPaused = appDataStore.getString("auto_sync_paused").firstOrNull() == "1"
        if (!syncPaused) {
            runCatching {
                store.read("users/$uid/data/library")?.let { saved ->
                    cloudLibrary.mergeLibrary(saved, restoreSettings = true)
                }
            }
            if (existingPhoto.isBlank()) {
                runCatching {
                    store.read("users/$uid/data/profile_photo")?.takeIf { it.isNotBlank() }?.let { base64 ->
                        com.rnfverse.rnfmusic.auth.CloudBridge.importProfilePhoto?.invoke(base64)
                    }
                }
            }
        }
    }

    // Sync admin-authored Firestore announcements into the Notifications page (Android & Desktop).
    val announcementsRepo = koinInject<com.rnfverse.domain.repository.CommonRepository>()
    LaunchedEffect(Unit) {
        if (!com.rnfverse.ktorext.network.AppNetwork.current.offlineOnly) {
            runCatching {
                com.rnfverse.rnfmusic.notifications.syncFirestoreAnnouncements(announcementsRepo)
            }
        }
    }

    // Anonymous batched Global Stats (total listening time, Top 100 songs, Top artists, peak hours, region, live presence).
    val statsSongRepo = koinInject<com.rnfverse.domain.repository.SongRepository>()
    val statsArtistRepo = koinInject<com.rnfverse.domain.repository.ArtistRepository>()
    LaunchedEffect(Unit) {
        val pref = appDataStore.getString("global_stats_enabled").firstOrNull()
        com.rnfverse.rnfmusic.analytics.GlobalStatsBridge.enabled = pref != "0"
        com.rnfverse.rnfmusic.analytics.GlobalStatsBridge.regionCode = appDataStore.location.firstOrNull()
        com.rnfverse.rnfmusic.analytics.GlobalStatsBridge.attach(statsSongRepo, statsArtistRepo)
        // Warm the in-memory Global Top 100 rank cache once so Now Playing can display rank pills immediately.
        if (!com.rnfverse.ktorext.network.AppNetwork.current.offlineOnly) {
            runCatching { com.rnfverse.rnfmusic.analytics.GlobalStatsBridge.fetchTopStats(songLimit = 100, artistLimit = 1) }
        }
        var tick = 0
        while (true) {
            if (!com.rnfverse.ktorext.network.AppNetwork.current.offlineOnly) {
                // Anonymous live listener heartbeat every 5 min; batch flush every 15 min.
                runCatching { com.rnfverse.rnfmusic.analytics.GlobalStatsBridge.sendPresenceHeartbeat() }
                if (tick > 0 && tick % 3 == 0) {
                    runCatching { com.rnfverse.rnfmusic.analytics.GlobalStatsBridge.flushNow() }
                }
            }
            tick++
            kotlinx.coroutines.delay(5 * 60_000L)
        }
    }
    // 1-minute auto-sync loop while app is open (atomically replaces the old cloud backup after writing the new one).
    val autoSyncPaused by appDataStore.getString("auto_sync_paused").collectAsStateWithLifecycle(null)
    val pendingBackupSyncPrompt by appDataStore.getString("pending_backup_sync_prompt").collectAsStateWithLifecycle(null)
    var showBackupSyncDialog by remember { mutableStateOf(false) }
    LaunchedEffect(pendingBackupSyncPrompt, signedInRnfUser?.email) {
        if (pendingBackupSyncPrompt == "1" && signedInRnfUser != null) {
            showBackupSyncDialog = true
        }
    }
    LaunchedEffect(signedInRnfUser?.email, autoSyncPaused) {
        if (signedInRnfUser == null || autoSyncPaused == "1") return@LaunchedEffect
        val vault = com.rnfverse.rnfmusic.auth.AccountVaultBridge.controller
        if (vault?.isCurrentGuest() == true || vault?.isEmailAlreadyLoggedIn(signedInRnfUser?.email.orEmpty()) == true) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(5 * 60_000L)
            if (appDataStore.getString("auto_sync_paused").firstOrNull() == "1") break
            if (com.rnfverse.ktorext.network.AppNetwork.current.offlineOnly) continue
            val store = com.rnfverse.rnfmusic.auth.CloudBridge.store ?: continue
            val uid = store.userId() ?: continue
            runCatching {
                val backup = cloudLibrary.exportLibrary()
                store.write("users/$uid/data/library", backup)
                val photoData = com.rnfverse.rnfmusic.auth.CloudBridge.exportProfilePhoto?.invoke()
                if (!photoData.isNullOrBlank()) {
                    runCatching { store.write("users/$uid/data/profile_photo", photoData) }
                }
            }
        }
    }
    val systemFont by viewModel.getSystemFont().collectAsStateWithLifecycle(false)
    val textSize by viewModel.getTextSize().collectAsStateWithLifecycle(TextSize.DEFAULT)
    // Analytics only makes sense with local tracking on, so its tab follows that setting.
    val isLocalTrackingEnabled by viewModel.getLocalTrackingEnabled().collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val showAnalyticsTab = isLocalTrackingEnabled == TRUE
    // Mix for you comes from the signed-in YouTube account, so its tab follows the session — the
    // same condition that used to hide the chip inside Library.
    val isYouTubeLoggedIn by viewModel.getYouTubeLoggedIn().collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val showMixForYouTab = isYouTubeLoggedIn == TRUE
    // Which tabs the dock shows, from Settings -> Customize bottom dock.
    val dockViewModel: DockCustomizeViewModel = koinViewModel()
    val dockTabKeys by dockViewModel.tabs.collectAsStateWithLifecycle()
    androidx.compose.runtime.SideEffect { RnfDock.order = dockTabKeys }
    // First run flag; the onboarding itself is shown inside AppTheme below.
    val onboardingViewModel: OnboardingViewModel = koinViewModel()
    val onboardingDone by onboardingViewModel.done.collectAsStateWithLifecycle()

    val themeMode by viewModel.getThemeMode().collectAsStateWithLifecycle(DataStoreManager.THEME_MODE_DARK)
    val themeColorSource by viewModel.getThemeColorSource().collectAsStateWithLifecycle(DataStoreManager.THEME_COLOR_DEFAULT)
    val customThemeColorHex by viewModel.getCustomThemeColor().collectAsStateWithLifecycle(DataStoreManager.DEFAULT_THEME_COLOR_HEX)
    // Debounced immediate cloud sync whenever user-synced preferences change while signed in.
    LaunchedEffect(
        signedInRnfUser?.email,
        savedNavRound,
        savedMiniRound,
        savedLibraryGrid,
        savedDynamicLibrary,
        themeMode,
        themeColorSource,
        customThemeColorHex,
        isLiquidGlassEnabled,
        liquidGlassTint,
        titleMarquee,
        systemFont,
        textSize,
    ) {
        if (signedInRnfUser == null || autoSyncPaused == "1") return@LaunchedEffect
        kotlinx.coroutines.delay(2_000)
        com.rnfverse.rnfmusic.auth.CloudBridge.requestImmediateSync?.invoke()
    }
    val isOfficialBuild by viewModel.isOfficialBuild.collectAsStateWithLifecycle()
    // MiniPlayer visibility: derived, never stored.
    //
    // This used to be a rememberSaveable Boolean written by a LaunchedEffect. Two things went
    // wrong with that. The effect only runs AFTER the first composition, so the first frame drew
    // whatever the initial value said — and rememberSaveable RESTORES a previously saved value,
    // so flipping that initial value from true to false changed nothing on a process that had
    // already saved true. The bar therefore showed, hid, and showed again on every start.
    //
    // Reading it straight from nowPlayingData removes both failure modes: there is no first-frame
    // guess to be wrong, and no saved copy to disagree with the source.
    val isShowMiniPlayer by remember {
        derivedStateOf {
            val item = nowPlayingData?.mediaItem
            item != null && item != GenericMediaItem.EMPTY
        }
    }

    // Now playing screen
    var isShowNowPlaylistScreen by rememberSaveable {
        mutableStateOf(false)
    }

    // Fullscreen
    var isInFullscreen by rememberSaveable {
        mutableStateOf(false)
    }

    var isNavBarVisible by rememberSaveable {
        mutableStateOf(true)
    }

    var shouldShowUpdateDialog by rememberSaveable {
        mutableStateOf(false)
    }

    // Every dialog this file raises on its own. Home's launch banner waits until none is up; see
    // LocalAppDialogOpen. (The banner waits for a running update check by itself.)
    val appDialogOpen =
        shouldShowUpdateDialog || showNotificationPermissionDialog ||
            showDesktopNotificationPermissionDialog || sleepTimerState.isDone

    // Set by the first press or wheel scroll anywhere in the app this launch, or by opening Now
    // Playing. A launch banner that has not had its turn yet then waits for a later launch.
    var userStarted by remember {
        mutableStateOf(false)
    }
    LaunchedEffect(isShowNowPlaylistScreen) {
        if (isShowNowPlaylistScreen) userStarted = true
    }

    val hazeState =
        rememberHazeState()

    LaunchedEffect(intent) {
        val intent = intent ?: return@LaunchedEffect
        val data = intent.data
        Logger.d("MainActivity", "onCreate: $data")
        if (data != null) {
            // A link that launched the app can get here before NavHost, composed further down, has
            // set its graph, and navigating then throws. Wait here, before any setIntent(null):
            // clearing the intent changes this effect's key and would cancel the wait.
            navController.currentBackStackEntryFlow.first()
            if (data.scheme == "rnfmusic" && data.host == "notification") {
                viewModel.setIntent(null)
                navController.navigate(
                    NotificationDestination,
                )
            } else if (data.scheme == "wordbyword" && data.host == "lastfm-auth") {
                // Last.fm sends the user back here after they approve access, carrying the request
                // token: wordbyword://lastfm-auth?token=xxx. The callback is fixed on the API
                // account, which is why the scheme is not "rnfmusic".
                val token = data.getQueryParameter("token")
                Logger.d("MainActivity", "Last.fm callback, token present: ${!token.isNullOrEmpty()}")
                viewModel.setIntent(null)
                // Deliberately no navigation: the login screen is almost certainly already open —
                // the browser was opened from it — and navigating would stack a second copy on top
                // of it. The token is handed straight to the shared view model, and the screen
                // closes itself when it sees a session key appear.
                token?.let { viewModel.completeLastfmLogin(it) }
            } else if (data.scheme == "rnfmusic" && data.host == "discord-auth") {
                // Discord sends the user back here after they approve RnfMusic (Full builds):
                // rnfmusic://discord-auth?code=…&state=…. No navigation, as with Last.fm: the login
                // screen is already open and closes itself once the login is stored.
                Logger.d("MainActivity", "Discord callback, code present: ${!data.getQueryParameter("code").isNullOrEmpty()}")
                viewModel.setIntent(null)
                viewModel.completeDiscordLogin(data.toString())
            } else if (data.host == "rnfmusic.org" || data.scheme == "rnfmusic") {
                // https://rnfmusic.org/app/watch?v=VIDEO_ID
                // https://rnfmusic.org/app/playlist?list=PLAYLIST_ID
                // https://rnfmusic.org/app/channel/CHANNEL_ID
                // rnfmusic://watch?v=VIDEO_ID  (host="watch", no path)
                // rnfmusic://playlist?list=PLAYLIST_ID
                // rnfmusic://channel/CHANNEL_ID
                val segments = data.pathSegments
                // For rnfmusic.org: segments = ["app", "watch"] → appPath = segments[1]
                // For rnfmusic://: host IS the appPath (e.g. host="watch"), segments = []
                val appPath =
                    if (data.scheme == "rnfmusic") {
                        data.host
                    } else {
                        segments.getOrNull(1)
                    }
                Logger.d("MainActivity", "rnfmusic.org deep link, appPath: $appPath")
                // A path added to the when below must also go into APP_LINK_PATHS in AppLinks.kt.
                // Some screens exist only with local tracking on or while signed in to YouTube; see
                // isAppLinkAvailable. Read before setIntent(null): clearing the intent changes this
                // effect's key, and the next frame cancels the effect wherever it is suspended, which
                // would lose a navigation waiting on these reads.
                val localTrackingOn = viewModel.getLocalTrackingEnabled().first() == TRUE
                val youTubeLoggedIn = viewModel.getYouTubeLoggedIn().first() == TRUE
                viewModel.setIntent(null)
                when (appPath) {
                    "watch" -> {
                        data.getQueryParameter("v")?.let { videoId ->
                            viewModel.loadSharedMediaItem(videoId)
                        }
                    }

                    "playlist" -> {
                        data.getQueryParameter("list")?.let { playlistId ->
                            if (playlistId.startsWith("OLAK5uy_")) {
                                navController.navigate(AlbumDestination(browseId = playlistId))
                            } else if (playlistId.startsWith("VL")) {
                                navController.navigate(PlaylistDestination(playlistId = playlistId))
                            } else {
                                navController.navigate(PlaylistDestination(playlistId = "VL$playlistId"))
                            }
                        }
                    }

                    "channel", "c" -> {
                        // rnfmusic://channel/UCxxx → segments = ["UCxxx"]
                        // rnfmusic.org/app/channel/UCxxx → segments = ["app", "channel", "UCxxx"]
                        val artistId =
                            if (data.scheme == "rnfmusic") {
                                segments.firstOrNull()
                            } else {
                                segments.getOrNull(2)
                            }
                        artistId?.let {
                            if (it.startsWith("UC")) {
                                navController.navigate(ArtistDestination(channelId = it))
                            } else {
                                viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                            }
                        }
                    }

                    "album" -> {
                        data.getQueryParameter("id")?.let { albumId ->
                            navController.navigate(AlbumDestination(browseId = albumId))
                        }
                    }

                    // rnfmusic://library                     → the Library tab
                    // rnfmusic://library?type=favorite       → one of its collections
                    // Added for the Playlists widget, whose shortcuts have to reach these
                    // screens from the home screen without the app already running.
                    "library" -> {
                        val type = data.getQueryParameter("type")
                        if (type.isNullOrBlank()) {
                            // rnfmusic://library?tab=wrapped → the Library tab on one of its chips,
                            // named as LibraryChipType stores them (a launch banner points at Wrapped).
                            val tab = libraryTabOf(data)
                            if (!isAppLinkAvailable(appPath, tab, localTrackingOn, youTubeLoggedIn)) {
                                viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                            } else {
                                viewModel.requestLibraryTab(tab)
                                navController.navigate(LibraryDestination)
                            }
                        } else {
                            navController.navigate(LibraryDynamicPlaylistDestination(type = type))
                        }
                    }

                    // rnfmusic://analytics — added for the launch banners.
                    "analytics" -> {
                        if (isAppLinkAvailable(appPath, null, localTrackingOn, youTubeLoggedIn)) {
                            navController.navigate(AnalyticsDestination)
                        } else {
                            viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                        }
                    }

                    // rnfmusic://taste — the AI taste card, which sits on Your library. A link of its
                    // own rather than library?tab=your_library, so it can say that the card exists only
                    // while local tracking is on.
                    "taste" -> {
                        if (isAppLinkAvailable(appPath, null, localTrackingOn, youTubeLoggedIn)) {
                            viewModel.requestLibraryTab(LibraryChipType.YOUR_LIBRARY)
                            navController.navigate(LibraryDestination)
                        } else {
                            viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                        }
                    }

                    // rnfmusic://recognize — the Quick Settings tile (Android only): Search with the
                    // song recognition sheet open.
                    "recognize" -> {
                        if (isAppLinkAvailable(appPath, null, localTrackingOn, youTubeLoggedIn)) {
                            viewModel.requestSongRecognition(true)
                            // Single top: already on Search, that screen opens the sheet. A second
                            // copy would race the one leaving for the request.
                            navController.navigate(SearchDestination) { launchSingleTop = true }
                        } else {
                            viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                        }
                    }

                    else -> {
                        viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                    }
                }
            } else {
                Logger.d("MainActivity", "onCreate: $data")
                when (val path = data.pathSegments.firstOrNull()) {
                    "playlist" -> {
                        data
                            .getQueryParameter("list")
                            ?.let { playlistId ->
                                viewModel.setIntent(null)
                                if (playlistId.startsWith("OLAK5uy_")) {
                                    navController.navigate(
                                        AlbumDestination(
                                            browseId = playlistId,
                                        ),
                                    )
                                } else if (playlistId.startsWith("VL")) {
                                    navController.navigate(
                                        PlaylistDestination(
                                            playlistId = playlistId,
                                        ),
                                    )
                                } else {
                                    navController.navigate(
                                        PlaylistDestination(
                                            playlistId = "VL$playlistId",
                                        ),
                                    )
                                }
                            }
                    }

                    "channel", "c" -> {
                        data.lastPathSegment?.let { artistId ->
                            if (artistId.startsWith("UC")) {
                                viewModel.setIntent(null)
                                navController.navigate(
                                    ArtistDestination(
                                        channelId = artistId,
                                    ),
                                )
                            } else {
                                viewModel.makeToast(
                                    getString(
                                        Res.string.this_link_is_not_supported,
                                    ),
                                )
                            }
                        }
                    }

                    else -> {
                        when {
                            path == "watch" -> data.getQueryParameter("v")
                            data.host == "youtu.be" -> path
                            else -> null
                        }?.let { videoId ->
                            viewModel.loadSharedMediaItem(videoId)
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(updateData) {
        val response = updateData ?: return@LaunchedEffect
        // Only a NEWER release is offered. This used to compare the tags for inequality, which told a
        // build ahead of the latest release (dev, beta) to "update" back down to it, and told every
        // F-Droid-channel user to update on each launch: that channel's tag carries no leading "v".
        if (viewModel.showedUpdateDialog && VersionManager.isBehind(response.tagName)) {
            shouldShowUpdateDialog = true
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    LaunchedEffect(navBackStackEntry) {
        Logger.d("MainActivity", "Current destination: ${navBackStackEntry?.destination?.route}")
        navBackStackEntry?.let { entry ->
            val libraryList =
                if (entry.destination.hasRoute(LibraryDynamicPlaylistDestination::class)) {
                    entry.toRoute<LibraryDynamicPlaylistDestination>().type
                } else {
                    null
                }
            usageScreenName(entry.destination.route, libraryList)?.let { Telemetry.event("screen", "screen" to it) }
        }
        if (navBackStackEntry?.destination?.route?.contains("FullscreenDestination") == true) {
            isShowNowPlaylistScreen = false
        }
        // Wrapped counts as fullscreen for the same reason the video player does: it is a
        // full-bleed reel, and the rail and the mini player would sit on top of the card the user
        // is meant to be reading — and on top of every card captured as a share image.
        isInFullscreen = navBackStackEntry?.destination?.hierarchy?.any {
            it.hasRoute(FullscreenDestination::class) || it.hasRoute(WrappedDestination::class)
        } == true
    }
    // Crisp haptic feedback whenever navigating back on any page (arrow button or system back gesture).
    val triggerBackHaptic = com.rnfverse.rnfmusic.expect.ui.rememberBackHaptic()
    var prevBackStackCount by remember { mutableIntStateOf(0) }
    val currentBackStackList by navController.currentBackStack.collectAsStateWithLifecycle(emptyList())
    LaunchedEffect(currentBackStackList.size) {
        val count = currentBackStackList.size
        if (prevBackStackCount > 0 && count < prevBackStackCount) {
            triggerBackHaptic()
        }
        prevBackStackCount = count
    }
    LaunchedEffect(showAnalyticsTab) {
        // Turning tracking off removes the Analytics tab, so leaving the user standing on it would
        // strand them on a screen no tab points at anymore.
        if (!showAnalyticsTab &&
            navBackStackEntry?.destination?.hierarchy?.any {
                it.hasRoute(AnalyticsDestination::class)
            } == true
        ) {
            navController.navigate(HomeDestination) {
                popUpTo(navController.graph.startDestinationId) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    LaunchedEffect(showMixForYouTab) {
        // Same for signing out of YouTube: the Mix for you tab goes away, so nobody may be left
        // standing on a screen that has no mixes to show and no tab pointing at it.
        if (!showMixForYouTab &&
            navBackStackEntry?.destination?.hierarchy?.any {
                it.hasRoute(MixForYouDestination::class)
            } == true
        ) {
            navController.navigate(HomeDestination) {
                popUpTo(navController.graph.startDestinationId) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    var isScrolledToTop by rememberSaveable {
        mutableStateOf(false)
    }
    val isTablet = windowSize.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)
    val isTabletLandscape = isTablet && currentOrientation() == Orientation.LANDSCAPE

    AppTheme(
        themeMode = themeMode,
        themeColorSource = themeColorSource,
        customThemeColor = parseThemeColorHex(customThemeColorHex),
        // Desktop is unconditionally true — the liquid-glass setting row is Android-only, and the
        // Desktop capsule player is glass by design. Same rule as MiniPlayer's useGlassSurface.
        liquidGlassEnabled = isLiquidGlassEnabled == TRUE,
        titleMarquee = titleMarquee,
        systemFont = systemFont,
        textSize = textSize,
    ) {
        if (!isOfficialBuild) {
            UnofficialBuildScreen()
            return@AppTheme
        }
        if (showBackupSyncDialog) {
            val syncScope = rememberCoroutineScope()
            AlertDialog(
                onDismissRequest = { showBackupSyncDialog = false },
                title = { Text("Sync restored backup?") },
                text = {
                    Text(
                        "You restored a local backup. Sync now to upload it and turn on 1-minute auto-sync, or choose Sync later to keep auto-sync paused.",
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showBackupSyncDialog = false
                            syncScope.launch {
                                appDataStore.putString("pending_backup_sync_prompt", "0")
                                appDataStore.putString("auto_sync_paused", "0")
                                val store = com.rnfverse.rnfmusic.auth.CloudBridge.store
                                val uid = store?.userId()
                                if (store != null && uid != null) {
                                    runCatching {
                                        val backup = cloudLibrary.exportLibrary()
                                        store.write("users/$uid/data/library", backup)
                                    }
                                }
                            }
                        },
                    ) { Text("Sync now") }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showBackupSyncDialog = false
                            // Keep pending_backup_sync_prompt = "1" & auto_sync_paused = "1" so it asks again next app open.
                        },
                    ) { Text("Sync later") }
                },
            )
        }
        var openYouTubeLogin by remember { mutableStateOf(false) }
        val openLoginFlow by com.rnfverse.rnfmusic.auth.AuthBridge.openOnboardingAtLogin.collectAsStateWithLifecycle()
        // First run (or Guest "Log in" from Profile): onboarding takes the whole window until done.
        if (onboardingDone == false || openLoginFlow) {
            OnboardingFlow(
                startAtSignIn = openLoginFlow,
                onFinished = { connect ->
                    openYouTubeLogin = connect
                    com.rnfverse.rnfmusic.auth.AuthBridge.openOnboardingAtLogin.value = false
                    onboardingViewModel.finish()
                },
            )
            return@AppTheme
        }
        LaunchedEffect(openYouTubeLogin) {
            if (openYouTubeLogin) {
                // The navigation host is composed just after onboarding leaves.
                delay(600)
                navController.navigate(LoginDestination)
                openYouTubeLogin = false
            }
        }
        // Read inside AppTheme so MaterialTheme reflects the resolved scheme (light background is #FFFFFF).
        val isLightScheme = MaterialTheme.colorScheme.background.luminance() > 0.5f

        // The desktop shell is a window colour with panels floating on it. The two schemes mirror
        // each other: the window takes the extreme (pure black / pure white) and the panel steps
        // one shade back towards the middle, so the panels read as raised either way.
        val desktopWindow = if (isLightScheme) desktopWindowLight else desktopWindowDark
        val desktopPanel =
            if (isLightScheme) MaterialTheme.colorScheme.surfaceContainer else desktopPanelDark

        // Backdrop base must match the page, so glass over an empty area reads as the page itself.
        // On Desktop the page is the panel: its colour is painted outside the recorded layer, and
        // colorScheme.background carries the seed's hue, which the glass's saturation boost brings out.
        // Phone and tablet keep the theme match: white page → white glass, dark/AMOLED → black glass.
        val backdrop =
            rememberBackdrop(
                if (isDesktopShell) desktopPanel else if (isLightScheme) Color.White else Color.Black,
            )
        Scaffold(
            // Watches for userStarted without consuming anything. Dialogs and sheets are windows or
            // layers of their own, so a press inside one (closing the update dialog, say) does not count.
            modifier =
                Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (!userStarted) {
                            val type = awaitPointerEvent(PointerEventPass.Initial).type
                            if (type == PointerEventType.Press || type == PointerEventType.Scroll) {
                                userStarted = true
                            }
                        }
                    }
                },
            containerColor =
                if (isDesktopShell) desktopWindow else MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!isTablet) {
                    AnimatedVisibility(
                        isNavBarVisible,
                        enter = fadeIn() + slideInHorizontally(),
                        exit = fadeOut(),
                    ) {
                        // On phones both materials go through the folding bar, which draws the mini player
                        // itself. Desktop has no folding bar, glass or not: it keeps the always-open flat bar
                        // under its own mini player.
                        val useFoldingBar = getPlatform() == Platform.Android || getPlatform() == Platform.iOS
                        Column {
                            AnimatedVisibility(
                                isShowMiniPlayer && !useFoldingBar,
                                enter = fadeIn() + slideInHorizontally(),
                                exit = fadeOut(),
                            ) {
                                MiniPlayer(
                                    Modifier
                                        // 56dp card + the 4dp gap below.
                                        .height(60.dp)
                                        .fillMaxWidth()
                                        .padding(
                                            // The bottom bar's own 16dp, so both edges line up.
                                            horizontal = 16.dp,
                                        ).padding(
                                            bottom = 4.dp,
                                        ),
                                    backdrop = backdrop,
                                    navController = navController,
                                    onClick = {
                                        isShowNowPlaylistScreen = true
                                    },
                                    onClose = {
                                        viewModel.stopPlayer()
                                        viewModel.isServiceRunning = false
                                    },
                                )
                            }
                            if (useFoldingBar) {
                                LiquidGlassAppBottomNavigationBar(
                                    navController = navController,
                                    backdrop = backdrop,
                                    viewModel = viewModel,
                                    onOpenNowPlaying = { isShowNowPlaylistScreen = true },
                                    isScrolledToTop = isScrolledToTop,
                                    showAnalyticsTab = showAnalyticsTab,
                                    showMixForYouTab = showMixForYouTab,
                                    liquidGlass = isLiquidGlassEnabled == TRUE,
                                ) { klass ->
                                    viewModel.reloadDestination(klass)
                                }
                            } else {
                                AppBottomNavigationBar(
                                    navController = navController,
                                    showAnalyticsTab = showAnalyticsTab,
                                    showMixForYouTab = showMixForYouTab,
                                ) { klass ->
                                    viewModel.reloadDestination(klass)
                                }
                            }
                        }
                    }
                }
            },
            content = { innerPadding ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (isLiquidGlassEnabled == TRUE && !isTablet) {
                                Modifier.layerBackdrop(backdrop)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    val tabletMiniPlayer: @Composable (Modifier) -> Unit = { modifier ->
                        // Out of the tree at once when the window turns phone-sized, with no exit animation: the
                        // Box around it starts recording the glass source in that same frame, and a capsule still
                        // fading out inside it would draw a layer that contains itself until the stack runs out.
                        if (isTablet) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = isShowMiniPlayer && !isInFullscreen,
                                modifier = modifier,
                                enter = fadeIn() + slideInHorizontally(),
                                exit = fadeOut(),
                            ) {
                                MiniPlayer(
                                    if (getPlatform() == Platform.Android || getPlatform() == Platform.iOS) {
                                        Modifier
                                            // Glass keeps its 52dp card; the flat one is 56dp.
                                            .height(if (isLiquidGlassEnabled == TRUE) 56.dp else 60.dp)
                                            .fillMaxWidth(0.8f)
                                            .padding(
                                                horizontal = 12.dp,
                                            ).padding(
                                                bottom = 4.dp,
                                            )
                                    } else {
                                        // Floating capsule, Apple Music style: a fixed size so it never
                                        // stretches to the window width, and no haze at all — the capsule
                                        // paints its own liquid glass. Layering haze underneath blurs the
                                        // same pixels twice and reads as a dark smear, not glass.
                                        // padding BEFORE height: the other way round the bottom margin
                                        // eats into the 72dp and the capsule ends up 52dp tall.
                                        // 60dp is the floor for this layout: the content row is centred
                                        // on the capsule's axis and the 16dp progress box hangs off the
                                        // bottom, so the height has to cover the taller of the artwork
                                        // (32dp) and the two text lines (~33dp), plus that 16dp, plus a
                                        // gap. Going lower means shrinking the artwork again.
                                        Modifier
                                            .wrapContentWidth()
                                            .padding(bottom = 20.dp)
                                            .height(60.dp)
                                    },
                                    backdrop = backdrop,
                                    navController = navController,
                                    onClick = {
                                        isShowNowPlaylistScreen = true
                                    },
                                    onClose = {
                                        viewModel.stopPlayer()
                                        viewModel.isServiceRunning = false
                                    },
                                    // The page lives in the Now Playing panel, so the panel opens with it.
                                    onOpenFullscreenLyrics = {
                                        viewModel.requestFullscreenLyrics()
                                        isShowNowPlaylistScreen = true
                                    },
                                )
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxSize(),
                    ) {
                        if (isTablet && !isInFullscreen && !isDesktopShell) {
                            AppNavigationRail(
                                navController = navController,
                                showAnalyticsTab = showAnalyticsTab,
                                showMixForYouTab = showMixForYouTab,
                            ) { klass ->
                                viewModel.reloadDestination(klass)
                            }
                        }
                        // Everything left of Now Playing. On Desktop the capsule player sits on the centre of
                        // this whole area, sidebar included, and the area is what its glass records, so the
                        // part over the sidebar refracts the sidebar instead of nothing.
                        Box(
                            Modifier
                                .fillMaxSize()
                                .weight(1f),
                        ) {
                            val renderPanel: @Composable (Modifier) -> Unit = { panelModifier ->
                        // Desktop only: the content sits in its own rounded panel floating on a
                        // pure black window, Spotify style, while the rail stays flat black
                        // outside it. Phones keep one continuous surface — the inset only reads
                        // as deliberate when there is a window frame around it.
                        Box(
                            panelModifier
                                .then(
                                    if (isDesktopShell) {
                                        Modifier
                                            .padding(start = 8.dp, top = desktopPanelTop, end = 8.dp, bottom = 8.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(desktopPanel)
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .then(
                                        // Desktop is unconditional: the floating capsule player is ALWAYS
                                        // liquid glass there, and glass with no recorded source draws as
                                        // plain transparency. Gating the source on the setting while the
                                        // capsule ignored it was exactly the nested-flag split that kept
                                        // the capsule see-through.
                                        if (isLiquidGlassEnabled == TRUE &&
                                            isTablet &&
                                            !isInFullscreen &&
                                            !isDesktopShell
                                        ) {
                                            Modifier.layerBackdrop(backdrop)
                                        } else {
                                            Modifier
                                        },
                                    ).hazeSource(hazeState),
                            ) {
                                CompositionLocalProvider(
                                    LocalAppDialogOpen provides appDialogOpen,
                                    LocalNowPlayingOpen provides isShowNowPlaylistScreen,
                                    LocalUserStarted provides userStarted,
                                    // Glass action sheets opened from these screens refract it.
                                    LocalAppBackdrop provides backdrop,
                                    LocalAppWindowHeight provides LocalWindowInfo.current.containerSize.height,
                                ) {
                                    AppNavigationGraph(
                                        innerPadding = innerPadding,
                                        navController = navController,
                                        hideNavBar = {
                                            isNavBarVisible = false
                                        },
                                        showNavBar = {
                                            isNavBarVisible = true
                                        },
                                        showNowPlayingSheet = {
                                            isShowNowPlaylistScreen = true
                                        },
                                        onScrolling = {
                                            isScrolledToTop = it
                                        },
                                    )
                                }
                            }
                        }
                            }
                            if (isDesktopShell) {
                                // The capsule's glass records this Row (sidebar + content), not the Box that
                                // also holds the capsule: recording its own output is a shader feedback loop.
                                Row(
                                    Modifier
                                        .fillMaxSize()
                                        .then(
                                            if (isTablet && !isInFullscreen) Modifier.layerBackdrop(backdrop) else Modifier,
                                        ),
                                ) {
                                    if (isTablet && !isInFullscreen) {
                                        DesktopSidebar(
                                            navController = navController,
                                            containerColor = desktopPanel,
                                            showAnalyticsTab = showAnalyticsTab,
                                            showMixForYouTab = showMixForYouTab,
                                            // No end padding: the content panel's own 8dp is the gap between the two.
                                            modifier = Modifier.padding(start = 8.dp, top = desktopPanelTop, bottom = 8.dp),
                                        ) { klass ->
                                            viewModel.reloadDestination(klass)
                                        }
                                    }
                                    renderPanel(Modifier.fillMaxSize().weight(1f))
                                }
                            } else {
                                renderPanel(Modifier.fillMaxSize())
                            }
                            this@Row.AnimatedVisibility(
                                modifier =
                                    Modifier
                                        .padding(innerPadding)
                                        .align(Alignment.BottomCenter),
                                visible = isShowMiniPlayer && isTablet && !isInFullscreen,
                                enter = fadeIn() + slideInHorizontally(),
                                exit = fadeOut(),
                            ) {
                                MiniPlayer(
                                    if (getPlatform() == Platform.Android) {
                                        Modifier
                                            // Glass keeps its 52dp card; the flat one is 56dp.
                                            .height(if (isLiquidGlassEnabled == TRUE) 56.dp else 60.dp)
                                            .fillMaxWidth(0.8f)
                                            .padding(
                                                horizontal = 12.dp,
                                            ).padding(
                                                bottom = 4.dp,
                                            )
                                    } else {
                                        // Floating capsule, Apple Music style: a fixed size so it never
                                        // stretches to the window width, and no haze at all — the capsule
                                        // paints its own liquid glass. Layering haze underneath blurs the
                                        // same pixels twice and reads as a dark smear, not glass.
                                        // padding BEFORE height: the other way round the bottom margin
                                        // eats into the 72dp and the capsule ends up 52dp tall.
                                        // 60dp is the floor for this layout: the content row is centred
                                        // on the capsule's axis and the 16dp progress box hangs off the
                                        // bottom, so the height has to cover the taller of the artwork
                                        // (32dp) and the two text lines (~33dp), plus that 16dp, plus a
                                        // gap. Going lower means shrinking the artwork again.
                                        Modifier
                                            .wrapContentWidth()
                                            .padding(bottom = 20.dp)
                                            .height(60.dp)
                                    },
                                    backdrop = backdrop,
                                    navController = navController,
                                    onClick = {
                                        isShowNowPlaylistScreen = true
                                    },
                                    onClose = {
                                        viewModel.stopPlayer()
                                        viewModel.isServiceRunning = false
                                    },
                                    // The page lives in the Now Playing panel, so the panel opens with it.
                                    onOpenFullscreenLyrics = {
                                        viewModel.requestFullscreenLyrics()
                                        isShowNowPlaylistScreen = true
                                    },
                                )
                            }
                        }
                        if (isTablet && isTabletLandscape && !isInFullscreen) {
                            AnimatedVisibility(
                                isShowNowPlaylistScreen,
                                enter = expandHorizontally() + fadeIn(),
                                exit = fadeOut() + shrinkHorizontally(),
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxHeight()
                                        .then(
                                            if (isDesktopShell) {
                                                // The sidebar now sits inside the weighted box, so take the
                                                // 35% share by hand from the Row minus the old 80dp rail, less
                                                // the 8dp spacer Desktop no longer has: the card keeps its size.
                                                Modifier.layout { measurable, constraints ->
                                                    val width =
                                                        (
                                                            ((constraints.maxWidth - 80.dp.roundToPx()) * 0.35f).roundToInt() -
                                                                8.dp.roundToPx()
                                                        ).coerceIn(0, constraints.maxWidth)
                                                    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                                                    layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
                                                }
                                            } else {
                                                Modifier.fillMaxWidth(0.35f)
                                            },
                                        ),
                                ) {
                                    if (!isDesktopShell) Spacer(Modifier.width(8.dp))
                                    Box(
                                        Modifier
                                            .padding(
                                                innerPadding.copy(
                                                    start = 0.dp,
                                                    top = 0.dp,
                                                    bottom = 0.dp,
                                                ),
                                            ).then(
                                                // Matches the inset of the content panel so the two
                                                // read as a pair of floating cards, not one panel
                                                // with a seam down the middle.
                                                if (isDesktopShell) {
                                                    Modifier.padding(top = desktopPanelTop, end = 8.dp, bottom = 8.dp)
                                                } else {
                                                    Modifier
                                                },
                                            ).clip(
                                                RoundedCornerShape(12.dp),
                                            ).then(
                                                if (isDesktopShell) {
                                                    Modifier.background(desktopPanel)
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    ) {
                                        // The Desktop panel sits inside the Row the backdrop records, so the
                                        // sheets it opens (song menu, comments, output) can be glass too.
                                        // Elsewhere the panel is not in the recording and they stay flat.
                                        val nowPlayingPanel: @Composable () -> Unit = {
                                            CompositionLocalProvider(
                                                LocalAppBackdrop provides if (isDesktopShell) backdrop else null,
                                                LocalAppWindowHeight provides LocalWindowInfo.current.containerSize.height,
                                            ) {
                                                NowPlayingScreenContent(
                                                    navController = navController,
                                                    sharedViewModel = viewModel,
                                                    isExpanded = true,
                                                    dismissIcon = RnfIcons.ArrowForwardIos,
                                                ) {
                                                    isShowNowPlaylistScreen = false
                                                }
                                            }
                                        }
                                        ForceDarkContent { nowPlayingPanel() }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isShowNowPlaylistScreen && !isTabletLandscape) {
                    ForceDarkContent {
                        NowPlayingScreen(
                            navController = navController,
                        ) {
                            isShowNowPlaylistScreen = false
                        }
                    }
                }

                if (sleepTimerState.isDone) {
                    Logger.w("MainActivity", "Sleep Timer Done: $sleepTimerState")
                    AlertDialog(
                        properties =
                            DialogProperties(
                                dismissOnBackPress = false,
                                dismissOnClickOutside = false,
                            ),
                        onDismissRequest = {
                            viewModel.stopSleepTimer()
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                viewModel.stopSleepTimer()
                            }) {
                                Text(
                                    stringResource(Res.string.yes),
                                    style = typo().bodySmall,
                                )
                            }
                        },
                        text = {
                            Text(
                                stringResource(Res.string.sleep_timer_off),
                                style = typo().labelSmall,
                            )
                        },
                        title = {
                            Text(
                                stringResource(Res.string.good_night),
                                style = typo().bodySmall,
                            )
                        },
                    )
                }

                if (NightMoodPanel.visible) {
                    NightModeSheet(onDismiss = { NightMoodPanel.visible = false })
                }

                if (shouldShowUpdateDialog) {
                    val response = updateData ?: return@Scaffold
                    AlertDialog(
                        properties =
                            DialogProperties(
                                dismissOnBackPress = false,
                                dismissOnClickOutside = false,
                            ),
                        onDismissRequest = {
                            shouldShowUpdateDialog = false
                            viewModel.showedUpdateDialog = false
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    shouldShowUpdateDialog = false
                                    viewModel.showedUpdateDialog = false
                                    openUrl("https://rnfmusic.org/download")
                                },
                            ) {
                                Text(
                                    stringResource(Res.string.download),
                                    style = typo().bodySmall,
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    shouldShowUpdateDialog = false
                                    viewModel.showedUpdateDialog = false
                                },
                            ) {
                                Text(
                                    stringResource(Res.string.cancel),
                                    style = typo().bodySmall,
                                )
                            }
                        },
                        title = {
                            Text(
                                stringResource(Res.string.update_available),
                                style = typo().labelSmall,
                            )
                        },
                        text = {
                            val formatted =
                                response.releaseTime?.let { input ->
                                    try {
                                        val instant = kotlin.time.Instant.parse(input)
                                        val dateTime = instant.toLocalDateTime(TimeZone.currentSystemDefault())
                                        dateTime.format(
                                            LocalDateTime.Format {
                                                day()
                                                char(' ')
                                                monthName(MonthNames.ENGLISH_ABBREVIATED)
                                                char(' ')
                                                year()
                                                char(' ')
                                                hour()
                                                char(':')
                                                minute()
                                                char(':')
                                                second()
                                            },
                                        )
                                    } catch (e: Exception) {
                                        stringResource(Res.string.unknown)
                                    }
                                } ?: stringResource(Res.string.unknown)

                            val updateMessage =
                                stringResource(
                                    Res.string.update_message,
                                    response.tagName,
                                    formatted,
                                    // values-iw/values-in still carry an old %3$s; Compose Resources indexes
                                    // args without a bounds check, so omitting it crashes the dialog
                                    "",
                                )
                            Column(
                                Modifier
                                    .heightIn(
                                        max = 400.dp,
                                    ).verticalScroll(
                                        rememberScrollState(),
                                    ),
                            ) {
                                Text(
                                    text = updateMessage,
                                    style = typo().labelMedium,
                                    modifier =
                                        Modifier.padding(
                                            vertical = 8.dp,
                                        ),
                                )
                                Markdown(
                                    response.body,
                                    typography =
                                        markdownTypography(
                                            h1 = typo().labelLarge,
                                            h2 = typo().labelMedium,
                                            h3 = typo().labelSmall,
                                            text = typo().bodySmall,
                                            bullet = typo().bodySmall,
                                            paragraph = typo().bodySmall,
                                            textLink =
                                                TextLinkStyles(
                                                    SpanStyle(
                                                        fontSize = scaledSp(11),
                                                        fontWeight = FontWeight.Normal,
                                                        fontFamily = fontFamily(),
                                                        textDecoration = TextDecoration.Underline,
                                                    ),
                                                ),
                                        ),
                                )
                            }
                        },
                    )
                }

                if (showNotificationPermissionDialog || showDesktopNotificationPermissionDialog) {
                    var doNotShowAgain by remember { mutableStateOf(false) }
                    val dismissPermissionDialog = {
                        if (showDesktopNotificationPermissionDialog) {
                            onDismissDesktopNotificationPermissionDialog(doNotShowAgain)
                        } else {
                            viewModel.dismissNotificationPermissionDialog(doNotShowAgain)
                        }
                    }
                    AlertDialog(
                        onDismissRequest = {
                            dismissPermissionDialog()
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    if (showDesktopNotificationPermissionDialog) {
                                        onOpenDesktopNotificationSettings(doNotShowAgain)
                                    } else {
                                        viewModel.dismissNotificationPermissionDialog(doNotShowAgain)
                                    }
                                },
                            ) {
                                Text(
                                    stringResource(
                                        if (showDesktopNotificationPermissionDialog) {
                                            Res.string.settings
                                        } else {
                                            Res.string.yes
                                        },
                                    ),
                                    style = typo().bodySmall,
                                )
                            }
                        },
                        dismissButton =
                            if (showDesktopNotificationPermissionDialog) {
                                {
                                    TextButton(onClick = dismissPermissionDialog) {
                                        Text(
                                            stringResource(Res.string.cancel),
                                            style = typo().bodySmall,
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                        title = {
                            Text(
                                stringResource(Res.string.notification),
                                style = typo().labelSmall,
                            )
                        },
                        text = {
                            Column {
                                Text(
                                    stringResource(Res.string.this_app_needs_to_access_your_notification),
                                    style = typo().bodySmall,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier =
                                        Modifier
                                            .clickable { doNotShowAgain = !doNotShowAgain }
                                            .fillMaxWidth(),
                                ) {
                                    Checkbox(
                                        checked = doNotShowAgain,
                                        onCheckedChange = { doNotShowAgain = it },
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        stringResource(Res.string.do_not_show_again),
                                        style = typo().bodySmall,
                                    )
                                }
                            }
                        },
                    )
                }
            },
        )
    }
}
