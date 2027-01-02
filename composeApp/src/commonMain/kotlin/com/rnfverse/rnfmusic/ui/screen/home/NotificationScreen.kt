package com.rnfverse.rnfmusic.ui.screen.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rnfverse.domain.data.entities.NotificationEntity
import com.rnfverse.rnfmusic.expect.ui.DesktopMiniPlayerClearance
import com.rnfverse.rnfmusic.expect.ui.VerticalScrollBar
import com.rnfverse.rnfmusic.extension.barBlurStyle
import com.rnfverse.rnfmusic.extension.formatTimeAgo
import com.rnfverse.rnfmusic.extension.titleMarquee
import com.rnfverse.rnfmusic.ui.component.CenterLoadingBox
import com.rnfverse.rnfmusic.ui.component.EndOfPage
import com.rnfverse.rnfmusic.ui.component.RippleIconButton
import com.rnfverse.rnfmusic.ui.component.SwipeToRemoveQueueItem
import com.rnfverse.rnfmusic.ui.component.asSquareArtistImage
import com.rnfverse.rnfmusic.ui.component.rememberHolderPainter
import com.rnfverse.rnfmusic.ui.icon.ArrowBackIosNew
import com.rnfverse.rnfmusic.ui.icon.Delete
import com.rnfverse.rnfmusic.ui.icon.MoreVert
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.icon.RssFeed
import com.rnfverse.rnfmusic.ui.navigation.destination.list.AlbumDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.list.ArtistDestination
import com.rnfverse.rnfmusic.ui.theme.ArtworkShape
import com.rnfverse.rnfmusic.ui.theme.LocalLiquidGlassEnabled
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.NotificationViewModel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.album
import rnfmusic.composeapp.generated.resources.new_release
import rnfmusic.composeapp.generated.resources.no_notification
import rnfmusic.composeapp.generated.resources.notification
import rnfmusic.composeapp.generated.resources.singles

private enum class NotificationFilter(val label: String) {
    ALL("All"),
    RELEASES("Releases"),
    UPDATES("Updates"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    navController: NavController,
    viewModel: NotificationViewModel = koinViewModel(),
) {
    val listNotification by viewModel.listNotification.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val hazeState = rememberHazeState()
    val haptic = LocalHapticFeedback.current
    var topAppBarHeight by remember { mutableStateOf(0.dp) }
    var selectedFilter by remember { mutableStateOf(NotificationFilter.ALL) }
    var headerMenuOpen by remember { mutableStateOf(false) }

    val isAtTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    }

    val filteredList =
        remember(listNotification, selectedFilter) {
            listNotification?.let { list ->
                when (selectedFilter) {
                    NotificationFilter.ALL -> list
                    NotificationFilter.RELEASES -> list.filter { it.type != NotificationEntity.TYPE_BLOG }
                    NotificationFilter.UPDATES -> list.filter { it.type == NotificationEntity.TYPE_BLOG }
                }
            }
        }
    var clearAllDelays by remember { mutableStateOf<Map<Long, Long>>(emptyMap()) }
    LaunchedEffect(clearAllDelays.isNotEmpty()) {
        if (clearAllDelays.isNotEmpty()) {
            val maxDelay = clearAllDelays.values.maxOrNull() ?: 0L
            kotlinx.coroutines.delay(maxDelay + 960L)
            // Ensure off-screen notifications not composed in the LazyColumn are also cleared.
            clearAllDelays.keys.forEach { viewModel.delete(it) }
            clearAllDelays = emptyMap()
        }
    }

