package com.rnfverse.rnfmusic.expect.ui

import android.content.Context
import android.content.Intent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.rnfverse.rnfmusic.ui.component.ScanDialog
import org.koin.mp.KoinPlatform.getKoin

/**
 * Android no longer uses the old LAN-only Wi-Fi pairing scanner. Cloud Sync keeps your library
 * synced across devices on ANY network automatically when signed in to the same RnfMusic account.
 */
@Composable
actual fun LibrarySyncDialog(
    onDismiss: () -> Unit,
    initialCode: String?,
) {
    var openScanner by remember { mutableStateOf(false) }
    if (openScanner) {
        ScanDialog(onDismiss = onDismiss)
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cross-device Sync") },
        text = {
            Text(
                "Sign in to the same RnfMusic account in Profile to sync your library, playlists, and settings automatically over any internet connection — no same Wi-Fi required.",
            )
        },
        confirmButton = {
            TextButton(onClick = { openScanner = true }) {
                Text("Scan QR")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

/** Restarts the Android app after synced settings are written, matching backup restore. */
actual fun restartAfterSyncedSettings() {
    val ctx: Context = getKoin().get()
    val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: return
    val restart = Intent.makeRestartActivityTask(launch.component)
    ctx.startActivity(restart)
    Runtime.getRuntime().exit(0)
}
