package co.ke.emun.feature.chat.data

import co.ke.emun.core.storage.sync.SyncQueueHandler
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json
import javax.inject.Inject

class ChatSyncHandler @Inject constructor(
    private val firestore: FirebaseFirestore,
) : SyncQueueHandler {

    override val entityType = "chat.send_message"

    override suspend fun process(payloadJson: String) {
        val dto = Json.decodeFromString(PendingMessageDto.serializer(), payloadJson)
        // The message document ID is the client message ID (see
        // docs/DATABASE_SCHEMA.md chatConversations.messages) — a retried
        // set() on the same ID is a harmless overwrite, not a duplicate.
        firestore.collection("chatConversations").document(dto.conversationId)
            .collection("messages").document(dto.clientMessageId)
            .set(mapOf("senderId" to dto.senderId, "type" to dto.type, "content" to dto.content, "createdAt" to Timestamp.now()))
            .await()
    }
}
