package co.ke.emun.feature.booking.domain.model

enum class BookingStatus {
    REQUESTED, COUNTERED, CONFIRMED, IN_PROGRESS, COMPLETED, REVIEWED, DECLINED, CANCELLED, DISPUTED;

    val wireValue: String get() = name.lowercase()

    companion object {
        fun fromWireValue(value: String): BookingStatus =
            entries.firstOrNull { it.wireValue == value } ?: REQUESTED
    }
}

data class Booking(
    val id: String,
    val customerId: String,
    val workerId: String,
    val status: BookingStatus,
    val scheduledAtEpochMillis: Long,
    val jobDescription: String,
    val addressText: String,
    val addressLat: Double?,
    val addressLng: Double?,
    val budgetCents: Int?,
    val agreedPriceCents: Int?,
    val specialInstructions: String?,
    val counterpartName: String,
    val counterpartAvatarUrl: String?,
    val counterpartPhone: String?,
    val isCustomerView: Boolean,
) {
    val canAccept get() = isCustomerView.not() && status == BookingStatus.REQUESTED
    val canDecline get() = isCustomerView.not() && status == BookingStatus.REQUESTED
    val canCounter get() = isCustomerView.not() && status == BookingStatus.REQUESTED
    val canAcceptCounter get() = isCustomerView && status == BookingStatus.COUNTERED
    val canStart get() = isCustomerView.not() && status == BookingStatus.CONFIRMED
    val canComplete get() = isCustomerView.not() && status == BookingStatus.IN_PROGRESS
    val canCancel get() = status in setOf(BookingStatus.REQUESTED, BookingStatus.COUNTERED, BookingStatus.CONFIRMED)
    val canReview get() = isCustomerView && status == BookingStatus.COMPLETED
    val canPay get() = isCustomerView && status in setOf(BookingStatus.CONFIRMED, BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED)
}
