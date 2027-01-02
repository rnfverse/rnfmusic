package com.rnfverse.data.loginsync

import com.rnfverse.domain.data.model.loginsync.DesktopInfo
import com.rnfverse.domain.data.model.loginsync.LoginSyncException
import com.rnfverse.domain.data.model.loginsync.LoginSyncService
import com.rnfverse.domain.repository.LoginSyncSenderRepository
import kotlinx.coroutines.CancellationException
import org.rnfmusic.loginsync.LoginSyncClient

private const val RELAY_TTL_MS = 180_000L

/**
 * Android: reads our cross-network `rnfmusic-login:<sessionId>:<key>` QR code, encrypts the
 * chosen sign-ins + full DataStore settings with AES-256-GCM, and uploads them via Firestore
 * relay. Works over ANY internet connection — no same-Wi-Fi requirement.
 */
internal class LoginSyncSenderRepositoryImpl(
    private val store: LoginSyncStore,
    @Suppress("unused") private val unusedClient: LoginSyncClient,
) : LoginSyncSenderRepository {
    private var activeInvite: QrLoginInvite? = null

    override suspend fun signedInServices(): List<LoginSyncService> = store.signedIn()

    override fun isInvite(qrText: String): Boolean = QrLoginInvite.parse(qrText) != null

    override suspend fun connect(qrText: String): DesktopInfo {
        val invite = QrLoginInvite.parse(qrText) ?: throw LoginSyncException(LoginSyncException.Reason.FAILED, "Invalid RnfMusic login QR code.")
        activeInvite = invite
        return DesktopInfo("RnfMusic Desktop", "Any network")
    }

    override suspend fun send(services: Set<LoginSyncService>): List<LoginSyncService> {
        val invite = activeInvite ?: throw LoginSyncException(LoginSyncException.Reason.FAILED, "Scan the QR code again.")
        val uploader = QrLoginRelayConfig.upload ?: throw LoginSyncException(LoginSyncException.Reason.FAILED, "Cloud relay is not ready yet.")
        return try {
            val payloadJson = loginSyncJson.encodeToString(LoginBundle.serializer(), store.bundle(services))
            val cipher = encryptQrRelayPayload(payloadJson, invite.keyB64)
            uploader(invite.sessionId, cipher, System.currentTimeMillis() + RELAY_TTL_MS)
            services.toList()
        } catch (e: CancellationException) {
            throw e
        } catch (e: LoginSyncException) {
            throw e
        } catch (e: Exception) {
            throw LoginSyncException(LoginSyncException.Reason.FAILED, e.message ?: "Could not upload login data.")
        }
    }

    override fun disconnect() {
        activeInvite = null
    }
}
