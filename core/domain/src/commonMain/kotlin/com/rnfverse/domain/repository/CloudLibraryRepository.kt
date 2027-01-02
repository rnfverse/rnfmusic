package com.rnfverse.domain.repository

/**
 * Turns the library into text that can be kept online, and merges such text back in.
 * Cookies, tokens and logins are never part of it.
 */
interface CloudLibraryRepository {
    /** Likes, follows and local playlists, plus the allowlisted settings. */
    suspend fun exportLibrary(): String

    /** Adds what [backup] holds to this device. Nothing here is deleted. */
    suspend fun mergeLibrary(
        backup: String,
        restoreSettings: Boolean,
    )

    /** [newBackup] with the settings of [oldBackup], so a sync never replaces saved settings. */
    fun keepSettings(
        newBackup: String,
        oldBackup: String,
    ): String

    /** "3 liked songs, 2 artists, …" for a backup, so people can see what was saved. */
    fun summary(backup: String): String

    suspend fun exportPlaylist(playlistId: Long): String

    /** Adds a shared playlist as a new copy and returns its title. */
    suspend fun importPlaylist(shared: String): String

    /** This year's monthly totals, merged with [previous] so a reinstall does not wipe old months. */
    suspend fun monthlyStats(previous: String?): String

    /** One readable block per month, newest first. */
    fun describeStats(stats: String): List<String>
}
