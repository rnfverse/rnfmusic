package com.rnfverse.rnfmusic.ui.component

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.layerBackdrop as kyantLayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.rnfverse.rnfmusic.expect.ui.PlatformBackdrop
import com.rnfverse.rnfmusic.ui.theme.LocalIsDarkTheme
import com.rnfverse.rnfmusic.ui.theme.typo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

private val CapsuleShape = RoundedCornerShape(percent = 50)
private val TabWidth = 96.dp
internal val BarHeight = 64.dp
private val BlobHeight = 56.dp
// Breathing room between the capsule edge and the pill on the first/last tab. The pill is a full
// tab wide, so without this it sits flush against the capsule's rounded end.
private val BarInset = 6.dp

/**
 * iOS 26 / Kyant-style liquid sliding tab bar.
 *
 * Three stacked layers (bottom → top):
 *  1. a dark, luminance-adaptive glass **capsule** (the same [drawInteractiveGlass] as the MiniPlayer),
 *  2. a **frosted blob** that slides to the selected tab, squashing/stretching with
 *     drag velocity (`DampedDragAnimation`) — the selection indicator, and
 *  3. crisp **icons + labels** on top (so the active label stays sharp, unlike when
 *     the blob is drawn over it).
 *
 * Adapted from Kyant's `LiquidBottomTabs`/`DampedDragAnimation` to RnfMusic's
 * [BottomNavScreen]s, fixed tab width (to fit the existing ConstraintLayout) and the
 * bottom bar's luminance sampling.
 *
 * @param layer shared graphics layer the capsule records into for luminance sampling.
 * @param luminance current sampled luminance (0..1) driving the glass brightness.
 * @param onTabSelected fired when the user taps a tab or drag-snaps the blob.
 * @param collapsedContent shown in the circle when the bar is given only [CollapsedBarSize] of width.
 */
