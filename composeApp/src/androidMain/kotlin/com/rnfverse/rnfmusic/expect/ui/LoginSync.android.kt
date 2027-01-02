package com.rnfverse.rnfmusic.expect.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Composable
import com.rnfverse.rnfmusic.ui.component.ScanDialog

/**
 * Android no longer has a separate legacy login scanner — every scan uses the unified
 * [ScanDialog] and sends credentials over the encrypted cross-network relay (no same Wi-Fi needed).
 */
@Composable
actual fun LoginSyncDialog(
    onDismiss: () -> Unit,
    initialCode: String?,
    onComplete: (() -> Unit)?,
) {
    ScanDialog(onDismiss = onDismiss)
}

/** Shared Android helper (also used by SongRecognition) to open this app's system settings page. */
internal fun Context.openAppSettings() {
    val intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    startActivity(intent)
}
