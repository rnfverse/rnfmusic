package com.rnfverse.rnfmusic.ui.screen.home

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.rnfverse.data.io.readLocalImageBytes
import com.rnfverse.rnfmusic.auth.AccountVaultBridge
import com.rnfverse.rnfmusic.auth.AuthBridge
import com.rnfverse.rnfmusic.auth.CloudBridge
import com.rnfverse.rnfmusic.expect.ui.DialogBlurBehind
import com.rnfverse.rnfmusic.expect.ui.persistPickedImage
import com.rnfverse.rnfmusic.expect.ui.photoPickerResult
import com.rnfverse.rnfmusic.ui.component.AccountsSection
import com.rnfverse.rnfmusic.ui.component.CloudSection
import com.rnfverse.rnfmusic.ui.component.ImageCropperDialog
import com.rnfverse.rnfmusic.ui.component.ProfileAvatar
import com.rnfverse.rnfmusic.ui.component.SettingGroupShape
import com.rnfverse.rnfmusic.ui.component.SwitchAccountsSheet
import com.rnfverse.rnfmusic.ui.component.YouTubeSettingsSection
import com.rnfverse.rnfmusic.ui.component.settingGroupBackground
import com.rnfverse.rnfmusic.ui.icon.ArrowBackIosNew
import com.rnfverse.rnfmusic.ui.icon.Edit
import com.rnfverse.rnfmusic.ui.icon.KeyboardArrowDown
import com.rnfverse.rnfmusic.ui.icon.Logout
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.navigation.destination.login.LoginDestination
import com.rnfverse.rnfmusic.ui.theme.LocalLiquidGlassEnabled
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.ProfileViewModel
import com.rnfverse.rnfmusic.viewModel.SettingsViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.cancel
import rnfmusic.composeapp.generated.resources.guest
import rnfmusic.composeapp.generated.resources.profile_change_photo
import rnfmusic.composeapp.generated.resources.profile_crop_photo
import rnfmusic.composeapp.generated.resources.profile_name
import rnfmusic.composeapp.generated.resources.profile_remove_photo
import rnfmusic.composeapp.generated.resources.profile_title
import rnfmusic.composeapp.generated.resources.save

private const val MAX_NAME_LENGTH = 40
private val DangerRed = Color(0xFFFF6B6B)

/**
 * Minimal, clean Profile screen:
 * - Bare top bar with back arrow, "Profile" title, and compact account switcher.
 * - Centered circular avatar, name, subtle email/status, and slim inline action pills.
 * - Calm rounded cards matching Settings (`SettingGroupShape` + dot section headers).
 * - Centered on desktop/tablet (`maxWidth = 620.dp`).
 */
