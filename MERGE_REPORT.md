# RnfMusic <- SimpMusic 2.5.0 merge report

Base: your RnfMusic (SimpMusic 2.3.0 fork). Source: SimpMusic-2.5.0 + core a4e6231, rebranded with the
same rules as your fork (com.maxrave -> com.rnfverse, simpmusic -> rnfmusic, etc.) then merged.
NOT compiled (no network here): expect to fix a few errors on first Gradle sync.

## What was done
- 271 files you had never edited after the rebrand: replaced by upstream 2.5.0 (renamed).
- 91 new upstream files added (comments, desktop sidebar, create sheet, song recognition, 8D audio,
  waveform, automix, Discord OAuth service, browser login, tests, values-he strings, ...).
- 86 files you edited: 3-way merged. Clean merges applied; each conflict kept YOUR lines, except the
  YouTube like/dislike model, promo-flow and radio-queue changes in SharedViewModel / SongRepository /
  NowPlayingScreen, which take upstream (the new files need them).
- ViewModelModule: your file plus CommentsViewModel and LibrarySidebarViewModel registrations.
- gradle/libs.versions.toml: upstream version bumps applied; version-name/code left at yours.
- desktopApp/build.gradle.kts: upstream, but kept your circle icon and dropped the temporary FPS flag.
- Added ChipStripEdgeFades.kt (helper that lived in upstream HomeScreen) for the new desktop sidebar.

## Deliberately not touched
README, CLAUDE.md, .gitmodules, conveyor.conf, aboutlibraries.json, fastlane/changelogs, .github, assets,
and upstream's new app icon files (your logo stays; upstream mono.xml would clash with your mono.png).

## Feature wiring (second pass)
Wired by hand: Desktop sidebar (App.kt swaps the rail for DesktopSidebar on Desktop), Home Create button
(CreateActions added to your HomeTopAppBar), upstream strings missing from values/strings.xml (49 added),
Smart downloads ranking helper (SongRepositoryImpl), CommentsViewModel + LibrarySidebarViewModel DI.
Already present after the clean merge: comments sheet and dislike in NowPlayingScreen, song recognition
button in SearchScreen + Quick Settings tile (service + manifest), Smart downloads settings rows,
add-lyrics sheet, lyrics promo line, desktop frame governor.
Third pass: ported the 2.5.0 Home header (avatar button, All + Mood chips, edge fades, Create button;
your old greeting top bar function is left in the file unused) and the Desktop layout (sidebar inside the
weighted area, capsule centred over sidebar + content, Now Playing width compensation). Your
RnfHomeHeader tiles, customize/night-mode code and liquid-glass-always-on for Desktop are kept.
The "Cached" playlist already exists in your tree (getCachedSong / cachedPreview); 2.5.0 has no separate one.
Fourth pass (held-back hunks applied): Add-to-playlist search, create-new-queue label, download-disabled-for-live,
keyboard inset on that sheet, radio names, comments button in your RnfMusic player style, capsule sized for three
segments, Library taste card + Cached tile argument + shared create-playlist sheet, glass chips on Library/Search,
Desktop hover zoom, mouse-drag scroll on subtitle rows, Desktop liquid glass now follows the setting (off by
default, as in 2.5.0), and a fix for removed rememberHolderPainter(isVideo=) calls.
Deliberately not applied: new app icon (your logo), F-Droid/update/blog/RSS/remote-config/network changes,
upstream default player and lyrics styles, your dock and notification-swipe code, Recently Added removal,
RTL LeftToRight wrappers, and Home mouse-drag scroll on shelves (needs per-shelf state wiring).
Unverified: nothing here has been compiled.

