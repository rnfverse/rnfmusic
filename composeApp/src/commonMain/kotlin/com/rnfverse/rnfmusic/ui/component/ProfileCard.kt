package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rnfverse.rnfmusic.auth.AuthBridge
import com.rnfverse.rnfmusic.ui.icon.ArrowForwardIos
import com.rnfverse.rnfmusic.ui.icon.Person
import com.rnfverse.rnfmusic.ui.icon.SimpIcons
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.ProfileViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.guest
import rnfmusic.composeapp.generated.resources.profile_edit_subtitle

/** The round profile picture: the photo the user chose, or a person glyph when there is none. */
@Composable
fun ProfileAvatar(
    photo: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val base = modifier.size(size).clip(CircleShape)
    if (photo.isNotBlank()) {
        AsyncImage(
            model =
                ImageRequest
                    .Builder(LocalPlatformContext.current)
                    .data(photo)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .diskCacheKey(photo)
                    .crossfade(true)
                    .build(),
            placeholder = rememberHolderPainter(),
            error = rememberHolderPainter(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = base,
        )
    } else {
        Box(
            modifier = base.background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SimpIcons.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size * 0.55f),
            )
        }
    }
}

/**
 * The card at the top of Settings: picture, name, email and a chevron; it opens the Profile page.
 * The name is the one chosen there, else the account's, else "Guest"; the line under it is the
 * account's email, or an invitation to edit when nobody is signed in.
 */
@Composable
fun ProfileCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = koinInject(),
) {
    val chosenName by viewModel.name.collectAsStateWithLifecycle()
    val photo by viewModel.photo.collectAsStateWithLifecycle()
    val account by AuthBridge.user.collectAsStateWithLifecycle()
    val name = chosenName.ifBlank { account?.name.orEmpty() }.ifBlank { stringResource(Res.string.guest) }
    val subtitle = account?.email?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.profile_edit_subtitle)
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ProfileAvatar(photo = photo, size = 48.dp)
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = typo().titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = typo().bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = SimpIcons.ArrowForwardIos,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
    }
}
