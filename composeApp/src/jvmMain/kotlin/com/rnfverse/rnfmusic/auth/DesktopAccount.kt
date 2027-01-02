package com.rnfverse.rnfmusic.auth

import com.rnfverse.rnfmusic.BuildKonfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Properties

internal class HttpResult(
    val status: Int,
    val body: JsonObject?,
)

internal suspend fun http(
    url: String,
    body: String? = null,
    token: String? = null,
    type: String = "application/json",
): HttpResult =
    withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 30_000
            connection.readTimeout = 60_000
            token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", type)
                connection.outputStream.use { it.write(body.toByteArray()) }
            }
            val status = connection.responseCode
            val stream = if (status < 400) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            HttpResult(status, runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull())
        } finally {
            connection.disconnect()
        }
    }

internal fun JsonObject.string(key: String): String? = runCatching { get(key)?.jsonPrimitive?.content }.getOrNull()

/**
 * The RnfMusic account on Desktop, through Firebase's REST API. Only the refresh token and the person's
 * name and email are kept, in a file in their home folder. The password is never stored.
 */
class DesktopAccount : AuthProvider {
    private val file = File(System.getProperty("user.home"), ".rnfmusic/account.properties")
    private val saved =
        Properties().apply { runCatching { file.inputStream().use { load(it) } } }
    private var idToken: String? = null
    private var idTokenUntil = 0L

    val configured = BuildKonfig.firebaseApiKey.isNotEmpty() && BuildKonfig.firebaseProjectId.isNotEmpty()

    val userId: String? get() = saved.getProperty("uid")

    private fun save() {
        runCatching {
            file.parentFile.mkdirs()
            file.outputStream().use { saved.store(it, "RnfMusic account. Do not share this file.") }
            file.setReadable(false, false)
            file.setReadable(true, true)
        }
    }

    private suspend fun call(
        method: String,
        body: JsonObject,
    ): HttpResult = http("https://identitytoolkit.googleapis.com/v1/accounts:$method?key=${BuildKonfig.firebaseApiKey}", body.toString())

    private fun message(result: HttpResult): String {
        val code = (result.body?.get("error") as? JsonObject)?.string("message").orEmpty()
        return when {
            code.startsWith("EMAIL_EXISTS") -> "That email already has an account."
            code.startsWith("INVALID_LOGIN_CREDENTIALS") || code.startsWith("INVALID_PASSWORD") || code.startsWith("EMAIL_NOT_FOUND") ->
                "Wrong email or password."
            code.startsWith("WEAK_PASSWORD") -> "Use a longer password."
            code.startsWith("INVALID_EMAIL") -> "That email address is not valid."
            code.startsWith("TOO_MANY_ATTEMPTS") -> "Too many attempts. Try again later."
            code.startsWith("CREDENTIAL_TOO_OLD") -> "Sign out, sign in again, then retry."
            "blocked" in code || "API key" in code -> "This computer's Firebase API key is not allowed. See FIREBASE_WEB_API_KEY."
            else -> code.ifEmpty { "Request failed (${result.status})." }
        }
    }

    private suspend fun attempt(action: suspend () -> String?): String? =
        if (!configured) {
            "Accounts are not set up in this build."
        } else {
            try {
                action()
            } catch (e: IOException) {
                "No connection. Check your internet."
            }
        }

    private fun remember(
        body: JsonObject,
        name: String,
        email: String,
    ) {
        saved.setProperty("uid", body.string("localId").orEmpty())
        saved.setProperty("refresh", body.string("refreshToken").orEmpty())
        saved.setProperty("name", name)
        saved.setProperty("email", email)
        idToken = body.string("idToken")
        idTokenUntil = System.currentTimeMillis() + 50 * 60_000
        save()
    }

    private fun credentials(
        email: String,
        password: String,
    ) = buildJsonObject {
        put("email", email)
        put("password", password)
        put("returnSecureToken", true)
    }

