package co.ke.emun.feature.booking.data

import co.ke.emun.core.storage.dao.BookingDao
import co.ke.emun.core.storage.dao.SyncQueueDao
import co.ke.emun.core.storage.entity.BookingEntity
import co.ke.emun.core.storage.entity.SyncQueueEntity
import co.ke.emun.core.storage.sync.SyncScheduler
import co.ke.emun.feature.booking.domain.model.Booking
import co.ke.emun.feature.booking.domain.model.BookingStatus
import co.ke.emun.feature.booking.domain.repository.BookingRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.auth.auth
import io.github.jan_tennert.supabase.postgrest.postgrest
import io.github.jan_tennert.supabase.postgrest.query.Columns
import io.github.jan_tennert.supabase.postgrest.query.Order
import io.github.jan_tennert.supabase.realtime.PostgresAction
import io.github.jan_tennert.supabase.realtime.channel
import io.github.jan_tennert.supabase.realtime.postgresChangeFlow
import io.github.jan_tennert.supabase.realtime.realtime
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

private const val SELECT_COLUMNS =
    "id, customer_id, worker_id, status, scheduled_at, job_description, address_text, address_lat, address_lng, " +
        "budget_cents, agreed_price_cents, special_instructions, updated_at, " +
        "users!bookings_customer_id_fkey(full_name, avatar_url, phone_number), " +
        "worker_profiles!bookings_worker_id_fkey(users(full_name, avatar_url, phone_number))"

