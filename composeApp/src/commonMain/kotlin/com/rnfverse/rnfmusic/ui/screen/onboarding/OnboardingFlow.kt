package com.rnfverse.rnfmusic.ui.screen.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rnfverse.rnfmusic.Platform
import com.rnfverse.rnfmusic.auth.AuthBridge
import com.rnfverse.rnfmusic.auth.OtpConfig
import com.rnfverse.rnfmusic.getPlatform
import com.rnfverse.rnfmusic.ui.icon.Favorite
import com.rnfverse.rnfmusic.ui.icon.FormatListBulleted
import com.rnfverse.rnfmusic.ui.icon.MusicNote
import com.rnfverse.rnfmusic.expect.ui.LoginSyncDialog
import com.rnfverse.rnfmusic.ui.icon.QrCodeScanner
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.theme.typo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import multiplatform.network.cmptoast.ToastGravity
import multiplatform.network.cmptoast.showToast
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.ic_google_g
import rnfmusic.composeapp.generated.resources.ic_youtube_music_wordmark
import rnfmusic.composeapp.generated.resources.ic_youtube_music_mono
import rnfmusic.composeapp.generated.resources.ic_onb_arrow_back
import rnfmusic.composeapp.generated.resources.ic_onb_arrow_forward
import rnfmusic.composeapp.generated.resources.ic_onb_eye
import rnfmusic.composeapp.generated.resources.ic_onb_eye_off
import rnfmusic.composeapp.generated.resources.ic_onb_lock
import rnfmusic.composeapp.generated.resources.ic_onb_mail
import rnfmusic.composeapp.generated.resources.onb_already
import rnfmusic.composeapp.generated.resources.onb_create_sub
import rnfmusic.composeapp.generated.resources.onb_dont_have
import rnfmusic.composeapp.generated.resources.onb_email
import rnfmusic.composeapp.generated.resources.onb_fill_all
import rnfmusic.composeapp.generated.resources.onb_forgot
import rnfmusic.composeapp.generated.resources.onb_get_started
import rnfmusic.composeapp.generated.resources.onb_google
import rnfmusic.composeapp.generated.resources.onb_hide
import rnfmusic.composeapp.generated.resources.onb_name
import rnfmusic.composeapp.generated.resources.onb_next
import rnfmusic.composeapp.generated.resources.onb_no_account
import rnfmusic.composeapp.generated.resources.onb_not_available
import rnfmusic.composeapp.generated.resources.onb_or
import rnfmusic.composeapp.generated.resources.onb_p1_text
import rnfmusic.composeapp.generated.resources.onb_p1_title
import rnfmusic.composeapp.generated.resources.onb_p2_text
import rnfmusic.composeapp.generated.resources.onb_p2_title
import rnfmusic.composeapp.generated.resources.onb_p3_text
import rnfmusic.composeapp.generated.resources.onb_p3_title
import rnfmusic.composeapp.generated.resources.onb_password
import rnfmusic.composeapp.generated.resources.onb_reset_sent
import rnfmusic.composeapp.generated.resources.onb_show
import rnfmusic.composeapp.generated.resources.onb_sign_in
import rnfmusic.composeapp.generated.resources.onb_sign_up
import rnfmusic.composeapp.generated.resources.onb_skip
import rnfmusic.composeapp.generated.resources.onb_tagline
import rnfmusic.composeapp.generated.resources.onb_welcome_back
import rnfmusic.composeapp.generated.resources.rnf_logo
import kotlin.math.PI
import kotlin.math.sin

// Editorial vinyl-studio palette: Warm Obsidian × Electric Coral × Crisp Alabaster
private val Ink = Color(0xFF0A0A0C)
private val SheetSurface = Color(0xFF131318)
private val FieldSurface = Color(0xFF1B1B23)
private val Alabaster = Color(0xFFF5F3EE)
private val MutedText = Color(0xFFABA8A0)
private val Coral = Color(0xFFFF4D2E)
private val Amber = Color(0xFFFF9E2C)
private val Hairline = Color.White.copy(alpha = 0.12f)
private val ConnectRed = Color(0xFFE53935)
private val ConnectRedBrush = Brush.horizontalGradient(listOf(ConnectRed, Color(0xFFFF1744)))
private val OtpGreen = Color(0xFF22C55E)
private val OtpRed = Color(0xFFEF4444)

private enum class Step { Splash, Intro1, Intro2, Intro3, SignIn, SignUp, ForgotEmail, ForgotCode, ForgotNewPassword, Connect }

/**
 * Shown once, the first time the app opens. Editorial vinyl-studio visual language:
 * bold left-aligned typography, spinning vinyl grooves, animated studio waveforms,
 * and crisp bottom-sheet auth cards.
 */
