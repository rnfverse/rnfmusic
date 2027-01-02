package com.rnfverse.rnfmusic.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Process
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.rnfverse.common.DB_NAME
import com.rnfverse.common.SETTINGS_FILENAME
import com.rnfverse.domain.repository.CommonRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Isolated multi-account vault manager for Android.
 *
 * Each RnfMusic account slot keeps its own completely separate copy of:
 *  - Room database (`Music Database` + `-wal` / `-shm`)
 *  - DataStore preferences (`settings.preferences_pb`: all settings, theme, roundness, RnfMixes, etc.)
 *  - ALL local profile photos (`rnf_profile_cloud.jpg` and `profile_*.jpg`)
 *  - Stored metadata (`name`, `email`, `photoPath`) in `rnf_account_vault` SharedPreferences so every
 *    saved account displays its own unique picture and name in the switcher.
 *
 * On cold restart, [applyPendingSwitchIfAny] runs BEFORE Koin/Room/DataStore opens any file.
 */
class AccountVaultManager(
    private val context: Context,
    private val commonRepository: CommonRepository,
) : AccountVaultController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _activeId = MutableStateFlow(currentActiveId(prefs))
    override val activeId: StateFlow<String> = _activeId.asStateFlow()

    private val _accounts = MutableStateFlow<List<SavedRnfAccount>>(emptyList())
    override val accounts: StateFlow<List<SavedRnfAccount>> = _accounts.asStateFlow()

    init {
        ensureCurrentAccountEntry()
        reloadList()
    }

    override fun syncActiveUser(user: AuthUser?) {
        val currentId = currentActiveId(prefs)
        // Never leak another account's Firebase session into the Guest slot.
        if (currentId == GUEST_ID) return
        val list = readEntries(prefs).toMutableList()
        val idx = list.indexOfFirst { it.id == currentId }
        val userEmail = user?.email?.trim().orEmpty()
        // If this user email belongs to a DIFFERENT saved slot, do not copy it into this slot
        // (prevents a freshly added/switched slot from inheriting the previous Firebase session).
        val ownedByOther =
            userEmail.isNotBlank() &&
                list.any { it.id != currentId && it.email.equals(userEmail, ignoreCase = true) }
        val safeUser = if (ownedByOther) null else user

        if (idx >= 0) {
            val existing = list[idx]
            // Never overwrite this slot's name/email/photo when a different account is held in global Firebase Auth.
            if (safeUser == null) return
            val matchesSlot = existing.email.isBlank() || existing.email.equals(userEmail, ignoreCase = true)
            if (!matchesSlot) return
            val updatedName = existing.name.ifBlank { safeUser.name.orEmpty() }
            val updatedEmail = safeUser.email.takeIf { it.isNotBlank() } ?: existing.email
            val updatedSignedIn = existing.isSignedIn || updatedEmail.isNotBlank()
            val updatedPhoto =
                existing.photoPath.ifBlank {
                    safeUser.photoUrl.takeIf { it.isNotBlank() }.orEmpty()
                }
            if (updatedName != existing.name ||
                updatedEmail != existing.email ||
                updatedPhoto != existing.photoPath ||
                updatedSignedIn != existing.isSignedIn
            ) {
                list[idx] =
                    existing.copy(
                        name = updatedName,
                        email = updatedEmail,
                        photoPath = updatedPhoto,
                        isSignedIn = updatedSignedIn,
                        lastUsedAt = System.currentTimeMillis(),
                    )
                writeEntries(prefs, list)
                reloadList()
            }
        } else {
            val initialEmail = safeUser?.email.orEmpty()
            list.add(
                VaultEntry(
                    id = currentId,
                    name = safeUser?.name.orEmpty().ifBlank { defaultLabel(list.size + 1) },
                    email = initialEmail,
                    photoPath = safeUser?.photoUrl?.takeIf { it.isNotBlank() }.orEmpty(),
                    isSignedIn = initialEmail.isNotBlank(),
                    lastUsedAt = System.currentTimeMillis(),
                ),
            )
            writeEntries(prefs, list)
            reloadList()
        }
    }

    override fun updateActiveProfile(
        name: String?,
        photoPath: String?,
    ) {
        val currentId = currentActiveId(prefs)
        val list = readEntries(prefs).toMutableList()
        val idx = list.indexOfFirst { it.id == currentId }
        if (idx < 0) return
        val existing = list[idx]
        val newName = if (name != null) name.trim().ifBlank { existing.name } else existing.name
        val newPhoto = photoPath ?: existing.photoPath
        // Mirror local photo into this account's own vault folder immediately so the switcher
        // displays this account's real unique photo without waiting for an app restart.
        if (newPhoto.startsWith("file://")) {
            val parsed = runCatching { Uri.parse(newPhoto) }.getOrNull()
            val fileName = parsed?.lastPathSegment
            val src = parsed?.path?.let { File(it) }
            if (!fileName.isNullOrBlank() && src != null && src.exists()) {
                copyIfExists(src, File(slotPhotosDir(context, currentId), fileName))
            }
        }
        if (newName != existing.name || newPhoto != existing.photoPath) {
            list[idx] = existing.copy(name = newName, photoPath = newPhoto, lastUsedAt = System.currentTimeMillis())
            writeEntries(prefs, list)
            reloadList()
        }
    }

    override fun switchTo(id: String) {
        val currentId = currentActiveId(prefs)
        if (id == currentId) return
        val entries = readEntries(prefs)
        if (entries.none { it.id == id }) return

        scope.launch {
            runCatching { commonRepository.databaseDaoCheckpoint() }
            saveLiveIntoSlot(context, currentId)
            val updated = entries.map { if (it.id == id) it.copy(lastUsedAt = System.currentTimeMillis()) else it }
            writeEntries(prefs, updated)
            prefs
                .edit()
                .putString(KEY_PENDING_SWITCH_ID, id)
                .putBoolean(KEY_PENDING_IS_NEW, false)
                .commit()
            // Do NOT sign out Firebase globally when switching between saved accounts, otherwise
            // every saved account gets logged out and falls back to "LOCAL PROFILE".
            restartApp()
        }
    }

    override fun addNewAccount() {
        val currentId = currentActiveId(prefs)
        val newId = "acct_${System.currentTimeMillis()}"
        scope.launch {
            runCatching { commonRepository.databaseDaoCheckpoint() }
            saveLiveIntoSlot(context, currentId)
            val entries = readEntries(prefs).toMutableList()
            entries.add(
                VaultEntry(
                    id = newId,
                    name = defaultLabel(entries.size + 1),
                    email = "",
                    photoPath = "",
                    lastUsedAt = System.currentTimeMillis(),
                ),
            )
            writeEntries(prefs, entries)
            prefs
                .edit()
                .putString(KEY_PENDING_SWITCH_ID, newId)
                .putBoolean(KEY_PENDING_IS_NEW, true)
                .commit()
            // Do NOT sign out Firebase globally here; ownedByOther guard keeps previous accounts signed in.
            restartApp()
        }
    }

    override fun isEmailAlreadyLoggedIn(email: String): Boolean {
        val clean = email.trim()
        if (clean.isBlank()) return false
        val currentId = currentActiveId(prefs)
        return readEntries(prefs).any { it.id != currentId && it.email.equals(clean, ignoreCase = true) }
    }

    override fun switchToGuest() {
        val currentId = currentActiveId(prefs)
        if (currentId == GUEST_ID) return
        scope.launch {
            runCatching { commonRepository.databaseDaoCheckpoint() }
            saveLiveIntoSlot(context, currentId)
            val entries = readEntries(prefs).toMutableList()
            val exists = entries.any { it.id == GUEST_ID }
            if (!exists) {
                entries.add(
                    VaultEntry(
                        id = GUEST_ID,
                        name = "Guest",
                        email = "",
                        photoPath = "",
                        lastUsedAt = System.currentTimeMillis(),
                    ),
                )
            } else {
                val idx = entries.indexOfFirst { it.id == GUEST_ID }
                entries[idx] = entries[idx].copy(lastUsedAt = System.currentTimeMillis())
            }
            writeEntries(prefs, entries)
            prefs
                .edit()
                .putString(KEY_PENDING_SWITCH_ID, GUEST_ID)
                .putBoolean(KEY_PENDING_IS_NEW, !exists)
                .commit()
            // Do NOT sign out Firebase globally when switching to Guest, so saved accounts stay signed in.
            restartApp()
        }
    }

    override fun isCurrentGuest(): Boolean = currentActiveId(prefs) == GUEST_ID

    override fun onActiveSignedOut() {
        val currentId = currentActiveId(prefs)
        scope.launch {
            runCatching { commonRepository.databaseDaoCheckpoint() }
            runCatching { commonRepository.closeDatabase() }
            // Remove the signed-out account's profile slot and local vault folder completely.
            val remaining = readEntries(prefs).filterNot { it.id == currentId }.toMutableList()
            runCatching { File(context.filesDir, "rnf_accounts/$currentId").deleteRecursively() }

            val nextAccount = remaining.maxByOrNull { it.lastUsedAt }
            if (nextAccount != null) {
                writeEntries(prefs, remaining)
                prefs
                    .edit()
                    .putString(KEY_PENDING_SWITCH_ID, nextAccount.id)
                    .putBoolean(KEY_PENDING_IS_NEW, false)
                    .commit()
            } else {
                // No other account left: drop cleanly into a fresh Guest profile.
                remaining.add(
                    VaultEntry(
                        id = GUEST_ID,
                        name = "Guest",
                        email = "",
                        photoPath = "",
                        lastUsedAt = System.currentTimeMillis(),
                    ),
                )
                writeEntries(prefs, remaining)
                prefs
                    .edit()
                    .putString(KEY_PENDING_SWITCH_ID, GUEST_ID)
                    .putBoolean(KEY_PENDING_IS_NEW, true)
                    .commit()
            }
            signOutFirebaseSafely()
            kotlinx.coroutines.delay(120L)
            restartApp()
        }
    }

    override fun removeAccount(id: String) {
        val currentId = currentActiveId(prefs)
        if (id == currentId) return
        val remaining = readEntries(prefs).filterNot { it.id == id }
        writeEntries(prefs, remaining)
        runCatching { File(context.filesDir, "rnf_accounts/$id").deleteRecursively() }
        reloadList()
    }

    private fun ensureCurrentAccountEntry() {
        val currentId = currentActiveId(prefs)
        val entries = readEntries(prefs).toMutableList()
        if (entries.none { it.id == currentId }) {
            val fbUser =
                if (currentId == GUEST_ID) {
                    null
                } else {
                    runCatching {
                        if (FirebaseApp.getApps(context).isNotEmpty()) FirebaseAuth.getInstance().currentUser else null
                    }.getOrNull()
                }
            val fbEmail = fbUser?.email.orEmpty()
            val ownedByOther =
                fbEmail.isNotBlank() &&
                    entries.any { it.id != currentId && it.email.equals(fbEmail, ignoreCase = true) }
            val safeUser = if (ownedByOther) null else fbUser
            entries.add(
                VaultEntry(
                    id = currentId,
                    name = safeUser?.displayName?.takeIf { it.isNotBlank() } ?: if (currentId == GUEST_ID) "Guest" else "Account 1",
                    email = if (currentId == GUEST_ID) "" else safeUser?.email.orEmpty(),
                    photoPath = safeUser?.photoUrl?.toString()?.takeIf { it.isNotBlank() }.orEmpty(),
                    isSignedIn = currentId != GUEST_ID && !safeUser?.email.isNullOrBlank(),
                    lastUsedAt = System.currentTimeMillis(),
                ),
            )
            writeEntries(prefs, entries)
        }
    }

    private fun reloadList() {
        val currentId = currentActiveId(prefs)
        _activeId.value = currentId
        _accounts.value =
            readEntries(prefs)
                .sortedWith(compareByDescending<VaultEntry> { it.id == currentId }.thenByDescending { it.lastUsedAt })
                .map { entry ->
                    // If the saved photo points to a local file inside another slot's folder, remap safely
                    val resolvedPhoto =
                        resolveDisplayPhoto(context, entry, isCurrent = entry.id == currentId)
                    val isGuestSlot = entry.id == GUEST_ID
                    SavedRnfAccount(
                        id = entry.id,
                        name = entry.name,
                        email = if (isGuestSlot) "" else entry.email,
                        isCurrent = entry.id == currentId,
                        photoPath = resolvedPhoto,
                        isGuest = isGuestSlot,
                        isSignedIn = !isGuestSlot && (entry.isSignedIn || entry.email.isNotBlank()),
                    )
                }
    }

    private fun signOutFirebaseSafely() {
        runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseAuth.getInstance().signOut()
            }
        }
    }

    private fun restartApp() {
        val appCtx = context.applicationContext
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            runCatching {
                val restart =
                    Intent(appCtx, AccountRestartActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                        putExtra(AccountRestartActivity.EXTRA_OLD_PID, Process.myPid())
                    }
                appCtx.startActivity(restart)
            }
        }
    }

    private data class VaultEntry(
        val id: String,
        val name: String,
        val email: String,
        val photoPath: String,
        val lastUsedAt: Long,
        val isSignedIn: Boolean = email.isNotBlank(),
    )

    companion object {
        private const val PREFS_NAME = "rnf_account_vault"
        private const val KEY_ACTIVE_ID = "active_id"
        private const val KEY_PENDING_SWITCH_ID = "pending_switch_id"
        private const val KEY_PENDING_IS_NEW = "pending_is_new"
        private const val KEY_ACCOUNTS_JSON = "accounts_json"
        private const val DEFAULT_ID = "default"
        private const val GUEST_ID = "guest"
        private const val PROFILE_PHOTO_FILE = "rnf_profile_cloud.jpg"

        private fun defaultLabel(index: Int) = "Account $index"

        fun currentSlotId(context: Context): String =
            currentActiveId(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))

        private fun sanitizeSlotId(id: String): String =
            id.replace(Regex("[^a-zA-Z0-9_-]"), "_")

        private fun currentActiveId(prefs: android.content.SharedPreferences): String =
            prefs.getString(KEY_ACTIVE_ID, DEFAULT_ID)?.takeIf { it.isNotBlank() } ?: DEFAULT_ID

        private fun slotDir(context: Context, id: String): File =
            File(context.filesDir, "rnf_accounts/$id").apply { mkdirs() }

        private fun slotPhotosDir(context: Context, id: String): File =
            File(slotDir(context, id), "photos").apply { mkdirs() }

        private fun liveDb(context: Context): File = context.getDatabasePath(DB_NAME)

        private fun liveDataStore(context: Context): File =
            File(context.filesDir, "datastore/$SETTINGS_FILENAME.preferences_pb")

        private fun livePlaylistCoversDir(context: Context): File =
            File(context.filesDir, "playlist_covers")

        private fun isCloudPhotoFileName(name: String): Boolean =
            name == PROFILE_PHOTO_FILE || (name.startsWith("rnf_profile_cloud_") && name.endsWith(".jpg"))

        private fun isPickedProfilePhotoFileName(name: String): Boolean =
            name.startsWith("profile_") && name.endsWith(".jpg")

        private fun liveProfilePhotoFiles(context: Context): List<File> {
            val rootCloud =
                context.filesDir
                    .listFiles { file -> file.isFile && (isCloudPhotoFileName(file.name) || isPickedProfilePhotoFileName(file.name)) }
                    ?.toList()
                    .orEmpty()
            val pickedInCovers =
                livePlaylistCoversDir(context)
                    .listFiles { file -> file.isFile && isPickedProfilePhotoFileName(file.name) }
                    ?.toList()
                    .orEmpty()
            return rootCloud + pickedInCovers
        }

        private fun resolveDisplayPhoto(
            context: Context,
            entry: VaultEntry,
            isCurrent: Boolean,
        ): String {
            val raw = entry.photoPath
            if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
            if (raw.isBlank()) return ""
            val parsed = runCatching { Uri.parse(raw) }.getOrNull() ?: return if (isCurrent) raw else ""
            val fileName = parsed.lastPathSegment ?: return if (isCurrent) raw else ""
            val candidate =
                if (isCurrent) {
                    val direct = parsed.path?.let { File(it) }
                    when {
                        direct != null && direct.exists() -> direct
                        isPickedProfilePhotoFileName(fileName) -> File(livePlaylistCoversDir(context), fileName)
                        else -> File(context.filesDir, fileName)
                    }
                } else {
                    File(context.filesDir, "rnf_accounts/${entry.id}/photos/$fileName")
                }
            return if (candidate.exists()) "file://${candidate.absolutePath}" else ""
        }

        private fun copyIfExists(src: File, dst: File) {
            if (src.exists()) {
                dst.parentFile?.mkdirs()
                src.copyTo(dst, overwrite = true)
            } else if (dst.exists()) {
                dst.delete()
            }
        }

        private fun saveLiveIntoSlot(context: Context, id: String) {
            val dir = slotDir(context, id)
            val db = liveDb(context)
            copyIfExists(db, File(dir, DB_NAME))
            copyIfExists(File("${db.path}-wal"), File(dir, "$DB_NAME-wal"))
            copyIfExists(File("${db.path}-shm"), File(dir, "$DB_NAME-shm"))
            copyIfExists(liveDataStore(context), File(dir, "$SETTINGS_FILENAME.preferences_pb"))

            // Save ONLY this slot's own local profile photos (never sweep in another slot's cloud file).
            val ownCloudName = "rnf_profile_cloud_${sanitizeSlotId(id)}.jpg"
            val photosDir = slotPhotosDir(context, id)
            photosDir.listFiles()?.forEach { runCatching { it.delete() } }
            liveProfilePhotoFiles(context).forEach { file ->
                if (!file.name.startsWith("rnf_profile_cloud_") || file.name == ownCloudName) {
                    copyIfExists(file, File(photosDir, file.name))
                }
            }
        }

        private fun clearLiveFiles(context: Context) {
            val db = liveDb(context)
            runCatching { db.delete() }
            runCatching { File("${db.path}-wal").delete() }
            runCatching { File("${db.path}-shm").delete() }
            runCatching { liveDataStore(context).delete() }
            // Delete ALL local profile photos so the next/new account never inherits the previous one!
            liveProfilePhotoFiles(context).forEach { runCatching { it.delete() } }
        }

        private fun restoreSlotIntoLive(context: Context, id: String) {
            val dir = File(context.filesDir, "rnf_accounts/$id")
            if (!dir.exists()) return
            val db = liveDb(context)
            db.parentFile?.mkdirs()
            copyIfExists(File(dir, DB_NAME), db)
            copyIfExists(File(dir, "$DB_NAME-wal"), File("${db.path}-wal"))
            copyIfExists(File(dir, "$DB_NAME-shm"), File("${db.path}-shm"))
            copyIfExists(File(dir, "$SETTINGS_FILENAME.preferences_pb"), liveDataStore(context))

            // Restore this account's own saved profile photos to their real live folders.
            val photosDir = File(dir, "photos")
            photosDir.listFiles()?.forEach { file ->
                if (file.isFile) {
                    val dest =
                        if (isPickedProfilePhotoFileName(file.name)) {
                            File(livePlaylistCoversDir(context).apply { mkdirs() }, file.name)
                        } else {
                            File(context.filesDir, file.name)
                        }
                    copyIfExists(file, dest)
                }
            }
        }

        /**
         * MUST be called at the very top of `RnfMusicApplication.onCreate()` before Koin, Room, or DataStore
         * opens any file. Applies a pending account switch atomically on cold restart.
         */
        fun applyPendingSwitchIfAny(context: Context) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val targetId = prefs.getString(KEY_PENDING_SWITCH_ID, null)?.takeIf { it.isNotBlank() } ?: return
            val isNew = prefs.getBoolean(KEY_PENDING_IS_NEW, false)
            runCatching {
                clearLiveFiles(context)
                if (!isNew) {
                    restoreSlotIntoLive(context, targetId)
                }
            }
            prefs
                .edit()
                .putString(KEY_ACTIVE_ID, targetId)
                .remove(KEY_PENDING_SWITCH_ID)
                .putBoolean(KEY_PENDING_IS_NEW, false)
                .commit()
        }

        private fun readEntries(prefs: android.content.SharedPreferences): List<VaultEntry> {
            val raw = prefs.getString(KEY_ACCOUNTS_JSON, null) ?: return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val email = obj.optString("email")
                        add(
                            VaultEntry(
                                id = id,
                                name = obj.optString("name"),
                                email = email,
                                photoPath = obj.optString("photoPath"),
                                lastUsedAt = obj.optLong("lastUsedAt", 0L),
                                isSignedIn = obj.optBoolean("isSignedIn", email.isNotBlank()),
                            ),
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        private fun writeEntries(prefs: android.content.SharedPreferences, entries: List<VaultEntry>) {
            val arr = JSONArray()
            entries.forEach {
                arr.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("name", it.name)
                        .put("email", it.email)
                        .put("photoPath", it.photoPath)
                        .put("lastUsedAt", it.lastUsedAt)
                        .put("isSignedIn", it.isSignedIn),
                )
            }
            prefs.edit().putString(KEY_ACCOUNTS_JSON, arr.toString()).commit()
        }
    }
}
