package co.ke.emun.feature.booking.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.feature.booking.data.BookingQueuedOfflineException
import co.ke.emun.feature.booking.domain.usecase.CreateBooking
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookingCreateUiState(
    val jobDescription: String = "",
    val addressText: String = "",
    val budget: String = "",
    val specialInstructions: String = "",
    val scheduledAtEpochMillis: Long? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
)

sealed interface BookingCreateEvent {
    data class Created(val bookingId: String) : BookingCreateEvent
    data object Queued : BookingCreateEvent
}

@HiltViewModel
class BookingCreateViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val createBooking: CreateBooking,
) : ViewModel() {

    val workerId: String = checkNotNull(savedStateHandle["workerId"])

    private val _uiState = MutableStateFlow(BookingCreateUiState())
    val uiState: StateFlow<BookingCreateUiState> = _uiState

    private val _events = Channel<BookingCreateEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onFieldChanged(update: BookingCreateUiState.() -> BookingCreateUiState) {
        _uiState.value = _uiState.value.update().copy(errorMessage = null)
    }

    fun onSubmit() {
        val state = _uiState.value
        val scheduledAt = state.scheduledAtEpochMillis
        if (scheduledAt == null) {
            _uiState.value = state.copy(errorMessage = "Choose a date and time")
            return
        }

        viewModelScope.launch {
            _uiState.value = state.copy(isSubmitting = true, errorMessage = null)
            createBooking(
                workerId = workerId,
                scheduledAtEpochMillis = scheduledAt,
                jobDescription = state.jobDescription,
                addressText = state.addressText,
                addressLat = null,
                addressLng = null,
                budgetCents = state.budget.toIntOrNull()?.times(100),
                specialInstructions = state.specialInstructions,
            )
                .onSuccess { bookingId ->
                    _uiState.value = _uiState.value.copy(isSubmitting = false)
                    _events.send(BookingCreateEvent.Created(bookingId))
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(isSubmitting = false)
                    if (error is BookingQueuedOfflineException) {
                        _events.send(BookingCreateEvent.Queued)
                    } else {
                        _uiState.value = _uiState.value.copy(errorMessage = error.message)
                    }
                }
        }
    }
}
