package com.rnfverse.data.loginsync

internal actual fun generateQrLoginInvite(): QrLoginInvite = error("Desktop host only")

internal actual fun encryptQrRelayPayload(
    plainJson: String,
    keyB64: String,
): String = error("Not supported on iOS")

internal actual fun decryptQrRelayPayload(
    cipherB64: String,
    keyB64: String,
): String = error("Not supported on iOS")
