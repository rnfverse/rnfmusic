package com.rnfverse.rnfmusic.viewModel

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onStart
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rnfverse.common.Config
import com.rnfverse.domain.data.entities.AlbumEntity
import com.rnfverse.domain.data.entities.ArtistEntity
import com.rnfverse.domain.data.entities.LocalPlaylistEntity
import com.rnfverse.domain.data.entities.PlaylistEntity
import com.rnfverse.domain.data.entities.SongEntity
import com.rnfverse.domain.data.model.home.Content
import com.rnfverse.domain.data.model.home.HomeItem
import com.rnfverse.domain.data.model.searchResult.songs.Album
import com.rnfverse.domain.data.model.searchResult.songs.Artist
import com.rnfverse.domain.data.model.searchResult.songs.Thumbnail
import com.rnfverse.domain.extension.now
import com.rnfverse.domain.repository.AlbumRepository
import com.rnfverse.domain.repository.AnalyticsRepository
import com.rnfverse.domain.repository.ArtistRepository
import com.rnfverse.domain.repository.CommonRepository
import com.rnfverse.domain.repository.LocalPlaylistRepository
import com.rnfverse.domain.repository.PlaylistRepository
import com.rnfverse.domain.repository.SongRepository
import com.rnfverse.rnfmusic.ui.component.LOCAL_PLAYLIST_PREFIX
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.getString
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.home_favourite_artists
import rnfmusic.composeapp.generated.resources.home_jump_back_in
import rnfmusic.composeapp.generated.resources.home_picked_for_you
import rnfmusic.composeapp.generated.resources.home_recents
import rnfmusic.composeapp.generated.resources.home_your_playlists
import rnfmusic.composeapp.generated.resources.quick_picks

/**
 * The Home rows that YouTube Music does not send, built from what you actually do in the app, the way
 * Spotify builds them. "Recent" here means what you played or opened last, taken from the listening history
 * (the library's own "recent" list is oldest-first, which is why it cannot be used directly).
 *
 * - **Quick picks**: the songs you play most, four to a column.
 * - **Recents**: only what you played or opened in the last two weeks: songs, albums and playlists, newest first.
 * - **Jump back in**: the opposite: songs, albums, artists and playlists you played a lot but have not touched for
 *   over two weeks, mixed together.
 * - **Your favourite artists**: the artists you follow, then your most-played ones, then ones opened lately.
 * - **Your playlists**: the playlists you made in the app and the ones saved in your library.
 *
 * Each row is an ordinary [HomeItem] whose cards are the ones Home already draws, so they look, play and navigate
 * like any other shelf. Nothing appears twice in a row, and a row with nothing to show is left out.
 */
