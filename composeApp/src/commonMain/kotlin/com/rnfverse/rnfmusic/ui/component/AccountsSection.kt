package com.rnfverse.rnfmusic.ui.component

import com.rnfverse.rnfmusic.auth.OtpConfig
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import com.rnfverse.rnfmusic.auth.AccountVaultBridge
import com.rnfverse.rnfmusic.auth.SavedRnfAccount
import com.rnfverse.rnfmusic.ui.icon.Add
import com.rnfverse.rnfmusic.ui.icon.Close
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rnfverse.rnfmusic.auth.AuthBridge
import com.rnfverse.rnfmusic.ui.theme.typo
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.account_not_available
import rnfmusic.composeapp.generated.resources.account_rnf_signed_out
import rnfmusic.composeapp.generated.resources.account_rnf_title
import rnfmusic.composeapp.generated.resources.account_sign_out
import rnfmusic.composeapp.generated.resources.account_working
import rnfmusic.composeapp.generated.resources.account_youtube_connect
import rnfmusic.composeapp.generated.resources.account_youtube_logged_in
import rnfmusic.composeapp.generated.resources.account_youtube_signed_out
import rnfmusic.composeapp.generated.resources.account_youtube_title
import rnfmusic.composeapp.generated.resources.accounts_title
import rnfmusic.composeapp.generated.resources.cancel
import rnfmusic.composeapp.generated.resources.log_out
import rnfmusic.composeapp.generated.resources.log_out_warning
import rnfmusic.composeapp.generated.resources.onb_already
import rnfmusic.composeapp.generated.resources.onb_dont_have
import rnfmusic.composeapp.generated.resources.onb_email
import rnfmusic.composeapp.generated.resources.onb_fill_all
import rnfmusic.composeapp.generated.resources.onb_forgot
import rnfmusic.composeapp.generated.resources.onb_name
import rnfmusic.composeapp.generated.resources.onb_not_available
import rnfmusic.composeapp.generated.resources.onb_password
import rnfmusic.composeapp.generated.resources.onb_reset_sent
import rnfmusic.composeapp.generated.resources.onb_sign_in
import rnfmusic.composeapp.generated.resources.onb_sign_up
import rnfmusic.composeapp.generated.resources.warning

/**
 * Both logins in one place. The RnfMusic account (email and password, through Firebase) and the
 * YouTube account (what unlocks your YouTube Music library and recommendations) are separate
 * logins: Google gives the app no way to turn one into the other, so each has its own row.
 */
