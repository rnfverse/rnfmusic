package com.rnfverse.domain.data.model.analytics

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Chart time window shown on Global Charts. */
enum class GlobalChartPeriod(
    val label: String,
) {
    ALL_TIME("All Time"),
    THIS_MONTH("This Month"),
    RISING_WEEK("Rising Week"),
}

/** Sort metric for Global Top 100 songs & artists. */
enum class GlobalChartSort(
    val label: String,
    val firestoreField: String,
) {
    TOTAL_TIME("Total Time", "totalMs"),
    PLAYS("Most Played", "plays"),
    MOST_LOVED("Most Loved", "likes"),
}

/** Aggregate listening totals across all users (no account or personal data). */
data class GlobalTotals(
    val totalListeningMs: Long = 0L,
    val totalPlays: Long = 0L,
    val activeListenersNow: Int = 0,
    /** 24 entries (0 = midnight .. 23 = 11 PM) of anonymous global play counts. */
    val playsByHour: List<Long> = List(24) { 0L },
)

/** One ranked song entry in the global Top 100 chart. */
data class GlobalSongStat(
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnail: String? = null,
    val plays: Long = 0L,
    val totalMs: Long = 0L,
    val likes: Long = 0L,
    val country: String? = null,
)

/** One ranked artist entry in the global Top Artists chart. */
data class GlobalArtistStat(
    val artistId: String,
    val name: String,
    val thumbnail: String? = null,
    val plays: Long = 0L,
    val totalMs: Long = 0L,
    val likes: Long = 0L,
    val country: String? = null,
)

/** Complete snapshot shown on the in-app Global Charts screen. */
data class GlobalStatsSnapshot(
    val totals: GlobalTotals = GlobalTotals(),
    val topSongs: List<GlobalSongStat> = emptyList(),
    val topArtists: List<GlobalArtistStat> = emptyList(),
    val period: GlobalChartPeriod = GlobalChartPeriod.ALL_TIME,
    val sort: GlobalChartSort = GlobalChartSort.TOTAL_TIME,
    val countryFilter: String? = null,
)

/** Pending anonymous delta batch flushed periodically to Firestore. */
data class GlobalStatsDelta(
    val totalListeningMs: Long,
    val totalPlays: Long,
    val hourCounts: Map<Int, Long>,
    val monthKey: String,
    val weekKey: String,
    val country: String?,
    val songs: List<GlobalSongStat>,
    val artists: List<GlobalArtistStat>,
)

/**
 * In-memory cache of the latest Global Top 100 song ranks (`videoId -> 1..100`)
 * so Now Playing can display a `#4 on RnfMusic Global` pill with zero extra reads.
 */
object GlobalRankCache {
    private val _songRanks = MutableStateFlow<Map<String, Int>>(emptyMap())
    val songRanks: StateFlow<Map<String, Int>> = _songRanks.asStateFlow()

    fun updateFrom(topSongs: List<GlobalSongStat>) {
        _songRanks.value =
            topSongs
                .take(100)
                .mapIndexed { index, song -> song.videoId to (index + 1) }
                .toMap()
    }
}

/**
 * Lightweight hook fired whenever a local playback event is recorded in `AnalyticsRepositoryImpl`.
 * Keeps `core/data` decoupled from Firebase / `composeApp`.
 */
object GlobalStatsEventHook {
    var onPlaybackRecorded: ((videoId: String, channelIds: List<String>, listenedSeconds: Long) -> Unit)? = null
}
