package com.rnfverse.rnfmusic.expect.ui

import androidx.compose.runtime.Composable

/** Scans a shared playlist's QR code with the camera. Only Android has the cloud features that use it. */
@Composable
expect fun PlaylistQrScanner(
    onCode: (String) -> Unit,
    onDismiss: () -> Unit,
)
