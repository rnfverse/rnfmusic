package com.rnfverse.rnfmusic.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** The RnfMusic brand colours, taken from the logo. */
object RnfColors {
    val Cyan = Color(0xFF22D3EE)
    val Indigo = Color(0xFF6366F1)
    val Magenta = Color(0xFFD946EF)
    val Gradient = Brush.horizontalGradient(listOf(Cyan, Indigo, Magenta))
    val VerticalGradient = Brush.verticalGradient(listOf(Cyan, Indigo, Magenta))

    /** Lighter tints of the brand colours, readable as text on the dark player. */
    /** The sung lyric line takes the cover's colours, lightened so they read on the dark player. */
    fun coverLyricGradient(
        start: Color,
        end: Color,
    ): Brush =
        Brush.horizontalGradient(
            listOf(
                androidx.compose.ui.graphics.lerp(start, Color.White, 0.55f),
                androidx.compose.ui.graphics.lerp(end, Color.White, 0.55f),
            ),
        )

    val LyricGradient = Brush.horizontalGradient(listOf(Color(0xFF8BEBFF), Color(0xFFB3B6FF), Color(0xFFF59BFF)))
}

/**
 * Which look the shared pieces should wear. Set from the Home and lyrics screens once the saved style
 * is read, and read by the small components (shelf headers, lyric lines) that do not know the setting.
 */
object RnfUiPrefs {
    var homeRnf by mutableStateOf(true)
    var lyricsRnf by mutableStateOf(false)

    /** Settings -> Preview night theme: shows the night Home in daytime too, until the app is closed. */
    var nightPreview by mutableStateOf(false)

    /** The two main colours of the cover that is playing, set by the Now Playing screen. */
    var coverStart by mutableStateOf(RnfColors.Cyan)
    var coverEnd by mutableStateOf(RnfColors.Magenta)

    /** 0f = rounded rectangle (8dp), 1f = full pill/capsule. Set from Settings and synced from DataStore in App.kt. */
    var navBarRoundness by mutableStateOf(0.31f)
    var miniPlayerRoundness by mutableStateOf(0.32f)

    /** Shared grid/list toggle for Library playlist/podcast/chart tabs (matches Local Songs). */
    var libraryGridMode by mutableStateOf(true)

    /** Dynamic Apple Music-style gradient Library cards (true = Apple style, false = previous flat style). */
    var dynamicLibrary by mutableStateOf(true)

    const val NAV_BAR_ROUNDNESS_KEY = "nav_bar_roundness"
    const val MINI_PLAYER_ROUNDNESS_KEY = "mini_player_roundness"
    const val LIBRARY_GRID_MODE_KEY = "library_grid_mode"
    const val DYNAMIC_LIBRARY_KEY = "dynamic_library"
}
