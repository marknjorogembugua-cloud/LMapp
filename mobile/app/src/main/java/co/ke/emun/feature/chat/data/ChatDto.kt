package co.ke.emun.feature.chat.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChatUserRefDto(
    @SerialName("full_name") val fullName: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
)

@Serializable
data class ChatWorkerRefDto(val users: ChatUserRefDto? = null)

@Serializable
data class ConversationRowDto(
    val id: String,
    @SerialName("booking_id") val bookingId: String? = null,
    @SerialName("customer_id") val customerId: String,
    @SerialName("worker_id") val workerId: String,
    @SerialName("last_message_at") val lastMessageAt: String? = null,
    @SerialName("users") val customerUser: ChatUserRefDto? = null,
    @SerialName("worker_profiles") val workerProfile: ChatWorkerRefDto? = null,
)

@Serializable
data class InsertConversationDto(
    @SerialName("booking_id") val bookingId: String,
    @SerialName("customer_id") val customerId: String,
    @SerialName("worker_id") val workerId: String,
)

@Serializable
data class MessageRowDto(
    val id: String,
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("sender_id") val senderId: String,
    val type: String,
    val content: String? = null,
    @SerialName("media_url") val mediaUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("client_message_id") val clientMessageId: String,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class InsertMessageDto(
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("sender_id") val senderId: String,
    val type: String,
    val content: String? = null,
    @SerialName("media_url") val mediaUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("client_message_id") val clientMessageId: String,
)
