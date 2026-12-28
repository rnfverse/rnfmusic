package com.rnfverse.rnfmusic.viewModel

import androidx.lifecycle.viewModelScope
import com.rnfverse.common.Config
import com.rnfverse.common.LocalSong
import com.rnfverse.domain.data.model.browse.album.Track
import com.rnfverse.domain.data.model.searchResult.songs.Artist
import com.rnfverse.domain.data.model.searchResult.songs.Thumbnail
import com.rnfverse.domain.manager.DataStoreManager
import com.rnfverse.domain.mediaservice.handler.PlaylistType
import com.rnfverse.domain.mediaservice.handler.QueueData
import com.rnfverse.rnfmusic.expect.ui.readLocalSongMeta
import com.rnfverse.rnfmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * Songs that live on the phone. The list (file addresses and the tags read from each file) is kept on
 * the device; playing one queues the whole list, like a playlist, and the player opens the file directly.
 */
class LocalSongsViewModel(
    private val dataStoreManager: DataStoreManager,
) : BaseViewModel() {
    data class Item(
        val id: String,
        val uri: String,
        val title: String,
        val artist: String,
        val album: String?,
        val durationMs: Long,
        val artwork: String?,
    )

    private val _songs = MutableStateFlow<List<Item>>(emptyList())
    val songs: StateFlow<List<Item>> get() = _songs.asStateFlow()

    /** Whether the list shows as a grid of covers instead of rows. Saved, so it stays as you left it. */
    private val _gridMode = MutableStateFlow(false)
    val gridMode: StateFlow<Boolean> get() = _gridMode.asStateFlow()

    private val _isAdding = MutableStateFlow(false)
    val isAdding: StateFlow<Boolean> get() = _isAdding.asStateFlow()

    init {
        viewModelScope.launch { _songs.value = decode(dataStoreManager.getString(KEY).firstOrNull()) }
        viewModelScope.launch { _gridMode.value = dataStoreManager.getString(GRID_KEY).firstOrNull() == "1" }
    }

    fun setGridMode(value: Boolean) {
        // The screen follows at once; the save happens behind it.
        _gridMode.value = value
        viewModelScope.launch { dataStoreManager.putString(GRID_KEY, if (value) "1" else "0") }
    }

    fun addUris(uris: List<String>) {
        if (uris.isEmpty()) return
        _isAdding.value = true
        viewModelScope.launch {
            try {
                val known = _songs.value.map { it.uri }.toSet()
                val added = ArrayList<Item>()
                for (uri in uris.distinct().filter { it !in known }) {
                    val meta = runCatching { readLocalSongMeta(uri) }.getOrNull() ?: continue
                    added.add(Item(LocalSong.idFor(uri), uri, meta.title, meta.artist, meta.album, meta.durationMs, meta.artworkUri))
                }
                if (added.isNotEmpty()) {
                    _songs.value = (_songs.value + added).sortedBy { it.title.lowercase() }
                    persist()
                }
            } finally {
                _isAdding.value = false
            }
        }
    }

    fun remove(id: String) {
        _songs.value = _songs.value.filterNot { it.id == id }
        persist()
    }

    /** Plays the list from [index]; with [shuffle] the order is mixed and it starts from a random song. */
    fun play(
        index: Int,
        shuffle: Boolean = false,
    ) {
        val list = if (shuffle) _songs.value.shuffled() else _songs.value
        if (list.isEmpty()) return
        val start = if (shuffle) 0 else index.coerceIn(list.indices)
        val tracks = ArrayList(list.map { it.toTrack() })
        setQueueData(
            QueueData.Data(
                listTracks = tracks,
                firstPlayedTrack = tracks[start],
                playlistId = "local_songs",
                playlistName = "Local songs",
                playlistType = PlaylistType.PLAYLIST,
                continuation = null,
            ),
        )
        loadMediaItem(tracks[start], Config.ALBUM_CLICK, start)
    }

    /** Adds one song to the end of what is playing; with nothing playing it just starts that song. */
    fun addToQueue(index: Int) {
        val song = _songs.value.getOrNull(index) ?: return
        if (mediaPlayerHandler.queueData.value == null) {
            play(index)
            return
        }
        viewModelScope.launch {
            mediaPlayerHandler.loadMoreCatalog(arrayListOf(song.toTrack()), isAddToQueue = true)
        }
    }

    private fun Item.toTrack(): Track {
        val seconds = (durationMs / 1000).toInt()
        return Track(
            album = null,
            artists = listOf(Artist(null, artist)),
            duration = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}",
            durationSeconds = seconds,
            isAvailable = true,
            isExplicit = false,
            likeStatus = "INDIFFERENT",
            // Square, so the player treats it as a song (not a video); the cover is the picture in the file.
            thumbnails = listOf(Thumbnail(544, artwork ?: "local://no-cover", 544)),
            title = title,
            videoId = id,
            videoType = "MUSIC_VIDEO_TYPE_ATV",
            category = null,
            feedbackTokens = null,
            resultType = "Song",
        )
    }

    private fun persist() {
        val raw = _songs.value.joinToString(RECORD) { listOf(it.id, it.uri, it.title, it.artist, it.album.orEmpty(), it.durationMs.toString(), it.artwork.orEmpty()).joinToString(FIELD) { f -> clean(f) } }
        viewModelScope.launch { dataStoreManager.putString(KEY, raw) }
    }

    private fun decode(raw: String?): List<Item> =
        raw
            ?.split(RECORD)
            ?.mapNotNull { rec ->
                val f = rec.split(FIELD)
                if (f.size >= 7 && f[0].isNotBlank()) {
                    Item(f[0], f[1], f[2], f[3], f[4].ifBlank { null }, f[5].toLongOrNull() ?: 0L, f[6].ifBlank { null })
                } else {
                    null
                }
            }.orEmpty()

    private fun clean(s: String) = s.replace(FIELD, " ").replace(RECORD, " ")

    private companion object {
        const val KEY = "local_songs"
        const val GRID_KEY = "local_songs_grid"
        const val RECORD = "\u001E"
        const val FIELD = "\u001F"
    }
}
