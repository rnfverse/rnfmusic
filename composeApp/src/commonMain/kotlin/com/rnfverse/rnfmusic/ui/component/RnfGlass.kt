package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.rnfverse.rnfmusic.expect.ui.PlatformBackdrop
import com.rnfverse.rnfmusic.ui.theme.LocalLiquidGlassEnabled

/** What the glass on this screen bends: the screen's background layer. */
val LocalRnfGlassBackdrop = compositionLocalOf<PlatformBackdrop?> { null }

/**
 * A pane of liquid glass over [LocalRnfGlassBackdrop], with a strong sheen and a bright rim. With the
 * Liquid glass setting off it is a plain flat panel.
 */
@Composable
fun Modifier.rnfGlass(
    shape: Shape,
    tint: Color = Color.White,
    rim: Brush = Brush.linearGradient(listOf(tint.copy(alpha = 0.85f), tint.copy(alpha = 0.12f), tint.copy(alpha = 0.55f))),
): Modifier {
    if (!LocalLiquidGlassEnabled.current) {
        return clip(shape).background(tint.copy(alpha = 0.07f))
    }
    val backdrop = LocalRnfGlassBackdrop.current
    val base = if (backdrop != null) liquidGlass(backdrop, shape, interactive = false) else clip(shape)
    return base
        .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.22f), tint.copy(alpha = 0.04f), tint.copy(alpha = 0.14f))), shape)
        .border(1.5.dp, rim, shape)
}
