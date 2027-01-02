package com.rnfverse.rnfmusic.ui.component

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rnfverse.rnfmusic.ui.theme.RnfColors
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.NightModeViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.night_genre_chill
import rnfmusic.composeapp.generated.resources.night_genre_devotional
import rnfmusic.composeapp.generated.resources.night_genre_party
import rnfmusic.composeapp.generated.resources.night_genre_romantic
import rnfmusic.composeapp.generated.resources.night_genre_sad
import rnfmusic.composeapp.generated.resources.night_genre_sleep
import rnfmusic.composeapp.generated.resources.night_not_now
import rnfmusic.composeapp.generated.resources.night_play
import rnfmusic.composeapp.generated.resources.night_source_listened
import rnfmusic.composeapp.generated.resources.night_source_mix
import rnfmusic.composeapp.generated.resources.night_source_new
import rnfmusic.composeapp.generated.resources.night_source_title
import rnfmusic.composeapp.generated.resources.night_subtitle
import rnfmusic.composeapp.generated.resources.night_title
import rnfmusic.composeapp.generated.resources.rnf_home_good_night

/** Shown when the app opens at night: pick a mood, pick listened / new / mix, and it plays. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NightModeSheet(
    onDismiss: () -> Unit,
    viewModel: NightModeViewModel = koinViewModel(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var genre by remember { mutableStateOf<NightModeViewModel.Genre?>(null) }
    var source by remember { mutableStateOf(NightModeViewModel.Source.MIX) }
    val scope = rememberCoroutineScope()
    // Slides the whole panel away in one movement, then removes it.
    val close: () -> Unit = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF050505),
        contentColor = Color.White,
    ) {
        Box(Modifier.fillMaxWidth()) {
        NightSky(Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                stringResource(Res.string.rnf_home_good_night),
                style = typo().bodyLarge,
                color = Color.White.copy(alpha = 0.7f),
            )
            Text(
                stringResource(Res.string.night_title),
                style = typo().titleLarge,
                color = Color(0xFFEDEDED),
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(Res.string.night_subtitle),
                style = typo().bodyMedium,
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )

            NightModeViewModel.Genre.entries.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { g ->
                        Choice(
                            label = genreLabel(g),
                            selected = genre == g,
                            height = 64,
                            modifier = Modifier.weight(1f),
                        ) { genre = g }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            Text(
                stringResource(Res.string.night_source_title),
                style = typo().titleSmall,
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    NightModeViewModel.Source.MIX to stringResource(Res.string.night_source_mix),
                    NightModeViewModel.Source.LISTENED to stringResource(Res.string.night_source_listened),
                    NightModeViewModel.Source.NEW to stringResource(Res.string.night_source_new),
                ).forEach { (s, label) ->
                    Choice(label = label, selected = source == s, height = 56, modifier = Modifier.weight(1f)) { source = s }
                }
            }

            Spacer(Modifier.height(20.dp))
            val chosen = genre
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFC7C7C7), Color(0xFF6B6B6B))), alpha = if (chosen != null) 1f else 0.4f)
                    .clickable(enabled = chosen != null) {
                        if (chosen != null) {
                            viewModel.play(chosen, source)
                            close()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(Res.string.night_play), style = typo().titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
            }
            TextButton(onClick = close, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.night_not_now), color = Color.White.copy(alpha = 0.7f))
            }
            Spacer(Modifier.height(12.dp))
        }
        }
    }
}

@Composable
private fun genreLabel(genre: NightModeViewModel.Genre): String =
    stringResource(
        when (genre) {
            NightModeViewModel.Genre.DEVOTIONAL -> Res.string.night_genre_devotional
            NightModeViewModel.Genre.ROMANTIC -> Res.string.night_genre_romantic
            NightModeViewModel.Genre.SAD -> Res.string.night_genre_sad
            NightModeViewModel.Genre.CHILL -> Res.string.night_genre_chill
            NightModeViewModel.Genre.SLEEP -> Res.string.night_genre_sleep
            NightModeViewModel.Genre.PARTY -> Res.string.night_genre_party
        },
    )

@Composable
private fun Choice(
    label: String,
    selected: Boolean,
    height: Int,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .height(height.dp)
            .then(if (selected) Modifier.shadow(14.dp, shape, ambientColor = Color.White, spotColor = Color.White) else Modifier)
            .clip(shape)
            .background(if (selected) Color(0xFF151515) else Color(0xFF0E0E0E))
            .border(if (selected) 2.dp else 1.dp, if (selected) Color(0xFFEDEDED) else Color(0xFF3A3A3A), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = typo().titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            color = Color.White,
        )
    }
}

/** A starry night: scattered stars, a crescent moon with a soft glow, and dim clouds in the corners. */
@Composable
private fun NightSky(modifier: Modifier) {
    Canvas(modifier) {
        var seed = 20261108L
        fun next(): Float {
            seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
            return (seed % 10000L) / 10000f
        }
        repeat(70) {
            val x = next() * size.width
            val y = next() * size.height * 0.55f
            val r = (0.6f + next() * 1.5f) * density
            drawCircle(Color.White.copy(alpha = 0.25f + next() * 0.7f), r, Offset(x, y))
        }
        // dim clouds
        listOf(
            Triple(Offset(size.width * 0.02f, size.height * 0.98f), size.width * 0.36f, 0.16f),
            Triple(Offset(size.width * 0.98f, size.height * 0.98f), size.width * 0.34f, 0.14f),
            Triple(Offset(size.width * 0.96f, size.height * 0.22f), size.width * 0.3f, 0.12f),
            Triple(Offset(size.width * 0.04f, size.height * 0.05f), size.width * 0.22f, 0.1f),
        ).forEach { (c, radius, alpha) ->
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = alpha), Color.Transparent), center = c, radius = radius), radius, c)
        }
        // moon
        val moon = Offset(size.width * 0.84f, size.height * 0.085f)
        val radius = 30.dp.toPx()
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.2f), Color.Transparent), center = moon, radius = radius * 3f), radius * 3f, moon)
        drawCircle(Color(0xFFEDEDED), radius, moon)
        drawCircle(Color(0xFF050505), radius * 0.9f, Offset(moon.x - radius * 0.4f, moon.y - radius * 0.12f))
    }
}
