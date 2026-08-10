package co.ke.emun.feature.chat.domain.repository

import co.ke.emun.feature.chat.domain.model.ChatConversation
import co.ke.emun.feature.chat.domain.model.ChatMessage
import co.ke.emun.feature.chat.domain.model.MessageType
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    /** Returns the existing `chat_conversations` row for this booking, or
     * creates one — `chat_conversations.booking_id` is unique (see
     * docs/DATABASE_SCHEMA.md), so this is safe to call every time "Chat"
     * is tapped from booking detail, not just the first time. */
    suspend fun getOrCreateConversationForBooking(bookingId: String, customerId: String, workerId: String): Result<String>

    fun observeConversations(): Flow<List<ChatConversation>>
    suspend fun refreshConversations(): Result<Unit>

    /** Cache-first from Room, live-updated via a Supabase Realtime
     * subscription on new inserts for this conversation — see
     * docs/ARCHITECTURE.md §3.4. */
    fun observeMessages(conversationId: String): Flow<List<ChatMessage>>
    suspend fun refreshMessages(conversationId: String): Result<Unit>

    /** Writes an optimistic local row immediately and queues the actual
     * send if offline (docs/API_SPEC.md §2.5 dedup-by-client-message-id
     * makes a queued retry safe even if it partially succeeded before a
     * connection drop). */
    suspend fun sendMessage(
        conversationId: String,
        type: MessageType,
        content: String?,
        mediaUrl: String?,
        latitude: Double?,
        longitude: Double?,
    ): Result<Unit>
}