    // App-theme ambient gradient fading cleanly into the theme background.
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.background
    val onSurfaceColor = MaterialTheme.colorScheme.onBackground
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to primaryColor.copy(alpha = 0.30f),
                    0.30f to primaryColor.copy(alpha = 0.12f),
                    0.64f to surfaceColor.copy(alpha = 0.96f),
                    1.0f to surfaceColor,
                ),
            ),
    )

    Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
        Crossfade(targetState = filteredList, label = "notificationList") { list ->
            when {
                list == null -> {
                    Box(Modifier.fillMaxSize()) {
                        CenterLoadingBox(modifier = Modifier.align(Alignment.Center))
                    }
                }
                list.isNotEmpty() -> {
                    LazyColumn(
                        state = listState,
                        contentPadding =
                            PaddingValues(
                                start = 0.dp,
                                end = 0.dp,
                                top = topAppBarHeight + 6.dp,
                                bottom = 24.dp,
                            ),
                    ) {
                        items(list, key = { n -> n.id }) { notification ->
                            val clearDelay = clearAllDelays[notification.id]
                            DismissibleNotification(
                                notification = notification,
                                navController = navController,
                                triggerVaporize = clearDelay != null,
                                staggerDelayMs = clearDelay ?: 0L,
                                onDelete = {
                                    if (clearDelay != null) {
                                        clearAllDelays = clearAllDelays - notification.id
                                    }
                                    viewModel.delete(notification.id)
                                },
                                modifier = Modifier.animateItem(),
                            )
                        }
                        item {
                            EndOfPage()
                        }
                    }
                    VerticalScrollBar(
                        scrollState = listState,
                        modifier = Modifier.padding(top = topAppBarHeight, bottom = DesktopMiniPlayerClearance),
                    )
                }
                else -> {
                    Box(Modifier.fillMaxSize()) {
                        Text(
                            text = stringResource(Res.string.no_notification),
                            style = typo().titleMedium,
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
            }
        }
    }

    // Floating top bar + filter chip row.
    val barTint = surfaceColor
    AnimatedContent(
        targetState = isAtTop,
        transitionSpec = { fadeIn(tween(240)).togetherWith(fadeOut(tween(240))) },
        label = "notificationTopBar",
    ) { atTop ->
        Column(
            Modifier
                .then(
                    if (atTop) {
                        Modifier
                    } else {
                        Modifier.hazeBlur(HazeInput.Sources(hazeState), barBlurStyle(barTint, 0.42f))
                    },
                ).onGloballyPositioned { coordinates ->
                    topAppBarHeight = with(density) { coordinates.size.height.toDp() }
                },
        ) {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.notification),
                        style = typo().titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 21.sp),
                        color = Color.White,
                    )
                },
                navigationIcon = {
                    RippleIconButton(
                        imageVector = RnfIcons.ArrowBackIosNew,
                        tint = Color.White,
                    ) {
                        navController.navigateUp()
                    }
                },
                actions = {
                    Box {
                        RippleIconButton(
                            imageVector = RnfIcons.MoreVert,
                            tint = Color.White,
                        ) {
                            headerMenuOpen = true
                        }
                        if (headerMenuOpen) {
                            BouncyGlassDropdownMenu(
                                expanded = headerMenuOpen,
                                onDismissRequest = { headerMenuOpen = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Clear all notifications", color = Color.White) },
                                    leadingIcon = { Icon(RnfIcons.Delete, contentDescription = null, tint = Color(0xFFFF8A80)) },
                                    enabled = !listNotification.isNullOrEmpty(),
                                    onClick = {
                                        headerMenuOpen = false
                                        val allIds = listNotification?.map { it.id }.orEmpty()
                                        if (allIds.isNotEmpty()) {
                                            clearAllDelays =
                                                allIds.mapIndexed { idx, id ->
                                                    id to (idx * 65L).coerceAtMost(520L)
                                                }.toMap()
                                        }
                                    },
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            ) {
                items(NotificationFilter.entries) { filter ->
                    val selected = filter == selectedFilter
                    Box(
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) primaryColor else onSurfaceColor.copy(alpha = 0.14f),
                                ).clickable {
                                    if (!selected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedFilter = filter
                                    }
                                }.padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = filter.label,
                            color = if (selected) onPrimaryColor else onSurfaceColor,
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BouncyGlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val glassOn = LocalLiquidGlassEnabled.current
    val popScale = remember { Animatable(0.84f) }
    val popAlpha = remember { Animatable(0f) }
    LaunchedEffect(expanded) {
        if (expanded) {
            popScale.snapTo(0.84f)
            popAlpha.snapTo(0f)
            launch { popScale.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = 460f)) }
            launch { popAlpha.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 520f)) }
        }
    }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(18.dp),
        containerColor = if (glassOn) Color(0xFF1E1714).copy(alpha = 0.84f) else Color(0xFF1D1B1A),
        modifier =
            Modifier
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                    alpha = popAlpha.value
                    transformOrigin = TransformOrigin(0.9f, 0f)
                }.border(
                    1.dp,
                    Color.White.copy(alpha = if (glassOn) 0.28f else 0.12f),
                    RoundedCornerShape(18.dp),
                ),
        content = content,
    )
}

