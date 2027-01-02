package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.IntOffset
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rnfverse.rnfmusic.auth.AccountVaultBridge
import com.rnfverse.rnfmusic.auth.AuthBridge
import com.rnfverse.rnfmusic.auth.SavedRnfAccount
import com.rnfverse.rnfmusic.expect.ui.DialogBlurBehind
import com.rnfverse.rnfmusic.ui.icon.Add
import com.rnfverse.rnfmusic.ui.icon.Check
import com.rnfverse.rnfmusic.ui.icon.Close
import com.rnfverse.rnfmusic.ui.icon.Person
import com.rnfverse.rnfmusic.ui.icon.Settings
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.theme.LocalLiquidGlassEnabled
import com.rnfverse.rnfmusic.ui.theme.typo
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
private fun rememberMergedAccounts(
    activeDisplayName: String,
    activePhoto: String,
): List<SavedRnfAccount> {
    val vault = AccountVaultBridge.controller
    val accountsFlow = remember(vault) { vault?.accounts ?: MutableStateFlow(emptyList()) }
    val savedAccounts by accountsFlow.collectAsStateWithLifecycle()
    val signedInUser by AuthBridge.user.collectAsStateWithLifecycle()

    return remember(savedAccounts, activeDisplayName, activePhoto, signedInUser) {
        if (savedAccounts.isNotEmpty()) {
            savedAccounts.map { acct ->
                if (acct.isCurrent) {
                    val userEmail = signedInUser?.email?.trim().orEmpty()
                    val belongsToOther =
                        userEmail.isNotBlank() &&
                            savedAccounts.any { !it.isCurrent && it.email.equals(userEmail, ignoreCase = true) }
                    val safeUser = if (acct.isGuest || belongsToOther) null else signedInUser
                    acct.copy(
                        name = activeDisplayName.ifBlank { acct.name.ifBlank { safeUser?.name.orEmpty().ifBlank { if (acct.isGuest) "Guest" else "Account" } } },
                        photoPath = activePhoto.ifBlank { safeUser?.photoUrl.orEmpty().ifBlank { acct.photoPath } },
                        email = if (acct.isGuest) "" else safeUser?.email?.takeIf { it.isNotBlank() } ?: acct.email,
                        isSignedIn = !acct.isGuest && (acct.isSignedIn || acct.email.isNotBlank() || safeUser != null),
                    )
                } else {
                    acct
                }
            }
        } else {
            listOf(
                SavedRnfAccount(
                    id = "default",
                    name = activeDisplayName.ifBlank { signedInUser?.name.orEmpty().ifBlank { "Guest" } },
                    email = signedInUser?.email.orEmpty(),
                    isCurrent = true,
                    photoPath = activePhoto.ifBlank { signedInUser?.photoUrl.orEmpty() },
                ),
            )
        }
    }
}

/**
 * Compact anchored DropdownMenu for the Home screen profile button (NOT full screen).
 * Matches the same anchored feel as the Notifications/Help dropdown menu.
 */
