# Hunks where upstream 2.5.0 replaced your lines

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/ui/screen/player/NowPlayingScreen.kt
```
--- yours (replaced)
            likeStatus = likeStatus,
--- upstream (used)
            likeStatus = likeStatus == YouTubeLikeStatus.LIKE,
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/viewModel/SharedViewModel.kt
```
--- yours (replaced)
    private var _likeStatus = MutableStateFlow<Boolean>(false)
    val likeStatus: StateFlow<Boolean> = _likeStatus
--- upstream (used)
    private var _likeStatus = MutableStateFlow(YouTubeLikeStatus.INDIFFERENT)
    val likeStatus: StateFlow<YouTubeLikeStatus> = _likeStatus
    private var likeStatusJob: Job? = null

    // The track whose dislike request is still waiting for YouTube. An id rather than a flag, so the
    // pending state belongs to that track only and the next one starts out dislikeable.
    private val _dislikingVideoId = MutableStateFlow<String?>(null)
    val isDislikePending: StateFlow<Boolean> =
        combine(_dislikingVideoId, mediaPlayerHandler.nowPlaying) { pending, now ->
            pending != null && pending == now?.mediaId
        }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/viewModel/SharedViewModel.kt
```
--- yours (replaced)
                    mediaPlayerHandler.queueData.collectLatest {
                        _nowPlayingScreenData.update {
                            it.copy(playlistName = it.playlistName)
--- upstream (used)
                    mediaPlayerHandler.queueData.collectLatest { queue ->
                        _nowPlayingScreenData.update {
                            it.copy(
                                playlistName = queue?.data?.playlistName ?: "",
                                isRadioQueue = queue?.data?.playlistId?.isEndlessQueueId() == true,
                            )
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/viewModel/SharedViewModel.kt
```
--- yours (replaced)
        viewModelScope.launch {
            if (videoId != null) {
                _likeStatus.value = false
                songRepository.getLikeStatus(videoId).collectLatest { status ->
                    _likeStatus.value = status
--- upstream (used)
        // Only the latest track may write: a slower reply for the previous track would otherwise
        // land on this one.
        likeStatusJob?.cancel()
        likeStatusJob =
            viewModelScope.launch {
                if (videoId != null) {
                    _likeStatus.value = YouTubeLikeStatus.INDIFFERENT
                    songRepository.getLikeStatus(videoId).collectLatest { status ->
                        _likeStatus.value = status
                    }
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/viewModel/SharedViewModel.kt
```
--- yours (replaced)
    suspend fun shownPromos(): Set<String> =
        shownPromoIds(
            stored = dataStoreManager.getString(Promo.shownKey(appIdentity.isDevBuild)).first(),
            appVersion = VersionManager.getVersionName(),
        )
--- upstream (used)
    suspend fun shownPromos(): Set<String> = shownPromosFlow().first()

    /** The same ids as they change: the lyrics line stays on screen, and on two pages at once. */
    fun shownPromosFlow(): Flow<Set<String>> =
        dataStoreManager
            .getString(Promo.shownKey(appIdentity.isDevBuild))
            .distinctUntilChanged()
            .map { shownPromoIds(stored = it, appVersion = VersionManager.getVersionName()) }
```

## composeApp/src/commonMain/kotlin/com/rnfverse/rnfmusic/viewModel/SharedViewModel.kt
```
--- yours (replaced)
                val like = likeStatus.value
--- upstream (used)
                val like = likeStatus.value == YouTubeLikeStatus.LIKE
```

## core/data/src/commonMain/kotlin/com/rnfverse/data/repository/SongRepositoryImpl.kt
```
--- yours (replaced)
    override suspend fun getLikeStatus(videoId: String): Flow<Boolean> =
--- upstream (used)
    override suspend fun getLikeStatus(videoId: String): Flow<YouTubeLikeStatus> =
```

## core/data/src/commonMain/kotlin/com/rnfverse/data/repository/SongRepositoryImpl.kt
```
--- yours (replaced)
                        if (it == LikeStatus.LIKE) emit(true) else emit(false)
                    }.onFailure {
                        it.printStackTrace()
                        emit(false)
--- upstream (used)
                        emit(
                            when (it) {
                                LikeStatus.LIKE -> YouTubeLikeStatus.LIKE
                                LikeStatus.DISLIKE -> YouTubeLikeStatus.DISLIKE
                                LikeStatus.INDIFFERENT -> YouTubeLikeStatus.INDIFFERENT
                            },
                        )
                    }.onFailure {
                        it.printStackTrace()
                        emit(YouTubeLikeStatus.INDIFFERENT)
```

## core/domain/src/commonMain/kotlin/com/rnfverse/domain/repository/SongRepository.kt
```
--- yours (replaced)
    suspend fun getLikeStatus(videoId: String): Flow<Boolean>
--- upstream (used)
    suspend fun getLikeStatus(videoId: String): Flow<YouTubeLikeStatus>
```

