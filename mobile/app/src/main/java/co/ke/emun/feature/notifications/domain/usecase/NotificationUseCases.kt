package co.ke.emun.feature.notifications.domain.usecase

import co.ke.emun.feature.notifications.domain.model.AppNotification
import co.ke.emun.feature.notifications.domain.repository.NotificationsRepository
import javax.inject.Inject

class GetNotifications @Inject constructor(private val repository: NotificationsRepository) {
    suspend operator fun invoke(): Result<List<AppNotification>> = repository.getNotifications()
}

class MarkNotificationRead @Inject constructor(private val repository: NotificationsRepository) {
    suspend operator fun invoke(id: String): Result<Unit> = repository.markRead(id)
}

class MarkAllNotificationsRead @Inject constructor(private val repository: NotificationsRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.markAllRead()
}

class RegisterDeviceToken @Inject constructor(private val repository: NotificationsRepository) {
    suspend operator fun invoke(token: String): Result<Unit> = repository.registerDeviceToken(token)
}
