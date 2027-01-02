package com.rnfverse.data.loginsync

import kotlinx.serialization.Serializable

/**
 * Our own cross-network encrypted QR login format:
 *   `rnfmusic-login:<sessionId>:<base64urlAes256Key>`
 *
 * Works over ANY internet connection (mobile data ↔ Wi-Fi, different routers, anywhere) —
 * no same-Wi-Fi condition. The 256-bit AES-GCM key stays strictly inside the QR code and never
 * touches Firestore; Firestore only stores the opaque encrypted payload for at most 3 minutes.
 */
data class QrLoginInvite(
    val sessionId: String,
    val keyB64: String,
) {
    fun toUri(): String = "$PREFIX$sessionId:$keyB64"

    companion object {
        const val PREFIX = "rnfmusic-login:"
        private val SESSION_REGEX = Regex("^[A-Za-z0-9_-]{24,64}$")
        private val KEY_REGEX = Regex("^[A-Za-z0-9_-]{40,48}$")

        fun parse(raw: String): QrLoginInvite? {
            val text = raw.trim()
            if (!text.startsWith(PREFIX)) return null
            val body = text.removePrefix(PREFIX)
            val sep = body.indexOf(':')
            if (sep <= 0) return null
            val sessionId = body.substring(0, sep).trim()
            val keyB64 = body.substring(sep + 1).trim()
            if (!SESSION_REGEX.matches(sessionId) || !KEY_REGEX.matches(keyB64)) return null
            return QrLoginInvite(sessionId, keyB64)
        }
    }
}

/** RnfMusic account snapshot sent inside the E2E-encrypted QR payload. */
@Serializable
data class RnfAccountRelay(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val photoBase64: String? = null,
    val idToken: String? = null,
)

/**
 * Platform bridges wired by `MainActivity` (Android) and `DesktopApp` (JVM) so `core:data`
 * stays free of Firebase SDK / `BuildKonfig` dependencies.
 */
object QrLoginRelayConfig {
    /** Phone uploads the AES-256-GCM encrypted payload to `/qr_relay/{sessionId}`. */
    @Volatile
    var upload: (suspend (sessionId: String, cipher: String, expiresAtMs: Long) -> Unit)? = null

    /** Desktop polls `/qr_relay/{sessionId}` and returns `cipher`, or `null` while waiting. */
    @Volatile
    var poll: (suspend (sessionId: String) -> String?)? = null

    /** Phone exports the active RnfMusic account profile, compressed photo, and short-lived ID token. */
    @Volatile
    var exportRnfAccount: (suspend () -> RnfAccountRelay?)? = null

    /** Desktop applies the phone's RnfMusic account, profile photo, and triggers cloud backup pull. */
    @Volatile
    var importRnfAccount: (suspend (RnfAccountRelay) -> Unit)? = null

    /** Phone exports the full Room library JSON (playlists, likes, artists, history, EQ, RnfMixes, etc.). */
    @Volatile
    var exportLibraryJson: (suspend () -> String?)? = null

    /** Desktop merges the full Room library JSON into its local database. */
    @Volatile
    var importLibraryJson: (suspend (String) -> Unit)? = null
}

internal expect fun generateQrLoginInvite(): QrLoginInvite

internal expect fun encryptQrRelayPayload(
    plainJson: String,
    keyB64: String,
): String

internal expect fun decryptQrRelayPayload(
    cipherB64: String,
    keyB64: String,
): String
