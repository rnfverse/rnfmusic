package com.rnfverse.rnfmusic.expect.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.rnfverse.domain.utils.Telemetry
import com.rnfverse.rnfmusic.extension.findActivity
import com.rnfverse.rnfmusic.recognition.Recognition
import com.rnfverse.rnfmusic.recognition.SongRecognizer
import com.rnfverse.rnfmusic.ui.component.RecognitionHistoryList
import com.rnfverse.rnfmusic.ui.component.rememberSurfaceDarkColors
import com.rnfverse.rnfmusic.ui.icon.ArrowBackIosNew
import com.rnfverse.rnfmusic.ui.icon.Close
import com.rnfverse.rnfmusic.ui.icon.CloudOff
import com.rnfverse.rnfmusic.ui.icon.GraphicEq
import com.rnfverse.rnfmusic.ui.icon.History
import com.rnfverse.rnfmusic.ui.icon.MicOff
import com.rnfverse.rnfmusic.ui.icon.MusicNote
import com.rnfverse.rnfmusic.ui.icon.MusicOff
import com.rnfverse.rnfmusic.ui.icon.Refresh
import com.rnfverse.rnfmusic.ui.icon.Replay
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.icon.Search
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.RecognitionHistoryViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.clear
import rnfmusic.composeapp.generated.resources.login_sync_open_settings
import rnfmusic.composeapp.generated.resources.recognize_allow_mic
import rnfmusic.composeapp.generated.resources.recognize_failed
import rnfmusic.composeapp.generated.resources.recognize_failed_hint
import rnfmusic.composeapp.generated.resources.recognize_find
import rnfmusic.composeapp.generated.resources.recognize_history
import rnfmusic.composeapp.generated.resources.recognize_identifying
import rnfmusic.composeapp.generated.resources.recognize_listen_again
import rnfmusic.composeapp.generated.resources.recognize_listening
import rnfmusic.composeapp.generated.resources.recognize_listening_hint
import rnfmusic.composeapp.generated.resources.recognize_mic_hint
import rnfmusic.composeapp.generated.resources.recognize_mic_needed
import rnfmusic.composeapp.generated.resources.recognize_no_match
import rnfmusic.composeapp.generated.resources.recognize_no_match_hint
import rnfmusic.composeapp.generated.resources.recognize_song
import rnfmusic.composeapp.generated.resources.recognize_try_again
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val RadarSize = 276.dp
private val CoreSize = 124.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
actual fun SongRecognitionSheet(
    onFind: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val localDensity = LocalDensity.current
    val colors = rememberSurfaceDarkColors()
    val accent = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    fun hasMic() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    var micGranted by remember { mutableStateOf(hasMic()) }
    var micBlocked by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var recognition by remember { mutableStateOf<Recognition>(Recognition.Listening) }
    var answeredAttempt by remember { mutableIntStateOf(-1) }
    var showHistory by remember { mutableStateOf(false) }
    val historyViewModel: RecognitionHistoryViewModel = koinViewModel()
    val history by historyViewModel.history.collectAsStateWithLifecycle()

    val micLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            micGranted = granted
            micBlocked = !granted && !context.findActivity().shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)
        }

    LifecycleResumeEffect(micGranted) {
        if (!micGranted && hasMic()) micGranted = true
        onPauseOrDispose { }
    }

    LaunchedEffect(micGranted, attempt, showHistory) {
        if (!micGranted || showHistory || answeredAttempt == attempt) return@LaunchedEffect
        recognition = Recognition.Listening
        Telemetry.event("feature", "name" to "song_recognition")
        val answer = SongRecognizer.recognize(onIdentifying = { recognition = Recognition.Identifying })
        recognition = answer
        answeredAttempt = attempt
        if (answer is Recognition.Found) historyViewModel.add(answer.title, answer.artist, answer.coverArt)
    }

    fun close(then: () -> Unit = {}) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            then()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        contentColor = Color.Transparent,
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        val statusTop = with(localDensity) { WindowInsets.statusBars.getTop(localDensity).toDp() }
        val foundCover = (recognition as? Recognition.Found)?.coverArt

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = statusTop)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(
                        Brush.verticalGradient(
                            0f to accent.copy(alpha = 0.28f),
                            0.42f to Color(0xFF100E16),
                            1f to Color(0xFF07060B),
                        ),
                    ),
        ) {
            // Full-bleed blurred album backdrop when a match is found.
            if (!showHistory && !foundCover.isNullOrBlank()) {
                AsyncImage(
                    model = foundCover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().blur(46.dp),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.45f),
                                0.55f to Color(0xFF0D0B12).copy(alpha = 0.78f),
                                1f to Color(0xFF07060B).copy(alpha = 0.96f),
                            ),
                        ),
                )
            } else if (!showHistory && recognition is Recognition.Listening) {
                ListeningAmbientAura(accent = accent, modifier = Modifier.fillMaxSize())
            }

            Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                // Handle pill
                Box(
                    modifier =
                        Modifier
                            .padding(top = 12.dp, bottom = 8.dp)
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.28f)),
                )

                // Floating glass header bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    if (showHistory) {
                        GlassCircleIcon(RnfIcons.ArrowBackIosNew) { showHistory = false }
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(if (showHistory) Res.string.recognize_history else Res.string.recognize_song),
                            style = typo().titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        if (!showHistory && micGranted && recognition is Recognition.Listening) {
                            Text(
                                text = "Listening for music nearby",
                                style = typo().labelSmall,
                                color = accent.copy(alpha = 0.95f),
                            )
                        }
                    }
                    if (!showHistory) {
                        GlassCircleIcon(RnfIcons.History) { showHistory = true }
                        Spacer(Modifier.width(12.dp))
                    } else if (history.isNotEmpty()) {
                        TextButton(onClick = { historyViewModel.clear() }) {
                            Text(text = stringResource(Res.string.clear), color = Color.White.copy(alpha = 0.9f))
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    GlassCircleIcon(RnfIcons.Close) { close() }
                }

                if (showHistory) {
                    RecognitionHistoryList(
                        songs = history,
                        colors = colors,
                        onFind = { query -> close { onFind(query) } },
                        onRemove = historyViewModel::remove,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val visualKey =
                            when {
                                !micGranted -> "mic"
                                recognition is Recognition.Found -> "found_${(recognition as Recognition.Found).title}"
                                recognition is Recognition.NoMatch -> "nomatch"
                                recognition is Recognition.Failed -> "failed"
                                recognition is Recognition.Identifying -> "identifying"
                                else -> "listening"
                            }
                        AnimatedContent(
                            targetState = visualKey,
                            transitionSpec = {
                                (fadeIn(tween(260)) + scaleIn(tween(280), initialScale = 0.92f)) togetherWith fadeOut(tween(180))
                            },
                            label = "recognizeState",
                        ) { _ ->
                            val state = recognition
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically),
                            ) {
                                when {
                                    !micGranted -> {
                                        SonarOrb(RnfIcons.MicOff, accent = accent, muted = true)
                                        StatusText(
                                            title = stringResource(Res.string.recognize_mic_needed),
                                            hint = stringResource(Res.string.recognize_mic_hint),
                                        )
                                        if (micBlocked) {
                                            PrimaryActionPill(stringResource(Res.string.login_sync_open_settings)) {
                                                context.openAppSettings()
                                            }
                                        } else {
                                            PrimaryActionPill(stringResource(Res.string.recognize_allow_mic)) {
                                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    }

                                    state is Recognition.Found -> {
                                        Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            shadowElevation = 24.dp,
                                            color = Color.White.copy(alpha = 0.08f),
                                            modifier =
                                                Modifier
                                                    .size(240.dp)
                                                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp)),
                                        ) {
                                            AsyncImage(
                                                model = state.coverArt,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "MATCH FOUND",
                                                style = typo().labelSmall,
                                                color = accent,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = state.title,
                                                style = typo().titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = state.artist,
                                                style = typo().bodyLarge,
                                                color = Color.White.copy(alpha = 0.78f),
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            PrimaryActionPill(
                                                text = stringResource(Res.string.recognize_find),
                                                icon = RnfIcons.Search,
                                                fullWidth = true,
                                            ) {
                                                val query = "${state.title} ${state.artist}".trim()
                                                close { onFind(query) }
                                            }
                                            FilledTonalButton(
                                                onClick = { attempt++ },
                                                shape = RoundedCornerShape(28.dp),
                                                colors =
                                                    ButtonDefaults.filledTonalButtonColors(
                                                        containerColor = Color.White.copy(alpha = 0.12f),
                                                        contentColor = Color.White,
                                                    ),
                                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                            ) {
                                                Icon(RnfIcons.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(stringResource(Res.string.recognize_listen_again), style = typo().titleSmall)
                                            }
                                        }
                                    }

                                    state is Recognition.NoMatch || state is Recognition.Failed -> {
                                        val noMatch = state is Recognition.NoMatch
                                        SonarOrb(
                                            icon = if (noMatch) RnfIcons.MusicOff else RnfIcons.CloudOff,
                                            accent = accent,
                                            muted = true,
                                        )
                                        StatusText(
                                            title = stringResource(if (noMatch) Res.string.recognize_no_match else Res.string.recognize_failed),
                                            hint = stringResource(if (noMatch) Res.string.recognize_no_match_hint else Res.string.recognize_failed_hint),
                                        )
                                        PrimaryActionPill(stringResource(Res.string.recognize_try_again), RnfIcons.Refresh) {
                                            attempt++
                                        }
                                    }

                                    else -> {
                                        val listening = state is Recognition.Listening
                                        SonarOrb(
                                            icon = if (listening) RnfIcons.GraphicEq else RnfIcons.MusicNote,
                                            accent = accent,
                                            listening = listening,
                                            identifying = !listening,
                                        )
                                        StatusText(
                                            title = stringResource(if (listening) Res.string.recognize_listening else Res.string.recognize_identifying),
                                            hint = if (listening) stringResource(Res.string.recognize_listening_hint) else "Matching audio fingerprint…",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassCircleIcon(
    icon: ImageVector,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier =
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ListeningAmbientAura(
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "aura")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
        label = "drift",
    )
    val phase = drift * 2f * PI.toFloat()
    Canvas(modifier) {
        val c1 = Offset(size.width * (0.5f + 0.18f * cos(phase)), size.height * (0.42f + 0.08f * sin(phase)))
        val c2 = Offset(size.width * (0.5f - 0.16f * sin(phase)), size.height * (0.56f + 0.06f * cos(phase)))
        drawCircle(
            brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.28f), Color.Transparent), center = c1, radius = size.width * 0.7f),
            radius = size.width * 0.7f,
            center = c1,
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFF8B5CF6).copy(alpha = 0.18f), Color.Transparent), center = c2, radius = size.width * 0.6f),
            radius = size.width * 0.6f,
            center = c2,
        )
    }
}