@Composable
fun ProfileScreen(
    navController: NavController,
    viewModel: ProfileViewModel = koinInject(),
    settingsViewModel: SettingsViewModel = koinViewModel(),
) {
    val scope = rememberCoroutineScope()
    val chosenName by viewModel.name.collectAsStateWithLifecycle()
    val photo by viewModel.photo.collectAsStateWithLifecycle()
    val youTubeLoggedIn by viewModel.youTubeLoggedIn.collectAsStateWithLifecycle()
    val youTubeName by viewModel.youTubeName.collectAsStateWithLifecycle()
    val youTubePhoto by viewModel.youTubePhoto.collectAsStateWithLifecycle()
    val account by AuthBridge.user.collectAsStateWithLifecycle()
    val vault = AccountVaultBridge.controller
    val accountsFlow = remember(vault) { vault?.accounts ?: MutableStateFlow(emptyList()) }
    val savedAccounts by accountsFlow.collectAsStateWithLifecycle()

    val activeSlot = savedAccounts.firstOrNull { it.isCurrent }
    val isGuest = activeSlot?.isGuest ?: (vault?.isCurrentGuest() == true)
    val userEmail = account?.email?.trim().orEmpty()
    val emailBelongsToOther =
        userEmail.isNotBlank() &&
            savedAccounts.any { !it.isCurrent && it.email.equals(userEmail, ignoreCase = true) }
    val effectiveAuthUser = if (isGuest || emailBelongsToOther) null else account
    val isSignedInSlot =
        !isGuest &&
            (
                activeSlot?.isSignedIn == true ||
                    !activeSlot?.email.isNullOrBlank() ||
                    effectiveAuthUser != null
            )
    val accountName =
        effectiveAuthUser?.name?.takeIf { it.isNotBlank() }
            ?: activeSlot?.name?.takeIf { it.isNotBlank() }.orEmpty()
    val displayEmail =
        if (isSignedInSlot) {
            effectiveAuthUser?.email?.takeIf { it.isNotBlank() }
                ?: activeSlot?.email?.takeIf { it.isNotBlank() }.orEmpty()
        } else {
            ""
        }
    val displayName = chosenName.ifBlank { accountName }.ifBlank { stringResource(Res.string.guest) }

    var editingName by remember { mutableStateOf(false) }
    var draft by rememberSaveable(chosenName) { mutableStateOf(chosenName.ifBlank { accountName }) }
    var showSwitchSheet by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }

    var imageAwaitingCrop by remember { mutableStateOf<ByteArray?>(null) }
    val photoPicker =
        photoPickerResult { pickedUri ->
            pickedUri?.let { uri -> scope.launch { imageAwaitingCrop = readLocalImageBytes(uri) } }
        }
    imageAwaitingCrop?.let { bytes ->
        ImageCropperDialog(
            imageBytes = bytes,
            titleText = stringResource(Res.string.profile_crop_photo),
            confirmText = stringResource(Res.string.save),
            cancelText = stringResource(Res.string.cancel),
            onDismiss = { imageAwaitingCrop = null },
            onCropped = { cropped ->
                imageAwaitingCrop = null
                scope.launch {
                    persistPickedImage(cropped, "profile_${cropped.contentHashCode().toUInt()}.jpg")
                        ?.let(viewModel::savePhoto)
                }
            },
        )
    }

    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val onBg = MaterialTheme.colorScheme.onBackground
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val glassOn = LocalLiquidGlassEnabled.current
    val cloudActive = isSignedInSlot && effectiveAuthUser != null && CloudBridge.store != null

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(bg)
                .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Minimal top bar
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { navController.navigateUp() }) {
                Icon(
                    imageVector = RnfIcons.ArrowBackIosNew,
                    contentDescription = null,
                    tint = onBg,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = stringResource(Res.string.profile_title),
                style = typo().titleMedium,
                color = onBg,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            if (vault != null) {
                Row(
                    modifier =
                        Modifier
                            .padding(end = 8.dp)
                            .clip(CircleShape)
                            .background(settingGroupBackground())
                            .clickable { showSwitchSheet = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Switch",
                        style = typo().bodySmall,
                        color = onBg,
                    )
                    Icon(
                        imageVector = RnfIcons.KeyboardArrowDown,
                        contentDescription = null,
                        tint = onBg.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(20.dp))

            // Centered minimal circular avatar
            Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .border(1.dp, onBg.copy(alpha = 0.12f), CircleShape)
                        .clickable { photoPicker.launch() },
                    contentAlignment = Alignment.Center,
                ) {
                    ProfileAvatar(photo = photo, size = 88.dp)
                }
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(primary)
                            .border(2.dp, bg, CircleShape)
                            .clickable { photoPicker.launch() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = RnfIcons.Edit,
                        contentDescription = stringResource(Res.string.profile_change_photo),
                        tint = onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = displayName,
                style = typo().headlineSmall,
                color = onBg,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            val subtitle =
                when {
                    displayEmail.isNotBlank() -> displayEmail
                    isGuest -> "Guest profile"
                    else -> "Local profile"
                }
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = typo().bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (photo.isNotBlank()) {
                Text(
                    text = stringResource(Res.string.profile_remove_photo),
                    style = typo().bodySmall,
                    color = primary,
                    modifier =
                        Modifier
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.removePhoto() }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }

            Spacer(Modifier.height(16.dp))

            // Slim inline action pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .height(38.dp)
                            .clip(CircleShape)
                            .background(settingGroupBackground())
                            .clickable {
                                draft = chosenName.ifBlank { accountName }
                                editingName = true
                            }.padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Edit",
                        style = typo().labelMedium,
                        color = onBg,
                    )
                }
                if (!isSignedInSlot || isGuest) {
                    Box(
                        modifier =
                            Modifier
                                .height(38.dp)
                                .clip(CircleShape)
                                .background(primary)
                                .clickable { AuthBridge.openOnboardingAtLogin.value = true }
                                .padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Log in",
                            style = typo().labelMedium,
                            color = onPrimary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            // Clean grouped sections matching Settings
            MinimalSectionHeader("ACCOUNTS", primary)
            MinimalSectionCard {
                AccountsSection(
                    youTubeLoggedIn = youTubeLoggedIn,
                    youTubeName = youTubeName,
                    onConnectYouTube = { navController.navigate(LoginDestination) },
                    onLogOutYouTube = { settingsViewModel.logOutAllYouTube() },
                    showRnfAccount = false,
                )
            }

            if (cloudActive) {
                Spacer(Modifier.height(22.dp))
                MinimalSectionHeader("CLOUD & SYNC", primary)
                MinimalSectionCard {
                    CloudSection()
                }
            }

            Spacer(Modifier.height(22.dp))
            MinimalSectionHeader("YOUTUBE", primary)
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(SettingGroupShape)
                        .background(settingGroupBackground())
                        .border(0.5.dp, onBg.copy(alpha = 0.08f), SettingGroupShape),
            ) {
                YouTubeSettingsSection(
                    settingsViewModel = settingsViewModel,
                    onAddAccount = { navController.navigate(LoginDestination) },
                    wrappedInCard = false,
                )
            }

            if (isSignedInSlot) {
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(SettingGroupShape)
                            .background(DangerRed.copy(alpha = 0.08f))
                            .clickable { confirmSignOut = true },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = RnfIcons.Logout,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Sign out",
                        style = typo().labelMedium,
                        color = DangerRed,
                    )
                }
            }

            Spacer(Modifier.height(140.dp))
        }
    }

    if (editingName) {
        EditProfileModal(
            initialName = draft,
            currentPhoto = photo,
            googlePhoto = account?.photoUrl.orEmpty(),
            youTubePhoto = if (youTubeLoggedIn) youTubePhoto else "",
            glassOn = glassOn,
            onDismiss = { editingName = false },
            onPickGallery = {
                editingName = false
                photoPicker.launch()
            },
            onSave = { newName, selectedPhoto ->
                if (newName.isNotBlank()) viewModel.saveName(newName)
                when (selectedPhoto) {
                    null -> Unit
                    "" -> viewModel.removePhoto()
                    else -> viewModel.savePhoto(selectedPhoto)
                }
                editingName = false
            },
        )
    }

    if (showSwitchSheet) {
        SwitchAccountsSheet(
            activeDisplayName = displayName,
            activePhoto = photo,
            onDismiss = { showSwitchSheet = false },
            onManageAccounts = { showSwitchSheet = false },
            onSignInActive = { AuthBridge.openOnboardingAtLogin.value = true },
            onSignOutActive = { confirmSignOut = true },
        )
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out") },
            text = { Text("Do you want to sign out?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmSignOut = false
                        val v = AccountVaultBridge.controller
                        if (v != null) {
                            v.onActiveSignedOut()
                        } else {
                            AuthBridge.provider?.signOut()
                            AuthBridge.refresh()
                        }
                    },
                ) { Text("Yes", color = DangerRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text("No") }
            },
        )
    }
}

