package com.rnfverse.rnfmusic.ui.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Which tabs the bottom dock (and the side rail on tablets and desktop) shows, and in what order.
 * Set from App once the saved choice is read (Settings -> Customize bottom dock); the bars read it.
 */
object RnfDock {
    const val HOME = "home"
    const val MIX = "mix"
    const val RNFMIX = "rnfmix"
    const val ANALYTICS = "analytics"
    const val LIBRARY = "library"

    val ALL = listOf(HOME, MIX, RNFMIX, ANALYTICS, LIBRARY)

    /** Visible tab keys in display order. */
    var order by mutableStateOf(ALL)
}

/**
 * The tabs to draw, followed by Search (which every bar draws as its own round button).
 * Mix needs a YouTube session and Analytics needs local tracking, so they only appear when available.
 * If everything was switched off, Home stays.
 */
fun dockTabs(
    showAnalyticsTab: Boolean,
    showMixForYouTab: Boolean,
): List<BottomNavScreen> {
    val tabs =
        RnfDock.order.mapNotNull { key ->
            when (key) {
                RnfDock.HOME -> BottomNavScreen.Home
                RnfDock.MIX -> BottomNavScreen.MixForYou.takeIf { showMixForYouTab }
                RnfDock.RNFMIX -> BottomNavScreen.RnfMix
                RnfDock.ANALYTICS -> BottomNavScreen.Analytics.takeIf { showAnalyticsTab }
                RnfDock.LIBRARY -> BottomNavScreen.Library
                else -> null
            }
        }
    return tabs.ifEmpty { listOf(BottomNavScreen.Home) } + BottomNavScreen.Search
}
