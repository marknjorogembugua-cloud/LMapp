package co.ke.emun.core.storage.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Local cache mirror of `public.bookings` — see docs/DATABASE_SCHEMA.md. */
@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val workerId: String,
    val categoryId: String?,
    val status: String,
    val scheduledAt: Long,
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
    val updatedAt: Long,
)
