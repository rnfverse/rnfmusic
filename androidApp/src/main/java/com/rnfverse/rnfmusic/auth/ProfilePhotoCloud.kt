package com.rnfverse.rnfmusic.auth

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.rnfverse.domain.manager.DataStoreManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

/**
 * Compresses the user's chosen profile photo into a small Base64 JPEG (max 256px) for Cloud Firestore
 * and restores it back into a slot-isolated file in app-private storage so multiple accounts on the
 * same device never overwrite each other's picture or collide in Coil's cache.
 */
object ProfilePhotoCloud {
    private const val PHOTO_KEY = "profile_photo"
    private const val MAX_DIM = 256
    private const val JPEG_QUALITY = 80

    private fun slotFileName(context: Context): String {
        val safeSlot = AccountVaultManager.currentSlotId(context).replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return "rnf_profile_cloud_$safeSlot.jpg"
    }

    suspend fun exportBase64(
        context: Context,
        dataStore: DataStoreManager,
    ): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawUri = dataStore.getString(PHOTO_KEY).first()?.takeIf { it.isNotBlank() } ?: return@runCatching null
                val uri = Uri.parse(rawUri)
                val bytes =
                    when {
                        uri.scheme == "http" || uri.scheme == "https" ->
                            java.net.URL(rawUri).openStream().use { it.readBytes() }
                        uri.scheme == "file" || uri.scheme.isNullOrEmpty() -> {
                            val path = uri.path ?: rawUri
                            File(path).takeIf { it.exists() }?.readBytes()
                        }
                        else -> context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    } ?: return@runCatching null
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                val longest = max(decoded.width, decoded.height)
                val scaled =
                    if (longest > MAX_DIM) {
                        val ratio = MAX_DIM.toFloat() / longest
                        val w = (decoded.width * ratio).toInt().coerceAtLeast(1)
                        val h = (decoded.height * ratio).toInt().coerceAtLeast(1)
                        Bitmap.createScaledBitmap(decoded, w, h, true).also {
                            if (it != decoded) decoded.recycle()
                        }
                    } else {
                        decoded
                    }
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                scaled.recycle()
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }.getOrNull()
        }

    suspend fun importBase64(
        context: Context,
        dataStore: DataStoreManager,
        base64: String,
    ) {
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = Base64.decode(base64, Base64.NO_WRAP)
                if (bytes.isEmpty()) return@runCatching
                val target = File(context.filesDir, slotFileName(context))
                target.writeBytes(bytes)
                val uriStr = target.toURI().toString()
                dataStore.putString(PHOTO_KEY, uriStr)
                AccountVaultBridge.controller?.updateActiveProfile(photoPath = uriStr)
            }
        }
    }
}
