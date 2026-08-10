package co.ke.emun.feature.chat.data

import co.ke.emun.core.storage.dao.ChatConversationDao
import co.ke.emun.core.storage.dao.ChatMessageDao
import co.ke.emun.core.storage.dao.SyncQueueDao
import co.ke.emun.core.storage.entity.ChatConversationEntity
import co.ke.emun.core.storage.entity.ChatMessageEntity
import co.ke.emun.core.storage.entity.SyncQueueEntity
import co.ke.emun.core.storage.sync.SyncScheduler
import co.ke.emun.feature.chat.domain.model.ChatConversation
import co.ke.emun.feature.chat.domain.model.ChatMessage
import co.ke.emun.feature.chat.domain.model.MessageType
import co.ke.emun.feature.chat.domain.repository.ChatRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.auth.auth
import io.github.jan_tennert.supabase.postgrest.postgrest
import io.github.jan_tennert.supabase.postgrest.query.Columns
import io.github.jan_tennert.supabase.postgrest.query.Order
import io.github.jan_tennert.supabase.realtime.PostgresAction
import io.github.jan_tennert.supabase.realtime.channel
import io.github.jan_tennert.supabase.realtime.postgresChangeFlow
import io.github.jan_tennert.supabase.realtime.realtime
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private const val CONVERSATION_SELECT_COLUMNS =
    "id, booking_id, customer_id, worker_id, last_message_at, " +
        "users!chat_conversations_customer_id_fkey(full_name, avatar_url), " +
        "worker_profiles!chat_conversations_worker_id_fkey(users(full_name, avatar_url))"

