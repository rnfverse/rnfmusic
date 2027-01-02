package com.rnfverse.rnfmusic.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.rnfverse.rnfmusic.ui.icon.Delete
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Tiny cross-screen signal so overflow-menu "Delete from queue" actions (e.g. Apple Music queue)
 * can trigger the Telegram vaporize animation directly on the matching queue row.
 */
object VaporizeBus {
    var pendingQueueRemoval by mutableStateOf<String?>(null)
        private set

    fun requestQueueRemoval(videoId: String) {
        pendingQueueRemoval = videoId
    }

    fun clearQueueRemoval(videoId: String) {
        if (pendingQueueRemoval == videoId) pendingQueueRemoval = null
    }
}

private data class DustGrain(
    val x: Float,
    val y: Float,
    val dx: Float,
    val dy: Float,
    val swirlAmp: Float,
    val swirlPhase: Float,
    val sizePx: Float,
    val color: Color,
    val startProgress: Float,
    val lifeDuration: Float,
    val twinkleFreq: Float,
)

private val FallbackSandPalette =
    listOf(
        Color(0xFFFFFFFF),
        Color(0xFFD8F3EA),
        Color(0xFF9ED4C4),
        Color(0xFFE0E0E0),
        Color(0xFFB5B5B5),
    )

// Matched directly to Telegram's real ThanosEffect: ultra-dense micro-sand cloud expanding radially
// from an organic origin, flashing slightly brighter on lift-off, hovering & dispersing over ~1.15s.
private const val MAX_DUST_GRAINS = 3800
private const val VAPOR_DURATION_MS = 1150
private const val WAVE_SPAN = 0.44f

/**
 * Captures the actual rendered pixels of the row (artwork, title, artist, icons) and converts them
 * into a dense radial micro-sand cloud matching Telegram's Thanos-snap delete animation.
 */
private fun extractTelegramDust(
    bitmap: ImageBitmap?,
    widthPx: Float,
    heightPx: Float,
    originXFrac: Float,
    originYFrac: Float,
    density: Float,
    seed: Int,
): List<DustGrain> {
    val rng = Random(seed)
    val originX = widthPx * originXFrac
    val originY = heightPx * originYFrac
    val maxDist =
        max(
            max(hypot(originX, originY), hypot(widthPx - originX, originY)),
            max(hypot(originX, heightPx - originY), hypot(widthPx - originX, heightPx - originY)),
        ).coerceAtLeast(1f)

    val out = ArrayList<DustGrain>(2400)

    fun makeGrain(
        gx: Float,
        gy: Float,
        color: Color,
    ): DustGrain {
        val vx0 = gx - originX
        val vy0 = gy - originY
        val dist = hypot(vx0, vy0)
        val normDist = (dist / maxDist).coerceIn(0f, 1f)
        val angle = atan2(vy0, vx0)
        // Subtle angular ripple makes the wave front look like a ragged cloud instead of a stiff circle.
        val ripple = (sin(angle * 5f + seed * 0.1f) * 0.035f + (rng.nextFloat() - 0.5f) * 0.10f)
        val start = (normDist * WAVE_SPAN + ripple).coerceIn(0f, 0.48f)

        // Radial billowing puff in ALL directions (outward + soft vertical scatter + slight breeze).
        val burstAngle = angle + (rng.nextFloat() - 0.5f) * 1.15f
        val speed = (28f + rng.nextFloat() * 110f) * (0.65f + normDist * 0.55f) * density
        val lateralDrift = (if (originXFrac < 0.5f) 18f else -18f) * density
        val dx = cos(burstAngle) * speed + lateralDrift + (rng.nextFloat() - 0.5f) * 32f * density
        val dy = sin(burstAngle) * speed * 0.78f + (rng.nextFloat() - 0.55f) * 58f * density

        return DustGrain(
            x = gx + (rng.nextFloat() - 0.5f) * 1.5f * density,
            y = gy + (rng.nextFloat() - 0.5f) * 1.5f * density,
            dx = dx,
            dy = dy,
            swirlAmp = (2.5f + rng.nextFloat() * 7.5f) * density,
            swirlPhase = rng.nextFloat() * 2f * PI.toFloat(),
            // Crisp fine micro-sand grains like Telegram's screenshots (never chunky confetti).
            sizePx = (0.70f + rng.nextFloat() * 1.15f) * density,
            color = color,
            startProgress = start,
            lifeDuration = (0.42f + rng.nextFloat() * 0.30f).coerceAtMost(1f - start),
            twinkleFreq = 7f + rng.nextFloat() * 8f,
        )
    }

    if (bitmap != null && widthPx > 1f && heightPx > 1f) {
        val pixels = runCatching { bitmap.toPixelMap() }.getOrNull()
        if (pixels != null && pixels.width > 0 && pixels.height > 0) {
            val bw = pixels.width
            val bh = pixels.height
            val step = sqrt((bw.toFloat() * bh.toFloat()) / 7200f).toInt().coerceIn(2, 4)
            val candidates = ArrayList<DustGrain>(5000)
            for (py in 0 until bh step step) {
                for (px in 0 until bw step step) {
                    val color = pixels[px, py]
                    if (color.alpha < 0.16f) continue
                    val lum = max(color.red, max(color.green, color.blue))
                    if (lum < 0.08f && color.alpha < 0.85f) continue
                    val gx = (px.toFloat() / bw.toFloat()) * widthPx
                    val gy = (py.toFloat() / bh.toFloat()) * heightPx
                    candidates.add(makeGrain(gx, gy, color))
                }
            }
            if (candidates.size > MAX_DUST_GRAINS) {
                val stride = candidates.size.toFloat() / MAX_DUST_GRAINS.toFloat()
                var idx = 0f
                while (idx < candidates.size && out.size < MAX_DUST_GRAINS) {
                    out.add(candidates[idx.toInt()])
                    idx += stride
                }
            } else {
                out.addAll(candidates)
            }
        }
    }

    // Fallback if graphics-layer readback is unavailable.
    if (out.isEmpty()) {
        repeat(720) {
            val gx = rng.nextFloat() * widthPx
            val gy = (0.08f + rng.nextFloat() * 0.84f) * heightPx
            out.add(makeGrain(gx, gy, FallbackSandPalette[rng.nextInt(FallbackSandPalette.size)]))
        }
    }

    return out
}

