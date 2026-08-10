package co.ke.emun.feature.payments.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StkPushRequestDto(
    val bookingId: String,
    val amount: Int,
    val phoneNumber: String,
    val type: String,
)

@Serializable
data class StkPushResponseDto(val transactionId: String)

@Serializable
data class TransactionRowDto(
    val id: String,
    val status: String,
    @SerialName("amount_cents") val amountCents: Int,
    @SerialName("mpesa_receipt_number") val mpesaReceiptNumber: String? = null,
    @SerialName("failure_reason") val failureReason: String? = null,
)
