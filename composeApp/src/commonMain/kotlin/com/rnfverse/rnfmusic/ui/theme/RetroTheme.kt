package com.rnfverse.rnfmusic.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap

/**
 * The retro look of Home: warm tan paper, deep brown ink, amber and gold, like a record sleeve from the
 * seventies. It is chosen in Customize home screen, not in Settings -> Theme, and only dresses Home: the
 * Home screen is wrapped in this palette (see HomeLookScope), the rest of the app keeps its own theme.
 */
object RetroTheme {
    private val Ink = Color(0xFF2A1A0E)
    private val Cream = Color(0xFFFFEBC8)

    /** A light scheme (dark ink on tan paper); the immersive player screens still render dark. */
    val colorScheme: ColorScheme =
        lightColorScheme(
            primary = Color(0xFFD9962B),
            onPrimary = Ink,
            primaryContainer = Color(0xFFF6D28A),
            onPrimaryContainer = Color(0xFF3B2312),
            secondary = Color(0xFF5B3A1E),
            onSecondary = Cream,
            secondaryContainer = Color(0xFF3B2314),
            onSecondaryContainer = Cream,
            tertiary = Color(0xFF1B7FC4),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFBFE0F5),
            onTertiaryContainer = Color(0xFF0B2A40),
            background = Color(0xFFE2BA7A),
            onBackground = Ink,
            surface = Color(0xFFE2BA7A),
            onSurface = Ink,
            surfaceVariant = Color(0xFFCFA364),
            onSurfaceVariant = Color(0xFF4A3220),
            surfaceTint = Color(0xFFD9962B),
            surfaceBright = Color(0xFFF1D5A4),
            surfaceDim = Color(0xFFC79855),
            surfaceContainerLowest = Color(0xFFEFD2A0),
            surfaceContainerLow = Color(0xFFE8C68C),
            surfaceContainer = Color(0xFFE0BA7C),
            surfaceContainerHigh = Color(0xFFD8AF70),
            surfaceContainerHighest = Color(0xFFCFA263),
            outline = Color(0xFF7A5630),
            outlineVariant = Color(0xFFB78A4C),
            inverseSurface = Color(0xFF3B2314),
            inverseOnSurface = Cream,
        )
}

/**
 * Tan paper: a soft vertical fade with fine dark and light flecks, drawn from a fixed seed so it never
 * shimmers between frames. Built once per size ([drawWithCache]), so scrolling does not redraw it.
 */
@Composable
fun RetroPaper(modifier: Modifier = Modifier) {
    Box(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            var seed = 1975L
            fun next(): Float {
                seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
                return (seed % 10000L) / 10000f
            }
            val specks = ((w * h) / (density * density) / 80f).toInt().coerceIn(600, 6000)
            val dark = ArrayList<Offset>(specks)
            val light = ArrayList<Offset>(specks)
            repeat(specks) {
                val p = Offset(next() * w, next() * h)
                if (next() < 0.55f) dark.add(p) else light.add(p)
            }
            val base = Brush.verticalGradient(listOf(Color(0xFFE8C487), Color(0xFFE0B676), Color(0xFFD6A864)))
            val blotches =
                List(7) {
                    val c = Offset(next() * w, next() * h)
                    val r = (90f + next() * 160f) * density
                    val tint = if (next() < 0.5f) Color(0xFF9A6A2A).copy(alpha = 0.10f) else Color(0xFFFFF0CC).copy(alpha = 0.14f)
                    Triple(c, r, tint)
                }
            onDrawBehind {
                drawRect(base)
                blotches.forEach { (c, r, tint) ->
                    drawCircle(Brush.radialGradient(listOf(tint, Color.Transparent), center = c, radius = r), r, c)
                }
                drawPoints(dark, PointMode.Points, Color(0xFF8A5A22).copy(alpha = 0.20f), 1.6f * density, StrokeCap.Round)
                drawPoints(light, PointMode.Points, Color(0xFFFFE9BE).copy(alpha = 0.32f), 1.4f * density, StrokeCap.Round)
            }
        },
    )
}
