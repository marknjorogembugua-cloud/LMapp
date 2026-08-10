package co.ke.emun.feature.favorites.domain.usecase

import co.ke.emun.core.model.WorkerSummary
import co.ke.emun.feature.favorites.domain.repository.FavoritesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveFavorites @Inject constructor(
    private val repository: FavoritesRepository,
) {
    operator fun invoke(): Flow<List<WorkerSummary>> = repository.observeFavorites()
    suspend fun refresh(): Result<Unit> = repository.refresh()
}
