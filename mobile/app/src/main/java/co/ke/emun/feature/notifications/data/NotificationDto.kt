package co.ke.emun.feature.notifications.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NotificationRowDto(
    val id: String,
    val type: String,
    val title: String,
    val body: String? = null,
    @SerialName("read_status") val readStatus: String,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class UpdateReadStatusDto(@SerialName("read_status") val readStatus: String = "read")

@Serializable
data class InsertDeviceTokenDto(
    @SerialName("user_id") val userId: String,
    @SerialName("fcm_token") val fcmToken: String,
    val platform: String = "android",
)
