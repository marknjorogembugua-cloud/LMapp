package co.ke.emun.feature.auth.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.feature.auth.data.AuthRepositoryImpl.Companion.AUTO_VERIFIED_SENTINEL
import co.ke.emun.feature.auth.domain.model.UserRole
import co.ke.emun.feature.auth.domain.usecase.CompleteSignup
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
    private val completeSignup: CompleteSignup,
) : ViewModel() {

    val phoneNumber: String = checkNotNull(savedStateHandle["phoneNumber"])
    private val verificationId: String = checkNotNull(savedStateHandle["verificationId"])
    private val role: UserRole = UserRole.fromWireValue(checkNotNull(savedStateHandle["role"]))
    private val fullName: String = checkNotNull(savedStateHandle["fullName"])

    private val _uiState = MutableStateFlow(OtpVerifyUiState())
    val uiState: StateFlow<OtpVerifyUiState> = _uiState

    private val _events = Channel<OtpVerifyEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        // Android auto-retrieved the code without the user typing it (see
        // AuthRepositoryImpl.requestPhoneOtp's onVerificationCompleted) —
        // there's no code to enter, so finish signup immediately. This can't
        // happen in practice since verificationId is what gets us here, but
        // is handled defensively in case a future change routes it through.
        if (verificationId == AUTO_VERIFIED_SENTINEL) onSubmit()
    }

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
            verifyPhoneOtp(verificationId, state.code)
                .mapCatching { completeSignup(role, fullName).getOrThrow() }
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
