package co.ke.emun.feature.booking.data

import co.ke.emun.core.storage.dao.BookingDao
import co.ke.emun.core.storage.dao.SyncQueueDao
import co.ke.emun.core.storage.entity.BookingEntity
import co.ke.emun.core.storage.entity.SyncQueueEntity
import co.ke.emun.core.storage.sync.SyncScheduler
import co.ke.emun.feature.booking.domain.model.Booking
import co.ke.emun.feature.booking.domain.model.BookingStatus
import co.ke.emun.feature.booking.domain.repository.BookingRepository
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Filter
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class PendingBookingDto(
    val workerId: String, val customerId: String, val scheduledAtMillis: Long, val jobDescription: String,
    val addressText: String, val addressLat: Double?, val addressLng: Double?, val budgetCents: Int?, val specialInstructions: String?,
)

@Singleton
class BookingRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val functions: FirebaseFunctions,
    private val bookingDao: BookingDao,
    private val syncQueueDao: SyncQueueDao,
    private val syncScheduler: SyncScheduler,
) : BookingRepository {

    override fun observeBookings(): Flow<List<Booking>> = bookingDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun refresh(): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val snap = firestore.collection("bookings")
            .where(Filter.or(Filter.equalTo("customerId", uid), Filter.equalTo("workerId", uid)))
            .get().await()
        bookingDao.upsertAll(snap.documents.map { it.toEntity(uid) })
    }

    override fun observeBooking(bookingId: String): Flow<Booking?> = callbackFlow {
        val uid = auth.currentUser?.uid
        val registration = firestore.collection("bookings").document(bookingId)
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists() && uid != null) {
                    val entity = snap.toEntity(uid)
                    trySend(entity.toDomain())
                    // launch on this callbackFlow's own ProducerScope (cancelled
                    // together with the listener in awaitClose below) rather
                    // than GlobalScope, since the listener callback itself
                    // isn't a suspend context.
                    launch { bookingDao.upsert(entity) }
                }
            }
        awaitClose { registration.remove() }
    }

    override suspend fun createBooking(
        workerId: String, scheduledAtEpochMillis: Long, jobDescription: String, addressText: String,
        addressLat: Double?, addressLng: Double?, budgetCents: Int?, specialInstructions: String?,
    ): Result<String> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val payload = mapOf(
            "customerId" to uid, "workerId" to workerId, "status" to "requested",
            "scheduledAt" to Timestamp(scheduledAtEpochMillis / 1000, 0),
            "jobDescription" to jobDescription, "addressText" to addressText,
            "addressLat" to addressLat, "addressLng" to addressLng,
            "budgetCents" to budgetCents, "specialInstructions" to specialInstructions,
            "createdAt" to Timestamp.now(), "updatedAt" to Timestamp.now(),
        )
        try {
            firestore.collection("bookings").add(payload).await().id
        } catch (t: Throwable) {
            syncQueueDao.enqueue(
                SyncQueueEntity(
                    entityType = "booking.create",
                    payloadJson = Json.encodeToString(
                        PendingBookingDto.serializer(),
                        PendingBookingDto(workerId, uid, scheduledAtEpochMillis, jobDescription, addressText, addressLat, addressLng, budgetCents, specialInstructions),
                    ),
                    createdAt = System.currentTimeMillis(),
                ),
            )
            syncScheduler.scheduleSync()
            throw BookingQueuedOfflineException(t)
        }
    }

    override suspend fun accept(bookingId: String) = transition(bookingId, BookingStatus.CONFIRMED, null)
    override suspend fun decline(bookingId: String, reason: String?) = transition(bookingId, BookingStatus.DECLINED, reason)
    override suspend fun start(bookingId: String) = transition(bookingId, BookingStatus.IN_PROGRESS, null)
    override suspend fun complete(bookingId: String) = transition(bookingId, BookingStatus.COMPLETED, null)
    override suspend fun cancel(bookingId: String, reason: String?) = transition(bookingId, BookingStatus.CANCELLED, reason)

    private suspend fun transition(bookingId: String, newStatus: BookingStatus, reason: String?): Result<Unit> = runCatching {
        functions.getHttpsCallable("transitionBooking")
            .call(mapOf("bookingId" to bookingId, "newStatus" to newStatus.wireValue, "reason" to reason))
            .await()
        Unit
    }

    override suspend fun counter(bookingId: String, priceCents: Int, scheduledAtEpochMillis: Long?): Result<Unit> = runCatching {
        functions.getHttpsCallable("counterBooking")
            .call(mapOf("bookingId" to bookingId, "priceCents" to priceCents, "scheduledAt" to scheduledAtEpochMillis?.let { java.time.Instant.ofEpochMilli(it).toString() }))
            .await()
        Unit
    }

    override suspend fun acceptCounter(bookingId: String): Result<Unit> = runCatching {
        functions.getHttpsCallable("acceptCounter").call(mapOf("bookingId" to bookingId)).await()
        Unit
    }
}

class BookingQueuedOfflineException(cause: Throwable) : Exception("No connection — your booking request will be sent once you're back online.", cause)

private fun DocumentSnapshot.toEntity(currentUserId: String): BookingEntity {
    val customerId = getString("customerId") ?: ""
    val workerId = getString("workerId") ?: ""
    val isCustomer = customerId == currentUserId
    return BookingEntity(
        id = id, customerId = customerId, workerId = workerId, categoryId = getString("categoryId"),
        status = getString("status") ?: "requested",
        scheduledAt = getTimestamp("scheduledAt")?.toDate()?.time ?: 0L,
        jobDescription = getString("jobDescription") ?: "", addressText = getString("addressText") ?: "",
        addressLat = getDouble("addressLat"), addressLng = getDouble("addressLng"),
        budgetCents = getLong("budgetCents")?.toInt(), agreedPriceCents = getLong("agreedPriceCents")?.toInt(),
        specialInstructions = getString("specialInstructions"),
        counterpartName = (if (isCustomer) getString("counterpartWorkerName") else getString("counterpartCustomerName")) ?: "",
        counterpartAvatarUrl = if (isCustomer) getString("counterpartWorkerAvatarUrl") else getString("counterpartCustomerAvatarUrl"),
        counterpartPhone = if (isCustomer) getString("counterpartWorkerPhone") else null,
        isCustomerView = isCustomer,
        updatedAt = getTimestamp("updatedAt")?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

private fun BookingEntity.toDomain() = Booking(
    id = id, customerId = customerId, workerId = workerId, status = BookingStatus.fromWireValue(status),
    scheduledAtEpochMillis = scheduledAt, jobDescription = jobDescription, addressText = addressText,
    addressLat = addressLat, addressLng = addressLng, budgetCents = budgetCents, agreedPriceCents = agreedPriceCents,
    specialInstructions = specialInstructions, counterpartName = counterpartName, counterpartAvatarUrl = counterpartAvatarUrl,
    counterpartPhone = counterpartPhone, isCustomerView = isCustomerView,
)
