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
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Filter
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class PendingMessageDto(val conversationId: String, val senderId: String, val type: String, val content: String?, val clientMessageId: String)

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val functions: FirebaseFunctions,
    private val conversationDao: ChatConversationDao,
    private val messageDao: ChatMessageDao,
    private val syncQueueDao: SyncQueueDao,
    private val syncScheduler: SyncScheduler,
) : ChatRepository {

    override suspend fun getOrCreateConversationForBooking(bookingId: String, customerId: String, workerId: String): Result<String> = runCatching {
        val result = functions.getHttpsCallable("getOrCreateConversation").call(mapOf("bookingId" to bookingId)).await()
        (result.data as Map<*, *>)["conversationId"] as String
    }

    override fun observeConversations(): Flow<List<ChatConversation>> =
        conversationDao.observeAll().map { entities ->
            entities.map { ChatConversation(it.id, it.counterpartName, it.counterpartAvatarUrl, it.lastMessageAt) }
        }

    override suspend fun refreshConversations(): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val snap = firestore.collection("chatConversations")
            .where(Filter.or(Filter.equalTo("customerId", uid), Filter.equalTo("workerId", uid)))
            .get().await()

        conversationDao.upsertAll(
            snap.documents.map { doc ->
                val isCustomer = doc.getString("customerId") == uid
                ChatConversationEntity(
                    id = doc.id,
                    counterpartName = (if (isCustomer) doc.getString("counterpartWorkerName") else doc.getString("counterpartCustomerName")) ?: "",
                    counterpartAvatarUrl = if (isCustomer) doc.getString("counterpartWorkerAvatarUrl") else doc.getString("counterpartCustomerAvatarUrl"),
                    lastMessageAt = doc.getTimestamp("lastMessageAt")?.toDate()?.time,
                )
            },
        )
    }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = callbackFlow {
        val uid = auth.currentUser?.uid
        val registration = firestore.collection("chatConversations").document(conversationId)
            .collection("messages").orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val entities = snap.documents.map { it.toEntity(conversationId) }
                    launch { messageDao.upsertAll(entities) }
                    trySend(entities.map { it.toDomain(uid) })
                }
            }
        awaitClose { registration.remove() }
    }

    override suspend fun refreshMessages(conversationId: String): Result<Unit> = Result.success(Unit) // covered by the snapshot listener above

    override suspend fun sendMessage(conversationId: String, type: MessageType, content: String?, mediaUrl: String?, latitude: Double?, longitude: Double?): Result<Unit> =
        runCatching {
            val uid = auth.currentUser?.uid ?: error("Not signed in")
            val clientMessageId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()

            messageDao.upsert(
                ChatMessageEntity(
                    clientMessageId, conversationId, uid, type.wireValue, content, mediaUrl, latitude, longitude,
                    clientMessageId, "sent", now, isPendingSync = true,
                ),
            )

            try {
                firestore.collection("chatConversations").document(conversationId)
                    .collection("messages").document(clientMessageId)
                    .set(
                        mapOf(
                            "senderId" to uid, "type" to type.wireValue, "content" to content, "mediaUrl" to mediaUrl,
                            "latitude" to latitude, "longitude" to longitude, "createdAt" to Timestamp.now(),
                        ),
                    ).await()
                firestore.collection("chatConversations").document(conversationId).update("lastMessageAt", Timestamp.now()).await()
                messageDao.upsert(
                    ChatMessageEntity(clientMessageId, conversationId, uid, type.wireValue, content, mediaUrl, latitude, longitude, clientMessageId, "sent", now, isPendingSync = false),
                )
            } catch (t: Throwable) {
                syncQueueDao.enqueue(
                    SyncQueueEntity(
                        entityType = "chat.send_message",
                        payloadJson = Json.encodeToString(PendingMessageDto.serializer(), PendingMessageDto(conversationId, uid, type.wireValue, content, clientMessageId)),
                        createdAt = now,
                    ),
                )
                syncScheduler.scheduleSync()
            }
        }
}

private fun com.google.firebase.firestore.DocumentSnapshot.toEntity(conversationId: String) = ChatMessageEntity(
    id = id, conversationId = conversationId, senderId = getString("senderId") ?: "",
    type = getString("type") ?: "text", content = getString("content"), mediaUrl = getString("mediaUrl"),
    latitude = getDouble("latitude"), longitude = getDouble("longitude"), clientMessageId = id,
    status = "sent", createdAt = getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(), isPendingSync = false,
)

private fun ChatMessageEntity.toDomain(currentUserId: String?) = ChatMessage(
    id, conversationId, senderId, MessageType.fromWireValue(type), content, mediaUrl, latitude, longitude,
    clientMessageId, createdAt, senderId == currentUserId, isPendingSync,
)
