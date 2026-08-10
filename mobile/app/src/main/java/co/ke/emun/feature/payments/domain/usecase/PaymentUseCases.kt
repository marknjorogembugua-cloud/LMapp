package co.ke.emun.feature.payments.domain.usecase

import co.ke.emun.feature.payments.domain.model.Transaction
import co.ke.emun.feature.payments.domain.repository.PaymentRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class InitiateStkPush @Inject constructor(
    private val repository: PaymentRepository,
) {
    suspend operator fun invoke(bookingId: String, amountCents: Int, phoneNumber: String, type: String = "full"): Result<String> {
        if (amountCents <= 0) return Result.failure(IllegalArgumentException("Amount must be greater than zero"))
        if (!Regex("^\\+254[17]\\d{8}$").matches(phoneNumber)) {
            return Result.failure(IllegalArgumentException("Enter a valid M-Pesa phone number"))
        }
        return repository.initiateStkPush(bookingId, amountCents, phoneNumber, type)
    }
}

class ObserveTransaction @Inject constructor(
    private val repository: PaymentRepository,
) {
    operator fun invoke(transactionId: String): Flow<Transaction> = repository.observeTransaction(transactionId)
}
