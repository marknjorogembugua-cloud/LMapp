package co.ke.emun.feature.search.data

import co.ke.emun.core.data.asMapList
import co.ke.emun.core.data.toCategory
import co.ke.emun.core.data.toWorkerSummary
import co.ke.emun.core.model.Category
import co.ke.emun.core.model.WorkerSummary
import co.ke.emun.core.storage.dao.WorkerSummaryDao
import co.ke.emun.core.storage.entity.WorkerSummaryEntity
import co.ke.emun.feature.search.domain.model.SearchFilters
import co.ke.emun.feature.search.domain.repository.SearchRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

private const val LAST_QUERY_LIST_KEY = "search:last"

@Singleton
class SearchRepositoryImpl @Inject constructor(
    private val functions: FirebaseFunctions,
    private val firestore: FirebaseFirestore,
    private val workerSummaryDao: WorkerSummaryDao,
) : SearchRepository {

    override suspend fun search(filters: SearchFilters, lat: Double?, lng: Double?, limit: Int, offset: Int): Result<List<WorkerSummary>> {
        val networkResult = runCatching {
            val payload = mapOf(
                "lat" to lat, "lng" to lng, "radiusKm" to filters.radiusKm,
                "categoryId" to filters.categoryId, "minPrice" to filters.minPriceCents, "maxPrice" to filters.maxPriceCents,
                "minRating" to filters.minRating, "verifiedOnly" to filters.verifiedOnly, "emergencyOnly" to filters.emergencyOnly,
                "sort" to filters.sort.wireValue, "limit" to limit,
                // offset isn't supported server-side yet (see searchWorkers) — client
                // paginates by re-requesting with a growing `limit` for now.
            )
            val result = functions.getHttpsCallable("searchWorkers").call(payload).await()
            val rows = (result.data as? List<Any?>)?.mapNotNull { (it as? Map<String, Any?>) } ?: emptyList()
            val workers = rows.map { it.toWorkerSummary() }

            if (offset == 0) {
                workerSummaryDao.replaceList(
                    LAST_QUERY_LIST_KEY,
                    workers.mapIndexed { i, w ->
                        WorkerSummaryEntity(
                            LAST_QUERY_LIST_KEY, w.userId, w.fullName, w.avatarUrl, w.businessName, w.primaryCategoryId,
                            w.startingPriceCents, w.ratingAvg, w.ratingCount, w.completedJobsCount, w.yearsExperience,
                            if (w.isVerified) "approved" else "unverified", w.emergencyService, w.distanceKm, i,
                            System.currentTimeMillis(),
                        )
                    },
                )
            }
            workers
        }

        if (networkResult.isSuccess || offset != 0) return networkResult

        val cached = runCatching {
            workerSummaryDao.getListOnce(LAST_QUERY_LIST_KEY).map {
                WorkerSummary(
                    it.userId, it.fullName, it.avatarUrl, it.businessName, it.primaryCategoryId, it.startingPriceCents,
                    it.ratingAvg, it.ratingCount, it.completedJobsCount, it.yearsExperience,
                    it.verificationStatus == "approved", it.emergencyService, it.distanceKm,
                )
            }
        }.getOrNull()

        return if (!cached.isNullOrEmpty()) Result.success(cached) else networkResult
    }

    override suspend fun getCategories(): Result<List<Category>> = runCatching {
        firestore.collection("categories").whereEqualTo("isActive", true).orderBy("sortOrder").get().await()
            .documents.map { doc -> (doc.data ?: emptyMap()).plus("id" to doc.id).toCategory() }
    }
}
