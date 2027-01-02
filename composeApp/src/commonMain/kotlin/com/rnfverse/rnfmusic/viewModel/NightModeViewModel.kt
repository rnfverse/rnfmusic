package com.rnfverse.rnfmusic.viewModel

import androidx.lifecycle.viewModelScope
import com.rnfverse.common.Config
import com.rnfverse.domain.data.model.browse.album.Track
import com.rnfverse.domain.data.entities.SongEntity
import com.rnfverse.domain.extension.now
import com.rnfverse.domain.manager.DataStoreManager
import com.rnfverse.domain.mediaservice.handler.PlaylistType
import com.rnfverse.domain.mediaservice.handler.QueueData
import com.rnfverse.domain.repository.AnalyticsRepository
import com.rnfverse.domain.repository.SearchRepository
import com.rnfverse.domain.repository.SongRepository
import com.rnfverse.domain.utils.toListTrack
import com.rnfverse.domain.utils.toTrack
import com.rnfverse.rnfmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.night_listened_empty
import rnfmusic.composeapp.generated.resources.night_no_songs

/** The hours the night features run: 21:00 up to 05:00. Shared by the mood prompt and the Home night theme. */
object NightHours {
    const val START = 21
    const val END = 5

    fun isNight(hour: Int): Boolean = hour >= START || hour < END
}

/**
 * Night mode: at night, when the app opens, ask what you want to listen to (devotional, romantic,
 * sad, ...) and whether it should be songs you already listened to, new songs, or a mix.
 *
 * "Listened" songs come from your listening history; the app has no genre tag for a song, so a song is
 * matched to a mood by words in its title, artist and album. "New" songs are searched for the mood and
 * leave out everything you have already played.
 */
