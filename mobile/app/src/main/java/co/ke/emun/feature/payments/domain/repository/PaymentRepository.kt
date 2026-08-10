package co.ke.emun.feature.payments.domain.repository

import co.ke.emun.feature.payments.domain.model.Transaction
import kotlinx.coroutines.flow.Flow

interface PaymentRepository {
    /** Calls the mpesa-stk-push Edge Function — see docs/API_SPEC.md §4.1.
     * Returns the transaction id to observe, not a payment outcome (the
     * outcome arrives asynchronously via the Daraja callback). */
    suspend fun initiateStkPush(bookingId: String, amountCents: Int, phoneNumber: String, type: String): Result<String>

    /** Realtime-backed: reflects the mpesa-callback Edge Function's write
     * the moment it lands — see docs/ARCHITECTURE.md §3.5. */
    fun observeTransaction(transactionId: String): Flow<Transaction>
}
