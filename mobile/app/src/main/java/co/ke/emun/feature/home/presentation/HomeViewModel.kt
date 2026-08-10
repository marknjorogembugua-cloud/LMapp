package co.ke.emun.feature.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.core.location.LocationProvider
import co.ke.emun.core.util.LoadState
import co.ke.emun.feature.home.domain.model.HomeFeed
import co.ke.emun.feature.home.domain.usecase.GetHomeFeed
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getHomeFeed: GetHomeFeed,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow<LoadState<HomeFeed>>(LoadState.Loading)
    val uiState: StateFlow<LoadState<HomeFeed>> = _uiState

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = LoadState.Loading
            val location = locationProvider.getLastKnownLocation()
            getHomeFeed(location?.lat, location?.lng)
                .onSuccess { _uiState.value = LoadState.Success(it) }
                .onFailure { _uiState.value = LoadState.Error(it.message ?: "Couldn't load the home feed") }
        }
    }
}
