package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rnfverse.domain.manager.DataStoreManager
import com.rnfverse.domain.utils.LocalResource
import com.rnfverse.rnfmusic.ui.icon.PeopleAlt
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.SettingsViewModel
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.add_an_account
import rnfmusic.composeapp.generated.resources.cancel
import rnfmusic.composeapp.generated.resources.guest
import rnfmusic.composeapp.generated.resources.keep_your_youtube_playlist_offline
import rnfmusic.composeapp.generated.resources.keep_your_youtube_playlist_offline_description
import rnfmusic.composeapp.generated.resources.loading
import rnfmusic.composeapp.generated.resources.manage_your_youtube_accounts
import rnfmusic.composeapp.generated.resources.no_account
import rnfmusic.composeapp.generated.resources.send_back_listening_data_to_google
import rnfmusic.composeapp.generated.resources.signed_in
import rnfmusic.composeapp.generated.resources.sync_follow_to_youtube
import rnfmusic.composeapp.generated.resources.sync_follow_to_youtube_description
import rnfmusic.composeapp.generated.resources.upload_your_listening_history_to_youtube_music_server_it_will_make_yt_music_recommendation_system_better_working_only_if_logged_in
import rnfmusic.composeapp.generated.resources.youtube_account

/**
 * The YouTube login settings that also live in Settings, with the same switches and the same view
 * model calls: which YouTube account is used (or guest), mirroring follows to YouTube, sending
 * listening data back to Google, and keeping YouTube playlists offline.
 */
@Composable
fun YouTubeSettingsSection(
    settingsViewModel: SettingsViewModel,
    onAddAccount: () -> Unit,
    modifier: Modifier = Modifier,
    wrappedInCard: Boolean = true,
) {
    LaunchedEffect(settingsViewModel) {
        settingsViewModel.getLoggedIn()
        settingsViewModel.getSyncFollowToYouTube()
        settingsViewModel.getSendBackToGoogle()
        settingsViewModel.getKeepYouTubePlaylistOffline()
        settingsViewModel.getAllGoogleAccount()
    }

    val loggedIn by settingsViewModel.loggedIn.collectAsStateWithLifecycle()
    val syncFollowToYouTube by settingsViewModel.syncFollowToYouTube.collectAsStateWithLifecycle()
    val keepPlaylistOffline by settingsViewModel.keepYouTubePlaylistOffline.collectAsStateWithLifecycle()
    val sendData by remember { settingsViewModel.sendBackToGoogle.map { it == DataStoreManager.TRUE } }
        .collectAsStateWithLifecycle(initialValue = false)
    var showAccounts by remember { mutableStateOf(false) }

    val rows: @Composable () -> Unit = {
        SettingItem(
            title = stringResource(Res.string.youtube_account),
            subtitle = stringResource(Res.string.manage_your_youtube_accounts),
            onClick = {
                settingsViewModel.getAllGoogleAccount()
                showAccounts = true
            },
        )
        SettingItem(
            title = stringResource(Res.string.sync_follow_to_youtube),
            subtitle = stringResource(Res.string.sync_follow_to_youtube_description),
            smallSubtitle = true,
            switch = (syncFollowToYouTube to { settingsViewModel.setSyncFollowToYouTube(it) }),
            // Writing to someone's YouTube account needs a session, so the row is dead while signed out.
            isEnable = loggedIn == DataStoreManager.TRUE,
        )
        SettingItem(
            title = stringResource(Res.string.send_back_listening_data_to_google),
            subtitle =
                stringResource(
                    Res.string
                        .upload_your_listening_history_to_youtube_music_server_it_will_make_yt_music_recommendation_system_better_working_only_if_logged_in,
                ),
            smallSubtitle = true,
            switch = (sendData to { settingsViewModel.setSendBackToGoogle(it) }),
        )
        SettingItem(
            title = stringResource(Res.string.keep_your_youtube_playlist_offline),
            subtitle = stringResource(Res.string.keep_your_youtube_playlist_offline_description),
            switch = (keepPlaylistOffline to { settingsViewModel.setKeepYouTubePlaylistOffline(it) }),
        )
    }

    if (wrappedInCard) {
        SettingGroup(title = stringResource(Res.string.youtube_account), modifier = modifier) {
            rows()
        }
    } else {
        Column(modifier = modifier.fillMaxWidth()) {
            rows()
        }
    }

    if (showAccounts) {
        YouTubeAccountsDialog(
            settingsViewModel = settingsViewModel,
            onDismiss = { showAccounts = false },
            onAddAccount = {
                showAccounts = false
                onAddAccount()
            },
        )
    }
}

/** Pick which YouTube account the app uses, or none (guest). Logging out is in the Accounts rows. */
@Composable
private fun YouTubeAccountsDialog(
    settingsViewModel: SettingsViewModel,
    onDismiss: () -> Unit,
    onAddAccount: () -> Unit,
) {
    val googleAccounts by settingsViewModel.googleAccounts.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.youtube_account)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (googleAccounts is LocalResource.Success) {
                    val accounts = googleAccounts.data.orEmpty()
                    if (accounts.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.no_account),
                            style = typo().bodyMedium,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                    accounts.forEach { account ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { settingsViewModel.setUsedAccount(account) }
                                    .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AsyncImage(
                                model =
                                    ImageRequest
                                        .Builder(LocalPlatformContext.current)
                                        .data(account.thumbnailUrl)
                                        .crossfade(true)
                                        .build(),
                                placeholder = rememberVectorPainter(RnfIcons.PeopleAlt),
                                error = rememberVectorPainter(RnfIcons.PeopleAlt),
                                contentDescription = account.name,
                                modifier = Modifier.size(44.dp).clip(CircleShape),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(account.name, style = typo().labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(account.email, style = typo().bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (account.isUsed) {
                                Text(
                                    text = stringResource(Res.string.signed_in),
                                    style = typo().bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    settingsViewModel.setUsedAccount(null)
                                    onDismiss()
                                }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(Res.string.guest), style = typo().bodyLarge)
                    }
                } else {
                    Text(stringResource(Res.string.loading), style = typo().bodyMedium, modifier = Modifier.padding(vertical = 12.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAddAccount) {
                Text(stringResource(Res.string.add_an_account), color = LocalContentColor.current)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel), color = LocalContentColor.current)
            }
        },
    )
}
