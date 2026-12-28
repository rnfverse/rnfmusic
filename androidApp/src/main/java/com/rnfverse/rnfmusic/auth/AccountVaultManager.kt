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
        val list = readEntries(prefs).toMutableList()
        val idx = list.indexOfFirst { it.id == currentId }
        if (idx >= 0) {
            val existing = list[idx]
            val updatedName = existing.name.ifBlank { user?.name.orEmpty() }
            val updatedEmail = user?.email?.takeIf { it.isNotBlank() } ?: existing.email
            val updatedPhoto =
                existing.photoPath.ifBlank {
                    user?.photoUrl?.takeIf { it.isNotBlank() } ?: findLiveLocalPhotoUri(context)
                }
            if (updatedName != existing.name || updatedEmail != existing.email || updatedPhoto != existing.photoPath) {
                list[idx] =
                    existing.copy(
                        name = updatedName,
                        email = updatedEmail,
                        photoPath = updatedPhoto,
                        lastUsedAt = System.currentTimeMillis(),
                    )
                writeEntries(prefs, list)
                reloadList()
            }
        } else {
            list.add(
                VaultEntry(
                    id = currentId,
                    name = user?.name.orEmpty().ifBlank { defaultLabel(list.size + 1) },
                    email = user?.email.orEmpty(),
                    photoPath = user?.photoUrl?.takeIf { it.isNotBlank() } ?: findLiveLocalPhotoUri(context),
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
            signOutFirebaseSafely()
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
            signOutFirebaseSafely()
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
            signOutFirebaseSafely()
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
                runCatching {
                    if (FirebaseApp.getApps(context).isNotEmpty()) FirebaseAuth.getInstance().currentUser else null
                }.getOrNull()
            entries.add(
                VaultEntry(
                    id = currentId,
                    name = fbUser?.displayName?.takeIf { it.isNotBlank() } ?: "Account 1",
                    email = fbUser?.email.orEmpty(),
                    photoPath = fbUser?.photoUrl?.toString()?.takeIf { it.isNotBlank() } ?: findLiveLocalPhotoUri(context),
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
                    SavedRnfAccount(
                        id = entry.id,
                        name = entry.name,
                        email = entry.email,
                        isCurrent = entry.id == currentId,
                        photoPath = resolvedPhoto,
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
        val restart =
            Intent(context, AccountRestartActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                putExtra(AccountRestartActivity.EXTRA_OLD_PID, Process.myPid())
            }
        context.startActivity(restart)
    }

    private data class VaultEntry(
        val id: String,
        val name: String,
        val email: String,
        val photoPath: String,
        val lastUsedAt: Long,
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

        private fun currentActiveId(prefs: android.content.SharedPreferences): String =
            prefs.getString(KEY_ACTIVE_ID, DEFAULT_ID)?.takeIf { it.isNotBlank() } ?: DEFAULT_ID

        private fun slotDir(context: Context, id: String): File =
            File(context.filesDir, "rnf_accounts/$id").apply { mkdirs() }

        private fun slotPhotosDir(context: Context, id: String): File =
            File(slotDir(context, id), "photos").apply { mkdirs() }

        private fun liveDb(context: Context): File = context.getDatabasePath(DB_NAME)

        private fun liveDataStore(context: Context): File =
            File(context.filesDir, "datastore/$SETTINGS_FILENAME.preferences_pb")

        private fun liveProfilePhotoFiles(context: Context): List<File> =
            context.filesDir
                .listFiles { file ->
                    file.isFile && (file.name == PROFILE_PHOTO_FILE || (file.name.startsWith("profile_") && file.name.endsWith(".jpg")))
                }?.toList()
                .orEmpty()

        private fun findLiveLocalPhotoUri(context: Context): String {
            val picked = liveProfilePhotoFiles(context).maxByOrNull { it.lastModified() } ?: return ""
            return "file://${picked.absolutePath}"
        }

        private fun resolveDisplayPhoto(
            context: Context,
            entry: VaultEntry,
            isCurrent: Boolean,
        ): String {
            val raw = entry.photoPath
            if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
            if (raw.isBlank()) return ""
            val fileName = runCatching { Uri.parse(raw).lastPathSegment }.getOrNull() ?: return if (isCurrent) raw else ""
            val candidate =
                if (isCurrent) {
                    File(context.filesDir, fileName)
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

            // Save ALL local profile photos (both rnf_profile_cloud.jpg and profile_*.jpg) per slot.
            val photosDir = slotPhotosDir(context, id)
            photosDir.listFiles()?.forEach { runCatching { it.delete() } }
            liveProfilePhotoFiles(context).forEach { file ->
                copyIfExists(file, File(photosDir, file.name))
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

            // Restore this account's own saved profile photos.
            val photosDir = File(dir, "photos")
            photosDir.listFiles()?.forEach { file ->
                if (file.isFile) copyIfExists(file, File(context.filesDir, file.name))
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
                        add(
                            VaultEntry(
                                id = id,
                                name = obj.optString("name"),
                                email = obj.optString("email"),
                                photoPath = obj.optString("photoPath"),
                                lastUsedAt = obj.optLong("lastUsedAt", 0L),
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
                        .put("lastUsedAt", it.lastUsedAt),
                )
            }
            prefs.edit().putString(KEY_ACCOUNTS_JSON, arr.toString()).commit()
        }
    }
}
