package co.ke.emun.core.storage.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_conversations")
data class ChatConversationEntity(
    @PrimaryKey val id: String,
    val counterpartName: String,
    val counterpartAvatarUrl: String?,
    val lastMessageAt: Long?,
)