@Composable
fun AccountsSection(
    youTubeLoggedIn: Boolean,
    youTubeName: String,
    onConnectYouTube: () -> Unit,
    onLogOutYouTube: () -> Unit,
    modifier: Modifier = Modifier,
    showRnfAccount: Boolean = true,
) {
    val user by AuthBridge.user.collectAsStateWithLifecycle()
    val vault = AccountVaultBridge.controller
    val accountsFlow = remember(vault) { vault?.accounts ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }
    val savedAccounts by accountsFlow.collectAsStateWithLifecycle()
    var showAuthDialog by remember { mutableStateOf(false) }
    var showYouTubeLogOut by remember { mutableStateOf(false) }
    var offerYouTube by remember { mutableStateOf(false) }
    var confirmAddAccount by remember { mutableStateOf(false) }
    var pendingSwitch by remember { mutableStateOf<SavedRnfAccount?>(null) }
    var pendingRemove by remember { mutableStateOf<SavedRnfAccount?>(null) }
    var confirmRnfSignOut by remember { mutableStateOf(false) }
    val providerAvailable = AuthBridge.provider != null

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(Res.string.accounts_title),
            style = typo().titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (showRnfAccount) {
            AccountRow(
                title = stringResource(Res.string.account_rnf_title),
                badge = if (savedAccounts.size > 1) "ACTIVE" else null,
                status =
                    when {
                        user != null -> user?.email?.takeIf { it.isNotBlank() } ?: user?.name.orEmpty()
                        providerAvailable -> stringResource(Res.string.account_rnf_signed_out)
                        else -> stringResource(Res.string.account_not_available)
                    },
                actionText =
                    when {
                        user != null -> stringResource(Res.string.account_sign_out)
                        providerAvailable -> stringResource(Res.string.onb_sign_in)
                        else -> null
                    },
                onAction = {
                    if (user != null) {
                        confirmRnfSignOut = true
                    } else {
                        showAuthDialog = true
                    }
                },
            )
            // Other saved RnfMusic accounts on this device (each keeps completely separate data & settings).
            if (vault != null) {
                val others = savedAccounts.filterNot { it.isCurrent }
                others.forEach { account ->
                    val label = account.name.ifBlank { account.email.ifBlank { "RnfMusic Account" } }
                    val sub = account.email.ifBlank { "Separate library & settings" }
                    val rowShape = RoundedCornerShape(18.dp)
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), rowShape)
                                .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label.firstOrNull()?.uppercase() ?: "R",
                                color = MaterialTheme.colorScheme.primary,
                                style = typo().titleSmall,
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(label, style = typo().bodyLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(sub, style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(onClick = { pendingSwitch = account }) {
                            Text("Switch", color = LocalContentColor.current)
                        }
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { pendingRemove = account },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(RnfIcons.Close, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                OutlinedButton(
                    onClick = { confirmAddAccount = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(RnfIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add another RnfMusic account", color = LocalContentColor.current)
                }
            }
        }
        AccountRow(
            title = stringResource(Res.string.account_youtube_title),
            status =
                if (youTubeLoggedIn) {
                    youTubeName.ifBlank { stringResource(Res.string.account_youtube_logged_in) }
                } else {
                    stringResource(Res.string.account_youtube_signed_out)
                },
            actionText =
                stringResource(
                    if (youTubeLoggedIn) Res.string.account_sign_out else Res.string.account_youtube_connect,
                ),
            actionContainerColor = if (!youTubeLoggedIn) androidx.compose.ui.graphics.Color(0xFFE53935) else null,
            onAction = { if (youTubeLoggedIn) showYouTubeLogOut = true else onConnectYouTube() },
        )
    }

    if (confirmAddAccount && vault != null) {
        AlertDialog(
            onDismissRequest = { confirmAddAccount = false },
            title = { Text("Add another RnfMusic account?") },
            text = {
                Text("This saves your current account and restarts the app into a brand-new separate account with its own library, playlists, RnfMixes, history, profile, and settings. You can switch back anytime.")
            },
            confirmButton = {
                androidx.compose.material3.Button(onClick = {
                    confirmAddAccount = false
                    vault.addNewAccount()
                }) { Text("Create & switch") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAddAccount = false }) { Text(stringResource(Res.string.cancel), color = LocalContentColor.current) }
            },
        )
    }
    pendingSwitch?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingSwitch = null },
            title = { Text("Switch to ${target.name.ifBlank { target.email.ifBlank { "account" } }}?") },
            text = {
                Text("The app will save your current account's data and restart into this account's separate library, mixes, and settings.")
            },
            confirmButton = {
                androidx.compose.material3.Button(onClick = {
                    pendingSwitch = null
                    vault?.switchTo(target.id)
                }) { Text("Switch") }
            },
            dismissButton = {
                TextButton(onClick = { pendingSwitch = null }) { Text(stringResource(Res.string.cancel), color = LocalContentColor.current) }
            },
        )
    }
    pendingRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text("Remove ${target.name.ifBlank { "saved account" }}?") },
            text = {
                Text("This deletes this saved account's local copy from this phone only. Its cloud backup (if signed in) is not deleted.")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingRemove = null
                    vault?.removeAccount(target.id)
                }) { Text("Remove", color = androidx.compose.ui.graphics.Color(0xFFFF6B6B)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text(stringResource(Res.string.cancel), color = LocalContentColor.current) }
            },
        )
    }

    if (confirmRnfSignOut) {
        AlertDialog(
            onDismissRequest = { confirmRnfSignOut = false },
            title = { Text("Sign out") },
            text = { Text("Do you want to sign out?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRnfSignOut = false
                        val v = AccountVaultBridge.controller
                        if (v != null) {
                            v.onActiveSignedOut()
                        } else {
                            AuthBridge.provider?.signOut()
                            AuthBridge.refresh()
                        }
                    },
                ) { Text("Yes", color = androidx.compose.ui.graphics.Color(0xFFFF6B6B)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRnfSignOut = false }) { Text("No", color = LocalContentColor.current) }
            },
        )
    }
    if (showAuthDialog) {
        AccountAuthDialog(
            onDismiss = { showAuthDialog = false },
            onSignedIn = { if (!youTubeLoggedIn) offerYouTube = true },
        )
    }
    if (offerYouTube) {
        AlertDialog(
            onDismissRequest = { offerYouTube = false },
            title = { Text("Connect YouTube Music?") },
            text = { Text("Optional. It brings in your YouTube Music library and recommendations.") },
            confirmButton = {
                androidx.compose.material3.Button(
                    colors =
                        androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = androidx.compose.ui.graphics.Color(0xFFE53935),
                            contentColor = androidx.compose.ui.graphics.Color.White,
                        ),
                    onClick = {
                        offerYouTube = false
                        onConnectYouTube()
                    },
                ) { Text("Connect") }
            },
            dismissButton = {
                TextButton(onClick = { offerYouTube = false }) { Text("Not now", color = LocalContentColor.current) }
            },
        )
    }
    if (showYouTubeLogOut) {
        AlertDialog(
            onDismissRequest = { showYouTubeLogOut = false },
            title = { Text(stringResource(Res.string.warning)) },
            text = { Text(stringResource(Res.string.log_out_warning)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showYouTubeLogOut = false
                        onLogOutYouTube()
                    },
                ) { Text(stringResource(Res.string.log_out), color = LocalContentColor.current) }
            },
            dismissButton = {
                TextButton(onClick = { showYouTubeLogOut = false }) {
                    Text(stringResource(Res.string.cancel), color = LocalContentColor.current)
                }
            },
        )
    }
}

