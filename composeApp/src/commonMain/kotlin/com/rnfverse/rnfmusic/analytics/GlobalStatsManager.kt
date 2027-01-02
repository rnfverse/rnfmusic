package com.rnfverse.rnfmusic.analytics

import com.rnfverse.domain.data.model.analytics.GlobalArtistStat
import com.rnfverse.domain.data.model.analytics.GlobalChartPeriod
import com.rnfverse.domain.data.model.analytics.GlobalChartSort
import com.rnfverse.domain.data.model.analytics.GlobalRankCache
import com.rnfverse.domain.data.model.analytics.GlobalSongStat
import com.rnfverse.domain.data.model.analytics.GlobalStatsDelta
import com.rnfverse.domain.data.model.analytics.GlobalStatsEventHook
import com.rnfverse.domain.data.model.analytics.GlobalStatsSnapshot
import com.rnfverse.domain.extension.now
import com.rnfverse.domain.repository.ArtistRepository
import com.rnfverse.domain.repository.SongRepository
import com.rnfverse.logger.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.Volatile
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private const val TAG = "GlobalStats"
private const val MIN_PLAY_MS = 30_000L
private const val MAX_SINGLE_PLAY_MS = 15 * 60_000L
private const val MAX_PENDING_SONGS = 40

/** Platform backend that reads/writes anonymous global aggregate stats in Firestore. */
interface GlobalStatsStore {
    suspend fun flush(delta: GlobalStatsDelta)

    suspend fun fetchTopStats(
        period: GlobalChartPeriod = GlobalChartPeriod.ALL_TIME,
        periodKey: String? = null,
        sort: GlobalChartSort = GlobalChartSort.TOTAL_TIME,
        countryFilter: String? = null,
        songLimit: Int = 100,
        artistLimit: Int = 50,
    ): GlobalStatsSnapshot

    /** Sends an ephemeral non-identifying heartbeat for the live listener counter. */
    suspend fun sendPresenceHeartbeat(sessionId: String, nowMs: Long) {}
}

/**
 * Plugged in by Android (`FirestoreGlobalStatsStore`) and Desktop (`DesktopGlobalStatsStore`).
 * Batches plays, likes, peak hours, period buckets (month/week), and coarse region codes in memory
 * so Firestore Spark limits stay minimal.
 */
@OptIn(ExperimentalTime::class)
object GlobalStatsBridge {
    @Volatile var store: GlobalStatsStore? = null

    /** Controlled by the user's Settings switch. */
    @Volatile var enabled: Boolean = true

    /** Coarse ISO country code from app preferences (e.g., "IN", "US") — never GPS or IP. */
    @Volatile var regionCode: String? = null

    /** Ephemeral random session id for the live listener counter (never saved or tied to account). */
    private val sessionId: String = "s_${Random.nextLong(100_000_000L, Long.MAX_VALUE)}"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private var pendingTotalMs = 0L
    private var pendingTotalPlays = 0L
    private val pendingHours = LinkedHashMap<Int, Long>()
    private val pendingSongs = LinkedHashMap<String, GlobalSongStat>()
    private val pendingArtists = LinkedHashMap<String, GlobalArtistStat>()

    /** Installs the playback listener once from App startup. */
    fun attach(
        songRepository: SongRepository,
        artistRepository: ArtistRepository,
    ) {
        GlobalStatsEventHook.onPlaybackRecorded = { videoId, channelIds, listenedSeconds ->
            if (enabled && videoId.isNotBlank()) {
                val listenedMs = (listenedSeconds * 1000L).coerceAtMost(MAX_SINGLE_PLAY_MS)
                if (listenedMs >= MIN_PLAY_MS) {
                    scope.launch {
                        recordPlayInternal(videoId, channelIds, listenedMs, songRepository, artistRepository)
                    }
                }
            }
        }
    }

