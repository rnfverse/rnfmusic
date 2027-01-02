package com.rnfverse.rnfmusic.auth

import com.rnfverse.common.DB_NAME
import com.rnfverse.common.SETTINGS_FILENAME
import com.rnfverse.data.io.getHomeFolderPath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.system.exitProcess

/**
 * Full isolated multi-account vault manager for Desktop — matches Android's `AccountVaultManager`:
 * each slot keeps its own completely separate copy of:
 *  - Room database (`~/.rnfmusic/db/<DB_NAME>` + `-wal` / `-shm`)
 *  - DataStore preferences (`~/.rnfmusic/<SETTINGS_FILENAME>.preferences_pb`: settings, YT/Spotify cookies, theme, RnfMixes)
 *  - RnfMusic session (`~/.rnfmusic/account.properties`)
 *  - yt-dlp cookies (`~/.rnfmusic/ytdlp-cookie.txt`)
 *  - Profile photos (`rnf_profile_cloud_*.jpg` and `playlist_covers/profile_*.jpg`)
 *
 * On switch / add account / Guest / sign out, the live files are saved into `~/.rnfmusic/slots/<id>/`,
 * `pendingSwitchId` is recorded, and the app restarts cleanly so [applyPendingSwitchIfAny] runs BEFORE
 * Koin, Room, or DataStore opens any file.
 */
