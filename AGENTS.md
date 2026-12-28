# AGENTS.md: start here

Short on purpose. Read this, then `docs/FILE_MAP.md`. Do **not** read the whole code base; search first.

## What this project is
**RnfMusic**: a free, ad-free music app that streams from YouTube Music. Kotlin Multiplatform + Compose Multiplatform,
for **Android** and **Desktop (JVM)**. It is a rebranded fork of **SimpMusic 2.6.0** (upstream `maxrave-dev/SimpMusic`)
with its own features. Owner: `rnfverse` (GitHub `rnfverse/rnfmusic`). Package `com.rnfverse.rnfmusic`; Android app id `com.rnf.music`.
Current version name `1.0.0` (`gradle/libs.versions.toml`, `version-name`).

## Folder structure
```
composeApp/            shared UI + view models (commonMain), Android/JVM bits (androidMain / jvmMain)
  src/commonMain/kotlin/com/rnfverse/rnfmusic/
    ui/screen/         screens (home, library, player, onboarding, other)
    ui/component/      reusable composables (cards, sheets, lyrics, sidebar)
    ui/icon/           one file per icon (SimpIcons.Name)
    ui/theme/          colours, typography
    viewModel/         view models
    di/                Koin modules (ViewModelModule.kt, ...)
  src/commonMain/composeResources/   strings (values/), translations (values-xx/), drawables, files/
androidApp/            Android application (manifest, Application class, push, signing)
desktopApp/            Desktop packaging (MSI/EXE/DEB) + conveyor.conf
core/
  common/              constants, Config.kt (feature flags), LocalSong
  domain/              interfaces, models, DataStoreManager interface
  data/                Room database, repositories, DataStore impl, library sync
  media/media3/        Android player (ExoPlayer, crossfade, audio processors, service)
  media/media-jvm/     Desktop player
  service/             kotlinYtmusicScraper (YouTube API), lyricsService, kizzy+discord, loginSync, ...
docs/                  FILE_MAP.md, KNOWN_ISSUES.md, PATCH_HISTORY.md (+ GitHub Pages files index.html, rss.xml)
```
`lastfm/`, `cast/`, `crashlytics/` have `-empty` stubs; leave them.

## Files you must NOT touch (unless the task is about them)
- Generated or vendored: `build/`, `core/data/schemas/` (Room schemas; only Room writes new ones), `*/composeResources/values-*/`
  (translations), `composeResources/files/aboutlibraries.json`, `gradle/wrapper/`, `gradlew*`.
- Release/legal: `LICENSE`, `NOTICE`, `changelogs/`, `fastlane/`, `asset/`, `.github/`, `UPSTREAM_*.md`, `MERGE_REPORT.md`.
- Secrets/signing (never read, print, copy or commit): `*.jks`, `*.keystore`, `local.properties`, `androidApp/google-services.json`.
- Deliberate privacy cuts, keep as they are: `core/service/lyricsService/.../RnfMusicLyrics.kt` (`LYRICS_SERVER_URL` is a dead loopback on purpose),
  `core/common/.../Config.kt` flags, the official-build check and remote-config cuts in `SharedViewModel.kt` / `Ytmusic.kt`.
- `gradle/libs.versions.toml`: change a version only when a task says so (a bump can break the build).
- Audio chain: `LevelMeterAudioProcessor.kt` must stay a pure pass-through; its master switch is `LEVEL_METER_ENABLED`.

## Rules
1. **Minimal edits.** Change only the files a task needs. No reformatting, no renames.
2. **Find, don't read.** Use `grep -rn "Name" --include=*.kt` and `sed -n 'a,bp' file`. Huge files (see FILE_MAP.md) must never be read whole.
3. **Strings:** add new strings in a new file `composeResources/values/<topic>_strings.xml` (never edit translations). Resource ids must be unique across files.
4. **Icons** are extension properties: `import com.rnfverse.rnfmusic.ui.icon.Name` AND `SimpIcons`; `SimpIcons.Name` without the import does not compile.
5. **Compose:** keep brackets balanced; check `{}` and `()` counts of every file you edit (there is no compiler in the sandbox).
6. **Colours** come from `MaterialTheme.colorScheme` so themes follow; do not hard-code brand colours in screens.
7. **Network/privacy:** no new network calls, analytics, or third-party SDKs without asking. Never log tokens, cookies, passwords or emails. See `SECURITY.md`.
8. **Deliver as a patch:** a zip with only the changed files at their real paths, plus a short README line in `docs/PATCH_HISTORY.md`.
9. Update `docs/KNOWN_ISSUES.md` when you finish or discover something.

## Build and run
- Android debug: `./gradlew :androidApp:assembleDebug` (one ABI: add `-PonlyAbi=arm64-v8a`)
- Desktop run: `./gradlew :desktopApp:run`
- Desktop installer: `./gradlew :desktopApp:packageMsi` (needs WiX Toolset 3.x on Windows)
- Compile check only: `./gradlew :composeApp:compileKotlinJvm`
Debug builds are slow at start; judge speed on a release build.

## Where to look
- Feature -> files: `docs/FILE_MAP.md`
- Open problems and what is not done: `docs/KNOWN_ISSUES.md`, `LOCAL.md`
- What changed when: `docs/PATCH_HISTORY.md`
- Security rules and risks: `SECURITY.md`
- Old long upstream guide (only if really needed): `docs/CLAUDE_FULL_GUIDE.md`
