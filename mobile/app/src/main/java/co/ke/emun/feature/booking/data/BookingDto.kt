package co.ke.emun.feature.booking.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BookingUserRefDto(
    @SerialName("full_name") val fullName: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("phone_number") val phoneNumber: String? = null,
)

@Serializable
data class BookingWorkerRefDto(val users: BookingUserRefDto? = null)

// Column list mirrors bookings + the two counterpart-lookup embeds — see
// BookingRepositoryImpl.SELECT_COLUMNS. FK hint names
// (bookings_customer_id_fkey / bookings_worker_id_fkey) are Postgres's
// default auto-generated constraint names for an inline `references(...)`
// column, matching backend/supabase/migrations/0003_bookings.sql.
@Serializable
data class BookingRowDto(
    val id: String,
    @SerialName("customer_id") val customerId: String,
    @SerialName("worker_id") val workerId: String,
    val status: String,
    @SerialName("scheduled_at") val scheduledAt: String,
    @SerialName("job_description") val jobDescription: String,
    @SerialName("address_text") val addressText: String,
    @SerialName("address_lat") val addressLat: Double? = null,
    @SerialName("address_lng") val addressLng: Double? = null,
    @SerialName("budget_cents") val budgetCents: Int? = null,
    @SerialName("agreed_price_cents") val agreedPriceCents: Int? = null,
    @SerialName("special_instructions") val specialInstructions: String? = null,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("users") val customerUser: BookingUserRefDto? = null,
    @SerialName("worker_profiles") val workerProfile: BookingWorkerRefDto? = null,
)

@Serializable
data class InsertBookingDto(
    @SerialName("customer_id") val customerId: String,
    @SerialName("worker_id") val workerId: String,
    @SerialName("scheduled_at") val scheduledAt: String,
    @SerialName("job_description") val jobDescription: String,
    @SerialName("address_text") val addressText: String,
    @SerialName("address_lat") val addressLat: Double?,
    @SerialName("address_lng") val addressLng: Double?,
    @SerialName("budget_cents") val budgetCents: Int?,
    @SerialName("special_instructions") val specialInstructions: String?,
)

@Serializable
data class InsertedBookingIdDto(val id: String)
