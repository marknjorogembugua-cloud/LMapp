package co.ke.emun.feature.payments.data

import co.ke.emun.feature.payments.domain.model.Transaction
import co.ke.emun.feature.payments.domain.model.TransactionStatus
import co.ke.emun.feature.payments.domain.repository.PaymentRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.functions.functions
import io.github.jan_tennert.supabase.postgrest.postgrest
import io.github.jan_tennert.supabase.realtime.PostgresAction
import io.github.jan_tennert.supabase.realtime.channel
import io.github.jan_tennert.supabase.realtime.postgresChangeFlow
import io.github.jan_tennert.supabase.realtime.realtime
import io.ktor.client.call.body
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

// Same standing caveat as the other repositories on exact supabase-kt API
// shape — in particular `functions.invoke(...).body<T>()` for decoding an
// Edge Function's JSON response.
@Singleton
class PaymentRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
) : PaymentRepository {

    override suspend fun initiateStkPush(bookingId: String, amountCents: Int, phoneNumber: String, type: String): Result<String> =
        runCatching {
            val response = supabase.functions.invoke(
                function = "mpesa-stk-push",
                body = StkPushRequestDto(bookingId, amountCents, phoneNumber, type),
            )
            response.body<StkPushResponseDto>().transactionId
        }

    override fun observeTransaction(transactionId: String): Flow<Transaction> = callbackFlow {
        suspend fun fetchAndEmit() {
            runCatching {
                supabase.postgrest.from("transactions")
                    .select { filter { eq("id", transactionId) } }
                    .decodeSingle<TransactionRowDto>()
            }.getOrNull()?.let { trySend(it.toDomain()) }
        }

        fetchAndEmit()

        val channel = supabase.realtime.channel("transaction-$transactionId")
        val changeFlow = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
            table = "transactions"
            filter("id", io.github.jan_tennert.supabase.postgrest.query.FilterOperator.EQ, transactionId)
        }
        val job = changeFlow.onEach { fetchAndEmit() }.launchIn(this)
        channel.subscribe()

        awaitClose {
            job.cancel()
            launch { channel.unsubscribe() }
        }
    }
}

private fun TransactionRowDto.toDomain() = Transaction(
    id = id,
    status = TransactionStatus.fromWireValue(status),
    amountCents = amountCents,
    mpesaReceiptNumber = mpesaReceiptNumber,
    failureReason = failureReason,
)