// Same standing caveat as feature/auth/data/AuthRepositoryImpl.kt and
// feature/booking/data/BookingRepositoryImpl.kt on the exact Realtime
// builder shape.
@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
    private val conversationDao: ChatConversationDao,
    private val messageDao: ChatMessageDao,
    private val syncQueueDao: SyncQueueDao,
    private val syncScheduler: SyncScheduler,
) : ChatRepository {

    override suspend fun getOrCreateConversationForBooking(bookingId: String, customerId: String, workerId: String): Result<String> =
        runCatching {
            val existing = supabase.postgrest.from("chat_conversations")
                .select(columns = Columns.raw("id")) { filter { eq("booking_id", bookingId) } }
                .decodeSingleOrNull<ConversationIdOnlyDto>()
            if (existing != null) return@runCatching existing.id

            supabase.postgrest.from("chat_conversations")
                .insert(InsertConversationDto(bookingId, customerId, workerId)) { select() }
                .decodeSingle<ConversationIdOnlyDto>()
                .id
        }

    override fun observeConversations(): Flow<List<ChatConversation>> =
        conversationDao.observeAll().map { entities ->
            entities.map {
                ChatConversation(
                    id = it.id,
                    counterpartName = it.counterpartName,
                    counterpartAvatarUrl = it.counterpartAvatarUrl,
                    lastMessageAt = it.lastMessageAt,
                )
            }
        }

    override suspend fun refreshConversations(): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        val rows = supabase.postgrest.from("chat_conversations")
            .select(columns = Columns.raw(CONVERSATION_SELECT_COLUMNS)) {
                filter { or { eq("customer_id", userId); eq("worker_id", userId) } }
                order("last_message_at", Order.DESCENDING, nullsFirst = false)
            }
            .decodeList<ConversationRowDto>()

        conversationDao.upsertAll(
            rows.map { row ->
                val isCustomer = row.customerId == userId
                val counterpart = if (isCustomer) row.workerProfile?.users else row.customerUser
                ChatConversationEntity(
                    id = row.id,
                    counterpartName = counterpart?.fullName ?: "",
                    counterpartAvatarUrl = counterpart?.avatarUrl,
                    lastMessageAt = row.lastMessageAt?.let { Instant.parse(it).toEpochMilli() },
                )
            },
        )
    }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = callbackFlow {
        suspend fun currentUserId() = supabase.auth.currentUserOrNull()?.id

        val dbJob = launch {
            messageDao.observeForConversation(conversationId).collect { entities ->
                val userId = currentUserId()
                trySend(entities.map { it.toDomain(userId) })
            }
        }

        val channel = supabase.realtime.channel("chat-$conversationId")
        val changeFlow = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "chat_messages"
            filter("conversation_id", io.github.jan_tennert.supabase.postgrest.query.FilterOperator.EQ, conversationId)
        }
        val realtimeJob = changeFlow.onEach { refreshMessages(conversationId) }.launchIn(this)
        channel.subscribe()

        awaitClose {
            dbJob.cancel()
            realtimeJob.cancel()
            launch { channel.unsubscribe() }
        }
    }

    override suspend fun refreshMessages(conversationId: String): Result<Unit> = runCatching {
        val rows = supabase.postgrest.from("chat_messages")
            .select { filter { eq("conversation_id", conversationId) }; order("created_at", Order.ASCENDING) }
            .decodeList<MessageRowDto>()

        messageDao.upsertAll(
            rows.map {
                ChatMessageEntity(
                    id = it.id,
                    conversationId = it.conversationId,
                    senderId = it.senderId,
                    type = it.type,
                    content = it.content,
                    mediaUrl = it.mediaUrl,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    clientMessageId = it.clientMessageId,
                    status = "sent",
                    createdAt = Instant.parse(it.createdAt).toEpochMilli(),
                    isPendingSync = false,
                )
            },
        )
    }

    override suspend fun sendMessage(
        conversationId: String,
        type: MessageType,
        content: String?,
        mediaUrl: String?,
        latitude: Double?,
        longitude: Double?,
    ): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        val clientMessageId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        // Optimistic local row so the sender sees it instantly regardless of
        // network state — see docs/ARCHITECTURE.md §2.5.
        messageDao.upsert(
            ChatMessageEntity(
                id = clientMessageId,
                conversationId = conversationId,
                senderId = userId,
                type = type.wireValue,
                content = content,
                mediaUrl = mediaUrl,
                latitude = latitude,
                longitude = longitude,
                clientMessageId = clientMessageId,
                status = "sent",
                createdAt = now,
                isPendingSync = true,
            ),
        )

        val payload = InsertMessageDto(
            conversationId = conversationId,
            senderId = userId,
            type = type.wireValue,
            content = content,
            mediaUrl = mediaUrl,
            latitude = latitude,
            longitude = longitude,
            clientMessageId = clientMessageId,
        )

        try {
            supabase.postgrest.from("chat_messages").insert(payload)
            messageDao.upsert(
                ChatMessageEntity(
                    id = clientMessageId, conversationId = conversationId, senderId = userId, type = type.wireValue,
                    content = content, mediaUrl = mediaUrl, latitude = latitude, longitude = longitude,
                    clientMessageId = clientMessageId, status = "sent", createdAt = now, isPendingSync = false,
                ),
            )
        } catch (t: Throwable) {
            syncQueueDao.enqueue(
                SyncQueueEntity(
                    entityType = "chat.send_message",
                    payloadJson = Json.encodeToString(InsertMessageDto.serializer(), payload),
                    createdAt = now,
                ),
            )
            syncScheduler.scheduleSync()
            // Not rethrown: the optimistic row already stands in for the
            // message, and the UI shouldn't show an error for something
            // that will still be delivered once back online.
        }
    }
}

@kotlinx.serialization.Serializable
private data class ConversationIdOnlyDto(val id: String)

private fun ChatMessageEntity.toDomain(currentUserId: String?) = ChatMessage(
    id = id,
    conversationId = conversationId,
    senderId = senderId,
    type = MessageType.fromWireValue(type),
    content = content,
    mediaUrl = mediaUrl,
    latitude = latitude,
    longitude = longitude,
    clientMessageId = clientMessageId,
    createdAtEpochMillis = createdAt,
    isMine = senderId == currentUserId,
    isPendingSync = isPendingSync,
)
