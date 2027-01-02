package com.rnfverse.data.loginsync

import com.rnfverse.data.db.datasource.LocalDataSource
import com.rnfverse.data.io.fileDir
import com.rnfverse.domain.data.entities.GoogleAccountEntity
import com.rnfverse.domain.data.model.loginsync.LoginSyncService
import com.rnfverse.domain.manager.DataStoreManager
import com.rnfverse.domain.manager.DataStoreManager.Values.TRUE
import com.rnfverse.domain.repository.CommonRepository
import com.rnfverse.logger.Logger
import kotlinx.coroutines.flow.first

/** Reads this device's sign-ins, and writes a received bundle in the same shape the login screens do. */
internal class LoginSyncStore(
    private val dataStore: DataStoreManager,
    private val localDataSource: LocalDataSource,
    private val commonRepository: CommonRepository,
) {
    suspend fun signedIn(): List<LoginSyncService> =
        buildList {
            if (dataStore.loggedIn.first() == TRUE && dataStore.cookie.first().isNotEmpty()) add(LoginSyncService.YOUTUBE)
            if (dataStore.spdc.first().isNotEmpty()) add(LoginSyncService.SPOTIFY)
            if (dataStore.lastfmSessionKey.first().isNotEmpty()) add(LoginSyncService.LASTFM)
        }

    suspend fun bundle(services: Set<LoginSyncService>): LoginBundle {
        val baseBundle =
            LoginBundle(
                youtube =
                    if (LoginSyncService.YOUTUBE in services) {
                        YouTubeLogin(
                            accounts = localDataSource.getGoogleAccounts().map { it.toWire() },
                            cookie = dataStore.cookie.first(),
                            pageId = dataStore.pageId.first().ifEmpty { null },
                            authUser = dataStore.authUser.first(),
                            dataSyncId = dataStore.dataSyncId.first(),
                        )
                    } else {
                        null
                    },
                spotifySpDc = if (LoginSyncService.SPOTIFY in services) dataStore.spdc.first() else null,
                lastfm =
                    if (LoginSyncService.LASTFM in services) {
                        LastfmLogin(dataStore.lastfmSessionKey.first(), dataStore.lastfmUsername.first())
                    } else {
                        null
                    },
                settings = runCatching { dataStore.exportAllPreferences() }.getOrNull(),
                rnfAccount = runCatching { QrLoginRelayConfig.exportRnfAccount?.invoke() }.getOrNull(),
            )
        // Include full library snapshot when it fits safely inside Firestore's 800 KB /qr_relay cap
        // (after AES-GCM + base64 expansion). Larger libraries pull automatically from Firestore cloud.
        val baseSize = runCatching { loginSyncJson.encodeToString(LoginBundle.serializer(), baseBundle).length }.getOrDefault(0)
        val library = runCatching { QrLoginRelayConfig.exportLibraryJson?.invoke() }.getOrNull()
        val fits = !library.isNullOrBlank() && (baseSize + library.length) <= 480_000
        return if (fits) baseBundle.copy(libraryJson = library) else baseBundle
    }

    /** Writes [bundle] over this device's sign-ins, settings, RnfMusic account, and library. */
    suspend fun restore(bundle: LoginBundle): List<LoginSyncService> =
        buildList {
            // Apply full settings FIRST so accounts/cookies/profile written right after take precedence.
            bundle.settings?.takeIf { it.isNotEmpty() }?.let { prefs ->
                runCatching { dataStore.importAllPreferences(prefs) }
            }
            bundle.rnfAccount?.let { acct ->
                runCatching { QrLoginRelayConfig.importRnfAccount?.invoke(acct) }
            }
            bundle.youtube?.let {
                restoreYouTube(it)
                add(LoginSyncService.YOUTUBE)
            }
            bundle.spotifySpDc?.takeIf { it.isNotEmpty() }?.let { spDc ->
                dataStore.setSpdc(spDc)
                // A personal token minted for the previous sp_dc would otherwise stay in use until it
                // expires — the same reset the Spotify logout does.
                dataStore.setSpotifyPersonalToken("")
                dataStore.setSpotifyPersonalTokenExpires(0)
                add(LoginSyncService.SPOTIFY)
            }
            bundle.lastfm?.takeIf { it.sessionKey.isNotEmpty() }?.let {
                dataStore.setLastfmSession(sessionKey = it.sessionKey, username = it.username)
                add(LoginSyncService.LASTFM)
            }
            bundle.libraryJson?.takeIf { it.isNotBlank() }?.let { lib ->
                runCatching { QrLoginRelayConfig.importLibraryJson?.invoke(lib) }
            }
        }

    /**
     * Mirrors SettingsViewModel.setUsedAccount. Order matters: the account rows go in BEFORE the
     * cookie, because CommonRepositoryImpl rewrites the yt-dlp cookie file from the used account the
     * moment the cookie changes — written the other way round it would write the old account's file.
     */
    private suspend fun restoreYouTube(login: YouTubeLogin) {
        localDataSource.getGoogleAccounts().forEach { localDataSource.updateGoogleAccountUsed(it.email, false) }
        login.accounts.forEach { localDataSource.insertGoogleAccount(it.toEntity()) }
        val used = login.accounts.firstOrNull { it.isUsed }
        dataStore.putString("AccountName", used?.name.orEmpty())
        dataStore.putString("AccountThumbUrl", used?.thumbnailUrl.orEmpty())
        used?.netscapeCookie?.let { commonRepository.writeTextToFile(it, "${fileDir()}/ytdlp-cookie.txt") }
        if (login.dataSyncId.isNotEmpty()) dataStore.setDataSyncId(login.dataSyncId)
        dataStore.setCookie(login.cookie, login.pageId, login.authUser)
        dataStore.setLoggedIn(true)
        Logger.i("Auth", "YouTube: signed in through Login Sync, ${login.accounts.size} account(s)")
    }
}

private fun GoogleAccountEntity.toWire() = GoogleAccountWire(email, name, thumbnailUrl, pageId, authUser, cache, isUsed, netscapeCookie)

private fun GoogleAccountWire.toEntity() =
    GoogleAccountEntity(
        email = email,
        name = name,
        thumbnailUrl = thumbnailUrl,
        pageId = pageId,
        authUser = authUser,
        cache = cache,
        isUsed = isUsed,
        netscapeCookie = netscapeCookie,
    )
