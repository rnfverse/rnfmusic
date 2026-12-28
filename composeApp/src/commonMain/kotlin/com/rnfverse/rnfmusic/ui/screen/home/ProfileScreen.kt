package com.rnfverse.rnfmusic.ui.screen.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rnfverse.rnfmusic.expect.ui.DialogBlurBehind
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.rnfverse.data.io.readLocalImageBytes
import com.rnfverse.rnfmusic.auth.AccountVaultBridge
import com.rnfverse.rnfmusic.auth.AuthBridge
import com.rnfverse.rnfmusic.auth.CloudBridge
import com.rnfverse.rnfmusic.expect.ui.layerBackdrop
import com.rnfverse.rnfmusic.expect.ui.persistPickedImage
import com.rnfverse.rnfmusic.expect.ui.photoPickerResult
import com.rnfverse.rnfmusic.expect.ui.rememberBackdrop
import com.rnfverse.rnfmusic.ui.component.AccountsSection
import com.rnfverse.rnfmusic.ui.component.CloudSection
import com.rnfverse.rnfmusic.ui.component.ImageCropperDialog
import com.rnfverse.rnfmusic.ui.component.LocalRnfGlassBackdrop
import com.rnfverse.rnfmusic.ui.component.ProfileAvatar
import com.rnfverse.rnfmusic.ui.component.SwitchAccountsSheet
import com.rnfverse.rnfmusic.ui.component.YouTubeSettingsSection
import com.rnfverse.rnfmusic.ui.component.rnfGlass
import com.rnfverse.rnfmusic.ui.icon.ArrowBackIosNew
import com.rnfverse.rnfmusic.ui.icon.Check
import com.rnfverse.rnfmusic.ui.icon.Close
import com.rnfverse.rnfmusic.ui.icon.Edit
import com.rnfverse.rnfmusic.ui.icon.KeyboardArrowDown
import com.rnfverse.rnfmusic.ui.icon.SimpIcons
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

