package co.ke.emun.feature.search.data

import co.ke.emun.core.data.CategoryRowDto
import co.ke.emun.core.data.WorkerSearchRowDto
import co.ke.emun.core.model.Category
import co.ke.emun.core.model.WorkerSummary
import co.ke.emun.core.storage.dao.WorkerSummaryDao
import co.ke.emun.core.storage.entity.WorkerSummaryEntity
import co.ke.emun.feature.search.domain.model.SearchFilters
import co.ke.emun.feature.search.domain.repository.SearchRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.postgrest.postgrest
import io.github.jan_tennert.supabase.postgrest.query.Columns
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import javax.inject.Inject
import javax.inject.Singleton

private const val LAST_QUERY_LIST_KEY = "search:last"

@Singleton
class SearchRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
    private val workerSummaryDao: WorkerSummaryDao,
) : SearchRepository {

    override suspend fun search(
        filters: SearchFilters,
        lat: Double?,
        lng: Double?,
        limit: Int,
        offset: Int,
    ): Result<List<WorkerSummary>> {
        val networkResult = runCatching {
            val rows = supabase.postgrest.rpc(
                "search_workers",
                buildJsonObject {
                    put("p_lat", lat?.let { JsonPrimitive(it) } ?: JsonNull)
                    put("p_lng", lng?.let { JsonPrimitive(it) } ?: JsonNull)
                    put("p_radius_km", JsonPrimitive(filters.radiusKm))
                    put("p_category_id", filters.categoryId?.let { JsonPrimitive(it) } ?: JsonNull)
                    put("p_min_price", filters.minPriceCents?.let { JsonPrimitive(it) } ?: JsonNull)
                    put("p_max_price", filters.maxPriceCents?.let { JsonPrimitive(it) } ?: JsonNull)
                    put("p_min_rating", filters.minRating?.let { JsonPrimitive(it) } ?: JsonNull)
                    put("p_verified_only", JsonPrimitive(filters.verifiedOnly))
                    put("p_emergency_only", JsonPrimitive(filters.emergencyOnly))
                    put("p_sort", JsonPrimitive(filters.sort.wireValue))
                    put("p_limit", JsonPrimitive(limit))
                    put("p_offset", JsonPrimitive(offset))
                },
            ).decodeList<WorkerSearchRowDto>()

            // Only the first page is cached — a good-enough offline story for
            // "show me what I saw a minute ago" (docs/SRS.md FR-SEARCH-3)
            // without needing to model paginated cache invalidation.
            if (offset == 0) {
                workerSummaryDao.replaceList(
                    LAST_QUERY_LIST_KEY,
                    rows.mapIndexed { i, w ->
                        WorkerSummaryEntity(
                            listKey = LAST_QUERY_LIST_KEY,
                            userId = w.userId,
                            fullName = w.fullName,
                            avatarUrl = w.avatarUrl,
                            businessName = w.businessName,
                            primaryCategoryId = w.primaryCategoryId,
                            startingPriceCents = w.startingPriceCents,
                            ratingAvg = w.ratingAvg,
                            ratingCount = w.ratingCount,
                            completedJobsCount = w.completedJobsCount,
                            yearsExperience = w.yearsExperience,
                            verificationStatus = w.verificationStatus,
                            emergencyService = w.emergencyService,
                            distanceKm = w.distanceKm,
                            sortIndex = i,
                            cachedAt = System.currentTimeMillis(),
                        )
                    },
                )
            }

            rows.map { it.toDomain() }
        }

        if (networkResult.isSuccess || offset != 0) return networkResult

        val cached = runCatching {
            workerSummaryDao.getListOnce(LAST_QUERY_LIST_KEY).map {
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
                    distanceKm = it.distanceKm,
                )
            }
        }.getOrNull()

        return if (!cached.isNullOrEmpty()) Result.success(cached) else networkResult
    }

    override suspend fun getCategories(): Result<List<Category>> = runCatching {
        supabase.postgrest.from("categories")
            .select(columns = Columns.raw("id, name, slug, icon_url, sort_order")) {
                order("sort_order", io.github.jan_tennert.supabase.postgrest.query.Order.ASCENDING)
            }
            .decodeList<CategoryRowDto>()
            .map { it.toDomain() }
    }
}
