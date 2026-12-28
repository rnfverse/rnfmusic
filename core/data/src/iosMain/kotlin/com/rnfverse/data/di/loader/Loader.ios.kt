package com.rnfverse.data.di.loader

import com.rnfverse.common.Config.SERVICE_SCOPE
import com.rnfverse.data.player.AvPlayerAdapter
import com.rnfverse.data.player.IosAudioCache
import com.rnfverse.domain.manager.DataStoreManager
import kotlinx.coroutines.flow.first
import com.rnfverse.data.player.IosDownloads
import com.rnfverse.domain.mediaservice.handler.DownloadHandler
import com.rnfverse.domain.mediaservice.player.MediaPlayerInterface
import com.rnfverse.domain.repository.CacheRepository
import com.rnfverse.data.librarysync.LibrarySyncPhoneRepositoryImpl
import com.rnfverse.data.librarysync.SyncApplier
import com.rnfverse.data.librarysync.SyncEngine
import com.rnfverse.data.librarysync.SyncedSettings
import com.rnfverse.data.loginsync.LoginSyncSenderRepositoryImpl
import com.rnfverse.data.loginsync.LoginSyncStore
import com.rnfverse.domain.repository.LibrarySyncPhoneRepository
import com.rnfverse.domain.repository.LibrarySyncRepository
import com.rnfverse.domain.repository.LoginSyncSenderRepository
import org.rnfmusic.loginsync.LoginSyncClient
import org.rnfmusic.loginsync.PairedSyncClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.context.loadKoinModules
import org.koin.core.qualifier.named
import org.koin.dsl.module

actual fun loadMediaService() {
    loadKoinModules(module {
        single<CoroutineScope>(named(SERVICE_SCOPE)) {
            CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        }
        single { IosAudioCache { get<DataStoreManager>().maxSongCacheSize.first().toLong() } }
        single { AvPlayerAdapter(get(), get(), get()) }
        single<MediaPlayerInterface> { get<AvPlayerAdapter>() }
        single { IosDownloads(get(), get(), get(), get()) }
        single<DownloadHandler> { get<IosDownloads>() }
        single<CacheRepository> { get<IosDownloads>() }
    })
}

actual fun loadLoginSyncModule() {
    loadKoinModules(
        module {
            // The iPhone sends sign-ins to the Desktop and drives library sync rounds, as Android does.
            single { LoginSyncStore(get(), get(), get()) }
            single<LoginSyncSenderRepository> { LoginSyncSenderRepositoryImpl(get(), LoginSyncClient()) }
            single { SyncedSettings(get(), get()) }
            single { SyncEngine(get(), get(), SyncApplier(get(), get()), get()) }
            single<LibrarySyncPhoneRepository> {
                LibrarySyncPhoneRepositoryImpl(get(), get(), get(), get(), get(), get(), PairedSyncClient())
            }
            single<LibrarySyncRepository> { get<LibrarySyncPhoneRepository>() }
        },
    )
}
