package com.rnfverse.data.di.loader

import com.rnfverse.data.librarysync.CloudLibraryRepositoryImpl
import com.rnfverse.domain.repository.CloudLibraryRepository
import com.rnfmusic.media_jvm.di.loadDesktopPlayerModule
import com.rnfverse.data.browserlogin.BrowserLoginRepositoryImpl
import com.rnfverse.data.librarysync.LibrarySyncHostRepositoryImpl
import com.rnfverse.data.librarysync.SyncApplier
import com.rnfverse.data.librarysync.SyncEngine
import com.rnfverse.data.librarysync.SyncedSettings
import com.rnfverse.data.loginsync.LoginSyncHostRepositoryImpl
import com.rnfverse.data.loginsync.LoginSyncStore
import com.rnfverse.domain.repository.LibrarySyncHostRepository
import com.rnfverse.domain.repository.LibrarySyncRepository
import com.rnfverse.domain.repository.LoginSyncHostRepository
import com.rnfverse.domain.repository.BrowserLoginRepository
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module

actual fun loadMediaService() {
    loadDesktopPlayerModule()
}

actual fun loadLoginSyncModule() {
    loadKoinModules(
        module {
            single { LoginSyncStore(get(), get(), get()) }
            single<LoginSyncHostRepository> { LoginSyncHostRepositoryImpl(get()) }
            // Library sync (#2663): this computer keeps the log and serves its paired phones.
            single { SyncedSettings(get(), get()) }
            single { SyncEngine(get(), get(), SyncApplier(get(), get()), get()) }
            single<CloudLibraryRepository> { CloudLibraryRepositoryImpl(get(), get(), SyncApplier(get(), get()), get(), get()) }
            single<LibrarySyncHostRepository> { LibrarySyncHostRepositoryImpl(get(), get(), get(), get(), get(), get()) }
            single<LibrarySyncRepository> { get<LibrarySyncHostRepository>() }
            single<BrowserLoginRepository> { BrowserLoginRepositoryImpl() }
        },
    )
}
