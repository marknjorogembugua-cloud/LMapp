package co.ke.emun.feature.chat.data

import co.ke.emun.core.storage.sync.SyncQueueHandler
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.postgrest.postgrest
import kotlinx.serialization.json.Json
import javax.inject.Inject

class ChatSyncHandler @Inject constructor(
    private val supabase: SupabaseClient,
) : SyncQueueHandler {

    override val entityType = "chat.send_message"

    override suspend fun process(payloadJson: String) {
        val dto = Json.decodeFromString(InsertMessageDto.serializer(), payloadJson)
        try {
            supabase.postgrest.from("chat_messages").insert(dto)
        } catch (t: Throwable) {
            // unique(conversation_id, client_message_id): if this message
            // actually made it through before a connection drop (sendMessage's
            // catch block can't tell network-timeout from server-error), the
            // retry conflicts harmlessly here instead of duplicating — that
            // specific case is fine to swallow. Anything else is a genuine
            // failure and must propagate so SyncWorker retries instead of
            // silently dropping the message.
            val isDuplicate = t.message?.let { "duplicate" in it.lowercase() || "23505" in it } == true
            if (!isDuplicate) throw t
        }
    }
}
