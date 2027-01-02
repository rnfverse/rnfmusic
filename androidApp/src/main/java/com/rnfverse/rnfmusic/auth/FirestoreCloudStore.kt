package com.rnfverse.rnfmusic.auth

import android.content.Context
import android.util.Base64
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Keeps documents in Cloud Firestore through its REST API. The Firestore SDK is not used: its protobuf
 * classes clash with the newer protobuf the player's libraries bring. firestore.rules apply all the same.
 *
 * Text is compressed and split into parts, because one Firestore document holds at most 1 MiB.
 */
class FirestoreCloudStore(
    private val context: Context,
) : CloudStore {
    private fun configured() = FirebaseApp.getApps(context).isNotEmpty()

    override fun userId(): String? = if (configured()) FirebaseAuth.getInstance().currentUser?.uid else null

    private suspend fun <T> Task<T>.done(): T =
        withTimeout(60_000) {
            suspendCancellableCoroutine { cont ->
                addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        cont.resume(task.result)
                    } else {
                        cont.resumeWithException(task.exception ?: Exception("Request failed"))
                    }
                }
            }
        }

    /** "projects/…/databases/(default)/documents", the root of every document name. */
    private fun root(): String {
        check(configured()) { "Cloud storage is not set up in this build." }
        return "projects/${FirebaseApp.getInstance().options.projectId}/databases/(default)/documents"
    }

    /** Sends one request as the signed-in user. null means the document does not exist. */
    private suspend fun request(
        url: String,
        body: JSONObject? = null,
    ): JSONObject? {
        val user = checkNotNull(FirebaseAuth.getInstance().currentUser) { "Sign in first." }
        val token = checkNotNull(user.getIdToken(false).done().token) { "Sign in again." }
        return withContext(Dispatchers.IO) {
            val connection = URL("https://firestore.googleapis.com/v1/$url").openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 30_000
                connection.readTimeout = 60_000
                connection.setRequestProperty("Authorization", "Bearer $token")
                if (body != null) {
                    connection.requestMethod = "POST"
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.outputStream.use { it.write(body.toString().toByteArray()) }
                }
                when (val status = connection.responseCode) {
                    200 -> JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    404 -> if (body == null) null else error("The Firestore database has not been created yet.")
                    403 -> error("Permission denied. Publish firestore.rules in the Firebase console.")
                    else -> error("The server answered with error $status.")
                }
            } finally {
                connection.disconnect()
            }
        }
    }

    private suspend fun fields(path: String): JSONObject? = request("${root()}/$path")?.optJSONObject("fields")

    private fun JSONObject.parts(): Int = optJSONObject("parts")?.optString("integerValue")?.toIntOrNull() ?: 0

    private fun partName(
        path: String,
        index: Int,
    ) = "${root()}/$path/parts/$index"

    private fun put(
        name: String,
        fields: JSONObject,
    ) = JSONObject().put("update", JSONObject().put("name", name).put("fields", fields))

    private fun remove(name: String) = JSONObject().put("delete", name)

    private fun text(value: String) = JSONObject().put("stringValue", value)

    /** All writes happen together or not at all. */
    private suspend fun commit(writes: List<JSONObject>) {
        request("${root()}:commit", JSONObject().put("writes", JSONArray(writes)))
    }

    override suspend fun read(path: String): String? {
        val count = fields(path)?.parts() ?: return null
        if (count == 0) return null
        val packed = StringBuilder()
        repeat(count) { index ->
            val part = checkNotNull(fields("$path/parts/$index")) { "The saved copy is incomplete." }
            packed.append(part.getJSONObject("data").getString("stringValue"))
        }
        return withContext(Dispatchers.Default) {
            GZIPInputStream(Base64.decode(packed.toString(), Base64.NO_WRAP).inputStream()).bufferedReader().use { it.readText() }
        }
    }

    override suspend fun write(
        path: String,
        text: String,
    ) {
        val parts =
            withContext(Dispatchers.Default) {
                val bytes = ByteArrayOutputStream()
                GZIPOutputStream(bytes).use { it.write(text.toByteArray()) }
                Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP).chunked(PART_SIZE)
            }
        check(parts.size <= MAX_PARTS) { "The library is too large to back up." }
        val before = fields(path)?.parts() ?: 0
        val owner = checkNotNull(userId()) { "Sign in first." }
        val head =
            JSONObject()
                .put("owner", text(owner))
                .put("parts", JSONObject().put("integerValue", parts.size.toString()))
        val writes = mutableListOf(put("${root()}/$path", head))
        parts.forEachIndexed { index, data -> writes += put(partName(path, index), JSONObject().put("data", text(data))) }
        for (index in parts.size until before) writes += remove(partName(path, index))
        commit(writes)
    }

    override suspend fun delete(path: String) {
        // A share that was never written cannot be read, and needs no delete.
        val head = runCatching { fields(path) }.getOrNull() ?: return
        commit((0 until head.parts()).map { remove(partName(path, it)) } + remove("${root()}/$path"))
    }

    override suspend fun deleteAccount() {
        FirebaseAuth.getInstance().currentUser?.delete()?.done()
    }

    /**
     * Writes an end-to-end encrypted one-shot Desktop QR login payload to `/qr_relay/{sessionId}`.
     * Requires a signed-in RnfMusic user; Desktop polls this exact unguessable session ID over any
     * network (no same-Wi-Fi needed) and decrypts with the key carried only inside the QR code.
     */
    suspend fun writeQrRelay(
        sessionId: String,
        cipher: String,
        expiresAtMs: Long,
    ) {
        val owner = checkNotNull(userId()) { "Sign in to RnfMusic in Profile first." }
        val fields =
            JSONObject()
                .put("owner", text(owner))
                .put("cipher", text(cipher))
                .put("expiresAtMs", JSONObject().put("integerValue", expiresAtMs.toString()))
        commit(listOf(put("${root()}/qr_relay/$sessionId", fields)))
    }

    private companion object {
        const val PART_SIZE = 700_000
        const val MAX_PARTS = 10
    }
}
