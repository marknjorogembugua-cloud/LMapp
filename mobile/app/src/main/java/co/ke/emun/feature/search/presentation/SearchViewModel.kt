package co.ke.emun.feature.search.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.core.location.LocationProvider
import co.ke.emun.core.model.Category
import co.ke.emun.core.model.WorkerSummary
import co.ke.emun.core.util.LoadState
import co.ke.emun.feature.search.domain.model.SearchFilters
import co.ke.emun.feature.search.domain.model.SortOption
import co.ke.emun.feature.search.domain.usecase.GetSearchCategories
import co.ke.emun.feature.search.domain.usecase.SearchWorkers
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PAGE_SIZE = 20

data class SearchUiState(
    val filters: SearchFilters = SearchFilters(),
    val categories: List<Category> = emptyList(),
    val results: LoadState<List<WorkerSummary>> = LoadState.Loading,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = true,
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchWorkers: SearchWorkers,
    private val getSearchCategories: GetSearchCategories,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState

    private var lastLat: Double? = null
    private var lastLng: Double? = null

    init {
        viewModelScope.launch {
            getSearchCategories().onSuccess { categories ->
                _uiState.value = _uiState.value.copy(categories = categories)
            }
        }
        runSearch()
    }

    fun onFiltersChanged(update: SearchFilters.() -> SearchFilters) {
        _uiState.value = _uiState.value.copy(filters = _uiState.value.filters.update())
        runSearch()
    }

    fun runSearch() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(results = LoadState.Loading, canLoadMore = true)
            if (lastLat == null) {
                locationProvider.getLastKnownLocation()?.let { lastLat = it.lat; lastLng = it.lng }
            }
            searchWorkers(_uiState.value.filters, lastLat, lastLng, PAGE_SIZE, 0)
                .onSuccess { results ->
                    _uiState.value = _uiState.value.copy(
                        results = LoadState.Success(results),
                        canLoadMore = results.size >= PAGE_SIZE,
                    )
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(results = LoadState.Error(error.message ?: "Search failed"))
                }
        }
    }

    fun loadMore() {
        val current = _uiState.value
        val currentResults = (current.results as? LoadState.Success)?.data ?: return
        if (current.isLoadingMore || !current.canLoadMore) return

        viewModelScope.launch {
            _uiState.value = current.copy(isLoadingMore = true)
            searchWorkers(current.filters, lastLat, lastLng, PAGE_SIZE, currentResults.size)
                .onSuccess { more ->
                    _uiState.value = _uiState.value.copy(
                        results = LoadState.Success(currentResults + more),
                        isLoadingMore = false,
                        canLoadMore = more.size >= PAGE_SIZE,
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(isLoadingMore = false)
                }
        }
    }
}
