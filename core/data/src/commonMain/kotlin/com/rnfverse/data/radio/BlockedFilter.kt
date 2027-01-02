package com.rnfverse.data.radio

import com.rnfverse.domain.data.model.blocked.BlockedContent
import com.rnfverse.domain.data.model.browse.album.Track
import com.rnfverse.domain.data.model.searchResult.songs.Artist
import com.rnfverse.kotlinytmusicscraper.models.SongItem

/**
 * A radio page without what the user blocked. A page that would be left with nothing is kept as it
 * came, as [AiArtistFilter.skipAiArtists] does: that is the radio of a blocked artist, opened on purpose.
 */
internal fun List<SongItem>.withoutBlocked(blocked: BlockedContent): List<SongItem> =
    keepUnless(blocked) { song -> blocked.blocks(song.id, song.artists.map { Artist(id = it.id, name = it.name) }) }

/** [withoutBlocked] for a radio opened as a playlist page, which arrives as tracks. */
internal fun List<Track>.withoutBlockedTracks(blocked: BlockedContent): List<Track> = keepUnless(blocked) { blocked.blocks(it) }

private inline fun <T> List<T>.keepUnless(
    blocked: BlockedContent,
    drop: (T) -> Boolean,
): List<T> = if (blocked.isEmpty) this else filterNot(drop).ifEmpty { this }
