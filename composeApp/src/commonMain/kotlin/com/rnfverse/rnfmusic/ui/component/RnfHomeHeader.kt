package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import com.rnfverse.rnfmusic.ui.theme.HomeLook
import com.rnfverse.rnfmusic.ui.theme.LocalHomeLook
import com.rnfverse.rnfmusic.ui.theme.homeLookFrame
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rnfverse.rnfmusic.ui.icon.PlayArrow
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.screen.home.analytics.formatListeningTime
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.RnfHomeViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.rnf_logo
import rnfmusic.composeapp.generated.resources.rnf_tile_listening_today
import rnfmusic.composeapp.generated.resources.rnf_tile_tagline
import rnfmusic.composeapp.generated.resources.rnfmix_title

/**
 * The two glass tiles that sit under the mood chips on Home and in the Library: RnfMix (starts your
 * artists' mix) and Listening Today (your total, the change since yesterday, and the week as bars).
 * Both are see-through and take their colour from the app's accent, so they follow the theme.
 */
@Composable
fun RnfTilesRow(
    onOpenRnfMix: () -> Unit,
    onOpenAnalytics: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RnfHomeViewModel = koinViewModel(),
) {
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(24.dp)
    // Under the Retro or Night look of Home the tiles get that look's frame instead of the thin glass rim.
    val look = LocalHomeLook.current
    // Glass: a faint tint of the accent over whatever is behind, and a thin light edge that is brighter
    // at the top-left, like light catching the rim.
    val glass = Brush.linearGradient(listOf(accent.copy(alpha = 0.16f), accent.copy(alpha = 0.06f)))
    val rim = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.32f), accent.copy(alpha = 0.20f), Color.White.copy(alpha = 0.10f)))

    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // RnfMix
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .height(104.dp)
                .homeLookFrame(look, shape)
                .clip(shape)
                .background(glass)
                .then(if (look == HomeLook.DEFAULT) Modifier.border(1.dp, rim, shape) else Modifier)
                .clickable(onClick = onOpenRnfMix),
        ) {
            val compact = maxWidth < 176.dp
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Just the R, no black square behind it, painted in the accent colour.
                Image(
                    painterResource(Res.drawable.rnf_logo),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(accent),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(if (compact) 22.dp else 28.dp),
                )
                Spacer(Modifier.width(if (compact) 5.dp else 8.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text(
                        stringResource(Res.string.rnfmix_title),
                        style = typo().titleLarge,
                        color = onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 15.sp else 19.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        stringResource(Res.string.rnf_tile_tagline),
                        style = typo().bodySmall,
                        color = onSurface.copy(alpha = 0.72f),
                        fontSize = if (compact) 10.sp else 11.sp,
                        lineHeight = if (compact) 13.sp else 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(if (compact) 4.dp else 6.dp))
                Box(
                    Modifier
                        .size(if (compact) 30.dp else 36.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        RnfIcons.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp),
                    )
                }
            }
        }
        // Listening today
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .height(104.dp)
                .homeLookFrame(look, shape)
                .clip(shape)
                .background(glass)
                .then(if (look == HomeLook.DEFAULT) Modifier.border(1.dp, rim, shape) else Modifier)
                .clickable(onClick = onOpenAnalytics),
        ) {
            val compact = maxWidth < 176.dp
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (compact) 12.dp else 16.dp,
                        end = if (compact) 12.dp else 14.dp,
                        top = 12.dp,
                        bottom = 12.dp,
                    ),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    // Reserve space for the top-right 6-dot handle so the label never overlaps it.
                    Text(
                        stringResource(Res.string.rnf_tile_listening_today),
                        style = typo().bodyMedium,
                        color = onSurface.copy(alpha = 0.85f),
                        fontSize = if (compact) 11.5.sp else 13.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = if (compact) 18.dp else 20.dp),
                    )
                    Text(
                        formatListeningTime(summary.todaySeconds),
                        style = typo().titleLarge,
                        color = onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 20.sp else 25.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                summary.changePercent?.let { change ->
                    Text(
                        (if (change >= 0) "\u2191 +" else "\u2193 ") + change + "%",
                        style = typo().bodySmall,
                        fontSize = if (compact) 10.5.sp else 12.sp,
                        color = if (change >= 0) accent else Color(0xFFFF8A80),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
            // The six-dot handle in the corner.
            Canvas(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = if (compact) 10.dp else 14.dp)
                    .size(width = if (compact) 12.dp else 14.dp, height = if (compact) 18.dp else 20.dp),
            ) {
                val r = (if (compact) 1.7.dp else 2.dp).toPx()
                val step = (if (compact) 6.5.dp else 8.dp).toPx()
                for (col in 0..1) for (row in 0..2) {
                    drawCircle(onSurface.copy(alpha = 0.7f), r, Offset(r + col * step, r + row * step))
                }
            }
            // The week as bars, tallest on the day you listened most.
            Canvas(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = if (compact) 10.dp else 14.dp, bottom = 12.dp)
                    .size(width = if (compact) 46.dp else 62.dp, height = if (compact) 30.dp else 34.dp),
            ) {
                val bars = summary.weekSeconds
                val longest = (bars.maxOrNull() ?: 0L).coerceAtLeast(1L)
                val gap = size.width / bars.size
                val barStroke = (if (compact) 3.dp else 4.dp).toPx()
                bars.forEachIndexed { i, s ->
                    val h = size.height * (0.12f + 0.88f * s / longest)
                    val x = gap * i + gap / 2f
                    drawLine(
                        Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.35f))),
                        Offset(x, size.height - h),
                        Offset(x, size.height),
                        strokeWidth = barStroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

/** The Home header is just the two tiles now (the greeting lives in the top bar). */
@Composable
fun RnfHomeHeader(
    onOpenRnfMix: () -> Unit,
    onOpenAnalytics: () -> Unit,
) = RnfTilesRow(onOpenRnfMix, onOpenAnalytics)
