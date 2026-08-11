package co.ke.emun.feature.payments.data

import co.ke.emun.feature.payments.domain.model.Transaction
import co.ke.emun.feature.payments.domain.model.TransactionStatus
import co.ke.emun.feature.payments.domain.repository.PaymentRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PaymentRepositoryImpl @Inject constructor(
    private val functions: FirebaseFunctions,
    private val firestore: FirebaseFirestore,
) : PaymentRepository {

    override suspend fun initiateStkPush(bookingId: String, amountCents: Int, phoneNumber: String, type: String): Result<String> = runCatching {
        val result = functions.getHttpsCallable("mpesaStkPush")
            .call(mapOf("bookingId" to bookingId, "amount" to amountCents, "phoneNumber" to phoneNumber, "type" to type))
            .await()
        (result.data as Map<*, *>)["transactionId"] as String
    }

    override fun observeTransaction(transactionId: String): Flow<Transaction> = callbackFlow {
        val registration = firestore.collection("transactions").document(transactionId)
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    trySend(
                        Transaction(
                            id = snap.id,
                            status = TransactionStatus.fromWireValue(snap.getString("status") ?: "pending"),
                            amountCents = (snap.getLong("amountCents") ?: 0).toInt(),
                            mpesaReceiptNumber = snap.getString("mpesaReceiptNumber"),
                            failureReason = snap.getString("failureReason"),
                        ),
                    )
                }
            }
        awaitClose { registration.remove() }
    }
}
