package com.rnfverse.rnfmusic.service.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.rnfverse.domain.repository.CloudLibraryRepository
import com.rnfverse.rnfmusic.auth.CloudBridge
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Periodically backs up the signed-in RnfMusic user's library, settings, and profile to Cloud Firestore.
 * Writing via FirestoreCloudStore.write() atomically replaces the old copy and removes any leftover old parts.
 */
class CloudAutoSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params),
    KoinComponent {
    private val library: CloudLibraryRepository by inject()

    override suspend fun doWork(): Result {
        val store = CloudBridge.store ?: return Result.success()
        val uid = store.userId() ?: return Result.success()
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
