package co.ke.emun.feature.payments.domain.model

enum class TransactionStatus { PENDING, SUCCESS, FAILED, REFUNDED;
    companion object {
        fun fromWireValue(v: String) = entries.firstOrNull { it.name.lowercase() == v } ?: PENDING
    }
}

data class Transaction(
    val id: String,
    val status: TransactionStatus,
    val amountCents: Int,
    val mpesaReceiptNumber: String?,
    val failureReason: String?,
)