@Composable
fun OnboardingFlow(
    startAtSignIn: Boolean = false,
    onFinished: (connectYouTube: Boolean) -> Unit,
) {
    var step by remember { mutableStateOf(if (startAtSignIn) Step.SignIn else Step.Splash) }
    var recoveryEmail by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        if (!startAtSignIn) {
            delay(1900)
            if (step == Step.Splash) step = Step.Intro1
        }
    }
    Box(Modifier.fillMaxSize().background(Ink)) {
        // Subtle architectural studio grid + corner vinyl grooves + warm editorial light leak.
        EditorialBackdrop()
        val desktop = getPlatform() == Platform.Desktop
        val panelShape = RoundedCornerShape(32.dp)
        val contentSlot: @Composable () -> Unit = {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn(tween(320)) + slideInHorizontally(tween(340)) { it / 5 }) togetherWith
                        (fadeOut(tween(220)) + slideOutHorizontally(tween(260)) { -it / 6 })
                },
                label = "onboardingEditorial",
            ) { s ->
                when (s) {
                    Step.Splash -> SplashPage()
                    Step.Intro1 ->
                        IntroPage(
                            index = 0,
                            tag = "01  /  SOUND",
                            title = stringResource(Res.string.onb_p1_title),
                            text = stringResource(Res.string.onb_p1_text),
                            last = false,
                            onSkip = { step = Step.Connect },
                            onNext = { step = Step.Intro2 },
                        ) { VinylArt() }
                    Step.Intro2 ->
                        IntroPage(
                            index = 1,
                            tag = "02  /  CURATE",
                            title = stringResource(Res.string.onb_p2_title),
                            text = stringResource(Res.string.onb_p2_text),
                            last = false,
                            onSkip = { step = Step.Connect },
                            onNext = { step = Step.Intro3 },
                        ) { StudioBarsArt() }
                    Step.Intro3 ->
                        IntroPage(
                            index = 2,
                            tag = "03  /  SYNC",
                            title = stringResource(Res.string.onb_p3_title),
                            text = stringResource(Res.string.onb_p3_text),
                            last = true,
                            onSkip = { step = Step.Connect },
                            onNext = { step = Step.SignIn },
                        ) { SyncDeckArt() }
                    Step.SignIn ->
                        AuthPage(
                            signUp = false,
                            onSwitch = { step = Step.SignUp },
                            onBack = { step = Step.Intro3 },
                            onForgot = { prefill ->
                                recoveryEmail = prefill
                                step = Step.ForgotEmail
                            },
                            onDone = { step = Step.Connect },
                            onPhoneSignedIn = { onFinished(false) },
                        )
                    Step.SignUp ->
                        AuthPage(
                            signUp = true,
                            onSwitch = { step = Step.SignIn },
                            onBack = { step = Step.SignIn },
                            onForgot = {},
                            onDone = { step = Step.Connect },
                            onPhoneSignedIn = { onFinished(false) },
                        )
                    Step.ForgotEmail ->
                        ForgotEmailPage(
                            initialEmail = recoveryEmail,
                            onBack = { step = Step.SignIn },
                            onSent = { sentTo ->
                                recoveryEmail = sentTo
                                step = Step.ForgotCode
                            },
                        )
                    Step.ForgotCode ->
                        ForgotCodePage(
                            email = recoveryEmail,
                            onBack = { step = Step.ForgotEmail },
                            onVerified = { step = Step.ForgotNewPassword },
                        )
                    Step.ForgotNewPassword ->
                        ForgotNewPasswordPage(
                            onDone = {
                                AuthBridge.refresh()
                                step = Step.Connect
                            },
                        )
                    Step.Connect -> ConnectPage(onFinished)
                }
            }
        }
        if (desktop) {
            // Wide two-pane desktop onboarding & login shell tailored for landscape monitors.
            Row(
                Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp, vertical = 24.dp)
                    .widthIn(max = 980.dp)
                    .heightIn(max = 680.dp)
                    .fillMaxSize()
                    .clip(panelShape)
                    .background(Ink.copy(alpha = 0.94f))
                    .border(1.dp, Hairline, panelShape),
            ) {
                DesktopOnboardingBrandPane(
                    step = step,
                    modifier = Modifier.weight(0.95f).fillMaxHeight(),
                )
                Box(Modifier.width(1.dp).fillMaxHeight().background(Hairline))
                Box(
                    Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .background(Ink),
                ) {
                    contentSlot()
                }
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                contentSlot()
            }
        }
    }
}

@Composable
private fun EditorialBackdrop() {
    val motion = rememberInfiniteTransition(label = "bgLeak")
    val drift by motion.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "leakDrift")
    Canvas(Modifier.fillMaxSize()) {
        val grid = 56.dp.toPx()
        var x = grid
        while (x < size.width) {
            drawLine(Color.White.copy(alpha = 0.03f), Offset(x, 0f), Offset(x, size.height), 1f)
            x += grid
        }
        var y = grid
        while (y < size.height) {
            drawLine(Color.White.copy(alpha = 0.03f), Offset(0f, y), Offset(size.width, y), 1f)
            y += grid
        }
        // Subtle corner vinyl grooves
        val grooveCenter = Offset(size.width * 1.04f, size.height * 0.06f)
        for (i in 1..6) {
            drawCircle(
                color = Color.White.copy(alpha = 0.045f - i * 0.005f),
                radius = size.minDimension * (0.20f + i * 0.085f),
                center = grooveCenter,
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        // Warm coral editorial light leak (subtle, top-right & bottom-left)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Coral.copy(alpha = 0.22f + 0.06f * drift), Color.Transparent),
                center = Offset(size.width * (0.85f - 0.12f * drift), size.height * 0.14f),
                radius = size.minDimension * 0.9f,
            ),
            radius = size.minDimension * 0.9f,
            center = Offset(size.width * (0.85f - 0.12f * drift), size.height * 0.14f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Amber.copy(alpha = 0.10f + 0.04f * (1f - drift)), Color.Transparent),
                center = Offset(size.width * 0.08f, size.height * (0.82f + 0.06f * drift)),
                radius = size.minDimension * 0.72f,
            ),
            radius = size.minDimension * 0.72f,
            center = Offset(size.width * 0.08f, size.height * (0.82f + 0.06f * drift)),
        )
    }
}

