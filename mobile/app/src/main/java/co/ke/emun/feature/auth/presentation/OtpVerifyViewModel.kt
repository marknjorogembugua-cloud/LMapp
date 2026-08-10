package co.ke.emun.feature.auth.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.feature.auth.domain.usecase.VerifyPhoneOtp
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OtpVerifyUiState(
    val code: String = "",
    val isVerifying: Boolean = false,
    val errorMessage: String? = null,
)

sealed interface OtpVerifyEvent {
    data object Verified : OtpVerifyEvent
}

@HiltViewModel
class OtpVerifyViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val verifyPhoneOtp: VerifyPhoneOtp,
) : ViewModel() {

    val phoneNumber: String = checkNotNull(savedStateHandle["phoneNumber"])

    private val _uiState = MutableStateFlow(OtpVerifyUiState())
    val uiState: StateFlow<OtpVerifyUiState> = _uiState

    private val _events = Channel<OtpVerifyEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onCodeChanged(value: String) {
        if (value.length <= 6 && value.all { it.isDigit() }) {
            _uiState.value = _uiState.value.copy(code = value, errorMessage = null)
        }
    }

    fun onSubmit() {
        val state = _uiState.value
        if (state.isVerifying) return

        viewModelScope.launch {
            _uiState.value = state.copy(isVerifying = true, errorMessage = null)
            verifyPhoneOtp(phoneNumber, state.code)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isVerifying = false)
                    _events.send(OtpVerifyEvent.Verified)
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isVerifying = false,
                        errorMessage = error.message ?: "Incorrect code, please try again",
                    )
                }
        }
    }
}