@Composable
fun SwitchAccountsDropdown(
    expanded: Boolean,
    activeDisplayName: String,
    activePhoto: String,
    anchorOffset: IntOffset? = null,
    onDismiss: () -> Unit,
    onManageAccounts: () -> Unit,
) {
    if (!expanded) return
    val vault = AccountVaultBridge.controller
    val accounts = rememberMergedAccounts(activeDisplayName, activePhoto)
    val glassOn = LocalLiquidGlassEnabled.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        DialogBlurBehind(blurRadiusPx = 110, dimAmount = 0.42f)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (glassOn) 0.24f else 0.55f))
                .clickable(onClick = onDismiss),
        ) {
            val menuShape = RoundedCornerShape(24.dp)
            val popScale = remember { Animatable(0.84f) }
            val popAlpha = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                launch { popScale.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = 460f)) }
                launch { popAlpha.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 520f)) }
            }
            Column(
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .then(
                            if (anchorOffset != null) {
                                Modifier.offset {
                                    IntOffset(
                                        x = anchorOffset.x.coerceAtLeast(12),
                                        y = (anchorOffset.y + 8).coerceAtLeast(12),
                                    )
                                }
                            } else {
                                Modifier.padding(top = 90.dp, start = 16.dp, end = 16.dp)
                            },
                        )
                        .widthIn(min = 232.dp, max = 272.dp)
                        .graphicsLayer {
                            scaleX = popScale.value
                            scaleY = popScale.value
                            alpha = popAlpha.value
                            transformOrigin = TransformOrigin(0.15f, 0f)
                        }
                        .clip(menuShape)
                        .background(
                            if (glassOn) Color(0xFF141520).copy(alpha = 0.58f) else Color(0xFF181922).copy(alpha = 0.96f),
                        ).then(
                            if (glassOn) {
                                Modifier.background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.24f),
                                            Color.White.copy(alpha = 0.04f),
                                            Color.White.copy(alpha = 0.14f),
                                        ),
                                    ),
                                )
                            } else {
                                Modifier
                            },
                        ).border(
                            if (glassOn) 1.4.dp else 1.dp,
                            Brush.linearGradient(
                                if (glassOn) {
                                    listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.38f))
                                } else {
                                    listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.08f))
                                },
                            ),
                            menuShape,
                        ).clickable(enabled = false) {}
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
            ) {
                Text(
                    text = "Switch accounts",
                    color = Color.White.copy(alpha = 0.80f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
                accounts.forEach { account ->
                    val label = account.name.ifBlank { account.email.ifBlank { "RnfMusic Account" } }
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    if (!account.isCurrent && vault != null) {
                                        vault.switchTo(account.id)
                                    }
                                }.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AccountCircleAvatar(name = label, photoPath = account.photoPath, size = 34)
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = label,
                                color = Color.White,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (account.email.isNotBlank()) {
                                Text(
                                    text = account.email,
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (account.isCurrent) {
                            Icon(RnfIcons.Check, contentDescription = "Active", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.16f)),
                )
                if (vault != null) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    vault.addNewAccount()
                                }.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(RnfIcons.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Text("Add account", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    vault.switchToGuest()
                                }.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(RnfIcons.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Text("Guest", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                onManageAccounts()
                            }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(RnfIcons.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                    Text("Manage accounts", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * YouTube-style "Accounts" frosted popup opened from the Profile page's top "Accounts v" pill.
 * Shows "Accounts" + "+" add button, the active account with checkmark, and "Other accounts".
 */
@Composable
fun SwitchAccountsSheet(
    activeDisplayName: String,
    activePhoto: String,
    onDismiss: () -> Unit,
    onManageAccounts: () -> Unit,
    onSignOutActive: (() -> Unit)? = null,
    onSignInActive: (() -> Unit)? = null,
) {
    val vault = AccountVaultBridge.controller
    val accounts = rememberMergedAccounts(activeDisplayName, activePhoto)
    val active = accounts.firstOrNull { it.isCurrent }
    val others = accounts.filterNot { it.isCurrent }
    val signedInUser by AuthBridge.user.collectAsStateWithLifecycle()
    val glassOn = LocalLiquidGlassEnabled.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        DialogBlurBehind(blurRadiusPx = 115, dimAmount = 0.62f)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (glassOn) 0.42f else 0.72f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            val cardShape = RoundedCornerShape(28.dp)
            val popScale = remember { Animatable(0.86f) }
            val popAlpha = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                launch { popScale.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 440f)) }
                launch { popAlpha.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 520f)) }
            }
            Column(
                Modifier
                    .padding(horizontal = 24.dp, vertical = 40.dp)
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 296.dp)
                    .graphicsLayer {
                        scaleX = popScale.value
                        scaleY = popScale.value
                        alpha = popAlpha.value
                        transformOrigin = TransformOrigin(0.5f, 0.45f)
                    }
                    .clip(cardShape)
                    .background(
                        if (glassOn) Color(0xFF141520).copy(alpha = 0.74f) else Color(0xFF16171F).copy(alpha = 0.97f),
                    ).then(
                        if (glassOn) {
                            Modifier.background(
                                Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.12f)),
                                ),
                            )
                        } else {
                            Modifier
                        },
                    ).border(
                        if (glassOn) 1.4.dp else 1.dp,
                        Brush.linearGradient(
                            if (glassOn) {
                                listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.34f))
                            } else {
                                listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.08f))
                            },
                        ),
                        cardShape,
                    ).clickable(enabled = false) {}
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 18.dp),
            ) {
                // Header: "Accounts" + "+" add button (matches second uploaded image)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Accounts", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    if (vault != null) {
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onDismiss()
                                    vault.addNewAccount()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(RnfIcons.Add, contentDescription = "Add account", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }
                }

                // Active account section
                val activeIsGuest = active?.isGuest == true
                val activeIsSignedIn = !activeIsGuest && (active?.isSignedIn == true || !active?.email.isNullOrBlank())
                if (active != null) {
                    Spacer(Modifier.height(10.dp))
                    val activeLabel = active.name.ifBlank { active.email.ifBlank { if (activeIsGuest) "Guest" else "RnfMusic Account" } }
                    Column(Modifier.padding(horizontal = 22.dp)) {
                        Text(activeLabel, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (active.email.isNotBlank()) {
                            Text(active.email, color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.07f))
                                .padding(horizontal = 22.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        AccountCircleAvatar(name = activeLabel, photoPath = active.photoPath, size = 46)
                        Column(Modifier.weight(1f)) {
                            Text(activeLabel, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (activeIsSignedIn) "Signed in" else "Local profile",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 12.5.sp,
                            )
                        }
                        Icon(RnfIcons.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    }
                    if (activeIsSignedIn && onSignOutActive != null) {
                        Text(
                            text = "Sign out",
                            color = Color(0xFFFF8A80),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp).clickable {
                                onDismiss()
                                onSignOutActive()
                            },
                        )
                    } else if (activeIsGuest && onSignInActive != null) {
                        Text(
                            text = "Sign in to RnfMusic",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp).clickable {
                                onDismiss()
                                onSignInActive()
                            },
                        )
                    }
                }

                // Other accounts section
                if (others.isNotEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(1.dp).background(Color.White.copy(alpha = 0.12f)))
                    Text(
                        "Other accounts",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp),
                    )
                    others.forEach { account ->
                        val label = account.name.ifBlank { account.email.ifBlank { "RnfMusic Account" } }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    vault?.switchTo(account.id)
                                }.padding(horizontal = 22.dp, vertical = 10.dp),
                        ) {
                            if (account.email.isNotBlank()) {
                                Text(
                                    account.email,
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                AccountCircleAvatar(name = label, photoPath = account.photoPath, size = 42)
                                Column(Modifier.weight(1f)) {
                                    Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Separate library & settings", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
                                }
                                if (vault != null) {
                                    Box(
                                        Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .clickable { vault.removeAccount(account.id) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(RnfIcons.Close, contentDescription = "Remove", tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(1.dp).background(Color.White.copy(alpha = 0.12f)))
                if (vault != null) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                vault.addNewAccount()
                            }.padding(horizontal = 22.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(RnfIcons.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Text("Add account", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                vault.switchToGuest()
                            }.padding(horizontal = 22.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(RnfIcons.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                        Text("Guest", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            onManageAccounts()
                        }.padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(RnfIcons.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Text("Manage accounts", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun AccountCircleAvatar(
    name: String,
    photoPath: String,
    size: Int,
) {
    if (photoPath.isNotBlank()) {
        ProfileAvatar(photo = photoPath, size = size.dp)
    } else {
        Box(
            Modifier
                .size(size.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(name.firstOrNull()?.uppercase() ?: "R", color = Color.White, fontSize = (size * 0.42f).sp, fontWeight = FontWeight.Bold)
        }
    }
}
