package co.ke.emun.feature.chat.domain.model

enum class MessageType { TEXT, IMAGE, VOICE, LOCATION, QUICK_REPLY;
    val wireValue: String get() = name.lowercase()
    companion object {
        fun fromWireValue(v: String) = entries.firstOrNull { it.wireValue == v } ?: TEXT
    }
}

data class ChatConversation(
    val id: String,
    val counterpartName: String,
    val counterpartAvatarUrl: String?,
    val lastMessageAt: Long?,
)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val type: MessageType,
    val content: String?,
    val mediaUrl: String?,
    val latitude: Double?,
    val longitude: Double?,
    val clientMessageId: String,
    val createdAtEpochMillis: Long,
    val isMine: Boolean,
    val isPendingSync: Boolean,
)
