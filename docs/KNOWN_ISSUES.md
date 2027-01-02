# Known issues and open work

Status as of the last patch. Tick items off and move them to PATCH_HISTORY when done.

## Bugs
- [ ] Local songs do not play (see `LOCAL.md`).
- [ ] Desktop `.exe` does not build (need the Gradle error log; WiX Toolset must be installed for EXE/MSI).
- [ ] Lag: a DEBUG build of a Compose app is several times slower than release (no R8, no AOT, extra checks), and both build logs sent so far were debug builds. Judge speed only on `./gradlew :androidApp:assembleRelease -PonlyAbi=arm64-v8a` (release is signed with the debug key, so it installs). If release still lags, profile it (Android Studio Profiler / `adb shell dumpsys gfxinfo`). Baseline profile not generated yet.

## Features not done yet
- [x] Desktop "Customize side bar": done in patch 13 (not compiled here; confirm on first Gradle sync).
- [ ] Night theme for Home (moon header) + on/off setting for it and for Night mode.
- [ ] Retro (yellow, vinyl) theme + setting.
- [x] Profile page: edit name and photo, opened from the profile icon on Home and from the card at the top of Settings; done in patch 15 (not compiled here).
- [ ] Profile: name and photo are stored on this device only (DataStore `profile_name`, `profile_photo`); not synced to the Firebase account or between phone and desktop.
- [ ] Glass effect for the RnfMusic Now Playing and RnfMix, with an on/off setting.
- [x] Search page redesign: history rows (cover, "Song • artists", + add to queue, X remove) and pill "Clear search history" done in patch 14 (not compiled here).
- [ ] Search history: no green verified check on artists (search results carry no verified flag). Typed text queries are no longer saved or listed (patch 19); old ones in Room are only cleared by "Clear search history".
- [ ] Remove the Listen Together segment from the Apple-style player capsule (`AppleMusicShared.kt`).
- [ ] Artist page header and other artist pictures: use `asSquareArtistImage()` everywhere.

## Side bar notes (patch 13)
- [ ] Check on a real Desktop run: reorder tabs, hide Home / Library, fold the bar with Library hidden, narrow the window (bottom bar path).
- On Desktop the dock and the side bar share one saved list (`dock_tabs`); there is no separate side bar list.

## Do not re-open (already decided)
- Update check is on and only asks GitHub `rnfverse/rnfmusic`.
- SimpMusic lyrics server stays a dead loopback address (privacy). Lyrics come from LRCLIB.
- SoundCloud Now Playing style is not wanted.
- [ ] Auto Backup: after restore on a new phone the app starts logged out of YouTube and with default settings (the DataStore is not backed up); the library, playlists and pictures return. Test with `adb shell bmgr backupnow com.rnf.music` then reinstall. Google caps Auto Backup at 25 MB per app; a bigger database stops backing up.
- [ ] Accounts: the two logins stay separate by design (Google gives no way to turn the Firebase login into a YouTube Music session). Test: skip onboarding, sign up from Profile, sign out, sign in; connect and log out YouTube; Desktop shows "Not available in this build" for the app account.
- [ ] Night theme (patch 21, not compiled or seen on a device): the moon, stars and clouds are drawn in Compose, not the photo in the mockup; the tree silhouette is left out; the greeting uses the first word of the profile name, else the account name. Check legibility of the top chips over the sky, and the sky height on a tablet / desktop window.
- [ ] Retro and Night looks (patches 21, 22, 25; not compiled or seen on a device): drawn in Compose, not the mockup artwork. Not styled: the bottom dock, search button and mini player (app-level, outside Home), shelf cards, the tree silhouette. Retro unselected chip is tan, not the dark brown of the mockup. Check text contrast, the greeting against the vinyl, and bevel shadows on a low-end phone. A stored theme mode "RETRO" from patch 22 is treated as Dark; pick a theme again in Settings -> Theme.
- [ ] Shelves (patch 26, not compiled): which shelves exist is up to YouTube: From the community, Featured playlist, Trending songs, Daily discover, Your playlist and a row for one artist only come when YouTube sends them for this account and region. To see exactly what arrives, filter logcat for `parse_mixed_content`: it logs every shelf title and its item count. The prefetch is 5 extra pages (`homeLimit`); a longer feed still continues when you scroll to the end.


## After the 2.9.0 merge (patch 30)
- [ ] Not compiled: run `./gradlew :composeApp:compileKotlinJvm` and `:androidApp:assembleDebug`, fix errors.
- [ ] Test the Room database upgrade by installing over an older build.
- [ ] KuGou, NetEase and lrc.red are OFF by default (changed from upstream). Review new network hosts (ListenBrainz; Kilo and Anthropic AI; PipePipe; Secure DNS providers) and add them to SECURITY.md or remove them.