/**
 * Rebuilt Account Hub & Profile page:
 * - Hero identity card with accent-ringed avatar, floating camera edit badge, status pill, and
 *   expandable inline name editor.
 * - Multi-account Switch / Add / Remove hub + YouTube connection.
 * - Cloud Backup card & YouTube settings card inside unified rounded surfaces.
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

    val accountName = account?.name.orEmpty()
    val displayName = chosenName.ifBlank { accountName }.ifBlank { stringResource(Res.string.guest) }
    var editingName by remember { mutableStateOf(false) }
    var draft by rememberSaveable(chosenName) { mutableStateOf(chosenName.ifBlank { accountName }) }
    val canSave = draft.isNotBlank() && draft.trim() != chosenName.ifBlank { accountName }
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
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onBg = MaterialTheme.colorScheme.onBackground
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val surface = MaterialTheme.colorScheme.surfaceContainer
    val glassOn = LocalLiquidGlassEnabled.current
    val backdrop = rememberBackdrop(bg)

    Box(Modifier.fillMaxSize()) {
        // Soft ambient studio backdrop so glass cards have depth & color to refract.
        Box(Modifier.fillMaxSize().then(if (glassOn) Modifier.layerBackdrop(backdrop) else Modifier)) {
            Box(Modifier.fillMaxSize().background(bg))
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(listOf(primary.copy(alpha = 0.24f), Color.Transparent), center = Offset(size.width * 0.2f, size.height * 0.08f), radius = size.minDimension * 0.9f),
                    radius = size.minDimension * 0.9f,
                    center = Offset(size.width * 0.2f, size.height * 0.08f),
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(tertiary.copy(alpha = 0.16f), Color.Transparent), center = Offset(size.width * 0.9f, size.height * 0.55f), radius = size.minDimension * 0.85f),
                    radius = size.minDimension * 0.85f,
                    center = Offset(size.width * 0.9f, size.height * 0.55f),
                )
            }
        }

        CompositionLocalProvider(LocalRnfGlassBackdrop provides backdrop) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                // Sleek floating header bar
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(42.dp)
                                .rnfGlass(CircleShape, tint = onBg)
                                .clickable { navController.navigateUp() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(SimpIcons.ArrowBackIosNew, contentDescription = null, tint = onBg, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = stringResource(Res.string.profile_title),
                        style = typo().titleMedium,
                        fontWeight = FontWeight.Black,
                        color = onBg,
                    )
                    if (vault != null) {
                        Row(
                            modifier =
                                Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(onBg.copy(alpha = 0.08f))
                                    .border(1.dp, onBg.copy(alpha = 0.22f), RoundedCornerShape(100.dp))
                                    .clickable { showSwitchSheet = true }
                                    .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Accounts",
                                color = onBg,
                                style = typo().bodySmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Icon(
                                imageVector = SimpIcons.KeyboardArrowDown,
                                contentDescription = null,
                                tint = onBg,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        Spacer(Modifier.size(42.dp))
                    }
                }

                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // 1) Hero Profile Identity Card
                    val heroShape = RoundedCornerShape(30.dp)
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .then(
                                    if (glassOn) {
                                        Modifier.rnfGlass(heroShape, tint = onBg)
                                    } else {
                                        Modifier
                                            .clip(heroShape)
                                            .background(surface)
                                            .border(1.dp, onBg.copy(alpha = 0.08f), heroShape)
                                    },
                                ).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Avatar with accent ring & edit button
                        Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier
                                    .size(112.dp)
                                    .clip(CircleShape)
                                    .border(
                                        2.5.dp,
                                        Brush.linearGradient(listOf(primary, tertiary)),
                                        CircleShape,
                                    ).padding(4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                ProfileAvatar(
                                    photo = photo,
                                    size = 100.dp,
                                    modifier = Modifier.clickable { photoPicker.launch() },
                                )
                            }
                            Box(
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(primary)
                                        .border(2.dp, bg, CircleShape)
                                        .clickable { photoPicker.launch() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = SimpIcons.Edit,
                                    contentDescription = stringResource(Res.string.profile_change_photo),
                                    tint = onPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        if (photo.isNotBlank()) {
                            TextButton(
                                onClick = { viewModel.removePhoto() },
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                Text(
                                    stringResource(Res.string.profile_remove_photo),
                                    color = onBg.copy(alpha = 0.65f),
                                    style = typo().bodySmall,
                                )
                            }
                        } else {
                            Spacer(Modifier.height(14.dp))
                        }

                        // Status badge
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(primary.copy(alpha = 0.16f))
                                .border(1.dp, primary.copy(alpha = 0.35f), RoundedCornerShape(100.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = if (account != null) "RNFMUSIC ACCOUNT" else "LOCAL PROFILE",
                                color = primary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.4.sp,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = displayName,
                            style = typo().titleLarge,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = onBg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        account?.email?.takeIf { it.isNotBlank() }?.let { email ->
                            Text(
                                text = email,
                                style = typo().bodySmall,
                                color = onBg.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        // Guest / signed-out shows "Log in" (redirects to Onboarding Sign-In); signed-in shows "Edit".
                        if (account == null) {
                            Row(
                                Modifier
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(primary)
                                    .clickable { AuthBridge.openOnboardingAtLogin.value = true }
                                    .padding(horizontal = 28.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = "Log in",
                                    color = onPrimary,
                                    style = typo().bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else {
                            Row(
                                Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(onBg.copy(alpha = 0.08f))
                                    .border(1.dp, onBg.copy(alpha = 0.14f), RoundedCornerShape(100.dp))
                                    .clickable {
                                        draft = chosenName.ifBlank { accountName }
                                        editingName = true
                                    }.padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    SimpIcons.Edit,
                                    contentDescription = null,
                                    tint = onBg,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Edit",
                                    color = onBg,
                                    style = typo().bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    // 2) Accounts Card — YouTube Music only on Profile (RnfMusic accounts live in top "Accounts v" popup)
                    ProfileSectionCard(glassOn = glassOn, surface = surface, onBg = onBg) {
                        AccountsSection(
                            youTubeLoggedIn = youTubeLoggedIn,
                            youTubeName = youTubeName,
                            onConnectYouTube = { navController.navigate(LoginDestination) },
                            onLogOutYouTube = { settingsViewModel.logOutAllYouTube() },
                            showRnfAccount = false,
                        )
                    }

                    // 3) Cloud Backup Card (only when signed in)
                    if (account != null && CloudBridge.store != null) {
                        ProfileSectionCard(glassOn = glassOn, surface = surface, onBg = onBg) {
                            CloudSection()
                        }
                    }

                    // 4) YouTube Settings Card
                    ProfileSectionCard(glassOn = glassOn, surface = surface, onBg = onBg) {
                        YouTubeSettingsSection(
                            settingsViewModel = settingsViewModel,
                            onAddAccount = { navController.navigate(LoginDestination) },
                        )
                    }

                    Spacer(Modifier.height(140.dp))
                }
            }
        }
    }

    if (editingName) {
        EditProfileDialog(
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
                        AuthBridge.provider?.signOut()
                        AuthBridge.refresh()
                    },
                ) { Text("Yes", color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text("No") }
            },
        )
    }
}

@Composable
private fun EditProfileDialog(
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
        DialogBlurBehind(blurRadiusPx = 110, dimAmount = 0.56f)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (glassOn) 0.35f else 0.65f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            val shape = RoundedCornerShape(28.dp)
            Column(
                Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (glassOn) Color(0xFF141520).copy(alpha = 0.72f) else Color(0xFF181922).copy(alpha = 0.97f))
                    .then(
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
                        1.4.dp,
                        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.34f))),
                        shape,
                    ).clickable(enabled = false) {}
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Edit profile", color = Color.White, style = typo().titleLarge, fontWeight = FontWeight.Bold)
                ProfileAvatar(photo = previewPhoto, size = 84.dp)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                    label = { Text(stringResource(Res.string.profile_name), color = Color.White.copy(alpha = 0.75f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.30f),
                            focusedContainerColor = Color(0xFF0E1019).copy(alpha = 0.78f),
                            unfocusedContainerColor = Color(0xFF0E1019).copy(alpha = 0.65f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = MaterialTheme.colorScheme.primary,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Dropdown to pick photo source: Google, YouTube, Gallery, or Remove
                Box(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0E1019).copy(alpha = 0.72f))
                            .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                            .clickable { dropdownOpen = true }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Profile picture", color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp)
                            Text(selectedLabel, color = Color.White, style = typo().bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(SimpIcons.KeyboardArrowDown, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    DropdownMenu(
                        expanded = dropdownOpen,
                        onDismissRequest = { dropdownOpen = false },
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(if (googlePhoto.isNotBlank()) "Google account" else "Google account (not available)")
                            },
                            enabled = googlePhoto.isNotBlank(),
                            onClick = {
                                dropdownOpen = false
                                photoChoice = googlePhoto
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(if (youTubePhoto.isNotBlank()) "YouTube Music" else "YouTube Music (not connected)")
                            },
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
                                text = { Text("Remove photo", color = Color(0xFFFF6B6B)) },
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
                            .height(48.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(Res.string.cancel), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { onSave(name, photoChoice) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(Res.string.save), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSectionCard(
    glassOn: Boolean,
    surface: Color,
    onBg: Color,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(
                    if (glassOn) {
                        Modifier.rnfGlass(shape, tint = onBg)
                    } else {
                        Modifier
                            .clip(shape)
                            .background(surface)
                            .border(1.dp, onBg.copy(alpha = 0.08f), shape)
                    },
                ).padding(16.dp),
    ) {
        content()
    }
}
