package com.rnfverse.rnfmusic.ui.screen.library

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.rnfverse.rnfmusic.expect.ui.layerBackdrop
import com.rnfverse.rnfmusic.expect.ui.rememberBackdrop
import com.rnfverse.rnfmusic.ui.component.LocalRnfGlassBackdrop
import com.rnfverse.rnfmusic.ui.component.asSquareArtistImage
import com.rnfverse.rnfmusic.ui.component.rnfGlass
import com.rnfverse.rnfmusic.ui.icon.Add
import com.rnfverse.rnfmusic.ui.icon.ArrowBackIosNew
import com.rnfverse.rnfmusic.ui.icon.Check
import com.rnfverse.rnfmusic.ui.icon.Close
import com.rnfverse.rnfmusic.ui.icon.Delete
import com.rnfverse.rnfmusic.ui.icon.Edit
import com.rnfverse.rnfmusic.ui.icon.PlayArrow
import com.rnfverse.rnfmusic.ui.icon.Search
import com.rnfverse.rnfmusic.ui.icon.Shuffle
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.icon.Sync
import com.rnfverse.rnfmusic.ui.theme.LocalLiquidGlassEnabled
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.RnfMixViewModel
import com.rnfverse.rnfmusic.viewModel.RnfMixViewModel.Mix
import com.rnfverse.rnfmusic.viewModel.RnfMixViewModel.MixArtist
import com.rnfverse.rnfmusic.viewModel.RnfMixViewModel.Mode
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.cancel
import rnfmusic.composeapp.generated.resources.rnf_logo
import rnfmusic.composeapp.generated.resources.rnfmix_add_artists_sub
import rnfmusic.composeapp.generated.resources.rnfmix_add_artists_title
import rnfmusic.composeapp.generated.resources.rnfmix_added_artists
import rnfmusic.composeapp.generated.resources.rnfmix_all_artists
import rnfmusic.composeapp.generated.resources.rnfmix_artists_count
import rnfmusic.composeapp.generated.resources.rnfmix_delete
import rnfmusic.composeapp.generated.resources.rnfmix_done
import rnfmusic.composeapp.generated.resources.rnfmix_edit_artists
import rnfmusic.composeapp.generated.resources.rnfmix_get_started
import rnfmusic.composeapp.generated.resources.rnfmix_how_it_works
import rnfmusic.composeapp.generated.resources.rnfmix_how_play
import rnfmusic.composeapp.generated.resources.rnfmix_how_play_sub
import rnfmusic.composeapp.generated.resources.rnfmix_howto_title
import rnfmusic.composeapp.generated.resources.rnfmix_intro_text
import rnfmusic.composeapp.generated.resources.rnfmix_intro_title
import rnfmusic.composeapp.generated.resources.rnfmix_name_hint
import rnfmusic.composeapp.generated.resources.rnfmix_remove_artists
import rnfmusic.composeapp.generated.resources.rnfmix_remove_subtitle
import rnfmusic.composeapp.generated.resources.rnfmix_rename
import rnfmusic.composeapp.generated.resources.rnfmix_rotation
import rnfmusic.composeapp.generated.resources.rnfmix_rotation_long
import rnfmusic.composeapp.generated.resources.rnfmix_save
import rnfmusic.composeapp.generated.resources.rnfmix_search_empty
import rnfmusic.composeapp.generated.resources.rnfmix_search_hint2
import rnfmusic.composeapp.generated.resources.rnfmix_selected
import rnfmusic.composeapp.generated.resources.rnfmix_shuffle_long
import rnfmusic.composeapp.generated.resources.rnfmix_smart_shuffle
import rnfmusic.composeapp.generated.resources.rnfmix_start
import rnfmusic.composeapp.generated.resources.rnfmix_step1_text
import rnfmusic.composeapp.generated.resources.rnfmix_step1_title
import rnfmusic.composeapp.generated.resources.rnfmix_step2_title
import rnfmusic.composeapp.generated.resources.rnfmix_step3_text
import rnfmusic.composeapp.generated.resources.rnfmix_step3_title
import rnfmusic.composeapp.generated.resources.rnfmix_tab_followed
import rnfmusic.composeapp.generated.resources.rnfmix_tab_search
import rnfmusic.composeapp.generated.resources.rnfmix_tagline
import rnfmusic.composeapp.generated.resources.rnfmix_title
import rnfmusic.composeapp.generated.resources.rnfmix_your_mixes
import kotlin.math.PI
import kotlin.math.sin

private val OnScreen: Color
    @Composable get() = MaterialTheme.colorScheme.onBackground
private val Accent: Color
    @Composable get() = MaterialTheme.colorScheme.primary
private val OnAccent: Color
    @Composable get() = MaterialTheme.colorScheme.onPrimary
private val SheetBg: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh

private sealed interface Page {
    data object Intro : Page

    data object Mixes : Page

    data class Detail(
        val id: String,
    ) : Page

    data object How : Page
}

private sealed interface Sheet {
    data object Create : Sheet

    data class Edit(
        val id: String,
    ) : Sheet

    data class Remove(
        val id: String,
    ) : Sheet
}

/**
 * RnfMix — Broadcast Studio Mixing Desk × Editorial Record Deck aesthetic.
 * Honors app theme colors and Liquid Glass backdrop while replacing the old centered rings
 * and overlapping circles with mosaic sleeves, animated channel faders, and timeline steps.
 */
