package co.ke.emun.feature.search.domain.usecase

import co.ke.emun.core.model.Category
import co.ke.emun.feature.search.domain.repository.SearchRepository
import javax.inject.Inject

class GetSearchCategories @Inject constructor(
    private val repository: SearchRepository,
) {
    suspend operator fun invoke(): Result<List<Category>> = repository.getCategories()
}
