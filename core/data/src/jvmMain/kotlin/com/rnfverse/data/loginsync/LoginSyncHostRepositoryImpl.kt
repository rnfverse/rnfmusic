package com.rnfverse.data.loginsync

import com.rnfverse.domain.data.model.loginsync.LoginSyncHostState
import com.rnfverse.domain.data.model.loginsync.NetAddress
import com.rnfverse.domain.repository.LoginSyncHostRepository
import com.rnfverse.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "QrLoginHost"
private const val POLL_INTERVAL_MS = 2_000L

/**
 * Desktop: generates our cross-network `rnfmusic-login:<sessionId>:<key>` QR code and polls
 * the encrypted Firestore relay every 2 seconds. Works over ANY internet connection — no local
 * HTTP server, no LAN IP selection, and no same-Wi-Fi requirement.
 */
internal class LoginSyncHostRepositoryImpl(
    private val store: LoginSyncStore,
) : LoginSyncHostRepository {
    private val _state = MutableStateFlow<LoginSyncHostState>(LoginSyncHostState.Starting)
    override val state: StateFlow<LoginSyncHostState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollJob: Job? = null

    @Volatile
    private var generation = 0

    override suspend fun start() {
        pollJob?.cancel()
        val myGen = ++generation
        _state.value = LoginSyncHostState.Starting

        val poller = QrLoginRelayConfig.poll
        if (poller == null) {
            _state.value = LoginSyncHostState.Failed("Cloud sign-in is not configured in this build.")
            return
        }

        val invite = generateQrLoginInvite()
        val cloudAddr = NetAddress("Cloud", "Any network")
        _state.value = LoginSyncHostState.Waiting(invite.toUri(), listOf(cloudAddr), cloudAddr)

        pollJob =
            scope.launch {
                while (isActive && generation == myGen) {
                    try {
                        val cipher = poller(invite.sessionId)
                        if (!cipher.isNullOrBlank() && generation == myGen) {
                            _state.value = LoginSyncHostState.Connected
                            val json = decryptQrRelayPayload(cipher, invite.keyB64)
                            val bundle = loginSyncJson.decodeFromString(LoginBundle.serializer(), json)
                            val restored = store.restore(bundle)
                            _state.value = LoginSyncHostState.Done(restored)
                            return@launch
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Logger.w(TAG, "poll warning: ${e.message}")
                    }
                    delay(POLL_INTERVAL_MS)
                }
            }
    }

    override fun select(address: NetAddress) {
        // Cross-network relay has no LAN interface to pick.
    }

    override suspend fun expire() {
        pollJob?.cancel()
        pollJob = null
        generation++
        _state.value = LoginSyncHostState.Expired
    }

    override fun stop() {
        pollJob?.cancel()
        pollJob = null
        generation++
    }
}
