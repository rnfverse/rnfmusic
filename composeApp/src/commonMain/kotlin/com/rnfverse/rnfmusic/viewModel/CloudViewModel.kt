package com.rnfverse.rnfmusic.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rnfverse.domain.data.entities.LocalPlaylistEntity
import com.rnfverse.domain.repository.CloudLibraryRepository
import com.rnfverse.domain.repository.LocalPlaylistRepository
import com.rnfverse.rnfmusic.auth.AuthBridge
import com.rnfverse.rnfmusic.auth.CloudBridge
import com.rnfverse.rnfmusic.auth.CloudStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

class CloudViewModel(
    private val library: CloudLibraryRepository,
    localPlaylists: LocalPlaylistRepository,
) : ViewModel() {
    val playlists: StateFlow<List<LocalPlaylistEntity>> =
        localPlaylists.getAllLocalPlaylists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val busy = MutableStateFlow(false)
    val message = MutableStateFlow("")

    /** The code just created, shown as a QR until dismissed. */
    val shared = MutableStateFlow<String?>(null)
    val shareStatus = MutableStateFlow("")
    val shareBusy = MutableStateFlow(false)
    val stats = MutableStateFlow<List<String>>(emptyList())

    private fun run(action: suspend (CloudStore, String) -> String) {
        if (busy.value) return
        val store = CloudBridge.store ?: return
        val uid = store.userId() ?: return
        busy.value = true
        message.value = "Working…"
        viewModelScope.launch {
            message.value =
                try {
                    action(store, "users/$uid/data")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    "Failed: ${e.message ?: "check your connection"}"
                }
            busy.value = false
        }
    }

    /** Replaces the saved copy with what is on this phone. */
    fun backUp() =
        run { store, root ->
            val mine = library.exportLibrary()
            store.write("$root/library", mine)
            "Backed up: ${library.summary(mine)}."
        }

    fun restore() =
        run { store, root ->
            val saved = store.read("$root/library")
            if (saved == null) {
                "There is no backup yet."
            } else {
                library.mergeLibrary(saved, restoreSettings = true)
                "Restored: ${library.summary(saved)}."
            }
        }

    /** Merges both ways. Deletions are not carried over, and saved settings stay as they are. */
    fun sync() =
        run { store, root ->
            val saved = store.read("$root/library")
            saved?.let { library.mergeLibrary(it, restoreSettings = false) }
            val mine = library.exportLibrary()
            store.write("$root/library", if (saved == null) mine else library.keepSettings(mine, saved))
            "Synced: ${library.summary(mine)}."
        }

    fun share(playlistId: Long) {
        if (shareBusy.value) return
        val store = CloudBridge.store ?: run {
            shareStatus.value = "Cloud sharing is not set up in this build."
            return
        }
        val uid = store.userId() ?: run {
            shareStatus.value = "Sign in to RnfMusic in Profile first."
            return
        }
        shareBusy.value = true
        shareStatus.value = "Creating your code…"
        message.value = "Working…"
        viewModelScope.launch {
            try {
                withTimeout(25_000L) {
                    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                    val code = (1..10).map { alphabet.random() }.joinToString("")
                    val payload = library.exportPlaylist(playlistId)
                    // Write the share payload first so the QR code appears as soon as it is readable.
                    store.write("shares/$code", payload)
                    shared.value = code
                    shareStatus.value = ""
                    message.value = "Share code: $code"
                    // Index the code in the user's record best-effort (so account deletion can clean it up).
                    runCatching {
                        val codes = store.read("users/$uid/data/codes").orEmpty()
                        store.write("users/$uid/data/codes", "$codes$code\n")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val err = "Failed: ${e.message ?: "check your connection and Firestore rules."}"
                shareStatus.value = err
                message.value = err
            } finally {
                shareBusy.value = false
            }
        }
    }

    fun importShared(code: String) =
        run { store, _ ->
            val shared = store.read("shares/${code.trim().uppercase()}")
            if (shared == null) "No playlist has that code." else "Added \"${library.importPlaylist(shared)}\"."
        }

    fun updateStats() =
        run { store, root ->
            val merged = library.monthlyStats(store.read("$root/stats"))
            store.write("$root/stats", merged)
            stats.value = library.describeStats(merged)
            if (stats.value.isEmpty()) "No listening history yet. Turn on local tracking to collect it." else "Stats saved."
        }

    fun deleteAccount() =
        run { store, root ->
            store.read("$root/codes").orEmpty().lines().filter { it.isNotBlank() }.forEach { store.delete("shares/$it") }
            listOf("library", "stats", "codes").forEach { store.delete("$root/$it") }
            // The account's own record (name, email, photo), if an earlier version wrote one.
            store.delete(root.removeSuffix("/data"))
            store.deleteAccount()
            AuthBridge.refresh()
            "Account deleted."
        }
}
