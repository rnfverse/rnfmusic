package com.rnfverse.rnfmusic.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rnfverse.domain.data.model.browse.album.Track
import com.rnfverse.domain.data.model.searchResult.albums.AlbumsResult
import com.rnfverse.domain.data.model.searchResult.artists.ArtistsResult
import com.rnfverse.domain.data.model.searchResult.playlists.PlaylistsResult
import com.rnfverse.domain.data.model.searchResult.songs.Artist
import com.rnfverse.domain.data.model.searchResult.songs.SongsResult
import com.rnfverse.domain.data.model.searchResult.songs.Thumbnail
import com.rnfverse.domain.data.model.searchResult.videos.VideosResult
import com.rnfverse.domain.manager.DataStoreManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One thing the user opened from Search (a song, artist, album...), kept for the Search history list. */
data class RecentSearch(
    val kind: String,
    val id: String,
    val title: String,
    /** Artists for a song, video or album; the author for a playlist; empty for an artist. */
    val by: String,
    /** The album type as YouTube names it ("Single", "EP", "Album"); empty for everything else. */
    val extra: String,
    val thumb: String,
    val explicit: Boolean,
) {
    val key: String get() = "$kind:$id"

    val isPlayable: Boolean get() = kind == SONG || kind == VIDEO

    companion object {
        const val SONG = "SONG"
        const val VIDEO = "VIDEO"
        const val ARTIST = "ARTIST"
        const val ALBUM = "ALBUM"
        const val PLAYLIST = "PLAYLIST"
        const val PODCAST = "PODCAST"
    }
}

/**
 * What was opened from Search, newest first, at most [MAX] entries. Kept in the DataStore as one
 * string (no database change), the same way the local songs list is.
 */
class RecentSearchViewModel(
    private val dataStoreManager: DataStoreManager,
) : ViewModel() {
    val items: StateFlow<List<RecentSearch>> =
        dataStoreManager
            .getString(KEY)
            .map { raw -> decode(raw) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Remembers a search result (or suggestion) the user just opened; anything else is ignored. */
    fun record(result: Any) {
        val item = result.toRecentSearchOrNull() ?: return
        save(listOf(item) + items.value.filter { it.key != item.key })
    }

    /** Moves an entry the user opened again to the top. */
    fun touch(item: RecentSearch) {
        save(listOf(item) + items.value.filter { it.key != item.key })
    }

    fun remove(key: String) {
        save(items.value.filter { it.key != key })
    }

    fun clear() {
        save(emptyList())
    }

    private fun save(list: List<RecentSearch>) {
        val raw = list.take(MAX).joinToString(RECORD) { it.encode() }
        viewModelScope.launch { dataStoreManager.putString(KEY, raw) }
    }

    private fun RecentSearch.encode(): String =
        listOf(kind, id, title, by, extra, thumb, if (explicit) "1" else "0")
            .joinToString(FIELD) { it.replace(RECORD, " ").replace(FIELD, " ") }

    private fun decode(raw: String?): List<RecentSearch> =
        raw
            ?.split(RECORD)
            ?.mapNotNull { record ->
                val f = record.split(FIELD)
                if (f.size < 7 || f[1].isBlank() || f[2].isBlank()) {
                    null
                } else {
                    RecentSearch(f[0], f[1], f[2], f[3], f[4], f[5], f[6] == "1")
                }
            }.orEmpty()

    private fun Any.toRecentSearchOrNull(): RecentSearch? =
        when (this) {
            is SongsResult ->
                RecentSearch(
                    RecentSearch.SONG,
                    videoId,
                    title.orEmpty(),
                    artists.orEmpty().joinToString(", ") { it.name },
                    "",
                    thumbnails?.lastOrNull()?.url.orEmpty(),
                    isExplicit == true,
                )
            is VideosResult ->
                RecentSearch(
                    RecentSearch.VIDEO,
                    videoId,
                    title.orEmpty(),
                    artists.orEmpty().joinToString(", ") { it.name },
                    "",
                    thumbnails?.lastOrNull()?.url.orEmpty(),
                    false,
                )
            is ArtistsResult ->
                RecentSearch(RecentSearch.ARTIST, browseId, artist, "", "", thumbnails.lastOrNull()?.url.orEmpty(), false)
            is AlbumsResult ->
                RecentSearch(
                    RecentSearch.ALBUM,
                    browseId,
                    title,
                    artists.joinToString(", ") { it.name },
                    type,
                    thumbnails.lastOrNull()?.url.orEmpty(),
                    isExplicit,
                )
            is PlaylistsResult ->
                RecentSearch(
                    if (resultType == "Podcast") RecentSearch.PODCAST else RecentSearch.PLAYLIST,
                    browseId,
                    title,
                    author,
                    "",
                    thumbnails.lastOrNull()?.url.orEmpty(),
                    false,
                )
            else -> null
        }

    private companion object {
        const val KEY = "search_recent_items"
        const val MAX = 30
        const val RECORD = "\u001E"
        const val FIELD = "\u001F"
    }
}

/** The track to play for a remembered song or video, built from what was kept (no network lookup). */
fun RecentSearch.toPlayableTrack(): Track {
    val isVideo = kind == RecentSearch.VIDEO
    return Track(
        album = null,
        artists = by.split(", ").filter { it.isNotBlank() }.map { Artist(null, it) },
        duration = null,
        durationSeconds = null,
        isAvailable = true,
        isExplicit = explicit,
        likeStatus = "INDIFFERENT",
        // A song cover is square and a video's is wide; the player tells them apart by that shape.
        thumbnails = listOf(if (isVideo) Thumbnail(404, thumb, 720) else Thumbnail(544, thumb, 544)),
        title = title,
        videoId = id,
        videoType = if (isVideo) "MUSIC_VIDEO_TYPE_UGC" else "MUSIC_VIDEO_TYPE_ATV",
        category = null,
        feedbackTokens = null,
        resultType = if (isVideo) "Video" else "Song",
    )
}
