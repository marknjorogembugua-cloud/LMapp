package co.ke.emun.core.storage.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Local cache mirror of `public.chat_messages` — see docs/DATABASE_SCHEMA.md.
 * [id] is the client_message_id for locally-composed, not-yet-synced rows
 * (see docs/API_SPEC.md §2.5 dedup-by-client-message-id), and the server
 * row id once synced. */
@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val type: String,
    val content: String?,
    val mediaUrl: String?,
    val latitude: Double?,
    val longitude: Double?,
    val clientMessageId: String,
    val status: String,
    val createdAt: Long,
    val isPendingSync: Boolean,
)
