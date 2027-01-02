package com.rnfverse.data.parser.search

import com.rnfverse.data.parser.formatTrackDuration
import com.rnfverse.domain.data.model.searchResult.songs.Artist
import com.rnfverse.domain.data.model.searchResult.songs.Thumbnail
import com.rnfverse.domain.data.model.searchResult.videos.VideosResult
import com.rnfverse.domain.utils.LIVE_RESULT_TYPE
import com.rnfverse.kotlinytmusicscraper.models.SongItem
import com.rnfverse.kotlinytmusicscraper.pages.SearchResult

internal fun parseSearchVideo(result: SearchResult): ArrayList<VideosResult> {
    val songsResult: ArrayList<VideosResult> = arrayListOf()
    result.items.forEach {
        val song = it as SongItem
        songsResult.add(
            VideosResult(
                artists =
                    song.artists.map { artistItem ->
                        Artist(
                            id = artistItem.id,
                            name = artistItem.name,
                        )
                    },
                category = "Video",
                duration = if (song.duration != null) formatTrackDuration(song.duration!!) else "",
                durationSeconds = song.duration ?: 0,
                resultType = if (song.isLive) LIVE_RESULT_TYPE else "Video",
                thumbnails = listOf(Thumbnail(306, Regex("([wh])120").replace(song.thumbnail, "$1544"), 544)),
                title = song.title,
                videoId = song.id,
                videoType = song.musicVideoType,
                views = null,
                year = "",
            ),
        )
    }
    return songsResult
}