/**
 * Draws the Telegram-style radial micro-sand cloud on top of the intact clipped row.
 * Freshly lifted grains ignite slightly brighter for the first 16% of their life (matching the
 * glowing crumbling edge seen in Telegram), then scatter and softly dissolve over the screen.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTelegramDust(
    grains: List<DustGrain>,
    progress: Float,
) {
    grains.forEach { g ->
        if (progress <= g.startProgress || g.lifeDuration <= 0.01f) return@forEach
        val t = (progress - g.startProgress) / g.lifeDuration
        if (t >= 1f) return@forEach

        // Fast initial puff that decelerates into a gentle hovering cloud (Telegram signature physics).
        val ease = 1f - (1f - t).pow(2.4f)
        val swirl = sin(t * 5.2f + g.swirlPhase) * g.swirlAmp * ease
        val x = g.x + g.dx * ease + swirl * 0.45f
        val y = g.y + g.dy * ease + swirl

        // Brief luminous crest right as each pixel detaches into dust.
        val ignite = (1f - (t / 0.16f)).coerceIn(0f, 1f)
        val tinted = if (ignite > 0f) lerp(g.color, Color.White, 0.45f * ignite) else g.color

        // Gentle sparkle & long smooth fade-out.
        val twinkle = 0.84f + 0.16f * sin(t * g.twinkleFreq + g.swirlPhase)
        val fade = ((1f - t).pow(1.45f) * twinkle).coerceIn(0f, 1f)
        val s = (g.sizePx * (1f - t * 0.38f)).coerceAtLeast(0.55f)

        drawRect(
            color = tinted.copy(alpha = (g.color.alpha * fade).coerceIn(0f, 1f)),
            topLeft = Offset(x - s * 0.5f, y - s * 0.5f),
            size = Size(s, s),
        )
    }
}

/**
 * Reusable radial cut mask matching the expanding dust cloud origin so the real image & text
 * disappear seamlessly behind the glowing wave front with zero harsh straight wipe line.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawClippedRow(
    layer: androidx.compose.ui.graphics.layer.GraphicsLayer,
    isVaporizing: Boolean,
    progress: Float,
    originXFrac: Float,
    originYFrac: Float,
) {
    if (!isVaporizing) {
        drawLayer(layer)
        return
    }
    val waveFrac = (progress / WAVE_SPAN).coerceIn(0f, 1.35f)
    if (waveFrac >= 1.15f) return

    val ox = size.width * originXFrac
    val oy = size.height * originYFrac
    val maxDist =
        max(
            max(hypot(ox, oy), hypot(size.width - ox, oy)),
            max(hypot(ox, size.height - oy), hypot(size.width - ox, size.height - oy)),
        )
    val radius = maxDist * waveFrac
    val hole =
        Path().apply {
            addOval(Rect(left = ox - radius, top = oy - radius, right = ox + radius, bottom = oy + radius))
        }
    clipPath(hole, clipOp = ClipOp.Difference) {
        drawLayer(layer)
    }
}

/**
 * Reusable Telegram Thanos-snap vaporize wrapper for any item deleted via a button or menu
 * (playlists, history, mixes, notifications, Home Recent cards, etc.).
 */
