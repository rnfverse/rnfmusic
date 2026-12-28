# Security

This is my project (RnfMusic, `rnfverse`). This file says what could go wrong for the people who use the app, what I found when I
checked, and what I did about it. I checked the whole repository by search (keys, passwords, tokens, key files, logs, network
and backup settings), not with a security scanner, so it is a careful review and not a guarantee.

## What I protect
The user's sign-ins (YouTube cookies, Spotify cookie, Discord token, Last.fm session, any Tidal secret they type), their listening
history and library, their email/name if they sign in, and the signing key that proves a build is mine.

## Findings and what I did

| # | Risk | What I found | What I did / do |
|---|---|---|---|
| 1 | API keys, passwords or private keys in the code | No private keys, passwords, keystores or cloud secrets in the source. Only public identifiers: the YouTube web/Android client keys (public, not mine) and the Firebase Android key in `google-services.json` | `google-services.json`, `*.jks`, `local.properties` are in `.gitignore`. **To do:** in Google Cloud, restrict the Firebase key to package `com.rnf.music` and my release SHA-1 |
| 2 | Release signed with the debug key | The `release` build type in `androidApp/build.gradle.kts` (line ~110) is signed with the **debug** key, so anyone can build an APK that looks the same | **To do before publishing:** sign release builds with my own keystore (kept outside git, e.g. through `build_and_sign_apk.sh`) and check the result with `apksigner verify --print-certs`. Until then I do not distribute release APKs |
| 3 | Another person's contact or tracking left from upstream | `CODE_OF_CONDUCT.md` still had the upstream author's email; update check, remote config, blog feed, SimpMusic lyrics server and Sentry/Crashlytics would have talked to upstream | I replaced the email with my support address. Update check asks only `github.com/rnfverse/rnfmusic`. Lyrics server is a dead loopback on purpose, remote config and the blog worker are switched off, crash reporting stubs are empty |
| 4 | Secrets stored in plain text on the phone | Cookies and tokens live in the app's DataStore (private to the app, not encrypted) | Android's app sandbox protects them. Auto Backup is **on** (`allowBackup="true"`) but limited by `data_extraction_rules.xml` (Android 12+) and `backup_rules.xml` (8 to 11) to the library: the database and the playlist/profile pictures. `filesDir/datastore` (cookies, tokens, settings) is NOT in the cloud backup; it only moves in a direct phone-to-phone transfer. Planned: encrypt these keys with the Android Keystore |
| 5 | Secrets in logs | `Logger` writes log files that a user can share. I searched every log call for cookie/token/password: none writes a secret value. One line wrote the full FCM push token | The FCM token is now masked to its last 6 characters. Rule for me and any helper: never log a secret value |
| 6 | Plain HTTP traffic | `network_security_config.xml` allows cleartext. This is needed for the library sync between phone and desktop over the local network and for the loopback lyrics stub | Sign-in transfers to the desktop are encrypted with AES-GCM (`LoginSyncWire`). I have not yet checked that the library-sync payload is encrypted too, so I treat HTTP on a shared Wi-Fi as a risk: sync only on a network I trust. Planned: verify the library sync encryption and restrict cleartext to private addresses or move sync to TLS |
| 7 | Personal data in the repository | No personal name or email of mine in the source or resources. The only email is `rnfsupport@gmail.com`, public on purpose (legal text) | Never commit screenshots, logs or exports; they can contain emails and tokens |
| 8 | Data sent to third parties | The app talks to YouTube/Google (to stream), LRCLIB and other lyrics providers (song titles), GitHub (update check), Firebase (sign-in and push) | No ads, no analytics SDK. I keep the list short and check it whenever a dependency changes |
| 9 | Malicious or outdated libraries | Dependencies come from `libs.versions.toml` | I only bump versions on purpose and read the release notes. New scripts loaded from the network are not allowed |
| 10 | The visualiser reading the audio | The level meter inspects PCM samples in the player | It only reads loudness, keeps nothing and sends nothing; it is a pass-through (`LEVEL_METER_ENABLED` turns it off) |

## Rules I follow (and any helper must)
1. Never commit keys, passwords, keystores, `google-services.json`, logs, screenshots or database files.
2. Never log tokens, cookies, passwords, emails or full push tokens.
3. No new network host, SDK or analytics without a line here explaining why.
4. A new setting that stores a secret goes through the secret store, not a plain preference (until the Keystore work lands).
5. Before every release: run the secret search below, verify the APK signature, and read the diff of `AndroidManifest.xml` and `network_security_config.xml`.

## Secret search I run before a release
```
grep -rInE "AIza[0-9A-Za-z_-]{20,}|-----BEGIN|client_secret|storePassword|keyPassword|ghp_[0-9A-Za-z]{20,}" \
  --include=*.kt --include=*.kts --include=*.xml --include=*.json --include=*.properties --include=*.sh \
  --exclude-dir=build .
```
Expected hits: only the Firebase Android key in `androidApp/google-services.json` (not committed).

## Known risks I accept for now
- Secrets are not encrypted at rest (item 4) until the Keystore work is done.
- Cleartext is allowed (item 6) and release APKs are debug-signed (item 2) until I fix them.
- A rooted phone can read the app's private data.

## Reporting a problem
Email `rnfsupport@gmail.com` with what you saw and how to repeat it. Please do not post tokens or cookies in public issues.