@Composable
private fun SplashPage() {
    val progress = remember { Animatable(0f) }
    val spin = rememberInfiniteTransition(label = "splashVinyl")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart), label = "vinylAngle")
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(1800, easing = LinearEasing)) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("EDITION 01", color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.4.sp)
            Box(Modifier.size(8.dp).clip(CircleShape).background(Coral))
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(216.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = angle }) {
                    val c = center
                    val r = size.minDimension / 2f
                    drawCircle(Color(0xFF14141A), r)
                    drawCircle(Color.White.copy(alpha = 0.08f), r, style = Stroke(1.2.dp.toPx()))
                    for (i in 1..7) {
                        drawCircle(Color.White.copy(alpha = 0.055f), r * (0.48f + i * 0.065f), style = Stroke(1.dp.toPx()))
                    }
                    // Specular vinyl sheen wedges
                    drawArc(
                        brush = Brush.sweepGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent)),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = r * 0.42f),
                    )
                }
                // Center record label in Coral with R emblem
                Box(
                    Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Coral, Amber)))
                        .border(2.dp, Alabaster, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(Res.drawable.rnf_logo),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Ink),
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
            Spacer(Modifier.height(34.dp))
            Text(
                "RNFMUSIC",
                color = Alabaster,
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 5.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.onb_tagline).uppercase(),
                color = MutedText,
                fontSize = 11.sp,
                letterSpacing = 2.2.sp,
                textAlign = TextAlign.Center,
            )
        }
        Column(Modifier.fillMaxWidth().padding(bottom = 32.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TUNING STUDIO", color = MutedText, fontSize = 10.sp, letterSpacing = 2.sp)
                Text("${(progress.value * 100).toInt()}%", color = Alabaster, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(Color.White.copy(alpha = 0.14f))) {
                Box(Modifier.fillMaxWidth(progress.value).height(2.dp).background(Brush.horizontalGradient(listOf(Coral, Amber))))
            }
        }
    }
}

@Composable
private fun IntroPage(
    index: Int,
    tag: String,
    title: String,
    text: String,
    last: Boolean,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    art: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp)) {
        // Editorial top strip
        Row(
            Modifier.fillMaxWidth().height(56.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Hairline, RoundedCornerShape(100.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(tag, color = Coral, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
            }
            if (!last) {
                Text(
                    stringResource(Res.string.onb_skip).uppercase(),
                    color = MutedText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.8.sp,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onSkip).padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }

        // Large editorial hero canvas
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            art()
        }

        // Left-aligned oversized poster headline & copy
        Box(Modifier.width(36.dp).height(3.dp).background(Coral))
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            color = Alabaster,
            fontSize = 36.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = text,
            color = MutedText,
            style = typo().bodyLarge,
            lineHeight = 22.sp,
            modifier = Modifier.padding(end = 20.dp),
        )
        Spacer(Modifier.height(28.dp))

        // Horizontal progress track + high-contrast Alabaster CTA pill
        Row(
            Modifier.fillMaxWidth().padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { i ->
                    val w by animateDpAsState(if (i == index) 28.dp else 8.dp, spring(dampingRatio = 0.7f), label = "bar$i")
                    Box(
                        Modifier
                            .size(width = w, height = 5.dp)
                            .clip(CircleShape)
                            .background(if (i == index) Coral else Color.White.copy(alpha = 0.2f)),
                    )
                }
            }
            Row(
                Modifier
                    .height(54.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(Alabaster)
                    .clickable(onClick = onNext)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    stringResource(if (last) Res.string.onb_get_started else Res.string.onb_next),
                    color = Ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                Icon(
                    painterResource(Res.drawable.ic_onb_arrow_forward),
                    contentDescription = null,
                    tint = Ink,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Hero 1: A spinning vinyl disc sliding halfway out of an alabaster-bordered record sleeve. */
@Composable
private fun VinylArt() {
    val motion = rememberInfiniteTransition(label = "vinylArt")
    val rot by motion.animateFloat(0f, 360f, infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart), label = "discRot")
    val slide by motion.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse), label = "discSlide")
    Box(Modifier.fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
        // Spinning vinyl peeking right
        Box(
            Modifier
                .offset(x = (54 + 14 * slide).dp)
                .size(210.dp)
                .graphicsLayer { rotationZ = rot },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(Color(0xFF17171F), r)
                drawCircle(Coral.copy(alpha = 0.25f), r, style = Stroke(1.5.dp.toPx()))
                for (i in 1..6) {
                    drawCircle(Color.White.copy(alpha = 0.06f), r * (0.45f + i * 0.08f), style = Stroke(1.dp.toPx()))
                }
                drawCircle(Coral, r * 0.30f)
                drawCircle(Ink, r * 0.08f)
            }
        }
        // Record sleeve in front
        Box(
            Modifier
                .offset(x = (-42).dp)
                .size(214.dp)
                .graphicsLayer { rotationZ = -3.5f }
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF201616), Coral.copy(alpha = 0.9f))))
                .border(1.5.dp, Alabaster.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                .padding(18.dp),
        ) {
            Text("HI-FI\nAUDIO", color = Alabaster, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp, lineHeight = 14.sp)
            Image(
                painterResource(Res.drawable.rnf_logo),
                contentDescription = null,
                colorFilter = ColorFilter.tint(Alabaster),
                modifier = Modifier.size(92.dp).align(Alignment.Center),
            )
            Text("RNF • 2026", color = Alabaster.copy(alpha = 0.85f), fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.align(Alignment.BottomStart))
        }
    }
}