@Composable
private fun MinimalSectionHeader(
    title: String,
    dotColor: Color,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = title,
            style = typo().labelMedium.copy(fontWeight = FontWeight.Normal),
        )
    }
}

@Composable
private fun MinimalSectionCard(content: @Composable () -> Unit) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(SettingGroupShape)
                .background(settingGroupBackground())
                .padding(16.dp),
    ) {
        content()
    }
}

@Composable
private fun EditProfileModal(
    initialName: String,
    currentPhoto: String,
    googlePhoto: String,
    youTubePhoto: String,
    glassOn: Boolean,
    onDismiss: () -> Unit,
    onPickGallery: () -> Unit,
    onSave: (name: String, photoChoice: String?) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var photoChoice by remember { mutableStateOf<String?>(null) }
    var dropdownOpen by remember { mutableStateOf(false) }
    val previewPhoto = photoChoice ?: currentPhoto
    val selectedLabel =
        when {
            photoChoice == "" -> "No photo (default)"
            photoChoice != null && photoChoice == googlePhoto && googlePhoto.isNotBlank() -> "Google account photo"
            photoChoice != null && photoChoice == youTubePhoto && youTubePhoto.isNotBlank() -> "YouTube Music photo"
            currentPhoto.isNotBlank() && currentPhoto == googlePhoto -> "Google account photo"
            currentPhoto.isNotBlank() && currentPhoto == youTubePhoto -> "YouTube Music photo"
            currentPhoto.isNotBlank() -> "Current photo"
            else -> "Choose profile picture"
        }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        if (glassOn) DialogBlurBehind(blurRadiusPx = 110, dimAmount = 0.56f)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (glassOn) 0.35f else 0.65f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            val shape = RoundedCornerShape(24.dp)
            Column(
                Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .clip(shape)
                    .background(if (glassOn) Color(0xFF141520).copy(alpha = 0.80f) else Color(0xFF181922))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
                    .clickable(enabled = false) {}
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Edit profile", color = Color.White, style = typo().titleMedium)
                ProfileAvatar(photo = previewPhoto, size = 76.dp)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                    label = { Text(stringResource(Res.string.profile_name), color = Color.White.copy(alpha = 0.72f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            focusedContainerColor = Color(0xFF0E1019).copy(alpha = 0.72f),
                            unfocusedContainerColor = Color(0xFF0E1019).copy(alpha = 0.55f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = MaterialTheme.colorScheme.primary,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Box(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0E1019).copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .clickable { dropdownOpen = true }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Profile picture", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                            Text(selectedLabel, color = Color.White, style = typo().bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(RnfIcons.KeyboardArrowDown, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = dropdownOpen,
                        onDismissRequest = { dropdownOpen = false },
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (googlePhoto.isNotBlank()) "Google account" else "Google account (not available)") },
                            enabled = googlePhoto.isNotBlank(),
                            onClick = {
                                dropdownOpen = false
                                photoChoice = googlePhoto
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (youTubePhoto.isNotBlank()) "YouTube Music" else "YouTube Music (not connected)") },
                            enabled = youTubePhoto.isNotBlank(),
                            onClick = {
                                dropdownOpen = false
                                photoChoice = youTubePhoto
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Choose from gallery") },
                            onClick = {
                                dropdownOpen = false
                                onPickGallery()
                            },
                        )
                        if (previewPhoto.isNotBlank()) {
                            DropdownMenuItem(
                                text = { Text("Remove photo", color = DangerRed) },
                                onClick = {
                                    dropdownOpen = false
                                    photoChoice = ""
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(Res.string.cancel), color = Color.White, style = typo().labelMedium)
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { onSave(name, photoChoice) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(Res.string.save), color = MaterialTheme.colorScheme.onPrimary, style = typo().labelMedium)
                    }
                }
            }
        }
    }
}
