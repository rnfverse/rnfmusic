package com.rnfverse.rnfmusic.auth

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Metadata for one saved RnfMusic profile slot on this device.
 * Each slot has its own completely isolated local database, settings, RnfMixes, history, and profile photo.
 */
data class SavedRnfAccount(
    val id: String,
    val name: String,
    val email: String,
    val isCurrent: Boolean,
    val photoPath: String = "",
)

interface AccountVaultController {
    val accounts: StateFlow<List<SavedRnfAccount>>
    val activeId: StateFlow<String>

    /** Keeps the current slot's display name, email, and avatar in sync. */
    fun syncActiveUser(user: AuthUser?)

    /** Updates the current slot's saved display name and/or profile photo path (URI or URL). */
    fun updateActiveProfile(
        name: String? = null,
        photoPath: String? = null,
    )

    /** Saves the active account's data, switches to [id]'s separate vault, and restarts the app cleanly. */
    fun switchTo(id: String)

    /** Saves the active account's data, creates a brand-new clean isolated account slot, and restarts into onboarding. */
    fun addNewAccount()

    /** Switches to the dedicated Guest account slot (separate local data, signed out of Firebase). */
    fun switchToGuest()

    /** Returns true if [email] is already logged in on another saved account slot on this device. */
    fun isEmailAlreadyLoggedIn(email: String): Boolean

    /** Deletes a non-active saved account slot's local files (never touches cloud data). */
    fun removeAccount(id: String)
}

object AccountVaultBridge {
    var controller: AccountVaultController? = null
}
