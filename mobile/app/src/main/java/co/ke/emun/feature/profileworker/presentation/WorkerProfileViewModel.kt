package co.ke.emun.feature.profileworker.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.core.util.LoadState
import co.ke.emun.feature.favorites.domain.usecase.ObserveIsFavorite
import co.ke.emun.feature.favorites.domain.usecase.ToggleFavorite
import co.ke.emun.feature.profileworker.domain.model.WorkerProfileDetail
import co.ke.emun.feature.profileworker.domain.usecase.GetWorkerProfile
import co.ke.emun.feature.reviews.domain.model.Review
import co.ke.emun.feature.reviews.domain.usecase.GetWorkerReviews
import co.ke.emun.feature.trustbadges.domain.model.TrustBadge
import co.ke.emun.feature.trustbadges.domain.usecase.GetWorkerBadges
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WorkerProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getWorkerProfile: GetWorkerProfile,
    private val getWorkerReviews: GetWorkerReviews,
    private val getWorkerBadges: GetWorkerBadges,
    observeIsFavorite: ObserveIsFavorite,
    private val toggleFavorite: ToggleFavorite,
) : ViewModel() {

    val workerId: String = checkNotNull(savedStateHandle["workerId"])

    private val _uiState = MutableStateFlow<LoadState<WorkerProfileDetail>>(LoadState.Loading)
    val uiState: StateFlow<LoadState<WorkerProfileDetail>> = _uiState

    private val _reviews = MutableStateFlow<List<Review>>(emptyList())
    val reviews: StateFlow<List<Review>> = _reviews

    private val _badges = MutableStateFlow<List<TrustBadge>>(emptyList())
    val badges: StateFlow<List<TrustBadge>> = _badges

    val isFavorite: StateFlow<Boolean> = observeIsFavorite(workerId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init {
        load()
        viewModelScope.launch { getWorkerReviews(workerId).onSuccess { _reviews.value = it } }
        viewModelScope.launch { getWorkerBadges(workerId).onSuccess { _badges.value = it } }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = LoadState.Loading
            getWorkerProfile(workerId)
                .onSuccess { _uiState.value = LoadState.Success(it) }
                .onFailure { _uiState.value = LoadState.Error(it.message ?: "Couldn't load this profile") }
        }
    }

    fun onToggleFavorite() {
        viewModelScope.launch { toggleFavorite(workerId, isFavorite.value) }
    }
}
