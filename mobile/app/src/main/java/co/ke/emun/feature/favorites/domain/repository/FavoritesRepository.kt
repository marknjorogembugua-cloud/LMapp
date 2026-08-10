package co.ke.emun.feature.favorites.domain.repository

import co.ke.emun.core.model.WorkerSummary
import kotlinx.coroutines.flow.Flow

interface FavoritesRepository {
    /** Cache-first: emits from Room immediately, refreshes from network in
     * the background — see docs/ARCHITECTURE.md §2.5. */
    fun observeFavorites(): Flow<List<WorkerSummary>>

    suspend fun refresh(): Result<Unit>
    suspend fun addFavorite(workerId: String): Result<Unit>
    suspend fun removeFavorite(workerId: String): Result<Unit>
    fun observeIsFavorite(workerId: String): Flow<Boolean>
}
