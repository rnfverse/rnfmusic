package com.rnfverse.data.loginsync

import android.util.Base64
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val SESSION_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_-"
private const val SESSION_LEN = 28
private const val KEY_BYTES = 32
private const val IV_BYTES = 12
private const val TAG_BITS = 128

internal actual fun generateQrLoginInvite(): QrLoginInvite {
    val rng = SecureRandom()
    val sessionId = buildString(SESSION_LEN) { repeat(SESSION_LEN) { append(SESSION_ALPHABET[rng.nextInt(SESSION_ALPHABET.length)]) } }
    val key = ByteArray(KEY_BYTES).also { rng.nextBytes(it) }
    val keyB64 = Base64.encodeToString(key, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    return QrLoginInvite(sessionId, keyB64)
}

internal actual fun encryptQrRelayPayload(
    plainJson: String,
    keyB64: String,
): String {
    val compressed =
        ByteArrayOutputStream().use { out ->
            GZIPOutputStream(out).use { it.write(plainJson.encodeToByteArray()) }
            out.toByteArray()
        }
    val keyBytes = Base64.decode(keyB64, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
    val encrypted = cipher.doFinal(compressed)
    val combined = ByteArray(iv.size + encrypted.size)
    System.arraycopy(iv, 0, combined, 0, iv.size)
    System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
    return Base64.encodeToString(combined, Base64.NO_WRAP)
}

internal actual fun decryptQrRelayPayload(
    cipherB64: String,
    keyB64: String,
): String {
    val combined = Base64.decode(cipherB64, Base64.NO_WRAP)
    require(combined.size > IV_BYTES) { "Invalid encrypted payload" }
    val iv = combined.copyOfRange(0, IV_BYTES)
    val encrypted = combined.copyOfRange(IV_BYTES, combined.size)
    val keyBytes = Base64.decode(keyB64, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
    val compressed = cipher.doFinal(encrypted)
    return GZIPInputStream(compressed.inputStream()).bufferedReader().use { it.readText() }
}