@Composable
fun VaporizeDeleteBox(
    trigger: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    direction: Float = -1f,
    staggerDelayMs: Long = 0L,
    collapseAfter: Boolean = true,
    fillWidth: Boolean = true,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current.density
    val rowLayer = rememberGraphicsLayer()
    val vaporProgress = remember { Animatable(0f) }
    val collapseFraction = remember { Animatable(1f) }
    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    var isVaporizing by remember { mutableStateOf(false) }
    var grains by remember { mutableStateOf<List<DustGrain>>(emptyList()) }
    val originXFrac = if (direction > 0f) 0.78f else 0.22f
    val originYFrac = 0.50f

    LaunchedEffect(trigger) {
        if (trigger && !isVaporizing) {
            if (staggerDelayMs > 0L) delay(staggerDelayMs)
            isVaporizing = true
            val widthPx = rowSize.width.toFloat().coerceAtLeast(1f)
            val heightPx = rowSize.height.toFloat().coerceAtLeast(1f)
            val captured = runCatching { rowLayer.toImageBitmap() }.getOrNull()
            grains =
                extractTelegramDust(
                    bitmap = captured,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    originXFrac = originXFrac,
                    originYFrac = originYFrac,
                    density = density,
                    seed = rowSize.width + rowSize.height * 37 + staggerDelayMs.toInt(),
                )
            val vaporJob =
                launch {
                    vaporProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = VAPOR_DURATION_MS, easing = LinearEasing),
                    )
                }
            if (collapseAfter) {
                delay(620L)
                val collapseJob =
                    launch {
                        collapseFraction.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                        )
                    }
                vaporJob.join()
                collapseJob.join()
            } else {
                vaporJob.join()
            }
            onFinished()
        }
    }

    Box(
        modifier =
            modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .onSizeChanged { rowSize = it }
                .graphicsLayer {
                    if (collapseAfter) {
                        scaleY = collapseFraction.value.coerceIn(0f, 1f)
                    }
                    clip = false
                },
    ) {
        Box(
            Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .drawWithContent {
                    if (!isVaporizing) {
                        rowLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(rowLayer)
                    } else {
                        drawClippedRow(rowLayer, true, vaporProgress.value, originXFrac, originYFrac)
                    }
                },
        ) {
            content()
        }

        if (isVaporizing && grains.isNotEmpty()) {
            Canvas(Modifier.matchParentSize().graphicsLayer { clip = false }) {
                drawTelegramDust(grains, vaporProgress.value)
            }
        }
    }
}

/**
 * Swipe-to-remove wrapper for queue and notification rows with a Telegram-style radial
 * micro-sand Thanos-snap vaporize animation.
 *
 * Also supports [triggerVaporize] so deleting via overflow menu or "Clear all" plays the exact
 * same in-place vaporize effect with no red swipe bar.
 */
