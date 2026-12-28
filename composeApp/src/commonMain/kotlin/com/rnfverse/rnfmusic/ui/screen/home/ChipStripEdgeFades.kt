package com.rnfverse.rnfmusic.ui.screen.home

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

/**
 * Fades each end of a chip strip out (a DstIn mask) while chips wait past that edge. Ported from
 * SimpMusic 2.5.0's HomeScreen so the new desktop sidebar compiles against this tree's HomeScreen.
 */
internal fun Modifier.chipStripEdgeFades(
    width: Dp,
    start: () -> Float,
    end: () -> Float,
): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val fadePx = width.toPx().coerceAtMost(size.width / 2f)
            val startFade = start()
            if (startFade > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(colorStops = chipFadeStops(startFade, fadingOut = false), startX = 0f, endX = fadePx),
                    blendMode = BlendMode.DstIn,
                )
            }
            val endFade = end()
            if (endFade > 0f) {
                drawRect(
                    brush =
                        Brush.horizontalGradient(
                            colorStops = chipFadeStops(endFade, fadingOut = true),
                            startX = size.width - fadePx,
                            endX = size.width,
                        ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }

private fun chipFadeStops(
    fade: Float,
    fadingOut: Boolean,
): Array<Pair<Float, Color>> =
    Array(CHIP_FADE_STEPS + 1) { i ->
        val t = i / CHIP_FADE_STEPS.toFloat()
        val ramp = t * t * (3f - 2f * t)
        t to Color.Black.copy(alpha = 1f - fade * (if (fadingOut) ramp else 1f - ramp))
    }

private const val CHIP_FADE_STEPS = 24
