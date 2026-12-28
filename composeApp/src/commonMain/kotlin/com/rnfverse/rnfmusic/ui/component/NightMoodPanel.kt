package com.rnfverse.rnfmusic.ui.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The mood picker is drawn once, by App, so two copies can never be stacked on each other. */
object NightMoodPanel {
    var visible by mutableStateOf(false)
}
