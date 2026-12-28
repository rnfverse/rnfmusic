package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rnfverse.rnfmusic.ui.icon.GraphicEq
import com.rnfverse.rnfmusic.ui.icon.SimpIcons
import com.rnfverse.rnfmusic.ui.theme.typo
import org.jetbrains.compose.resources.stringResource
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.night_home_greeting
import rnfmusic.composeapp.generated.resources.night_home_greeting_plain
import rnfmusic.composeapp.generated.resources.night_home_mood
import rnfmusic.composeapp.generated.resources.night_home_tagline

private val NightAccent = Color(0xFFA9B1FF)

/**
 * The moonlit backdrop behind the top of Home at night: a deep blue fade, scattered stars with a few
 * sparkles, drifting clouds and a full moon with a glow. Everything is sized in dp from the top, so it
 * looks the same whatever the height of the shelf it sits behind. [topInset] is the height of the
 * chips row, which the moon sits just under.
 */
@Composable
fun NightSkyBackdrop(
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val w = size.width
        val reach = 620.dp.toPx().coerceAtMost(size.height)
        // The night itself, fading into the page.
        drawRect(
            Brush.verticalGradient(
                listOf(Color(0xFF02040B), Color(0xFF070C1B), Color.Transparent),
                startY = 0f,
                endY = reach,
            ),
            size = androidx.compose.ui.geometry.Size(w, reach),
        )
        // Stars.
        var seed = 20261220L
        fun next(): Float {
            seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
            return (seed % 10000L) / 10000f
        }
        repeat(90) {
            val x = next() * w
            val y = next() * 380.dp.toPx()
            val r = (0.5f + next() * 1.1f) * density
            drawCircle(Color.White.copy(alpha = 0.25f + next() * 0.7f), r, Offset(x, y))
        }
        // A few brighter four-point sparkles.
        listOf(
            Offset(w * 0.46f, topInset.toPx() + 6.dp.toPx()) to 9f,
            Offset(w * 0.12f, topInset.toPx() + 70.dp.toPx()) to 6f,
            Offset(w * 0.62f, topInset.toPx() + 118.dp.toPx()) to 7f,
            Offset(w * 0.93f, topInset.toPx() + 150.dp.toPx()) to 6f,
        ).forEach { (c, arm) ->
            val a = arm.dp.toPx()
            val line = Color.White.copy(alpha = 0.85f)
            drawLine(line, Offset(c.x - a, c.y), Offset(c.x + a, c.y), strokeWidth = 1.2f * density)
            drawLine(line, Offset(c.x, c.y - a), Offset(c.x, c.y + a), strokeWidth = 1.2f * density)
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.5f), Color.Transparent), center = c, radius = a * 1.6f), a * 1.6f, c)
        }
        // Clouds drifting from the moon to the lower left.
        listOf(
            Triple(Offset(w * 0.98f, topInset.toPx() + 150.dp.toPx()), 120.dp.toPx(), 0.26f),
            Triple(Offset(w * 0.80f, topInset.toPx() + 175.dp.toPx()), 110.dp.toPx(), 0.22f),
            Triple(Offset(w * 0.62f, topInset.toPx() + 195.dp.toPx()), 100.dp.toPx(), 0.18f),
            Triple(Offset(w * 0.42f, topInset.toPx() + 205.dp.toPx()), 90.dp.toPx(), 0.14f),
            Triple(Offset(w * 0.20f, topInset.toPx() + 215.dp.toPx()), 80.dp.toPx(), 0.10f),
            Triple(Offset(w * 0.30f, topInset.toPx() + 40.dp.toPx()), 70.dp.toPx(), 0.10f),
        ).forEach { (c, radius, alpha) ->
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFAAB3CC).copy(alpha = alpha), Color.Transparent), center = c, radius = radius),
                radius,
                c,
            )
        }
        // The moon: a glow, a lit disc, and soft darker seas.
        val moon = Offset(w - 78.dp.toPx(), topInset.toPx() + 40.dp.toPx())
        val r = 50.dp.toPx()
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFBFD0FF).copy(alpha = 0.38f), Color.Transparent), center = moon, radius = r * 2.6f),
            r * 2.6f,
            moon,
        )
        val disc = Path().apply { addOval(Rect(moon, r)) }
        clipPath(disc) {
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFF6F8FF), Color(0xFFD5DAEA), Color(0xFF9CA4BC)),
                    center = Offset(moon.x - r * 0.3f, moon.y - r * 0.3f),
                    radius = r * 1.5f,
                ),
                r,
                moon,
            )
            listOf(
                Triple(-0.30f, -0.10f, 0.30f),
                Triple(0.28f, 0.22f, 0.24f),
                Triple(0.05f, -0.50f, 0.17f),
                Triple(-0.12f, 0.50f, 0.19f),
                Triple(0.52f, -0.22f, 0.13f),
                Triple(-0.55f, 0.35f, 0.12f),
            ).forEach { (dx, dy, k) ->
                drawCircle(Color(0xFF7D86A0).copy(alpha = 0.32f), r * k, Offset(moon.x + dx * r, moon.y + dy * r))
            }
        }
    }
}

/** A crescent moon, drawn so it works on any background. */
@Composable
private fun Crescent(
    size: Dp,
    color: Color = Color.White,
) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val full = Path().apply { addOval(Rect(c, r)) }
        val bite = Path().apply { addOval(Rect(Offset(c.x + r * 0.5f, c.y - r * 0.22f), r * 0.85f)) }
        drawPath(Path.combine(PathOperation.Difference, full, bite), color)
        drawCircle(color, r * 0.1f, Offset(c.x + r * 0.62f, c.y - r * 0.55f))
    }
}

/**
 * The night greeting under Home's chips: "Good night, name", a line under it, and the "Night mood"
 * pill that opens the mood picker.
 */
@Composable
fun NightHomeHeader(
    name: String,
    onNightMood: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text =
                    if (name.isBlank()) {
                        stringResource(Res.string.night_home_greeting_plain)
                    } else {
                        stringResource(Res.string.night_home_greeting, name)
                    },
                style = typo().titleMedium,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Crescent(20.dp)
        }
        Text(
            text = stringResource(Res.string.night_home_tagline),
            style = typo().bodySmall,
            fontSize = 13.sp,
            color = NightAccent,
        )
        Spacer(Modifier.height(2.dp))
        val shape = RoundedCornerShape(24.dp)
        Row(
            modifier =
                Modifier
                    .clip(shape)
                    .background(Color.Black.copy(alpha = 0.35f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
                    .clickable(onClick = onNightMood)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Crescent(14.dp)
            Text(
                text = stringResource(Res.string.night_home_mood),
                style = typo().bodySmall,
                fontSize = 13.sp,
                color = Color.White,
            )
            Icon(
                imageVector = SimpIcons.GraphicEq,
                contentDescription = null,
                tint = NightAccent,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
