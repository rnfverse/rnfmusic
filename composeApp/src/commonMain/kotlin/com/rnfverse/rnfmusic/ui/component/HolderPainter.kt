package com.rnfverse.rnfmusic.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import org.jetbrains.compose.resources.painterResource
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.rnf_logo
import kotlin.math.min

/** The R logo's share of the frame's shorter side. */
private const val LOGO_SHARE = 0.48f

/**
 * The cover shown while a picture loads, or when there is none (a playlist you just made, a song without art):
 * a soft diagonal theme gradient with the white RnfMusic R mark in the middle.
 *
 * The gradient is made from the app's own accent colours, so it changes with the theme. It reports no size of its
 * own, so it fills whatever frame it is drawn in; pass [square] where a frame takes its size from the image.
 */
@Composable
fun rememberHolderPainter(square: Boolean = false): Painter {
    val scheme = MaterialTheme.colorScheme
    val logo = painterResource(Res.drawable.rnf_logo)
    val top = lerp(scheme.primary, Color.White, 0.18f)
    val bottom = lerp(scheme.tertiary, scheme.primary, 0.35f)
    return remember(top, bottom, square, logo) { HolderPainter(top, bottom, logo, square) }
}

private class HolderPainter(
    private val top: Color,
    private val bottom: Color,
    private val logo: Painter,
    private val square: Boolean,
) : Painter() {
    override val intrinsicSize: Size = if (square) Size(512f, 512f) else Size.Unspecified

    override fun DrawScope.onDraw() {
        // Apple Music-style diagonal gradient with luminous top-left sheen and centered white R mark.
        drawRect(Brush.linearGradient(listOf(top, bottom), start = Offset.Zero, end = Offset(size.width, size.height)))
        drawRect(
            Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.16f),
                radius = size.maxDimension * 0.78f,
            ),
        )
        val side = LOGO_SHARE * min(size.width, size.height)
        if (side <= 0f) return
        translate(left = (size.width - side) / 2f, top = (size.height - side) / 2f) {
            with(logo) { draw(Size(side, side), alpha = 0.94f, colorFilter = ColorFilter.tint(Color.White)) }
        }
    }
}
