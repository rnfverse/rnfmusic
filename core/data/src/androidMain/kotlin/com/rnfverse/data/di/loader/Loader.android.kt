package com.rnfverse.data.di.loader

import com.rnfverse.media3.di.loadMediaService
import com.rnfverse.data.librarysync.LibrarySyncPhoneRepositoryImpl
import com.rnfverse.data.librarysync.SyncApplier
import com.rnfverse.data.librarysync.SyncEngine
import com.rnfverse.data.librarysync.SyncedSettings
import com.rnfverse.data.loginsync.LoginSyncSenderRepositoryImpl
import com.rnfverse.data.loginsync.LoginSyncStore
import com.rnfverse.data.librarysync.CloudLibraryRepositoryImpl
import com.rnfverse.domain.repository.CloudLibraryRepository
import com.rnfverse.domain.repository.LibrarySyncPhoneRepository
import com.rnfverse.domain.repository.LibrarySyncRepository
import com.rnfverse.domain.repository.LoginSyncSenderRepository
import org.koin.core.context.loadKoinModules
import org.rnfmusic.loginsync.LoginSyncClient
import org.rnfmusic.loginsync.PairedSyncClient
import org.koin.dsl.module

actual fun loadMediaService() {
    loadMediaService()
}

actual fun loadLoginSyncModule() {
    loadKoinModules(
        module {
            single { LoginSyncStore(get(), get(), get()) }
            single<LoginSyncSenderRepository> { LoginSyncSenderRepositoryImpl(get(), LoginSyncClient()) }
            // Library sync (#2663): this phone drives every round with the computer it is paired with.
            single { SyncedSettings(get(), get()) }
            single { SyncEngine(get(), get(), SyncApplier(get(), get()), get()) }
            single<CloudLibraryRepository> { CloudLibraryRepositoryImpl(get(), get(), SyncApplier(get(), get()), get(), get()) }
            single<LibrarySyncPhoneRepository> {
                LibrarySyncPhoneRepositoryImpl(get(), get(), get(), get(), get(), get(), get(), PairedSyncClient())
            }
            single<LibrarySyncRepository> { get<LibrarySyncPhoneRepository>() }
        },
    )
}
