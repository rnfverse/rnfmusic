package com.rnfverse.rnfmusic.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rnfverse.rnfmusic.auth.CloudBridge
import com.rnfverse.rnfmusic.viewModel.CloudViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Shows a QR code for a playlist.
 * If the playlist is already synced to YouTube, generates the YouTube playlist QR immediately (works offline/signed-out too).
 * Otherwise uploads a shared snapshot through CloudViewModel and displays its RnfMusic share code QR.
 */
@Composable
fun PlaylistQrDialog(
    playlistId: Long,
    title: String,
    cover: String?,
    ytPlaylistId: String? = null,
    onDismiss: () -> Unit,
    viewModel: CloudViewModel = koinViewModel(),
) {
    val code by viewModel.shared.collectAsStateWithLifecycle()
    val shareStatus by viewModel.shareStatus.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val cleanYtId = ytPlaylistId?.replaceFirst("VL", "")?.takeIf { it.isNotBlank() }
    val signedIn = CloudBridge.store?.userId() != null

    LaunchedEffect(playlistId, cleanYtId) {
        viewModel.shared.value = null
        viewModel.shareStatus.value = ""
        if (cleanYtId == null && signedIn) {
            viewModel.share(playlistId)
        }
    }

    val tracks = playlists.firstOrNull { it.id == playlistId }?.tracks.orEmpty()
    val payload =
        when {
            cleanYtId != null -> "https://music.youtube.com/playlist?list=$cleanYtId"
            code != null -> "rnfmusic-playlist:$code"
            else -> null
        }
    val statusText =
        when {
            cleanYtId != null -> ""
            !signedIn -> "Sign in to RnfMusic in Profile or sync this playlist to YouTube to share it."
            shareStatus.isNotEmpty() -> shareStatus
            else -> "Creating your code…"
        }

    QrShareDialog(
        title = title,
        payload = payload,
        coverUrls = listOfNotNull(cover?.takeIf { it.startsWith("http") }) + tracks.take(3).map { "https://i.ytimg.com/vi/$it/hqdefault.jpg" },
        onDismiss = onDismiss,
        status = statusText,
        codeText = if (cleanYtId != null) "YouTube Music playlist" else code?.let { "Code: $it" },
    )
}
