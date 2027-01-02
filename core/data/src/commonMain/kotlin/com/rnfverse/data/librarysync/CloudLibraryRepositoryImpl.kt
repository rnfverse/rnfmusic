package com.rnfverse.data.librarysync

import com.rnfverse.data.db.SyncDao
import com.rnfverse.data.db.datasource.AnalyticsDatasource
import com.rnfverse.domain.data.entities.BlockedArtistEntity
import com.rnfverse.domain.data.entities.BlockedSongEntity
import com.rnfverse.domain.data.entities.EqualizerPresetEntity
import com.rnfverse.domain.data.entities.LocalPlaylistEntity
import com.rnfverse.domain.data.entities.NotificationEntity
import com.rnfverse.domain.data.entities.RecognizedSongEntity
import com.rnfverse.domain.data.entities.SearchHistory
import com.rnfverse.domain.data.entities.sync.SyncChangeEntity
import com.rnfverse.domain.extension.now
import com.rnfverse.domain.repository.CloudLibraryRepository
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

@Serializable
internal data class BlockedSongWire(
    val videoId: String,
    val title: String,
    val artists: String,
    val thumbnail: String? = null,
    val blockedAt: Long = 0L,
)

@Serializable
internal data class BlockedArtistWire(
    val key: String,
    val channelId: String? = null,
    val name: String,
    val thumbnail: String? = null,
    val blockedAt: Long = 0L,
)

@Serializable
internal data class RecognizedSongWire(
    val title: String,
    val artist: String,
    val coverArt: String? = null,
    val recognizedAt: Long = 0L,
)

@Serializable
internal data class EqPresetWire(
    val name: String,
    val bandsDb: String,
    val preampDb: Float = 0f,
    val savedAt: Long = 0L,
)

@Serializable
internal data class NotificationWire(
    val channelId: String,
    val thumbnail: String? = null,
    val name: String,
    val single: List<Map<String, String>> = emptyList(),
    val album: List<Map<String, String>> = emptyList(),
    val timeIso: String,
    val type: String = NotificationEntity.TYPE_ARTIST,
    val link: String? = null,
    val description: String? = null,
)

@Serializable
internal data class CloudBackup(
    val changes: List<ChangeWire>,
    val refs: SyncRefs,
    val settings: SettingsWire? = null,
    val events: List<EventWire> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val blockedSongs: List<BlockedSongWire> = emptyList(),
    val blockedArtists: List<BlockedArtistWire> = emptyList(),
    val recognizedSongs: List<RecognizedSongWire> = emptyList(),
    val eqPresets: List<EqPresetWire> = emptyList(),
    val notifications: List<NotificationWire> = emptyList(),
)

@Serializable
internal data class MonthStats(
    val minutes: Long,
    val plays: Int,
    val topSongs: List<String>,
    val topArtists: List<String>,
)

