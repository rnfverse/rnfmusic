package com.rnfverse.common

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * A song stored on the phone. Its id is "local:" followed by the file's address (URL-safe Base64), so
 * the player can open the file straight from the id with no lookup and no network.
 */
@OptIn(ExperimentalEncodingApi::class)
object LocalSong {
    const val PREFIX = "local:"

    fun isLocal(videoId: String?): Boolean = videoId?.startsWith(PREFIX) == true

    fun idFor(uri: String): String = PREFIX + Base64.UrlSafe.encode(uri.encodeToByteArray())

    /** The file address inside a local song id, or null when the id is not a local one. */
    fun uriOf(videoId: String): String? =
        if (!isLocal(videoId)) {
            null
        } else {
            runCatching { Base64.UrlSafe.decode(videoId.removePrefix(PREFIX)).decodeToString() }.getOrNull()
        }
}
