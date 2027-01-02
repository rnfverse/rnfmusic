package com.rnfverse.rnfmusic.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rnfverse.domain.manager.DataStoreManager
import com.rnfverse.rnfmusic.ui.component.RnfDock
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The tabs shown in the bottom dock, in order. Stored on the device as a comma-separated list. */
class DockCustomizeViewModel(
    private val dataStoreManager: DataStoreManager,
) : ViewModel() {
    /** Visible tab keys in order; nothing saved yet means all of them in the default order. */
    val tabs: StateFlow<List<String>> =
        dataStoreManager
            .getString(KEY)
            .map { raw -> raw?.split(',')?.filter { it in RnfDock.ALL }?.distinct() ?: RnfDock.ALL }
            .stateIn(viewModelScope, SharingStarted.Eagerly, RnfDock.ALL)

    fun setVisible(
        key: String,
        visible: Boolean,
    ) {
        val current = tabs.value
        save(if (visible) (current - key) + key else current - key)
    }

    fun move(
        key: String,
        delta: Int,
    ) {
        val list = tabs.value.toMutableList()
        val from = list.indexOf(key)
        val to = from + delta
        if (from < 0 || to !in list.indices) return
        list.add(to, list.removeAt(from))
        save(list)
    }

    private fun save(list: List<String>) {
        // Update live Compose snapshot immediately so bottom dock & desktop sidebar reflect edits in real time.
        RnfDock.order = list
        viewModelScope.launch { dataStoreManager.putString(KEY, list.joinToString(",")) }
    }

    private companion object {
        const val KEY = "dock_tabs"
    }
}
