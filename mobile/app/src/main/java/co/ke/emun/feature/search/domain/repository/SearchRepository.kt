package co.ke.emun.feature.search.domain.repository

import co.ke.emun.core.model.Category
import co.ke.emun.core.model.WorkerSummary
import co.ke.emun.feature.search.domain.model.SearchFilters

interface SearchRepository {
    suspend fun search(
        filters: SearchFilters,
        lat: Double?,
        lng: Double?,
        limit: Int,
        offset: Int,
    ): Result<List<WorkerSummary>>

    suspend fun getCategories(): Result<List<Category>>
}
