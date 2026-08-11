package co.ke.emun.feature.home.data

import co.ke.emun.core.data.asMapList
import co.ke.emun.core.data.toCategory
import co.ke.emun.core.data.toWorkerSummary
import co.ke.emun.core.storage.dao.CategoryDao
import co.ke.emun.core.storage.dao.WorkerSummaryDao
import co.ke.emun.core.storage.entity.CategoryEntity
import co.ke.emun.core.storage.entity.WorkerSummaryEntity
import co.ke.emun.feature.home.domain.model.HomeFeed
import co.ke.emun.feature.home.domain.repository.HomeRepository
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

private const val LIST_KEY_NEARBY = "home:nearby"
private const val LIST_KEY_TOP_RATED = "home:topRated"

@Singleton
class HomeRepositoryImpl @Inject constructor(
    private val functions: FirebaseFunctions,
    private val categoryDao: CategoryDao,
    private val workerSummaryDao: WorkerSummaryDao,
) : HomeRepository {

    override suspend fun getHomeFeed(lat: Double?, lng: Double?): Result<HomeFeed> {
        val networkResult = runCatching {
            val result = functions.getHttpsCallable("getHomeFeed")
                .call(mapOf("lat" to lat, "lng" to lng))
                .await()
            @Suppress("UNCHECKED_CAST")
            val data = result.data as Map<String, Any?>

            val nearby = data["nearby"].asMapList().map { it.toWorkerSummary() }
            val topRated = data["topRated"].asMapList().map { it.toWorkerSummary() }
            val categories = data["categories"].asMapList().map { it.toCategory() }

            categoryDao.replaceAll(categories.map { CategoryEntity(it.id, it.name, it.slug, it.iconUrl, it.sortOrder) })
            workerSummaryDao.replaceList(LIST_KEY_NEARBY, nearby.mapIndexed { i, w -> w.toEntity(LIST_KEY_NEARBY, i) })
            workerSummaryDao.replaceList(LIST_KEY_TOP_RATED, topRated.mapIndexed { i, w -> w.toEntity(LIST_KEY_TOP_RATED, i) })

            HomeFeed(nearby, topRated, categories)
        }

        if (networkResult.isSuccess) return networkResult

        val cached = runCatching {
            HomeFeed(
                nearby = workerSummaryDao.getListOnce(LIST_KEY_NEARBY).map { it.toDomain() },
                topRated = workerSummaryDao.getListOnce(LIST_KEY_TOP_RATED).map { it.toDomain() },
                categories = categoryDao.getAllOnce().map { co.ke.emun.core.model.Category(it.id, it.name, it.slug, it.iconUrl, it.sortOrder) },
            )
        }.getOrNull()

        return if (cached != null && (cached.nearby.isNotEmpty() || cached.topRated.isNotEmpty() || cached.categories.isNotEmpty())) {
            Result.success(cached)
        } else {
            networkResult
        }
    }
}

private fun co.ke.emun.core.model.WorkerSummary.toEntity(listKey: String, sortIndex: Int) = WorkerSummaryEntity(
    listKey = listKey, userId = userId, fullName = fullName, avatarUrl = avatarUrl, businessName = businessName,
    primaryCategoryId = primaryCategoryId, startingPriceCents = startingPriceCents, ratingAvg = ratingAvg,
    ratingCount = ratingCount, completedJobsCount = completedJobsCount, yearsExperience = yearsExperience,
    verificationStatus = if (isVerified) "approved" else "unverified", emergencyService = emergencyService,
    distanceKm = distanceKm, sortIndex = sortIndex, cachedAt = System.currentTimeMillis(),
)

private fun WorkerSummaryEntity.toDomain() = co.ke.emun.core.model.WorkerSummary(
    userId = userId, fullName = fullName, avatarUrl = avatarUrl, businessName = businessName,
    primaryCategoryId = primaryCategoryId, startingPriceCents = startingPriceCents, ratingAvg = ratingAvg,
    ratingCount = ratingCount, completedJobsCount = completedJobsCount, yearsExperience = yearsExperience,
    isVerified = verificationStatus == "approved", emergencyService = emergencyService, distanceKm = distanceKm,
)
