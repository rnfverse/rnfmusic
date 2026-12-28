package com.rnfverse.data.di

import com.rnfverse.common.AppIdentity
import com.rnfverse.common.Config.SERVICE_SCOPE
import com.rnfverse.data.io.fileDir
import com.rnfverse.data.repository.AccountRepositoryImpl
import com.rnfverse.data.repository.AlbumRepositoryImpl
import com.rnfverse.data.repository.AnalyticsRepositoryImpl
import com.rnfverse.data.repository.ArtistRepositoryImpl
import com.rnfverse.data.repository.AutoEqRepositoryImpl
import com.rnfverse.data.repository.BlockedContentRepositoryImpl
import com.rnfverse.data.lyrics.LyricsRomanizerRepositoryImpl
import com.rnfverse.data.repository.CommonRepositoryImpl
import com.rnfverse.data.repository.DiscordRepositoryImpl
import com.rnfverse.data.repository.EqualizerRepositoryImpl
import com.rnfverse.data.repository.HomeRepositoryImpl
import com.rnfverse.data.repository.ImportRepositoryImpl
import com.rnfverse.data.repository.LocalPlaylistRepositoryImpl
import com.rnfverse.data.repository.LyricsCanvasRepositoryImpl
import com.rnfverse.data.repository.PlaybackPositionRepositoryImpl
import com.rnfverse.data.repository.PlaylistRepositoryImpl
import com.rnfverse.data.repository.PodcastRepositoryImpl
import com.rnfverse.data.repository.RecognitionHistoryRepositoryImpl
import com.rnfverse.data.repository.SearchRepositoryImpl
import com.rnfverse.data.repository.SongRepositoryImpl
import com.rnfverse.data.repository.StreamRepositoryImpl
import com.rnfverse.data.repository.TasteRepositoryImpl
import com.rnfverse.data.repository.UpdateRepositoryImpl
import com.rnfverse.data.repository.UsageStatisticsRepositoryImpl
import com.rnfverse.data.dataStore.createLocalDataStore
import com.rnfverse.domain.repository.AccountRepository
import com.rnfverse.domain.repository.AlbumRepository
import com.rnfverse.domain.repository.AnalyticsRepository
import com.rnfverse.domain.repository.ArtistRepository
import com.rnfverse.domain.repository.AutoEqRepository
import com.rnfverse.domain.repository.BlockedContentRepository
import com.rnfverse.domain.repository.LyricsRomanizerRepository
import com.rnfverse.domain.repository.CommonRepository
import com.rnfverse.domain.repository.DiscordRepository
import com.rnfverse.domain.repository.EqualizerRepository
import com.rnfverse.domain.repository.HomeRepository
import com.rnfverse.domain.repository.ImportRepository
import com.rnfverse.domain.repository.LocalPlaylistRepository
import com.rnfverse.domain.repository.LyricsCanvasRepository
import com.rnfverse.domain.repository.PlaybackPositionRepository
import com.rnfverse.domain.repository.PlaylistRepository
import com.rnfverse.domain.repository.PodcastRepository
import com.rnfverse.domain.repository.RecognitionHistoryRepository
import com.rnfverse.domain.repository.SearchRepository
import com.rnfverse.domain.repository.SongRepository
import com.rnfverse.domain.repository.StreamRepository
import com.rnfverse.domain.repository.TasteRepository
import com.rnfverse.domain.repository.UpdateRepository
import com.rnfverse.domain.repository.UsageStatisticsRepository
import org.koin.core.qualifier.named
import org.koin.dsl.module

val repositoryModule =
    module {
        single<AccountRepository>(createdAtStart = true) {
            AccountRepositoryImpl(get(), get())
        }

        single<AlbumRepository>(createdAtStart = true) {
            AlbumRepositoryImpl(get(), get())
        }

        single<ArtistRepository>(createdAtStart = true) {
            ArtistRepositoryImpl(get(), get(), get())
        }

        single<CommonRepository>(createdAtStart = true) {
            CommonRepositoryImpl(get(named(SERVICE_SCOPE)), get(), get(), get(), get(), get()).apply {
                this.init("${fileDir()}/ytdlp-cookie.txt", get(), get<AppIdentity>().isDevBuild)
            }
        }

        // At start: a Full build drops the token kizzy's login left behind as soon as it launches.
        single<DiscordRepository>(createdAtStart = true) {
            DiscordRepositoryImpl(get())
        }

        // Lazy for the same reason its client is: the picker is the only thing that wants it.
        single<AutoEqRepository> {
            AutoEqRepositoryImpl(get(), get())
        }

        // Lazy: constructing it costs a few File.length() calls (plus, while the pack is missing,
        // one background read of the stored selection), but the kuromoji dictionary behind it is
        // loaded on first Japanese line, or right after a download installs it, and never at
        // startup — so this must NOT be createdAtStart, or every launch pays for a feature most
        // listeners leave off. The path is where Android keeps the downloaded ipadic pack (the
        // APK no longer bundles it); Desktop and iOS ignore it.
        single<LyricsRomanizerRepository> {
            LyricsRomanizerRepositoryImpl("${fileDir()}/kuromoji-ipadic", get())
        }

        single<HomeRepository>(createdAtStart = true) {
            HomeRepositoryImpl(get(), get(), get())
        }

        single<ImportRepository>(createdAtStart = true) {
            ImportRepositoryImpl(get(), get())
        }

        single<LocalPlaylistRepository>(createdAtStart = true) {
            LocalPlaylistRepositoryImpl(get(), get())
        }

        single<LyricsCanvasRepository>(createdAtStart = true) {
            LyricsCanvasRepositoryImpl(get(), get(), get(), get(), get())
        }

        single<PlaylistRepository>(createdAtStart = true) {
            PlaylistRepositoryImpl(get(), get(), get(), get(), get())
        }

        single<PodcastRepository>(createdAtStart = true) {
            PodcastRepositoryImpl(get(), get())
        }

        single<SearchRepository>(createdAtStart = true) {
            SearchRepositoryImpl(get(), get())
        }

        single<SongRepository>(createdAtStart = true) {
            SongRepositoryImpl(get(), get(), get(), get(), get(), get(), get())
        }

        single<StreamRepository>(createdAtStart = true) {
            StreamRepositoryImpl(get(), get())
        }

        single<UpdateRepository>(createdAtStart = true) {
            UpdateRepositoryImpl(get())
        }

        single<AnalyticsRepository>(createdAtStart = true) {
            AnalyticsRepositoryImpl(get(), get())
        }

        // Lazy: only the taste card in Library asks for it.
        single<TasteRepository> {
            TasteRepositoryImpl(get(), get())
        }

        single<UsageStatisticsRepository> {
            UsageStatisticsRepositoryImpl(createLocalDataStore("usage_statistics"))
        }

        single<BlockedContentRepository> {
            BlockedContentRepositoryImpl(get())
        }

        single<PlaybackPositionRepository> {
            PlaybackPositionRepositoryImpl(get())
        }

        single<EqualizerRepository> {
            EqualizerRepositoryImpl(get(), get(), get())
        }

        single<RecognitionHistoryRepository> {
            RecognitionHistoryRepositoryImpl(get())
        }
    }