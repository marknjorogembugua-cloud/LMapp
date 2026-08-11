package co.ke.emun.feature.booking.data

import co.ke.emun.core.storage.sync.SyncQueueHandler
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json
import javax.inject.Inject

class BookingSyncHandler @Inject constructor(
    private val firestore: FirebaseFirestore,
) : SyncQueueHandler {

    override val entityType = "booking.create"

    override suspend fun process(payloadJson: String) {
        val dto = Json.decodeFromString(PendingBookingDto.serializer(), payloadJson)
        firestore.collection("bookings").add(
            mapOf(
                "customerId" to dto.customerId, "workerId" to dto.workerId, "status" to "requested",
                "scheduledAt" to Timestamp(dto.scheduledAtMillis / 1000, 0),
                "jobDescription" to dto.jobDescription, "addressText" to dto.addressText,
                "addressLat" to dto.addressLat, "addressLng" to dto.addressLng,
                "budgetCents" to dto.budgetCents, "specialInstructions" to dto.specialInstructions,
                "createdAt" to Timestamp.now(), "updatedAt" to Timestamp.now(),
            ),
        ).await()
    }
}
