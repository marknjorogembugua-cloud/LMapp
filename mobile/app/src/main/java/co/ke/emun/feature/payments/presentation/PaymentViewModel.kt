package co.ke.emun.feature.payments.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.feature.auth.domain.model.AuthSessionState
import co.ke.emun.feature.auth.domain.usecase.ObserveAuthSession
import co.ke.emun.feature.booking.domain.usecase.ObserveBooking
import co.ke.emun.feature.payments.domain.model.Transaction
import co.ke.emun.feature.payments.domain.usecase.InitiateStkPush
import co.ke.emun.feature.payments.domain.usecase.ObserveTransaction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PaymentUiState(
    val amountCents: Int = 0,
    val phoneNumber: String = "",
    val isSubmitting: Boolean = false,
    val transaction: Transaction? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class PaymentViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val observeBooking: ObserveBooking,
    private val observeAuthSession: ObserveAuthSession,
    private val initiateStkPush: InitiateStkPush,
    private val observeTransaction: ObserveTransaction,
) : ViewModel() {

    val bookingId: String = checkNotNull(savedStateHandle["bookingId"])

    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState: StateFlow<PaymentUiState> = _uiState

    init {
        viewModelScope.launch {
            val booking = observeBooking(bookingId).first()
            val session = observeAuthSession().first()
            _uiState.value = _uiState.value.copy(
                amountCents = booking?.agreedPriceCents ?: booking?.budgetCents ?: 0,
                phoneNumber = (session as? AuthSessionState.SignedIn)?.session?.phoneNumber.orEmpty(),
            )
        }
    }

    fun onPhoneNumberChanged(value: String) {
        _uiState.value = _uiState.value.copy(phoneNumber = value, errorMessage = null)
    }

    fun onPay() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.value = state.copy(isSubmitting = true, errorMessage = null)
            initiateStkPush(bookingId, state.amountCents, state.phoneNumber)
                .onSuccess { transactionId ->
                    _uiState.value = _uiState.value.copy(isSubmitting = false)
                    observeTransaction(transactionId).collect { txn ->
                        _uiState.value = _uiState.value.copy(transaction = txn)
                    }
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(isSubmitting = false, errorMessage = error.message)
                }
        }
    }
}
