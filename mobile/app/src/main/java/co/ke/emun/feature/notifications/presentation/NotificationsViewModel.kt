package co.ke.emun.feature.notifications.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.core.util.LoadState
import co.ke.emun.feature.notifications.domain.model.AppNotification
import co.ke.emun.feature.notifications.domain.usecase.GetNotifications
import co.ke.emun.feature.notifications.domain.usecase.MarkAllNotificationsRead
import co.ke.emun.feature.notifications.domain.usecase.MarkNotificationRead
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val getNotifications: GetNotifications,
    private val markNotificationRead: MarkNotificationRead,
    private val markAllNotificationsRead: MarkAllNotificationsRead,
) : ViewModel() {

    private val _uiState = MutableStateFlow<LoadState<List<AppNotification>>>(LoadState.Loading)
    val uiState: StateFlow<LoadState<List<AppNotification>>> = _uiState

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = LoadState.Loading
            getNotifications()
                .onSuccess { _uiState.value = LoadState.Success(it) }
                .onFailure { _uiState.value = LoadState.Error(it.message ?: "Couldn't load notifications") }
        }
    }

    fun onNotificationClicked(notification: AppNotification) {
        if (notification.isRead) return
        viewModelScope.launch {
            markNotificationRead(notification.id)
            load()
        }
    }

    fun onMarkAllRead() {
        viewModelScope.launch {
            markAllNotificationsRead()
            load()
        }
    }
}
