package co.ke.emun.feature.profileworker.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.feature.profileworker.domain.model.WorkerProfileUpdate
import co.ke.emun.feature.profileworker.domain.usecase.GetOwnWorkerProfile
import co.ke.emun.feature.profileworker.domain.usecase.UpdateOwnWorkerProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WorkerProfileEditUiState(
    val isLoading: Boolean = true,
    val primaryCategoryId: String? = null,
    val languages: List<String> = emptyList(),
    val businessName: String = "",
    val bio: String = "",
    val yearsExperience: String = "0",
    val county: String = "",
    val town: String = "",
    val startingPrice: String = "",
    val emergencyService: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class WorkerProfileEditViewModel @Inject constructor(
    private val getOwnWorkerProfile: GetOwnWorkerProfile,
    private val updateOwnWorkerProfile: UpdateOwnWorkerProfile,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkerProfileEditUiState())
    val uiState: StateFlow<WorkerProfileEditUiState> = _uiState

    private val _saved = Channel<Unit>(Channel.BUFFERED)
    val saved = _saved.receiveAsFlow()

    init {
        viewModelScope.launch {
            getOwnWorkerProfile()
                .onSuccess { profile ->
                    _uiState.value = WorkerProfileEditUiState(
                        isLoading = false,
                        primaryCategoryId = profile.primaryCategoryId,
                        languages = profile.languages,
                        businessName = profile.businessName.orEmpty(),
                        bio = profile.bio.orEmpty(),
                        yearsExperience = profile.yearsExperience.toString(),
                        county = profile.county.orEmpty(),
                        town = profile.town.orEmpty(),
                        startingPrice = profile.startingPriceCents?.let { (it / 100) .toString() }.orEmpty(),
                        emergencyService = profile.emergencyService,
                    )
                }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = it.message) }
        }
    }

    fun onFieldChanged(update: WorkerProfileEditUiState.() -> WorkerProfileEditUiState) {
        _uiState.value = _uiState.value.update().copy(errorMessage = null)
    }

    fun onSave() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.value = state.copy(isSaving = true, errorMessage = null)
            updateOwnWorkerProfile(
                WorkerProfileUpdate(
                    businessName = state.businessName.ifBlank { null },
                    bio = state.bio.ifBlank { null },
                    primaryCategoryId = state.primaryCategoryId, // category picker UI is a Phase 1.1 follow-up; preserves whatever's already set
                    yearsExperience = state.yearsExperience.toIntOrNull() ?: 0,
                    county = state.county.ifBlank { null },
                    town = state.town.ifBlank { null },
                    languages = state.languages,
                    startingPriceCents = state.startingPrice.toIntOrNull()?.times(100),
                    emergencyService = state.emergencyService,
                ),
            )
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false)
                    _saved.send(Unit)
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(isSaving = false, errorMessage = error.message)
                }
        }
    }
}
