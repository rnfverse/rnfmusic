package com.rnfverse.rnfmusic.service.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.rnfverse.domain.manager.DataStoreManager
import com.rnfverse.domain.repository.CloudLibraryRepository
import com.rnfverse.rnfmusic.auth.CloudBridge
import kotlinx.coroutines.flow.firstOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Periodically backs up the signed-in RnfMusic user's library, notifications, settings, and profile
 * to Cloud Firestore. Writing via FirestoreCloudStore.write() atomically replaces the old copy and
 * removes any leftover old parts. Pauses automatically when the user chooses "Sync later" after restoring a backup.
 */
class CloudAutoSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params),
    KoinComponent {
    private val library: CloudLibraryRepository by inject()
    private val dataStoreManager: DataStoreManager by inject()

    override suspend fun doWork(): Result {
        if (com.rnfverse.ktorext.network.AppNetwork.current.offlineOnly) return Result.success()
        if (dataStoreManager.getString("auto_sync_paused").firstOrNull() == "1") return Result.success()
        val store = CloudBridge.store ?: return Result.success()
        val uid = store.userId() ?: return Result.success()
        val vault = com.rnfverse.rnfmusic.auth.AccountVaultBridge.controller
        val fbEmail =
            runCatching {
                com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email.orEmpty()
            }.getOrDefault("")
        if (vault?.isCurrentGuest() == true || vault?.isEmailAlreadyLoggedIn(fbEmail) == true) {
            return Result.success()
        }
        return try {
            val backup = library.exportLibrary()
            store.write("users/$uid/data/library", backup)
            // Also keep the compressed profile picture synced in the cloud.
            val photoData = CloudBridge.exportProfilePhoto?.invoke()
            if (!photoData.isNullOrBlank()) {
                runCatching { store.write("users/$uid/data/profile_photo", photoData) }
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