/** Shazam-style breathing core with 4 layered sonar rings and orbital waveform ticks. */
@Composable
private fun SonarOrb(
    icon: ImageVector,
    accent: Color,
    muted: Boolean = false,
    listening: Boolean = false,
    identifying: Boolean = false,
) {
    val infinite = rememberInfiniteTransition(label = "sonar")
    val wave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "wave",
    )
    val breathe by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe",
    )
    val coreScale = if (listening) breathe else if (identifying) (breathe * 0.99f) else 1f

    Box(Modifier.size(if (muted) 156.dp else RadarSize), contentAlignment = Alignment.Center) {
        if (listening || identifying) {
            Canvas(Modifier.size(RadarSize)) {
                val from = CoreSize.toPx() / 2f
                val to = size.minDimension / 2f - 4.dp.toPx()
                val ringCount = if (listening) 4 else 2
                for (k in 0 until ringCount) {
                    val p = (wave + k.toFloat() / ringCount) % 1f
                    val radius = from + (to - from) * p
                    drawCircle(
                        color = accent,
                        radius = radius,
                        alpha = (if (listening) 0.55f else 0.35f) * (1f - p),
                        style = Stroke(width = (3f - 1.5f * p).dp.toPx()),
                    )
                }
                // Orbital live waveform ticks around the core.
                if (listening) {
                    val tickCount = 36
                    val innerR = from + 10.dp.toPx()
                    for (i in 0 until tickCount) {
                        val angle = (i.toFloat() / tickCount) * 2f * PI.toFloat()
                        val amp = ((sin(wave * 2f * PI.toFloat() * 2f + i * 0.7f) + 1f) / 2f)
                        val len = 6.dp.toPx() + 14.dp.toPx() * amp
                        val start = Offset(center.x + innerR * cos(angle), center.y + innerR * sin(angle))
                        val end = Offset(center.x + (innerR + len) * cos(angle), center.y + (innerR + len) * sin(angle))
                        drawLine(
                            color = accent.copy(alpha = 0.35f + 0.55f * amp),
                            start = start,
                            end = end,
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
        Box(
            modifier =
                Modifier
                    .size(CoreSize)
                    .scale(coreScale)
                    .clip(CircleShape)
                    .background(
                        if (muted) {
                            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.06f)))
                        } else {
                            Brush.linearGradient(listOf(accent, Color(0xFF9333EA)))
                        },
                    ).border(1.25.dp, Color.White.copy(alpha = if (muted) 0.2f else 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(54.dp),
            )
        }
    }
}

@Composable
private fun StatusText(
    title: String,
    hint: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = typo().titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Text(
            text = hint,
            style = typo().bodyMedium,
            color = Color.White.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PrimaryActionPill(
    text: String,
    icon: ImageVector? = null,
    fullWidth: Boolean = false,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        modifier = (if (fullWidth) Modifier.fillMaxWidth() else Modifier).height(50.dp),
        contentPadding = if (icon != null) ButtonDefaults.ButtonWithIconContentPadding else ButtonDefaults.ContentPadding,
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = typo().titleSmall, fontWeight = FontWeight.SemiBold)
    }
}
