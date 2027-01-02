package com.rnfverse.rnfmusic.auth

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Email sign-in for a RnfMusic account. The common code only knows this interface; the Android app plugs
 * in an implementation backed by Firebase Authentication (see [AuthBridge]). Where nothing is plugged in
 * (desktop, or a build without a Firebase config) [AuthBridge.provider] stays null.
 *
 * Every function returns null on success, or a short message to show the user.
 */
interface AuthProvider {
    suspend fun signIn(
        email: String,
        password: String,
    ): String?

    suspend fun signUp(
        name: String,
        email: String,
        password: String,
    ): String?

    suspend fun resetPassword(email: String): String?

    /** Emails a 6-digit code through [OtpConfig]. Returns null, or what went wrong. */
    suspend fun sendOtp(email: String): String? = "Codes are not available here."

    /** Signs in with the emailed code; the password stays as it was. */
    suspend fun signInWithOtp(
        email: String,
        code: String,
    ): String? = "Codes are not available here."

    /** Sets a new password for the account that has just signed in. */
    suspend fun updatePassword(password: String): String? = "Not available here."

    /** Signs in with a Google account, creating the RnfMusic account on first use. */
    suspend fun signInWithGoogle(): String? = "Google sign-in is not available here."

    /** Whether "Continue with Google" can work here. */
    val supportsGoogle: Boolean get() = true

    /** Who is signed in right now (name may be empty), or null when nobody is or no account system is plugged in. */
    fun currentUser(): AuthUser? = null

    /** Signs the account out on this device. Nothing is deleted; signing in again brings it back. */
    fun signOut() {}
}

data class AuthUser(
    val name: String,
    val email: String,
    val photoUrl: String = "",
)

object AuthBridge {
    /** Who is signed in; screens watch this, and [refresh] must run after every sign in or out. */
    val user = MutableStateFlow<AuthUser?>(null)

    /** Set to true from Profile's "Log in" button to jump directly to Onboarding's Sign-In step. */
    val openOnboardingAtLogin = MutableStateFlow(false)

    var provider: AuthProvider? = null
        set(value) {
            field = value
            user.value = value?.currentUser()
        }

    fun refresh() {
        user.value = provider?.currentUser()
    }
}
