package co.ke.emun.feature.booking.data

import co.ke.emun.core.storage.sync.SyncQueueHandler
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.postgrest.postgrest
import kotlinx.serialization.json.Json
import javax.inject.Inject

class BookingSyncHandler @Inject constructor(
    private val supabase: SupabaseClient,
) : SyncQueueHandler {

    override val entityType = "booking.create"

    override suspend fun process(payloadJson: String) {
        val dto = Json.decodeFromString(InsertBookingDto.serializer(), payloadJson)
        supabase.postgrest.from("bookings").insert(dto)
    }
}
