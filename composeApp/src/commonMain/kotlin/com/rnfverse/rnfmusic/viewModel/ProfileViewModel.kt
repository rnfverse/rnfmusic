package com.rnfverse.rnfmusic.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rnfverse.domain.manager.DataStoreManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The name and photo the user chose on the Profile page, kept on this device only. Blank means
 * "not chosen": the name then falls back to the account's own, and the photo to a person glyph.
 */
class ProfileViewModel(
    private val dataStoreManager: DataStoreManager,
) : ViewModel() {
    val name: StateFlow<String> =
        dataStoreManager
            .getString(NAME_KEY)
            .map { it.orEmpty() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    /** A `file:` uri inside the app's own storage, or blank. */
    val photo: StateFlow<String> =
        dataStoreManager
            .getString(PHOTO_KEY)
            .map { it.orEmpty() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    /** The YouTube account's name while one is logged in (blank otherwise). */
    val youTubeName: StateFlow<String> =
        dataStoreManager
            .getString("AccountName")
            .map { it.orEmpty() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    /** The YouTube account's profile photo URL while logged in (blank otherwise). */
    val youTubePhoto: StateFlow<String> =
        dataStoreManager
            .getString("AccountThumbUrl")
            .map { it.orEmpty() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val youTubeLoggedIn: StateFlow<Boolean> =
        dataStoreManager.loggedIn
            .map { it == DataStoreManager.TRUE }
            .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun saveName(value: String) {
        viewModelScope.launch {
            val clean = value.trim()
            dataStoreManager.putString(NAME_KEY, clean)
            com.rnfverse.rnfmusic.auth.AccountVaultBridge.controller?.updateActiveProfile(name = clean)
            com.rnfverse.rnfmusic.auth.CloudBridge.requestImmediateSync?.invoke()
        }
    }

    fun savePhoto(uri: String) {
        viewModelScope.launch {
            dataStoreManager.putString(PHOTO_KEY, uri)
            com.rnfverse.rnfmusic.auth.AccountVaultBridge.controller?.updateActiveProfile(photoPath = uri)
            val store = com.rnfverse.rnfmusic.auth.CloudBridge.store ?: return@launch
            val uid = store.userId() ?: return@launch
            val base64 = com.rnfverse.rnfmusic.auth.CloudBridge.exportProfilePhoto?.invoke() ?: return@launch
            runCatching { store.write("users/$uid/data/profile_photo", base64) }
        }
    }

    fun removePhoto() {
        viewModelScope.launch {
            dataStoreManager.putString(PHOTO_KEY, "")
            com.rnfverse.rnfmusic.auth.AccountVaultBridge.controller?.updateActiveProfile(photoPath = "")
            val store = com.rnfverse.rnfmusic.auth.CloudBridge.store ?: return@launch
            val uid = store.userId() ?: return@launch
            runCatching { store.delete("users/$uid/data/profile_photo") }
        }
    }

    private companion object {
        const val NAME_KEY = "profile_name"
        const val PHOTO_KEY = "profile_photo"
    }
}
