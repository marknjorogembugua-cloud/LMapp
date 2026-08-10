package co.ke.emun.feature.booking.domain.usecase

import co.ke.emun.feature.booking.domain.model.Booking
import co.ke.emun.feature.booking.domain.repository.BookingRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

// Grouped in one file (rather than one-class-per-file like other features)
// since every one of these is a single-line pass-through to the repository —
// the real logic (transition legality, offline queueing) lives server-side
// in transition_booking() and in BookingRepositoryImpl, not here.

class ObserveBookings @Inject constructor(private val repository: BookingRepository) {
    operator fun invoke(): Flow<List<Booking>> = repository.observeBookings()
    suspend fun refresh(): Result<Unit> = repository.refresh()
}

class ObserveBooking @Inject constructor(private val repository: BookingRepository) {
    operator fun invoke(bookingId: String): Flow<Booking?> = repository.observeBooking(bookingId)
}

class CreateBooking @Inject constructor(private val repository: BookingRepository) {
    suspend operator fun invoke(
        workerId: String,
        scheduledAtEpochMillis: Long,
        jobDescription: String,
        addressText: String,
        addressLat: Double?,
        addressLng: Double?,
        budgetCents: Int?,
        specialInstructions: String?,
    ): Result<String> {
        if (jobDescription.isBlank()) return Result.failure(IllegalArgumentException("Describe the job"))
        if (addressText.isBlank()) return Result.failure(IllegalArgumentException("Enter an address"))
        if (scheduledAtEpochMillis < System.currentTimeMillis()) {
            return Result.failure(IllegalArgumentException("Choose a date/time in the future"))
        }
        return repository.createBooking(
            workerId, scheduledAtEpochMillis, jobDescription.trim(), addressText.trim(),
            addressLat, addressLng, budgetCents, specialInstructions?.trim()?.ifBlank { null },
        )
    }
}

class RespondToBooking @Inject constructor(private val repository: BookingRepository) {
    suspend fun accept(bookingId: String): Result<Unit> = repository.accept(bookingId)
    suspend fun decline(bookingId: String, reason: String?): Result<Unit> = repository.decline(bookingId, reason)
    suspend fun counter(bookingId: String, priceCents: Int, scheduledAtEpochMillis: Long?): Result<Unit> {
        if (priceCents <= 0) return Result.failure(IllegalArgumentException("Counter-offer must be greater than zero"))
        return repository.counter(bookingId, priceCents, scheduledAtEpochMillis)
    }
    suspend fun acceptCounter(bookingId: String): Result<Unit> = repository.acceptCounter(bookingId)
    suspend fun start(bookingId: String): Result<Unit> = repository.start(bookingId)
    suspend fun complete(bookingId: String): Result<Unit> = repository.complete(bookingId)
    suspend fun cancel(bookingId: String, reason: String?): Result<Unit> = repository.cancel(bookingId, reason)
}