class DesktopAccountVaultManager : AccountVaultController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _activeId = MutableStateFlow(DEFAULT_ID)
    override val activeId: StateFlow<String> = _activeId.asStateFlow()

    private val _accounts = MutableStateFlow<List<SavedRnfAccount>>(emptyList())
    override val accounts: StateFlow<List<SavedRnfAccount>> = _accounts.asStateFlow()

    private var state: VaultState = loadState(storeFile())

    /** Optional hook to checkpoint Room DB before copying files on switch. */
    var onBeforeSwitch: (suspend () -> Unit)? = null

    /** Optional hook fired if this launch came from "Add account" (opens login right away). */
    var onOpenLoginAfterSwitch: (() -> Unit)? = null

    init {
        ensureDefault()
        publish()
        if (state.pendingOpenLogin) {
            state = state.copy(pendingOpenLogin = false)
            saveState(storeFile(), state)
            onOpenLoginAfterSwitch?.invoke()
        }
    }

    /** Call once after [onOpenLoginAfterSwitch] is wired in case init ran before it was assigned. */
    fun consumePendingOpenLogin(): Boolean {
        if (!state.pendingOpenLogin) return false
        state = state.copy(pendingOpenLogin = false)
        saveState(storeFile(), state)
        return true
    }

    override fun syncActiveUser(user: AuthUser?) {
        val currentId = state.activeId
        if (currentId == GUEST_ID) return
        val email = user?.email?.trim().orEmpty()
        val ownedByOther =
            email.isNotBlank() && state.entries.any { it.id != currentId && it.email.equals(email, ignoreCase = true) }
        if (ownedByOther || user == null) return

        val entries = state.entries.toMutableList()
        val idx = entries.indexOfFirst { it.id == currentId }
        if (idx >= 0) {
            val existing = entries[idx]
            val matches = existing.email.isBlank() || existing.email.equals(email, ignoreCase = true)
            if (!matches) return
            val updated =
                existing.copy(
                    name = existing.name.ifBlank { user.name.orEmpty() },
                    email = email.ifBlank { existing.email },
                    photoPath = existing.photoPath.ifBlank { user.photoUrl },
                    isSignedIn = existing.isSignedIn || email.isNotBlank(),
                    lastUsedAt = System.currentTimeMillis(),
                )
            if (updated != existing) {
                entries[idx] = updated
                state = state.copy(entries = entries)
                saveState(storeFile(), state)
                publish()
            }
        } else {
            entries.add(
                VaultEntry(
                    id = currentId,
                    name = user.name.orEmpty().ifBlank { "Account ${entries.size + 1}" },
                    email = email,
                    photoPath = user.photoUrl,
                    isSignedIn = email.isNotBlank(),
                    lastUsedAt = System.currentTimeMillis(),
                ),
            )
            state = state.copy(entries = entries)
            saveState(storeFile(), state)
            publish()
        }
    }

    override fun updateActiveProfile(
        name: String?,
        photoPath: String?,
    ) {
        val currentId = state.activeId
        val entries = state.entries.toMutableList()
        val idx = entries.indexOfFirst { it.id == currentId }
        if (idx < 0) return
        val existing = entries[idx]
        val newPhoto = photoPath ?: existing.photoPath
        if (newPhoto.startsWith("file://")) {
            val parsed = runCatching { java.net.URI(newPhoto) }.getOrNull()
            val src = parsed?.path?.let { File(it) }
            if (src != null && src.exists()) {
                copyIfExists(src, File(slotPhotosDir(currentId), src.name))
            }
        }
        val updated =
            existing.copy(
                name = if (name != null) name.trim().ifBlank { existing.name } else existing.name,
                photoPath = newPhoto,
                lastUsedAt = System.currentTimeMillis(),
            )
        if (updated != existing) {
            entries[idx] = updated
            state = state.copy(entries = entries)
            saveState(storeFile(), state)
            publish()
        }
    }

    override fun switchTo(id: String) {
        val currentId = state.activeId
        if (id == currentId || state.entries.none { it.id == id }) return
        scope.launch {
            runCatching { onBeforeSwitch?.invoke() }
            saveLiveIntoSlot(currentId)
            val entries =
                state.entries.map {
                    if (it.id == id) it.copy(lastUsedAt = System.currentTimeMillis()) else it
                }
            state =
                state.copy(
                    entries = entries,
                    pendingSwitchId = id,
                    pendingIsNew = false,
                    pendingOpenLogin = false,
                )
            saveState(storeFile(), state)
            restartDesktopApp()
        }
    }

    override fun addNewAccount() {
        val currentId = state.activeId
        scope.launch {
            runCatching { onBeforeSwitch?.invoke() }
            saveLiveIntoSlot(currentId)
            val newId = "acct_${System.currentTimeMillis()}"
            val entries = state.entries.toMutableList()
            entries.add(
                VaultEntry(
                    id = newId,
                    name = "Account ${entries.size + 1}",
                    email = "",
                    photoPath = "",
                    isSignedIn = false,
                    lastUsedAt = System.currentTimeMillis(),
                ),
            )
            state =
                state.copy(
                    entries = entries,
                    pendingSwitchId = newId,
                    pendingIsNew = true,
                    pendingOpenLogin = true,
                )
            saveState(storeFile(), state)
            restartDesktopApp()
        }
    }

    override fun switchToGuest() {
        val currentId = state.activeId
        if (currentId == GUEST_ID) return
        scope.launch {
            runCatching { onBeforeSwitch?.invoke() }
            saveLiveIntoSlot(currentId)
            val entries = state.entries.toMutableList()
            val idx = entries.indexOfFirst { it.id == GUEST_ID }
            val isNewGuest = idx < 0
            if (idx >= 0) {
                entries[idx] = entries[idx].copy(lastUsedAt = System.currentTimeMillis())
            } else {
                entries.add(
                    VaultEntry(
                        id = GUEST_ID,
                        name = "Guest",
                        email = "",
                        photoPath = "",
                        isSignedIn = false,
                        lastUsedAt = System.currentTimeMillis(),
                    ),
                )
            }
            state =
                state.copy(
                    entries = entries,
                    pendingSwitchId = GUEST_ID,
                    pendingIsNew = isNewGuest && !slotDir(GUEST_ID).exists(),
                    pendingOpenLogin = false,
                )
            saveState(storeFile(), state)
            restartDesktopApp()
        }
    }

    override fun isCurrentGuest(): Boolean = state.activeId == GUEST_ID

    override fun isEmailAlreadyLoggedIn(email: String): Boolean {
        val clean = email.trim()
        if (clean.isBlank()) return false
        return state.entries.any { it.id != state.activeId && it.email.equals(clean, ignoreCase = true) }
    }

    override fun onActiveSignedOut() {
        val currentId = state.activeId
        scope.launch {
            runCatching { onBeforeSwitch?.invoke() }
            runCatching { File(baseDir(), "slots/$currentId").deleteRecursively() }
            val remaining = state.entries.filterNot { it.id == currentId }.toMutableList()
            val next = remaining.maxByOrNull { it.lastUsedAt }
            val targetId: String
            val isNew: Boolean
            if (next != null) {
                targetId = next.id
                isNew = false
            } else {
                targetId = GUEST_ID
                isNew = true
                remaining.add(VaultEntry(id = GUEST_ID, name = "Guest", lastUsedAt = System.currentTimeMillis()))
            }
            state =
                state.copy(
                    entries = remaining,
                    pendingSwitchId = targetId,
                    pendingIsNew = isNew,
                    pendingOpenLogin = false,
                )
            saveState(storeFile(), state)
            restartDesktopApp()
        }
    }

    override fun removeAccount(id: String) {
        if (id == state.activeId) return
        runCatching { File(baseDir(), "slots/$id").deleteRecursively() }
        state = state.copy(entries = state.entries.filterNot { it.id == id })
        saveState(storeFile(), state)
        publish()
    }

    private fun ensureDefault() {
        if (state.entries.none { it.id == state.activeId }) {
            val entries = state.entries.toMutableList()
            entries.add(
                VaultEntry(
                    id = state.activeId,
                    name = if (state.activeId == GUEST_ID) "Guest" else "Account 1",
                    lastUsedAt = System.currentTimeMillis(),
                ),
            )
            state = state.copy(entries = entries)
            saveState(storeFile(), state)
        }
    }

    private fun publish() {
        val currentId = state.activeId
        _activeId.value = currentId
        _accounts.value =
            state.entries
                .sortedWith(compareByDescending<VaultEntry> { it.id == currentId }.thenByDescending { it.lastUsedAt })
                .map { entry ->
                    val isGuest = entry.id == GUEST_ID
                    SavedRnfAccount(
                        id = entry.id,
                        name = entry.name,
                        email = if (isGuest) "" else entry.email,
                        isCurrent = entry.id == currentId,
                        photoPath = resolveDisplayPhoto(entry, isCurrent = entry.id == currentId),
                        isGuest = isGuest,
                        isSignedIn = !isGuest && (entry.isSignedIn || entry.email.isNotBlank()),
                    )
                }
    }

    @Serializable
    private data class VaultState(
        val activeId: String = DEFAULT_ID,
        val entries: List<VaultEntry> = emptyList(),
        val pendingSwitchId: String? = null,
        val pendingIsNew: Boolean = false,
        val pendingOpenLogin: Boolean = false,
    )

    @Serializable
    private data class VaultEntry(
        val id: String,
        val name: String = "",
        val email: String = "",
        val photoPath: String = "",
        val isSignedIn: Boolean = false,
        val lastUsedAt: Long = 0L,
    )

    companion object {
        private const val DEFAULT_ID = "default"
        private const val GUEST_ID = "guest"
        private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

        private fun baseDir(): File = File(getHomeFolderPath(listOf(".rnfmusic"))).apply { mkdirs() }
        private fun storeFile(): File = File(baseDir(), "accounts_vault.json")
        private fun slotDir(id: String): File = File(baseDir(), "slots/$id")
        private fun slotPhotosDir(id: String): File = File(slotDir(id), "photos").apply { mkdirs() }
        private fun liveDb(): File = File(getHomeFolderPath(listOf(".rnfmusic", "db")), DB_NAME)
        private fun liveDataStore(): File = File(baseDir(), "$SETTINGS_FILENAME.preferences_pb")
        private fun liveAccountProps(): File = File(baseDir(), "account.properties")
        private fun liveYtCookie(): File = File(baseDir(), "ytdlp-cookie.txt")
        private fun liveCoversDir(): File = File(baseDir(), "playlist_covers")

        private fun isCloudPhoto(name: String): Boolean =
            name == "rnf_profile_cloud.jpg" || (name.startsWith("rnf_profile_cloud_") && name.endsWith(".jpg"))

        private fun isPickedPhoto(name: String): Boolean =
            name.startsWith("profile_") && name.endsWith(".jpg")

        private fun sanitizeId(id: String): String = id.replace(Regex("[^a-zA-Z0-9_-]"), "_")

        private fun liveProfilePhotoFiles(): List<File> {
            val root =
                baseDir()
                    .listFiles { f -> f.isFile && (isCloudPhoto(f.name) || isPickedPhoto(f.name)) }
                    ?.toList()
                    .orEmpty()
            val picked =
                liveCoversDir()
                    .listFiles { f -> f.isFile && isPickedPhoto(f.name) }
                    ?.toList()
                    .orEmpty()
            return root + picked
        }

        private fun resolveDisplayPhoto(entry: VaultEntry, isCurrent: Boolean): String {
            val raw = entry.photoPath
            if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
            if (raw.isBlank()) return ""
            val parsed = runCatching { java.net.URI(raw) }.getOrNull() ?: return if (isCurrent) raw else ""
            val fileName = parsed.path?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: return if (isCurrent) raw else ""
            val candidate =
                if (isCurrent) {
                    val direct = parsed.path?.let { File(it) }
                    when {
                        direct != null && direct.exists() -> direct
                        isPickedPhoto(fileName) -> File(liveCoversDir(), fileName)
                        else -> File(baseDir(), fileName)
                    }
                } else {
                    File(slotDir(entry.id), "photos/$fileName")
                }
            return if (candidate.exists()) candidate.toURI().toString() else ""
        }

        private fun copyIfExists(src: File, dst: File) {
            if (src.exists()) {
                dst.parentFile?.mkdirs()
                src.copyTo(dst, overwrite = true)
            } else if (dst.exists()) {
                dst.delete()
            }
        }

        private fun saveLiveIntoSlot(id: String) {
            val dir = slotDir(id).apply { mkdirs() }
            val db = liveDb()
            copyIfExists(db, File(dir, DB_NAME))
            copyIfExists(File("${db.path}-wal"), File(dir, "$DB_NAME-wal"))
            copyIfExists(File("${db.path}-shm"), File(dir, "$DB_NAME-shm"))
            copyIfExists(liveDataStore(), File(dir, "$SETTINGS_FILENAME.preferences_pb"))
            copyIfExists(liveAccountProps(), File(dir, "account.properties"))
            copyIfExists(liveYtCookie(), File(dir, "ytdlp-cookie.txt"))

            val ownCloud = "rnf_profile_cloud_${sanitizeId(id)}.jpg"
            val photos = slotPhotosDir(id)
            photos.listFiles()?.forEach { runCatching { it.delete() } }
            liveProfilePhotoFiles().forEach { f ->
                if (!f.name.startsWith("rnf_profile_cloud_") || f.name == ownCloud) {
                    copyIfExists(f, File(photos, f.name))
                }
            }
        }

        private fun clearLiveFiles() {
            val db = liveDb()
            runCatching { db.delete() }
            runCatching { File("${db.path}-wal").delete() }
            runCatching { File("${db.path}-shm").delete() }
            runCatching { liveDataStore().delete() }
            runCatching { liveAccountProps().delete() }
            runCatching { liveYtCookie().delete() }
            liveProfilePhotoFiles().forEach { runCatching { it.delete() } }
        }

        private fun restoreSlotIntoLive(id: String) {
            val dir = slotDir(id)
            if (!dir.exists()) return
            val db = liveDb().apply { parentFile?.mkdirs() }
            copyIfExists(File(dir, DB_NAME), db)
            copyIfExists(File(dir, "$DB_NAME-wal"), File("${db.path}-wal"))
            copyIfExists(File(dir, "$DB_NAME-shm"), File("${db.path}-shm"))
            copyIfExists(File(dir, "$SETTINGS_FILENAME.preferences_pb"), liveDataStore())
            copyIfExists(File(dir, "account.properties"), liveAccountProps())
            copyIfExists(File(dir, "ytdlp-cookie.txt"), liveYtCookie())

            val photos = File(dir, "photos")
            photos.listFiles()?.forEach { f ->
                if (f.isFile) {
                    val dst = if (isPickedPhoto(f.name)) File(liveCoversDir().apply { mkdirs() }, f.name) else File(baseDir(), f.name)
                    copyIfExists(f, dst)
                }
            }
        }

        /**
         * MUST run in `DesktopApp.kt` BEFORE `startKoin` so no DB or DataStore file is open yet.
         */
        fun applyPendingSwitchIfAny() {
            val sf = storeFile()
            val loaded = loadState(sf)
            val targetId = loaded.pendingSwitchId?.takeIf { it.isNotBlank() } ?: return
            runCatching {
                clearLiveFiles()
                if (!loaded.pendingIsNew) {
                    restoreSlotIntoLive(targetId)
                }
            }
            val updated =
                loaded.copy(
                    activeId = targetId,
                    pendingSwitchId = null,
                    pendingIsNew = false,
                )
            saveState(sf, updated)
        }

        private fun loadState(file: File): VaultState =
            runCatching {
                if (!file.exists()) return VaultState()
                json.decodeFromString(VaultState.serializer(), file.readText())
            }.getOrDefault(VaultState())

        private fun saveState(file: File, state: VaultState) {
            runCatching {
                file.parentFile?.mkdirs()
                file.writeText(json.encodeToString(state))
            }
        }

        private fun restartDesktopApp() {
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val appPath =
                runCatching {
                    val cmd = ProcessHandle.current().info().command().orElse("")
                    cmd
                }.getOrDefault("")
            runCatching {
                if (os.contains("mac") && appPath.contains(".app/Contents/")) {
                    val bundle = appPath.substringBefore(".app/Contents/") + ".app"
                    ProcessBuilder("sh", "-c", "sleep 1; open -n \"$bundle\"").start()
                } else if (os.contains("win") && appPath.endsWith(".exe", ignoreCase = true)) {
                    ProcessBuilder("cmd", "/c", "timeout /t 1 /nobreak >nul & start \"\" \"$appPath\"").start()
                } else if (appPath.isNotBlank() && !appPath.endsWith("/java") && !appPath.endsWith("\\java.exe")) {
                    ProcessBuilder("sh", "-c", "sleep 1; exec \"$appPath\"").start()
                }
            }
            exitProcess(0)
        }
    }
}
