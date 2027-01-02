package com.rnfverse.rnfmusic.viewModel

import androidx.lifecycle.viewModelScope
import com.rnfverse.common.Config
import com.rnfverse.domain.data.model.browse.album.Track
import com.rnfverse.domain.manager.DataStoreManager
import com.rnfverse.domain.mediaservice.handler.PlaylistType
import com.rnfverse.domain.mediaservice.handler.QueueData
import com.rnfverse.domain.repository.ArtistRepository
import com.rnfverse.domain.repository.PlaylistRepository
import com.rnfverse.domain.repository.SearchRepository
import com.rnfverse.domain.utils.toTrack
import com.rnfverse.rnfmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.jetbrains.compose.resources.getString
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.rnfmix_no_songs
import kotlin.random.Random

/**
 * RnfMix: you keep several named mixes. Each one is a group of artists plus how it plays, either taking
 * one song from each artist in turn ([Mode.ALTERNATE]) or with every song shuffled together
 * ([Mode.SHUFFLE]). Everything is stored on the device only.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class RnfMixViewModel(
    private val artistRepository: ArtistRepository,
    private val searchRepository: SearchRepository,
    private val playlistRepository: PlaylistRepository,
    private val dataStoreManager: DataStoreManager,
) : BaseViewModel() {
    data class MixArtist(
        val channelId: String,
        val name: String,
        val thumbnail: String?,
    )

    enum class Mode { ALTERNATE, SHUFFLE }

    data class Mix(
        val id: String,
        val name: String,
        val artists: List<MixArtist>,
        val mode: Mode,
    )

    private val _mixes = MutableStateFlow<List<Mix>>(emptyList())
    val mixes: StateFlow<List<Mix>> get() = _mixes.asStateFlow()

    /** False until the saved mixes have been read, so the screen does not flash its empty state. */
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> get() = _loaded.asStateFlow()

    private val _isPreparing = MutableStateFlow(false)
    val isPreparing: StateFlow<Boolean> get() = _isPreparing.asStateFlow()

    private val query = MutableStateFlow("")

    val searchResults: StateFlow<List<MixArtist>> =
        query
            .debounce(400)
            .distinctUntilChanged()
            .flatMapLatest { q ->
                if (q.isBlank()) {
                    flowOf(emptyList())
                } else {
                    searchRepository.getSearchDataArtist(q).map { res ->
                        res.data.orEmpty().map { MixArtist(it.browseId, it.artist, it.thumbnails.lastOrNull()?.url) }
                    }
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val followed: StateFlow<List<MixArtist>> =
        artistRepository
            .getFollowedArtists()
            .map { list -> list.map { MixArtist(it.channelId, it.name, it.thumbnails) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var mixJob: Job? = null

    init {
        viewModelScope.launch {
            var saved = decodeMixes(dataStoreManager.getString(MIXES_KEY).firstOrNull())
            if (saved.isEmpty()) {
                // The first version kept a single artist list: it becomes the first mix.
                val old = decodeArtists(dataStoreManager.getString(OLD_ARTISTS_KEY).firstOrNull())
                if (old.isNotEmpty()) saved = listOf(Mix(newId(), "My RnfMix", old, Mode.ALTERNATE))
            }
            _mixes.value = saved
            _loaded.value = true
        }
    }

    fun search(text: String) {
        query.value = text.trim()
    }

    fun createMix(
        name: String,
        artists: List<MixArtist>,
        mode: Mode = Mode.ALTERNATE,
    ): String {
        val mix = Mix(newId(), name.trim().ifBlank { "RnfMix ${_mixes.value.size + 1}" }, artists, mode)
        _mixes.value = _mixes.value + mix
        persist()
        return mix.id
    }

    fun updateMix(
        id: String,
        name: String? = null,
        artists: List<MixArtist>? = null,
        mode: Mode? = null,
    ) {
        _mixes.value =
            _mixes.value.map {
                if (it.id != id) it else it.copy(name = name?.trim()?.ifBlank { null } ?: it.name, artists = artists ?: it.artists, mode = mode ?: it.mode)
            }
        persist()
    }

    fun deleteMix(id: String) {
        _mixes.value = _mixes.value.filterNot { it.id == id }
        persist()
    }

    private fun persist() {
        val raw = _mixes.value.joinToString(RECORD) { encodeMix(it) }
        viewModelScope.launch {
            dataStoreManager.putString(MIXES_KEY, raw)
            com.rnfverse.rnfmusic.auth.CloudBridge.requestImmediateSync?.invoke()
        }
    }

    fun play(mixId: String) {
        val mix = _mixes.value.firstOrNull { it.id == mixId } ?: return
        if (mix.artists.isEmpty() || _isPreparing.value) return
        mixJob?.cancel()
        _isPreparing.value = true
        mixJob =
            viewModelScope.launch {
                try {
                    val gate = Semaphore(4)
                    val lists =
                        mix.artists
                            .map { artist -> async { gate.withPermit { songsOf(artist) } } }
                            .awaitAll()
                    val queue = build(lists, mix.mode)
                    if (queue.isEmpty()) {
                        makeToast(getString(Res.string.rnfmix_no_songs))
                        return@launch
                    }
                    setQueueData(
                        QueueData.Data(
                            listTracks = queue,
                            firstPlayedTrack = queue.first(),
                            playlistId = "rnfmix_${mix.id}",
                            playlistName = mix.name,
                            // A plain list: nothing from other artists is added after it.
                            playlistType = PlaylistType.PLAYLIST,
                            continuation = null,
                        ),
                    )
                    loadMediaItem(queue.first(), Config.ALBUM_CLICK, 0)
                } finally {
                    _isPreparing.value = false
                }
            }
    }

    /** The artist's songs: the full "Songs" list when the artist page has one, else the popular songs. */
    private suspend fun songsOf(artist: MixArtist): List<Track> {
        val page = artistRepository.getArtistData(artist.channelId).firstOrNull()?.data ?: return emptyList()
        val full =
            page.songs
                ?.browseId
                ?.let { id -> playlistRepository.getFullPlaylistData(id, "").firstOrNull()?.data?.tracks }
                .orEmpty()
        val list = full.ifEmpty { page.songs?.results.orEmpty().map { it.toTrack() } }
        return list.take(MAX_PER_ARTIST)
    }

    private fun build(
        lists: List<List<Track>>,
        mode: Mode,
    ): ArrayList<Track> {
        // Each artist's songs are shuffled first, so a mix is different every time it is played.
        val perArtist = lists.map { it.shuffled() }
        val seen = HashSet<String>()
        val out = ArrayList<Track>()
        when (mode) {
            Mode.ALTERNATE -> {
                val longest = perArtist.maxOfOrNull { it.size } ?: 0
                for (i in 0 until longest) {
                    for (songs in perArtist) {
                        val track = songs.getOrNull(i) ?: continue
                        if (seen.add(track.videoId)) out.add(track)
                    }
                }
            }
            Mode.SHUFFLE ->
                perArtist.flatten().shuffled().forEach { track ->
                    if (seen.add(track.videoId)) out.add(track)
                }
        }
        return out
    }

    private fun newId(): String = Random.nextLong().toULong().toString(16)

    private fun encodeArtists(list: List<MixArtist>): String =
        list.joinToString(ARTIST_SEP) { listOf(it.channelId, it.name, it.thumbnail.orEmpty()).joinToString(PART) { f -> clean(f) } }

    private fun decodeArtists(raw: String?): List<MixArtist> =
        raw
            ?.split(ARTIST_SEP, RECORD)
            ?.mapNotNull { rec ->
                val f = rec.split(PART, FIELD)
                if (f.size >= 2 && f[0].isNotBlank()) MixArtist(f[0], f[1], f.getOrNull(2)?.ifBlank { null }) else null
            }.orEmpty()

    private fun encodeMix(mix: Mix): String = listOf(mix.id, clean(mix.name), mix.mode.name, encodeArtists(mix.artists)).joinToString(FIELD)

    private fun decodeMixes(raw: String?): List<Mix> =
        raw
            ?.split(RECORD)
            ?.mapNotNull { rec ->
                val f = rec.split(FIELD)
                if (f.size >= 4 && f[0].isNotBlank()) {
                    Mix(f[0], f[1], decodeArtists(f[3]), runCatching { Mode.valueOf(f[2]) }.getOrDefault(Mode.ALTERNATE))
                } else {
                    null
                }
            }.orEmpty()

    private fun clean(s: String) = s.replace(FIELD, " ").replace(RECORD, " ").replace(ARTIST_SEP, " ").replace(PART, " ")

    private companion object {
        const val MIXES_KEY = "rnfmix_mixes"
        const val OLD_ARTISTS_KEY = "rnfmix_artists"
        const val RECORD = "\u001E" // between mixes (and between artists of the first version's list)
        const val FIELD = "\u001F" // between the parts of a mix
        const val ARTIST_SEP = "\u001D" // between the artists of a mix
        const val PART = "\u001C" // between the parts of an artist
        const val MAX_PER_ARTIST = 60
    }
}