@Composable
fun NotificationItem(
    notification: NotificationEntity,
    navController: NavController,
    onDelete: (() -> Unit)? = null,
) {
    if (notification.type == NotificationEntity.TYPE_BLOG) {
        BlogNotificationItem(notification = notification, onDelete = onDelete)
        return
    }
    val uriHandler = LocalUriHandler.current
    var menuOpen by remember { mutableStateOf(false) }
    val latestRelease = remember(notification.single, notification.album) {
        notification.single.firstOrNull() ?: notification.album.firstOrNull()
    }
    val totalReleases = notification.single.size + notification.album.size
    val subtitleText =
        if (latestRelease != null) {
            val title = latestRelease["title"].orEmpty()
            val extra = if (totalReleases > 1) " (+${totalReleases - 1} more)" else ""
            if (title.isNotBlank()) "New release: $title$extra" else "New release$extra"
        } else {
            stringResource(Res.string.new_release)
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable {
                    navController.navigate(ArtistDestination(channelId = notification.channelId))
                }.padding(start = 16.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // Left circular artist avatar
        val thumb = notification.thumbnail.asSquareArtistImage()
        AsyncImage(
            model =
                ImageRequest
                    .Builder(LocalPlatformContext.current)
                    .data(thumb)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .diskCacheKey(thumb)
                    .crossfade(true)
                    .build(),
            placeholder = rememberHolderPainter(),
            error = rememberHolderPainter(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .padding(top = 2.dp)
                    .size(40.dp)
                    .clip(CircleShape),
        )
        Spacer(Modifier.width(12.dp))
        // Middle: title + subtitle + muted timestamp
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = notification.name,
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitleText,
                color = Color.White.copy(alpha = 0.86f),
                fontSize = 13.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = notification.time.formatTimeAgo(),
                color = Color.White.copy(alpha = 0.56f),
                fontSize = 12.sp,
            )
        }
        // Right rounded-rect thumbnail of latest release
        val releaseThumb = latestRelease?.get("thumbnails")
        val releaseBrowseId = latestRelease?.get("browseId").orEmpty()
        if (!releaseThumb.isNullOrBlank()) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(releaseThumb)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(releaseThumb)
                        .crossfade(true)
                        .build(),
                placeholder = rememberHolderPainter(),
                error = rememberHolderPainter(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = releaseBrowseId.isNotBlank()) {
                            navController.navigate(AlbumDestination(browseId = releaseBrowseId))
                        },
            )
            Spacer(Modifier.width(2.dp))
        }
        // Overflow ⋮ menu
        Box {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { menuOpen = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RnfIcons.MoreVert,
                    contentDescription = "More",
                    tint = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(18.dp),
                )
            }
            if (menuOpen) {
                BouncyGlassDropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Open artist", color = Color.White) },
                        onClick = {
                            menuOpen = false
                            navController.navigate(ArtistDestination(channelId = notification.channelId))
                        },
                    )
                    if (releaseBrowseId.isNotBlank()) {
                        DropdownMenuItem(
                            text = { Text("Open release", color = Color.White) },
                            onClick = {
                                menuOpen = false
                                navController.navigate(AlbumDestination(browseId = releaseBrowseId))
                            },
                        )
                    }
                    if (onDelete != null) {
                        DropdownMenuItem(
                            text = { Text("Remove", color = Color(0xFFFF8A80)) },
                            leadingIcon = { Icon(RnfIcons.Delete, contentDescription = null, tint = Color(0xFFFF8A80)) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BlogNotificationItem(
    notification: NotificationEntity,
    onDelete: (() -> Unit)? = null,
) {
    val uriHandler = LocalUriHandler.current
    val link = notification.link
    val isWebLink = link != null && (link.startsWith("http://", ignoreCase = true) || link.startsWith("https://", ignoreCase = true))
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = isWebLink) {
                    if (isWebLink && link != null) runCatching { uriHandler.openUri(link) }
                }.padding(start = 16.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // Red rounded badge icon mirroring YouTube's announcement badge in the reference screenshot
        Box(
            modifier =
                Modifier
                    .padding(top = 4.dp)
                    .size(width = 40.dp, height = 28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFE53935)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = RnfIcons.RssFeed,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = notification.name,
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            notification.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = desc,
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = notification.time.formatTimeAgo(),
                color = Color.White.copy(alpha = 0.56f),
                fontSize = 12.sp,
            )
        }
        Box {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { menuOpen = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RnfIcons.MoreVert,
                    contentDescription = "More",
                    tint = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(18.dp),
                )
            }
            if (menuOpen) {
                BouncyGlassDropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    if (!link.isNullOrEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Open update", color = Color.White) },
                            onClick = {
                                menuOpen = false
                                uriHandler.openUri(link)
                            },
                        )
                    }
                    if (onDelete != null) {
                        DropdownMenuItem(
                            text = { Text("Remove", color = Color(0xFFFF8A80)) },
                            leadingIcon = { Icon(RnfIcons.Delete, contentDescription = null, tint = Color(0xFFFF8A80)) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ItemAlbumNotification(
    isAlbum: Boolean,
    browseId: String,
    title: String,
    thumbnail: String?,
    navController: NavController,
) {
    Box(
        modifier =
            Modifier.clickable {
                navController.navigate(AlbumDestination(browseId = browseId))
            },
    ) {
        Column(Modifier.padding(5.dp)) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(thumbnail)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(thumbnail)
                        .crossfade(true)
                        .build(),
                placeholder = rememberHolderPainter(),
                error = rememberHolderPainter(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(150.dp)
                        .clip(ArtworkShape),
            )
            Text(
                text = title,
                style = typo().titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier =
                    Modifier
                        .width(150.dp)
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .padding(top = 10.dp)
                        .titleMarquee(
                            iterations = Int.MAX_VALUE,
                            animationMode = MarqueeAnimationMode.Immediately,
                        ).focusable(),
            )
            Text(
                text = if (isAlbum) stringResource(Res.string.album) else stringResource(Res.string.singles),
                style = typo().bodySmall,
                maxLines = 1,
                modifier =
                    Modifier
                        .width(150.dp)
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .padding(top = 10.dp)
                        .titleMarquee(
                            iterations = Int.MAX_VALUE,
                            animationMode = MarqueeAnimationMode.Immediately,
                        ).focusable(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DismissibleNotification(
    notification: NotificationEntity,
    navController: NavController,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    triggerVaporize: Boolean = false,
    staggerDelayMs: Long = 0L,
) {
    var menuVaporize by remember(notification.id) { mutableStateOf(false) }
    SwipeToRemoveQueueItem(
        onRemove = onDelete,
        modifier = modifier,
        triggerVaporize = triggerVaporize || menuVaporize,
        staggerDelayMs = if (menuVaporize) 0L else staggerDelayMs,
    ) {
        NotificationItem(
            notification = notification,
            navController = navController,
            onDelete = { menuVaporize = true },
        )
    }
}
