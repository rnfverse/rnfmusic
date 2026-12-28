package com.rnfverse.rnfmusic.expect.ui

import androidx.compose.runtime.Composable

interface LocalSongsLauncher {
    fun launch()
}

/** What is known about an audio file picked from the phone. */
data class LocalSongMeta(
    val title: String,
    val artist: String,
    val album: String?,
    val durationMs: Long,
    /** Address of the cover picture saved from the file, or null when the file has none. */
    val artworkUri: String?,
)

/** Opens the chooser for audio files (several at once). [onResult] gets the addresses of the chosen files. */
@Composable
expect fun localSongsPicker(onResult: (List<String>) -> Unit): LocalSongsLauncher

/** Reads title, artist, album, length and the embedded cover of the file at [uri]. */
expect suspend fun readLocalSongMeta(uri: String): LocalSongMeta
