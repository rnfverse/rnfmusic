package com.rnfverse.rnfmusic.viewModel

import androidx.lifecycle.viewModelScope
import com.rnfverse.domain.data.entities.NotificationEntity
import com.rnfverse.domain.repository.CommonRepository
import com.rnfverse.rnfmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class NotificationViewModel(
    private val commonRepository: CommonRepository,
) : BaseViewModel() {
    /** Removes one notification (swipe it away or tap its cross). */
    fun delete(id: Long) {
        // Gone from the screen at once. The list below is read from the database only when the screen opens, so
        // without this the card stayed (stuck red after a swipe) until you left and came back.
        _listNotification.value = _listNotification.value?.filterNot { it.id == id }
        viewModelScope.launch { commonRepository.deleteNotification(id) }
    }

    private var _listNotification: MutableStateFlow<List<NotificationEntity>?> =
        MutableStateFlow(null)
    val listNotification: StateFlow<List<NotificationEntity>?> = _listNotification

    init {
        viewModelScope.launch {
            commonRepository.getAllNotifications().collect { notificationEntities ->
                _listNotification.value =
                    notificationEntities?.sortedByDescending {
                        it.time
                    }
            }
        }
    }
}