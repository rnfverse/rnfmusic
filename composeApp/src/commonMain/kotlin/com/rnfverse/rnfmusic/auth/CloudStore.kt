package com.rnfverse.rnfmusic.auth

/** Text documents kept online for the signed-in RnfMusic account. The Android app plugs in Firestore. */
interface CloudStore {
    /** The id of the signed-in account, or null. */
    fun userId(): String?

    /** null when there is no such document. */
    suspend fun read(path: String): String?

    suspend fun write(
        path: String,
        text: String,
    )

    suspend fun delete(path: String)

    /** Removes the account itself. Call after its documents are deleted. */
    suspend fun deleteAccount()
}

object CloudBridge {
    var store: CloudStore? = null

    /** Platform hook: reads the local profile photo, compresses to a small JPEG, and returns Base64. */
    var exportProfilePhoto: (suspend () -> String?)? = null

    /** Platform hook: writes Base64 JPEG bytes to local app storage and updates DataStore `profile_photo`. */
    var importProfilePhoto: (suspend (base64: String) -> Unit)? = null

    /** Platform hook: queues a debounced immediate cloud backup whenever library/settings change. */
    var requestImmediateSync: (() -> Unit)? = null
}
