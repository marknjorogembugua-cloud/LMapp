package co.ke.emun.feature.notifications.domain.repository

import co.ke.emun.feature.notifications.domain.model.AppNotification

interface NotificationsRepository {
    suspend fun getNotifications(): Result<List<AppNotification>>
    suspend fun markRead(notificationId: String): Result<Unit>
    suspend fun markAllRead(): Result<Unit>
    suspend fun registerDeviceToken(fcmToken: String): Result<Unit>
    suspend fun deregisterDeviceToken(fcmToken: String): Result<Unit>
}
