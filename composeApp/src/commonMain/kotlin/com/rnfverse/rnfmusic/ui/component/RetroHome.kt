package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rnfverse.domain.extension.now
import com.rnfverse.rnfmusic.ui.theme.typo
import org.jetbrains.compose.resources.stringResource
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.good_afternoon
import rnfmusic.composeapp.generated.resources.good_evening
import rnfmusic.composeapp.generated.resources.good_morning
import rnfmusic.composeapp.generated.resources.good_night
import rnfmusic.composeapp.generated.resources.retro_home_greeting
import rnfmusic.composeapp.generated.resources.retro_home_tagline

/**
 * A vinyl record half off the top-right corner of Home, behind the + and settings buttons: a soft
 * shadow, a black disc with fine grooves and a slow sheen, and an amber label. [topInset] is the
 * height of the chips row, which the record is centred against.
 */
@Composable
fun RetroVinyl(
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val r = 78.dp.toPx()
        val c = Offset(size.width - 58.dp.toPx(), topInset.toPx() * 0.55f + 14.dp.toPx())
        // Shadow on the paper.
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFF2A1A0E).copy(alpha = 0.38f), Color.Transparent),
                center = Offset(c.x + 5.dp.toPx(), c.y + 9.dp.toPx()),
                radius = r * 1.22f,
            ),
            r * 1.22f,
            Offset(c.x + 5.dp.toPx(), c.y + 9.dp.toPx()),
        )
        // The translucent rim, then the disc.
        drawCircle(Color.White.copy(alpha = 0.22f), r * 1.07f, c)
        drawCircle(Color(0xFF0D0B0A), r, c)
        // Grooves.
        for (i in 0..26) {
            val gr = r * (0.36f + i * 0.0235f)
            drawCircle(
                Color.White.copy(alpha = if (i % 5 == 0) 0.11f else 0.045f),
                gr,
                c,
                style = Stroke(width = 0.6.dp.toPx()),
            )
        }
        // The light catching the vinyl.
        drawCircle(
            Brush.sweepGradient(
                listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.17f),
                    Color.Transparent,
                    Color.Transparent,
                    Color.White.copy(alpha = 0.12f),
                    Color.Transparent,
                ),
                center = c,
            ),
            r,
            c,
        )
        // Label, its ring, the spindle hole.
        drawCircle(Brush.radialGradient(listOf(Color(0xFFF2B648), Color(0xFFD9922A)), center = c, radius = r * 0.36f), r * 0.34f, c)
        drawCircle(Color(0xFF9A5C12).copy(alpha = 0.7f), r * 0.27f, c, style = Stroke(width = 1.dp.toPx()))
        drawCircle(Color(0xFF2A1A0E), r * 0.045f, c)
    }
}

/** A small sun: a disc with eight rays, in the amber of the retro palette. */
@Composable
private fun RetroSun(size: Dp) {
    Canvas(Modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f
        val ray = Color(0xFFF2A81D)
        for (i in 0 until 8) {
            val a = (i * 45f) * (kotlin.math.PI.toFloat() / 180f)
            val dx = kotlin.math.cos(a)
            val dy = kotlin.math.sin(a)
            drawLine(
                ray,
                Offset(c.x + dx * r * 0.68f, c.y + dy * r * 0.68f),
                Offset(c.x + dx * r * 0.98f, c.y + dy * r * 0.98f),
                strokeWidth = r * 0.16f,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD667), Color(0xFFF2A81D)), center = c, radius = r * 0.6f), r * 0.5f, c)
    }
}

/**
 * The greeting under Home's chips: "Good Morning, name" with a sun, and a line beneath it. The words
 * follow the hour, like the greeting in the profile menu. It stops short of the vinyl on the right.
 */
@Composable
fun RetroHomeHeader(
    name: String,
    modifier: Modifier = Modifier,
) {
    val hour = remember { now().hour }
    val hello =
        stringResource(
            when (hour) {
                in 6..12 -> Res.string.good_morning
                in 13..17 -> Res.string.good_afternoon
                in 18..23 -> Res.string.good_evening
                else -> Res.string.good_night
            },
        )
    Column(
        modifier = modifier.fillMaxWidth().padding(start = 20.dp, end = 76.dp, top = 6.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (name.isBlank()) hello else stringResource(Res.string.retro_home_greeting, hello, name),
                style = typo().titleMedium,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            RetroSun(20.dp)
        }
        Text(
            text = stringResource(Res.string.retro_home_tagline),
            style = typo().bodySmall,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
