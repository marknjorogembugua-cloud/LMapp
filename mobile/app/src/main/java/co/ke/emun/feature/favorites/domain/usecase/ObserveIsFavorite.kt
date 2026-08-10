package co.ke.emun.feature.favorites.domain.usecase

import co.ke.emun.feature.favorites.domain.repository.FavoritesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveIsFavorite @Inject constructor(
    private val repository: FavoritesRepository,
) {
    operator fun invoke(workerId: String): Flow<Boolean> = repository.observeIsFavorite(workerId)
}
