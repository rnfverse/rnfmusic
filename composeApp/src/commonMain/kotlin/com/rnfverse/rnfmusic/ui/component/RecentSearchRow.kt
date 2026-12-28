package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rnfverse.rnfmusic.ui.icon.AddCircleOutline
import com.rnfverse.rnfmusic.ui.icon.Close
import com.rnfverse.rnfmusic.ui.icon.Explicit
import com.rnfverse.rnfmusic.ui.icon.SimpIcons
import com.rnfverse.rnfmusic.ui.theme.ArtworkShape
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.RecentSearch
import org.jetbrains.compose.resources.stringResource
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.add_to_queue
import rnfmusic.composeapp.generated.resources.album
import rnfmusic.composeapp.generated.resources.artist
import rnfmusic.composeapp.generated.resources.delete
import rnfmusic.composeapp.generated.resources.playlist
import rnfmusic.composeapp.generated.resources.podcast
import rnfmusic.composeapp.generated.resources.recent_search_video
import rnfmusic.composeapp.generated.resources.song

/**
 * One thing the user opened from Search: cover (round for an artist), title, "Song • Artists", and
 * on the right a + (add to queue, songs and videos only) and an X that forgets the entry.
 */
@Composable
fun RecentSearchRow(
    item: RecentSearch,
    onClick: () -> Unit,
    onAddToQueue: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    val label =
        when (item.kind) {
            RecentSearch.SONG -> stringResource(Res.string.song)
            RecentSearch.VIDEO -> stringResource(Res.string.recent_search_video)
            RecentSearch.ARTIST -> stringResource(Res.string.artist)
            RecentSearch.ALBUM -> item.extra.ifBlank { stringResource(Res.string.album) }
            RecentSearch.PODCAST -> stringResource(Res.string.podcast)
            else -> stringResource(Res.string.playlist)
        }
    val subtitle = listOf(label, item.by).filter { it.isNotBlank() }.joinToString(" • ")

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model =
                ImageRequest
                    .Builder(LocalPlatformContext.current)
                    .data(item.thumb.ifBlank { null })
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .diskCacheKey(item.thumb)
                    .crossfade(true)
                    .build(),
            placeholder = rememberHolderPainter(),
            error = rememberHolderPainter(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(if (item.kind == RecentSearch.ARTIST) CircleShape else ArtworkShape),
        )
        Spacer(Modifier.width(24.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = typo().labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (item.explicit) {
                    Icon(
                        SimpIcons.Explicit,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = subtitle,
                    style = typo().bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onAddToQueue != null) {
            IconButton(onClick = onAddToQueue, modifier = Modifier.size(40.dp)) {
                Icon(
                    SimpIcons.AddCircleOutline,
                    contentDescription = stringResource(Res.string.add_to_queue),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
            Icon(
                SimpIcons.Close,
                contentDescription = stringResource(Res.string.delete),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