@Composable
fun RnfMixScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    onScrolling: (onTop: Boolean) -> Unit = {},
    viewModel: RnfMixViewModel = koinViewModel(),
) {
    val mixes by viewModel.mixes.collectAsStateWithLifecycle()
    val loaded by viewModel.loaded.collectAsStateWithLifecycle()
    val preparing by viewModel.isPreparing.collectAsStateWithLifecycle()
    var override by remember { mutableStateOf<Page?>(null) }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var namingFor by remember { mutableStateOf<List<MixArtist>?>(null) }
    var renaming by remember { mutableStateOf<Mix?>(null) }
    var vaporizingMixId by remember { mutableStateOf<String?>(null) }

    val page: Page = override ?: if (mixes.isEmpty()) Page.Intro else Page.Mixes
    val bottom = innerPadding.calculateBottomPadding() + 28.dp
    fun back() {
        if (override != null && !(override == Page.Intro && mixes.isEmpty())) override = null else navController.navigateUp()
    }

    Box(Modifier.fillMaxSize()) {
        val bg = MaterialTheme.colorScheme.background
        val primary = MaterialTheme.colorScheme.primary
        val tertiary = MaterialTheme.colorScheme.tertiary
        val glass = rememberBackdrop(bg)
        // Studio mixing desk backdrop: asymmetric corner wash + subtle acoustic horizontal lines
        Box(Modifier.fillMaxSize().then(if (LocalLiquidGlassEnabled.current) Modifier.layerBackdrop(glass) else Modifier)) {
            Box(Modifier.fillMaxSize().background(bg))
            Canvas(Modifier.fillMaxSize()) {
                // Asymmetric top-left accent wash
                drawCircle(
                    brush = Brush.radialGradient(listOf(primary.copy(alpha = 0.24f), Color.Transparent), center = Offset(size.width * 0.12f, size.height * 0.08f), radius = size.minDimension * 0.95f),
                    radius = size.minDimension * 0.95f,
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(tertiary.copy(alpha = 0.18f), Color.Transparent), center = Offset(size.width * 0.94f, size.height * 0.72f), radius = size.minDimension * 0.85f),
                    radius = size.minDimension * 0.85f,
                    center = Offset(size.width * 0.94f, size.height * 0.72f),
                )
                // Fine horizontal acoustic ruler lines
                val gap = 46.dp.toPx()
                var y = gap
                while (y < size.height) {
                    drawLine(Color.White.copy(alpha = 0.028f), Offset(0f, y), Offset(size.width, y), 1f)
                    y += gap
                }
            }
        }
        CompositionLocalProvider(LocalRnfGlassBackdrop provides glass) {
            if (loaded) {
                when (val p = page) {
                    Page.Intro -> IntroPage(bottom, onStart = { sheet = Sheet.Create }, onHow = { override = Page.How })
                    Page.Mixes ->
                        MixesPage(
                            mixes = mixes,
                            bottom = bottom,
                            preparing = preparing,
                            onCreate = { sheet = Sheet.Create },
                            onOpen = { override = Page.Detail(it.id) },
                            onPlay = { viewModel.play(it.id) },
                            onDelete = { viewModel.deleteMix(it.id) },
                            onBack = { navController.navigateUp() },
                        )
                    is Page.Detail -> {
                        val mix = mixes.firstOrNull { it.id == p.id }
                        if (mix == null) {
                            LaunchedEffect(p.id) { override = null }
                        } else {
                            com.rnfverse.rnfmusic.ui.component.VaporizeDeleteBox(
                                trigger = vaporizingMixId == mix.id,
                                collapseAfter = false,
                                onFinished = {
                                    vaporizingMixId = null
                                    viewModel.deleteMix(mix.id)
                                    override = null
                                },
                            ) {
                                DetailPage(
                                    mix = mix,
                                    bottom = bottom,
                                    preparing = preparing,
                                    onBack = { back() },
                                    onCreate = { sheet = Sheet.Create },
                                    onEdit = { sheet = Sheet.Edit(mix.id) },
                                    onRemove = { sheet = Sheet.Remove(mix.id) },
                                    onRename = { renaming = mix },
                                    onMode = { viewModel.updateMix(mix.id, mode = it) },
                                    onStart = { viewModel.play(mix.id) },
                                    onDelete = {
                                        vaporizingMixId = mix.id
                                    },
                                )
                            }
                        }
                    }
                    Page.How -> HowPage(bottom, onBack = { back() }, onStart = { sheet = Sheet.Create })
                }
            }
        }
    }

    when (val s = sheet) {
        Sheet.Create ->
            AddArtistsSheet(
                initial = emptyList(),
                viewModel = viewModel,
                onDismiss = { sheet = null },
                onDone = {
                    sheet = null
                    if (it.isNotEmpty()) namingFor = it
                },
            )
        is Sheet.Edit -> {
            val mix = mixes.firstOrNull { it.id == s.id }
            if (mix != null) {
                AddArtistsSheet(
                    initial = mix.artists,
                    viewModel = viewModel,
                    onDismiss = { sheet = null },
                    onDone = {
                        sheet = null
                        viewModel.updateMix(mix.id, artists = it)
                    },
                )
            }
        }
        is Sheet.Remove -> {
            val mix = mixes.firstOrNull { it.id == s.id }
            if (mix != null) {
                RemoveArtistsSheet(mix = mix, onDismiss = { sheet = null }, onRemove = { artist ->
                    viewModel.updateMix(mix.id, artists = mix.artists.filterNot { it.channelId == artist.channelId })
                })
            }
        }
        null -> Unit
    }

    namingFor?.let { artists ->
        NameDialog(
            initial = "RnfMix ${mixes.size + 1}",
            onDismiss = { namingFor = null },
            onSave = { name ->
                val id = viewModel.createMix(name, artists)
                namingFor = null
                override = Page.Detail(id)
            },
        )
    }
    renaming?.let { mix ->
        NameDialog(
            initial = mix.name,
            onDismiss = { renaming = null },
            onSave = { name ->
                viewModel.updateMix(mix.id, name = name)
                renaming = null
            },
        )
    }
}

