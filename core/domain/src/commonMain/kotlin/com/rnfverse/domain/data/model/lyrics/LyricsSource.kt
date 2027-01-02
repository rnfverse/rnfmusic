package com.rnfverse.domain.data.model.lyrics

/** Where lyrics come from. [id] is the name settings store; never rename one. */
enum class LyricsSource(
    val id: String,
    /** Whether it can time single words, for at least part of its songs. */
    val hasWordTimes: Boolean,
) {
    RNFMUSIC("rnfmusic", true),
    SPOTIFY("spotify", false),
    LRCLIB("lrclib", true),
    BETTER_LYRICS("better_lyrics", true),
    LRC_RED("lrc_red", true),
    KUGOU("kugou", true),
    NETEASE("netease", true),
    YOUTUBE("youtube", false),
    YOUTUBE_MUSIC("youtube_music", false),
    APPLE_MUSIC("apple_music", true),
    LYRICS_PLUS("lyrics_plus", true),
    MUSIXMATCH("musixmatch", true),
    QQ("qq", false),
    KUWO("kuwo", false),
    UNISON("unison", true),
    SIMPMUSIC("simpmusic", true),
    SPICY_LYRICS("spicy_lyrics", true),
    AMLL("amll", true),
    PETIT_LYRICS("petit_lyrics", false),
    GENIUS("genius", false),
}

/** One row of the user's list. Sources are asked from the top down; one that is off is never asked. */
data class LyricsSourceSetting(
    val source: LyricsSource,
    val enabled: Boolean,
)

/** Reads and writes the user's list as settings keep it: `rnfmusic:1,lrclib:0,…`, in order. */
object LyricsSourceOrder {
    /** The four a user could pick as the main provider before there was a list. */
    private val MAIN_PROVIDERS = listOf(LyricsSource.RNFMUSIC, LyricsSource.YOUTUBE, LyricsSource.LRCLIB, LyricsSource.BETTER_LYRICS)
    private val OFF_BY_DEFAULT =
        listOf(
            LyricsSource.YOUTUBE,
            LyricsSource.YOUTUBE_MUSIC,
            LyricsSource.LRC_RED,
            LyricsSource.KUGOU,
            LyricsSource.NETEASE,
            LyricsSource.APPLE_MUSIC,
            LyricsSource.LYRICS_PLUS,
            LyricsSource.MUSIXMATCH,
            LyricsSource.QQ,
            LyricsSource.KUWO,
            LyricsSource.UNISON,
            LyricsSource.SIMPMUSIC,
            LyricsSource.SPICY_LYRICS,
            LyricsSource.AMLL,
            LyricsSource.PETIT_LYRICS,
            LyricsSource.GENIUS,
        )

    /**
     * The list in [stored]. Someone who never changed it gets the [mainProvider] they had picked on top and
     * the rest below it. YouTube's captions are often machine-made, so they stay off unless picked.
     *
     * A source [stored] does not know (added by a later version) goes to the bottom, and an unknown name is
     * dropped. Spotify has a switch of its own in the Spotify section, so [spotifyOn] decides its row.
     */
    fun read(
        stored: String?,
        mainProvider: String,
        spotifyOn: Boolean,
    ): List<LyricsSourceSetting> {
        val main = LyricsSource.entries.firstOrNull { it.id == mainProvider } ?: LyricsSource.RNFMUSIC
        val known =
            stored
                .orEmpty()
                .split(',')
                .mapNotNull { row ->
                    LyricsSource.entries
                        .firstOrNull { it.id == row.substringBefore(':').trim() }
                        ?.let { LyricsSourceSetting(it, row.substringAfter(':', "").trim() == "1") }
                }.distinctBy { it.source }
        val untouched = known.isEmpty()
        val added =
            LyricsSource.entries
                .filter { source -> known.none { it.source == source } }
                .sortedByDescending { untouched && it == main }
                // RnfMusic: newer third-party sources stay off until the user picks them.
                .map { LyricsSourceSetting(it, enabled = it !in OFF_BY_DEFAULT || (untouched && it == main)) }
        return (known + added).map { if (it.source == LyricsSource.SPOTIFY) it.copy(enabled = spotifyOn) else it }
    }

    fun write(sources: List<LyricsSourceSetting>): String = sources.joinToString(",") { "${it.source.id}:${if (it.enabled) 1 else 0}" }

    /** What the old single setting would say, for a paired device still on a version that reads only that. */
    fun mainProvider(sources: List<LyricsSourceSetting>): String? =
        sources.firstOrNull { it.enabled && it.source in MAIN_PROVIDERS }?.source?.id
}