class NightModeViewModel(
    private val songRepository: SongRepository,
    private val searchRepository: SearchRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val dataStoreManager: DataStoreManager,
) : BaseViewModel() {
    /**
     * [words] are every word that hints at the genre; [strong] are the few that settle it (a song called
     * "Hanuman Chalisa" is devotional, a song with "Ram" in its name might not be). [queries] are what is
     * searched on YouTube Music for new songs.
     */
    enum class Genre(
        val query: String,
        val words: Set<String>,
        val strong: Set<String>,
        val queries: List<String>,
        // A song with any of these never fits, whatever else it says ("bhakti" in "Desh Bhakti" is patriotic).
        val reject: Set<String> = emptySet(),
    ) {
        DEVOTIONAL(
            "devotional",
            setOf(
                "bhajan", "aarti", "arti", "mantra", "chalisa", "ram", "shri", "shree", "shiv", "shiva", "mahadev", "hanuman",
                "krishna", "radha", "ganesh", "ganpati", "durga", "mata", "sai", "bhakti", "devotional", "kirtan", "gayatri",
                "govind", "narayan", "balaji", "lakshmi", "saraswati", "bholenath", "bajrang", "shambhu", "madhav", "kanha",
                "sita", "jai", "hare", "om", "prabhu", "bhagwan", "ishwar", "shlok", "stotram", "jagrata",
            ),
            setOf(
                "bhajan", "aarti", "arti", "mantra", "chalisa", "bhakti", "devotional", "kirtan", "gayatri", "shlok", "stotram",
                "jagrata", "hanuman", "mahadev", "bholenath", "ganesh", "ganpati", "durga", "krishna", "shiv", "shiva", "radha",
                "kanha", "bajrang", "shambhu", "balaji", "lakshmi", "saraswati", "govind", "narayan", "bhagwan",
            ),
            listOf("devotional songs", "bhajan songs", "bhakti songs"),
            setOf(
                "desh", "deshbhakti", "patriotic", "vande", "mataram", "jana", "gana", "tiranga", "flag", "republic", "independence",
                "army", "soldier", "shaheed", "india", "hindustan", "dj", "remix", "lofi", "slowed", "reverb", "party", "love", "romantic",
            ),
        ),
        ROMANTIC(
            "romantic",
            setOf(
                "love", "pyaar", "pyar", "ishq", "ishqe", "mohabbat", "romantic", "valentine", "sanam", "humsafar", "jaan",
                "jaanam", "sajna", "raabta", "rabta", "kiss", "dilbar", "tujhe", "tera", "hamesha", "forever", "heart",
            ),
            setOf("romantic", "love", "pyaar", "pyar", "ishq", "ishqe", "mohabbat", "valentine", "sanam", "humsafar", "raabta", "rabta", "dilbar", "jaanam"),
            listOf("romantic songs", "bollywood love songs", "romantic hindi songs"),
            setOf("bhajan", "aarti", "chalisa", "mantra", "devotional", "patriotic", "desh"),
        ),
        SAD(
            "sad",
            setOf(
                "sad", "dard", "bewafa", "bewafaa", "judaai", "judai", "alvida", "tanha", "tanhaai", "tanhai", "rula", "aansu",
                "ansu", "broken", "heartbreak", "cry", "lonely", "alone", "gham", "ghum", "yaad", "khamosh", "adhura", "bichad",
                "breakup", "tears", "miss", "khudaya", "tadap", "zakhm",
            ),
            setOf("sad", "dard", "bewafa", "bewafaa", "judaai", "judai", "alvida", "tanha", "tanhai", "rula", "aansu", "broken", "heartbreak", "breakup", "tears", "tadap", "zakhm"),
            listOf("sad songs", "heartbreak songs", "sad hindi songs"),
            setOf("bhajan", "aarti", "chalisa", "mantra", "devotional", "party", "dance", "remix", "dj"),
        ),
        CHILL(
            "chill",
            setOf("chill", "lofi", "lo", "fi", "relax", "calm", "acoustic", "unplugged", "slowed", "reverb", "mellow", "soft"),
            setOf("chill", "lofi", "relax", "calm", "mellow", "acoustic", "unplugged", "slowed", "reverb"),
            listOf("chill songs", "lofi songs", "relaxing songs"),
            setOf("party", "dj", "dance", "bhajan", "aarti", "chalisa", "mantra", "devotional", "krishna", "ram", "shiv", "radha", "hanuman"),
        ),
        SLEEP(
            "sleep music",
            setOf("sleep", "lullaby", "lori", "night", "dream", "dreams", "ambient", "soothing", "peaceful", "meditation"),
            setOf("sleep", "lullaby", "lori", "ambient", "meditation", "soothing", "peaceful"),
            listOf("sleep music", "lullaby", "calm sleep songs"),
            setOf("party", "dj", "dance", "remix", "bhajan"),
        ),
        PARTY(
            "party",
            setOf("party", "dance", "dj", "remix", "club", "bass", "bhangra", "nachle", "dhol", "beat", "banger"),
            setOf("party", "dance", "dj", "remix", "club", "bhangra", "banger", "nachle", "dhol"),
            listOf("party songs", "dance songs", "punjabi party songs"),
            setOf("sad", "breakup", "lofi", "slowed", "reverb", "sleep", "lullaby", "bhajan", "aarti", "chalisa", "mantra", "devotional", "unplugged", "acoustic"),
        ),
    }

    enum class Source { MIX, LISTENED, NEW }

    val enabled: StateFlow<Boolean> =
        dataStoreManager
            .getString(ENABLED_KEY)
            .map { it != "0" }
            .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setEnabled(value: Boolean) {
        viewModelScope.launch { dataStoreManager.putString(ENABLED_KEY, if (value) "1" else "0") }
    }

    /** Whether Home wears the moonlit look at night (Settings -> Night theme). On unless switched off. */
    val themeEnabled: StateFlow<Boolean> =
        dataStoreManager
            .getString(THEME_KEY)
            .map { it != "0" }
            .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setThemeEnabled(value: Boolean) {
        viewModelScope.launch { dataStoreManager.putString(THEME_KEY, if (value) "1" else "0") }
    }

    private val _isPreparing = MutableStateFlow(false)
    val isPreparing: StateFlow<Boolean> get() = _isPreparing.asStateFlow()

    /** True once per app start, at night, unless it was switched off in Settings. */
    suspend fun shouldPrompt(): Boolean {
        if (promptedThisLaunch) return false
        val hour = now().hour
        if (hour < NIGHT_START && hour >= NIGHT_END) return false
        if (dataStoreManager.getString(ENABLED_KEY).firstOrNull() == "0") return false
        promptedThisLaunch = true
        return true
    }

    fun play(
        genre: Genre,
        source: Source,
    ) {
        if (_isPreparing.value) return
        _isPreparing.value = true
        viewModelScope.launch {
            try {
                val played = playedVideoIds()
                val listened = if (source == Source.NEW) emptyList() else listenedSongs(genre, played)
                val fresh = searchSongs(genre).filter { it.videoId !in played }.let { found ->
                    // New songs are held to the same test: keep the ones that clearly fit, and when too few do,
                    // at least drop the ones that clearly belong to another genre.
                    val fitting = found.filter { fits(textOf(it), genre) }
                    if (fitting.size >= MIN_FITTING) fitting else found.filterNot { conflicts(wordsOf(textOf(it)), genre) }
                }
                val queue = build(source, listened, fresh)
                if (queue.isEmpty()) {
                    makeToast(getString(Res.string.night_no_songs))
                    return@launch
                }
                if (source == Source.LISTENED && listened.isEmpty()) makeToast(getString(Res.string.night_listened_empty))
                setQueueData(
                    QueueData.Data(
                        listTracks = queue,
                        firstPlayedTrack = queue.first(),
                        playlistId = "night_${genre.name.lowercase()}",
                        playlistName = "Night: ${genre.query}",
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

    private fun build(
        source: Source,
        listened: List<Track>,
        fresh: List<Track>,
    ): ArrayList<Track> {
        val out = ArrayList<Track>()
        val seen = HashSet<String>()
        fun add(track: Track) {
            if (out.size < MAX_QUEUE && seen.add(track.videoId)) out.add(track)
        }
        when (source) {
            Source.LISTENED -> (listened.ifEmpty { fresh }).forEach(::add)
            Source.NEW -> fresh.forEach(::add)
            Source.MIX -> {
                val longest = maxOf(listened.size, fresh.size)
                for (i in 0 until longest) {
                    listened.getOrNull(i)?.let(::add)
                    fresh.getOrNull(i)?.let(::add)
                }
            }
        }
        return out
    }

    /** Every video you have played at least once (from the listening history). */
    private suspend fun playedVideoIds(): Set<String> =
        analyticsRepository
            .getPlaybackEventsByOffset(0, MAX_EVENTS)
            .firstOrNull()
            .orEmpty()
            .map { it.videoId }
            .toSet()

    private suspend fun listenedSongs(
        genre: Genre,
        played: Set<String>,
    ): List<Track> =
        songRepository
            .getRecentSong(MAX_SONGS, 0)
            .filter { it.videoId in played && matches(it, genre) }
            .map { it.toTrack() }
            .shuffled()
            .take(MAX_QUEUE)

    private suspend fun searchSongs(genre: Genre): List<Track> {
        val results = ArrayList<Track>()
        for (q in genre.queries) {
            val found =
                runCatching { searchRepository.getSearchDataSong(q).firstOrNull()?.data?.toListTrack() }
                    .getOrNull()
                    .orEmpty()
            results.addAll(found)
        }
        return results.distinctBy { it.videoId }.shuffled()
    }

    private fun matches(
        song: SongEntity,
        genre: Genre,
    ): Boolean = fits(song.title + " " + song.albumName.orEmpty(), genre)

    private fun textOf(track: Track): String =
        // The title and album only. Artist names are left out on purpose: "Udit Narayan" made a love song devotional.
        track.title + " " + track.album?.name.orEmpty()

    private fun wordsOf(text: String): Set<String> = text.lowercase().split(NON_LETTERS).filter { it.isNotEmpty() }.toSet()

    /**
     * A song fits a genre when its words score at least 2 (a settling word is worth 2, a merely hinting word 1)
     * and it carries no settling word of another genre: a romantic song called "Ram Chahe Leela" is not devotional,
     * and a bhajan that says "love" still is.
     */
    private fun fits(
        text: String,
        genre: Genre,
    ): Boolean {
        val words = wordsOf(text)
        val score = words.fold(0) { acc, w -> acc + (if (w in genre.strong) 2 else if (w in genre.words) 1 else 0) }
        return score >= 2 && !conflicts(words, genre)
    }

    /**
     * True when the song clearly belongs somewhere else: it has a word this genre rejects, or a settling word of a
     * genre that cannot share a playlist with it (a devotional night has no love songs, remixes or lofi; a party
     * has no heartbreak or bhajans). Chill, sleep and romantic are allowed to overlap a little.
     */
    private fun conflicts(
        words: Set<String>,
        genre: Genre,
    ): Boolean {
        if (words.any { it in genre.reject }) return true
        val excluded = EXCLUDES[genre].orEmpty()
        return excluded.any { other -> words.any { it in other.strong } }
    }

    private companion object {
        /** For each genre, the genres whose settling words keep a song out of it. */
        val EXCLUDES: Map<Genre, Set<Genre>> =
            mapOf(
                Genre.DEVOTIONAL to setOf(Genre.ROMANTIC, Genre.SAD, Genre.PARTY, Genre.CHILL),
                Genre.ROMANTIC to setOf(Genre.DEVOTIONAL, Genre.PARTY),
                Genre.SAD to setOf(Genre.DEVOTIONAL, Genre.PARTY),
                Genre.CHILL to setOf(Genre.DEVOTIONAL, Genre.PARTY),
                Genre.SLEEP to setOf(Genre.PARTY),
                Genre.PARTY to setOf(Genre.DEVOTIONAL, Genre.SAD, Genre.SLEEP, Genre.CHILL),
            )

        const val ENABLED_KEY = "night_prompt_enabled"
        const val THEME_KEY = "night_theme_enabled"
        const val NIGHT_START = NightHours.START
        const val NIGHT_END = NightHours.END
        const val MAX_EVENTS = 3000
        const val MAX_SONGS = 1500
        const val MAX_QUEUE = 50
        const val MIN_FITTING = 10
        val NON_LETTERS = Regex("[^a-z0-9]+")
        var promptedThisLaunch = false
    }
}
