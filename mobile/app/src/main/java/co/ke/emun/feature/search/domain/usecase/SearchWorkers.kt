package co.ke.emun.feature.search.domain.usecase

import co.ke.emun.core.model.WorkerSummary
import co.ke.emun.feature.search.domain.model.SearchFilters
import co.ke.emun.feature.search.domain.repository.SearchRepository
import javax.inject.Inject

class SearchWorkers @Inject constructor(
    private val repository: SearchRepository,
) {
    suspend operator fun invoke(
        filters: SearchFilters,
        lat: Double?,
        lng: Double?,
        limit: Int = 20,
        offset: Int = 0,
    ): Result<List<WorkerSummary>> = repository.search(filters, lat, lng, limit, offset)
}
