package com.payent.delivery.feature.notifications

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class NotificationsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    init {
        loadNotifications()
    }

    fun loadNotifications() {
        _uiState.update {
            it.copy(
                notifications = emptyList(),
                isAllRead = true
            )
        }
    }

    fun selectFilter(filter: NotificationFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun markAsRead(id: String) {
        _uiState.update { state ->
            val updated = state.notifications.map {
                if (it.id == id) it.copy(isRead = true) else it
            }
            state.copy(
                notifications = updated,
                isAllRead = updated.all { it.isRead }
            )
        }
    }

    fun markAllAsRead() {
        _uiState.update { state ->
            val updated = state.notifications.map { it.copy(isRead = true) }
            state.copy(
                notifications = updated,
                isAllRead = true,
                noticeMessage = "All notifications marked as read."
            )
        }
    }

    fun requestClearAll() {
        _uiState.update { it.copy(showClearConfirmationDialog = true) }
    }

    fun dismissClearConfirmation() {
        _uiState.update { it.copy(showClearConfirmationDialog = false) }
    }

    fun confirmClearAll() {
        _uiState.update {
            it.copy(
                notifications = emptyList(),
                showClearConfirmationDialog = false,
                isAllRead = true,
                noticeMessage = "Notification list cleared."
            )
        }
    }

    fun clearNoticeMessage() {
        _uiState.update { it.copy(noticeMessage = null) }
    }
}
