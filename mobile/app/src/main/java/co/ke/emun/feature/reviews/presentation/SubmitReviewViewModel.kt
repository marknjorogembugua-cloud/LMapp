package co.ke.emun.feature.reviews.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.feature.reviews.domain.model.ReviewInput
import co.ke.emun.feature.reviews.domain.usecase.SubmitReview
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SubmitReviewUiState(
    val quality: Int = 0,
    val communication: Int = 0,
    val professionalism: Int = 0,
    val value: Int = 0,
    val punctuality: Int = 0,
    val wouldHireAgain: Boolean = true,
    val comment: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
) {
    val isComplete get() = listOf(quality, communication, professionalism, value, punctuality).all { it in 1..5 }
}

@HiltViewModel
class SubmitReviewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val submitReview: SubmitReview,
) : ViewModel() {

    val bookingId: String = checkNotNull(savedStateHandle["bookingId"])

    private val _uiState = MutableStateFlow(SubmitReviewUiState())
    val uiState: StateFlow<SubmitReviewUiState> = _uiState

    private val _submitted = Channel<Unit>(Channel.BUFFERED)
    val submitted = _submitted.receiveAsFlow()

    fun onFieldChanged(update: SubmitReviewUiState.() -> SubmitReviewUiState) {
        _uiState.value = _uiState.value.update().copy(errorMessage = null)
    }

    fun onSubmit() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.value = state.copy(isSubmitting = true, errorMessage = null)
            submitReview(
                bookingId,
                ReviewInput(
                    quality = state.quality,
                    communication = state.communication,
                    professionalism = state.professionalism,
                    value = state.value,
                    punctuality = state.punctuality,
                    wouldHireAgain = state.wouldHireAgain,
                    comment = state.comment.ifBlank { null },
                ),
            )
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSubmitting = false)
                    _submitted.send(Unit)
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(isSubmitting = false, errorMessage = error.message)
                }
        }
    }
}
