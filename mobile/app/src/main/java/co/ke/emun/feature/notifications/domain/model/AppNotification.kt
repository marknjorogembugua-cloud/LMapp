package co.ke.emun.feature.notifications.domain.model

data class AppNotification(
    val id: String,
    val type: String,
    val title: String,
    val body: String?,
    val isRead: Boolean,
    val createdAtEpochMillis: Long,
)