// NOTE (see feature/auth/data/AuthRepositoryImpl.kt's header note for the
// standing caveat on supabase-kt API surface): the exact realtime builder
// shape here (`channel().postgresChangeFlow<PostgresAction.Update>`,
// `.subscribe()`) is the pattern documented for supabase-kt 2.x at the time
// of writing — verify against the resolved version.
@Singleton
class BookingRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
    private val bookingDao: BookingDao,
    private val syncQueueDao: SyncQueueDao,
    private val syncScheduler: SyncScheduler,
) : BookingRepository {

    override fun observeBookings(): Flow<List<Booking>> =
        bookingDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun refresh(): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")

        val rows = supabase.postgrest.from("bookings")
            .select(columns = Columns.raw(SELECT_COLUMNS)) {
                filter { or { eq("customer_id", userId); eq("worker_id", userId) } }
                order("updated_at", Order.DESCENDING)
            }
            .decodeList<BookingRowDto>()

        bookingDao.upsertAll(rows.map { it.toEntity(userId) })
    }

    override fun observeBooking(bookingId: String): Flow<Booking?> = callbackFlow {
        suspend fun fetchAndEmit() {
            val userId = supabase.auth.currentUserOrNull()?.id
            val row = runCatching {
                supabase.postgrest.from("bookings")
                    .select(columns = Columns.raw(SELECT_COLUMNS)) { filter { eq("id", bookingId) } }
                    .decodeSingle<BookingRowDto>()
            }.getOrNull()
            if (row != null && userId != null) {
                val entity = row.toEntity(userId)
                bookingDao.upsert(entity)
                trySend(entity.toDomain())
            }
        }

        fetchAndEmit()

        val channel = supabase.realtime.channel("booking-$bookingId")
        val changeFlow = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
            table = "bookings"
            filter("id", io.github.jan_tennert.supabase.postgrest.query.FilterOperator.EQ, bookingId)
        }
        val job = changeFlow.onEach { fetchAndEmit() }.launchIn(this)
        channel.subscribe()

        awaitClose {
            job.cancel()
            launch { channel.unsubscribe() }
        }
    }

    override suspend fun createBooking(
        workerId: String,
        scheduledAtEpochMillis: Long,
        jobDescription: String,
        addressText: String,
        addressLat: Double?,
        addressLng: Double?,
        budgetCents: Int?,
        specialInstructions: String?,
    ): Result<String> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        val payload = InsertBookingDto(
            customerId = userId,
            workerId = workerId,
            scheduledAt = Instant.ofEpochMilli(scheduledAtEpochMillis).toString(),
            jobDescription = jobDescription,
            addressText = addressText,
            addressLat = addressLat,
            addressLng = addressLng,
            budgetCents = budgetCents,
            specialInstructions = specialInstructions,
        )

        try {
            val inserted = supabase.postgrest.from("bookings").insert(payload) { select() }
                .decodeSingle<InsertedBookingIdDto>()
            inserted.id
        } catch (t: Throwable) {
            // Offline (or otherwise unreachable): queue for SyncWorker rather
            // than losing the request — see docs/PRD.md FR "offline-friendly".
            // There's no local booking id to hand back yet, so the caller
            // (BookingCreateViewModel) surfaces "queued" rather than
            // navigating to a detail screen that doesn't exist yet.
            syncQueueDao.enqueue(
                SyncQueueEntity(
                    entityType = "booking.create",
                    payloadJson = kotlinx.serialization.json.Json.encodeToString(InsertBookingDto.serializer(), payload),
                    createdAt = System.currentTimeMillis(),
                ),
            )
            syncScheduler.scheduleSync()
            throw BookingQueuedOfflineException(t)
        }
    }

    override suspend fun accept(bookingId: String): Result<Unit> = transition(bookingId, BookingStatus.CONFIRMED, null)
    override suspend fun decline(bookingId: String, reason: String?): Result<Unit> = transition(bookingId, BookingStatus.DECLINED, reason)
    override suspend fun start(bookingId: String): Result<Unit> = transition(bookingId, BookingStatus.IN_PROGRESS, null)
    override suspend fun complete(bookingId: String): Result<Unit> = transition(bookingId, BookingStatus.COMPLETED, null)
    override suspend fun cancel(bookingId: String, reason: String?): Result<Unit> = transition(bookingId, BookingStatus.CANCELLED, reason)

    private suspend fun transition(bookingId: String, newStatus: BookingStatus, reason: String?): Result<Unit> = runCatching {
        supabase.postgrest.rpc(
            "transition_booking",
            buildJsonObject {
                put("p_booking_id", bookingId)
                put("p_new_status", newStatus.wireValue)
                put("p_reason", reason?.let { JsonPrimitive(it) } ?: kotlinx.serialization.json.JsonNull)
            },
        )
        Unit
    }

    override suspend fun counter(bookingId: String, priceCents: Int, scheduledAtEpochMillis: Long?): Result<Unit> = runCatching {
        supabase.postgrest.rpc(
            "counter_booking",
            buildJsonObject {
                put("p_booking_id", bookingId)
                put("p_price_cents", priceCents)
                put(
                    "p_scheduled_at",
                    scheduledAtEpochMillis?.let { JsonPrimitive(Instant.ofEpochMilli(it).toString()) }
                        ?: kotlinx.serialization.json.JsonNull,
                )
            },
        )
        Unit
    }

    override suspend fun acceptCounter(bookingId: String): Result<Unit> = runCatching {
        supabase.postgrest.rpc("accept_counter", buildJsonObject { put("p_booking_id", bookingId) })
        Unit
    }

    private fun BookingRowDto.toEntity(currentUserId: String): BookingEntity {
        val isCustomer = customerId == currentUserId
        val counterpartUser = if (isCustomer) workerProfile?.users else customerUser
        return BookingEntity(
            id = id,
            customerId = customerId,
            workerId = workerId,
            categoryId = null,
            status = status,
            scheduledAt = Instant.parse(scheduledAt).toEpochMilli(),
            jobDescription = jobDescription,
            addressText = addressText,
            addressLat = addressLat,
            addressLng = addressLng,
            budgetCents = budgetCents,
            agreedPriceCents = agreedPriceCents,
            specialInstructions = specialInstructions,
            counterpartName = counterpartUser?.fullName ?: "",
            counterpartAvatarUrl = counterpartUser?.avatarUrl,
            counterpartPhone = counterpartUser?.phoneNumber,
            isCustomerView = isCustomer,
            updatedAt = Instant.parse(updatedAt).toEpochMilli(),
        )
    }
}

class BookingQueuedOfflineException(cause: Throwable) : Exception("No connection — your booking request will be sent once you're back online.", cause)

private fun BookingEntity.toDomain() = Booking(
    id = id,
    customerId = customerId,
    workerId = workerId,
    status = BookingStatus.fromWireValue(status),
    scheduledAtEpochMillis = scheduledAt,
    jobDescription = jobDescription,
    addressText = addressText,
    addressLat = addressLat,
    addressLng = addressLng,
    budgetCents = budgetCents,
    agreedPriceCents = agreedPriceCents,
    specialInstructions = specialInstructions,
    counterpartName = counterpartName,
    counterpartAvatarUrl = counterpartAvatarUrl,
    counterpartPhone = counterpartPhone,
    isCustomerView = isCustomerView,
)
