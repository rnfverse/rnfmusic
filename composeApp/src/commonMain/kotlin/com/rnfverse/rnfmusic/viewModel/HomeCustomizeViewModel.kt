package com.rnfverse.rnfmusic.viewModel

import kotlinx.coroutines.flow.combine
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rnfverse.domain.manager.DataStoreManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Which sections the Home screen shows. A section is identified by a key: one of the fixed `KEY_*`
 * values, or the title of a shelf from YouTube Music. Hidden keys and the shelf titles last seen on Home
 * are stored on the device (the settings page lists those titles, so it never has to load Home itself).
 */
class HomeCustomizeViewModel(
    private val dataStoreManager: DataStoreManager,
) : ViewModel() {
    val hidden: StateFlow<Set<String>> =
        dataStoreManager
            .getString(HIDDEN_KEY)
            .map { decode(it).toSet() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** Sections the person switched on, so a section that is off by default can be turned on. */
    val shown: StateFlow<Set<String>> =
        dataStoreManager
            .getString(SHOWN_KEY)
            .map { decode(it).toSet() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** Shelves that are on by default because of what they are (a row of song cards), not their title. */
    val autoShown: StateFlow<Set<String>> =
        dataStoreManager
            .getString(AUTO_KEY)
            .map { decode(it).toSet() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val shelfTitles: StateFlow<List<String>> =
        dataStoreManager
            .getString(TITLES_KEY)
            .map { decode(it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** [STYLE_RNF] (default), [STYLE_CLASSIC] or [STYLE_RETRO]. */
    val homeStyle: StateFlow<String> =
        combine(dataStoreManager.getString(STYLE_KEY), dataStoreManager.getString(RETRO_KEY)) { style, retro ->
            // Retro used to be a separate switch; someone who had it on stays on Retro.
            if (retro == "1") STYLE_RETRO else style ?: STYLE_RNF
        }.stateIn(viewModelScope, SharingStarted.Eagerly, STYLE_RNF)

    /** Whether Home wears the retro look (tan paper, vinyl, raised buttons). */
    val retroLook: StateFlow<Boolean> =
        dataStoreManager
            .getString(RETRO_KEY)
            .map { it == "1" }
            .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setHomeStyle(style: String) {
        viewModelScope.launch {
            dataStoreManager.putString(STYLE_KEY, style)
            dataStoreManager.putString(RETRO_KEY, if (style == STYLE_RETRO) "1" else "0")
        }
    }

    fun setVisible(
        key: String,
        visible: Boolean,
    ) {
        // Mandatory Home sections are permanently fixed and cannot be hidden or turned off.
        if (isMandatory(key) && !visible) return
        // An explicit choice either way, so it beats the default.
        val nextHidden = if (visible) hidden.value - key else hidden.value + key
        val nextShown = if (visible) shown.value + key else shown.value - key
        viewModelScope.launch {
            dataStoreManager.putString(HIDDEN_KEY, encode(nextHidden.toList()))
            dataStoreManager.putString(SHOWN_KEY, encode(nextShown.toList()))
        }
    }

    /** Called from Home with the shelves it currently has, so Settings can list them. */
    fun rememberShelfTitles(
        titles: List<String>,
        autoShownTitles: List<String> = emptyList(),
    ) {
        val clean = titles.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return
        val auto = autoShownTitles.filter { it.isNotBlank() }.distinct()
        viewModelScope.launch {
            if (clean != shelfTitles.value) dataStoreManager.putString(TITLES_KEY, encode(clean))
            if (auto.toSet() != autoShown.value) dataStoreManager.putString(AUTO_KEY, encode(auto))
        }
    }

    private fun encode(list: List<String>) = list.joinToString(SEP) { it.replace(SEP, " ") }

    private fun decode(raw: String?): List<String> = raw?.split(SEP)?.filter { it.isNotBlank() }.orEmpty()

    companion object {
        private const val SHOWN_KEY = "home_shown_sections"
        private const val AUTO_KEY = "home_auto_shown_shelves"

        /**
         * Fixed Home sections that are mandatory for every user: they can never be hidden,
         * removed, or unloaded via Customize Home or synced settings.
         */
        private val MandatoryShelves =
            listOf(
                "listen again",
                "quick pick",
                "picked for you",
                "recent",
                "jump back in",
                "new release",
                "mixed for you",
                "from the community",
                "favourite artist",
                "favorite artist",
                "your playlist",
                "daily discover",
                "music video",
                "song mix",
                "trending songs",
                "featured playlist",
                "cover and remix",
                "covers and remix",
                "cover remix",
                "covers remix",
                "album for you",
                "albums for you",
            )

        private val WantedShelves =
            MandatoryShelves +
                listOf(
                    "your mix",
                    "supermix",
                    "heard in shorts",
                )

        private fun normalizeTitle(title: String): String =
            title
                .lowercase()
                .replace("&", " and ")
                .filter { it.isLetterOrDigit() || it == ' ' }
                .replace(Regex("\\s+"), " ")
                .trim()

        fun isMandatory(key: String): Boolean {
            if (key == KEY_NEW_RELEASES) return true
            val clean = normalizeTitle(key)
            return MandatoryShelves.any { clean.contains(it) }
        }

        fun isWantedShelf(title: String): Boolean {
            val clean = normalizeTitle(title)
            return WantedShelves.any { clean.contains(it) }
        }

        /** What a section does before you touch its switch: all YouTube Music shelves on; Mood and Charts off. */
        fun defaultVisible(
            key: String,
            auto: Set<String> = emptySet(),
        ): Boolean =
            when (key) {
                KEY_NEW_RELEASES -> true
                KEY_MOODS, KEY_CHARTS -> false
                else -> true
            }

        /** Mandatory sections are ALWAYS visible; for others, your own switch wins. */
        fun isVisible(
            key: String,
            hidden: Set<String>,
            shown: Set<String>,
            auto: Set<String> = emptySet(),
        ): Boolean =
            when {
                isMandatory(key) -> true
                key in shown -> true
                key in hidden -> false
                else -> defaultVisible(key, auto)
            }

        const val STYLE_RNF = "RNF"
        const val STYLE_CLASSIC = "CLASSIC"
        const val STYLE_RETRO = "retro"
        private const val STYLE_KEY = "home_style"
        private const val RETRO_KEY = "home_retro_look"
        const val KEY_NEW_RELEASES = "@new_releases"
        const val KEY_MOODS = "@moods_and_genres"
        const val KEY_CHARTS = "@charts"
        private const val HIDDEN_KEY = "home_hidden_sections"
        private const val TITLES_KEY = "home_shelf_titles"
        private const val SEP = "\u001E"
    }
}
