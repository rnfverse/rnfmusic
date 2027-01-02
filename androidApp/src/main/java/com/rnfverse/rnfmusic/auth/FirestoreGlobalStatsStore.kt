package com.rnfverse.rnfmusic.auth

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.rnfverse.domain.data.model.analytics.GlobalArtistStat
import com.rnfverse.domain.data.model.analytics.GlobalChartPeriod
import com.rnfverse.domain.data.model.analytics.GlobalChartSort
import com.rnfverse.domain.data.model.analytics.GlobalSongStat
import com.rnfverse.domain.data.model.analytics.GlobalStatsDelta
import com.rnfverse.domain.data.model.analytics.GlobalStatsSnapshot
import com.rnfverse.domain.data.model.analytics.GlobalTotals
import com.rnfverse.rnfmusic.analytics.GlobalStatsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Android Firestore REST backend for all 10 Global Stats & Top 100 Charts features.
 * Uses atomic `fieldTransforms` increments so concurrent users never overwrite each other's counts.
 * Zero composite indexes required in Firebase Console!
 */
class FirestoreGlobalStatsStore(
    private val context: Context,
) : GlobalStatsStore {
    private fun configured() = FirebaseApp.getApps(context).isNotEmpty()

    private fun root(): String {
        check(configured()) { "Cloud stats are not configured in this build." }
        return "projects/${FirebaseApp.getInstance().options.projectId}/databases/(default)/documents"
    }

    private suspend fun <T> Task<T>.done(): T =
        withTimeout(30_000) {
            suspendCancellableCoroutine { cont ->
                addOnCompleteListener { task ->
                    if (task.isSuccessful) cont.resume(task.result)
                    else cont.resumeWithException(task.exception ?: Exception("Request failed"))
                }
            }
        }

    private suspend fun token(): String {
        val user = checkNotNull(FirebaseAuth.getInstance().currentUser) { "Sign in to view global charts." }
        return checkNotNull(user.getIdToken(false).done().token) { "Sign in again." }
    }

    private suspend fun tokenOrNull(): String? {
        val user = FirebaseAuth.getInstance().currentUser ?: return null
        return runCatching { user.getIdToken(false).done().token }.getOrNull()
    }

    private suspend fun request(
        url: String,
        body: String? = null,
        requireAuth: Boolean = true,
    ): String? {
        val bearer = if (requireAuth) token() else tokenOrNull()
        return withContext(Dispatchers.IO) {
            val connection = URL("https://firestore.googleapis.com/v1/$url").openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 20_000
                connection.readTimeout = 30_000
                if (!bearer.isNullOrBlank()) {
                    connection.setRequestProperty("Authorization", "Bearer $bearer")
                }
                if (body != null) {
                    connection.requestMethod = "POST"
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.outputStream.use { it.write(body.toByteArray()) }
                }
                when (val status = connection.responseCode) {
                    200 -> connection.inputStream.bufferedReader().use { it.readText() }
                    404 -> null
                    403 -> error("Permission denied. Publish the updated firestore.rules in Firebase Console.")
                    else -> error("Server returned HTTP $status.")
                }
            } finally {
                connection.disconnect()
            }
        }
    }

    override suspend fun sendPresenceHeartbeat(sessionId: String, nowMs: Long) {
        if (!configured() || FirebaseAuth.getInstance().currentUser == null) return
        val base = root()
        val write =
            JSONObject().put(
                "update",
                JSONObject()
                    .put("name", "$base/global_presence/$sessionId")
                    .put("fields", JSONObject().put("activeAtMs", intField(nowMs))),
            )
        request("$base:commit", JSONObject().put("writes", JSONArray().put(write)).toString())
    }

    override suspend fun flush(delta: GlobalStatsDelta) {
        if (!configured() || FirebaseAuth.getInstance().currentUser == null) return
        val writes = JSONArray()
        val base = root()

        if (delta.totalListeningMs > 0L || delta.totalPlays > 0L || delta.hourCounts.isNotEmpty()) {
            val transforms =
                JSONArray()
                    .put(incrementField("totalListeningMs", delta.totalListeningMs.coerceAtMost(7_200_000L)))
                    .put(incrementField("totalPlays", delta.totalPlays.coerceAtMost(200L)))
            delta.hourCounts.forEach { (hour, count) ->
                if (hour in 0..23 && count > 0L) {
                    transforms.put(incrementField("hours.h$hour", count.coerceAtMost(200L)))
                }
            }
            writes.put(transformWrite("$base/global_stats/totals", transforms))
        }

        // Write to All-Time, This Month, and Rising Week buckets in one atomic commit.
        val songBases =
            listOf(
                "$base/global_songs",
                "$base/global_periods/${delta.monthKey}/songs",
                "$base/global_periods/${delta.weekKey}/songs",
            )
        for (song in delta.songs.take(25)) {
            val fields =
                JSONObject()
                    .put("title", stringField(song.title.take(200)))
                    .put("artist", stringField(song.artist.take(200)))
            song.thumbnail?.take(500)?.takeIf { it.isNotBlank() }?.let { fields.put("thumbnail", stringField(it)) }
            (song.country ?: delta.country)?.take(2)?.takeIf { it.length == 2 }?.let { fields.put("country", stringField(it)) }
            val transforms =
                JSONArray()
                    .put(incrementField("plays", song.plays.coerceIn(0L, 50L)))
                    .put(incrementField("totalMs", song.totalMs.coerceIn(0L, 1_800_000L)))
                    .put(incrementField("likes", song.likes.coerceIn(-1L, 1L)))
            songBases.forEach { col ->
                writes.put(upsertWithIncrement("$col/${song.videoId}", JSONObject(fields.toString()), transforms))
            }
        }

        val artistBases =
            listOf(
                "$base/global_artists",
                "$base/global_periods/${delta.monthKey}/artists",
                "$base/global_periods/${delta.weekKey}/artists",
            )
        for (artist in delta.artists.take(25)) {
            val fields = JSONObject().put("name", stringField(artist.name.take(200)))
            artist.thumbnail?.take(500)?.takeIf { it.isNotBlank() }?.let { fields.put("thumbnail", stringField(it)) }
            (artist.country ?: delta.country)?.take(2)?.takeIf { it.length == 2 }?.let { fields.put("country", stringField(it)) }
            val transforms =
                JSONArray()
                    .put(incrementField("plays", artist.plays.coerceIn(0L, 50L)))
                    .put(incrementField("totalMs", artist.totalMs.coerceIn(0L, 1_800_000L)))
                    .put(incrementField("likes", artist.likes.coerceIn(-1L, 1L)))
            artistBases.forEach { col ->
                writes.put(upsertWithIncrement("$col/${artist.artistId}", JSONObject(fields.toString()), transforms))
            }
        }

        if (writes.length() > 0) {
            request("$base:commit", JSONObject().put("writes", writes).toString())
        }
    }

    override suspend fun fetchTopStats(
        period: GlobalChartPeriod,
        periodKey: String?,
        sort: GlobalChartSort,
        countryFilter: String?,
        songLimit: Int,
        artistLimit: Int,
    ): GlobalStatsSnapshot {
        val base = root()
        val totalsJson = request("$base/global_stats/totals", requireAuth = false)?.let(::JSONObject)?.optJSONObject("fields")
        val hoursMap = totalsJson?.optJSONObject("hours")?.optJSONObject("mapValue")?.optJSONObject("fields")
        val playsByHour = List(24) { h -> hoursMap.intValue("h$h") }

        val activeNow = fetchActiveListeners(base)
        val totals =
            GlobalTotals(
                totalListeningMs = totalsJson.intValue("totalListeningMs"),
                totalPlays = totalsJson.intValue("totalPlays"),
                activeListenersNow = activeNow,
                playsByHour = playsByHour,
            )

        val songsParent = if (periodKey == null) base else "$base/global_periods/$periodKey"
        val songsCollection = if (periodKey == null) "global_songs" else "songs"
        val artistsCollection = if (periodKey == null) "global_artists" else "artists"
        val fetchSongCap = if (countryFilter != null) (songLimit * 2).coerceAtMost(200) else songLimit
        val fetchArtistCap = if (countryFilter != null) (artistLimit * 2).coerceAtMost(100) else artistLimit

        val songsArray =
            request("$songsParent:runQuery", structuredQuery(songsCollection, sort.firestoreField, fetchSongCap), requireAuth = false)
                ?.let(::JSONArray)
                ?: JSONArray()
        val allSongs =
            buildList {
                for (i in 0 until songsArray.length()) {
                    val doc = songsArray.optJSONObject(i)?.optJSONObject("document") ?: continue
                    val id = doc.optString("name").substringAfterLast('/')
                    val f = doc.optJSONObject("fields") ?: continue
                    add(
                        GlobalSongStat(
                            videoId = id,
                            title = f.strValue("title"),
                            artist = f.strValue("artist"),
                            thumbnail = f.strValue("thumbnail").ifBlank { null },
                            plays = f.intValue("plays"),
                            totalMs = f.intValue("totalMs"),
                            likes = f.intValue("likes"),
                            country = f.strValue("country").ifBlank { null },
                        ),
                    )
                }
            }
        val topSongs =
            if (countryFilter != null) {
                allSongs.filter { it.country.equals(countryFilter, ignoreCase = true) }.take(songLimit)
            } else {
                allSongs.take(songLimit)
            }

        val artistsArray =
            request("$songsParent:runQuery", structuredQuery(artistsCollection, sort.firestoreField, fetchArtistCap), requireAuth = false)
                ?.let(::JSONArray)
                ?: JSONArray()
        val allArtists =
            buildList {
                for (i in 0 until artistsArray.length()) {
                    val doc = artistsArray.optJSONObject(i)?.optJSONObject("document") ?: continue
                    val id = doc.optString("name").substringAfterLast('/')
                    val f = doc.optJSONObject("fields") ?: continue
                    add(
                        GlobalArtistStat(
                            artistId = id,
                            name = f.strValue("name"),
                            thumbnail = f.strValue("thumbnail").ifBlank { null },
                            plays = f.intValue("plays"),
                            totalMs = f.intValue("totalMs"),
                            likes = f.intValue("likes"),
                            country = f.strValue("country").ifBlank { null },
                        ),
                    )
                }
            }
        val topArtists =
            if (countryFilter != null) {
                allArtists.filter { it.country.equals(countryFilter, ignoreCase = true) }.take(artistLimit)
            } else {
                allArtists.take(artistLimit)
            }

        return GlobalStatsSnapshot(
            totals = totals,
            topSongs = topSongs,
            topArtists = topArtists,
            period = period,
            sort = sort,
            countryFilter = countryFilter,
        )
    }

    private suspend fun fetchActiveListeners(base: String): Int =
        runCatching {
            val cutoff = System.currentTimeMillis() - 10 * 60_000L
            val body =
                JSONObject().put(
                    "structuredQuery",
                    JSONObject()
                        .put("from", JSONArray().put(JSONObject().put("collectionId", "global_presence")))
                        .put(
                            "where",
                            JSONObject().put(
                                "fieldFilter",
                                JSONObject()
                                    .put("field", JSONObject().put("fieldPath", "activeAtMs"))
                                    .put("op", "GREATER_THAN_OR_EQUAL")
                                    .put("value", intField(cutoff)),
                            ),
                        ).put("limit", 200),
                ).toString()
            val arr = request("$base:runQuery", body, requireAuth = false)?.let(::JSONArray) ?: return@runCatching 0
            var count = 0
            for (i in 0 until arr.length()) {
                if (arr.optJSONObject(i)?.optJSONObject("document") != null) count++
            }
            count
        }.getOrDefault(0)

    private fun structuredQuery(
        collection: String,
        orderField: String,
        limit: Int,
    ): String =
        JSONObject()
            .put(
                "structuredQuery",
                JSONObject()
                    .put("from", JSONArray().put(JSONObject().put("collectionId", collection)))
                    .put(
                        "orderBy",
                        JSONArray().put(
                            JSONObject()
                                .put("field", JSONObject().put("fieldPath", orderField))
                                .put("direction", "DESCENDING"),
                        ),
                    ).put("limit", limit),
            ).toString()

    private fun transformWrite(
        docName: String,
        transforms: JSONArray,
    ): JSONObject =
        JSONObject().put(
            "transform",
            JSONObject()
                .put("document", docName)
                .put("fieldTransforms", transforms),
        )

    private fun upsertWithIncrement(
        docName: String,
        fields: JSONObject,
        transforms: JSONArray,
    ): JSONObject {
        val fieldPaths = JSONArray()
        fields.keys().forEach { fieldPaths.put(it) }
        return JSONObject()
            .put("update", JSONObject().put("name", docName).put("fields", fields))
            .put("updateMask", JSONObject().put("fieldPaths", fieldPaths))
            .put("updateTransforms", transforms)
    }

    private fun incrementField(
        path: String,
        delta: Long,
    ): JSONObject =
        JSONObject()
            .put("fieldPath", path)
            .put("increment", intField(delta))

    private fun stringField(value: String): JSONObject = JSONObject().put("stringValue", value)

    private fun intField(value: Long): JSONObject = JSONObject().put("integerValue", value.toString())

    private fun JSONObject?.strValue(key: String): String = this?.optJSONObject(key)?.optString("stringValue").orEmpty()

    private fun JSONObject?.intValue(key: String): Long =
        this?.optJSONObject(key)?.optString("integerValue")?.toLongOrNull() ?: 0L
}
