package co.ke.emun.feature.home.data

import co.ke.emun.core.model.Category
import co.ke.emun.core.model.WorkerSummary
import co.ke.emun.core.storage.dao.CategoryDao
import co.ke.emun.core.storage.dao.WorkerSummaryDao
import co.ke.emun.core.storage.entity.CategoryEntity
import co.ke.emun.core.storage.entity.WorkerSummaryEntity
import co.ke.emun.feature.home.domain.model.HomeFeed
import co.ke.emun.feature.home.domain.repository.HomeRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.postgrest.postgrest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import javax.inject.Inject
import javax.inject.Singleton

private const val LIST_KEY_NEARBY = "home:nearby"
private const val LIST_KEY_TOP_RATED = "home:topRated"

/**
 * Cache-then-network per docs/ARCHITECTURE.md §2.5: a live call always wins
 * when it succeeds (and refreshes the Room cache for next time offline);
 * only on failure does it fall back to whatever's cached.
 */
@Singleton
class HomeRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
    private val categoryDao: CategoryDao,
    private val workerSummaryDao: WorkerSummaryDao,
) : HomeRepository {

    override suspend fun getHomeFeed(lat: Double?, lng: Double?): Result<HomeFeed> {
        val networkResult = runCatching {
            val dto = supabase.postgrest.rpc(
                "home_feed",
                buildJsonObject {
                    put("p_lat", lat?.let { JsonPrimitive(it) } ?: JsonNull)
                    put("p_lng", lng?.let { JsonPrimitive(it) } ?: JsonNull)
                },
            ).decodeAs<HomeFeedDto>()

            categoryDao.replaceAll(dto.categories.map { it.toEntity() })
            workerSummaryDao.replaceList(LIST_KEY_NEARBY, dto.nearby.mapIndexed { i, w -> w.toEntity(LIST_KEY_NEARBY, i) })
            workerSummaryDao.replaceList(LIST_KEY_TOP_RATED, dto.topRated.mapIndexed { i, w -> w.toEntity(LIST_KEY_TOP_RATED, i) })

            HomeFeed(
                nearby = dto.nearby.map { it.toDomain() },
                topRated = dto.topRated.map { it.toDomain() },
                categories = dto.categories.map { it.toDomain() },
            )
        }

        if (networkResult.isSuccess) return networkResult

        val cached = runCatching {
            HomeFeed(
                nearby = workerSummaryDao.getListOnce(LIST_KEY_NEARBY).map { it.toDomain() },
                topRated = workerSummaryDao.getListOnce(LIST_KEY_TOP_RATED).map { it.toDomain() },
                categories = categoryDao.getAllOnce().map { it.toDomain() },
            )
        }.getOrNull()

        return if (cached != null && (cached.nearby.isNotEmpty() || cached.topRated.isNotEmpty() || cached.categories.isNotEmpty())) {
            Result.success(cached)
        } else {
            networkResult
        }
    }
}

private fun co.ke.emun.core.data.CategoryRowDto.toEntity() =
    CategoryEntity(id = id, name = name, slug = slug, iconUrl = iconUrl, sortOrder = sortOrder)

private fun CategoryEntity.toDomain() = Category(id = id, name = name, slug = slug, iconUrl = iconUrl, sortOrder = sortOrder)

private fun co.ke.emun.core.data.WorkerSearchRowDto.toEntity(listKey: String, sortIndex: Int) = WorkerSummaryEntity(
    listKey = listKey,
    userId = userId,
    fullName = fullName,
    avatarUrl = avatarUrl,
    businessName = businessName,
    primaryCategoryId = primaryCategoryId,
    startingPriceCents = startingPriceCents,
    ratingAvg = ratingAvg,
    ratingCount = ratingCount,
    completedJobsCount = completedJobsCount,
    yearsExperience = yearsExperience,
    verificationStatus = verificationStatus,
    emergencyService = emergencyService,
    distanceKm = distanceKm,
    sortIndex = sortIndex,
    cachedAt = System.currentTimeMillis(),
)

private fun WorkerSummaryEntity.toDomain() = WorkerSummary(
    userId = userId,
    fullName = fullName,
    avatarUrl = avatarUrl,
    businessName = businessName,
    primaryCategoryId = primaryCategoryId,
    startingPriceCents = startingPriceCents,
    ratingAvg = ratingAvg,
    ratingCount = ratingCount,
    completedJobsCount = completedJobsCount,
    yearsExperience = yearsExperience,
    isVerified = verificationStatus == "approved",
    emergencyService = emergencyService,
    distanceKm = distanceKm,
)
