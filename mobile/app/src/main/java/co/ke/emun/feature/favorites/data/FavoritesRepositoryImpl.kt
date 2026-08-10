package co.ke.emun.feature.favorites.data

import co.ke.emun.core.model.WorkerSummary
import co.ke.emun.core.storage.dao.FavoriteDao
import co.ke.emun.core.storage.dao.WorkerSummaryDao
import co.ke.emun.core.storage.entity.FavoriteEntity
import co.ke.emun.core.storage.entity.WorkerSummaryEntity
import co.ke.emun.feature.favorites.domain.repository.FavoritesRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.auth.auth
import io.github.jan_tennert.supabase.postgrest.postgrest
import io.github.jan_tennert.supabase.postgrest.query.Columns
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private const val FAVORITES_LIST_KEY = "favorites"

@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
    private val favoriteDao: FavoriteDao,
    private val workerSummaryDao: WorkerSummaryDao,
) : FavoritesRepository {

    override fun observeFavorites(): Flow<List<WorkerSummary>> =
        workerSummaryDao.observeList(FAVORITES_LIST_KEY).map { entities ->
            entities.map {
                WorkerSummary(
                    userId = it.userId,
                    fullName = it.fullName,
                    avatarUrl = it.avatarUrl,
                    businessName = it.businessName,
                    primaryCategoryId = it.primaryCategoryId,
                    startingPriceCents = it.startingPriceCents,
                    ratingAvg = it.ratingAvg,
                    ratingCount = it.ratingCount,
                    completedJobsCount = it.completedJobsCount,
                    yearsExperience = it.yearsExperience,
                    isVerified = it.verificationStatus == "approved",
                    emergencyService = it.emergencyService,
                    distanceKm = null,
                )
            }
        }

    override suspend fun refresh(): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")

        val rows = supabase.postgrest.from("favorites")
            .select(
                columns = Columns.raw(
                    "worker_id, worker_profiles(user_id, business_name, primary_category_id, starting_price_cents, " +
                        "rating_avg, rating_count, completed_jobs_count, years_experience, verification_status, " +
                        "emergency_service, users(full_name, avatar_url))",
                ),
            ) { filter { eq("customer_id", userId) } }
            .decodeList<FavoriteRowDto>()
            .filter { it.workerProfile != null }

        workerSummaryDao.replaceList(
            FAVORITES_LIST_KEY,
            rows.mapIndexed { i, row ->
                val profile = row.workerProfile!!
                WorkerSummaryEntity(
                    listKey = FAVORITES_LIST_KEY,
                    userId = profile.userId,
                    fullName = profile.users?.fullName ?: "",
                    avatarUrl = profile.users?.avatarUrl,
                    businessName = profile.businessName,
                    primaryCategoryId = profile.primaryCategoryId,
                    startingPriceCents = profile.startingPriceCents,
                    ratingAvg = profile.ratingAvg,
                    ratingCount = profile.ratingCount,
                    completedJobsCount = profile.completedJobsCount,
                    yearsExperience = profile.yearsExperience,
                    verificationStatus = profile.verificationStatus,
                    emergencyService = profile.emergencyService,
                    distanceKm = null,
                    sortIndex = i,
                    cachedAt = System.currentTimeMillis(),
                )
            },
        )
        favoriteDao.clear(userId)
        favoriteDao.upsertAll(rows.map { FavoriteEntity(userId, it.workerId, System.currentTimeMillis()) })
    }

    override suspend fun addFavorite(workerId: String): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        supabase.postgrest.from("favorites").insert(InsertFavoriteDto(userId, workerId))
        favoriteDao.upsert(FavoriteEntity(userId, workerId, System.currentTimeMillis()))
        refresh()
    }

    override suspend fun removeFavorite(workerId: String): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        supabase.postgrest.from("favorites").delete {
            filter { eq("customer_id", userId); eq("worker_id", workerId) }
        }
        favoriteDao.delete(userId, workerId)
        workerSummaryDao.deleteFromList(FAVORITES_LIST_KEY, workerId)
    }

    override fun observeIsFavorite(workerId: String): Flow<Boolean> {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return kotlinx.coroutines.flow.flowOf(false)
        return favoriteDao.observeIsFavorite(userId, workerId)
    }
}
