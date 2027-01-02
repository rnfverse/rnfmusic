package com.rnfverse.rnfmusic.auth

import com.rnfverse.domain.data.model.analytics.GlobalArtistStat
import com.rnfverse.domain.data.model.analytics.GlobalChartPeriod
import com.rnfverse.domain.data.model.analytics.GlobalChartSort
import com.rnfverse.domain.data.model.analytics.GlobalSongStat
import com.rnfverse.domain.data.model.analytics.GlobalStatsDelta
import com.rnfverse.domain.data.model.analytics.GlobalStatsSnapshot
import com.rnfverse.domain.data.model.analytics.GlobalTotals
import com.rnfverse.rnfmusic.BuildKonfig
import com.rnfverse.rnfmusic.analytics.GlobalStatsStore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Desktop Firestore REST backend matching [FirestoreGlobalStatsStore]. */
class DesktopGlobalStatsStore(
    private val account: DesktopAccount,
) : GlobalStatsStore {
    private val root = "projects/${BuildKonfig.firebaseProjectId}/databases/(default)/documents"
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun sendPresenceHeartbeat(sessionId: String, nowMs: Long) {
        if (!account.configured || account.userId == null) return
        val body =
            buildJsonObject {
                putJsonArray("writes") {
                    add(
                        buildJsonObject {
                            putJsonObject("update") {
                                put("name", "$root/global_presence/$sessionId")
                                putJsonObject("fields") {
                                    putJsonObject("activeAtMs") { put("integerValue", nowMs.toString()) }
                                }
                            }
                        },
                    )
                }
            }
        http("https://firestore.googleapis.com/v1/$root:commit", body.toString(), account.token())
    }

    override suspend fun flush(delta: GlobalStatsDelta) {
        if (!account.configured || account.userId == null) return
        val songBases =
            listOf(
                "$root/global_songs",
                "$root/global_periods/${delta.monthKey}/songs",
                "$root/global_periods/${delta.weekKey}/songs",
            )
        val artistBases =
            listOf(
                "$root/global_artists",
                "$root/global_periods/${delta.monthKey}/artists",
                "$root/global_periods/${delta.weekKey}/artists",
            )
        val writes =
            buildJsonObject {
                putJsonArray("writes") {
                    if (delta.totalListeningMs > 0L || delta.totalPlays > 0L || delta.hourCounts.isNotEmpty()) {
                        add(
                            buildJsonObject {
                                putJsonObject("transform") {
                                    put("document", "$root/global_stats/totals")
                                    putJsonArray("fieldTransforms") {
                                        add(inc("totalListeningMs", delta.totalListeningMs.coerceAtMost(7_200_000L)))
                                        add(inc("totalPlays", delta.totalPlays.coerceAtMost(200L)))
                                        delta.hourCounts.forEach { (h, c) ->
                                            if (h in 0..23 && c > 0L) add(inc("hours.h$h", c.coerceAtMost(200L)))
                                        }
                                    }
                                }
                            },
                        )
                    }
                    for (song in delta.songs.take(25)) {
                        val c = (song.country ?: delta.country)?.take(2)?.takeIf { it.length == 2 }
                        songBases.forEach { col ->
                            add(
                                buildJsonObject {
                                    putJsonObject("update") {
                                        put("name", "$col/${song.videoId}")
                                        putJsonObject("fields") {
                                            putJsonObject("title") { put("stringValue", song.title.take(200)) }
                                            putJsonObject("artist") { put("stringValue", song.artist.take(200)) }
                                            song.thumbnail?.take(500)?.takeIf { it.isNotBlank() }?.let {
                                                putJsonObject("thumbnail") { put("stringValue", it) }
                                            }
                                            c?.let { putJsonObject("country") { put("stringValue", it) } }
                                        }
                                    }
                                    putJsonObject("updateMask") {
                                        putJsonArray("fieldPaths") {
                                            add("title")
                                            add("artist")
                                            if (!song.thumbnail.isNullOrBlank()) add("thumbnail")
                                            if (c != null) add("country")
                                        }
                                    }
                                    putJsonArray("updateTransforms") {
                                        add(inc("plays", song.plays.coerceIn(0L, 50L)))
                                        add(inc("totalMs", song.totalMs.coerceIn(0L, 1_800_000L)))
                                        add(inc("likes", song.likes.coerceIn(-1L, 1L)))
                                    }
                                },
                            )
                        }
                    }
                    for (artist in delta.artists.take(25)) {
                        val c = (artist.country ?: delta.country)?.take(2)?.takeIf { it.length == 2 }
                        artistBases.forEach { col ->
                            add(
                                buildJsonObject {
                                    putJsonObject("update") {
                                        put("name", "$col/${artist.artistId}")
                                        putJsonObject("fields") {
                                            putJsonObject("name") { put("stringValue", artist.name.take(200)) }
                                            artist.thumbnail?.take(500)?.takeIf { it.isNotBlank() }?.let {
                                                putJsonObject("thumbnail") { put("stringValue", it) }
                                            }
                                            c?.let { putJsonObject("country") { put("stringValue", it) } }
                                        }
                                    }
                                    putJsonObject("updateMask") {
                                        putJsonArray("fieldPaths") {
                                            add("name")
                                            if (!artist.thumbnail.isNullOrBlank()) add("thumbnail")
                                            if (c != null) add("country")
                                        }
                                    }
                                    putJsonArray("updateTransforms") {
                                        add(inc("plays", artist.plays.coerceIn(0L, 50L)))
                                        add(inc("totalMs", artist.totalMs.coerceIn(0L, 1_800_000L)))
                                        add(inc("likes", artist.likes.coerceIn(-1L, 1L)))
                                    }
                                },
                            )
                        }
                    }
                }
            }
        http("https://firestore.googleapis.com/v1/$root:commit", writes.toString(), account.token())
    }

    override suspend fun fetchTopStats(
        period: GlobalChartPeriod,
        periodKey: String?,
        sort: GlobalChartSort,
        countryFilter: String?,
        songLimit: Int,
        artistLimit: Int,
    ): GlobalStatsSnapshot {
        val token = runCatching { account.token() }.getOrNull()
        val totalsRes = http("https://firestore.googleapis.com/v1/$root/global_stats/totals", null, token)
        val totalsFields = if (totalsRes.status == 200) totalsRes.body?.get("fields") as? JsonObject else null
        val hoursMap = ((totalsFields?.get("hours") as? JsonObject)?.get("mapValue") as? JsonObject)?.get("fields") as? JsonObject
        val playsByHour = List(24) { h -> hoursMap.intField("h$h") }

        val activeNow = fetchActiveListeners(token)
        val totals =
            GlobalTotals(
                totalListeningMs = totalsFields.intField("totalListeningMs"),
                totalPlays = totalsFields.intField("totalPlays"),
                activeListenersNow = activeNow,
                playsByHour = playsByHour,
            )

        val parent = if (periodKey == null) root else "$root/global_periods/$periodKey"
        val songsCol = if (periodKey == null) "global_songs" else "songs"
        val artistsCol = if (periodKey == null) "global_artists" else "artists"
        val fetchSongCap = if (countryFilter != null) (songLimit * 2).coerceAtMost(200) else songLimit
        val fetchArtistCap = if (countryFilter != null) (artistLimit * 2).coerceAtMost(100) else artistLimit

        val songsRaw = queryHttp("https://firestore.googleapis.com/v1/$parent:runQuery", queryJson(songsCol, sort.firestoreField, fetchSongCap), token)
        val allSongs =
            parseQueryRows(songsRaw) { id, f ->
                GlobalSongStat(
                    videoId = id,
                    title = f.strField("title"),
                    artist = f.strField("artist"),
                    thumbnail = f.strField("thumbnail").ifBlank { null },
                    plays = f.intField("plays"),
                    totalMs = f.intField("totalMs"),
                    likes = f.intField("likes"),
                    country = f.strField("country").ifBlank { null },
                )
            }
        val songs = if (countryFilter != null) allSongs.filter { it.country.equals(countryFilter, ignoreCase = true) }.take(songLimit) else allSongs.take(songLimit)

        val artistsRaw = queryHttp("https://firestore.googleapis.com/v1/$parent:runQuery", queryJson(artistsCol, sort.firestoreField, fetchArtistCap), token)
        val allArtists =
            parseQueryRows(artistsRaw) { id, f ->
                GlobalArtistStat(
                    artistId = id,
                    name = f.strField("name"),
                    thumbnail = f.strField("thumbnail").ifBlank { null },
                    plays = f.intField("plays"),
                    totalMs = f.intField("totalMs"),
                    likes = f.intField("likes"),
                    country = f.strField("country").ifBlank { null },
                )
            }
        val artists = if (countryFilter != null) allArtists.filter { it.country.equals(countryFilter, ignoreCase = true) }.take(artistLimit) else allArtists.take(artistLimit)

        return GlobalStatsSnapshot(totals, songs, artists, period, sort, countryFilter)
    }

    private suspend fun fetchActiveListeners(token: String?): Int =
        runCatching {
            val cutoff = System.currentTimeMillis() - 10 * 60_000L
            val body =
                buildJsonObject {
                    putJsonObject("structuredQuery") {
                        putJsonArray("from") { add(buildJsonObject { put("collectionId", "global_presence") }) }
                        putJsonObject("where") {
                            putJsonObject("fieldFilter") {
                                putJsonObject("field") { put("fieldPath", "activeAtMs") }
                                put("op", "GREATER_THAN_OR_EQUAL")
                                putJsonObject("value") { put("integerValue", cutoff.toString()) }
                            }
                        }
                        put("limit", 200)
                    }
                }.toString()
            val raw = queryHttp("https://firestore.googleapis.com/v1/$root:runQuery", body, token)
            val arr = runCatching { json.parseToJsonElement(raw.orEmpty()) as? JsonArray }.getOrNull() ?: return@runCatching 0
            arr.count { (it as? JsonObject)?.get("document") != null }
        }.getOrDefault(0)

    private suspend fun queryHttp(
        url: String,
        body: String,
        token: String?,
    ): String? =
        withContext(Dispatchers.IO) {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 20_000
                connection.readTimeout = 30_000
                connection.requestMethod = "POST"
                connection.doOutput = true
                if (!token.isNullOrBlank()) {
                    connection.setRequestProperty("Authorization", "Bearer $token")
                }
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toByteArray()) }
                if (connection.responseCode == 200) connection.inputStream.bufferedReader().use { it.readText() } else null
            } finally {
                connection.disconnect()
            }
        }

    private fun <T> parseQueryRows(
        raw: String?,
        mapper: (id: String, fields: JsonObject) -> T,
    ): List<T> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = runCatching { json.parseToJsonElement(raw) as? JsonArray }.getOrNull() ?: return emptyList()
        return array.mapNotNull { el ->
            val doc = (el as? JsonObject)?.get("document") as? JsonObject ?: return@mapNotNull null
            val id = doc["name"]?.jsonPrimitive?.contentOrNull?.substringAfterLast('/') ?: return@mapNotNull null
            val fields = doc["fields"] as? JsonObject ?: return@mapNotNull null
            mapper(id, fields)
        }
    }

    private fun queryJson(
        collection: String,
        orderField: String,
        limit: Int,
    ): String =
        buildJsonObject {
            putJsonObject("structuredQuery") {
                putJsonArray("from") { add(buildJsonObject { put("collectionId", collection) }) }
                putJsonArray("orderBy") {
                    add(
                        buildJsonObject {
                            putJsonObject("field") { put("fieldPath", orderField) }
                            put("direction", "DESCENDING")
                        },
                    )
                }
                put("limit", limit)
            }
        }.toString()

    private fun inc(
        path: String,
        delta: Long,
    ): JsonObject =
        buildJsonObject {
            put("fieldPath", path)
            putJsonObject("increment") { put("integerValue", delta.toString()) }
        }

    private fun JsonObject?.strField(key: String): String =
        (this?.get(key) as? JsonObject)?.get("stringValue")?.jsonPrimitive?.contentOrNull.orEmpty()

    private fun JsonObject?.intField(key: String): Long =
        (this?.get(key) as? JsonObject)?.get("integerValue")?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
}
