package com.rnfverse.data.mediaservice

import com.rnfverse.domain.repository.AnalyticsRepository
import com.rnfverse.domain.repository.DiscordRepository
import com.rnfverse.domain.repository.EqualizerRepository
import com.rnfverse.domain.repository.PlaybackPositionRepository

actual fun createMediaServiceHandler(
    dataStoreManager: com.rnfverse.domain.manager.DataStoreManager,
    songRepository: com.rnfverse.domain.repository.SongRepository,
    streamRepository: com.rnfverse.domain.repository.StreamRepository,
    localPlaylistRepository: com.rnfverse.domain.repository.LocalPlaylistRepository,
    analyticsRepository: AnalyticsRepository,
    discordRepository: DiscordRepository,
    playbackPositionRepository: PlaybackPositionRepository,
    equalizerRepository: EqualizerRepository,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
): com.rnfverse.domain.mediaservice.handler.MediaPlayerHandler =
    MediaServiceHandlerImpl(
        dataStoreManager,
        songRepository,
        streamRepository,
        localPlaylistRepository,
        analyticsRepository,
        discordRepository,
        playbackPositionRepository,
        equalizerRepository,
        coroutineScope,
    )