package co.ke.emun.feature.auth.presentation

import android.app.Activity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.feature.auth.domain.model.UserRole
import co.ke.emun.feature.auth.domain.usecase.RequestPhoneOtp
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PhoneEntryUiState(
    val fullName: String = "",
    val phoneNumber: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
)

sealed interface PhoneEntryEvent {
    data class OtpRequested(val verificationId: String, val phoneNumber: String, val fullName: String, val role: UserRole) : PhoneEntryEvent
}

@HiltViewModel
class PhoneEntryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val requestPhoneOtp: RequestPhoneOtp,
) : ViewModel() {

    val role: UserRole = UserRole.fromWireValue(checkNotNull(savedStateHandle["role"]))

    private val _uiState = MutableStateFlow(PhoneEntryUiState())
    val uiState: StateFlow<PhoneEntryUiState> = _uiState

    private val _events = Channel<PhoneEntryEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onFullNameChanged(value: String) {
        _uiState.value = _uiState.value.copy(fullName = value, errorMessage = null)
    }

    fun onPhoneNumberChanged(value: String) {
        _uiState.value = _uiState.value.copy(phoneNumber = value, errorMessage = null)
    }

    fun onSubmit(activity: Activity) {
        val state = _uiState.value
        if (state.isSubmitting) return
        if (state.fullName.isBlank()) {
            _uiState.value = state.copy(errorMessage = "Enter your name")
            return
        }

        viewModelScope.launch {
            _uiState.value = state.copy(isSubmitting = true, errorMessage = null)
            val normalizedPhone = normalizeToE164(state.phoneNumber)
            requestPhoneOtp(activity, normalizedPhone)
                .onSuccess { verificationId ->
                    _uiState.value = _uiState.value.copy(isSubmitting = false)
                    _events.send(PhoneEntryEvent.OtpRequested(verificationId, normalizedPhone, state.fullName.trim(), role))
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        errorMessage = error.message ?: "Something went wrong",
                    )
                }
        }
    }

    /** Accepts local `07XXXXXXXX` entry (how most users will type it) as well as `+254...`. */
    private fun normalizeToE164(raw: String): String {
        val digitsOnly = raw.filter { it.isDigit() }
        return when {
            raw.startsWith("+254") -> raw
            digitsOnly.startsWith("254") -> "+$digitsOnly"
            digitsOnly.startsWith("0") -> "+254${digitsOnly.drop(1)}"
            else -> "+254$digitsOnly"
        }
    }
}
