package com.rnfverse.rnfmusic.ui.component

/**
 * An artist's picture as a square, centred on the face or logo, the way YouTube Music shows it.
 *
 * Google's image servers return a picture at its original proportions (often a wide banner) unless asked for a
 * square; cropping that into a circle afterwards cut the sides off or left black bars. Asking for a smart-cropped
 * square (`-p`) gives the round avatar YouTube Music draws. Other addresses are returned unchanged.
 */
fun String?.asSquareArtistImage(): String? {
    val url = this ?: return null
    if (!url.contains("googleusercontent.com") && !url.contains("ggpht.com")) return url
    val base = url.substringBefore("=")
    return "$base=w544-h544-p-l90-rj"
}
