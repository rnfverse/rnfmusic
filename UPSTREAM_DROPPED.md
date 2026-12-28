# Upstream 2.5.0 hunks NOT applied (your version kept)

Each block: file, then your lines (kept) and upstream lines (dropped).

## androidApp/build.gradle.kts
```
--- yours (kept)
        applicationId = "com.rnf.music"
--- upstream (dropped)
        applicationId = "com.rnfverse.rnfmusic"
```

## androidApp/build.gradle.kts
```
--- yours (kept)
        autoUploadProguardMapping.set(true)
--- upstream (dropped)
        // Pull requests from forks get no secrets: build without uploading instead of failing on a 401.
        autoUploadProguardMapping.set(!token.isNullOrBlank())
```

## androidApp/build.gradle.kts
```
--- yours (kept)
    tasks.whenTaskAdded {
        if (name.contains("injectSentryDebugMetaPropertiesIntoAssetsRelease")) {
            val cleanSentryMetaTaskName = "cleanSentryMetaForRelease"
            val cleanSentryMetaTask =
                tasks.register<CleanSentryMetaTask>(cleanSentryMetaTaskName) {
                    assetDirectories.from(android.sourceSets.flatMap { it.assets.directories })
                    buildDirectory.set(layout.buildDirectory)
                }
            tasks.named(name).configure {
                finalizedBy(cleanSentryMetaTask)
            }
--- upstream (dropped)
    val cleanSentryMetaTask =
        tasks.register<CleanSentryMetaTask>("cleanSentryMetaForRelease") {
            assetDirectories.from(android.sourceSets.flatMap { it.assets.directories })
            buildDirectory.set(layout.buildDirectory)
```

## androidApp/src/debug/res/values/app_name.xml
```
--- yours (kept)
    <string name="app_name">RnfMusic</string>
--- upstream (dropped)
    <string name="app_name">RnfMusic Dev</string>
```

## androidApp/src/main/java/com/rnfverse/rnfmusic/MainActivity.kt
```
--- yours (kept)
                3L,
--- upstream (dropped)
                12L,
```

## androidApp/src/main/java/com/rnfverse/rnfmusic/MainActivity.kt
```
--- yours (kept)
            ExistingPeriodicWorkPolicy.UPDATE,
--- upstream (dropped)
            ExistingPeriodicWorkPolicy.KEEP,
```

## androidApp/src/main/java/com/rnfverse/rnfmusic/MainActivity.kt
```
--- yours (kept)
            if (com.rnfverse.common.Config.ANNOUNCEMENT_FEED_URL.isNotBlank()) {
                val rssRequest =
                    PeriodicWorkRequestBuilder<RssFeedNotifyWork>(15L, TimeUnit.MINUTES)
                        .addTag("Blog RSS Worker")
                        .setConstraints(
                            Constraints
                                .Builder()
                                .setRequiredNetworkType(NetworkType.CONNECTED)
                                .build(),
                        ).build()
                WorkManager.getInstance(this@MainActivity).enqueueUniquePeriodicWork(
                    "Blog RSS Worker",
                    ExistingPeriodicWorkPolicy.UPDATE,
                    rssRequest,
                )
            } else {
                WorkManager.getInstance(this@MainActivity).cancelUniqueWork("Blog RSS Worker")
--- upstream (dropped)
            dataStoreManager.blogNotificationEnabled.collect { enabled ->
                if (enabled == DataStoreManager.TRUE) {
                    val rssRequest =
                        PeriodicWorkRequestBuilder<RssFeedNotifyWork>(
                            24L,
                            TimeUnit.HOURS,
                        ).addTag("Blog RSS Worker")
                            .setConstraints(
                                Constraints
                                    .Builder()
                                    .setRequiredNetworkType(NetworkType.CONNECTED)
                                    .build(),
                            ).build()
                    WorkManager.getInstance(this@MainActivity).enqueueUniquePeriodicWork(
                        "Blog RSS Worker",
                        ExistingPeriodicWorkPolicy.KEEP,
                        rssRequest,
                    )
                } else {
                    WorkManager.getInstance(this@MainActivity).cancelUniqueWork("Blog RSS Worker")
                }
            }
        }

        if (!EasyPermissions.hasPermissions(this, Manifest.permission.POST_NOTIFICATIONS)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val doNotAsk = getString("notification_permission_do_not_ask")
                if (doNotAsk != "true") {
                    val wasAsked = getString("notification_permission_asked")
                    if (wasAsked != "true") {
    ```

## androidApp/src/main/java/com/rnfverse/rnfmusic/service/rss/RssFeedNotifyWork.kt
```
--- yours (kept)
    // Rows pushed before the feed moved to rnfmusic.org hold the post's old rnfverse.dev link.
--- upstream (dropped)
    // Rows pushed before the feed moved to rnfmusic.org hold the post's old maxrave.dev link.
```

## androidApp/src/main/java/com/rnfverse/rnfmusic/service/rss/RssFeedNotifyWork.kt
```
--- yours (kept)
        const val FEED_URL = com.rnfverse.common.Config.ANNOUNCEMENT_FEED_URL

        // The only link form the old rnfverse.dev feed served: https://rnfverse.dev/articles/<slug>.
        private const val LEGACY_POST_URL = "https://rnfverse.dev/articles/"
--- upstream (dropped)
        const val FEED_URL = "https://www.rnfmusic.org/rss.xml"

        // The only link form the old maxrave.dev feed served: https://maxrave.dev/articles/<slug>.
        private const val LEGACY_POST_URL = "https://maxrave.dev/articles/"
```

## androidApp/src/main/res/values/widget_strings.xml
```
--- yours (kept)
  result — these are the few strings the picker reads before any Compose code runs.
--- upstream (dropped)
  result — these are the few strings the picker reads before any Compose code runs. The Quick
  Settings tile's label is the same case: the manifest names it, and the tile editor shows it.
```

## androidApp/src/main/res/xml/shortcuts.xml
```
--- yours (kept)
            android:targetPackage="com.rnf.music"
--- upstream (dropped)
            android:targetPackage="com.rnfverse.rnfmusic"
```

## androidApp/src/main/res/xml/shortcuts.xml
```
--- yours (kept)
            android:targetPackage="com.rnf.music"
--- upstream (dropped)
            android:targetPackage="com.rnfverse.rnfmusic"
```

## androidApp/src/main/res/xml/shortcuts.xml
```
--- yours (kept)
            android:targetPackage="com.rnf.music"
--- upstream (dropped)
            android:targetPackage="com.rnfverse.rnfmusic"
```

## composeApp/src/androidMain/kotlin/com/rnfverse/rnfmusic/ui/component/LiquidGlassAppBottomNavigationBar.android.kt
```
--- yours (kept)
        dockTabs(showAnalyticsTab, showMixForYouTab)
    // Tabs shown in the sliding bar (Apple Music style); Search lives in its own FAB.
    val barTabs =
        dockTabs(showAnalyticsTab, showMixForYouTab).filter { it != BottomNavScreen.Search }
--- upstream (dropped)
        listOfNotNull(
            BottomNavScreen.Home,
            BottomNavScreen.MixForYou.takeIf { showMixForYouTab },
            BottomNavScreen.Analytics.takeIf { showAnalyticsTab },
            BottomNavScreen.Library,
            BottomNavScreen.Search,
        )
    // Tabs shown in the sliding bar (Apple Music style); Search lives in its own FAB.
    val barTabs =
        listOfNotNull(
            BottomNavScreen.Home,
            BottomNavScreen.MixForYou.takeIf { showMixForYouTab },
            BottomNavScreen.Analytics.takeIf { showAnalyticsTab },
            BottomNavScreen.Library,
        )
```

## composeApp/src/commonMain/composeResources/drawable/ic_launcher_background.xml
```
--- yours (kept)
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
--- upstream (dropped)
<vector
```

## composeApp/src/commonMain/composeResources/drawable/ic_launcher_background.xml
```
--- yours (kept)
    android:viewportHeight="108">
    <path
        android:fillColor="#000000"
        android:pathData="M0,0h108v108h-108z" />
--- upstream (dropped)
    xmlns:android="http://schemas.android.com/apk/res/android">
    <path android:fillColor="#3DDC84"
          android:pathData="M0,0h108v108h-108z"/>
    <path android:fillColor="#00000000" android:pathData="M9,0L9,108"
          android:strokeColor="#33FFFFFF" android:strokeWidth="0.8"/>
    <path android:fillColor="#00000000" android:pathData="M19,0L19,108"
          android:strokeColor="#33FFFFFF" android:strokeWidth="0.8"/>
    <path android:fillColor="#00000000" android:pathData="M29,0L29,108"
          android:strokeColor="#33FFFFFF" android:strokeWidth="0.8"/>
    <path android:fillColor="#00000000" android:pathData="M39,0L39,108"
          android:strokeColor="#33FFFFFF" android:strokeWidth="0.8"/>
    <path android:fillColor="#00000000" android:pathData="M49,0L49,108"
          android:strokeColor="#33FFFFFF" android:strokeWidth="0.8"/>
    <path android:fillColor="#00000000" android:pathData="M59,0L59,108"
          android:strokeColor="#33FFFFFF" android:strokeWidth="0.8"/>
    <path android:fillColor="#00000000" android:pathData="M69,0L69,108"
          android:strokeColor="#33FFFFFF" android:strokeWidth="0.8"/>
    <path android:fillColor="#00000000" android:pathData="M79,0L79,108"
          android:strokeColor="#33FFFFFF" android:strokeWidth="0.8"/>
    <path android:fillColor="#00000000" android:pathData="M89,0L89,108"
          android:strokeColor="#33FFFFFF" android:strokeWidth="0.8"/>
    <path android:fillColor="#00000000" android:pathData="M99,0L99,108"
```

