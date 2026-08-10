package co.ke.emun.feature.map.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.core.location.LocationProvider
import co.ke.emun.core.util.LoadState
import co.ke.emun.feature.map.domain.model.WorkerMapPin
import co.ke.emun.feature.map.domain.usecase.GetNearbyWorkerPins
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val NAIROBI_FALLBACK_LAT = -1.286389
private const val NAIROBI_FALLBACK_LNG = 36.817223

data class MapUiState(
    val cameraLat: Double = NAIROBI_FALLBACK_LAT,
    val cameraLng: Double = NAIROBI_FALLBACK_LNG,
    val pins: LoadState<List<WorkerMapPin>> = LoadState.Loading,
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val getNearbyWorkerPins: GetNearbyWorkerPins,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(pins = LoadState.Loading)
            // Falls back to central Nairobi (PRD §3: launch metro) rather
            // than failing outright when location permission isn't granted —
            // the user can still pan the map manually.
            val location = locationProvider.getLastKnownLocation()
            val lat = location?.lat ?: NAIROBI_FALLBACK_LAT
            val lng = location?.lng ?: NAIROBI_FALLBACK_LNG
            _uiState.value = _uiState.value.copy(cameraLat = lat, cameraLng = lng)

            getNearbyWorkerPins(lat, lng)
                .onSuccess { pins -> _uiState.value = _uiState.value.copy(pins = LoadState.Success(pins)) }
                .onFailure { error -> _uiState.value = _uiState.value.copy(pins = LoadState.Error(error.message ?: "Couldn't load the map")) }
        }
    }
}