/** Hero 2: Animated 9-bar studio equalizer with crisp floating icon badges. */
@Composable
private fun StudioBarsArt() {
    val motion = rememberInfiniteTransition(label = "eqBars")
    val phase by motion.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "eqPhase")
    val floatY by motion.animateFloat(-7f, 7f, infiniteRepeatable(tween(2500, easing = LinearEasing), RepeatMode.Reverse), label = "eqFloat")

    Box(Modifier.fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth(0.92f)
                .height(210.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(SheetSurface)
                .border(1.dp, Hairline, RoundedCornerShape(26.dp))
                .padding(horizontal = 24.dp, vertical = 22.dp),
        ) {
            Text("LIVE SPECTRUM", color = MutedText, fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.align(Alignment.TopStart))
            Box(Modifier.size(8.dp).clip(CircleShape).background(Coral).align(Alignment.TopEnd))
            Row(
                Modifier.fillMaxSize().padding(top = 26.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                val weights = listOf(0.42f, 0.72f, 0.56f, 0.94f, 0.68f, 0.86f, 0.50f, 0.78f, 0.44f)
                weights.forEachIndexed { i, base ->
                    val wave = 0.5f + 0.5f * sin(phase + i * 0.75f)
                    val hFrac = (0.22f + base * 0.52f + wave * 0.24f).coerceIn(0.2f, 1f)
                    val barColor =
                        when {
                            i == 3 || i == 5 -> Coral
                            i == 1 || i == 7 -> Amber
                            else -> Alabaster.copy(alpha = 0.85f)
                        }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(hFrac)
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(barColor),
                    )
                }
            }
        }
        // Floating editorial badges
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset(x = 12.dp, y = (12 + floatY).dp)
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Coral)
                .border(1.5.dp, Alabaster, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(RnfIcons.MusicNote, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp)) }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-10).dp, y = (-12 - floatY).dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Alabaster)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(RnfIcons.Favorite, contentDescription = null, tint = Coral, modifier = Modifier.size(18.dp))
                Icon(RnfIcons.FormatListBulleted, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Hero 3: Twin tilted device cards linked by an animated dashed sync pulse. */
@Composable
private fun SyncDeckArt() {
    val motion = rememberInfiniteTransition(label = "syncArt")
    val pulse by motion.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "syncPulse")
    Box(Modifier.fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val left = Offset(size.width * 0.28f, size.height * 0.50f)
            val right = Offset(size.width * 0.72f, size.height * 0.50f)
            drawLine(
                color = Color.White.copy(alpha = 0.25f),
                start = left,
                end = right,
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), -pulse * 44f),
            )
            val dotX = left.x + (right.x - left.x) * pulse
            drawCircle(Coral, radius = 6.dp.toPx(), center = Offset(dotX, left.y))
        }
        // Left card: Phone deck
        Column(
            Modifier
                .offset(x = (-78).dp, y = (-12).dp)
                .graphicsLayer { rotationZ = -6f }
                .size(width = 112.dp, height = 166.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(SheetSurface)
                .border(1.5.dp, Alabaster.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("MOBILE", color = Coral, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
            Image(painterResource(Res.drawable.rnf_logo), contentDescription = null, colorFilter = ColorFilter.tint(Alabaster), modifier = Modifier.size(48.dp).align(Alignment.CenterHorizontally))
            Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Coral))
        }
        // Right card: Cloud deck
        Column(
            Modifier
                .offset(x = 78.dp, y = 14.dp)
                .graphicsLayer { rotationZ = 6f }
                .size(width = 112.dp, height = 166.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Alabaster)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("CLOUD", color = Ink, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
            Image(painterResource(Res.drawable.rnf_logo), contentDescription = null, colorFilter = ColorFilter.tint(Coral), modifier = Modifier.size(48.dp).align(Alignment.CenterHorizontally))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(Ink))
                Box(Modifier.weight(0.5f).height(6.dp).clip(CircleShape).background(Coral))
            }
        }
    }
}

