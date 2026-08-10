package co.ke.emun.feature.booking.domain.repository

import co.ke.emun.feature.booking.domain.model.Booking
import kotlinx.coroutines.flow.Flow

interface BookingRepository {
    fun observeBookings(): Flow<List<Booking>>
    suspend fun refresh(): Result<Unit>

    /** Combines an initial REST fetch with a Supabase Realtime subscription
     * on this row (see docs/ARCHITECTURE.md §3.4) — emits again on every
     * remote status change without the screen polling. */
    fun observeBooking(bookingId: String): Flow<Booking?>

    suspend fun createBooking(
        workerId: String,
        scheduledAtEpochMillis: Long,
        jobDescription: String,
        addressText: String,
        addressLat: Double?,
        addressLng: Double?,
        budgetCents: Int?,
        specialInstructions: String?,
    ): Result<String>

    suspend fun accept(bookingId: String): Result<Unit>
    suspend fun decline(bookingId: String, reason: String?): Result<Unit>
    suspend fun counter(bookingId: String, priceCents: Int, scheduledAtEpochMillis: Long?): Result<Unit>
    suspend fun acceptCounter(bookingId: String): Result<Unit>
    suspend fun start(bookingId: String): Result<Unit>
    suspend fun complete(bookingId: String): Result<Unit>
    suspend fun cancel(bookingId: String, reason: String?): Result<Unit>
}