## composeApp/src/commonMain/composeResources/values/strings.xml
```
--- yours (kept)
    <string name="rnfverse_dev">rnfverse-dev</string>
--- upstream (dropped)
    <string name="maxrave_dev">maxrave-dev</string>
```

## composeApp/src/commonMain/composeResources/values/strings.xml
```
--- yours (kept)
    <string name="credit_app">A simple music app using YouTube Music for backend \n\nRnfMusic is an open source project to stream music from YouTube and YouTube Music without ads and tracking. RnfMusic provides many features:\n\n - Streaming music \n - Synced lyrics\n - Personalize data\n - etc… \n\nRnfMusic is always free and no ads\n\nBuild with ❤️ from RnfVerse (rnfmusic)</string>
    <string name="issue_tracker">Issue Tracker</string>
    <string name="copyright" translatable="false">©2023-%1$s RnfVerse (rnfmusic)</string>
--- upstream (dropped)
    <string name="credit_app">A simple music app using YouTube Music for backend \n\nRnfMusic is an open source project to stream music from YouTube and YouTube Music without ads and tracking. RnfMusic provides many features:\n\n - Streaming music \n - Synced lyrics\n - Personalize data\n - etc… \n\nRnfMusic is always free and no ads\n\nBuild with ❤️ from RnfVerse (rnfmusic)</string>
    <string name="issue_tracker">Issue Tracker</string>
    <string name="copyright" translatable="false">©2023-%1$s RnfVerse (rnfmusic)</string>
```

## composeApp/src/commonMain/composeResources/values/strings.xml
```
--- yours (kept)
</resources>
--- upstream (dropped)
    <string name="comments">Comments</string>
    <string name="reply">Reply</string>
    <string name="replying_to">Replying to %1$s</string>
    <string name="comments_log_in_hint">Log in to comment, reply and like</string>
    <string name="comments_log_in_message">Log in to YouTube to comment, reply and like comments.</string>
    <string name="comments_turned_off">Comments are turned off</string>
    <string name="comments_load_error">Couldn't load comments</string>
    <string name="comment_post_error">Couldn't post your comment</string>
    <string name="comments_need_channel">Create a YouTube channel to comment</string>
    <string name="local_playlist">Local playlist</string>
    <string name="create_playlist_description">Build a playlist on this device</string>
    <string name="create_room_description">Start or join a room</string>
    <string name="create_room_live">Your room is live</string>
    <string name="create_new_queue_and_play">Create a new queue and add to play</string>
    <string name="artist">Artist</string>
    <string name="podcast">Podcast</string>
    <string name="recents">Recents</string>
    <string name="alphabetical">Alphabetical</string>
    <string name="search_in_your_library">Search in Your library</string>
    <string name="collapse_your_library">Collapse Your library</string>
    <string name="expand_your_library">Expand Your library</string>
    <string name="add_lyrics">Add lyrics</string>
    <string name="add_lyrics_placeholder">[00```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/App.kt
```
--- yours (kept)
        // Desktop is unconditionally true — the liquid-glass setting row is Android-only, and the
        // Desktop capsule player is glass by design. Same rule as MiniPlayer's useGlassSurface.
        liquidGlassEnabled = isLiquidGlassEnabled == TRUE || getPlatform() == Platform.Desktop,
--- upstream (dropped)
        // The setting governs Desktop too, the same as Android: off, every glass surface draws flat.
        liquidGlassEnabled = isLiquidGlassEnabled == TRUE,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/App.kt
```
--- yours (kept)
        // Backdrop base must match the theme: white page → white glass, dark/AMOLED → black glass.
        // Read inside AppTheme so MaterialTheme reflects the resolved scheme (light background is #FFFFFF).
