package com.rnfverse.rnfmusic.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How Home is dressed: its normal theme, the moonlit night look, or the retro look. */
enum class HomeLook { DEFAULT, NIGHT, RETRO }

/** The look of the Home screen being drawn; DEFAULT everywhere else in the app. */
val LocalHomeLook = staticCompositionLocalOf { HomeLook.DEFAULT }

/**
 * A raised, bevelled button or card, like a pressed-metal control on a seventies hi-fi: a soft brown drop
 * shadow, an opaque base (a shadow under see-through paint shows through it as a dark ring), a sheen that is
 * lit at the top and shaded at the bottom, and an edge that is bright on top and dark underneath.
 */
fun Modifier.retroBevel(
    shape: Shape,
    elevation: Dp = 8.dp,
): Modifier =
    this
        .shadow(elevation, shape, ambientColor = Color(0xFF4A2A0C), spotColor = Color(0xFF3B1E08))
        .clip(shape)
        .background(Color(0xFFDDB274))
        .background(Brush.verticalGradient(listOf(Color(0x66FFF6DE), Color(0x00FFFFFF), Color(0x33693A0B))))
        .border(
            1.dp,
            Brush.verticalGradient(listOf(Color(0xE6FFF4D8), Color(0x33FFE2A8), Color(0x99703A08))),
            shape,
        )

/**
 * A night-glass button or card: a dark pane with a faint lit top, a lavender edge and a soft blue glow
 * around it. The glow colour only shows on Android 9 and later; elsewhere the shadow is plain, which
 * disappears on the dark page anyway.
 */
fun Modifier.nightGlow(
    shape: Shape,
    glow: Dp = 10.dp,
): Modifier =
    this
        .shadow(glow, shape, ambientColor = Color(0xFF8FA0FF), spotColor = Color(0xFF8FA0FF))
        .clip(shape)
        .background(Color(0xFF080C1A))
        .background(Brush.verticalGradient(listOf(Color(0x1FAAB6FF), Color(0x00000000))))
        .border(1.dp, Brush.verticalGradient(listOf(Color(0xE6C9D1FF), Color(0x665F6BC4))), shape)

/** The frame that goes with a [HomeLook]: nothing for the default look. */
fun Modifier.homeLookFrame(
    look: HomeLook,
    shape: Shape,
): Modifier =
    when (look) {
        HomeLook.RETRO -> retroBevel(shape)
        HomeLook.NIGHT -> nightGlow(shape)
        HomeLook.DEFAULT -> this
    }

/**
 * Dresses a whole screen in a [HomeLook]: the palette, the text and icon colours, and a background that
 * fills the screen behind it. Night forces the dark palette (a white page theme would otherwise put dark
 * ink on the night sky); Retro uses its own tan palette. The look is provided to the frames inside.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeLookScope(
    look: HomeLook,
    content: @Composable () -> Unit,
) {
    when (look) {
        HomeLook.DEFAULT -> content()
        HomeLook.NIGHT ->
            ForceDarkContent {
                CompositionLocalProvider(LocalHomeLook provides look) {
                    Box(Modifier.fillMaxSize()) {
                        NightScreenBackground(Modifier.matchParentSize())
                        content()
                    }
                }
            }
        HomeLook.RETRO -> {
            val scheme = RetroTheme.colorScheme
            MaterialExpressiveTheme(
                colorScheme = scheme,
                typography = typo(scheme),
                content = {
                    CompositionLocalProvider(
                        LocalHomeLook provides look,
                        LocalIsDarkTheme provides false,
                        LocalContentColor provides scheme.onSurface,
                        LocalAppColors provides appColorsFor(false),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            RetroPaper(Modifier.matchParentSize())
                            content()
                        }
                    }
                },
            )
        }
    }
}

/** The night page: deep navy from top to bottom with faint stars all the way down. */
@Composable
private fun NightScreenBackground(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF02040B), Color(0xFF050813), Color(0xFF03050C))))
        var seed = 20261221L
        fun next(): Float {
            seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
            return (seed % 10000L) / 10000f
        }
        repeat(110) {
            val c = Offset(next() * size.width, next() * size.height)
            drawCircle(Color.White.copy(alpha = 0.10f + next() * 0.35f), (0.4f + next() * 0.9f) * density, c)
        }
    }
}
