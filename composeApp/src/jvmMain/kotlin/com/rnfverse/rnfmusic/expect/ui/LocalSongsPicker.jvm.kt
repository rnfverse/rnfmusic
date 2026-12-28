package com.rnfverse.rnfmusic.expect.ui

import androidx.compose.runtime.Composable

// Local songs are an Android feature for now: the desktop player cannot open them yet.
@Composable
actual fun localSongsPicker(onResult: (List<String>) -> Unit): LocalSongsLauncher =
    object : LocalSongsLauncher {
        override fun launch() = onResult(emptyList())
    }

actual suspend fun readLocalSongMeta(uri: String): LocalSongMeta =
    LocalSongMeta(
        title = uri.substringAfterLast('/').substringBeforeLast('.'),
        artist = "Unknown artist",
        album = null,
        durationMs = 0L,
        artworkUri = null,
    )