    /** Records an anonymous like/unlike delta for Global "Most Loved" rankings. */
    fun recordLike(
        videoId: String,
        title: String,
        artist: String,
        artistId: String?,
        thumbnail: String?,
        liked: Boolean,
    ) {
        if (!enabled || videoId.isBlank() || title.isBlank()) return
        val delta = if (liked) 1L else -1L
        val country = cleanCountry(regionCode)
        scope.launch {
            mutex.withLock {
                val prev = pendingSongs[videoId]
                pendingSongs[videoId] =
                    GlobalSongStat(
                        videoId = videoId,
                        title = title.take(200),
                        artist = artist.take(200),
                        thumbnail = thumbnail?.take(500) ?: prev?.thumbnail,
                        plays = prev?.plays ?: 0L,
                        totalMs = prev?.totalMs ?: 0L,
                        likes = ((prev?.likes ?: 0L) + delta).coerceIn(-1L, 1L),
                        country = country ?: prev?.country,
                    )
                if (!artistId.isNullOrBlank() && artistId.length <= 128) {
                    val prevA = pendingArtists[artistId]
                    val aName = artist.split(',').firstOrNull()?.trim().orEmpty().ifBlank { title }.take(200)
                    pendingArtists[artistId] =
                        GlobalArtistStat(
                            artistId = artistId,
                            name = prevA?.name ?: aName,
                            thumbnail = prevA?.thumbnail,
                            plays = prevA?.plays ?: 0L,
                            totalMs = prevA?.totalMs ?: 0L,
                            likes = ((prevA?.likes ?: 0L) + delta).coerceIn(-1L, 1L),
                            country = country ?: prevA?.country,
                        )
                }
            }
        }
    }

    private suspend fun recordPlayInternal(
        videoId: String,
        channelIds: List<String>,
        listenedMs: Long,
        songRepository: SongRepository,
        artistRepository: ArtistRepository,
    ) {
        val song = runCatching { songRepository.getSongById(videoId).firstOrNull() }.getOrNull()
        val title = song?.title?.take(200)?.takeIf { it.isNotBlank() } ?: return
        val artistLine = song.artistName?.joinToString(", ")?.take(200).orEmpty()
        val songThumb = song.thumbnails?.take(500)
        val country = cleanCountry(regionCode)
        val hour = now().hour.coerceIn(0, 23)

        val artistEntries =
            channelIds.distinct().take(3).mapNotNull { id ->
                val cleanId = id.trim()
                if (cleanId.isEmpty() || cleanId.length > 128) return@mapNotNull null
                val artist = runCatching { artistRepository.getArtistById(cleanId).firstOrNull() }.getOrNull()
                val name = artist?.name?.take(200)?.takeIf { it.isNotBlank() }
                    ?: song.artistName?.firstOrNull()?.take(200)?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                Triple(cleanId, name, artist?.thumbnails?.take(500))
            }

        var shouldFlush = false
        mutex.withLock {
            pendingTotalMs += listenedMs
            pendingTotalPlays += 1L
            pendingHours[hour] = (pendingHours[hour] ?: 0L) + 1L
            val prevSong = pendingSongs[videoId]
            pendingSongs[videoId] =
                GlobalSongStat(
                    videoId = videoId,
                    title = title,
                    artist = artistLine,
                    thumbnail = songThumb ?: prevSong?.thumbnail,
                    plays = (prevSong?.plays ?: 0L) + 1L,
                    totalMs = (prevSong?.totalMs ?: 0L) + listenedMs,
                    likes = prevSong?.likes ?: 0L,
                    country = country ?: prevSong?.country,
                )
            for ((artistId, name, thumb) in artistEntries) {
                val prevArtist = pendingArtists[artistId]
                pendingArtists[artistId] =
                    GlobalArtistStat(
                        artistId = artistId,
                        name = name,
                        thumbnail = thumb ?: prevArtist?.thumbnail,
                        plays = (prevArtist?.plays ?: 0L) + 1L,
                        totalMs = (prevArtist?.totalMs ?: 0L) + listenedMs,
                        likes = prevArtist?.likes ?: 0L,
                        country = country ?: prevArtist?.country,
                    )
            }
            shouldFlush = pendingSongs.size >= MAX_PENDING_SONGS
        }
        if (shouldFlush) flushNow()
    }

