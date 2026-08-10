package co.ke.emun.feature.payments.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.ke.emun.core.util.centsToKesLabel
import co.ke.emun.feature.payments.domain.model.TransactionStatus

@Composable
fun PaymentScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PaymentViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val transaction = uiState.transaction

    LaunchedEffect(transaction?.status) {
        if (transaction?.status == TransactionStatus.SUCCESS) {
            kotlinx.coroutines.delay(1500)
            onDone()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = "Pay ${uiState.amountCents.centsToKesLabel()}", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "You'll get an M-Pesa prompt on your phone to enter your PIN.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        when (transaction?.status) {
            TransactionStatus.SUCCESS -> {
                Text("Payment received ✓", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                transaction.mpesaReceiptNumber?.let { Text("Receipt: $it") }
            }
            TransactionStatus.FAILED -> {
                Text(
                    transaction.failureReason ?: "Payment failed. Please try again.",
                    color = MaterialTheme.colorScheme.error,
                )
            }
            TransactionStatus.PENDING -> {
                CircularProgressIndicator()
                Text("Waiting for confirmation…")
            }
            else -> {
                OutlinedTextField(
                    value = uiState.phoneNumber,
                    onValueChange = viewModel::onPhoneNumberChanged,
                    label = { Text("M-Pesa phone number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )

                uiState.errorMessage?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = viewModel::onPay,
                    enabled = !uiState.isSubmitting && uiState.phoneNumber.isNotBlank() && uiState.amountCents > 0,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    if (uiState.isSubmitting) CircularProgressIndicator(modifier = Modifier.height(20.dp)) else Text("Pay with M-Pesa")
                }
            }
        }
    }
}
