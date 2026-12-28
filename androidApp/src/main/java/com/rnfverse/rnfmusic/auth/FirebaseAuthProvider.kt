package com.rnfverse.rnfmusic.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.lang.ref.WeakReference
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Email and password accounts through Firebase Authentication (your Firebase project). It needs
 * androidApp/google-services.json and the "Email/Password" sign-in method switched on in the Firebase
 * console; without them every call answers with a short message instead of failing.
 */
class FirebaseAuthProvider(
    private val context: Context,
    activity: Activity,
) : AuthProvider {
    // Google's account picker needs a screen to open on; held weakly so it can be closed.
    private val screen = WeakReference(activity)

    private fun auth(): FirebaseAuth? =
        runCatching { if (FirebaseApp.getApps(context).isEmpty()) null else FirebaseAuth.getInstance() }.getOrNull()

    private suspend fun <T> Task<T>.outcome(timeoutMs: Long = 20_000L): Result<T> =
        try {
            withTimeout(timeoutMs) {
                suspendCancellableCoroutine { cont ->
                    addOnCompleteListener { task ->
                        if (cont.isActive) {
                            cont.resume(
                                if (task.isSuccessful) {
                                    Result.success(task.result)
                                } else {
                                    Result.failure(task.exception ?: Exception("Failed"))
                                },
                            )
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    private fun friendly(error: Throwable): String =
        when (error) {
            is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password. If you used Google Sign-In, tap Continue with Google."
            is FirebaseAuthInvalidUserException -> "No account found with that email."
            is FirebaseAuthUserCollisionException -> "This email already has an account. Sign in or use Continue with Google."
            is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters."
            is FirebaseNetworkException -> "Network error. Check your internet connection and try again."
            is FirebaseTooManyRequestsException -> "Too many attempts. Wait a moment and try again."
            is kotlinx.coroutines.TimeoutCancellationException -> "Request timed out. Check your internet and try again."
            else -> error.message?.takeIf { it.isNotBlank() } ?: "Something went wrong. Try again."
        }

    override suspend fun signIn(
        email: String,
        password: String,
    ): String? {
        val clean = email.trim()
        if (AccountVaultBridge.controller?.isEmailAlreadyLoggedIn(clean) == true) {
            return "Already logged in on this device. Switch to that account instead."
        }
        val auth = auth() ?: return NOT_CONFIGURED
        return auth.signInWithEmailAndPassword(clean, password).outcome(20_000L).exceptionOrNull()?.let(::friendly)
    }

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
    ): String? {
        val auth = auth() ?: return NOT_CONFIGURED
        auth.createUserWithEmailAndPassword(email.trim(), password).outcome(20_000L).exceptionOrNull()?.let { return friendly(it) }
        // Don't block or fail account creation if updating displayName is slow.
        if (name.isNotBlank()) {
            runCatching {
                withTimeoutOrNull(4_000L) {
                    auth.currentUser
                        ?.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build())
                        ?.outcome(4_000L)
                }
            }
        }
        return null
    }

    override suspend fun resetPassword(email: String): String? {
        val auth = auth() ?: return NOT_CONFIGURED
        return auth.sendPasswordResetEmail(email.trim()).outcome(20_000L).exceptionOrNull()?.let(::friendly)
    }

    override suspend fun signInWithGoogle(): String? {
        val auth = auth() ?: return NOT_CONFIGURED
        val activity = screen.get()?.takeIf { !it.isFinishing && !it.isDestroyed } ?: return "Please try again."
        // Written by the google-services plugin once Google sign-in is switched on in Firebase.
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (id == 0) return "Google sign-in is unavailable right now."
        val clientId = context.getString(id)
        if (clientId.isBlank()) return "Google sign-in is unavailable right now."
        val manager = CredentialManager.create(activity)
        return try {
            val result =
                try {
                    val option = GetSignInWithGoogleOption.Builder(clientId).build()
                    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                    manager.getCredential(activity, request)
                } catch (e: NoCredentialException) {
                    // Fall back to standard Google ID option if the device had no cached Google button credential.
                    val fallbackOption =
                        GetGoogleIdOption
                            .Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(clientId)
                            .setAutoSelectEnabled(false)
                            .build()
                    val fallbackRequest = GetCredentialRequest.Builder().addCredentialOption(fallbackOption).build()
                    manager.getCredential(activity, fallbackRequest)
                }
            val googleCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
            if (AccountVaultBridge.controller?.isEmailAlreadyLoggedIn(googleCredential.id) == true) {
                return "Already logged in on this device. Switch to that account instead."
            }
            val credential = GoogleAuthProvider.getCredential(googleCredential.idToken, null)
            val existing = auth.currentUser
            if (existing != null && existing.email.equals(googleCredential.id, ignoreCase = true)) {
                // Same email already signed in: link Google to this existing account so there is only one UID.
                val linkError = existing.linkWithCredential(credential).outcome(25_000L).exceptionOrNull()
                if (linkError == null || linkError is FirebaseAuthUserCollisionException) null else friendly(linkError)
            } else {
                auth
                    .signInWithCredential(credential)
                    .outcome(25_000L)
                    .exceptionOrNull()
                    ?.let(::friendly)
            }
        } catch (_: GetCredentialCancellationException) {
            "Sign-in cancelled."
        } catch (_: NoCredentialException) {
            "No Google account found on this device."
        } catch (_: GetCredentialException) {
            "Could not sign in with Google. Please try again."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            friendly(e)
        }
    }

    override fun currentUser(): AuthUser? =
        auth()?.currentUser?.let {
            AuthUser(
                name = it.displayName.orEmpty(),
                email = it.email.orEmpty(),
                photoUrl = it.photoUrl?.toString().orEmpty(),
            )
        }

    /** Talks to otp-server/Code.gs; null body means it could not be reached. */
    private suspend fun otp(body: JSONObject): JSONObject? =
        withContext(Dispatchers.IO) {
            runCatching {
                val connection = URL(OtpConfig.URL).openConnection() as HttpURLConnection
                try {
                    connection.connectTimeout = 15_000
                    connection.readTimeout = 25_000
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.outputStream.use { it.write(body.toString().toByteArray()) }
                    val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
                    JSONObject(stream.bufferedReader().use { it.readText() })
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }

    override suspend fun sendOtp(email: String): String? {
        val answer = otp(JSONObject().put("action", "send").put("email", email)) ?: return "Could not reach the code service."
        return answer.optString("error").ifEmpty { null }
    }

    override suspend fun signInWithOtp(
        email: String,
        code: String,
    ): String? {
        if (AccountVaultBridge.controller?.isEmailAlreadyLoggedIn(email) == true) {
            return "Already logged in on this device. Switch to that account instead."
        }
        val auth = auth() ?: return NOT_CONFIGURED
        val answer =
            otp(JSONObject().put("action", "verify").put("email", email).put("code", code)) ?: return "Could not reach the code service."
        val link = answer.optString("link")
        if (link.isEmpty()) return answer.optString("error").ifEmpty { "Sign-in failed." }
        return auth.signInWithEmailLink(email, link).outcome().exceptionOrNull()?.let(::friendly)
    }

    override suspend fun updatePassword(password: String): String? {
        val user = auth()?.currentUser ?: return "Sign in first."
        return user.updatePassword(password).outcome().exceptionOrNull()?.let(::friendly)
    }

    override fun signOut() {
        auth()?.signOut()
    }

    private companion object {
        const val NOT_CONFIGURED = "Signing in is not set up in this build."
    }
}