## Files with dropped upstream hunks
- androidApp/build.gradle.kts
- androidApp/src/debug/res/values/app_name.xml
- androidApp/src/main/java/com/rnfverse/rnfmusic/MainActivity.kt
- androidApp/src/main/java/com/rnfverse/rnfmusic/service/rss/RssFeedNotifyWork.kt
- androidApp/src/main/res/values/widget_strings.xml
- androidApp/src/main/res/xml/shortcuts.xml
- composeApp/src/androidMain/kotlin/com/rnfverse/rnfmusic/ui/component/LiquidGlassAppBottomNavigationBar.android.kt
- composeApp/src/commonMain/composeResources/drawable/ic_launcher_background.xml
- composeApp/src/commonMain/composeResources/values/strings.xml
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/App.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/di/ViewModelModule.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/extension/UIExt.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AdapterItems.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AppBottomNavigationBar.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/AppleMusicLyricsLines.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/CollapsingToolbar.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/FullscreenLyricsContent.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/LiquidGlassAppBottomNavigationBar.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/LyricsView.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/ModalBottomSheet.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/MoodCategoryCard.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/component/PlaylistThumbnail.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/HomeScreen.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/NotificationScreen.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/SettingScreen.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/home/analytics/AnalyticsScreen.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/library/LibraryScreen.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/other/CreditScreen.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/other/SearchScreen.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/NowPlayingScreen.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicLyricsView.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/content/applemusic/AppleMusicShared.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/viewModel/NotificationViewModel.kt
- composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/viewModel/SharedViewModel.kt
- core/data/src/commonMain/kotlin/com/rnfverse/data/dataStore/DataStoreManagerImpl.kt
- core/data/src/commonMain/kotlin/com/rnfverse/data/repository/PlaylistRepositoryImpl.kt
- core/data/src/commonMain/kotlin/com/rnfverse/data/repository/SongRepositoryImpl.kt
- core/domain/src/commonMain/kotlin/com/rnfverse/domain/manager/DataStoreManager.kt
- core/domain/src/commonMain/kotlin/com/rnfverse/domain/repository/AnalyticsRepository.kt
- core/media/media3/src/main/java/com/rnfverse/media3/service/SimpleMediaService.kt
- core/service/kotlinYtmusicScraper/src/commonMain/kotlin/com/rnfverse/kotlinytmusicscraper/Ytmusic.kt
- gradle/libs.versions.toml
- vivoAndroidApp/build.gradle.kts

## Update to SimpMusic 2.6.0 (core 8413a25)
Method: real 3-way merge (base = rebranded 2.5.0, yours = the 2.5.0 merge, theirs = rebranded 2.6.0 + new core).
84 files merged cleanly, 33 new files added, 4 conflicts resolved by hand.
Added: Library sync (phone <-> Desktop, QR pairing over Wi-Fi/Tailscale; sync engine, DB v28 with auto-migration,
Android scheduler/worker + sync on app open, Desktop host server, Settings -> Devices items and dialogs,
Desktop sign-in prompt), browser sign-in import (BrowserLoginViewModel), Discord OAuth login screen,
mac window drag, tests, word-by-word LRCLIB lyrics and 8D-audio changes in core.
NOT added at your request: the SoundCloud Now Playing style (screen, waveform, view model, style option,
NowPlayingScreen branch). Waveform reader code in core stays unused. Your version-name/code kept.
Resolved in your favour: Settings (customize group kept, Devices/Library sync group added after it),
Home (shelf spacing, Quick Picks height).
Not compiled.

## Corrections after the 2.6.0 merge (regressions I introduced earlier, now fixed)
- Lyrics server: my 2.5.0 merge replaced your RnfMusicLyrics.kt with the upstream file, undoing your
  LYRICS_SERVER_URL = http://127.0.0.1:9/v1/ cut and pointing at api-lyrics.rnfmusic.org instead. Restored
  (file is byte-identical to your original again). The same regression is in RnfMusic-2.5.0-merge.zip.
- Branding links that had reverted to the upstream author: GitHub repo/sponsors/profile, X, Buy Me a Coffee,
  update-changelog link, Discord "Visit" button, "(maxrave-dev)" in 24 translated credit strings, EndOfPage,
  the maxrave_dev string key. All mapped to your rnfverse-dev / RnfMusic equivalents.
- Removed FootgunsStarDialog (upstream's promo for another of its author's repos); it was never triggered.
- Re-audited the other network cuts (update check, remote config, official-build check, RSS worker, Sentry):
  all intact.
Word-by-word lyrics: the parser and LRCLIB lookup are upstream-identical. A song gets word timing only when LRCLIB
holds a word-timed record for it, and only when the lyrics provider setting reaches LRCLIB.