--- upstream (dropped)
        // Read inside AppTheme so MaterialTheme reflects the resolved scheme.
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/App.kt
```
--- yours (kept)
                        if (isTablet && !isInFullscreen) {
                            AppNavigationRail(
                                navController = navController,
                                showAnalyticsTab = showAnalyticsTab,
                                showMixForYouTab = showMixForYouTab,
                            ) { klass ->
                                viewModel.reloadDestination(klass)
                            }
                        }
                        // Desktop only: the content sits in its own rounded panel floating on a
                        // pure black window, Spotify style, while the rail stays flat black
                        // outside it. Phones keep one continuous surface — the inset only reads
                        // as deliberate when there is a window frame around it.
--- upstream (dropped)
                        // Everything left of Now Playing. On Desktop the capsule player sits on the centre of
                        // this whole area, sidebar included, so it lives here rather than in the content panel,
                        // which is both narrower than the capsule and clipped; and the area is what its glass
                        // records, so the part over the sidebar refracts the sidebar instead of nothing.
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/App.kt
```
--- yours (kept)
                                .then(
                                    if (isDesktopShell) {
                                        Modifier
                                            .padding(8.dp)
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
                                        if ((isLiquidGlassEnabled == TRUE || getPlatform() == Platform.Desktop) &&
                                            isTablet &&
                                            !isInFullscreen
                                        ) {
--- upstream (dropped)
                                .fillMaxHeight(),
                        ) {
                            Row(
                                Modifier
                                    .fillMaxSize()
                                    .then(
                                        // The Desktop capsule player's glass refracts this. Off, the capsule
                                        // draws flat and nothing reads the recording, so skip it.
                                        if (isLiquidGlassEnabled == TRUE && isDesktopShell && isTablet && !isInFullscreen) {
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/App.kt
```
--- yours (kept)
                                    ).hazeSource(hazeState),
                            ) {
                                CompositionLocalProvider(
                                    LocalAppDialogOpen provides appDialogOpen,
                                    LocalNowPlayingOpen provides isShowNowPlaylistScreen,
                                    LocalUserStarted provides userStarted,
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
                            this@Row.AnimatedVisibility(
                                modif--- upstream (dropped)
                                    ),
                            ) {
                                if (isTablet && !isInFullscreen) {
                                    if (isDesktopShell) {
                                        DesktopSidebar(
                                            navController = navController,
                                            containerColor = desktopPanel,
                                            showAnalyticsTab = showAnalyticsTab,
                                            showMixForYouTab = showMixForYouTab,
                                            // No end padding: the content panel's own 8dp is the gap between the two.
                                            modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
                                        ) { klass ->
                                            viewModel.reloadDestination(klass)
                                        }
                                    } else {
                                        AppNavigationRail(
                                            navController = navController,
                                            showAnalyticsTab = showAnalyticsTab,
                                            showMixForYouTab = showMixForYouTab,
                                        ) { klass ->
                                            viewModel.reloadDestination(klass)
                                        }
              ```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/App.kt
```
--- yours (kept)
                                        .fillMaxWidth(0.35f),
                                ) {
                                    Spacer(Modifier.width(8.dp))
--- upstream (dropped)
                                        // The width Now Playing has always had: `fillMaxWidth(0.35f)` of what the
                                        // 80dp NavigationRail left in this Row. The rail and the sidebar now sit
                                        // inside the weighted Box, so that share is taken by hand from the Row's
                                        // own width; otherwise it would follow the sidebar. On Desktop it is 8dp
                                        // less, the spacer it no longer has, so the card keeps its exact size.
                                        .layout { measurable, constraints ->
                                            val width =
                                                (
                                                    ((constraints.maxWidth - 80.dp.roundToPx()) * 0.35f).roundToInt() -
                                                        if (isDesktopShell) 8.dp.roundToPx() else 0
                                                ).coerceIn(0, constraints.maxWidth)
                                            val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                                            layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
                                        },
                                ) {
                                    // On Desktop the content panel's own 8dp end padding is already the gap,
  ```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/di/ViewModelModule.kt
```
--- yours (kept)
import com.rnfverse.rnfmusic.viewModel.DockCustomizeViewModel
import com.rnfverse.rnfmusic.viewModel.HomeCustomizeViewModel
--- upstream (dropped)
import com.rnfverse.rnfmusic.viewModel.CommentsViewModel
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/di/ViewModelModule.kt
```
--- yours (kept)
            DockCustomizeViewModel(
--- upstream (dropped)
            BrowseViewModel(
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/di/ViewModelModule.kt
```
--- yours (kept)
            HomeCustomizeViewModel(
                get(),
            )
        }
        viewModel {
            LocalSongsViewModel(
                get(),
            )
        }
        viewModel {
            OnboardingViewModel(
                get(),
            )
        }
        viewModel {
            NightModeViewModel(
                get(),
                get(),
--- upstream (dropped)
            LibrarySidebarViewModel(
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/extension/UIExt.kt
```
--- yours (kept)
                        colors = colors,
--- upstream (dropped)
                        colorStops = easedColorStops(colors),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/extension/UIExt.kt
```
--- yours (kept)
                var step = STEP_MS
        for (row in firstOnPage until minOf(index, firstOnPage + MAX_ROWS)) {
--- upstream (dropped)
        var step = 50f
        for (row in firstOnPage until index) {
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
```
--- yours (kept)
                .weight(1f)
                .padding(start = 10.dp),
--- upstream (dropped)
                .weight(1f),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
```
--- yours (kept)
                style =
                    if (com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.homeRnf) {
                        typo().headlineMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    } else {
                        typo().headlineMedium
                    },
--- upstream (dropped)
                style = typo().headlineMedium,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
```
--- yours (kept)
            TextButton(
                onClick = { navController.navigateToMoreEndpoint(moreEndpoint, data.title) },
                colors =
                    ButtonDefaults
                        .textButtonColors()
                        .copy(contentColor = MaterialTheme.colorScheme.onSurface),
            ) {
                Text(stringResource(Res.string.more), style = typo().bodySmall)
            }
        } else if (data.playAllEndpoint != null) {
            TextButton(
                onClick = onPlayAll,
                colors =
                    ButtonDefaults
                        .textButtonColors()
                        .copy(contentColor = MaterialTheme.colorScheme.onSurface),
            ) {
                Text(stringResource(Res.string.play_all), style = typo().bodySmall)
            }
--- upstream (dropped)
            SectionHeaderButton(
                text = stringResource(Res.string.more),
                onClick = { navController.navigateToMoreEndpoint(moreEndpoint, data.title) },
            )
        } else if (data.playAllEndpoint != null) {
            SectionHeaderButton(text = stringResource(Res.string.play_all), onClick = onPlayAll)
        }
    }
}

/**
 * The "More" / "Play all" button beside a section title. Material reserves 48dp around every
 * clickable and gives a button a 40dp minimum height, which made a header carrying this button
 * 20dp taller than one without it. This one is only its text plus 2dp above and below, so a header
 * with the button and a header without it stand the same height. Fingers still get a 48dp target:
 * Compose widens the touch bounds of anything smaller than that on its own.
 */
@Composable
fun SectionHeaderButton(
    text: String,
    onClick: () -> Unit,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        TextButton(
            onClick = onClick,
            // Any non-zero minimum here keeps TextButton's own 40dp minimum height from applying.
            modifier = Modifier.defaultMinSize(minHeight = 1.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
            colors =
                ButtonDefaults
                    .textButtonColors()
                    .copy(contentColor = MaterialTheme.colorScheme.onSurface),
        ) {
     ```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
```
--- yours (kept)
            playlistName = title,
--- upstream (dropped)
            playlistName = "\"$title\" ${getStringBlocking(Res.string.radio)}",
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
```
--- yours (kept)
                            ),
--- upstream (dropped)
                            ).hoverZoom(hovered),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
```
--- yours (kept)
                LazyRow(verticalAlignment = Alignment.CenterVertically) {
--- upstream (dropped)
                val subtitleRowState = rememberLazyListState()
                LazyRow(
                    modifier = Modifier.mouseDragScroll(subtitleRowState),
                    state = subtitleRowState,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
```
--- yours (kept)
                            ),
--- upstream (dropped)
                            ).hoverZoom(hovered),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
```
--- yours (kept)
                    placeholder = rememberHolderPainter(isVideo = true),
                    error = rememberHolderPainter(isVideo = true),
--- upstream (dropped)
                    placeholder = rememberHolderPainter(),
                    error = rememberHolderPainter(),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
```
--- yours (kept)
                            ),
--- upstream (dropped)
                            ).hoverZoom(hovered),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
```
--- yours (kept)
private fun LiveBadge(modifier: Modifier = Modifier) {
--- upstream (dropped)
internal fun LiveBadge(modifier: Modifier = Modifier) {
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
```
--- yours (kept)
                placeholder = rememberHolderPainter(isVideo = true),
                error = rememberHolderPainter(isVideo = true),
--- upstream (dropped)
                placeholder = rememberHolderPainter(),
                error = rememberHolderPainter(),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
```
--- yours (kept)
                Modifier.padding(
                    10.dp,
                ),
--- upstream (dropped)
                Modifier
                    .padding(
                        10.dp,
                    ).mouseDragScroll(rowState),
            state = rowState,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AppBottomNavigationBar.kt
```
--- yours (kept)
        dockTabs(showAnalyticsTab, showMixForYouTab)
--- upstream (dropped)
        listOfNotNull(
            BottomNavScreen.Home,
            BottomNavScreen.MixForYou.takeIf { showMixForYouTab },
            BottomNavScreen.Analytics.takeIf { showAnalyticsTab },
            BottomNavScreen.Library,
            BottomNavScreen.Search,
        )
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AppBottomNavigationBar.kt
```
--- yours (kept)
        dockTabs(showAnalyticsTab, showMixForYouTab)
--- upstream (dropped)
        listOfNotNull(
            BottomNavScreen.Home,
            BottomNavScreen.MixForYou.takeIf { showMixForYouTab },
            BottomNavScreen.Analytics.takeIf { showAnalyticsTab },
            BottomNavScreen.Library,
            BottomNavScreen.Search,
        )
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AppBottomNavigationBar.kt
```
--- yours (kept)
    LaunchedEffect(bottomNavScreens.map { it.ordinal }) {
        if (bottomNavScreens.none { it.ordinal == selectedIndex }) {
            selectedIndex = bottomNavScreens.first().ordinal
        }
    }
    NavigationRail {
        Spacer(Modifier.height(16.dp))
        Box(Modifier.padding(horizontal = 16.dp)) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(Res.drawable.circle_app_icon),
                    contentDescription = null,
                    modifier =
                        Modifier
                            .height(32.dp)
                            .clip(CircleShape),
                )
            }
        }
--- upstream (dropped)
    // Transparent, not the default `surface`: the rail sits on the Desktop window (pure black/white)
    // and on the page background on tablets, and must read as part of whatever is behind it.
    NavigationRail(containerColor = Color.Transparent) {
        Spacer(Modifier.height(16.dp))
        Image(
            painter = painterResource(Res.drawable.circle_app_icon),
            contentDescription = null,
            modifier =
                Modifier
                    .padding(horizontal = 16.dp)
                    .size(48.dp),
        )
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AppleMusicLyricsLines.kt
```
--- yours (kept)
            // RnfMusic style: the sung line is painted with the brand gradient (a brush, so no colour).
            color = if (isCurrent && RnfUiPrefs.lyricsRnf) Color.Unspecified else if (isCurrent) Color.White else AppleMusicInactiveLineColor,
            style =
                typo().headlineLarge
                    .copy(
                        fontSize = AppleMusicLyricFontSize,
                        lineHeight = AppleMusicLyricLineHeight,
                    ).let { base ->
                        if (isCurrent && RnfUiPrefs.lyricsRnf) base.copy(brush = RnfColors.coverLyricGradient(RnfUiPrefs.coverStart, RnfUiPrefs.coverEnd)) else base
                    },
--- upstream (dropped)
            color = if (isCurrent) Color.White else AppleMusicInactiveLineColor,
            style =
                typo().headlineLarge.copy(
                    fontSize = AppleMusicLyricFontSize,
                    lineHeight = AppleMusicLyricLineHeight,
                ),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/CollapsingToolbar.kt
```
--- yours (kept)
            placeholder = rememberHolderPainter(isVideo = true),
            error = rememberHolderPainter(isVideo = true),
--- upstream (dropped)
            placeholder = rememberHolderPainter(),
            error = rememberHolderPainter(),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/FullscreenLyricsContent.kt
```
--- yours (kept)
        (fullscreenLyricsStyle == DataStoreManager.LYRICS_STYLE_APPLE_MUSIC || fullscreenLyricsStyle == DataStoreManager.LYRICS_STYLE_RNF) &&
            isLyricsBlurSupported()
--- upstream (dropped)
        fullscreenLyricsStyle == DataStoreManager.LYRICS_STYLE_APPLE_MUSIC && isLyricsBlurSupported()
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/FullscreenLyricsContent.kt
```
--- yours (kept)
                    Column {
                        // Real Slider
                        Box(
                            Modifier
                                .padding(
                                    top = 15.dp,
                                ).padding(horizontal = 40.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Crossfade(timelineState.loading) {
                                    if (it) {
                                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                                            LinearProgressIndicator(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height(4.dp)
                                                        .padding(
                                                            horizontal = 3.dp,
                                                        ).clip(
                                                            RoundedC--- upstream (dropped)
                    LeftToRight {
                        Column {
                            // Real Slider
                            Box(
                                Modifier
                                    .padding(
                                        top = 15.dp,
                                    ).padding(horizontal = 40.dp),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .height(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Crossfade(timelineState.loading) {
                                        if (it) {
                                            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                                                LinearProgressIndicator(
                                                    modifier =
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .height(4.dp)
                                                            .padding(
                                                                horizontal = 3.dp```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/FullscreenLyricsContent.kt
```
--- yours (kept)
                            item {
                                // Control Buttons - Animated visibility
                                AnimatedVisibility(
                                    visible = showControlButtons,
                                    enter =
                                        expandVertically(
                                            tween(300),
                                        ),
                                    exit =
                                        shrinkVertically(
                                            tween(300),
                                        ),
                                ) {
                                    PlayerControlLayout(controllerState) {
                                        sharedViewModel.onUIEvent(it)
                                    }
                                }
                                AnimatedVisibility(
                                    visible = showControlButtons,
                                    enter =
                                        expandVertically(
                                            tween(300),
                                        ),
                                    exit =
                                        shrinkVertically(
                                            tween(300),
                                        ),
                                ) {
                                    // List Bottom Buttons
      --- upstream (dropped)
                                    Spacer(
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/FullscreenLyricsContent.kt
```
--- yours (kept)
                                                .padding(horizontal = 40.dp),
                                    ) {
                                        IconButton(
                                            modifier =
                                                Modifier
                                                    .size(24.dp)
                                                    .aspectRatio(1f)
                                                    .align(Alignment.CenterStart)
                                                    .clip(
                                                        CircleShape,
                                                    ),
                                            onClick = {
                                                showInfoBottomSheet = true
                                                showControlButtons = true
                                            },
--- upstream (dropped)
                                                .height(5.dp),
                                    )
                                }

                                item {
                                    // Control Buttons - Animated visibility
                                    AnimatedVisibility(
                                        visible = showControlButtons,
                                        enter =
                                            expandVertically(
                                                tween(300),
                                            ),
                                        exit =
                                            shrinkVertically(
                                                tween(300),
                                            ),
                                    ) {
                                        PlayerControlLayout(controllerState) {
                                            sharedViewModel.onUIEvent(it)
                                        }
                                    }
                                    AnimatedVisibility(
                                        visible = showControlButtons,
                                        enter =
                                            expandVertically(
                                                tween(300),
                                            ),
                                        exit =
                          ```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/FullscreenLyricsContent.kt
```
--- yours (kept)
                                                    showQueueBottomSheet = true
                                                    showControlButtons = true
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = SimpIcons.QueueMusic,
                                                    tint = Color.White,
                                                    contentDescription = "",
                                                )
--- upstream (dropped)
                                                    showInfoBottomSheet = true
                                                    showControlButtons = true
                                                },
                                            ) {
                                                Icon(imageVector = SimpIcons.Info, tint = Color.White, contentDescription = "")
                                            }
                                            Row(
                                                Modifier.align(Alignment.CenterEnd),
                                            ) {
                                                Spacer(modifier = Modifier.size(8.dp))
                                                IconButton(
                                                    modifier =
                                                        Modifier
                                                            .size(24.dp)
                                                            .aspectRatio(1f)
                                                            .clip(
                                                                CircleShape,
                                                            ),
                                                    onClick = {
                                                        showQueueBottomSheet = true
                                                        showControlButtons = true
                          ```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/LiquidGlassAppBottomNavigationBar.kt
```
--- yours (kept)

    // Your artists as one continuous mix.
    data object RnfMix : BottomNavScreen(
        ordinal = 5,
        destination = RnfMixDestination,
        title = Res.string.rnfmix_title,
        icon = {
            Icon(
                imageVector = SimpIcons.Shuffle,
                contentDescription = null,
            )
        },
    )
--- upstream (dropped)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/LyricsView.kt
```
--- yours (kept)
    val appleStyle =
        (lyricsStyle == DataStoreManager.LYRICS_STYLE_APPLE_MUSIC || lyricsStyle == DataStoreManager.LYRICS_STYLE_RNF) &&
            isLyricsBlurSupported()
    // The RnfMusic style is the Apple-style renderer (focus, blur, one-after-another motion) with the
    // brand gradient on the sung line; the line component reads this flag.
    val rnfLyricsLook = lyricsStyle == DataStoreManager.LYRICS_STYLE_RNF && isLyricsBlurSupported()
    androidx.compose.runtime.SideEffect { com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.lyricsRnf = rnfLyricsLook }
--- upstream (dropped)
    val appleStyle = lyricsStyle == DataStoreManager.LYRICS_STYLE_APPLE_MUSIC && isLyricsBlurSupported()
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/LyricsView.kt
```
--- yours (kept)
            withFrameNanos { frameNanos ->
--- upstream (dropped)
            withInfiniteAnimationFrameNanos { frameNanos ->
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/ModalBottomSheet.kt
```
--- yours (kept)
                            when (uiState.songUIState.downloadState) {
                                DownloadState.STATE_NOT_DOWNLOADED -> Res.string.download
                                DownloadState.STATE_DOWNLOADING -> Res.string.downloading
                                DownloadState.STATE_DOWNLOADED -> Res.string.downloaded
                                DownloadState.STATE_PREPARING -> Res.string.downloading
                                else -> Res.string.download
--- upstream (dropped)
                            if (downloadBlockedAsLive) {
                                Res.string.download_disabled_live
                            } else {
                                when (uiState.songUIState.downloadState) {
                                    DownloadState.STATE_NOT_DOWNLOADED -> Res.string.download
                                    DownloadState.STATE_DOWNLOADING -> Res.string.downloading
                                    DownloadState.STATE_DOWNLOADED -> Res.string.downloaded
                                    DownloadState.STATE_PREPARING -> Res.string.downloading
                                    else -> Res.string.download
                                }
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/ModalBottomSheet.kt
```
--- yours (kept)
/** The Add to queue label, with the reason in brackets while it is blocked. */
fun AddToQueueBlock?.addToQueueLabel(): StringResource =
    when (this) {
        null -> Res.string.add_to_queue
--- upstream (dropped)
/**
 * The Add to queue label, with the reason in brackets while it is blocked. With nothing queued it
 * reads "Create a new queue and add to play", since adding there starts a new queue and plays it (#2596).
 */
@Composable
fun AddToQueueBlock?.addToQueueLabel(): StringResource {
    val queueData by koinInject<MediaPlayerHandler>().queueData.collectAsState()
    return when (this) {
        null -> if (queueData?.data?.listTracks.isNullOrEmpty()) Res.string.create_new_queue_and_play else Res.string.add_to_queue
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/ModalBottomSheet.kt
```
--- yours (kept)
                    modifier = Modifier.padding(horizontal = 10.dp),
--- upstream (dropped)
                    modifier =
                        Modifier
                            .padding(horizontal = 10.dp)
                            // The sheet is handed no insets, so nothing else lifts the list above the keyboard.
                            // Navigation bars are left out: EndOfModalBottomSheet already pads for them.
                            .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars)),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/ModalBottomSheet.kt
```
--- yours (kept)
                                    .padding(horizontal = 15.dp)
--- upstream (dropped)
                                    .padding(horizontal = 12.dp)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/ModalBottomSheet.kt
```
--- yours (kept)
                    if ((listLocalPlaylist.isEmpty() && !isYouTubePlaylistClicked) ||
                        (listYouTubePlaylist.isEmpty() && isYouTubePlaylistClicked)
--- upstream (dropped)
                    val keyword = query.trim()
                    val shownLocalPlaylist =
                        remember(listLocalPlaylist, keyword) { listLocalPlaylist.filter { it.title.contains(keyword, ignoreCase = true) } }
                    val shownYouTubePlaylist =
                        remember(listYouTubePlaylist, keyword) { listYouTubePlaylist.filter { it.title.contains(keyword, ignoreCase = true) } }
                    // While searching, the list takes the rest of the sheet. Otherwise the sheet resizes with every
                    // keystroke and drags the field along with it.
                    val listModifier = if (isSearchFocused || query.isNotEmpty()) Modifier.weight(1f) else Modifier
                    if ((shownLocalPlaylist.isEmpty() && !isYouTubePlaylistClicked) ||
                        (shownYouTubePlaylist.isEmpty() && isYouTubePlaylistClicked)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/ModalBottomSheet.kt
```
--- yours (kept)
                            text = stringResource(Res.string.no_playlist_found),
                            style = typo().labelSmall,
                            modifier = Modifier.padding(20.dp),
                            color = rememberSurfaceDarkColors().disabled,
                        )
                    } else {
                        Crossfade(isYouTubePlaylistClicked) { clicked ->
                            if (clicked) {
                                LazyColumn {
                                    items(listYouTubePlaylist) { playlist ->
--- upstream (dropped)
                            text = stringResource(if (tabHasPlaylists) Res.string.no_results_found else Res.string.no_playlist_found),
                            style = typo().labelSmall,
                            modifier = listModifier.padding(20.dp),
                            color = rememberSurfaceDarkColors().disabled,
                        )
                    } else {
                        Crossfade(isYouTubePlaylistClicked, modifier = listModifier) { clicked ->
                            if (clicked) {
                                LazyColumn {
                                    items(shownYouTubePlaylist) { playlist ->
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/ModalBottomSheet.kt
```
--- yours (kept)
                                    items(listLocalPlaylist) { playlist ->
--- upstream (dropped)
                                    items(shownLocalPlaylist) { playlist ->
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/MoodCategoryCard.kt
```
--- yours (kept)
                                ).drawBehind {
                    // Faint RnfMusic logo in the corner (no white dot behind it).
                    val radius = size.height * 0.09f
                    val centerX = size.width - radius * 2f
--- upstream (dropped)
                ).drawBehind {
                    // PlaylistThumbnailPainter sizes the badge off the width because its tile is
                    // square. This one is 2:1, so the same fractions would double it — anchor on
                    // the height instead to keep the badge the size the eye expects.
                    val radius = size.height * 0.09f
                    // The corner opposite the title, which starts on the right in a right-to-left
                    // language; drawn at a fixed right corner, the badge sat on top of the title.
                    val centerX = if (layoutDirection == LayoutDirection.Rtl) radius * 2f else size.width - radius * 2f
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/MoodCategoryCard.kt
```
--- yours (kept)
                            draw(badgeSize, alpha = 0.3f)
--- upstream (dropped)
                            draw(badgeSize, alpha = 0.2f)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/PlaylistThumbnail.kt
```
--- yours (kept)
private fun generateGradientFromTitle(title: String): List<Color> {
--- upstream (dropped)
internal fun generateGradientFromTitle(title: String): List<Color> {
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
--- upstream (dropped)
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
import androidx.compose.material3.ButtonDefaults
--- upstream (dropped)
import androidx.compose.material3.Button
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
import com.rnfverse.rnfmusic.ui.component.RippleIconButton
--- upstream (dropped)
import com.rnfverse.rnfmusic.ui.component.SectionHeaderButton
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
import com.rnfverse.rnfmusic.ui.icon.Settings
--- upstream (dropped)
import com.rnfverse.rnfmusic.ui.icon.Person
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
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
--- upstream (dropped)
// The height the first item lost with the old app bar (64dp + the 50dp chip row, now one 56dp row) and
// the Welcome back row (81dp), which Home's top glow still has to cover.
private val HomeGlowOverflow = 140.dp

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
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
    // Sections the user switched off in Settings -> Customize home screen.
    val homeCustomize: HomeCustomizeViewModel = koinViewModel()
    val hiddenSections by homeCustomize.hidden.collectAsStateWithLifecycle()
    val homeStyle by homeCustomize.homeStyle.collectAsStateWithLifecycle()
    androidx.compose.runtime.SideEffect {
        com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.homeRnf = homeStyle == HomeCustomizeViewModel.STYLE_RNF
    }
    val visibleHomeData = remember(homeData, hiddenSections) { homeData.filter { it.title !in hiddenSections } }
    LaunchedEffect(homeData) { homeCustomize.rememberShelfTitles(homeData.map { it.title }) }
    // Night mode: when the app opens at night, ask which kind of music to play.
    val nightViewModel: NightModeViewModel = koinViewModel()
    var showNightMode by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (nightViewModel.shouldPrompt()) showNightMode = true }
    if (showNightMode) {
        com.rnfverse.rnfmusic.ui.component.NightModeSheet(onDismiss = { showNightMode = false })
    }
--- upstream (dropped)
    // Any shelf YouTube heads with the listener's own avatar over its title (Listen again is one of
    // several). Home's header already shows the avatar, so those shelves drop it and keep their name
    // and title. Matched on the name rather than on any shelf title, the way the old Welcome back row did.
    val homeShelves =
        remember(homeData, accountInfo) {
            val accountName = accountInfo?.first
            if (accountName.isNullOrBlank()) {
                homeData
            } else {
                homeData.map {
                    if (it.subtitle.equals(accountName, ignoreCase = true)) it.copy(thumbnail = null) else it
                }
            }
        }
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
        // RnfMusic: no upstream promo prompts (review, blog, GitHub star, lyrics-sharing request).
        showReviewDialog = false
        showBlogPromoDialog = false
        showFootgunsDialog = false
        showRequestShareLyricsPermissions = false
--- upstream (dropped)
        if (openAppTime >= 10 && openAppTime % 10 == 0 && openAppTime <= 50) {
            showReviewDialog = true
        } else if ((openAppTime == 1 || openAppTime % 15 == 0) && openAppTime <= 60 && !shareLyricsPermissions) {
            showRequestShareLyricsPermissions = true
        } else if (openAppTime == 5) {
            // Blog promo: one-shot after 5 app opens, bump key suffix to re-promote later
            if (sharedViewModel.getString(BLOG_PROMO_KEY) != "true") {
                showBlogPromoDialog = true
            }
        } else if (openAppTime % 10 == 6 &&
            openAppTime <= 46 &&
            sharedViewModel.getString(FOOTGUNS_STAR_KEY) != "true"
        ) {
            // kotlin-footguns star prompt: 6, 16, 26, 36, 46 - one open after each review milestone,
            // and clear of the share-lyrics (15, 45) and blog-promo (5) milestones
            showFootgunsDialog = true
        } else {
            showReviewDialog = false
            showFootgunsDialog = false
            showRequestShareLyricsPermissions = false
        }
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
        val eligible = eligiblePromos(promos, VersionManager.getVersionName(), language, localTracking, youTubeLoggedIn)
--- upstream (dropped)
        val os = osRequirementOf(getPlatform().osName())
        val eligible = eligiblePromos(promos, VersionManager.getVersionName(), language, localTracking, youTubeLoggedIn, os)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
                        if (com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.homeRnf) {
                            item(key = "rnf_home_header") {
                                com.rnfverse.rnfmusic.ui.component.RnfHomeHeader(
                                    onOpenRnfMix = { navController.navigate(com.rnfverse.rnfmusic.ui.navigation.destination.library.RnfMixDestination) },
                                    onOpenAnalytics = { navController.navigate(com.rnfverse.rnfmusic.ui.navigation.destination.home.AnalyticsDestination) },
                                )
                            }
                        }
                        itemsIndexed(visibleHomeData, key = { _, item ->
--- upstream (dropped)
                        itemsIndexed(homeShelves, key = { _, item ->
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
                                                .angledGradientBackground(listOf(animatedColor, pageBackground), 25f),
--- upstream (dropped)
                                                // The glow used to reach down past the old app bar and
                                                // the Welcome back row, both gone with the Spotify
                                                // header. It keeps that reach by running on below the
                                                // first item instead of making the item taller; what
                                                // runs over is the scrim's tail, already faded out.
                                                .layout { measurable, constraints ->
                                                    val height = constraints.maxHeight + HomeGlowOverflow.roundToPx()
                                                    val placeable =
                                                        measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                                                    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                                                }.angledGradientBackground(listOf(animatedColor, pageBackground), 25f),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
                                                    .height(180.dp)
--- upstream (dropped)
                                                    // A share of the glow, not a fixed 180dp: on a glow
                                                    // ~560dp tall, 180dp made a long flat field that
                                                    // dropped off in one short step.
                                                    .fillMaxHeight(0.6f)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
                                                with(LocalDensity.current) { topAppBarHeightPx.toDp() },
--- upstream (dropped)
                                                with(LocalDensity.current) { topAppBarHeightPx.toDp() } + 8.dp,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
                            items(
                                if (HomeCustomizeViewModel.KEY_NEW_RELEASES in hiddenSections) emptyList() else newRelease,
                                key = { it.hashCode() },
                            ) {
--- upstream (dropped)
                            items(newRelease, key = { it.hashCode() }) {
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
                                    visible = moodMomentAndGenre != null && HomeCustomizeViewModel.KEY_MOODS !in hiddenSections,
--- upstream (dropped)
                                    visible = moodMomentAndGenre != null,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
                            if (HomeCustomizeViewModel.KEY_CHARTS !in hiddenSections) item {
--- upstream (dropped)
                            item {
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
                                },
--- upstream (dropped)
                                } + 8.dp,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
            targetState = scrollState.firstVisibleItemIndex == 0 && scrollState.firstVisibleItemScrollOffset == 0,
--- upstream (dropped)
            targetState = atTop,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
                AnimatedVisibility(
                    visible = isScrollingUp,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    HomeTopAppBar(navController)
                }
                AnimatedVisibility(
                    visible = !isScrollingUp,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Spacer(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.statusBars,
                                ),
--- upstream (dropped)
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
                    ```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
                            .horizontalScroll(chipRowState)
                            .padding(vertical = 8.dp, horizontal = 15.dp)
                            .background(Color.Transparent),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOfHomeChip.forEach { id ->
                        val isSelected =
                            when (params) {
                                HOME_PARAMS_RELAX -> id == Res.string.relax
                                HOME_PARAMS_SLEEP -> id == Res.string.sleep
                                HOME_PARAMS_ENERGIZE -> id == Res.string.energize
                                HOME_PARAMS_SAD -> id == Res.string.sad
                                HOME_PARAMS_ROMANCE -> id == Res.string.romance
                                HOME_PARAMS_FEEL_GOOD -> id == Res.string.feel_good
                                HOME_PARAMS_WORKOUT -> id == Res.string.workout
                                HOME_PARAMS_PARTY -> id == Res.string.party
                                HOME_PARAMS_COMMUTE -> id == Res.string.commute
                                HOME_PARAMS_FOCUS -> id == Res.string.focus
                                else -> id == Res.string.all
                            }
                        Chip(
                            isAnimated = loading,
                            isSelected = isSelected,
                            text = stringResource(id),
                 --- upstream (dropped)
                            .fillMaxWidth()
                            .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.padding(start = 16.dp, end = 8.dp)) {
                        HomeAccountButton(
                            accountName = accountInfo?.first,
                            thumbnailUrl = accountInfo?.second,
                            navController = navController,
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
                     ```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTopAppBar(navController: NavController) {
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
        acti--- upstream (dropped)
/**
 * Fades each end of the chip strip out (a DstIn mask) while chips wait past that edge, so the row
 * reads as running on rather than cut off. [start] and [end] ease each fade in and out and are read
 * at draw time. Smoothstep, like every fade in the app: a linear ramp shows a line where it begins.
 */
internal fun Modifier.chipStripEdgeFades(
    width: Dp,
    start: () -> Float,
    end: () -> Float,
): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val fadePx = width.toPx().coerceAtMost(size.width / 2f)
            val startFade = start()
            if (startFade > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(colorStops = chipFadeStops(startFade, fadingOut = false), startX = 0f, endX = fadePx),
                    blendMode = BlendMode.DstIn,
                )
            }
            val endFade = end()
            if (endFade > 0f) {
                drawRect(
                    brush =
                        Brush.horizontalGradient(
                            colorStops = chipFadeStops(endFade, fadingOut = true),
                            startX = size.width - fadePx,
                            endX = size.width,
                        ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }

// Opaque → transparent left to right when [fadingOut], the other way round otherwise; ```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
                TextButton(
                    onClick = { viewModel.playAll(homeItem) },
                    colors =
                        ButtonDefaults
                            .textButtonColors()
                            .copy(contentColor = MaterialTheme.colorScheme.onSurface),
                ) {
                    Text(stringResource(Res.string.play_all), style = typo().bodySmall)
                }
--- upstream (dropped)
                SectionHeaderButton(
                    text = stringResource(Res.string.play_all),
                    onClick = { viewModel.playAll(homeItem) },
                )
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
            modifier = Modifier.height(256.dp),
--- upstream (dropped)
            modifier = Modifier.height(256.dp).mouseDragScroll(lazyListState, snapperFlingBehavior),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
                modifier = Modifier.height(210.dp),
--- upstream (dropped)
                modifier = Modifier.height(210.dp).mouseDragScroll(gridState, flingBehavior),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
    val snapperFlingBehavior2 = rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyGridState = lazyListState2))
--- upstream (dropped)
    // Start, not the default Center: a centred column leaves the one before it cut through its rank.
    val snapperFlingBehavior2 =
        rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyGridState = lazyListState2, snapPosition = SnapPosition.Start))
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
            LazyRow(flingBehavior = snapperFlingBehavior) {
--- upstream (dropped)
            LazyRow(
                modifier = Modifier.mouseDragScroll(lazyListState, snapperFlingBehavior),
                state = lazyListState,
                flingBehavior = snapperFlingBehavior,
            ) {
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
            modifier = Modifier.height(240.dp),
--- upstream (dropped)
            modifier = Modifier.height(240.dp).mouseDragScroll(lazyListState2, snapperFlingBehavior2),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
```
--- yours (kept)
            val podcastFlingBehavior = rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyGridState = podcastGridState))
            LazyHorizontalGrid(
                rows = GridCells.Fixed(3),
                modifier = Modifier.height(240.dp),
--- upstream (dropped)
            val podcastFlingBehavior =
                rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyGridState = podcastGridState, snapPosition = SnapPosition.Start))
            LazyHorizontalGrid(
                rows = GridCells.Fixed(3),
                modifier = Modifier.height(240.dp).mouseDragScroll(podcastGridState, podcastFlingBehavior),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/NotificationScreen.kt
```
--- yours (kept)
                    items(it, key = { n -> n.id }) { notification ->
                        DismissibleNotification(
                            notification = notification,
                            navController = navController,
                            onDelete = { viewModel.delete(notification.id) },
--- upstream (dropped)
                    items(it) { notification ->
                        NotificationItem(
                            notification = notification,
                            navController,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/NotificationScreen.kt
```
--- yours (kept)
                Modifier.padding(top = 15.dp),
--- upstream (dropped)
                Modifier.padding(top = 15.dp).mouseDragScroll(singlesRowState),
                state = singlesRowState,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/NotificationScreen.kt
```
--- yours (kept)
}
/** A notification you can swipe away in either direction, or remove with its cross. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun DismissibleNotification(
    notification: NotificationEntity,
    navController: NavController,
    onDelete: () -> Unit,
) {
    val state =
        androidx.compose.material3.rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                if (value != androidx.compose.material3.SwipeToDismissBoxValue.Settled) {
                    onDelete()
                    true
                } else {
                    false
                }
            },
        )
    androidx.compose.material3.SwipeToDismissBox(
        state = state,
        backgroundContent = {
            androidx.compose.foundation.layout.Box(
                androidx.compose.ui.Modifier
                    .fillMaxSize()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    .background(androidx.compose.ui.graphics.Color(0x33FF4D4D))
                    .padding(horizontal = 24.dp),
                contentAlignment =
                    if (state.dismissDirection == androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd) {
                        androidx.compose.ui.Alignment.CenterStart
                    } else {
                        androidx.compose.ui.Alignment.CenterEnd
                    },
            ) {
                androidx.c--- upstream (dropped)
}
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/SettingScreen.kt
```
--- yours (kept)
import rnfmusic.composeapp.generated.resources.rnfverse_dev
--- upstream (dropped)
import rnfmusic.composeapp.generated.resources.maxrave_dev
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/SettingScreen.kt
```
--- yours (kept)
    val nowPlayingStyle by sharedViewModel.getNowPlayingStyle().collectAsStateWithLifecycle(DataStoreManager.NOW_PLAYING_STYLE_RNF)
    val lyricsStyle by sharedViewModel.getLyricsStyle().collectAsStateWithLifecycle(DataStoreManager.LYRICS_STYLE_RNF)
--- upstream (dropped)
    val nowPlayingStyle by sharedViewModel.getNowPlayingStyle().collectAsStateWithLifecycle(DataStoreManager.NOW_PLAYING_STYLE_SPOTIFY)
    val lyricsStyle by sharedViewModel.getLyricsStyle().collectAsStateWithLifecycle(DataStoreManager.LYRICS_STYLE_CLASSIC)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/SettingScreen.kt
```
--- yours (kept)
                SettingGroup(title = stringResource(Res.string.customize_home_group)) {
                    SettingItem(
                        title = stringResource(Res.string.customize_home),
                        subtitle = stringResource(Res.string.customize_home_subtitle),
                        onClick = { showHomeCustomize = true },
--- upstream (dropped)
                SettingGroup(
                    title = stringResource(Res.string.login_sync_section),
                    modifier = Modifier.onSizeChanged { devicesGroupHeightPx = it.height },
                ) {
                    SettingItem(
                        title =
                            stringResource(
                                if (getPlatform() == Platform.Android) Res.string.login_sync_android_title else Res.string.login_sync_desktop_title,
                            ),
                        subtitle =
                            stringResource(
                                if (getPlatform() == Platform.Android) {
                                    Res.string.login_sync_android_description
                                } else {
                                    Res.string.login_sync_desktop_description
                                },
                            ),
                        onClick = { showLoginSyncDialog = true },
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/SettingScreen.kt
```
--- yours (kept)
                    if (getPlatform() == Platform.Android) {
                        SettingItem(
                            title = stringResource(Res.string.enable_liquid_glass_effect),
                            subtitle = stringResource(Res.string.enable_liquid_glass_effect_description),
                            smallSubtitle = true,
                            switch = (enableLiquidGlass to { viewModel.setEnableLiquidGlass(it) }),
                            isEnable = getPlatform() == Platform.Android,
                        )
                    }
--- upstream (dropped)
                    SettingItem(
                        title = stringResource(Res.string.enable_liquid_glass_effect),
                        subtitle = stringResource(Res.string.enable_liquid_glass_effect_description),
                        smallSubtitle = true,
                        switch = (enableLiquidGlass to { viewModel.setEnableLiquidGlass(it) }),
                    )
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/analytics/AnalyticsScreen.kt
```
--- yours (kept)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = gutter),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (gutter == 0.dp) Arrangement.spacedBy(14.dp) else Arrangement.SpaceBetween,
    ) {
        StepArrow(SimpIcons.ArrowBackIosNew, enabled = true) { onStep(-1) }
        Text(
            text = if (start != null && end != null) formatPeriodSpan(start, end) else "",
            style = typo().bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        StepArrow(SimpIcons.ArrowForwardIos, enabled = uiState.canStepForward) { onStep(1) }
--- upstream (dropped)
    // The arrows follow the timeline, earlier on the left; the date between them keeps the
    // reading direction, or a right-to-left date would come out in the wrong order.
    val readingDirection = LocalLayoutDirection.current
    LeftToRight {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = gutter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (gutter == 0.dp) Arrangement.spacedBy(14.dp) else Arrangement.SpaceBetween,
        ) {
            StepArrow(SimpIcons.ArrowBackIosNew, enabled = true) { onStep(-1) }
            CompositionLocalProvider(LocalLayoutDirection provides readingDirection) {
                Text(
                    text = if (start != null && end != null) formatPeriodSpan(start, end) else "",
                    style = typo().bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
            StepArrow(SimpIcons.ArrowForwardIos, enabled = uiState.canStepForward) { onStep(1) }
        }
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/analytics/AnalyticsScreen.kt
```
--- yours (kept)
            TextButton(
                onClick = onMore,
                colors =
                    ButtonDefaults
                        .textButtonColors()
                        .copy(contentColor = MaterialTheme.colorScheme.onSurface),
            ) {
                Text(stringResource(Res.string.more), style = typo().bodySmall)
            }
--- upstream (dropped)
            SectionHeaderButton(text = stringResource(Res.string.more), onClick = onMore)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/analytics/AnalyticsScreen.kt
```
--- yours (kept)
        SectionHeader(stringResource(Res.string.your_recently_played), gutter) {
            navController.navigate(RecentlySongsDestination)
        }
--- upstream (dropped)
        SectionHeader(stringResource(Res.string.your_recently_played), gutter)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/library/LibraryScreen.kt
```
--- yours (kept)
        modifier = Modifier.hazeSource(hazeState),
--- upstream (dropped)
        modifier = Modifier.then(if (LocalLiquidGlassEnabled.current) Modifier.layerBackdrop(chipBackdrop) else Modifier).hazeSource(hazeState),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/library/LibraryScreen.kt
```
--- yours (kept)
                            LibraryTilingBox(navController, libraryOverview)
                        }

                        item(key = "rnf_tiles") {
                            com.rnfverse.rnfmusic.ui.component.RnfTilesRow(
                                onOpenRnfMix = { navController.navigate(RnfMixDestination) },
                                onOpenAnalytics = { navController.navigate(com.rnfverse.rnfmusic.ui.navigation.destination.home.AnalyticsDestination) },
                            )
--- upstream (dropped)
                            LibraryTilingBox(navController, libraryOverview, cachedPreview)
                        }

                        // The reading is drawn from playback_event, so the card follows the same
                        // setting the Wrapped chip and the Analytics tab do.
                        if (localTrackingEnabled) {
                            item(key = "taste") {
                                val tasteState by tasteViewModel.uiState.collectAsStateWithLifecycle()
                                if (tasteState != TasteUiState.Hidden) {
                                    TasteCard(
                                        state = tasteState,
                                        onGenerate = tasteViewModel::generate,
                                        onOpenSettings = { navController.navigate(SettingsDestination) },
                                        onShare = { sharingTaste = it },
                                        modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                                    )
                                }
                            }
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/library/LibraryScreen.kt
```
--- yours (kept)
        var newTitle by remember { mutableStateOf("") }
        val showAddSheetState =
            rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
            )
        val hideEditTitleBottomSheet: () -> Unit =
            {
                coroutineScope.launch {
                    showAddSheetState.hide()
                    showAddSheet = false
                }
            }
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = showAddSheetState,
            containerColor = Color.Transparent,
            contentColor = Color.Transparent,
            dragHandle = null,
            scrimColor = Color.Black.copy(alpha = .5f),
        ) {
            Card(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                colors = CardDefaults.cardColors().copy(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Card(
                        modifier =
                            Modifier
                                .width(60.dp)
                                .height(4.dp),
                        --- upstream (dropped)
        CreateLocalPlaylistSheet(
            onDismiss = { showAddSheet = false },
            onCreate = viewModel::createPlaylist,
        )
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/library/LibraryScreen.kt
```
--- yours (kept)
            // The plus adds songs from the phone (opens the file chooser), as in the design.
            actions = {
                androidx.compose.material3.IconButton(onClick = { localSongsPicker.launch() }) {
                    androidx.compose.material3.Icon(
                        SimpIcons.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
--- upstream (dropped)
            // The Library bar had no actions slot at all — added for the Listen Together entry,
            // which the design canvas puts on Home AND Library.
            actions = {
                ListenTogetherIconButton { navController.navigate(ListenTogetherDestination) }
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/library/LibraryScreen.kt
```
--- yours (kept)
            LibraryChipType.entries.filter { it != LibraryChipType.CHART }.forEach { type ->
--- upstream (dropped)
            LibraryChipType.entries.forEach { type ->
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/other/CreditScreen.kt
```
--- yours (kept)
            text = stringResource(Res.string.rnfverse_dev),
--- upstream (dropped)
            text = stringResource(Res.string.maxrave_dev),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/other/CreditScreen.kt
```
--- yours (kept)
                    openUrl("https://rnfverse.dev")
--- upstream (dropped)
                    openUrl("https://maxrave.dev")
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/other/SearchScreen.kt
```
--- yours (kept)
            modifier = Modifier.fillMaxSize().hazeSource(hazeState),
--- upstream (dropped)
            modifier = Modifier.fillMaxSize().then(if (LocalLiquidGlassEnabled.current) Modifier.layerBackdrop(chipBackdrop) else Modifier).hazeSource(hazeState),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/NowPlayingScreen.kt
```
--- yours (kept)
        shape =
            RoundedCornerShape(
                topStart = (36f * closeProgress.value).dp,
                topEnd = (36f * closeProgress.value).dp,
            ),
    ) {
        Box(
            Modifier.graphicsLayer {
                val p = closeProgress.value
                val s = 1f - 0.07f * p
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 0f)
                clip = true
                shape = RoundedCornerShape((36f * p).dp)
            },
        ) {
            NowPlayingScreenContent(
                sharedViewModel = sharedViewModel,
                navController = navController,
                isExpanded = sheetState.currentValue == SheetValue.Expanded,
                dismissIcon = SimpIcons.KeyboardArrowDown,
                onDismiss = {
                    hideSheet()
                },
            )
        }
--- upstream (dropped)
        shape = RectangleShape,
    ) {
        NowPlayingScreenContent(
            sharedViewModel = sharedViewModel,
            navController = navController,
            isExpanded = sheetState.currentValue == SheetValue.Expanded,
            dismissIcon = SimpIcons.KeyboardArrowDown,
            onDismiss = {
                hideSheet()
            },
        )
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/NowPlayingScreen.kt
```
--- yours (kept)
        .collectAsStateWithLifecycle(initialValue = DataStoreManager.NOW_PLAYING_STYLE_RNF)
--- upstream (dropped)
        .collectAsStateWithLifecycle(initialValue = DataStoreManager.NOW_PLAYING_STYLE_SPOTIFY)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/NowPlayingScreen.kt
```
--- yours (kept)
                startColor.animateTo(it.getColorFromPalette(), androidx.compose.animation.core.tween(120))
                // Lands on the same backdrop colour the fade and the area below the gradient
                // use, so the palette ramp resolves into the surface instead of a black patch.
                endColor.animateTo(PlayerBackdropColor, androidx.compose.animation.core.tween(120))
--- upstream (dropped)
                startColor.animateTo(it.getColorFromPalette())
                // Lands on the same backdrop colour the fade and the area below the gradient
                // use, so the palette ramp resolves into the surface instead of a black patch.
                endColor.animateTo(PlayerBackdropColor)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicLyricsView.kt
```
--- yours (kept)
    val rendererOwnsGutter =
        (lyricsStyle == DataStoreManager.LYRICS_STYLE_APPLE_MUSIC || lyricsStyle == DataStoreManager.LYRICS_STYLE_RNF) &&
            isLyricsBlurSupported()
--- upstream (dropped)
    val rendererOwnsGutter = lyricsStyle == DataStoreManager.LYRICS_STYLE_APPLE_MUSIC && isLyricsBlurSupported()
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicShared.kt
```
--- yours (kept)
                    modifier = Modifier.size(32.dp),
--- upstream (dropped)
                    modifier = Modifier.size(24.dp),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicShared.kt
```
--- yours (kept)
) {
--- upstream (dropped)
) = LeftToRight {
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicShared.kt
```
--- yours (kept)
 * Lyrics · [Output | Listen Together] · Queue. The capsule holds the two
 * answers to "where is this playing": which speaker (the output sheet, which is also where Cast
 * lives now) and which people (Listen Together). Joined by a hairline rather than a gap, so the
 * two read as one object.
--- upstream (dropped)
 * Lyrics · [Output | Listen Together | Comments] · Queue. The capsule holds the two
 * answers to "where is this playing": which speaker (the output sheet, which is also where Cast
 * lives now) and which people (Listen Together), with the comments sheet at its right end. Joined
 * by hairlines rather than gaps, so the segments read as one object.
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicShared.kt
```
--- yours (kept)
) {
--- upstream (dropped)
) = LeftToRight {
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicShared.kt
```
--- yours (kept)
        val content = DOCK_BUTTON_SIZE * 2 + CAPSULE_SEGMENT_WIDTH * 2 + 1.dp
--- upstream (dropped)
        val content = DOCK_BUTTON_SIZE * 2 + segmentWidth * 3 + 2.dp
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicShared.kt
```
--- yours (kept)
                    // Headphones is a tall, narrow glyph and Groups a wide one; these are the sizes at
                    // which the two read as a matched pair rather than one looking bigger.
                    iconSize = 23.dp,
--- upstream (dropped)
                    width = segmentWidth,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicShared.kt
```
--- yours (kept)
    iconSize: Dp,
--- upstream (dropped)
    width: Dp,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicShared.kt
```
--- yours (kept)
                .width(CAPSULE_SEGMENT_WIDTH)
--- upstream (dropped)
                .width(width)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicShared.kt
```
--- yours (kept)
                    }.size(iconSize),
--- upstream (dropped)
                    }.size(22.dp),
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicShared.kt
```
--- yours (kept)
) {
--- upstream (dropped)
) = LeftToRight {
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicShared.kt
```
--- yours (kept)
 * [outputName] names the device the sound leaves by ("rnfverse's Phone", a Bluetooth headset, a
--- upstream (dropped)
 * [outputName] names the device the sound leaves by ("maxrave's Phone", a Bluetooth headset, a
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/viewModel/NotificationViewModel.kt
```
--- yours (kept)
    private val commonRepository: CommonRepository,
--- upstream (dropped)
    commonRepository: CommonRepository,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/viewModel/SharedViewModel.kt
```
--- yours (kept)
        // RnfMusic: this is its own build; skip the upstream F-Droid signing-key lookup (no network call).
        if (true) {
            _isOfficialBuild.value = true
--- upstream (dropped)
        if (packageName !in Config.OFFICIAL_PACKAGE_NAMES) {
            _isOfficialBuild.value = false
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/viewModel/SharedViewModel.kt
```
--- yours (kept)
    // RnfMusic: off until Config.UPDATE_CHECK_ENABLED is set (see Config.kt).
    fun shouldCheckForUpdate(): Boolean =
        Config.UPDATE_CHECK_ENABLED && runBlocking { dataStoreManager.autoCheckForUpdates.first() == TRUE }
--- upstream (dropped)
    fun shouldCheckForUpdate(): Boolean = runBlocking { dataStoreManager.autoCheckForUpdates.first() == TRUE }
```

## core/data/src/commonMain/kotlin/com/rnfverse/data/dataStore/DataStoreManagerImpl.kt
```
--- yours (kept)
            preferences[NOW_PLAYING_STYLE] ?: DataStoreManager.NOW_PLAYING_STYLE_RNF
--- upstream (dropped)
            preferences[NOW_PLAYING_STYLE] ?: DataStoreManager.NOW_PLAYING_STYLE_SPOTIFY
```

## core/data/src/commonMain/kotlin/com/rnfverse/data/dataStore/DataStoreManagerImpl.kt
```
--- yours (kept)
            preferences[LYRICS_STYLE] ?: DataStoreManager.LYRICS_STYLE_RNF
--- upstream (dropped)
            preferences[LYRICS_STYLE] ?: DataStoreManager.LYRICS_STYLE_CLASSIC
```

## core/data/src/commonMain/kotlin/com/rnfverse/data/repository/PlaylistRepositoryImpl.kt
```
--- yours (kept)
        // RnfMusic: the upstream chart service is not used; nothing is requested.
        flow { emit(Resource.Success(emptyList<ChartItem>())) }
--- upstream (dropped)
        flow {
            youTube
                .getRnfMusicChart()
                .onSuccess { response ->
                    val data = response.data?.filterNotNull() ?: emptyList()
                    val result =
                        data.mapNotNull {
                            ChartItem(
                                name = it.name ?: return@mapNotNull null,
                                ytPlaylistId = it.youtubePlaylistId ?: return@mapNotNull null,
                            )
                        }
                    emit(Resource.Success(result))
                }.onFailure { exception ->
                    exception.printStackTrace()
                    emit(Resource.Error<List<ChartItem>>(exception.message ?: "Unknown error"))
                }
        }.flowOn(Dispatchers.IO)
```

## core/data/src/commonMain/kotlin/com/rnfverse/data/repository/SongRepositoryImpl.kt
```
--- yours (kept)
}
--- upstream (dropped)
}

private const val SMART_DOWNLOADS_WINDOW_DAYS = 30
private const val SMART_DOWNLOADS_HALF_LIFE_DAYS = 14.0
private const val MILLIS_PER_DAY = 86_400_000.0

/**
 * The songs in [plays], best Smart downloads score first. Each play adds how much of the song was
 * heard (0..1; a song with no stored length counts as heard in full) times how recent it is, halving
 * every 14 days: a song played through this week outranks one played more often a month ago, and a
 * play skipped at a quarter counts a quarter. Ties go to the song played most recently.
 *
 * Both sides are encoded the way `Converters` stores timestamps (the local wall clock read as UTC),
 * so their difference is the real age whatever the device's time zone.
 */
private fun rankBySmartDownloadScore(
    plays: List<SongPlaySample>,
    now: LocalDateTime,
): List<String> {
    val nowMillis = now.toInstant(TimeZone.UTC).toEpochMilliseconds()
    val scores = HashMap<String, Double>()
    val lastPlayed = HashMap<String, Long>()
    for (play in plays) {
        val playedMillis = play.timestamp.toInstant(TimeZone.UTC).toEpochMilliseconds()
        val heard =
            if (play.durationSecond > 0) (play.listenedSecond.toDouble() / play.durationSecond).coerceIn(0.0, 1.0) else 1.0
        val ageDays = ((nowMillis - playedMillis) / MILLIS_PER_DAY).coerceAtLeast(0.0)
        scores[play.videoId] = (scores[play.videoId] ?: 0.0) + heard * 0.5.pow(ageDays / SMART_DOWNLOADS_HALF_LIFE_DAYS)
        lastPlayed[play.videoI```

## core/domain/src/commonMain/kotlin/com/rnfverse/domain/manager/DataStoreManager.kt
```
--- yours (kept)
    /** One of [NOW_PLAYING_STYLE_SPOTIFY], [NOW_PLAYING_STYLE_M3_EXPRESSIVE], [NOW_PLAYING_STYLE_APPLE_MUSIC]. */
--- upstream (dropped)
    /** One of [NOW_PLAYING_STYLE_SPOTIFY], [NOW_PLAYING_STYLE_M3_EXPRESSIVE], [NOW_PLAYING_STYLE_APPLE_MUSIC], [NOW_PLAYING_STYLE_SOUNDCLOUD]. */
```

## core/domain/src/commonMain/kotlin/com/rnfverse/domain/repository/AnalyticsRepository.kt
```
--- yours (kept)

    /** Removes the listening history (play events) recorded inside the range. */
    suspend fun deleteListeningInRange(
        startTimestamp: LocalDateTime,
        endTimestamp: LocalDateTime,
    )

    /** Removes the whole listening history (all play events). */
    suspend fun deleteAllListening()

    /** Seconds listened on each local calendar day in the range (days with no listening are absent). */
    suspend fun getDailyListeningSeconds(
        startTimestamp: LocalDateTime,
        endTimestamp: LocalDateTime,
    ): Map<kotlinx.datetime.LocalDate, Long>
--- upstream (dropped)
```

## core/media/media3/src/main/java/com/rnfverse/media3/service/SimpleMediaService.kt
```
--- yours (kept)
                    sessionPlayer,
--- upstream (dropped)
                    player,
```

## core/service/kotlinYtmusicScraper/src/commonMain/kotlin/com/rnfverse/kotlinytmusicscraper/Ytmusic.kt
```
--- yours (kept)
        httpClient.get("http://127.0.0.1:9/api/playlists") {
--- upstream (dropped)
        httpClient.get("https://chart.rnfmusic.org/api/playlists") {
```

## core/service/kotlinYtmusicScraper/src/commonMain/kotlin/com/rnfverse/kotlinytmusicscraper/Ytmusic.kt
```
--- yours (kept)
     * @author rnfverse-dev
--- upstream (dropped)
     * @author maxrave-dev
```

## core/service/kotlinYtmusicScraper/src/commonMain/kotlin/com/rnfverse/kotlinytmusicscraper/Ytmusic.kt
```
--- yours (kept)
        httpClient.get("https://api.github.com/repos/rnfverse/rnfmusic/releases/latest") {
--- upstream (dropped)
        httpClient.get("https://api.github.com/repos/maxrave-dev/SimpMusic/releases/latest") {
```

## core/service/kotlinYtmusicScraper/src/commonMain/kotlin/com/rnfverse/kotlinytmusicscraper/Ytmusic.kt
```
--- yours (kept)
        // RnfMusic: no remote config is fetched. The upstream file carried the original author's
        // TIDAL credentials and launch banners; fetching it also told that host every time the app opened.
        return RemoteConfig()
--- upstream (dropped)
        val text =
            httpClient
                .get(if (dev) REMOTE_CONFIG_DEV_URL else TIDAL_REMOTE_CONFIG_URL) {
                    accept(ContentType.Application.Json)
                }.bodyAsText()
        return normalJson.decodeFromString(RemoteConfig.serializer(), text)
```

## core/service/kotlinYtmusicScraper/src/commonMain/kotlin/com/rnfverse/kotlinytmusicscraper/Ytmusic.kt
```
--- yours (kept)
        const val TIDAL_REMOTE_CONFIG_URL = ""

        // Read by dev builds only, so a banner can be tried out without any real user seeing it.
        const val REMOTE_CONFIG_DEV_URL = ""
--- upstream (dropped)
        const val TIDAL_REMOTE_CONFIG_URL =
            "https://raw.githubusercontent.com/maxrave-dev/simpmusic-files/refs/heads/main/remote-config.json"

        // Read by dev builds only, so a banner can be tried out without any real user seeing it.
        const val REMOTE_CONFIG_DEV_URL =
            "https://raw.githubusercontent.com/maxrave-dev/simpmusic-files/refs/heads/main/remote-config-dev.json"
```

## gradle/libs.versions.toml
```
--- yours (kept)
version-name = "1.0.0"
version-code = "60"

android = "9.4.1"
kotlin = "2.4.20"
serialization = "2.4.20"
--- upstream (dropped)
version-name = "2.5.0"
version-code = "62"

android = "9.5.0"
kotlin = "2.4.21"
serialization = "2.4.21"
```

## gradle/libs.versions.toml
```
--- yours (kept)
play-services-cast-framework = "22.3.1"
mediarouter = "1.8.1"
car-app = "1.9.0-alpha03"
androidx-media = "1.8.0"
okhttp3 = "5.5.0"
--- upstream (dropped)
play-services-cast-framework = "23.0.0"
mediarouter = "1.8.1"
car-app = "1.9.0-alpha03"
androidx-media = "1.8.0"
okhttp3 = "5.5.1"
```

## gradle/libs.versions.toml
```
--- yours (kept)
datastore-preferences = "1.2.1"
paging = "3.5.2"
customactivityoncrash = "2.4.0"
aboutlibraries = "15.2.0" # BUG Can not upgrade version
--- upstream (dropped)
datastore-preferences = "1.3.0"
paging = "3.5.3"
customactivityoncrash = "2.4.0"
aboutlibraries = "15.3.0" # BUG Can not upgrade version
```

## gradle/libs.versions.toml
```
--- yours (kept)
md = "0.45.0"
haze = "2.0.1"
onetimepassword = "3.0.0"
common = "1.22.1"
json = "1.11.0"
gemini-kotlin = "4.0.2"
slf4j = "1.7.36"
sentry-android = "8.59.0"
sentry-gradle-android = "6.23.0"
sentry-jvm = "8.59.0"
newpipe = "v0.26.1"
brave-newpipe = "0fcaf19ecc"
# org.json ships with the Android SDK but is absent on JVM desktop; PipePipeExtractor references it.
org-json = "20231013" # pin version
pipepipe = "f8982ca9e7"
# QuickJS binding for KMP — runs YouTube's player JS to solve sig/n challenges locally.
quickjs = "1.0.15"
webkit = "1.17.1"
kermit = "2.2.0"
paging-common = "3.5.2"
--- upstream (dropped)
md = "0.46.0"
haze = "2.0.1"
onetimepassword = "3.0.0"
common = "1.23.0"
json = "1.12.0"
gemini-kotlin = "4.0.2"
slf4j = "1.7.36"
sentry-android = "8.61.1"
sentry-gradle-android = "6.24.0"
sentry-jvm = "8.61.1"
newpipe = "v0.26.1"
brave-newpipe = "105aad96c7"
# org.json ships with the Android SDK but is absent on JVM desktop; PipePipeExtractor references it.
org-json = "20231013" # pin version
pipepipe = "27aac1e14e"
# QuickJS binding for KMP — runs YouTube's player JS to solve sig/n challenges locally.
quickjs = "1.0.15"
webkit = "1.18.0"
kermit = "2.2.0"
paging-common = "3.5.3"
```

## gradle/libs.versions.toml
```
--- yours (kept)
composeMultiplatform = "1.12.1"
--- upstream (dropped)
composeMultiplatform = "1.12.2"
```

## gradle/libs.versions.toml
```
--- yours (kept)
adaptive = "1.2.0"
componentsResources = "1.12.1"
--- upstream (dropped)
adaptive = "1.3.0"
componentsResources = "1.12.2"
```

## vivoAndroidApp/build.gradle.kts
```
--- yours (kept)
        autoUploadProguardMapping.set(true)
--- upstream (dropped)
        // Pull requests from forks get no secrets: build without uploading instead of failing on a 401.
        autoUploadProguardMapping.set(!token.isNullOrBlank())
```