class HomeLocalShelvesViewModel(
    private val commonRepository: CommonRepository,
    private val songRepository: SongRepository,
    private val artistRepository: ArtistRepository,
    private val playlistRepository: PlaylistRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val albumRepository: AlbumRepository,
) : ViewModel() {
    private class Titles(
        val quickPicks: String,
        val recents: String,
        val jumpBackIn: String,
        val favouriteArtists: String,
        val yourPlaylists: String,
        val pickedForYou: String,
    )

    private class Library(
        val titles: Titles?,
        val mostPlayed: List<SongEntity>,
        val recent: List<Any>,
        val followed: List<ArtistEntity>,
        val playlists: List<PlaylistEntity>,
    )

    private class Entry(
        val time: LocalDateTime?,
        val content: Content,
    )

    private val titles = MutableStateFlow<Titles?>(null)

    private companion object {
        /** How far back "recent" reaches; older than this is "a while ago" for Jump back in. */
        const val RECENT_DAYS = 14
    }

    init {
        viewModelScope.launch {
            titles.value =
                Titles(
                    quickPicks = getString(Res.string.quick_picks),
                    recents = getString(Res.string.home_recents),
                    jumpBackIn = getString(Res.string.home_jump_back_in),
                    favouriteArtists = getString(Res.string.home_favourite_artists),
                    yourPlaylists = getString(Res.string.home_your_playlists),
                    pickedForYou = getString(Res.string.home_picked_for_you),
                )
        }
    }

    private val library =
        combine(
            titles,
            songRepository.getMostPlayedSongs(),
            commonRepository.getAllRecentData(),
            artistRepository.getFollowedArtists(),
            playlistRepository.getAllPlaylists(60),
        ) { t, mostPlayed, recent, followed, playlists -> Library(t, mostPlayed, recent.toList(), followed, playlists) }

    val shelves: StateFlow<List<HomeItem>> =
        combine(
            library,
            localPlaylistRepository.getAllLocalPlaylists(),
            // A new play changes the history, so the rows are rebuilt after every play.
            flow { emitAll(analyticsRepository.getTotalPlaybackEventCount()) },
        ) { lib, local, _ -> if (lib.titles == null) emptyList() else build(lib.titles, lib, local) }
            // The rows are not needed for the first frame: waiting lets the app open smoothly before this does its
            // database reads.
            .onStart { delay(1500) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private suspend fun build(
        t: Titles,
        lib: Library,
        localPlaylists: List<LocalPlaylistEntity>,
    ): List<HomeItem> {
        val recent =
            lib.recent.filter {
                when (it) {
                    is SongEntity -> it.inLibrary != Config.REMOVED_SONG_DATE_TIME
                    is PlaylistEntity -> !it.id.startsWith("RD") && it.id != "LM"
                    is AlbumEntity, is ArtistEntity, is LocalPlaylistEntity -> true
                    else -> false
                }
            }
        val savedPlaylists = lib.playlists.filter { !it.id.startsWith("RD") && it.id != "LM" }

        // The real play history, newest first: when each song was last played, and how often.
        val events = runCatching { analyticsRepository.getPlaybackEventsByOffset(0, 1500).first() }.getOrDefault(emptyList())
        val lastPlayed = LinkedHashMap<String, LocalDateTime>()
        val playCount = HashMap<String, Int>()
        events.forEach {
            if (it.videoId.isEmpty()) return@forEach
            if (it.videoId !in lastPlayed) lastPlayed[it.videoId] = it.timestamp
            playCount[it.videoId] = (playCount[it.videoId] ?: 0) + 1
        }
        val nowTime = now()
        // "Recent" is the last RECENT_DAYS days; anything last played before that is "a while ago".
        val cutoff = LocalDateTime(nowTime.date.minus(RECENT_DAYS, DateTimeUnit.DAY), nowTime.time)

        suspend fun song(id: String): SongEntity? =
            runCatching { songRepository.getSongById(id).first() }.getOrNull()?.takeIf { it.inLibrary != Config.REMOVED_SONG_DATE_TIME }

        suspend fun albumContent(
            song: SongEntity,
            albumId: String,
        ): Content = runCatching { albumRepository.getAlbum(albumId).first() }.getOrNull()?.toContent() ?: song.albumContent(albumId)

        // ---- Recent: what you played in the last two weeks. ----
        val recentSongs =
            lastPlayed.entries
                .filter { it.value >= cutoff }
                .take(30)
                .mapNotNull { (id, time) -> song(id)?.let { it to time } }
        val recentAlbums = LinkedHashMap<String, Entry>()
        for ((s, time) in recentSongs) {
            val id = s.albumId ?: continue
            if (id !in recentAlbums && recentAlbums.size < 10) recentAlbums[id] = Entry(time, albumContent(s, id))
        }
        val recentArtistIds = recentSongs.flatMap { it.first.artistId.orEmpty() }.toSet()

        val out = mutableListOf<HomeItem>()

        // Quick picks.
        val quick =
            lib.mostPlayed
                .filter { it.inLibrary != Config.REMOVED_SONG_DATE_TIME && it.totalPlayTime > 0 }
                .map { it.toContent() }
                .unique()
                .take(20)
                .ifEmpty { recentSongs.map { it.first.toContent() }.unique().take(20) }
        if (quick.size >= 4) out += HomeItem(contents = quick, title = t.quickPicks, itemsPerColumn = 4)

        // Recents: only songs, albums and playlists from the last two weeks, newest first. No artists.
        val recents = mutableListOf<Entry>()
        recentSongs.forEach { (song, time) -> recents += Entry(time, song.toContent()) }
        recents += recentAlbums.values
        recent.forEach { item ->
            when (item) {
                is AlbumEntity -> if (item.inLibrary >= cutoff) recents += Entry(item.inLibrary, item.toContent())
                is PlaylistEntity -> if (item.inLibrary >= cutoff) recents += Entry(item.inLibrary, item.toContent())
                is LocalPlaylistEntity -> if (item.inLibrary >= cutoff) recents += Entry(item.inLibrary, item.toContent())
                else -> Unit
            }
        }
        val recentsList = recents.newestFirst().withoutAlbumsOfSongs().take(14)
        if (recentsList.isNotEmpty()) out += HomeItem(contents = recentsList, title = t.recents)

        // ---- Jump back in: songs, albums, artists and playlists you loved but have not touched for over two weeks. ----
        val oldSongs =
            lastPlayed.entries
                .filter { it.value < cutoff }
                .sortedWith(compareByDescending<Map.Entry<String, LocalDateTime>> { playCount[it.key] ?: 0 }.thenByDescending { it.value })
                .take(30)
                .mapNotNull { (id, time) -> song(id)?.let { it to time } }
        val oldAlbums = LinkedHashMap<String, Content>()
        for ((s, _) in oldSongs) {
            val id = s.albumId ?: continue
            if (id !in recentAlbums && id !in oldAlbums && oldAlbums.size < 8) oldAlbums[id] = albumContent(s, id)
        }
        val oldArtists = LinkedHashMap<String, Content>()
        for ((s, _) in oldSongs) {
            val id = s.artistId?.firstOrNull() ?: continue
            if (id in recentArtistIds || id in oldArtists || oldArtists.size >= 8) continue
            runCatching { artistRepository.getArtistById(id).first() }.getOrNull()?.let { oldArtists[id] = it.toContent() }
        }
        val oldPlaylists =
            (savedPlaylists.filter { it.inLibrary < cutoff }.map { it.inLibrary to it.toContent() } +
                localPlaylists.filter { it.inLibrary < cutoff }.map { it.inLibrary to it.toContent() })
                .sortedByDescending { it.first }
                .map { it.second }
                .take(8)
        // Mixed in turn, so the row is not all songs: song, album, artist, playlist, song...
        val jumpLists = listOf(oldSongs.map { it.first.toContent() }, oldAlbums.values.toList(), oldArtists.values.toList(), oldPlaylists)
        val jumpList = mutableListOf<Content>()
        for (round in 0 until 8) jumpLists.forEach { list -> list.getOrNull(round)?.let { jumpList += it } }
        val jumpUnique = jumpList.unique().withoutAlbumsOfSongs().take(16)
        if (jumpUnique.isNotEmpty()) out += HomeItem(contents = jumpUnique, title = t.jumpBackIn)

        // Picked for you: one song, the same all day: a favourite you have not played for a while, else your top song.
        val pickPool =
            (oldSongs.map { it.first } + lib.mostPlayed.filter { it.inLibrary != Config.REMOVED_SONG_DATE_TIME && it.totalPlayTime > 0 })
                .distinctBy { it.videoId }
                .filter { it.videoId !in recentSongs.map { r -> r.first.videoId } }
        val pick = pickPool.getOrNull(((nowTime.date.year * 366 + nowTime.date.dayOfYear) % maxOf(pickPool.size, 1)).toInt().coerceAtLeast(0))
        if (pick != null) out += HomeItem(contents = listOf(pick.toContent()), title = t.pickedForYou)

        // Your favourite artists.
        val topArtistIds = lib.mostPlayed.mapNotNull { it.artistId?.firstOrNull() }.distinct().take(10)
        val topArtists = topArtistIds.mapNotNull { id -> runCatching { artistRepository.getArtistById(id).first() }.getOrNull() }
        val playedArtists = recentArtistIds.take(8).mapNotNull { id -> runCatching { artistRepository.getArtistById(id).first() }.getOrNull() }
        val artists =
            (lib.followed + topArtists + recent.filterIsInstance<ArtistEntity>() + playedArtists)
                .distinctBy { it.channelId }
                .map { it.toContent() }
                .take(14)
        if (artists.isNotEmpty()) out += HomeItem(contents = artists, title = t.favouriteArtists)

        // Your playlists: made in the app, or saved from YouTube.
        val mine = mutableListOf<Entry>()
        localPlaylists.forEach { mine += Entry(it.inLibrary, it.toContent()) }
        savedPlaylists.forEach { mine += Entry(it.inLibrary, it.toContent()) }
        val mineList = mine.newestFirst().take(20)
        if (mineList.isNotEmpty()) out += HomeItem(contents = mineList, title = t.yourPlaylists)

        return out
    }

    /** A song and its own album look like the same card twice, so the album gives way to the song. */
    private fun List<Content>.withoutAlbumsOfSongs(): List<Content> {
        val songs = filter { !it.videoId.isNullOrEmpty() }
        val ids = songs.mapNotNull { it.album?.id }.toSet()
        val names = songs.mapNotNull { it.album?.name?.takeIf { n -> n.isNotBlank() }?.lowercase() }.toSet()
        return filterNot {
            it.videoId.isNullOrEmpty() &&
                it.browseId?.startsWith("MPRE") == true &&
                (it.browseId in ids || it.title.lowercase() in names)
        }
    }

    /** Newest first, nothing twice, entries without a time last. */
    private fun List<Entry>.newestFirst(): List<Content> =
        sortedWith(compareByDescending<Entry, LocalDateTime?>(nullsFirst<LocalDateTime>()) { it.time }).map { it.content }.unique()

    private fun List<Content>.unique(): List<Content> = distinctBy { it.videoId?.takeIf { v -> v.isNotEmpty() } ?: it.playlistId ?: it.browseId ?: it.title }

    // Square thumbnails mark a card as a song (Home draws wide ones as videos).
    private fun square(url: String?): List<Thumbnail> = url?.takeIf { it.isNotBlank() }?.let { listOf(Thumbnail(544, it, 544)) } ?: emptyList()

    private fun SongEntity.toContent() =
        Content(
            album = albumId?.let { Album(it, albumName ?: "") },
            artists = artistName?.mapIndexed { i, name -> Artist(artistId?.getOrNull(i), name) },
            description = null,
            isExplicit = isExplicit,
            playlistId = null,
            browseId = null,
            thumbnails = square(thumbnails),
            title = title,
            videoId = videoId,
            views = null,
            durationSeconds = durationSeconds,
            videoType = videoType,
        )

    /** An album known only from a song that was played from it. */
    private fun SongEntity.albumContent(id: String) =
        Content(
            album = null,
            artists = artistName?.mapIndexed { i, name -> Artist(artistId?.getOrNull(i), name) },
            description = null,
            isExplicit = false,
            playlistId = null,
            browseId = id,
            thumbnails = square(thumbnails),
            title = albumName ?: title,
            videoId = null,
            views = null,
        )

    private fun AlbumEntity.toContent() =
        Content(
            album = null,
            artists = artistName?.mapIndexed { i, name -> Artist(artistId?.getOrNull(i), name) },
            description = type,
            isExplicit = false,
            playlistId = null,
            browseId = browseId,
            thumbnails = square(thumbnails),
            title = title,
            videoId = null,
            views = null,
        )

    private fun ArtistEntity.toContent() =
        Content(
            album = null,
            artists = null,
            description = null,
            isExplicit = false,
            playlistId = null,
            browseId = channelId,
            thumbnails = square(thumbnails),
            title = name,
            videoId = null,
            views = null,
        )

    private fun PlaylistEntity.toContent() =
        Content(
            album = null,
            artists = author?.takeIf { it.isNotBlank() }?.let { listOf(Artist(null, it)) },
            description = null,
            isExplicit = false,
            playlistId = id,
            browseId = null,
            thumbnails = square(thumbnails),
            title = title,
            videoId = null,
            views = null,
        )

    private fun LocalPlaylistEntity.toContent() =
        Content(
            album = null,
            artists = null,
            description = null,
            isExplicit = false,
            playlistId = LOCAL_PLAYLIST_PREFIX + id,
            browseId = null,
            thumbnails = square(thumbnail),
            title = title,
            videoId = null,
            views = null,
        )
}