// ---------------------------------------------------------------- pages

@Composable
private fun IntroPage(
    bottom: Dp,
    onStart: () -> Unit,
    onHow: () -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp)) {
        // Studio masthead
        Row(
            Modifier.fillMaxWidth().padding(top = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(
                    painterResource(Res.drawable.rnf_logo),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(Accent),
                    modifier = Modifier.size(26.dp),
                )
                Text(stringResource(Res.string.rnfmix_title).uppercase(), color = OnScreen, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 2.4.sp)
            }
            BadgePill("AUTO-DJ ENGINE", Accent)
        }

        Spacer(Modifier.weight(1f))
        // 5-channel animated studio mixing deck console
        MixerConsoleCard()
        Spacer(Modifier.weight(1f))

        // Bottom editorial typography + side-by-side actions
        Box(Modifier.width(34.dp).height(3.dp).background(Accent))
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(Res.string.rnfmix_intro_title),
            style = typo().titleLarge,
            fontSize = 36.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.8).sp,
            color = OnScreen,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(Res.string.rnfmix_intro_text),
            style = typo().bodyLarge,
            color = OnScreen.copy(alpha = 0.7f),
            modifier = Modifier.padding(end = 24.dp),
        )
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .weight(1.2f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(Accent)
                    .clickable(onClick = onStart),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(Res.string.rnfmix_get_started) + "  →", color = OnAccent, fontWeight = FontWeight.Bold, style = typo().titleSmall)
            }
            Box(
                Modifier
                    .weight(0.95f)
                    .height(54.dp)
                    .rnfGlass(RoundedCornerShape(100.dp), tint = OnScreen)
                    .clickable(onClick = onHow),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(Res.string.rnfmix_how_it_works), color = OnScreen, fontWeight = FontWeight.SemiBold, style = typo().bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(bottom))
    }
}

