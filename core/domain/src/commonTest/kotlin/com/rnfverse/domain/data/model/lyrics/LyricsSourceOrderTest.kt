package com.rnfverse.domain.data.model.lyrics

import com.rnfverse.domain.data.model.lyrics.LyricsSource.AMLL
import com.rnfverse.domain.data.model.lyrics.LyricsSource.APPLE_MUSIC
import com.rnfverse.domain.data.model.lyrics.LyricsSource.BETTER_LYRICS
import com.rnfverse.domain.data.model.lyrics.LyricsSource.GENIUS
import com.rnfverse.domain.data.model.lyrics.LyricsSource.KUGOU
import com.rnfverse.domain.data.model.lyrics.LyricsSource.KUWO
import com.rnfverse.domain.data.model.lyrics.LyricsSource.LRCLIB
import com.rnfverse.domain.data.model.lyrics.LyricsSource.LRC_RED
import com.rnfverse.domain.data.model.lyrics.LyricsSource.LYRICS_PLUS
import com.rnfverse.domain.data.model.lyrics.LyricsSource.MUSIXMATCH
import com.rnfverse.domain.data.model.lyrics.LyricsSource.NETEASE
import com.rnfverse.domain.data.model.lyrics.LyricsSource.PETIT_LYRICS
import com.rnfverse.domain.data.model.lyrics.LyricsSource.QQ
import com.rnfverse.domain.data.model.lyrics.LyricsSource.RNFMUSIC
import com.rnfverse.domain.data.model.lyrics.LyricsSource.SIMPMUSIC
import com.rnfverse.domain.data.model.lyrics.LyricsSource.SPICY_LYRICS
import com.rnfverse.domain.data.model.lyrics.LyricsSource.SPOTIFY
import com.rnfverse.domain.data.model.lyrics.LyricsSource.UNISON
import com.rnfverse.domain.data.model.lyrics.LyricsSource.YOUTUBE
import com.rnfverse.domain.data.model.lyrics.LyricsSource.YOUTUBE_MUSIC
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LyricsSourceOrderTest {
    private fun List<LyricsSourceSetting>.enabled(source: LyricsSource) = first { it.source == source }.enabled

    @Test
    fun theOldMainProviderStaysOnTop() {
        val default = LyricsSourceOrder.read(null, "rnfmusic", spotifyOn = false)
        assertEquals(
            listOf(
                RNFMUSIC,
                SPOTIFY,
                LRCLIB,
                BETTER_LYRICS,
                LRC_RED,
                KUGOU,
                NETEASE,
                YOUTUBE,
                YOUTUBE_MUSIC,
                APPLE_MUSIC,
                LYRICS_PLUS,
                MUSIXMATCH,
                QQ,
                KUWO,
                UNISON,
                SIMPMUSIC,
                SPICY_LYRICS,
                AMLL,
                PETIT_LYRICS,
                GENIUS,
            ),
            default.map { it.source },
        )
        assertFalse(default.enabled(YOUTUBE))
        assertFalse(default.enabled(SPOTIFY))

        val youtube = LyricsSourceOrder.read("", "youtube", spotifyOn = true)
        assertEquals(YOUTUBE, youtube.first().source)
        assertTrue(youtube.enabled(YOUTUBE))
        assertTrue(youtube.enabled(SPOTIFY))
    }

    @Test
    fun aSavedListComesBackAsItWas() {
        val saved =
            listOf(
                KUGOU,
                LRCLIB,
                YOUTUBE,
                YOUTUBE_MUSIC,
                RNFMUSIC,
                BETTER_LYRICS,
                SPOTIFY,
                LRC_RED,
                NETEASE,
                APPLE_MUSIC,
                LYRICS_PLUS,
                MUSIXMATCH,
                QQ,
                KUWO,
                UNISON,
                SIMPMUSIC,
                SPICY_LYRICS,
                AMLL,
                PETIT_LYRICS,
                GENIUS,
            ).map { LyricsSourceSetting(it, enabled = it != LRCLIB) }
        assertEquals(saved, LyricsSourceOrder.read(LyricsSourceOrder.write(saved), "lrclib", spotifyOn = true))
        assertEquals("youtube", LyricsSourceOrder.mainProvider(saved))
    }

    @Test
    fun unknownNamesGoAndMissingSourcesJoinAtTheBottom() {
        val list = LyricsSourceOrder.read("gone:1,lrclib:0,lrclib:1,rnfmusic:1", "rnfmusic", spotifyOn = false)
        assertEquals(listOf(LRCLIB, RNFMUSIC), list.take(2).map { it.source })
        assertFalse(list.enabled(LRCLIB))
        assertEquals(LyricsSource.entries.size, list.size)
        assertFalse(list.enabled(KUGOU))
        assertFalse(list.enabled(YOUTUBE))
    }

    @Test
    fun noMainProviderWhenAllFourAreOff() {
        assertNull(LyricsSourceOrder.mainProvider(listOf(LyricsSourceSetting(RNFMUSIC, false), LyricsSourceSetting(KUGOU, true))))
    }
}