@Composable
fun LiquidGlassTabBar(
    tabs: List<BottomNavScreen>,
    selectedTab: Int,
    backdrop: PlatformBackdrop,
    layer: GraphicsLayer,
    luminance: State<Float>,
    modifier: Modifier = Modifier,
    availableWidth: Dp = Dp.Unspecified,
    onTabSelected: (Int) -> Unit,
    collapsedContent: (@Composable () -> Unit)? = null,
) {
    val density = LocalDensity.current
    val tabsCount = tabs.size
    // Every tab must be the same width — the blob's position is `index * tabWidth` and the drag
    // gesture divides by it, so uneven tabs would put the blob off its icon. What must NOT be
    // fixed is the number itself: with a hardcoded TabWidth the capsule simply grew past the
    // screen once a fourth tab appeared, and what fell off the right edge was the search FAB.
    // [availableWidth] is the space the row actually hands this capsule, so the tabs divide up
    // what exists instead of a guess. TabWidth stays as the cap, so 2 tabs on a tablet do not
    // stretch into slabs.
    val tabWidth = tabWidthFor(tabsCount, availableWidth)
    val fullWidth = tabWidth * tabsCount + BarInset * 2
    val tabWidthPx = with(density) { tabWidth.toPx() }
    // The lambdas below are remembered; without this they would keep the width from first layout.
    val currentTabWidthPx by rememberUpdatedState(tabWidthPx)
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val animationScope = rememberCoroutineScope()
    val barInteraction = rememberGlassInteraction()
    val isDark = LocalIsDarkTheme.current

    var currentIndex by remember { mutableIntStateOf(selectedTab.coerceAtLeast(0)) }
    // [0] = a real drag happened (vs a pure tap) — keeps the blob from snapping back
    // and stealing a tab tap.
    val draggedFlag = remember { booleanArrayOf(false) }

    val dampedDrag =
        remember(animationScope, tabsCount) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedTab.coerceAtLeast(0).toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                // On press/drag the floating liquid-glass lens inflates boldly past the 64dp bar
                // height (up to ~80dp), mimicking the iOS 26 / YouTube magnifying droplet slider.
                pressedScale = 80f / 56f,
                onDragStarted = { draggedFlag[0] = false },
                onDragStopped = {
                    if (draggedFlag[0]) {
                        val target = targetValue.roundToInt().coerceIn(0, tabsCount - 1)
                        currentIndex = target
                        // Always snap the blob to a tab — even if the rounded target is unchanged —
                        // otherwise `value` settles mid-slide and the blob sticks after release.
                        animateToValue(target.toFloat())
                    }
                },
                onDrag = { _, dragAmount ->
                    if (dragAmount.x != 0f) draggedFlag[0] = true
                    updateValue(
                        (targetValue + dragAmount.x / currentTabWidthPx * if (isLtr) 1f else -1f)
                            .coerceIn(0f, (tabsCount - 1).toFloat()),
                    )
                },
            )
        }

    // Keep the blob in sync when selection changes from outside (e.g. back stack).
    LaunchedEffect(selectedTab) {
        if (selectedTab >= 0 && currentIndex != selectedTab) currentIndex = selectedTab
    }
    // Drive navigation + blob animation from the internal current index.
    LaunchedEffect(dampedDrag) {
        snapshotFlow { currentIndex }
            .drop(1)
            .collectLatest { index ->
                dampedDrag.animateToValue(index.toFloat())
                // Taps already navigate directly from onClick; only drag-snap navigates here
                // (prevents a double onTabSelected and avoids the dropped-tap race).
                if (draggedFlag[0]) onTabSelected(index)
            }
    }

    val dynamicCapsuleShape =
        RoundedCornerShape(
            androidx.compose.ui.unit.lerp(8.dp, BarHeight / 2, com.rnfverse.rnfmusic.ui.theme.RnfUiPrefs.navBarRoundness),
        )
    // Records the bar capsule + resting pill + tab icons/labels so the floating magnifying lens
    // droplet (drawn as a sibling ON TOP while dragging/transitioning) bends & refracts the real
    // tab text and icons underneath it with chromatic aberration — just like iOS 26.
    val tabsBackdrop = rememberLayerBackdrop()
    Box(
        modifier =
            modifier
                .height(BarHeight)
                .width(fullWidth)
                // Press detection for the whole capsule lives on the outer Box — it's the common
                // ancestor of the glass, blob and tab Row, so it sees the touch on the Initial pass
                // before the children. The capsule glass sits underneath the Row and would never get
                // the event on its own; it only reads barInteraction to draw the scale + glow.
                .pointerInput(barInteraction) { barInteraction.detectPress(this) },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Source layer recorded for the magnifying lens droplet (kept free of the lens itself so
        // it never recursively samples itself).
        Box(Modifier.matchParentSize().kyantLayerBackdrop(tabsBackdrop)) {
            // 1) Dark frosted glass capsule — the exact same glass the MiniPlayer uses.
            Box(Modifier.matchParentSize().drawInteractiveGlass(isDark, backdrop, layer, { luminance.value }, dynamicCapsuleShape, barInteraction))

            // The bar may be handed any width from the folded circle up to its full width, and the glass
            // above follows it. The blob and the tabs keep their full-width layout and are clipped to
            // the glass instead, so a growing glass uncovers them from the start edge.
            Box(Modifier.matchParentSize().unfoldingTabs(fullWidth, dynamicCapsuleShape)) {
                Box(
                    Modifier
                        .wrapContentSize(Alignment.CenterStart, unbounded = true)
                        .size(fullWidth, BarHeight),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    // 2) Resting frosted pill selection indicator — gently fades as it lifts into the
                    // magnifying lens droplet during press/drag/switch, then settles back cleanly.
                    val pillRestAlpha = (1f - dampedDrag.pressProgress * 0.65f).coerceIn(0.25f, 1f)
                    Box(
                        Modifier
                            .graphicsLayer {
                                translationX =
                                    (if (isLtr) dampedDrag.value else (tabsCount - 1) - dampedDrag.value) * tabWidthPx +
                                    BarInset.toPx()
                                alpha = pillRestAlpha
                            }.drawBackdrop(
                                backdrop = backdrop,
                                shape = { dynamicCapsuleShape },
                                effects = {
                                    val l = (luminance.value * 2f - 1f).let { sign(it) * it * it }
                                    vibrancy()
                                    colorControls(
                                        brightness = 0.05f,
                                        contrast = 1f,
                                        saturation = 1.5f,
                                    )
                                    blur(
                                        (
                                            (if (l > 0f) lerp(8f.dp.toPx(), 16f.dp.toPx(), l) else lerp(8f.dp.toPx(), 2f.dp.toPx(), -l)) +
                                                20f.dp.toPx()
                                        ) * LiquidGlassLook.blurFactor,
                                    )
                                },
                                highlight = { Highlight.Default.copy(alpha = 0.65f) },
                                shadow = { Shadow(radius = 4f.dp, alpha = 0.35f) },
                                onDrawSurface = {
                                    val lumNorm = ((luminance.value - 0.3f) / 0.5f).coerceIn(0f, 1f)
                                    val darken =
                                        if (isDark) lerp(0.20f, 0.48f, lumNorm) else lerp(0.06f, 0.14f, lumNorm)
                                    drawGlassVeil(isDark, darken, Color.Black)
                                },
                            ).width(tabWidth)
                            .height(BlobHeight),
                    )

                    // 3) Crisp icons + labels, carrying the blob drag gesture.
                    Row(
                        Modifier
                            .matchParentSize()
                            .padding(horizontal = BarInset)
                            .then(dampedDrag.modifier),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        tabs.forEachIndexed { position, screen ->
                            LiquidGlassTab(
                                screen = screen,
                                selected = currentIndex == position,
                                width = tabWidth,
                            ) {
                                if (position == currentIndex) {
                                    onTabSelected(position)
                                } else {
                                    currentIndex = position
                                    onTabSelected(position)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4) Floating iOS 26 optical magnifying lens droplet — sibling drawn ON TOP of the recorded
        // bar while pressing, dragging, or transitioning between tabs. Refracts and magnifies the
        // real tab icons & labels underneath with prismatic chromatic aberration along the rim!
        val lensProgress = dampedDrag.pressProgress
        if (lensProgress > 0.005f) {
            Box(Modifier.matchParentSize().unfoldingTabs(fullWidth, dynamicCapsuleShape)) {
                Box(
                    Modifier
                        .wrapContentSize(Alignment.CenterStart, unbounded = true)
                        .size(fullWidth, BarHeight),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        Modifier
                            .graphicsLayer {
                                translationX =
                                    (if (isLtr) dampedDrag.value else (tabsCount - 1) - dampedDrag.value) * tabWidthPx +
                                    BarInset.toPx()
                                alpha = lensProgress.coerceIn(0f, 1f)
                            }.drawBackdrop(
                                backdrop = tabsBackdrop,
                                shape = { dynamicCapsuleShape },
                                effects = {
                                    vibrancy()
                                    lens(
                                        18f.dp.toPx() * lensProgress,
                                        26f.dp.toPx() * lensProgress,
                                        chromaticAberration = true,
                                    )
                                },
                                highlight = { Highlight.Default.copy(alpha = 0.90f * lensProgress) },
                                shadow = { Shadow(radius = 8f.dp, alpha = 0.45f * lensProgress) },
                                innerShadow = {
                                    InnerShadow(radius = 10f.dp * lensProgress, alpha = 0.65f * lensProgress)
                                },
                                layerBlock = {
                                    val velocity = dampedDrag.velocity / 10f
                                    // Smooth fluid stretch along drag velocity + vertical droplet bulge
                                    scaleX = (dampedDrag.scaleX / (1f - (velocity * 0.85f).fastCoerceIn(-0.24f, 0.24f))) * 1.06f
                                    scaleY = dampedDrag.scaleY * (1f - (velocity * 0.22f).fastCoerceIn(-0.18f, 0.18f))
                                },
                                onDrawSurface = {
                                    // Keep the moving droplet clear so the refracted icons & rainbow
                                    // chromatic edges shine crisply through it.
                                    drawRect(Color.White.copy(alpha = 0.05f * lensProgress))
                                },
                            ).width(tabWidth)
                            .height(BlobHeight),
                    )
                }
            }
        }

        // 5) Folded into the circle, the bar shows [collapsedContent] in place of its tabs.
        if (collapsedContent != null) {
            Box(Modifier.matchParentSize().foldedCircle(fullWidth), contentAlignment = Alignment.Center) {
                collapsedContent()
            }
        }
    }
}

// Every tab is the same width; see the note where LiquidGlassTabBar reads it.
private fun tabWidthFor(
    tabsCount: Int,
    availableWidth: Dp,
): Dp =
    if (availableWidth.isSpecified && availableWidth > 0.dp) {
        ((availableWidth - BarInset * 2) / tabsCount).coerceAtMost(TabWidth)
    } else {
        TabWidth
    }

/** Full width of the expanded [LiquidGlassTabBar] for [tabsCount] tabs given [availableWidth]. */
internal fun liquidGlassTabBarWidth(
    tabsCount: Int,
    availableWidth: Dp,
): Dp = tabWidthFor(tabsCount, availableWidth) * tabsCount + BarInset * 2

@Composable
private fun LiquidGlassTab(
    screen: BottomNavScreen,
    selected: Boolean,
    width: Dp,
    onClick: () -> Unit,
) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Column(
        Modifier
            .width(width)
            .fillMaxHeight()
            .clip(CapsuleShape)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CompositionLocalProvider(LocalContentColor provides color) {
            screen.icon()
            Text(
                text = stringResource(screen.title),
                style = typo().bodySmall,
                color = color,
                maxLines = 1,
            )
        }
    }
}

/**
 * Spring-damped 1-D drag animation: tracks a continuous [value] across the tab
 * range, the drag [velocity] (for squash/stretch), a [pressProgress] (rest → lifted
 * glass) and decoupled [scaleX]/[scaleY] springs. Project-local port of Kyant's
 * catalog `DampedDragAnimation` (uses [withFrameNanos] for `awaitFrame` and
 * [SystemClock] for velocity timestamps).
 */
class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    val initialValue: Float,
    val valueRange: ClosedRange<Float>,
    val visibilityThreshold: Float,
    val initialScale: Float,
    val pressedScale: Float,
    val onDragStarted: DampedDragAnimation.(position: Offset) -> Unit,
    val onDragStopped: DampedDragAnimation.() -> Unit,
    val onDrag: DampedDragAnimation.(size: IntSize, dragAmount: Offset) -> Unit,
) {
    private val valueAnimationSpec = spring(1f, 1000f, visibilityThreshold)
    private val velocityAnimationSpec = spring(0.5f, 300f, visibilityThreshold * 10f)
    private val pressProgressAnimationSpec = spring(1f, 1000f, 0.001f)
    private val scaleXAnimationSpec = spring(0.6f, 250f, 0.001f)
    private val scaleYAnimationSpec = spring(0.7f, 250f, 0.001f)

    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val velocityAnimation = Animatable(0f, 5f)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private val mutatorMutex = MutatorMutex()
    private val velocityTracker = VelocityTracker()

    val value: Float get() = valueAnimation.value
    val targetValue: Float get() = valueAnimation.targetValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    val modifier: Modifier =
        Modifier.pointerInput(Unit) {
            inspectDragGestures(
                onDragStart = { down ->
                    onDragStarted(down.position)
                    press()
                },
                onDragEnd = {
                    onDragStopped()
                    release()
                },
                onDragCancel = {
                    onDragStopped()
                    release()
                },
            ) { _, dragAmount ->
                onDrag(size, dragAmount)
            }
        }

    fun press() {
        velocityTracker.resetTracking()
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(pressedScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScale, scaleYAnimationSpec) }
        }
    }

    fun release() {
        animationScope.launch {
            withFrameNanos {}
            if (value != targetValue) {
                val threshold = (valueRange.endInclusive - valueRange.start) * 0.025f
                snapshotFlow { valueAnimation.value }
                    .filter { abs(it - valueAnimation.targetValue) < threshold }
                    .first()
            }
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
        }
    }

    fun updateValue(value: Float) {
        val target = value.coerceIn(valueRange.start, valueRange.endInclusive)
        animationScope.launch {
            valueAnimation.animateTo(target, valueAnimationSpec) { updateVelocity() }
        }
    }

    fun animateToValue(value: Float) {
        animationScope.launch {
            mutatorMutex.mutate {
                press()
                val target = value.coerceIn(valueRange.start, valueRange.endInclusive)
                launch { valueAnimation.animateTo(target, valueAnimationSpec) }
                if (velocity != 0f) {
                    launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
                }
                release()
            }
        }
    }

    private fun updateVelocity() {
        velocityTracker.addPosition(SystemClock.uptimeMillis(), Offset(value, 0f))
        val targetVelocity =
            velocityTracker.calculateVelocity().x / (valueRange.endInclusive - valueRange.start)
        animationScope.launch { velocityAnimation.animateTo(targetVelocity, velocityAnimationSpec) }
    }
}