@Composable
private fun MixerConsoleCard() {
    val motion = rememberInfiniteTransition(label = "mixerDeck")
    val phase by motion.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "faderPhase")
    val accent = Accent
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Column(
        Modifier
            .fillMaxWidth()
            .rnfGlass(RoundedCornerShape(28.dp), tint = OnScreen)
            .padding(20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("LIVE BLEND  •  5 CH", color = OnScreen.copy(alpha = 0.65f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
                Text("SYNC", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(
            Modifier.fillMaxWidth().height(154.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            val baseHeights = listOf(0.55f, 0.80f, 0.42f, 0.88f, 0.64f)
            val barColors = listOf(accent, secondary, tertiary, accent, secondary)
            baseHeights.forEachIndexed { i, base ->
                val wave = 0.5f + 0.5f * sin(phase + i * 1.15f)
                val level = (base * 0.6f + wave * 0.4f).coerceIn(0.22f, 0.96f)
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.weight(1f).width(22.dp), contentAlignment = Alignment.BottomCenter) {
                        // Fader rail track
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .width(6.dp)
                                .clip(CircleShape)
                                .background(OnScreen.copy(alpha = 0.14f)),
                        )
                        // Active level bar
                        Box(
                            Modifier
                                .fillMaxHeight(level)
                                .width(10.dp)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(barColors[i], barColors[i].copy(alpha = 0.4f)))),
                        )
                        // Tactile horizontal fader cap
                        Box(
                            Modifier
                                .fillMaxHeight(level)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(
                                Modifier
                                    .size(width = 22.dp, height = 8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(OnScreen)
                                    .border(1.dp, barColors[i], RoundedCornerShape(4.dp)),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("0${i + 1}", color = OnScreen.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MixesPage(
    mixes: List<Mix>,
    bottom: Dp,
    preparing: Boolean,
    onCreate: () -> Unit,
    onOpen: (Mix) -> Unit,
    onPlay: (Mix) -> Unit,
    onDelete: (Mix) -> Unit,
    onBack: () -> Unit,
) {
    val featured = mixes.firstOrNull()
    val rest = if (mixes.size > 1) mixes.drop(1) else emptyList()
    val rows = remember(rest) { rest.chunked(2) }
    val haptic = LocalHapticFeedback.current
    var actionMix by remember { mutableStateOf<Mix?>(null) }

    actionMix?.let { mix ->
        ModalBottomSheet(
            onDismissRequest = { actionMix = null },
            containerColor = SheetBg,
            contentColor = OnScreen,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    mix.name,
                    style = typo().titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnScreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(Res.string.rnfmix_artists_count, mix.artists.size),
                    style = typo().bodySmall,
                    color = OnScreen.copy(alpha = 0.6f),
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Accent.copy(alpha = 0.16f))
                        .clickable {
                            actionMix = null
                            onPlay(mix)
                        }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(RnfIcons.PlayArrow, null, tint = Accent, modifier = Modifier.size(22.dp))
                    Text("Play mix", style = typo().labelMedium, fontWeight = FontWeight.Bold, color = Accent)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(OnScreen.copy(alpha = 0.08f))
                        .clickable {
                            actionMix = null
                            onOpen(mix)
                        }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(RnfIcons.Edit, null, tint = OnScreen, modifier = Modifier.size(20.dp))
                    Text("Open & edit", style = typo().labelMedium, color = OnScreen)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFF8A80).copy(alpha = 0.12f))
                        .clickable {
                            actionMix = null
                            onDelete(mix)
                        }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(RnfIcons.Delete, null, tint = Color(0xFFFF8A80), modifier = Modifier.size(20.dp))
                    Text(stringResource(Res.string.rnfmix_delete), style = typo().labelMedium, color = Color(0xFFFF8A80))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottom),
    ) {
        item {
            // Minimal studio masthead with "+ New" pill
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                RoundButton(RnfIcons.ArrowBackIosNew, onBack)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Accent))
                    Text(
                        stringResource(Res.string.rnfmix_title).uppercase(),
                        color = OnScreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.4.sp,
                    )
                }
                Row(
                    Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(Accent)
                        .clickable(onClick = onCreate)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(RnfIcons.Add, contentDescription = null, tint = OnAccent, modifier = Modifier.size(18.dp))
                    Text("New", color = OnAccent, fontWeight = FontWeight.Bold, style = typo().bodySmall)
                }
            }

            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(bottom = 14.dp)) {
                Text(
                    stringResource(Res.string.rnfmix_your_mixes),
                    style = typo().titleLarge,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.6).sp,
                    color = OnScreen,
                    modifier = Modifier.weight(1f),
                )
                BadgePill("${mixes.size} ${if (mixes.size == 1) "MIX" else "MIXES"}", Accent)
            }
        }

        // Featured spotlight poster card for the top mix
        if (featured != null) {
            item(key = "feat_${featured.id}") {
                val shape = RoundedCornerShape(30.dp)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .padding(bottom = 18.dp)
                        .clip(shape)
                        .border(1.dp, OnScreen.copy(alpha = 0.16f), shape)
                        .combinedClickable(
                            onClick = { onOpen(featured) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                actionMix = featured
                            },
                        ),
                ) {
                    MosaicCover(featured.artists, Modifier.fillMaxSize())
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.18f), Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.88f)),
                                ),
                            ),
                    )
                    // Top spotlight badge
                    Row(
                        Modifier.align(Alignment.TopStart).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(100.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("SPOTLIGHT", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
                        }
                        MiniEqBars(color = Accent)
                    }
                    // Bottom title + play trigger
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 18.dp, bottom = 18.dp, end = 84.dp),
                    ) {
                        Text(
                            featured.name,
                            color = Color.White,
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                stringResource(Res.string.rnfmix_artists_count, featured.artists.size),
                                color = Color.White.copy(alpha = 0.82f),
                                style = typo().bodySmall,
                            )
                            Text("•", color = Color.White.copy(alpha = 0.5f), style = typo().bodySmall)
                            Text(
                                stringResource(if (featured.mode == Mode.ALTERNATE) Res.string.rnfmix_rotation else Res.string.rnfmix_smart_shuffle),
                                color = Accent,
                                fontWeight = FontWeight.Bold,
                                style = typo().bodySmall,
                            )
                        }
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Accent)
                            .clickable(enabled = !preparing) { onPlay(featured) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (preparing) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = OnAccent, strokeWidth = 2.5.dp)
                        } else {
                            Icon(RnfIcons.PlayArrow, contentDescription = null, tint = OnAccent, modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }
        }

        // 2-column vinyl shelf grid for the rest of the mixes
        if (rest.isNotEmpty()) {
            item {
                Text(
                    "ALL MIXES",
                    color = OnScreen.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp,
                    modifier = Modifier.padding(bottom = 12.dp, top = 2.dp),
                )
            }
            items(rows.size, key = { "row_$it" }) { rowIndex ->
                val pair = rows[rowIndex]
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { mix ->
                        ShelfMixCard(
                            mix = mix,
                            preparing = preparing,
                            modifier = Modifier.weight(1f),
                            onOpen = { onOpen(mix) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                actionMix = mix
                            },
                            onPlay = { onPlay(mix) },
                        )
                    }
                    if (pair.size == 1) {
                        CreateMixShelfTile(modifier = Modifier.weight(1f), onClick = onCreate)
                    }
                }
            }
        } else if (featured != null) {
            item {
                val dashedColor = OnScreen.copy(alpha = 0.28f)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(OnScreen.copy(alpha = 0.04f))
                        .border(1.dp, dashedColor, RoundedCornerShape(22.dp))
                        .clickable(onClick = onCreate)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier.size(42.dp).clip(CircleShape).background(Accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(RnfIcons.Add, contentDescription = null, tint = Accent, modifier = Modifier.size(22.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Create another mix", color = OnScreen, fontWeight = FontWeight.Bold, style = typo().titleSmall)
                        Text("Blend a different set of artists", color = OnScreen.copy(alpha = 0.6f), style = typo().bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelfMixCard(
    mix: Mix,
    preparing: Boolean,
    modifier: Modifier,
    onOpen: () -> Unit,
    onLongClick: () -> Unit,
    onPlay: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .rnfGlass(shape, tint = OnScreen)
            .combinedClickable(
                onClick = onOpen,
                onLongClick = onLongClick,
            )
            .padding(10.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp)),
        ) {
            MosaicCover(mix.artists, Modifier.fillMaxSize())
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Accent)
                    .clickable(enabled = !preparing, onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) {
                if (preparing) {
                    CircularProgressIndicator(Modifier.size(16.dp), color = OnAccent, strokeWidth = 2.dp)
                } else {
                    Icon(RnfIcons.PlayArrow, contentDescription = null, tint = OnAccent, modifier = Modifier.size(22.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            mix.name,
            style = typo().titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = OnScreen,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            stringResource(Res.string.rnfmix_artists_count, mix.artists.size),
            style = typo().bodySmall,
            color = OnScreen.copy(alpha = 0.62f),
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        BadgePill(
            stringResource(if (mix.mode == Mode.ALTERNATE) Res.string.rnfmix_rotation else Res.string.rnfmix_smart_shuffle).uppercase(),
            Accent,
        )
    }
}

@Composable
private fun CreateMixShelfTile(
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val dashedColor = OnScreen.copy(alpha = 0.35f)
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(OnScreen.copy(alpha = 0.04f))
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRoundRect(
                    color = dashedColor,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()),
                )
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(RnfIcons.Add, contentDescription = null, tint = Accent, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("New mix", style = typo().titleSmall, fontWeight = FontWeight.Bold, color = OnScreen.copy(alpha = 0.85f))
        Spacer(Modifier.height(2.dp))
        Text("Add artists", style = typo().bodySmall, color = OnScreen.copy(alpha = 0.55f))
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun MiniEqBars(color: Color) {
    val motion = rememberInfiniteTransition(label = "miniEq")
    val p by motion.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart), label = "miniEqPhase")
    Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.height(14.dp)) {
        listOf(0f, 1.8f, 3.4f).forEachIndexed { idx, offset ->
            val h = (0.35f + 0.65f * (0.5f + 0.5f * sin(p + offset))).coerceIn(0.25f, 1f)
            Box(Modifier.width(3.dp).fillMaxHeight(h).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun DetailPage(
    mix: Mix,
    bottom: Dp,
    preparing: Boolean,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onRename: () -> Unit,
    onMode: (Mode) -> Unit,
    onStart: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(RnfIcons.ArrowBackIosNew, onBack)
            Text(
                stringResource(Res.string.rnfmix_title).uppercase(),
                color = OnScreen.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            RoundButton(RnfIcons.Add, onCreate)
        }

        // Full-bleed mosaic hero card with anchored title & floating Play button
        val heroShape = RoundedCornerShape(28.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .height(228.dp)
                .clip(heroShape)
                .border(1.dp, OnScreen.copy(alpha = 0.14f), heroShape),
        ) {
            MosaicCover(mix.artists, Modifier.fillMaxSize())
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.80f)))),
            )
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp, bottom = 18.dp, end = 86.dp)
                    .clickable(onClick = onRename),
            ) {
                BadgePill(
                    stringResource(if (mix.mode == Mode.ALTERNATE) Res.string.rnfmix_rotation else Res.string.rnfmix_smart_shuffle).uppercase(),
                    Accent,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    mix.name,
                    color = Color.White,
                    fontSize = 28.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(Res.string.rnfmix_artists_count, mix.artists.size),
                    color = Color.White.copy(alpha = 0.78f),
                    style = typo().bodySmall,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            val canStart = mix.artists.isNotEmpty() && !preparing
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Accent.copy(alpha = if (canStart) 1f else 0.45f))
                    .clickable(enabled = canStart, onClick = onStart),
                contentAlignment = Alignment.Center,
            ) {
                if (preparing) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = OnAccent, strokeWidth = 2.5.dp)
                } else {
                    Icon(RnfIcons.PlayArrow, contentDescription = null, tint = OnAccent, modifier = Modifier.size(32.dp))
                }
            }
        }

        // Artist Roster strip (squarish rounded tiles)
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.rnfmix_added_artists), style = typo().titleMedium, fontWeight = FontWeight.ExtraBold, color = OnScreen)
            Text(
                stringResource(Res.string.rnfmix_remove_artists),
                style = typo().bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = OnScreen.copy(alpha = 0.7f),
                modifier = Modifier.clip(CircleShape).clickable(onClick = onRemove).padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(
                count = mix.artists.size,
                key = { idx -> "${mix.artists[idx].channelId}#$idx" },
            ) { idx ->
                val artist = mix.artists[idx]
                Column(Modifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(
                        model = artist.thumbnail.asSquareArtistImage(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(74.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(OnScreen.copy(alpha = 0.08f))
                            .border(1.dp, OnScreen.copy(alpha = 0.14f), RoundedCornerShape(20.dp)),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(artist.name, style = typo().bodySmall, color = OnScreen, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                }
            }
            item {
                Column(
                    Modifier.width(76.dp).clickable(onClick = onEdit),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val dashedColor = OnScreen.copy(alpha = 0.4f)
                    Box(
                        Modifier.size(74.dp).clip(RoundedCornerShape(20.dp)).background(OnScreen.copy(alpha = 0.05f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawRoundRect(
                                color = dashedColor,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                                ),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx()),
                            )
                        }
                        Icon(RnfIcons.Add, contentDescription = null, tint = OnScreen, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(Res.string.rnfmix_edit_artists), style = typo().bodySmall, color = OnScreen.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                }
            }
        }

        // Sleek 2-segment play mode control
        Spacer(Modifier.height(24.dp))
        Text(stringResource(Res.string.rnfmix_how_play), style = typo().titleMedium, fontWeight = FontWeight.ExtraBold, color = OnScreen)
        Text(stringResource(Res.string.rnfmix_how_play_sub), style = typo().bodySmall, color = OnScreen.copy(alpha = 0.65f), modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .rnfGlass(RoundedCornerShape(22.dp), tint = OnScreen)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SegmentButton(
                selected = mix.mode == Mode.ALTERNATE,
                icon = RnfIcons.Sync,
                label = stringResource(Res.string.rnfmix_rotation),
                modifier = Modifier.weight(1f),
            ) { onMode(Mode.ALTERNATE) }
            SegmentButton(
                selected = mix.mode == Mode.SHUFFLE,
                icon = RnfIcons.Shuffle,
                label = stringResource(Res.string.rnfmix_smart_shuffle),
                modifier = Modifier.weight(1f),
            ) { onMode(Mode.SHUFFLE) }
        }
        Text(
            text = stringResource(if (mix.mode == Mode.ALTERNATE) Res.string.rnfmix_rotation_long else Res.string.rnfmix_shuffle_long),
            style = typo().bodySmall,
            color = OnScreen.copy(alpha = 0.68f),
            modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
        )

        Spacer(Modifier.height(26.dp))
        val canStart = mix.artists.isNotEmpty() && !preparing
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(Accent.copy(alpha = if (canStart) 1f else 0.4f))
                .clickable(enabled = canStart, onClick = onStart),
            contentAlignment = Alignment.Center,
        ) {
            if (preparing) {
                CircularProgressIndicator(Modifier.size(24.dp), color = OnAccent, strokeWidth = 3.dp)
            } else {
                Text(stringResource(Res.string.rnfmix_start) + "  →", color = OnAccent, fontWeight = FontWeight.Bold, style = typo().titleMedium)
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(100.dp))
                .border(1.dp, Color(0xFFFF8A80).copy(alpha = 0.35f), RoundedCornerShape(100.dp))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(Res.string.rnfmix_delete), color = Color(0xFFFF8A80), fontWeight = FontWeight.SemiBold, style = typo().bodyMedium)
        }
        Spacer(Modifier.height(bottom))
    }
}

@Composable
private fun HowPage(
    bottom: Dp,
    onBack: () -> Unit,
    onStart: () -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp)) { RoundButton(RnfIcons.ArrowBackIosNew, onBack) }
        Spacer(Modifier.height(18.dp))
        BadgePill("GUIDE", Accent)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(Res.string.rnfmix_howto_title),
            style = typo().titleLarge,
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.6).sp,
            color = OnScreen,
            modifier = Modifier.padding(bottom = 26.dp),
        )
        TimelineStep("01", stringResource(Res.string.rnfmix_step1_title), stringResource(Res.string.rnfmix_step1_text), showLine = true)
        TimelineStep("02", stringResource(Res.string.rnfmix_step2_title), "${stringResource(Res.string.rnfmix_rotation)} · ${stringResource(Res.string.rnfmix_smart_shuffle)}", showLine = true)
        TimelineStep("03", stringResource(Res.string.rnfmix_step3_title), stringResource(Res.string.rnfmix_step3_text), showLine = false)
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(100.dp)).background(Accent).clickable(onClick = onStart),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(Res.string.rnfmix_start) + "  →", color = OnAccent, fontWeight = FontWeight.Bold, style = typo().titleMedium)
        }
        Text(
            stringResource(Res.string.rnfmix_tagline),
            style = typo().titleLarge.copy(brush = Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary))),
            fontStyle = FontStyle.Italic,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 34.dp),
        )
        Text("@2026 RnfMusic v1.0.0\nrnfverse", style = typo().bodySmall, color = OnScreen.copy(alpha = 0.4f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 24.dp))
        Spacer(Modifier.height(bottom))
    }
}

