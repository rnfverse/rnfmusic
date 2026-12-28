package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rnfverse.domain.repository.LibrarySyncPhoneRepository
import com.rnfverse.domain.repository.LoginSyncSenderRepository
import com.rnfverse.rnfmusic.Platform
import com.rnfverse.rnfmusic.auth.CloudBridge
import com.rnfverse.rnfmusic.expect.ui.LibrarySyncDialog
import com.rnfverse.rnfmusic.expect.ui.LoginSyncDialog
import com.rnfverse.rnfmusic.expect.ui.PlaylistQrScanner
import com.rnfverse.rnfmusic.getPlatform
import com.rnfverse.rnfmusic.viewModel.CloudViewModel
import com.rnfverse.rnfmusic.viewModel.SharedViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private enum class Found { NOTHING, PLAYLIST, SIGN_IN, LIBRARY }

/**
 * One scanner for every RnfMusic code: a shared playlist, a song, desktop sign-in and library sync.
 * The two desktop flows have their own screens with a camera, which pick the same code straight up.
 */
@Composable
fun ScanDialog(
    onDismiss: () -> Unit,
    onOpenPlaylist: ((String) -> Unit)? = null,
) {
    var found by remember { mutableStateOf(Found.NOTHING) }
    var problem by remember { mutableStateOf("") }
    var scanning by remember { mutableStateOf(true) }
    var code by remember { mutableStateOf("") }
    val phone = getPlatform() == Platform.Android
    val loginSync = if (phone) koinInject<LoginSyncSenderRepository>() else null
    val librarySync = if (phone) koinInject<LibrarySyncPhoneRepository>() else null
    val player = koinInject<SharedViewModel>()

    when {
        found == Found.SIGN_IN -> LoginSyncDialog(onDismiss = onDismiss)
        found == Found.LIBRARY -> LibrarySyncDialog(onDismiss = onDismiss)
        found == Found.PLAYLIST && CloudBridge.store != null -> ImportDialog(code, onDismiss)
        scanning ->
            PlaylistQrScanner(
                onCode = { raw ->
                    val text = raw.trim()
                    val song = Regex("""(?:music\.youtube\.com/watch\?v=|youtu\.be/|youtube\.com/watch\?v=)([A-Za-z0-9_-]{11})""").find(text)
                    val ytPlaylist = Regex("""(?:music\.youtube\.com|youtube\.com)/playlist\?list=([A-Za-z0-9_-]+)""").find(text)
                    val plainShareCode = Regex("""^[A-Za-z0-9]{6,14}$""").matches(text)
                    when {
                        text.startsWith("rnfmusic-playlist:") -> {
                            code = text.substringAfter(':').trim()
                            found = Found.PLAYLIST
                        }
                        ytPlaylist != null && onOpenPlaylist != null -> {
                            onOpenPlaylist(ytPlaylist.groupValues[1])
                            onDismiss()
                        }
                        song != null -> {
                            player.loadSharedMediaItem(song.groupValues[1])
                            onDismiss()
                        }
                        loginSync?.isInvite(text) == true -> found = Found.SIGN_IN
                        librarySync?.isPairingCode(text) == true -> found = Found.LIBRARY
                        plainShareCode && CloudBridge.store != null -> {
                            code = text.uppercase()
                            found = Found.PLAYLIST
                        }
                        else -> {
                            problem = "That QR code is not one RnfMusic can open."
                            scanning = false
                        }
                    }
                },
                onDismiss = onDismiss,
            )
        else ->
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Add by code") },
                text = {
                    Column {
                        if (problem.isNotEmpty()) Text(problem)
                        OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Playlist code") }, singleLine = true)
                    }
                },
                confirmButton = {
                    TextButton(enabled = code.isNotBlank() && CloudBridge.store != null, onClick = { found = Found.PLAYLIST }) { Text("Add") }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
            )
    }
}

@Composable
private fun ImportDialog(
    code: String,
    onDismiss: () -> Unit,
    viewModel: CloudViewModel = koinViewModel(),
) {
    val message by viewModel.message.collectAsStateWithLifecycle()
    var started by remember { mutableStateOf(false) }
    if (!started) {
        started = true
        viewModel.importShared(code)
    }
    val signedIn = CloudBridge.store?.userId() != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Shared playlist") },
        text = { Text(if (signedIn) message else "Sign in to RnfMusic in Profile first.") },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}
