package co.ke.emun.feature.booking.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.core.util.LoadState
import co.ke.emun.feature.booking.domain.model.Booking
import co.ke.emun.feature.booking.domain.usecase.ObserveBooking
import co.ke.emun.feature.booking.domain.usecase.RespondToBooking
import co.ke.emun.feature.chat.domain.usecase.GetOrCreateConversationForBooking
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface BookingDetailEvent {
    data class ConversationReady(val conversationId: String) : BookingDetailEvent
    data class ActionFailed(val message: String) : BookingDetailEvent
}

@HiltViewModel
class BookingDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeBooking: ObserveBooking,
    private val respondToBooking: RespondToBooking,
    private val getOrCreateConversation: GetOrCreateConversationForBooking,
) : ViewModel() {

    val bookingId: String = checkNotNull(savedStateHandle["bookingId"])

    val uiState: StateFlow<LoadState<Booking>> = observeBooking(bookingId)
        .map { booking -> if (booking != null) LoadState.Success(booking) else LoadState.Loading }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    private val _events = Channel<BookingDetailEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var isActing = false

    fun onAccept() = act { respondToBooking.accept(bookingId) }
    fun onDecline(reason: String?) = act { respondToBooking.decline(bookingId, reason) }
    fun onCounter(priceCents: Int) = act { respondToBooking.counter(bookingId, priceCents, null) }
    fun onAcceptCounter() = act { respondToBooking.acceptCounter(bookingId) }
    fun onStart() = act { respondToBooking.start(bookingId) }
    fun onComplete() = act { respondToBooking.complete(bookingId) }
    fun onCancel(reason: String?) = act { respondToBooking.cancel(bookingId, reason) }

    fun onChatClicked() {
        val booking = (uiState.value as? LoadState.Success)?.data ?: return
        viewModelScope.launch {
            getOrCreateConversation(bookingId, booking.customerId, booking.workerId)
                .onSuccess { _events.send(BookingDetailEvent.ConversationReady(it)) }
                .onFailure { _events.send(BookingDetailEvent.ActionFailed(it.message ?: "Couldn't open chat")) }
        }
    }

    private fun act(block: suspend () -> Result<Unit>) {
        if (isActing) return
        viewModelScope.launch {
            isActing = true
            block().onFailure { _events.send(BookingDetailEvent.ActionFailed(it.message ?: "Something went wrong")) }
            isActing = false
        }
    }
}
