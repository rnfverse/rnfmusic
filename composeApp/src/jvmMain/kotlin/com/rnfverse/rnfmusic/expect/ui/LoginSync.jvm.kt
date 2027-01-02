package com.rnfverse.rnfmusic.expect.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rnfverse.domain.data.model.loginsync.LoginSyncHostState
import com.rnfverse.rnfmusic.ui.component.QrCodeImage
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.LoginSyncHostViewModel
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.cancel
import rnfmusic.composeapp.generated.resources.login_sync_android_title
import rnfmusic.composeapp.generated.resources.login_sync_desktop_instructions
import rnfmusic.composeapp.generated.resources.login_sync_desktop_title
import rnfmusic.composeapp.generated.resources.login_sync_expired
import rnfmusic.composeapp.generated.resources.login_sync_new_code
import rnfmusic.composeapp.generated.resources.login_sync_no_network
import rnfmusic.composeapp.generated.resources.login_sync_phone_connected
import rnfmusic.composeapp.generated.resources.login_sync_pick_address
import rnfmusic.composeapp.generated.resources.login_sync_receive_failed
import rnfmusic.composeapp.generated.resources.login_sync_received
import rnfmusic.composeapp.generated.resources.login_sync_start_failed
import rnfmusic.composeapp.generated.resources.ok
import rnfmusic.composeapp.generated.resources.rnf_logo

private const val QR_REFRESH_SECONDS = 120

@Composable
actual fun LoginSyncDialog(
    onDismiss: () -> Unit,
    initialCode: String?,
    onComplete: (() -> Unit)?,
) {
    val viewModel: LoginSyncHostViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val accent = MaterialTheme.colorScheme.primary
    var secondsLeft by remember { mutableIntStateOf(QR_REFRESH_SECONDS) }

    LaunchedEffect(viewModel) { viewModel.open() }
    DisposableEffect(viewModel) { onDispose { viewModel.close() } }

    // Redirect straight into the app once phone login & full data sync succeed.
    LaunchedEffect(state) {
        if (state is LoginSyncHostState.Done && onComplete != null) {
            delay(850L)
            onComplete()
        }
    }

    // Auto-refresh the QR every 2 minutes so old codes immediately expire and a fresh code is generated.
    val waitingInvite = (state as? LoginSyncHostState.Waiting)?.invite
    LaunchedEffect(waitingInvite) {
        if (waitingInvite == null) return@LaunchedEffect
        secondsLeft = QR_REFRESH_SECONDS
        while (secondsLeft > 0) {
            delay(1_000L)
            secondsLeft -= 1
        }
        viewModel.open()
    }

    val canRestart =
        state is LoginSyncHostState.Expired ||
            state is LoginSyncHostState.NoNetwork ||
            state is LoginSyncHostState.Failed ||
            state is LoginSyncHostState.Rejected

    Dialog(onDismissRequest = onDismiss) {
        val cardShape = RoundedCornerShape(28.dp)
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(Color(0xFF10121C))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(accent.copy(alpha = 0.65f), Color.White.copy(alpha = 0.16f), accent.copy(alpha = 0.35f))),
                        cardShape,
                    ).verticalScroll(rememberScrollState())
                    .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Sign in with phone",
                style = typo().titleLarge,
                fontWeight = FontWeight.Black,
                color = Color.White,
            )
            when (val s = state) {
                LoginSyncHostState.Starting -> {
                    Box(Modifier.size(236.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent)
                    }
                }

                is LoginSyncHostState.Waiting -> {
                    // Styled QR frame with white quiet zone and center RnfMusic badge.
                    val qrFrameShape = RoundedCornerShape(22.dp)
                    Box(
                        modifier =
                            Modifier
                                .clip(qrFrameShape)
                                .background(Color.White)
                                .border(
                                    3.dp,
                                    Brush.linearGradient(listOf(accent, Color(0xFFD946EF), accent)),
                                    qrFrameShape,
                                ).padding(12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        QrCodeImage(s.invite, Modifier.size(224.dp))
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.5.dp, accent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(Res.drawable.rnf_logo),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(accent),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    // Live 2-minute countdown pill.
                    val mm = secondsLeft / 60
                    val ss = (secondsLeft % 60).toString().padStart(2, '0')
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(100.dp))
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "Code refreshes in $mm:$ss",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = "Scan this QR with your phone's RnfMusic scanner.\nWorks over any internet connection — no same Wi-Fi needed.",
                        style = typo().bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                    )
                }

                LoginSyncHostState.Connected -> {
                    Box(Modifier.size(180.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent)
                    }
                    Text(text = stringResource(Res.string.login_sync_phone_connected), color = Color.White, textAlign = TextAlign.Center)
                }

                is LoginSyncHostState.Done -> {
                    Text(
                        text = stringResource(Res.string.login_sync_received, s.services.joinToString { it.label }),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                }

                LoginSyncHostState.Expired -> {
                    Text(
                        text = stringResource(Res.string.login_sync_expired),
                        color = Color(0xFFFF8A80),
                        textAlign = TextAlign.Center,
                    )
                }

                LoginSyncHostState.NoNetwork -> {
                    Text(
                        text = stringResource(Res.string.login_sync_no_network),
                        color = Color(0xFFFF8A80),
                        textAlign = TextAlign.Center,
                    )
                }

                is LoginSyncHostState.Failed -> {
                    Text(
                        text = stringResource(Res.string.login_sync_start_failed, s.message),
                        color = Color(0xFFFF8A80),
                        textAlign = TextAlign.Center,
                    )
                }

                is LoginSyncHostState.Rejected -> {
                    Text(
                        text = stringResource(Res.string.login_sync_receive_failed, s.reason),
                        color = Color(0xFFFF8A80),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canRestart || state is LoginSyncHostState.Waiting) {
                    TextButton(onClick = { viewModel.open() }) {
                        Text(
                            text = stringResource(Res.string.login_sync_new_code),
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Button(
                    onClick = {
                        if (state is LoginSyncHostState.Done && onComplete != null) {
                            onComplete()
                        } else {
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = MaterialTheme.colorScheme.onPrimary),
                ) {
                    Text(
                        text = stringResource(if (state is LoginSyncHostState.Done) Res.string.ok else Res.string.cancel),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