    override suspend fun signIn(
        email: String,
        password: String,
    ): String? =
        attempt {
            val result = call("signInWithPassword", credentials(email, password))
            val body = result.body
            if (result.status != 200 || body == null) {
                message(result)
            } else {
                remember(body, body.string("displayName").orEmpty(), email)
                null
            }
        }

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
    ): String? =
        attempt {
            val result = call("signUp", credentials(email, password))
            val body = result.body
            if (result.status != 200 || body == null) {
                message(result)
            } else {
                remember(body, name, email)
                call(
                    "update",
                    buildJsonObject {
                        put("idToken", idToken.orEmpty())
                        put("displayName", name)
                    },
                )
                null
            }
        }

    override suspend fun resetPassword(email: String): String? =
        attempt {
            val result =
                call(
                    "sendOobCode",
                    buildJsonObject {
                        put("requestType", "PASSWORD_RESET")
                        put("email", email)
                    },
                )
            if (result.status == 200) null else message(result)
        }

    override val supportsGoogle: Boolean get() = true

    override suspend fun signInWithGoogle(): String? =
        attempt {
            val id = BuildKonfig.googleDesktopClientId
            val secret = BuildKonfig.googleDesktopClientSecret
            if (id.isEmpty() || secret.isEmpty()) {
                return@attempt "Google sign-in needs a desktop client. Add GOOGLE_DESKTOP_CLIENT_ID and " +
                    "GOOGLE_DESKTOP_CLIENT_SECRET to local.properties, then rebuild."
            }
            val idToken = GoogleBrowserSignIn.idToken(id, secret) ?: return@attempt "Google sign-in was not completed."
            val result =
                call(
                    "signInWithIdp",
                    buildJsonObject {
                        put("postBody", "id_token=$idToken&providerId=google.com")
                        put("requestUri", "http://localhost")
                        put("returnSecureToken", true)
                    },
                )
            val body = result.body
            if (result.status != 200 || body == null) {
                message(result)
            } else {
                remember(body, body.string("displayName").orEmpty(), body.string("email").orEmpty())
                null
            }
        }

    private suspend fun otp(body: JsonObject): JsonObject? = http(OtpConfig.URL, body.toString()).body

    override suspend fun sendOtp(email: String): String? =
        attempt {
            val answer =
                otp(
                    buildJsonObject {
                        put("action", "send")
                        put("email", email)
                    },
                )
            if (answer == null) "Could not reach the code service." else answer.string("error")
        }

    override suspend fun signInWithOtp(
        email: String,
        code: String,
    ): String? =
        attempt {
            val answer =
                otp(
                    buildJsonObject {
                        put("action", "verify")
                        put("email", email)
                        put("code", code)
                    },
                )
            val oob = answer?.string("link")?.substringAfter("oobCode=", "")?.substringBefore('&')
            if (oob.isNullOrEmpty()) return@attempt answer?.string("error") ?: "Could not reach the code service."
            val result =
                call(
                    "signInWithEmailLink",
                    buildJsonObject {
                        put("email", email)
                        put("oobCode", oob)
                    },
                )
            val body = result.body
            if (result.status != 200 || body == null) {
                message(result)
            } else {
                remember(body, body.string("displayName") ?: email.substringBefore('@'), email)
                null
            }
        }

    override suspend fun updatePassword(password: String): String? =
        attempt {
            val result =
                call(
                    "update",
                    buildJsonObject {
                        put("idToken", token())
                        put("password", password)
                        put("returnSecureToken", true)
                    },
                )
            val body = result.body
            if (result.status != 200 || body == null) {
                message(result)
            } else {
                // Changing the password retires the old tokens.
                body.string("refreshToken")?.let { saved.setProperty("refresh", it) }
                idToken = body.string("idToken")
                save()
                null
            }
        }

    /**
     * Signs Desktop into the same RnfMusic account received via encrypted QR phone sign-in.
     * Note: Firebase Android SDK does not expose a refresh token, so this uses the phone's valid
     * 1-hour ID token for immediate full cloud library sync while keeping the account logged in.
     */
    fun adoptQrSession(
        uid: String,
        name: String,
        email: String,
        photoUrl: String,
        token: String?,
    ) {
        if (uid.isBlank() && email.isBlank()) return
        if (uid.isNotBlank()) saved.setProperty("uid", uid)
        saved.setProperty("name", name)
        saved.setProperty("email", email)
        if (photoUrl.isNotBlank()) saved.setProperty("photoUrl", photoUrl)
        if (!token.isNullOrBlank()) {
            idToken = token
            idTokenUntil = System.currentTimeMillis() + 50 * 60_000
        }
        save()
    }

    override fun currentUser(): AuthUser? =
        if (configured && userId != null) {
            AuthUser(
                name = saved.getProperty("name").orEmpty(),
                email = saved.getProperty("email").orEmpty(),
                photoUrl = saved.getProperty("photoUrl").orEmpty(),
            )
        } else {
            null
        }

    override fun signOut() {
        saved.clear()
        idToken = null
        idTokenUntil = 0L
        file.delete()
    }

    /** Re-reads `~/.rnfmusic/account.properties` after an account switch on Desktop. */
    fun reloadFromDisk() {
        saved.clear()
        runCatching {
            if (file.exists()) {
                file.inputStream().use { saved.load(it) }
            }
        }
        idToken = null
        idTokenUntil = 0L
    }

    /** A token that proves who is asking; renewed from the refresh token when it is about to expire. */
    suspend fun token(): String {
        idToken?.takeIf { System.currentTimeMillis() < idTokenUntil }?.let { return it }
        val refresh = checkNotNull(saved.getProperty("refresh")) { "Sign in first." }
        val result =
            http(
                "https://securetoken.googleapis.com/v1/token?key=${BuildKonfig.firebaseApiKey}",
                "grant_type=refresh_token&refresh_token=${URLEncoder.encode(refresh, "UTF-8")}",
                type = "application/x-www-form-urlencoded",
            )
        val body = result.body
        if (result.status != 200 || body == null) error("Sign in again.")
        saved.setProperty("refresh", body.string("refresh_token") ?: refresh)
        save()
        idTokenUntil = System.currentTimeMillis() + 50 * 60_000
        return checkNotNull(body.string("id_token")).also { idToken = it }
    }

    suspend fun delete() {
        val result = call("delete", buildJsonObject { put("idToken", token()) })
        check(result.status == 200) { message(result) }
        signOut()
    }
}
