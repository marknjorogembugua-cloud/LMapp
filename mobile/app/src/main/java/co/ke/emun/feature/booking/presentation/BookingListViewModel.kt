package co.ke.emun.feature.booking.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.feature.booking.domain.model.Booking
import co.ke.emun.feature.booking.domain.usecase.ObserveBookings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BookingListViewModel @Inject constructor(
    private val observeBookings: ObserveBookings,
) : ViewModel() {

    val bookings: StateFlow<List<Booking>> = observeBookings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { observeBookings.refresh() }
    }
}
