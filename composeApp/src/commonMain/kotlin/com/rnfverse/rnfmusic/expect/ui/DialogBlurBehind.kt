package com.rnfverse.rnfmusic.expect.ui

import androidx.compose.runtime.Composable

/**
 * Applies a real background blur behind the enclosing Dialog window when the platform supports it.
 */
@Composable
expect fun DialogBlurBehind(
    blurRadiusPx: Int = 80,
    dimAmount: Float = 0.78f,
)
