package org.rnfmusic.lyrics

import com.rnfverse.domain.extension.decodeHtmlEntities
import com.rnfverse.domain.utils.trackMatchScore
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.parameters
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import org.rnfmusic.lyrics.domain.Lyrics
import org.rnfmusic.lyrics.parser.TimedPiece
import org.rnfmusic.lyrics.parser.parseNetEaseLines
import org.rnfmusic.lyrics.parser.parseRichSyncLyrics
import org.rnfmusic.lyrics.parser.parseTtmlLyrics
import org.rnfmusic.lyrics.parser.parseUnsyncedLyrics
import org.rnfmusic.lyrics.parser.toLyrics
import org.rnfmusic.lyrics.parser.toRichSyncWords
import kotlin.coroutines.cancellation.CancellationException
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.abs

/**
 * Additional open, keyless third-party lyrics providers.
 *
 * All providers return [FoundLyrics] in the app's unified [Lyrics] format (`RICH_SYNCED`,
 * `LINE_SYNCED`, or `UNSYNCED`) and reuse [RnfMusicLyrics.client] so proxy/cache settings apply.
 */
internal class ExtendedLyricsProviders(
    private val service: RnfMusicLyrics,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

    // -------------------------------------------------------------------------
    // LyricsPlus v2 (shared backend for Apple Music, LyricsPlus, Musixmatch)
    // -------------------------------------------------------------------------

    suspend fun lyricsPlus(
        search: LyricsSearch,
        sourceParam: String,
        label: String,
    ): List<FoundLyrics> {
        var lastError: Exception? = null
        for (mirror in LYRICS_PLUS_MIRRORS) {
            try {
                val response =
                    service.client.get("$mirror/v2/lyrics/get") {
                        header(HttpHeaders.Accept, "application/json")
                        header(HttpHeaders.UserAgent, BROWSER_UA)
                        parameter("title", search.title)
                        parameter("artist", search.artist)
                        search.durationSeconds?.takeIf { it > 0 }?.let { parameter("duration", it) }
                        parameter("source", sourceParam)
                    }
                val text = response.textOrNull() ?: continue
                val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: continue
                val lyrics = parseLyricsPlusObject(root) ?: continue
                val meta = root["metadata"]?.jsonObject
                val title = meta?.str("title")?.ifBlank { null } ?: search.title
                val artist = meta?.str("artist")?.ifBlank { null } ?: search.artist
                val durationSec =
                    meta?.int("duration")?.let { if (it > 1000) it / 1000 else it }
                        ?: root.int("duration")?.let { if (it > 1000) it / 1000 else it }
                        ?: search.durationSeconds
                if (search.exact && !matchesSong(search, title, artist.splitArtists(), durationSec?.toDouble())) {
                    continue
                }
                return listOf(
                    FoundLyrics(
                        title = title,
                        artist = artist,
                        durationSeconds = durationSec,
                        lyrics = lyrics.copy(id = "$label:${meta?.str("source").orEmpty()}"),
                    ),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                lastError = error
            }
        }
        lastError?.let { throw it }
        return emptyList()
    }

    private fun parseLyricsPlusObject(root: JsonObject): Lyrics? {
        val rawLines =
            root["lyrics"]?.asArrayOrNull()
                ?: root["lines"]?.asArrayOrNull()
                ?: return null
        val typeHint = root.str("type").orEmpty().lowercase()
        var hasWordTiming = false
        val out = ArrayList<Lyrics.LyricsX.Line>()
        for (item in rawLines) {
            val obj = item as? JsonObject ?: continue
            val startMs = obj.long("time") ?: obj.long("startTime") ?: obj.long("startTimeMs") ?: 0L
            val endMs =
                obj.long("endTime")
                    ?: obj.long("endTimeMs")
                    ?: obj.long("duration")?.let { startMs + it }
                    ?: 0L
            val syllableArray = obj["syllabus"]?.asArrayOrNull() ?: obj["syllables"]?.asArrayOrNull()
            if (!syllableArray.isNullOrEmpty()) {
                val pieces =
                    syllableArray.mapNotNull { syl ->
                        val s = syl as? JsonObject ?: return@mapNotNull null
                        val sText = s.str("text") ?: return@mapNotNull null
                        val sTime = s.long("time") ?: s.long("startTime") ?: startMs
                        TimedPiece(sTime, sText)
                    }
                if (pieces.isNotEmpty()) {
                    val words = pieces.toRichSyncWords()
                    if (words.isNotBlank()) {
                        hasWordTiming = true
                        out.add(
                            Lyrics.LyricsX.Line(
                                startTimeMs = startMs.toString(),
                                endTimeMs = endMs.toString(),
                                syllables = emptyList(),
                                words = words,
                            ),
                        )
                        continue
                    }
                }
            }
            val text = obj.str("text") ?: obj.str("words") ?: ""
            if (text.isNotBlank()) {
                out.add(
                    Lyrics.LyricsX.Line(
                        startTimeMs = startMs.toString(),
                        endTimeMs = endMs.toString(),
                        syllables = emptyList(),
                        words = decodeHtmlEntities(text),
                    ),
                )
            }
        }
        if (out.isEmpty()) return null
        val syncType =
            when {
                hasWordTiming -> "RICH_SYNCED"
                typeHint == "unsynced" || typeHint == "plain" -> "UNSYNCED"
                else -> "LINE_SYNCED"
            }
        return Lyrics(lyrics = Lyrics.LyricsX(lines = out, syncType = syncType))
    }

    // -------------------------------------------------------------------------
    // QQ Music
    // -------------------------------------------------------------------------

    @OptIn(ExperimentalEncodingApi::class)
    suspend fun qq(search: LyricsSearch): List<FoundLyrics> {
        val searchText =
            service.client
                .get("https://c.y.qq.com/soso/fcgi-bin/client_search_cp") {
                    header(HttpHeaders.Referrer, "https://y.qq.com/")
                    header(HttpHeaders.UserAgent, BROWSER_UA)
                    parameter("w", "${search.title} ${search.artist}".trim())
                    parameter("format", "json")
                    parameter("n", 6)
                }.textOrNull() ?: return emptyList()
        val root = runCatching { json.parseToJsonElement(searchText).jsonObject }.getOrNull() ?: return emptyList()
        val songs =
            root["data"]
                ?.jsonObject
                ?.get("song")
                ?.jsonObject
                ?.get("list")
                ?.asArrayOrNull()
                .orEmpty()
                .mapNotNull { it as? JsonObject }
                .filter { !it.str("songmid").isNullOrBlank() }
        val ranked =
            search.rank(songs) { song ->
                val singers =
                    song["singer"]
                        ?.asArrayOrNull()
                        .orEmpty()
                        .mapNotNull { (it as? JsonObject)?.str("name") }
                SongLabel(song.str("songname").orEmpty(), singers, song.double("interval"))
            }
        return search.load(ranked) { song ->
            val mid = song.str("songmid") ?: return@load null
            val raw =
                service.client
                    .get("https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg") {
                        header(HttpHeaders.Referrer, "https://y.qq.com/")
                        header(HttpHeaders.UserAgent, BROWSER_UA)
                        parameter("songmid", mid)
                        parameter("format", "json")
                        parameter("nobase64", 0)
                    }.textOrNull() ?: return@load null
            val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return@load null
            val encoded = obj.str("lyric")?.takeIf { it.isNotBlank() } ?: return@load null
            val decoded = runCatching { Base64.decode(encoded.replace("\n", "")).decodeToString() }.getOrNull() ?: return@load null
            val lrcLines = parseNetEaseLines(decodeHtmlEntities(decoded))
            val lyrics =
                if (lrcLines.isNotEmpty()) {
                    lrcLines.toLyrics(mid, wordByWord = false)
                } else {
                    parseUnsyncedLyrics(decodeHtmlEntities(decoded)).copy(id = mid)
                }
            if (lyrics.lyrics?.lines.isNullOrEmpty()) return@load null
            val singers =
                song["singer"]
                    ?.asArrayOrNull()
                    .orEmpty()
                    .mapNotNull { (it as? JsonObject)?.str("name") }
                    .joinToString(", ")
            FoundLyrics(
                title = song.str("songname").orEmpty(),
                artist = singers,
                durationSeconds = song.int("interval"),
                lyrics = lyrics,
            )
        }
    }

    // -------------------------------------------------------------------------
    // Kuwo Music
    // -------------------------------------------------------------------------

    suspend fun kuwo(search: LyricsSearch): List<FoundLyrics> {
        val rawSearch =
            service.client
                .get("https://search.kuwo.cn/r.s") {
                    header(HttpHeaders.UserAgent, BROWSER_UA)
                    parameter("all", "${search.title} ${search.artist}".trim())
                    parameter("ft", "music")
                    parameter("rformat", "json")
                    parameter("encoding", "utf8")
                    parameter("rn", 6)
                    parameter("vipver", 1)
                }.textOrNull() ?: return emptyList()
        // Kuwo search sometimes emits single-quoted pseudo-JSON.
        val normalized = rawSearch.replace('\'', '"')
        val root = runCatching { json.parseToJsonElement(normalized).jsonObject }.getOrNull() ?: return emptyList()
        val songs =
            root["abslist"]
                ?.asArrayOrNull()
                .orEmpty()
                .mapNotNull { it as? JsonObject }
                .filter { !it.str("MUSICRID").isNullOrBlank() }
        val ranked =
            search.rank(songs) { song ->
                SongLabel(
                    song.str("SONGNAME").orEmpty(),
                    song.str("ARTIST").orEmpty().splitArtists(),
                    song.str("DURATION")?.toDoubleOrNull(),
                )
            }
        return search.load(ranked) { song ->
            val musicId = song.str("MUSICRID").orEmpty().removePrefix("MUSIC_")
            if (musicId.isBlank()) return@load null
            val lrcJson =
                service.client
                    .get("https://m.kuwo.cn/newh5/singles/songinfoandlrc") {
                        header(HttpHeaders.UserAgent, BROWSER_UA)
                        header(HttpHeaders.Referrer, "https://m.kuwo.cn/")
                        parameter("musicId", musicId)
                    }.textOrNull() ?: return@load null
            val lrcRoot = runCatching { json.parseToJsonElement(lrcJson).jsonObject }.getOrNull() ?: return@load null
            val lrcList =
                lrcRoot["data"]
                    ?.jsonObject
                    ?.get("lrclist")
                    ?.asArrayOrNull()
                    ?: return@load null
            val lines =
                lrcList.mapNotNull { entry ->
                    val o = entry as? JsonObject ?: return@mapNotNull null
                    val text = o.str("lineLyric")?.trim().orEmpty()
                    val sec = o.str("time")?.toDoubleOrNull() ?: return@mapNotNull null
                    if (text.isEmpty()) return@mapNotNull null
                    Lyrics.LyricsX.Line(
                        startTimeMs = (sec * 1000.0).toLong().toString(),
                        endTimeMs = "0",
                        syllables = emptyList(),
                        words = decodeHtmlEntities(text),
                    )
                }
            if (lines.isEmpty()) return@load null
            FoundLyrics(
                title = song.str("SONGNAME").orEmpty(),
                artist = song.str("ARTIST").orEmpty(),
                durationSeconds = song.str("DURATION")?.toIntOrNull(),
                lyrics = Lyrics(lyrics = Lyrics.LyricsX(lines = lines, syncType = "LINE_SYNCED"), id = musicId),
            )
        }
    }

    // -------------------------------------------------------------------------
    // Unison (BetterLyrics community DB)
    // -------------------------------------------------------------------------

    suspend fun unison(search: LyricsSearch): List<FoundLyrics> {
        val videoId = search.videoId?.takeIf { it.isNotBlank() } ?: return emptyList()
        val text =
            service.client
                .get("https://unison.betterlyrics.org/lyrics") {
                    header(HttpHeaders.UserAgent, "RnfMusicLyrics/1.0")
                    parameter("v", videoId)
                }.textOrNull() ?: return emptyList()
        val ttml =
            if (text.trimStart().startsWith("{")) {
                val obj = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
                obj?.str("ttml") ?: obj?.str("lyrics") ?: obj?.get("data")?.jsonObject?.str("ttml") ?: return emptyList()
            } else {
                text
            }
        val lyrics = parseTtmlLyrics(ttml).takeUnless { it.lyrics?.lines.isNullOrEmpty() } ?: return emptyList()
        return listOf(
            FoundLyrics(
                title = search.title,
                artist = search.artist,
                durationSeconds = search.durationSeconds,
                lyrics = lyrics.copy(id = videoId),
            ),
        )
    }

    // -------------------------------------------------------------------------
    // SimpMusic public lyrics API (opt-in; separate from RnfMusic's own slot)
    // -------------------------------------------------------------------------

    suspend fun simpMusic(search: LyricsSearch): List<FoundLyrics> {
        val byId =
            search.videoId?.takeIf { it.isNotBlank() }?.let { id ->
                service.client
                    .get("https://api-lyrics.simpmusic.org/v1/$id") {
                        header(HttpHeaders.Accept, "application/json")
                        header(HttpHeaders.UserAgent, "RnfMusicLyrics/1.0")
                    }.textOrNull()
                    ?.let(::parseSimpMusicPayload)
                    .orEmpty()
            }.orEmpty()
        if (byId.isNotEmpty()) {
            return if (search.exact) byId.take(1) else byId
        }
        val searchText =
            service.client
                .get("https://api-lyrics.simpmusic.org/v1/search") {
                    header(HttpHeaders.Accept, "application/json")
                    header(HttpHeaders.UserAgent, "RnfMusicLyrics/1.0")
                    parameter("q", "${search.title} ${search.artist}".trim())
                    parameter("limit", 5)
                }.textOrNull() ?: return emptyList()
        val found = parseSimpMusicPayload(searchText)
        return search.rank(found) {
            SongLabel(it.title, it.artist.splitArtists(), it.durationSeconds?.toDouble())
        }
    }

    private fun parseSimpMusicPayload(raw: String): List<FoundLyrics> {
        val element = runCatching { json.parseToJsonElement(raw) }.getOrNull() ?: return emptyList()
        val array =
            when (element) {
                is JsonArray -> element
                is JsonObject -> element["data"]?.asArrayOrNull() ?: JsonArray(listOf(element))
                else -> return emptyList()
            }
        return array.mapNotNull { item ->
            val obj = item as? JsonObject ?: return@mapNotNull null
            val rich = obj.str("richSyncLyrics")?.takeIf { it.isNotBlank() }
            val synced = obj.str("syncedLyrics")?.takeIf { it.isNotBlank() }
            val plain = obj.str("plainLyric")?.takeIf { it.isNotBlank() }
            val id = obj.str("id")
            val lyrics =
                when {
                    rich != null -> parseRichSyncLyrics(rich).takeUnless { it.lyrics?.lines.isNullOrEmpty() }
                    synced != null -> parseNetEaseLines(synced).takeIf { it.isNotEmpty() }?.toLyrics(id.orEmpty(), wordByWord = false)
                    plain != null -> parseUnsyncedLyrics(plain).takeUnless { it.lyrics?.lines.isNullOrEmpty() }
                    else -> null
                } ?: return@mapNotNull null
            FoundLyrics(
                title = obj.str("songTitle").orEmpty(),
                artist = obj.str("artistName").orEmpty(),
                durationSeconds = obj.int("durationSeconds"),
                lyrics = lyrics.copy(id = id),
            )
        }
    }

    // -------------------------------------------------------------------------
    // Spicy Lyrics
    // -------------------------------------------------------------------------

    suspend fun spicyLyrics(search: LyricsSearch): List<FoundLyrics> {
        val searchRaw =
            service.client
                .get("https://api.spicylyrics.org/v1/tracks/search") {
                    header(HttpHeaders.Accept, "application/json")
                    header(HttpHeaders.UserAgent, BROWSER_UA)
                    parameter("title", search.title)
                    parameter("artist", search.artist)
                }.textOrNull() ?: return emptyList()
        val parsed = runCatching { json.parseToJsonElement(searchRaw) }.getOrNull() ?: return emptyList()
        val tracks =
            when (parsed) {
                is JsonArray -> parsed
                is JsonObject -> parsed["tracks"]?.asArrayOrNull() ?: parsed["data"]?.asArrayOrNull() ?: parsed["results"]?.asArrayOrNull()
                else -> null
            }.orEmpty().mapNotNull { it as? JsonObject }
        val ranked =
            search.rank(tracks) { track ->
                val artistStr =
                    track.str("artist")
                        ?: track.str("artistName")
                        ?: track["artists"]
                            ?.asArrayOrNull()
                            ?.mapNotNull { (it as? JsonObject)?.str("name") ?: (it as? JsonPrimitive)?.contentOrNull }
                            ?.joinToString(", ")
                        .orEmpty()
                val durSec =
                    track.double("duration")?.let { if (it > 1000) it / 1000.0 else it }
                        ?: track.double("durationMs")?.let { it / 1000.0 }
                SongLabel(track.str("title") ?: track.str("name").orEmpty(), artistStr.splitArtists(), durSec)
            }
        return search.load(ranked) { track ->
            val trackId = track.str("id") ?: track.str("trackId") ?: return@load null
            val rawLyrics =
                service.client
                    .get("https://api.spicylyrics.org/v1/lyrics/$trackId") {
                        header(HttpHeaders.Accept, "application/json, text/xml, application/ttml+xml")
                        header(HttpHeaders.UserAgent, BROWSER_UA)
                    }.textOrNull() ?: return@load null
            val lyrics = parseGenericTtmlOrLines(rawLyrics, trackId) ?: return@load null
            val artistStr = track.str("artist") ?: track.str("artistName") ?: search.artist
            FoundLyrics(
                title = track.str("title") ?: track.str("name") ?: search.title,
                artist = artistStr,
                durationSeconds = track.int("duration")?.let { if (it > 1000) it / 1000 else it } ?: search.durationSeconds,
                lyrics = lyrics,
            )
        }
    }

    // -------------------------------------------------------------------------
    // AMLL (amll-dev / api.amll.dev TTML DB)
    // -------------------------------------------------------------------------

    suspend fun amll(search: LyricsSearch): List<FoundLyrics> {
        val searchRaw =
            service.client
                .get("https://api.amll.dev/v1/lyrics/search") {
                    header(HttpHeaders.Accept, "application/json")
                    header(HttpHeaders.UserAgent, "RnfMusicLyrics/1.0")
                    parameter("keyword", "${search.title} ${search.artist}".trim())
                }.textOrNull() ?: return emptyList()
        val parsed = runCatching { json.parseToJsonElement(searchRaw) }.getOrNull() ?: return emptyList()
        val items =
            when (parsed) {
                is JsonArray -> parsed
                is JsonObject -> parsed["data"]?.asArrayOrNull() ?: parsed["results"]?.asArrayOrNull() ?: parsed["items"]?.asArrayOrNull()
                else -> null
            }.orEmpty().mapNotNull { it as? JsonObject }
        val ranked =
            search.rank(items) { item ->
                val artists =
                    item["artists"]
                        ?.asArrayOrNull()
                        ?.mapNotNull { (it as? JsonObject)?.str("name") ?: (it as? JsonPrimitive)?.contentOrNull }
                        ?: item.str("artist")?.splitArtists()
                        ?: emptyList()
                val durSec = item.double("duration")?.let { if (it > 1000) it / 1000.0 else it }
                SongLabel(item.str("title") ?: item.str("name") ?: item.str("musicName").orEmpty(), artists, durSec)
            }
        return search.load(ranked) { item ->
            val id = item.str("id") ?: item.str("rawLyricFile") ?: return@load null
            val rawLyrics =
                service.client
                    .get("https://api.amll.dev/v1/lyrics/get") {
                        header(HttpHeaders.Accept, "application/json, text/xml, application/ttml+xml")
                        header(HttpHeaders.UserAgent, "RnfMusicLyrics/1.0")
                        parameter("id", id)
                    }.textOrNull() ?: return@load null
            val lyrics = parseGenericTtmlOrLines(rawLyrics, id) ?: return@load null
            FoundLyrics(
                title = item.str("title") ?: item.str("name") ?: item.str("musicName") ?: search.title,
                artist = item.str("artist") ?: search.artist,
                durationSeconds = item.int("duration")?.let { if (it > 1000) it / 1000 else it } ?: search.durationSeconds,
                lyrics = lyrics,
            )
        }
    }

    // -------------------------------------------------------------------------
    // PetitLyrics
    // -------------------------------------------------------------------------

    @OptIn(ExperimentalEncodingApi::class)
    suspend fun petitLyrics(search: LyricsSearch): List<FoundLyrics> {
        for (lyricsType in listOf("3", "1")) {
            val xml =
                service.client
                    .post("https://p1.petitlyrics.com/api/GetPetitLyricsData.php") {
                        header(HttpHeaders.UserAgent, "Lyrics/2.1.3 (Android)")
                        setBody(
                            FormDataContent(
                                parameters {
                                    append("clientAppId", "p1110417")
                                    append("lyricsType", lyricsType)
                                    append("terminalType", "10")
                                    append("key_title", search.title)
                                    append("key_artist", search.artist)
                                },
                            ),
                        )
                    }.textOrNull() ?: continue
            val dataB64 = XML_LYRICS_DATA.find(xml)?.groupValues?.getOrNull(1)?.trim() ?: continue
            if (dataB64.isEmpty()) continue
            val decoded = runCatching { Base64.decode(dataB64).decodeToString() }.getOrNull() ?: continue
            val songTitle = XML_TITLE.find(xml)?.groupValues?.getOrNull(1)?.let(::decodeHtmlEntities) ?: search.title
            val songArtist = XML_ARTIST.find(xml)?.groupValues?.getOrNull(1)?.let(::decodeHtmlEntities) ?: search.artist
            if (search.exact && !matchesSong(search, songTitle, songArtist.splitArtists(), null)) continue
            val lrcLines = parseNetEaseLines(decoded)
            val lyrics =
                when {
                    lrcLines.isNotEmpty() -> lrcLines.toLyrics("petit:$lyricsType", wordByWord = false)
                    decoded.contains("<line>") -> {
                        val plain =
                            XML_LINE_STRING
                                .findAll(decoded)
                                .map { decodeHtmlEntities(it.groupValues[1]) }
                                .joinToString("\n")
                        parseUnsyncedLyrics(plain).copy(id = "petit:$lyricsType")
                    }
                    else -> parseUnsyncedLyrics(decoded).copy(id = "petit:$lyricsType")
                }
            if (!lyrics.lyrics?.lines.isNullOrEmpty()) {
                return listOf(FoundLyrics(songTitle, songArtist, search.durationSeconds, lyrics))
            }
        }
        return emptyList()
    }

    // -------------------------------------------------------------------------
    // Genius (plain lyrics via public search + lyrics page containers)
    // -------------------------------------------------------------------------

    suspend fun genius(search: LyricsSearch): List<FoundLyrics> {
        val searchRaw =
            service.client
                .get("https://genius.com/api/search/multi") {
                    header(HttpHeaders.Accept, "application/json")
                    header(HttpHeaders.UserAgent, BROWSER_UA)
                    parameter("q", "${search.title} ${search.artist}".trim())
                }.textOrNull() ?: return emptyList()
        val root = runCatching { json.parseToJsonElement(searchRaw).jsonObject }.getOrNull() ?: return emptyList()
        val sections = root["response"]?.jsonObject?.get("sections")?.asArrayOrNull().orEmpty()
        val hits =
            sections
                .mapNotNull { it as? JsonObject }
                .filter { it.str("type") == "song" }
                .flatMap { it["hits"]?.asArrayOrNull().orEmpty() }
                .mapNotNull { (it as? JsonObject)?.get("result")?.jsonObject }
                .filter { !it.str("url").isNullOrBlank() }
        val ranked =
            search.rank(hits) { hit ->
                SongLabel(
                    hit.str("title").orEmpty(),
                    hit.str("artist_names").orEmpty().splitArtists(),
                    null,
                )
            }
        return search.load(ranked) { hit ->
            val url = hit.str("url") ?: return@load null
            val html =
                service.client
                    .get(url) {
                        header(HttpHeaders.UserAgent, BROWSER_UA)
                    }.textOrNull() ?: return@load null
            val plain = extractGeniusLyrics(html) ?: return@load null
            val lyrics = parseUnsyncedLyrics(plain).takeUnless { it.lyrics?.lines.isNullOrEmpty() } ?: return@load null
            FoundLyrics(
                title = hit.str("title").orEmpty(),
                artist = hit.str("artist_names").orEmpty(),
                durationSeconds = search.durationSeconds,
                lyrics = lyrics.copy(id = hit.str("id")),
            )
        }
    }

    private fun extractGeniusLyrics(html: String): String? {
        val chunks =
            GENIUS_CONTAINER
                .findAll(html)
                .map { match ->
                    match.groupValues[1]
                        .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
                        .replace(Regex("""<[^>]+>"""), "")
                        .let(::decodeHtmlEntities)
                        .trim()
                }.filter { it.isNotEmpty() }
                .toList()
        if (chunks.isEmpty()) return null
        return chunks.joinToString("\n").takeIf { it.isNotBlank() }
    }

    // -------------------------------------------------------------------------
    // Shared helpers
    // -------------------------------------------------------------------------

    private fun parseGenericTtmlOrLines(
        raw: String,
        id: String,
    ): Lyrics? {
        val trimmed = raw.trim()
        if (trimmed.startsWith("<")) {
            return parseTtmlLyrics(trimmed).takeUnless { it.lyrics?.lines.isNullOrEmpty() }?.copy(id = id)
        }
        val obj = runCatching { json.parseToJsonElement(trimmed).jsonObject }.getOrNull() ?: return null
        val ttml = obj.str("ttml") ?: obj["data"]?.jsonObject?.str("ttml")
        if (!ttml.isNullOrBlank()) {
            return parseTtmlLyrics(ttml).takeUnless { it.lyrics?.lines.isNullOrEmpty() }?.copy(id = id)
        }
        val lrc = obj.str("lrc") ?: obj.str("syncedLyrics") ?: obj["data"]?.jsonObject?.str("lrc")
        if (!lrc.isNullOrBlank()) {
            val parsed = parseNetEaseLines(lrc)
            if (parsed.isNotEmpty()) return parsed.toLyrics(id, wordByWord = false)
        }
        val fromPlus = parseLyricsPlusObject(obj)
        if (fromPlus != null) return fromPlus.copy(id = id)
        val plain = obj.str("plain") ?: obj.str("lyrics") ?: obj.str("content")
        if (!plain.isNullOrBlank()) {
            return if (plain.trimStart().startsWith("<")) {
                parseTtmlLyrics(plain).takeUnless { it.lyrics?.lines.isNullOrEmpty() }?.copy(id = id)
            } else {
                parseUnsyncedLyrics(plain).takeUnless { it.lyrics?.lines.isNullOrEmpty() }?.copy(id = id)
            }
        }
        return null
    }

    private class SongLabel(
        val title: String,
        val artists: List<String>,
        val durationSeconds: Double?,
    )

    private fun matchesSong(
        search: LyricsSearch,
        title: String,
        artists: List<String>,
        durationSeconds: Double?,
    ): Boolean {
        val score = trackMatchScore(search.title, listOf(search.artist).filter { it.isNotBlank() }, title, artists)
        val wanted = search.durationSeconds?.takeIf { it > 0 }
        val gap = if (wanted == null || durationSeconds == null) 0.0 else abs(durationSeconds - wanted)
        return score > 0f && gap <= DURATION_TOLERANCE_SECONDS
    }

    private fun <T> LyricsSearch.rank(
        results: List<T>,
        label: (T) -> SongLabel,
    ): List<T> =
        results
            .mapNotNull { result ->
                val song = label(result)
                val score = trackMatchScore(title, listOf(artist).filter { it.isNotBlank() }, song.title, song.artists)
                val wanted = durationSeconds?.takeIf { it > 0 }
                val gap = if (wanted == null || song.durationSeconds == null) 0.0 else abs(song.durationSeconds - wanted)
                if (exact && (score <= 0f || gap > DURATION_TOLERANCE_SECONDS)) null else Triple(result, score, gap)
            }.sortedWith(compareByDescending<Triple<T, Float, Double>> { it.second }.thenBy { it.third })
            .map { it.first }

    private suspend fun <T> LyricsSearch.load(
        ranked: List<T>,
        fetch: suspend (T) -> FoundLyrics?,
    ): List<FoundLyrics> {
        val found = ArrayList<FoundLyrics>()
        var failure: Exception? = null
        for (result in ranked.take(MAX_LOOKUPS)) {
            try {
                fetch(result)?.let { found.add(it) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                failure = error
            }
            if (exact && found.isNotEmpty()) break
        }
        if (found.isEmpty()) failure?.let { throw it }
        return found
    }

    private fun String.splitArtists(): List<String> = split('、', ',', '&', '/').map { it.trim() }.filter { it.isNotEmpty() }

    private suspend fun HttpResponse.textOrNull(): String? =
        when (status.value) {
            in 200..299 -> bodyAsText()
            404 -> null
            else -> throw IllegalStateException("${call.request.url.host} answered ${status.value}")
        }

    private fun JsonElement.asArrayOrNull(): JsonArray? = this as? JsonArray

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.int(key: String): Int? =
        (this[key] as? JsonPrimitive)?.let { it.intOrNull ?: it.contentOrNull?.toIntOrNull() }

    private fun JsonObject.long(key: String): Long? =
        (this[key] as? JsonPrimitive)?.let { it.longOrNull ?: it.contentOrNull?.toLongOrNull() }

    private fun JsonObject.double(key: String): Double? =
        (this[key] as? JsonPrimitive)?.let { it.doubleOrNull ?: it.contentOrNull?.toDoubleOrNull() }

    private companion object {
        const val DURATION_TOLERANCE_SECONDS = 3.0
        const val MAX_LOOKUPS = 3
        const val BROWSER_UA = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10.15; rv:152.0) Gecko/20100101 Firefox/152.0"

        val LYRICS_PLUS_MIRRORS =
            listOf(
                "https://lyricsplus.prjktla.workers.dev",
                "https://lyricsplus.atomix.one",
                "https://lyricsplus.binimum.org",
            )

        val XML_LYRICS_DATA = Regex("""<lyricsData>([\s\S]*?)</lyricsData>""")
        val XML_TITLE = Regex("""<title>([\s\S]*?)</title>""")
        val XML_ARTIST = Regex("""<artist>([\s\S]*?)</artist>""")
        val XML_LINE_STRING = Regex("""<linestring>([\s\S]*?)</linestring>""")
        val GENIUS_CONTAINER =
            Regex(
                """<div[^>]*data-lyrics-container="true"[^>]*>([\s\S]*?)</div>""",
                RegexOption.IGNORE_CASE,
            )
    }
}
