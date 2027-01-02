# File map: feature -> where to edit

Paths are under `composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/` unless they start with `core/` or another module.
Big files (do NOT read whole; use `grep -n` + `sed -n a,bp`): `ui/screen/home/SettingScreen.kt` (3500 lines),
`ui/component/ModalBottomSheet.kt` (3300), `ui/component/AdapterItems.kt` (1900), `viewModel/SharedViewModel.kt` (1800),
`ui/screen/home/HomeScreen.kt` (1200), `ui/screen/player/content/NowPlayingContentSpotify.kt` (1900).

| Feature | Files |
|---|---|
| App root, theme, navigation host, desktop shell | `App.kt`, `ui/navigation/graph/AppNavigationGraph.kt`, `ui/theme/` |
| First-run onboarding / sign in | `ui/screen/onboarding/OnboardingFlow.kt`, `auth/AuthBridge.kt` |
| Home screen | `ui/screen/home/HomeScreen.kt`, `viewModel/HomeViewModel.kt` |
| Home rows built locally | `viewModel/HomeLocalShelvesViewModel.kt` |
| Home sections on/off (Customize home) | `viewModel/HomeCustomizeViewModel.kt`, `ui/component/HomeCustomizeSheet.kt` |
| RnfMix / Listening Today tiles | `ui/component/RnfHomeHeader.kt`, `viewModel/RnfHomeViewModel.kt` |
| Shelf header, cards (song/album/artist/playlist), Picked for you | `ui/component/AdapterItems.kt` |
| Artist / song / playlist list rows | `ui/component/FullWidthItems.kt`, `ui/component/ArtistImage.kt` |
| Default (empty) cover art | `ui/component/HolderPainter.kt` |
| Song menu (Like, Add to queue, speed...) | `ui/component/ModalBottomSheet.kt` |
| RnfMusic Now Playing | `ui/screen/player/content/NowPlayingContentRnf.kt` |
| Other Now Playing styles | `ui/screen/player/content/NowPlayingContent*.kt`, `.../applemusic/` |
| Now Playing shell, colours from artwork | `ui/screen/player/NowPlayingScreen.kt` |
| Visualiser data | `core/domain/.../mediaservice/player/AudioSpectrum.kt`, `core/media/media3/.../audio/LevelMeterAudioProcessor.kt` |
| Lyrics view, share, delay | `ui/component/LyricsView.kt`, `ui/component/lyrics/` |
| Library tabs | `ui/screen/library/LibraryScreen.kt`, `LibraryViewModel` |
| Local songs | `ui/screen/library/LocalSongsScreen.kt`, `viewModel/LocalSongsViewModel.kt`, `core/common/.../LocalSong.kt` |
| RnfMix page | `ui/screen/library/RnfMixScreen.kt` |
| Notifications | `ui/screen/home/NotificationScreen.kt`, `viewModel/NotificationViewModel.kt` |
| Settings | `ui/screen/home/SettingScreen.kt`, `viewModel/SettingsViewModel.kt` |
| About (tap Version) | `ui/screen/other/CreditScreen.kt`, `composeResources/files/legal_disclaimer.md` |
| Night mode | `viewModel/NightModeViewModel.kt`, `ui/component/NightModeSheet.kt` |
| Desktop sidebar | `ui/component/DesktopSidebar.kt`, layout in `App.kt` |
| Library sync (phone <-> desktop) | `core/data/.../librarysync/`, `core/service/loginSync/`, `ui/screen/home/librarysync/` |
| Player (Android) | `core/media/media3/` (`exoplayer/CrossfadeExoPlayerAdapter.kt`, `di/Media3ServiceModule.kt`, `service/SimpleMediaService.kt`) |
| Player (Desktop) | `core/media/media-jvm/` |
| YouTube Music API | `core/service/kotlinYtmusicScraper/` |
| Lyrics providers | `core/service/lyricsService/` |
| Database | `core/data/` (Room, schemas in `core/data/schemas/`), DAOs in `core/data/src/commonMain/kotlin/DatabaseDao.kt` |
| Settings storage | `core/domain/.../manager/DataStoreManager.kt`, `core/data/.../dataStore/DataStoreManagerImpl.kt` |
| Feature flags / privacy cuts | `core/common/.../Config.kt` |
| Strings | `composeResources/values/strings.xml` (+ small extra files `*_strings.xml`); `values-xx/` are translations |
| Icons | `ui/icon/` (one file per icon: `SimpIcons.Name`; import `...ui.icon.Name`) |
| Desktop packaging | `desktopApp/build.gradle.kts`, `conveyor.conf` |
| Android app config | `androidApp/build.gradle.kts`, `androidApp/src/main/AndroidManifest.xml` |