internal class CloudLibraryRepositoryImpl(
    private val dao: SyncDao,
    private val prefs: SyncPrefs,
    private val applier: SyncApplier,
    private val settings: SyncedSettings,
    private val analytics: AnalyticsDatasource,
) : CloudLibraryRepository {
    private val snapshot = SyncSnapshot(dao)
    private val statsSerializer = MapSerializer(String.serializer(), MonthStats.serializer())

    private fun decode(text: String) = syncJson.decodeFromString(CloudBackup.serializer(), text)

    private fun encode(backup: CloudBackup) = syncJson.encodeToString(CloudBackup.serializer(), backup)

    override suspend fun exportLibrary(): String {
        val deviceId = prefs.deviceId()
        val changes = resolve(snapshot.build(deviceId, includeHistory = true))
        val events = events(changes, deviceId)
        val searchHistory = dao.allSearchHistory().map { it.query }
        val blockedSongs = dao.allBlockedSongs().map { BlockedSongWire(it.videoId, it.title, it.artists, it.thumbnail, it.blockedAt) }
        val blockedArtists = dao.allBlockedArtists().map { BlockedArtistWire(it.key, it.channelId, it.name, it.thumbnail, it.blockedAt) }
        val recognizedSongs = dao.allRecognizedSongs().map { RecognizedSongWire(it.title, it.artist, it.coverArt, it.recognizedAt) }
        val eqPresets = dao.allEqPresets().map { EqPresetWire(it.name, it.bandsDb, it.preampDb, it.savedAt) }
        val notifications =
            dao.allNotifications().map {
                NotificationWire(
                    channelId = it.channelId,
                    thumbnail = it.thumbnail,
                    name = it.name,
                    single = it.single,
                    album = it.album,
                    timeIso = it.time.toString(),
                    type = it.type,
                    link = it.link,
                    description = it.description,
                )
            }
        return encode(
            CloudBackup(
                changes = changes,
                refs = refs(changes, events.map { it.videoId }),
                settings = settings.snapshot(),
                events = events,
                searchHistory = searchHistory,
                blockedSongs = blockedSongs,
                blockedArtists = blockedArtists,
                recognizedSongs = recognizedSongs,
                eqPresets = eqPresets,
                notifications = notifications,
            ),
        )
    }

    private suspend fun events(
        changes: List<ChangeWire>,
        ownId: String,
    ): List<EventWire> =
        changes
            .filter { it.entity == SyncKind.HISTORY }
            .map { it.key }
            .chunked(400)
            .flatMap { dao.eventsBySyncId(it) }
            .mapNotNull { row ->
                val syncId = row.syncId ?: return@mapNotNull null
                EventWire(
                    syncId = syncId,
                    timestamp = row.timestamp.toStoredMillis(),
                    videoId = row.videoId,
                    albumBrowseId = row.albumBrowseId,
                    durationSecond = row.durationSecond,
                    listenedSecond = row.listenedSecond,
                    artists = dao.eventArtists(row.eventId),
                    device = row.deviceId ?: ownId,
                )
            }

    override fun summary(backup: String): String {
        val data = decode(backup)

        fun count(kind: String) = data.changes.count { it.entity == kind }
        return "${count(SyncKind.SONG_LIKE)} liked songs, ${count(SyncKind.ARTIST_FOLLOW)} artists, " +
            "${count(SyncKind.LOCAL_PLAYLIST)} playlists, ${data.events.size} plays"
    }

    override suspend fun mergeLibrary(
        backup: String,
        restoreSettings: Boolean,
    ) {
        val data = decode(backup)
        apply(data)
        if (restoreSettings) data.settings?.let { settings.restore(it.values) }
    }

    override fun keepSettings(
        newBackup: String,
        oldBackup: String,
    ): String = encode(decode(newBackup).let { it.copy(settings = decode(oldBackup).settings ?: it.settings) })

    override suspend fun exportPlaylist(playlistId: Long): String {
        val playlist = checkNotNull(dao.localPlaylist(playlistId)) { "Playlist not found" }
        val changes = resolve(snapshot.playlistChanges(playlist, prefs.deviceId(), nowMillis()))
        // The link to the sharer's own YouTube playlist stays behind.
        val clean = changes.map { it.copy(meta = it.meta?.copy(youtubePlaylistId = null), setVideoId = null) }
        val stripped =
            clean.map {
                if (it.entity == SyncKind.LOCAL_PLAYLIST) {
                    it.copy(value = syncJson.encodeToString(PlaylistMeta.serializer(), PlaylistMeta(playlist.title, playlist.thumbnail?.takeIf { url -> url.startsWith("http") })))
                } else {
                    it
                }
            }
        return encode(CloudBackup(stripped, refs(stripped)))
    }

    override suspend fun importPlaylist(shared: String): String {
        val data = decode(shared)
        val head = data.changes.first { it.entity == SyncKind.LOCAL_PLAYLIST }
        // A fresh identity, so the copy never overwrites a playlist that is already here.
        val id = newSyncId()
        val changes =
            data.changes.filter { it.entity.startsWith(SyncKind.LOCAL_PLAYLIST) }.map {
                it.copy(id = newSyncId(), key = it.key.replace(head.key, id), at = nowMillis())
            }
        apply(CloudBackup(changes, data.refs))
        return checkNotNull(dao.localPlaylistBySyncId(id)) { "The playlist could not be added" }.title
    }

    private suspend fun apply(data: CloudBackup) {
        val deviceId = prefs.deviceId()
        val sendWhole = mutableSetOf<Long>()
        val never: suspend (LocalPlaylistEntity) -> Boolean = { false }
        val events = data.events.associateBy { it.syncId }
        withContext(SyncApplying) {
            applier.applyRefs(data.refs)
            applier.ordered(data.changes).forEach { applier.applyOne(it, events, deviceId, sendWhole, never) }
            if (data.searchHistory.isNotEmpty()) {
                dao.insertSearchHistory(data.searchHistory.map { SearchHistory(it) })
            }
            if (data.blockedSongs.isNotEmpty()) {
                dao.insertBlockedSongs(data.blockedSongs.map { BlockedSongEntity(it.videoId, it.title, it.artists, it.thumbnail, it.blockedAt) })
            }
            if (data.blockedArtists.isNotEmpty()) {
                dao.insertBlockedArtists(data.blockedArtists.map { BlockedArtistEntity(it.key, it.channelId, it.name, it.thumbnail, it.blockedAt) })
            }
            if (data.recognizedSongs.isNotEmpty()) {
                dao.insertRecognizedSongs(data.recognizedSongs.map { RecognizedSongEntity(it.title, it.artist, it.coverArt, it.recognizedAt) })
            }
            if (data.eqPresets.isNotEmpty()) {
                dao.insertEqPresets(data.eqPresets.map { EqualizerPresetEntity(it.name, it.bandsDb, it.preampDb, it.savedAt) })
            }
            if (data.notifications.isNotEmpty()) {
                val existingKeys =
                    dao.allNotifications()
                        .map { "${it.type}|${it.link ?: it.channelId}|${it.name}|${it.time}" }
                        .toHashSet()
                val incoming =
                    data.notifications.mapNotNull { n ->
                        val parsedTime = runCatching { kotlinx.datetime.LocalDateTime.parse(n.timeIso) }.getOrNull() ?: return@mapNotNull null
                        val dedup = "${n.type}|${n.link ?: n.channelId}|${n.name}|$parsedTime"
                        if (!existingKeys.add(dedup)) return@mapNotNull null
                        NotificationEntity(
                            channelId = n.channelId,
                            thumbnail = n.thumbnail,
                            name = n.name,
                            single = n.single,
                            album = n.album,
                            time = parsedTime,
                            type = n.type,
                            link = n.link,
                            description = n.description,
                        )
                    }
                if (incoming.isNotEmpty()) dao.insertNotifications(incoming)
            }
        }
    }

    /** Fills in playlist names and song order, which a change only points at. */
    private suspend fun resolve(changes: List<SyncChangeEntity>): List<ChangeWire> =
        changes.map { it.toWire() }.mapNotNull { change ->
            if (!change.entity.startsWith(SyncKind.LOCAL_PLAYLIST)) return@mapNotNull change
            val playlist = dao.localPlaylistBySyncId(change.key.substringBefore('|')) ?: return@mapNotNull null
            val order = dao.playlistOrder(playlist.id).distinct()
            val meta = PlaylistMeta(playlist.title, playlist.thumbnail, playlist.youtubePlaylistId)
            when (change.entity) {
                SyncKind.LOCAL_PLAYLIST -> change.copy(value = syncJson.encodeToString(PlaylistMeta.serializer(), meta))
                SyncKind.LOCAL_PLAYLIST_ORDER ->
                    change.copy(value = syncJson.encodeToString(ListSerializer(String.serializer()), order), meta = meta)
                else -> change.copy(meta = meta)
            }
        }

    private suspend fun refs(
        changes: List<ChangeWire>,
        played: List<String> = emptyList(),
    ): SyncRefs {
        fun keys(kind: String) = changes.filter { it.entity == kind }.map { it.key }
        val songs = keys(SyncKind.SONG_LIKE) + keys(SyncKind.LOCAL_PLAYLIST_TRACK).map { it.substringAfter('|') } + played
        return SyncRefs(
            songs = songs.distinct().chunked(400).flatMap { dao.songs(it) }.map { it.toRef() },
            albums = keys(SyncKind.ALBUM_LIKE).chunked(400).flatMap { dao.albums(it) }.map { it.toRef() },
            artists = keys(SyncKind.ARTIST_FOLLOW).chunked(400).flatMap { dao.artists(it) }.map { it.toRef() },
            playlists = keys(SyncKind.PLAYLIST_LIKE).chunked(400).flatMap { dao.playlists(it) }.map { it.toRef() },
            podcasts = keys(SyncKind.PODCAST_FAVORITE).chunked(400).flatMap { dao.podcasts(it) }.map { it.toRef() },
        )
    }

    override suspend fun monthlyStats(previous: String?): String {
        val all = previous?.let { syncJson.decodeFromString(statsSerializer, it) }.orEmpty().toMutableMap()
        val year = now().year
        for (month in 1..12) {
            val start = LocalDate(year, month, 1).atTime(0, 0)
            val lastDay = (28..31).last { day -> runCatching { LocalDate(year, month, day) }.isSuccess }
            val end = LocalDate(year, month, lastDay).atTime(23, 59, 59)
            val samples = analytics.getPlaybackSamplesInRange(start, end)
            if (samples.isEmpty()) continue
            val key = "$year-${month.toString().padStart(2, '0')}"
            val minutes = samples.sumOf { it.listenedSecond } / 60
            // The fuller record wins: after a reinstall this phone knows less than the saved copy.
            if ((all[key]?.minutes ?: -1L) > minutes) continue
            val top = analytics.queryTopPlayedSongsInRange(start, end).take(10)
            val titles = dao.songs(top.map { it.videoId }).associate { it.videoId to it.title }
            val artists = analytics.queryTopArtistsInRange(start, end).take(10)
            val names = dao.artists(artists.map { it.channelId }).associate { it.channelId to it.name }
            all[key] =
                MonthStats(
                    minutes = minutes,
                    plays = samples.size,
                    topSongs = top.mapNotNull { titles[it.videoId] },
                    topArtists = artists.mapNotNull { names[it.channelId] },
                )
        }
        return syncJson.encodeToString(statsSerializer, all)
    }

    override fun describeStats(stats: String): List<String> =
        syncJson.decodeFromString(statsSerializer, stats).entries.sortedByDescending { it.key }.map { (month, s) ->
            "$month: ${s.minutes} min, ${s.plays} plays\nSongs: ${s.topSongs.take(5).joinToString()}\nArtists: ${s.topArtists.take(5).joinToString()}"
        }
}