// ---------------------------------------------------------------- sheets and dialogs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddArtistsSheet(
    initial: List<MixArtist>,
    viewModel: RnfMixViewModel,
    onDismiss: () -> Unit,
    onDone: (List<MixArtist>) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val followed by viewModel.followed.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf(initial) }
    var text by remember { mutableStateOf("") }
    var tabSearch by remember { mutableStateOf(true) }
    val candidates = if (tabSearch) results else followed.filter { text.isBlank() || it.name.contains(text, ignoreCase = true) }
    val gridRows = remember(candidates) { candidates.chunked(3) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBg,
        contentColor = OnScreen,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        Box(Modifier.fillMaxWidth().heightIn(max = 680.dp)) {
            LazyColumn(
                Modifier.fillMaxWidth().navigationBarsPadding(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 92.dp),
            ) {
                item {
                    // Header with live selected count badge + close button
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(Res.string.rnfmix_add_artists_title), style = typo().titleLarge, fontWeight = FontWeight.Black)
                                if (selected.isNotEmpty()) {
                                    BadgePill("${selected.size}", Accent)
                                }
                            }
                            Text(
                                stringResource(Res.string.rnfmix_add_artists_sub),
                                style = typo().bodySmall,
                                color = OnScreen.copy(alpha = 0.65f),
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(OnScreen.copy(alpha = 0.08f))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(RnfIcons.Close, contentDescription = null, tint = OnScreen, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    // Search / Followed segmented switch
                    Row(Modifier.fillMaxWidth().rnfGlass(RoundedCornerShape(100.dp), tint = OnScreen).padding(4.dp)) {
                        TabPill(stringResource(Res.string.rnfmix_tab_search), tabSearch, Modifier.weight(1f)) { tabSearch = true }
                        TabPill(stringResource(Res.string.rnfmix_tab_followed), !tabSearch, Modifier.weight(1f)) { tabSearch = false }
                    }

                    Spacer(Modifier.height(12.dp))
                    // Pill search field with search icon & clear button
                    OutlinedTextField(
                        value = text,
                        onValueChange = {
                            text = it
                            viewModel.search(it)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(100.dp),
                        leadingIcon = { Icon(RnfIcons.Search, contentDescription = null, tint = OnScreen.copy(alpha = 0.6f), modifier = Modifier.size(20.dp)) },
                        trailingIcon = {
                            if (text.isNotEmpty()) {
                                Icon(
                                    RnfIcons.Close,
                                    contentDescription = null,
                                    tint = OnScreen.copy(alpha = 0.65f),
                                    modifier = Modifier.clip(CircleShape).clickable {
                                        text = ""
                                        viewModel.search("")
                                    }.padding(6.dp).size(18.dp),
                                )
                            }
                        },
                        placeholder = { Text(stringResource(Res.string.rnfmix_search_hint2), color = OnScreen.copy(alpha = 0.5f)) },
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Accent,
                                unfocusedBorderColor = OnScreen.copy(alpha = 0.16f),
                                focusedContainerColor = OnScreen.copy(alpha = 0.08f),
                                unfocusedContainerColor = OnScreen.copy(alpha = 0.05f),
                                focusedTextColor = OnScreen,
                                unfocusedTextColor = OnScreen,
                                cursorColor = Accent,
                            ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Compact selected chips strip with removable X badge
                    if (selected.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(Res.string.rnfmix_selected, selected.size).uppercase(),
                            color = Accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.4.sp,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(
                                count = selected.size,
                                key = { idx -> "s_${selected[idx].channelId}#$idx" },
                            ) { idx ->
                                val artist = selected[idx]
                                Column(
                                    Modifier
                                        .width(62.dp)
                                        .clickable { selected = selected.filterNot { it.channelId == artist.channelId } },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(Modifier.size(58.dp)) {
                                        AsyncImage(
                                            model = artist.thumbnail.asSquareArtistImage(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(54.dp)
                                                .align(Alignment.BottomStart)
                                                .clip(CircleShape)
                                                .border(2.dp, Accent, CircleShape),
                                        )
                                        Box(
                                            Modifier
                                                .size(20.dp)
                                                .align(Alignment.TopEnd)
                                                .clip(CircleShape)
                                                .background(OnScreen)
                                                .border(1.5.dp, SheetBg, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(RnfIcons.Close, contentDescription = null, tint = SheetBg, modifier = Modifier.size(11.dp))
                                        }
                                    }
                                    Text(
                                        artist.name,
                                        style = typo().bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(top = 3.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Text(
                        stringResource(Res.string.rnfmix_all_artists).uppercase(),
                        color = OnScreen.copy(alpha = 0.58f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                    if (tabSearch && text.isBlank()) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp)
                                .rnfGlass(RoundedCornerShape(20.dp), tint = OnScreen)
                                .padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                stringResource(Res.string.rnfmix_search_empty),
                                style = typo().bodyMedium,
                                color = OnScreen.copy(alpha = 0.65f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // 3-column visual artist poster grid
                items(gridRows.size, key = { "grow_$it" }) { rowIdx ->
                    val trio = gridRows[rowIdx]
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        trio.forEach { artist ->
                            val added = selected.any { it.channelId == artist.channelId }
                            ArtistGridTile(
                                artist = artist,
                                selected = added,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    selected = if (added) selected.filterNot { it.channelId == artist.channelId } else selected + artist
                                },
                            )
                        }
                        repeat(3 - trio.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            // Sticky bottom action dock
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(SheetBg.copy(alpha = 0f), SheetBg.copy(alpha = 0.94f), SheetBg)))
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (selected.isNotEmpty()) Accent else OnScreen.copy(alpha = 0.14f))
                        .clickable { onDone(selected) }
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        if (selected.isEmpty()) "Select artists" else "${selected.size} selected",
                        color = if (selected.isNotEmpty()) OnAccent.copy(alpha = 0.85f) else OnScreen.copy(alpha = 0.55f),
                        style = typo().bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        stringResource(Res.string.rnfmix_done) + "  →",
                        color = if (selected.isNotEmpty()) OnAccent else OnScreen.copy(alpha = 0.65f),
                        style = typo().titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistGridTile(
    artist: MixArtist,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val tileShape = RoundedCornerShape(20.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(tileShape)
                .background(OnScreen.copy(alpha = 0.08f))
                .border(if (selected) 2.5.dp else 1.dp, if (selected) Accent else OnScreen.copy(alpha = 0.12f), tileShape),
        ) {
            AsyncImage(
                model = artist.thumbnail.asSquareArtistImage(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (selected) {
                Box(Modifier.fillMaxSize().background(Accent.copy(alpha = 0.24f)))
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) Accent else Color.Black.copy(alpha = 0.52f))
                    .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (selected) RnfIcons.Check else RnfIcons.Add,
                    contentDescription = null,
                    tint = if (selected) OnAccent else Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            artist.name,
            style = typo().bodySmall,
            color = if (selected) Accent else OnScreen,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 14.sp,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemoveArtistsSheet(
    mix: Mix,
    onDismiss: () -> Unit,
    onRemove: (MixArtist) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = SheetBg, contentColor = OnScreen, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        LazyColumn(Modifier.fillMaxWidth().navigationBarsPadding(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp)) {
            item {
                Text(stringResource(Res.string.rnfmix_remove_artists), style = typo().titleLarge, fontWeight = FontWeight.Black)
                Text(stringResource(Res.string.rnfmix_remove_subtitle), style = typo().bodySmall, color = OnScreen.copy(alpha = 0.65f), modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))
                Text(stringResource(Res.string.rnfmix_added_artists), style = typo().titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 6.dp))
            }
            items(
                count = mix.artists.size,
                key = { idx -> "r_${mix.artists[idx].channelId}#$idx" },
            ) { idx ->
                val artist = mix.artists[idx]
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .rnfGlass(RoundedCornerShape(18.dp), tint = OnScreen)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = artist.thumbnail.asSquareArtistImage(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(OnScreen.copy(alpha = 0.08f)),
                    )
                    Text(artist.name, style = typo().bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                    Box(Modifier.size(34.dp).rnfGlass(CircleShape, tint = OnScreen).clickable { onRemove(artist) }, contentAlignment = Alignment.Center) {
                        Text("–", color = OnScreen, fontSize = 20.sp)
                    }
                }
            }
            item {
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(100.dp)).background(Accent).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(Res.string.rnfmix_done), color = OnAccent, fontWeight = FontWeight.Bold, style = typo().titleMedium) }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun NameDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.rnfmix_rename)) },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, placeholder = { Text(stringResource(Res.string.rnfmix_name_hint)) })
        },
        confirmButton = { TextButton(onClick = { onSave(name) }) { Text(stringResource(Res.string.rnfmix_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

// ---------------------------------------------------------------- reusable studio pieces

@Composable
private fun MosaicCover(
    artists: List<MixArtist>,
    modifier: Modifier,
) {
    val urls = artists.mapNotNull { it.thumbnail?.takeIf(String::isNotBlank) }.take(4)
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
        when (urls.size) {
            0 ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Image(painterResource(Res.drawable.rnf_logo), contentDescription = null, colorFilter = ColorFilter.tint(Accent), modifier = Modifier.size(34.dp))
                }
            1 -> AsyncImage(urls[0].asSquareArtistImage(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            2 ->
                Row(Modifier.fillMaxSize()) {
                    AsyncImage(urls[0].asSquareArtistImage(), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                    AsyncImage(urls[1].asSquareArtistImage(), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            3 ->
                Row(Modifier.fillMaxSize()) {
                    AsyncImage(urls[0].asSquareArtistImage(), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        AsyncImage(urls[1].asSquareArtistImage(), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxWidth())
                        AsyncImage(urls[2].asSquareArtistImage(), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxWidth())
                    }
                }
            else ->
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        AsyncImage(urls[0].asSquareArtistImage(), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                        AsyncImage(urls[1].asSquareArtistImage(), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        AsyncImage(urls[2].asSquareArtistImage(), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                        AsyncImage(urls[3].asSquareArtistImage(), null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
        }
    }
}

@Composable
private fun BadgePill(
    label: String,
    accent: Color,
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(100.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(label, color = accent, fontSize = 9.5.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp, maxLines = 1)
    }
}

@Composable
private fun RoundButton(
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(42.dp).rnfGlass(CircleShape, tint = OnScreen).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = OnScreen, modifier = Modifier.size(18.dp)) }
}

@Composable
private fun TabPill(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier.height(38.dp).clip(RoundedCornerShape(100.dp)).background(if (selected) Accent else Color.Transparent).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = if (selected) OnAccent else OnScreen, fontWeight = FontWeight.Bold) }
}

@Composable
private fun SegmentButton(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .height(46.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) OnAccent else OnScreen, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, color = if (selected) OnAccent else OnScreen, fontWeight = FontWeight.Bold, style = typo().bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TimelineStep(
    number: String,
    title: String,
    text: String,
    showLine: Boolean,
) {
    Row(Modifier.fillMaxWidth().padding(bottom = if (showLine) 8.dp else 0.dp), verticalAlignment = Alignment.Top) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(44.dp)) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Accent.copy(alpha = 0.16f))
                    .border(1.5.dp, Accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(number, color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
            if (showLine) {
                Box(Modifier.width(2.dp).height(64.dp).padding(vertical = 6.dp).background(Accent.copy(alpha = 0.45f)))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(
            Modifier
                .weight(1f)
                .padding(bottom = if (showLine) 14.dp else 0.dp)
                .rnfGlass(RoundedCornerShape(22.dp), tint = OnScreen)
                .padding(16.dp),
        ) {
            Text(title, style = typo().titleMedium, fontWeight = FontWeight.ExtraBold, color = OnScreen)
            Text(text, style = typo().bodyMedium, color = OnScreen.copy(alpha = 0.68f), modifier = Modifier.padding(top = 4.dp))
        }
    }
}