@Composable
private fun DesktopOnboardingBrandPane(
    step: Step,
    modifier: Modifier = Modifier,
) {
    val spin = rememberInfiniteTransition(label = "desktopVinyl")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(6400, easing = LinearEasing), RepeatMode.Restart), label = "desktopAngle")
    val subtitle =
        when (step) {
            Step.Splash, Step.Intro1 -> "Studio-grade streaming, synced lyrics, and animated artwork built for desktop."
            Step.Intro2 -> "Curate playlists, explore RnfMixes, and keep every favorite effortlessly organized."
            Step.Intro3 -> "One scan from your phone brings your accounts, settings, and library straight over."
            Step.SignIn, Step.SignUp -> "Sign in with email, Google, or scan with your phone for instant full sync."
            Step.ForgotEmail, Step.ForgotCode, Step.ForgotNewPassword -> "Verify your email once and get right back into your listening studio."
            Step.Connect -> "Link YouTube Music anytime to unlock your full personalized home and playlists."
        }
    Column(
        modifier =
            modifier
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF17131A), Color(0xFF0E0E13), Color(0xFF1D1111)),
                    ),
                ).padding(40.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Coral))
            Text("RNFMUSIC DESKTOP", color = Alabaster, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.6.sp)
        }
        Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Box(Modifier.size(164.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = angle }) {
                    val r = size.minDimension / 2f
                    drawCircle(Color(0xFF14141A), r)
                    drawCircle(Color.White.copy(alpha = 0.09f), r, style = Stroke(1.4.dp.toPx()))
                    for (i in 1..6) {
                        drawCircle(Color.White.copy(alpha = 0.06f), r * (0.44f + i * 0.08f), style = Stroke(1.dp.toPx()))
                    }
                }
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Coral, Amber)))
                        .border(2.dp, Alabaster, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(Res.drawable.rnf_logo),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Ink),
                        modifier = Modifier.size(38.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Your music.\nUncompromised.",
                    color = Alabaster,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.8).sp,
                )
                Text(
                    subtitle,
                    color = MutedText,
                    style = typo().bodyMedium,
                    lineHeight = 22.sp,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("Sync", "Lyrics", "Lossless").forEach { chip ->
                Box(
                    Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(1.dp, Hairline, RoundedCornerShape(100.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(chip, color = Alabaster.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AuthPage(
    signUp: Boolean,
    onSwitch: () -> Unit,
    onBack: () -> Unit,
    onForgot: (String) -> Unit,
    onDone: () -> Unit,
    onPhoneSignedIn: () -> Unit = onDone,
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val fillAll = stringResource(Res.string.onb_fill_all)
    val notAvailable = stringResource(Res.string.onb_not_available)
    val resetSent = stringResource(Res.string.onb_reset_sent)
    val noAnswer = "No answer. Check your internet and try again."

    fun submit() {
        if (busy) return
        if (email.isBlank() || password.isBlank() || (signUp && name.isBlank())) {
            error = fillAll
            return
        }
        val provider = AuthBridge.provider
        if (provider == null) {
            error = notAvailable
            return
        }
        busy = true
        error = null
        scope.launch {
            val answer =
                withTimeoutOrNull(25_000) {
                    (if (signUp) provider.signUp(name.trim(), email.trim(), password) else provider.signIn(email.trim(), password)).orEmpty()
                }
            val problem = if (answer == null) noAnswer else answer.ifEmpty { null }
            busy = false
            if (problem == null) {
                AuthBridge.refresh()
                onDone()
            } else {
                error = problem
            }
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        // Editorial upper header
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Hairline, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(Res.drawable.ic_onb_arrow_back), contentDescription = null, tint = Alabaster, modifier = Modifier.size(20.dp))
            }
            Text("RNFMUSIC", color = Alabaster, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Spacer(Modifier.size(40.dp))
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 14.dp)) {
            Box(Modifier.width(30.dp).height(3.dp).background(Coral))
            Spacer(Modifier.height(12.dp))
            Text(
                if (signUp) "Join RnfMusic." else stringResource(Res.string.onb_welcome_back),
                color = Alabaster,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.6).sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (signUp) stringResource(Res.string.onb_create_sub) else "Sign in to restore your mixes, library, and settings.",
                color = MutedText,
                style = typo().bodyMedium,
            )
        }
        Spacer(Modifier.weight(1f))

        // Rounded editorial bottom sheet
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(SheetSurface)
                .border(1.dp, Hairline, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (signUp) {
                Field(name, { name = it }, stringResource(Res.string.onb_name), leading = null)
                Spacer(Modifier.height(12.dp))
            }
            Field(email, { email = it }, stringResource(Res.string.onb_email), leading = painterResource(Res.drawable.ic_onb_mail), keyboard = KeyboardType.Email)
            Spacer(Modifier.height(12.dp))
            Field(
                password,
                { password = it },
                stringResource(Res.string.onb_password),
                leading = painterResource(Res.drawable.ic_onb_lock),
                keyboard = KeyboardType.Password,
                visual = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                imeAction = ImeAction.Done,
                onDone = { submit() },
                trailing = {
                    Icon(
                        painterResource(if (showPassword) Res.drawable.ic_onb_eye else Res.drawable.ic_onb_eye_off),
                        contentDescription = stringResource(if (showPassword) Res.string.onb_hide else Res.string.onb_show),
                        tint = MutedText,
                        modifier = Modifier.clip(CircleShape).clickable { showPassword = !showPassword }.padding(10.dp).size(20.dp),
                    )
                },
            )
            if (!signUp) {
                Text(
                    stringResource(Res.string.onb_forgot),
                    color = Coral,
                    style = typo().bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.End).clickable(enabled = !busy) {
                        val provider = AuthBridge.provider
                        if (email.isBlank() && OtpConfig.URL.isEmpty()) {
                            error = fillAll
                        } else if (provider == null) {
                            error = notAvailable
                        } else if (OtpConfig.URL.isNotEmpty()) {
                            onForgot(email.trim())
                        } else {
                            scope.launch { error = provider.resetPassword(email.trim()) ?: resetSent }
                        }
                    }.padding(vertical = 10.dp),
                )
            } else {
                Spacer(Modifier.height(8.dp))
            }
            error?.let {
                Text(it, color = Color(0xFFFF8A80), style = typo().bodySmall, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.height(12.dp))
            if (busy) {
                Box(Modifier.fillMaxWidth().height(54.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Coral) }
            } else {
                PrimaryPillButton(stringResource(if (signUp) Res.string.onb_sign_up else Res.string.onb_sign_in), onClick = { submit() }, arrow = true)
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(Hairline))
                Text(stringResource(Res.string.onb_or), color = MutedText, modifier = Modifier.padding(horizontal = 12.dp), style = typo().bodySmall)
                Box(Modifier.weight(1f).height(1.dp).background(Hairline))
            }
            val google = AuthBridge.provider?.takeIf { it.supportsGoogle }
            if (google != null) {
                SocialButton(
                    icon = { Image(painterResource(Res.drawable.ic_google_g), contentDescription = null, modifier = Modifier.size(20.dp)) },
                    label = stringResource(Res.string.onb_google),
                ) {
                    if (!busy) {
                        busy = true
                        error = null
                        scope.launch {
                            val answer = withTimeoutOrNull(35_000) { google.signInWithGoogle().orEmpty() }
                            val problem = if (answer == null) noAnswer else answer.ifEmpty { null }
                            busy = false
                            if (problem == null) {
                                AuthBridge.refresh()
                                onDone()
                            } else {
                                error = problem
                            }
                        }
                    }
                }
            }
            if (com.rnfverse.rnfmusic.getPlatform() == com.rnfverse.rnfmusic.Platform.Desktop) {
                var showPhoneQr by remember { mutableStateOf(false) }
                if (google != null) Spacer(Modifier.height(10.dp))
                SocialButton(
                    icon = {
                        Icon(
                            com.rnfverse.rnfmusic.ui.icon.RnfIcons.QrCodeScanner,
                            contentDescription = null,
                            tint = Alabaster,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    label = "Sign in with phone",
                ) {
                    showPhoneQr = true
                }
                if (showPhoneQr) {
                    com.rnfverse.rnfmusic.expect.ui.LoginSyncDialog(
                        onDismiss = {
                            showPhoneQr = false
                            AuthBridge.refresh()
                        },
                        onComplete = {
                            showPhoneQr = false
                            AuthBridge.refresh()
                            onPhoneSignedIn()
                        },
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (signUp) Res.string.onb_already else Res.string.onb_dont_have) + " ", color = MutedText, style = typo().bodyMedium)
                Text(
                    stringResource(if (signUp) Res.string.onb_sign_in else Res.string.onb_sign_up),
                    color = Coral,
                    fontWeight = FontWeight.Bold,
                    style = typo().bodyMedium,
                    modifier = Modifier.clickable(onClick = onSwitch),
                )
            }
            TextButton(onClick = onDone) { Text(stringResource(Res.string.onb_no_account), color = MutedText, style = typo().bodySmall) }
        }
    }
}

@Composable
private fun ForgotEmailPage(
    initialEmail: String,
    onBack: () -> Unit,
    onSent: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf(initialEmail) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun sendCode() {
        val clean = email.trim()
        if (!clean.contains('@') || busy) {
            if (!clean.contains('@')) error = "Enter a valid email address."
            return
        }
        val provider = AuthBridge.provider
        if (provider == null) {
            error = "Codes are not available here."
            return
        }
        busy = true
        error = null
        scope.launch {
            val answer = withTimeoutOrNull(30_000) { provider.sendOtp(clean).orEmpty() }
            val problem = if (answer == null) "Could not reach the code service. Try again." else answer.ifEmpty { null }
            busy = false
            if (problem == null) onSent(clean) else error = problem
        }
    }

    SheetShell(tag = "RECOVERY  /  01", title = "Forgot password.", subtitle = "Enter your email address and we'll send a 6-digit verification code.", onBack = onBack) {
        Field(
            value = email,
            onChange = {
                email = it
                error = null
            },
            placeholder = stringResource(Res.string.onb_email),
            leading = painterResource(Res.drawable.ic_onb_mail),
            keyboard = KeyboardType.Email,
            imeAction = ImeAction.Done,
            onDone = { sendCode() },
        )
        error?.let {
            Text(it, color = OtpRed, style = typo().bodySmall, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
        }
        Spacer(Modifier.height(22.dp))
        if (busy) {
            Box(Modifier.fillMaxWidth().height(54.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Coral) }
        } else {
            PrimaryPillButton("Send code", onClick = { sendCode() }, arrow = true)
        }
    }
}

private enum class OtpVisualState { IDLE, CHECKING, SUCCESS, ERROR }

@Composable
private fun ForgotCodePage(
    email: String,
    onBack: () -> Unit,
    onVerified: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    var code by remember { mutableStateOf("") }
    var state by remember { mutableStateOf(OtpVisualState.IDLE) }
    var greenLitCount by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var resendCooldown by remember { mutableIntStateOf(60) }
    val shake = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(200)
        runCatching { focusRequester.requestFocus() }
    }
    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000)
            resendCooldown--
        }
    }

    fun verify(entered: String) {
        if (state == OtpVisualState.CHECKING || state == OtpVisualState.SUCCESS) return
        val provider = AuthBridge.provider
        if (provider == null) {
            error = "Codes are not available here."
            state = OtpVisualState.ERROR
            return
        }
        state = OtpVisualState.CHECKING
        error = null
        scope.launch {
            val answer = withTimeoutOrNull(30_000) { provider.signInWithOtp(email, entered).orEmpty() }
            val problem = if (answer == null) "Could not verify right now. Try again." else answer.ifEmpty { null }
            if (problem == null) {
                state = OtpVisualState.SUCCESS
                for (i in 1..6) {
                    greenLitCount = i
                    delay(90)
                }
                delay(280)
                AuthBridge.refresh()
                onVerified()
            } else {
                state = OtpVisualState.ERROR
                error = problem
                listOf(-14f, 14f, -10f, 10f, -6f, 6f, 0f).forEach { offset -> shake.animateTo(offset, tween(45)) }
                delay(550)
                code = ""
                state = OtpVisualState.IDLE
                runCatching { focusRequester.requestFocus() }
            }
        }
    }

    SheetShell(
        tag = "RECOVERY  /  02",
        title = "Enter code.",
        subtitle = "We sent a 6-digit code to $email.",
        onBack = onBack,
        backEnabled = state != OtpVisualState.SUCCESS,
    ) {
        BasicTextField(
            value = code,
            onValueChange = { raw ->
                if (state == OtpVisualState.CHECKING || state == OtpVisualState.SUCCESS) return@BasicTextField
                val digits = raw.filter(Char::isDigit).take(6)
                code = digits
                if (state == OtpVisualState.ERROR) {
                    state = OtpVisualState.IDLE
                    error = null
                }
                if (digits.length == 6) verify(digits)
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier.focusRequester(focusRequester).fillMaxWidth().clickable { runCatching { focusRequester.requestFocus() } },
            decorationBox = {
                Row(
                    Modifier.fillMaxWidth().graphicsLayer { translationX = shake.value },
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(6) { index ->
                        val char = code.getOrNull(index)?.toString().orEmpty()
                        val isActive = code.length == index && state == OtpVisualState.IDLE
                        val isGreen = state == OtpVisualState.SUCCESS && index < greenLitCount
                        val isError = state == OtpVisualState.ERROR
                        val borderColor by animateColorAsState(
                            when {
                                isGreen -> OtpGreen
                                isError -> OtpRed
                                state == OtpVisualState.CHECKING -> Coral
                                isActive -> Coral
                                char.isNotEmpty() -> Alabaster.copy(alpha = 0.65f)
                                else -> Hairline
                            },
                            tween(180),
                            label = "otpBorder$index",
                        )
                        val bgColor by animateColorAsState(
                            when {
                                isGreen -> OtpGreen.copy(alpha = 0.22f)
                                isError -> OtpRed.copy(alpha = 0.18f)
                                isActive -> Coral.copy(alpha = 0.14f)
                                else -> FieldSurface
                            },
                            tween(180),
                            label = "otpBg$index",
                        )
                        val popScale by animateFloatAsState(
                            if (isGreen) 1.09f else if (isActive) 1.04f else 1f,
                            spring(dampingRatio = 0.55f),
                            label = "otpScale$index",
                        )
                        val boxShape = RoundedCornerShape(14.dp)
                        Box(
                            Modifier
                                .weight(1f)
                                .height(62.dp)
                                .graphicsLayer {
                                    scaleX = popScale
                                    scaleY = popScale
                                }.clip(boxShape)
                                .background(bgColor)
                                .border(if (isGreen || isError || isActive) 2.dp else 1.dp, borderColor, boxShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = char,
                                color = if (isGreen) OtpGreen else if (isError) OtpRed else Alabaster,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }
            },
        )
        Spacer(Modifier.height(20.dp))
        when (state) {
            OtpVisualState.CHECKING ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Coral, strokeWidth = 2.dp)
                    Text("Checking code…", color = Alabaster, style = typo().bodyMedium)
                }
            OtpVisualState.SUCCESS ->
                Text("Code verified!", color = OtpGreen, style = typo().bodyMedium, fontWeight = FontWeight.Bold)
            OtpVisualState.ERROR ->
                Text(error ?: "Wrong code. Try again.", color = OtpRed, style = typo().bodyMedium, textAlign = TextAlign.Center)
            OtpVisualState.IDLE ->
                Text("Check your spam folder if you don't see the email.", color = MutedText, style = typo().bodySmall, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(14.dp))
        TextButton(
            enabled = resendCooldown == 0 && state == OtpVisualState.IDLE,
            onClick = {
                val provider = AuthBridge.provider ?: return@TextButton
                resendCooldown = 60
                scope.launch {
                    val problem = withTimeoutOrNull(25_000) { provider.sendOtp(email).orEmpty() }
                    if (problem == null || problem.isNotEmpty()) {
                        error = problem ?: "Could not resend code."
                    } else {
                        showToast("Code resent!", ToastGravity.Bottom)
                    }
                }
            },
        ) {
            Text(
                if (resendCooldown > 0) "Resend code in ${resendCooldown}s" else "Resend code",
                color = if (resendCooldown == 0 && state == OtpVisualState.IDLE) Coral else MutedText.copy(alpha = 0.6f),
                style = typo().bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ForgotNewPasswordPage(onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun savePassword() {
        if (password.length < 6) {
            error = "Password must be at least 6 characters."
            return
        }
        val provider = AuthBridge.provider ?: return
        busy = true
        error = null
        scope.launch {
            val answer = withTimeoutOrNull(20_000) { provider.updatePassword(password).orEmpty() }
            val problem = if (answer == null) "Request timed out. Try again." else answer.ifEmpty { null }
            busy = false
            if (problem == null) onDone() else error = problem
        }
    }

    SheetShell(tag = "RECOVERY  /  03", title = "You're signed in.", subtitle = "Set a new password below, or keep your existing one.", onBack = null) {
        Field(
            value = password,
            onChange = {
                password = it
                error = null
            },
            placeholder = "New password",
            leading = painterResource(Res.drawable.ic_onb_lock),
            keyboard = KeyboardType.Password,
            visual = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            imeAction = ImeAction.Done,
            onDone = { savePassword() },
            trailing = {
                Icon(
                    painterResource(if (showPassword) Res.drawable.ic_onb_eye else Res.drawable.ic_onb_eye_off),
                    contentDescription = null,
                    tint = MutedText,
                    modifier = Modifier.clip(CircleShape).clickable { showPassword = !showPassword }.padding(10.dp).size(20.dp),
                )
            },
        )
        error?.let {
            Text(it, color = OtpRed, style = typo().bodySmall, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
        }
        Spacer(Modifier.height(22.dp))
        if (busy) {
            Box(Modifier.fillMaxWidth().height(54.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Coral) }
        } else {
            PrimaryPillButton("Update password", onClick = { savePassword() }, arrow = true)
        }
        TextButton(onClick = onDone, enabled = !busy, modifier = Modifier.padding(top = 8.dp)) {
            Text("Keep current password", color = MutedText, style = typo().bodyMedium)
        }
    }
}

@Composable
private fun SheetShell(
    tag: String,
    title: String,
    subtitle: String,
    onBack: (() -> Unit)?,
    backEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Hairline, CircleShape)
                        .clickable(enabled = backEnabled, onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(Res.drawable.ic_onb_arrow_back), contentDescription = null, tint = Alabaster, modifier = Modifier.size(20.dp))
                }
            }
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            Text(tag, color = Coral, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
            Spacer(Modifier.height(10.dp))
            Text(title, color = Alabaster, fontSize = 32.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.6).sp)
            Spacer(Modifier.height(8.dp))
            Text(subtitle, color = MutedText, style = typo().bodyMedium, lineHeight = 20.sp)
        }
        Spacer(Modifier.weight(1f))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(SheetSurface)
                .border(1.dp, Hairline, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
        }
    }
}

@Composable
private fun ConnectPage(onFinished: (Boolean) -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 24.dp)) {
        Text("FINAL STEP", color = Coral, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.weight(1f))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(SheetSurface)
                .border(1.dp, Hairline, RoundedCornerShape(28.dp))
                .padding(26.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Image(
                painterResource(Res.drawable.ic_youtube_music_wordmark),
                contentDescription = "YouTube Music",
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(44.dp),
            )
            Spacer(Modifier.height(22.dp))
            Text(
                "Connect\nYouTube Music.",
                color = Alabaster,
                fontSize = 30.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.6).sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Sync playlists, liked songs, and tailored picks right inside RnfMusic. You can connect anytime later in Profile.",
                color = MutedText,
                style = typo().bodyMedium,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(26.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(ConnectRedBrush)
                    .clickable { onFinished(true) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painterResource(Res.drawable.ic_youtube_music_mono),
                    contentDescription = null,
                    modifier = Modifier.size(21.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text("Connect", color = Color.White, fontWeight = FontWeight.Bold, style = typo().titleMedium)
            }
            TextButton(
                onClick = { onFinished(false) },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) {
                Text("Not now", color = MutedText, style = typo().bodyMedium, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    leading: Painter?,
    keyboard: KeyboardType = KeyboardType.Text,
    visual: VisualTransformation = VisualTransformation.None,
    imeAction: ImeAction = ImeAction.Next,
    onDone: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(color = Alabaster, fontSize = 15.sp, fontWeight = FontWeight.Medium),
        placeholder = { Text(placeholder, color = MutedText.copy(alpha = 0.78f)) },
        leadingIcon =
            if (leading != null) {
                { Icon(leading, contentDescription = null, tint = MutedText, modifier = Modifier.size(20.dp)) }
            } else {
                null
            },
        trailingIcon = trailing,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        visualTransformation = visual,
        shape = RoundedCornerShape(16.dp),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Coral,
                unfocusedBorderColor = Hairline,
                focusedContainerColor = FieldSurface,
                unfocusedContainerColor = FieldSurface,
                focusedTextColor = Alabaster,
                unfocusedTextColor = Alabaster,
                cursorColor = Coral,
            ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PrimaryPillButton(
    label: String,
    onClick: () -> Unit,
    arrow: Boolean = false,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(Alabaster)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Ink, fontWeight = FontWeight.Bold, style = typo().titleMedium)
        if (arrow) {
            Spacer(Modifier.width(8.dp))
            Icon(painterResource(Res.drawable.ic_onb_arrow_forward), contentDescription = null, tint = Ink, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun SocialButton(
    icon: @Composable () -> Unit,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(FieldSurface)
            .border(1.dp, Hairline, RoundedCornerShape(100.dp))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(12.dp))
        Text(label, color = Alabaster, style = typo().bodyLarge, fontWeight = FontWeight.Medium)
    }
}
