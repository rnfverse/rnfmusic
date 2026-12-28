package com.rnfverse.rnfmusic.auth

import com.rnfverse.rnfmusic.BuildKonfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.json.add
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** The same documents, in the same format, as the Android app's FirestoreCloudStore. */
class DesktopCloudStore(
    private val account: DesktopAccount,
) : CloudStore {
    private val root = "projects/${BuildKonfig.firebaseProjectId}/databases/(default)/documents"

    override fun userId(): String? = if (account.configured) account.userId else null

    /** null means the document does not exist. */
    private suspend fun request(
        url: String,
        body: JsonObject? = null,
    ): JsonObject? {
        val result = http("https://firestore.googleapis.com/v1/$url", body?.toString(), account.token())
        return when (result.status) {
            200 -> result.body
            404 -> if (body == null) null else error("The Firestore database has not been created yet.")
            403 -> error("Permission denied. Publish firestore.rules in the Firebase console.")
            else -> error("The server answered with error ${result.status}.")
        }
    }

    private suspend fun fields(path: String): JsonObject? = request("$root/$path")?.get("fields") as? JsonObject

    private fun JsonObject.value(
        name: String,
        type: String,
    ): String? = (get(name) as? JsonObject)?.string(type)

    private fun JsonObject.parts(): Int = value("parts", "integerValue")?.toIntOrNull() ?: 0

    private fun put(
        name: String,
        fields: JsonObjectBuilder.() -> Unit,
    ) = buildJsonObject {
        putJsonObject("update") {
            put("name", name)
            putJsonObject("fields", fields)
        }
    }

    private fun remove(name: String) = buildJsonObject { put("delete", name) }

    /** All writes happen together or not at all. */
    private suspend fun commit(writes: List<JsonObject>) {
        request("$root:commit", buildJsonObject { putJsonArray("writes") { writes.forEach { add(it) } } })
    }

    override suspend fun read(path: String): String? {
        val count = fields(path)?.parts() ?: return null
        if (count == 0) return null
        val packed = StringBuilder()
        repeat(count) { index ->
            val part = checkNotNull(fields("$path/parts/$index")) { "The saved copy is incomplete." }
            packed.append(checkNotNull(part.value("data", "stringValue")))
        }
        return withContext(Dispatchers.Default) {
            GZIPInputStream(Base64.getDecoder().decode(packed.toString()).inputStream()).bufferedReader().use { it.readText() }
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
                Base64.getEncoder().encodeToString(bytes.toByteArray()).chunked(PART_SIZE)
            }
        check(parts.size <= MAX_PARTS) { "The library is too large to back up." }
        val before = fields(path)?.parts() ?: 0
        val owner = checkNotNull(userId()) { "Sign in first." }
        val writes =
            mutableListOf(
                put("$root/$path") {
                    putJsonObject("owner") { put("stringValue", owner) }
                    putJsonObject("parts") { put("integerValue", parts.size.toString()) }
                },
            )
        parts.forEachIndexed { index, data ->
            writes += put("$root/$path/parts/$index") { putJsonObject("data") { put("stringValue", data) } }
        }
        for (index in parts.size until before) writes += remove("$root/$path/parts/$index")
        commit(writes)
    }

    override suspend fun delete(path: String) {
        val head = runCatching { fields(path) }.getOrNull() ?: return
        commit((0 until head.parts()).map { remove("$root/$path/parts/$it") } + remove("$root/$path"))
    }

    override suspend fun deleteAccount() = account.delete()

    private companion object {
        const val PART_SIZE = 700_000
        const val MAX_PARTS = 10
    }
}