@Composable
private fun AccountRow(
    title: String,
    status: String,
    actionText: String?,
    badge: String? = null,
    actionContainerColor: androidx.compose.ui.graphics.Color? = null,
    onAction: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape)
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = title, style = typo().bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                if (badge != null) {
                    Text(
                        text = badge,
                        style = typo().labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = status,
                style = typo().bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (actionText != null) {
            if (actionContainerColor != null) {
                androidx.compose.material3.Button(
                    onClick = onAction,
                    colors =
                        androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = actionContainerColor,
                            contentColor = androidx.compose.ui.graphics.Color.White,
                        ),
                ) {
                    Text(actionText)
                }
            } else {
                OutlinedButton(onClick = onAction) {
                    Text(actionText, color = LocalContentColor.current)
                }
            }
        }
    }
}

/** Sign in, or create an account, without going back through the first-launch screens. */
@Composable
private fun AccountAuthDialog(
    onDismiss: () -> Unit,
    onSignedIn: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var signUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val fillAll = stringResource(Res.string.onb_fill_all)
    val notAvailable = stringResource(Res.string.onb_not_available)
    val resetSent = stringResource(Res.string.onb_reset_sent)

    fun submit() {
        if (email.isBlank() || password.isBlank() || (signUp && name.isBlank())) {
            error = fillAll
            return
        }
        val provider = AuthBridge.provider
        if (provider == null) {
            error = notAvailable
            return
        }
        busy = true
        error = null
        scope.launch {
            val problem =
                if (signUp) {
                    provider.signUp(name.trim(), email.trim(), password)
                } else {
                    provider.signIn(email.trim(), password)
                }
            busy = false
            if (problem == null) {
                AuthBridge.refresh()
                onSignedIn()
                onDismiss()
            } else {
                error = problem
            }
        }
    }

    var showOtp by remember { mutableStateOf(false) }
    if (showOtp) {
        OtpDialog(
            startEmail = email,
            onDismiss = { showOtp = false },
            onSignedIn = {
                onSignedIn()
                onDismiss()
            },
        )
        return
    }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(if (signUp) Res.string.onb_sign_up else Res.string.onb_sign_in)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (AuthBridge.provider?.supportsGoogle == true) {
                    OutlinedButton(
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val provider = AuthBridge.provider
                            if (provider == null) {
                                error = notAvailable
                            } else {
                                busy = true
                                error = null
                                scope.launch {
                                    val problem = provider.signInWithGoogle()
                                    busy = false
                                    if (problem == null) {
                                        AuthBridge.refresh()
                                        onSignedIn()
                                        onDismiss()
                                    } else {
                                        error = problem
                                    }
                                }
                            }
                        },
                    ) { Text("Continue with Google", color = LocalContentColor.current) }
                }
                if (signUp) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(Res.string.onb_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(Res.string.onb_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(Res.string.onb_password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!signUp) {
                    Text(
                        text = stringResource(Res.string.onb_forgot),
                        style = typo().bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier =
                            Modifier
                                .align(Alignment.End)
                                .clickable(enabled = !busy) {
                                    val provider = AuthBridge.provider
                                    if (email.isBlank() && OtpConfig.URL.isEmpty()) {
                                        error = fillAll
                                    } else if (provider == null) {
                                        error = notAvailable
                                    } else if (OtpConfig.URL.isNotEmpty()) {
                                        showOtp = true
                                    } else {
                                        scope.launch { error = provider.resetPassword(email.trim()) ?: resetSent }
                                    }
                                }.padding(vertical = 4.dp),
                    )
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = typo().bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(if (signUp) Res.string.onb_already else Res.string.onb_dont_have),
                        style = typo().bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(if (signUp) Res.string.onb_sign_in else Res.string.onb_sign_up),
                        style = typo().bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier =
                            Modifier
                                .clickable(enabled = !busy) {
                                    signUp = !signUp
                                    error = null
                                }.padding(vertical = 4.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = { submit() }) {
                Text(
                    stringResource(
                        if (busy) {
                            Res.string.account_working
                        } else if (signUp) {
                            Res.string.onb_sign_up
                        } else {
                            Res.string.onb_sign_in
                        },
                    ),
                    color = LocalContentColor.current,
                )
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text(stringResource(Res.string.cancel), color = LocalContentColor.current)
            }
        },
    )
}
