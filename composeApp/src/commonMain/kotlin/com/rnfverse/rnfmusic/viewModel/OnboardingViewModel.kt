package com.rnfverse.rnfmusic.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rnfverse.domain.manager.DataStoreManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/** Remembers whether the first-run pages (splash, onboarding, sign in) have been shown. */
class OnboardingViewModel(
    private val dataStoreManager: DataStoreManager,
) : ViewModel() {
    /** null until the saved flag has been read, then true or false. */
    private val _done = MutableStateFlow<Boolean?>(null)
    val done: StateFlow<Boolean?> get() = _done.asStateFlow()

    init {
        viewModelScope.launch { _done.value = dataStoreManager.getString(KEY).firstOrNull() == "1" }
    }

    fun finish() {
        _done.value = true
        viewModelScope.launch { dataStoreManager.putString(KEY, "1") }
    }

    private companion object {
        const val KEY = "onboarding_done"
    }
}
