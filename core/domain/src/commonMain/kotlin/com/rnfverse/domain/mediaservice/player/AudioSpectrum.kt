package com.rnfverse.domain.mediaservice.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The live loudness of the song now playing, in [BANDS] frequency bands from low to high, each 0..1.
 *
 * The Android player's audio chain measures the PCM it plays and publishes it here; the Now Playing
 * visualiser only reads it. On a platform that publishes nothing [live] stays false and the screen
 * falls back to its idle animation.
 */
object AudioSpectrum {
    const val BANDS = 48

    private val _bands = MutableStateFlow(FloatArray(BANDS))
    val bands: StateFlow<FloatArray> get() = _bands

    private val _live = MutableStateFlow(false)

    /** True once a player has published at least one measurement. */
    val live: StateFlow<Boolean> get() = _live

    fun publish(values: FloatArray) {
        _bands.value = values
        if (!_live.value) _live.value = true
    }

    /** Drops the bars to silence, for a flush or a stop. */
    fun silence() {
        _bands.value = FloatArray(BANDS)
    }
}