@Composable
fun SwipeToRemoveQueueItem(
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    triggerVaporize: Boolean = false,
    staggerDelayMs: Long = 0L,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    val rowLayer = rememberGraphicsLayer()

    val offsetX = remember { Animatable(0f) }
    val vaporProgress = remember { Animatable(0f) }
    val collapseFraction = remember { Animatable(1f) }
    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    var passedThreshold by remember { mutableStateOf(false) }
    var isRemoving by remember { mutableStateOf(false) }
    var dismissDir by remember { mutableFloatStateOf(-1f) }
    var originXFrac by remember { mutableFloatStateOf(0.24f) }
    var grains by remember { mutableStateOf<List<DustGrain>>(emptyList()) }

    val widthPx = rowSize.width.toFloat().coerceAtLeast(1f)
    val heightPx = rowSize.height.toFloat().coerceAtLeast(1f)
    val dismissThreshold = widthPx * 0.32f
    val swipeFraction = (abs(offsetX.value) / dismissThreshold).coerceIn(0f, 1.4f)
    val swipingRight = offsetX.value > 0f || (isRemoving && dismissDir > 0f)
    val revealed = (abs(offsetX.value) > 2f) || isRemoving

    fun startVaporize(
        direction: Float,
        burstOriginX: Float = if (direction > 0f) 0.24f else 0.76f,
    ) {
        if (isRemoving) return
        dismissDir = direction
        originXFrac = burstOriginX
        isRemoving = true
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            val captured = runCatching { rowLayer.toImageBitmap() }.getOrNull()
            grains =
                extractTelegramDust(
                    bitmap = captured,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    originXFrac = burstOriginX,
                    originYFrac = 0.50f,
                    density = density,
                    seed = (offsetX.value * 100f).toInt() + rowSize.width + rowSize.height * 31,
                )
            val vaporJob =
                launch {
                    vaporProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = VAPOR_DURATION_MS, easing = LinearEasing),
                    )
                }
            delay(620L)
            val collapseJob =
                launch {
                    collapseFraction.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                    )
                }
            vaporJob.join()
            collapseJob.join()
            onRemove()
        }
    }

    LaunchedEffect(triggerVaporize) {
        if (triggerVaporize && !isRemoving) {
            if (staggerDelayMs > 0L) delay(staggerDelayMs)
            startVaporize(direction = -1f, burstOriginX = 0.22f)
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .onSizeChanged { rowSize = it }
                .graphicsLayer {
                    scaleY = collapseFraction.value.coerceIn(0f, 1f)
                    clip = false
                }.then(
                    if (enabled && !isRemoving) {
                        Modifier.pointerInput(widthPx) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    passedThreshold = false
                                },
                                onDragEnd = {
                                    val shouldRemove = abs(offsetX.value) >= dismissThreshold
                                    if (shouldRemove) {
                                        val dir = if (offsetX.value >= 0f) 1f else -1f
                                        startVaporize(
                                            direction = dir,
                                            burstOriginX = if (dir > 0f) 0.22f else 0.78f,
                                        )
                                    } else {
                                        scope.launch {
                                            offsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    passedThreshold = false
                                    scope.launch {
                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
                                        )
                                    }
                                },
                            ) { change, dragAmount ->
                                val next = (offsetX.value + dragAmount).coerceIn(-widthPx, widthPx)
                                if (abs(next) > 0f || abs(offsetX.value) > 0f) {
                                    change.consume()
                                    dismissDir = if (next >= 0f) 1f else -1f
                                    val nowPassed = abs(next) >= dismissThreshold
                                    if (nowPassed != passedThreshold) {
                                        passedThreshold = nowPassed
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    scope.launch { offsetX.snapTo(next) }
                                }
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
    ) {
        // Red swipe reveal background — fades quickly so the dust cloud floats cleanly over the list.
        if (revealed && abs(offsetX.value) > 2f) {
            val bgStrength = swipeFraction.coerceIn(0f, 1f)
            val bgColorStart = if (passedThreshold || isRemoving) Color(0xFFFF3D3D) else Color(0xFFD32F2F)
            val bgColorEnd = if (passedThreshold || isRemoving) Color(0xFFB71C1C) else Color(0xFF9A1B1B)
            val gradColors =
                if (swipingRight) {
                    listOf(
                        bgColorStart.copy(alpha = (0.35f + 0.60f * bgStrength).coerceIn(0f, 0.96f)),
                        bgColorEnd.copy(alpha = 0.55f * bgStrength),
                    )
                } else {
                    listOf(
                        bgColorEnd.copy(alpha = 0.55f * bgStrength),
                        bgColorStart.copy(alpha = (0.35f + 0.60f * bgStrength).coerceIn(0f, 0.96f)),
                    )
                }
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .padding(vertical = 2.dp, horizontal = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(gradColors))
                        .graphicsLayer {
                            if (isRemoving) {
                                alpha = (1f - vaporProgress.value * 4.5f).coerceIn(0f, 1f)
                            }
                        },
                contentAlignment = if (swipingRight) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                val iconScale =
                    if (passedThreshold || isRemoving) {
                        1.18f
                    } else {
                        (0.65f + 0.45f * bgStrength).coerceIn(0.65f, 1.1f)
                    }
                Icon(
                    imageVector = RnfIcons.Delete,
                    contentDescription = "Remove from queue",
                    tint = Color.White.copy(alpha = (0.35f + 0.65f * bgStrength).coerceIn(0f, 1f)),
                    modifier =
                        Modifier
                            .padding(
                                start = if (swipingRight) 24.dp else 0.dp,
                                end = if (swipingRight) 0.dp else 24.dp,
                            ).size(24.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                )
            }
        }

        // Foreground row — recorded for pixel capture and radially clipped behind the dust front.
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = offsetX.value
                        if (!isRemoving) {
                            alpha = (1f - abs(offsetX.value) / widthPx * 0.22f).coerceIn(0.78f, 1f)
                        }
                    }.drawWithContent {
                        if (!isRemoving) {
                            rowLayer.record { this@drawWithContent.drawContent() }
                            drawLayer(rowLayer)
                        } else {
                            drawClippedRow(rowLayer, true, vaporProgress.value, originXFrac, 0.50f)
                        }
                    },
        ) {
            content()
        }

        // Ultra-dense radial micro-sand cloud floating & dissolving over the list.
        if (isRemoving && grains.isNotEmpty()) {
            Canvas(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        translationX = offsetX.value
                        clip = false
                    },
            ) {
                drawTelegramDust(grains, vaporProgress.value)
            }
        }
    }
}
