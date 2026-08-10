package co.ke.emun.feature.favorites.domain.usecase

import co.ke.emun.feature.favorites.domain.repository.FavoritesRepository
import javax.inject.Inject

class ToggleFavorite @Inject constructor(
    private val repository: FavoritesRepository,
) {
    suspend operator fun invoke(workerId: String, currentlyFavorited: Boolean): Result<Unit> =
        if (currentlyFavorited) repository.removeFavorite(workerId) else repository.addFavorite(workerId)
}
