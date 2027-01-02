package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rnfverse.domain.data.model.loginsync.LoginSyncService
import com.rnfverse.domain.repository.LoginSyncSenderRepository
import com.rnfverse.rnfmusic.Platform
import com.rnfverse.rnfmusic.auth.CloudBridge
import com.rnfverse.rnfmusic.expect.ui.PlaylistQrScanner
import com.rnfverse.rnfmusic.getPlatform
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.CloudViewModel
import com.rnfverse.rnfmusic.viewModel.SharedViewModel
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private enum class Found { NOTHING, PLAYLIST, DESKTOP_LOGIN, LEGACY_QR }

/**
 * The single unified QR scanner for RnfMusic: shared playlists, YouTube playlists, songs,
 * and our cross-network encrypted Desktop Sign-In (`rnfmusic-login:<sessionId>:<key>`).
 * Never opens any second/old scanner.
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
    var scannedLoginCode by remember { mutableStateOf("") }
    val phone = getPlatform() == Platform.Android
    val loginSync = if (phone) koinInject<LoginSyncSenderRepository>() else null
    val player = koinInject<SharedViewModel>()

    when {
        found == Found.DESKTOP_LOGIN && loginSync != null ->
            QrLoginApproveDialog(
                qrText = scannedLoginCode,
                repository = loginSync,
                onDismiss = onDismiss,
            )

        found == Found.LEGACY_QR ->
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Older QR code") },
                text = { Text("That QR code uses the old local Wi-Fi system. Refresh the QR on RnfMusic Desktop to sign in over any network.") },
                confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
            )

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
                        loginSync?.isInvite(text) == true -> {
                            scannedLoginCode = text
                            found = Found.DESKTOP_LOGIN
                        }
                        text.startsWith("rnfmusic-pair:") || text.startsWith("simpmusic-login:") || text.startsWith("simpmusic-pair:") -> {
                            found = Found.LEGACY_QR
                        }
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

/**
 * Clean inline approval dialog after scanning a Desktop `rnfmusic-login:` QR code.
 * Uploads an end-to-end AES-256-GCM encrypted payload via Firestore relay — works on any network
 * (mobile data ↔ Wi-Fi, different routers, anywhere) with no second scanner ever opened.
 */
@Composable
private fun QrLoginApproveDialog(
    qrText: String,
    repository: LoginSyncSenderRepository,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var services by remember { mutableStateOf<List<LoginSyncService>>(emptyList()) }
    var selected by remember { mutableStateOf<Set<LoginSyncService>>(emptySet()) }
    var loading by remember { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val cloudSignedIn = CloudBridge.store?.userId() != null

    LaunchedEffect(qrText) {
        try {
            repository.connect(qrText)
            val signedIn = repository.signedInServices()
            services = signedIn
            selected = signedIn.toSet()
        } catch (e: Exception) {
            error = e.message ?: "Invalid login QR code."
        } finally {
            loading = false
        }
    }

    AlertDialog(
        onDismissRequest = {
            repository.disconnect()
            onDismiss()
        },
        title = { Text("Sign in RnfMusic Desktop") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    !cloudSignedIn -> {
                        Text("Sign in to your RnfMusic account in Profile first so this phone can securely relay your login over any network.")
                    }
                    loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Preparing login…")
                        }
                    }
                    done -> {
                        Text("Signed in! RnfMusic Desktop will finish loading in a moment — works on any network.")
                    }
                    sending -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Encrypting and sending securely…")
                        }
                    }
                    error != null -> {
                        Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    }
                    services.isEmpty() -> {
                        Text("Sign in to YouTube Music, Spotify, or Last.fm on this phone first.")
                    }
                    else -> {
                        Text(
                            "Choose which accounts to send. Your RnfMusic account, full library, playlists, profile & settings sync too — end-to-end encrypted, no same Wi-Fi needed.",
                            style = typo().bodySmall,
                        )
                        services.forEach { service ->
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selected = if (service in selected) selected - service else selected + service
                                        }.padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = service in selected,
                                    onCheckedChange = { checked ->
                                        selected = if (checked) selected + service else selected - service
                                    },
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(service.label, style = typo().bodyMedium, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                done || !cloudSignedIn || error != null || services.isEmpty() ->
                    TextButton(onClick = {
                        repository.disconnect()
                        onDismiss()
                    }) { Text("Done") }
                loading || sending -> Unit
                else ->
                    TextButton(
                        enabled = selected.isNotEmpty(),
                        onClick = {
                            sending = true
                            error = null
                            scope.launch {
                                try {
                                    repository.send(selected)
                                    done = true
                                } catch (e: Exception) {
                                    error = e.message ?: "Failed to send login."
                                } finally {
                                    sending = false
                                }
                            }
                        },
                    ) { Text("Sign in Desktop") }
            }
        },
        dismissButton = {
            if (!done && !sending) {
                TextButton(onClick = {
                    repository.disconnect()
                    onDismiss()
                }) { Text("Cancel") }
            }
        },
    )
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
