# Local songs: status

## The problem
Tapping a song on **Library > Your Local Songs** shows the toast
`Time out, check internet connection (ERROR_UNKNOWN)` and nothing plays. The songs are files on the phone, so
no internet should be needed.

## What I checked (and found fine)
- **Permission is kept.** `LocalSongsPicker.android.kt` calls `takePersistableUriPermission`, so the file address
  stays readable after a restart.
- **The id carries the address.** `LocalSong.idFor(uri)` = `"local:" + URL-safe Base64(uri)`; `LocalSong.uriOf(id)` decodes it. No lookup is needed.
- **A resolver hook exists.** `Media3ServiceModule.provideResolvingDataSourceFactory` has
  `LocalSong.uriOf(mediaId)?.let { return dataSpec.withUri(...) }` before the network code.
- **The cache reads any address.** The upstream of the player cache is `DefaultDataSource` (handles `content://`), not an HTTP-only source.
- **Where the toast comes from.** `CrossfadeExoPlayerAdapter` retries an I/O failure and then raises a synthetic
  `PlaybackException(ERROR_UNKNOWN)` with the "Time out" text. So the real failure is an I/O error while opening the song,
  reported as a network timeout.
- No other code special-cases local songs (grep `LocalSong` / `isLocal(`: only the resolver and `LocalSongsViewModel`).

## Leading suspect (not fixed, not confirmed)
`Media3Ext.kt` `SongEntity.toMediaItem()` decides song vs video with
`thumbnails.contains("w544") && contains("h544")`. A local song's artwork is a file/content address, so it is tagged
`MERGING_DATA_TYPE.VIDEO`. `MergingMediaSourceFactory` (line ~63) then asks for a **video stream** whose id is
`"VIDEO" + id`, and the resolver hook only matches an id that starts with `local:`, so the prefixed id falls through to the
YouTube stream lookup, which fails and is retried until the "Time out" error.

## Fix I would try first (about 6 lines, not applied)
1. In `Media3Ext.kt`, mark local songs as a song:
   `val isSong = LocalSong.isLocal(this.videoId) || (thumbnails ... w544 && h544)` (both `toMediaItem` overloads).
2. In `Media3ServiceModule.kt` resolver, strip the video prefix before the hook:
   `LocalSong.uriOf(mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO))`.
3. Optional: in `MergingMediaSourceFactory.createMediaSource`, skip the video branch when `LocalSong.isLocal(mediaItem.mediaId)`.

## What is done in the UI
"Your Local Songs" is now an inline Library tab like Wrapped / playlists / podcasts (`LocalSongsInline` in
`LocalSongsScreen.kt`, wired in `LibraryScreen.kt`). The old separate page still exists but is not linked.

## To confirm the suspect
Run: `adb logcat -s ExoPlayerImpl:E AndroidRuntime:E Stream:D *:F`, tap a local song, and look for the log line
`Stream` (resolver, prints whether the id starts with the video prefix) followed by an `IOException`.

## Left to do
- [ ] Apply the fix above, or confirm with the log first.
- [ ] Test: add a song, restart the app, play it; play it next to a YouTube song with crossfade on.
- [ ] Remove the unused `LocalSongsScreen` page and `LocalSongsDestination` once the tab is confirmed.