    /** Sends any buffered anonymous deltas to Firestore. Safe to call periodically or on background. */
    suspend fun flushNow() {
        val backend = store ?: return
        if (!enabled) return
        val delta =
            mutex.withLock {
                if (pendingTotalMs <= 0L && pendingTotalPlays <= 0L && pendingSongs.isEmpty() && pendingArtists.isEmpty()) {
                    return
                }
                val snap =
                    GlobalStatsDelta(
                        totalListeningMs = pendingTotalMs,
                        totalPlays = pendingTotalPlays,
                        hourCounts = HashMap(pendingHours),
                        monthKey = currentMonthKey(),
                        weekKey = currentWeekKey(),
                        country = cleanCountry(regionCode),
                        songs = pendingSongs.values.toList(),
                        artists = pendingArtists.values.toList(),
                    )
                pendingTotalMs = 0L
                pendingTotalPlays = 0L
                pendingHours.clear()
                pendingSongs.clear()
                pendingArtists.clear()
                snap
            }
        runCatching { backend.flush(delta) }
            .onFailure { Logger.w(TAG, "Flush failed: ${it.message}") }
    }

    /** Sends a lightweight anonymous heartbeat so Global Charts shows how many are listening now. */
    suspend fun sendPresenceHeartbeat() {
        val backend = store ?: return
        if (!enabled) return
        runCatching { backend.sendPresenceHeartbeat(sessionId, Clock.System.now().toEpochMilliseconds()) }
            .onFailure { Logger.w(TAG, "Presence heartbeat failed: ${it.message}") }
    }

    /** Fetches global totals + peak hours + live count + Top 100 songs + Top 50 artists. */
    suspend fun fetchTopStats(
        period: GlobalChartPeriod = GlobalChartPeriod.ALL_TIME,
        sort: GlobalChartSort = GlobalChartSort.TOTAL_TIME,
        countryFilter: String? = null,
        songLimit: Int = 100,
        artistLimit: Int = 50,
    ): Result<GlobalStatsSnapshot> {
        val backend = store ?: return Result.failure(IllegalStateException("Global charts are not available on this build."))
        val periodKey =
            when (period) {
                GlobalChartPeriod.ALL_TIME -> null
                GlobalChartPeriod.THIS_MONTH -> currentMonthKey()
                GlobalChartPeriod.RISING_WEEK -> currentWeekKey()
            }
        return runCatching {
            val snap =
                backend.fetchTopStats(
                    period = period,
                    periodKey = periodKey,
                    sort = sort,
                    countryFilter = cleanCountry(countryFilter),
                    songLimit = songLimit,
                    artistLimit = artistLimit,
                )
            if (period == GlobalChartPeriod.ALL_TIME && countryFilter.isNullOrBlank()) {
                GlobalRankCache.updateFrom(snap.topSongs)
            }
            snap
        }
    }

    /** Current month bucket key like `2026_12`. */
    fun currentMonthKey(): String {
        val d = now().date
        val m = d.monthNumber.toString().padStart(2, '0')
        return "${d.year}_$m"
    }

    /** Current approximate week bucket key like `2026_W52`. */
    fun currentWeekKey(): String {
        val d = now().date
        val week = ((d.dayOfYear - 1) / 7) + 1
        val w = week.toString().padStart(2, '0')
        return "${d.year}_W$w"
    }

    private fun cleanCountry(raw: String?): String? =
        raw?.trim()?.uppercase()?.takeIf { it.length == 2 && it.all { ch -> ch in 'A'..'Z' } }
}
