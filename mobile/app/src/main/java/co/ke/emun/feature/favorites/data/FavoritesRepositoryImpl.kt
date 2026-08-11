package co.ke.emun.feature.favorites.data

import co.ke.emun.core.model.WorkerSummary
import co.ke.emun.core.storage.dao.FavoriteDao
import co.ke.emun.core.storage.dao.WorkerSummaryDao
import co.ke.emun.core.storage.entity.FavoriteEntity
import co.ke.emun.core.storage.entity.WorkerSummaryEntity
import co.ke.emun.feature.favorites.domain.repository.FavoritesRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

private const val FAVORITES_LIST_KEY = "favorites"

@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val favoriteDao: FavoriteDao,
    private val workerSummaryDao: WorkerSummaryDao,
) : FavoritesRepository {

    override fun observeFavorites(): Flow<List<WorkerSummary>> =
        workerSummaryDao.observeList(FAVORITES_LIST_KEY).map { entities ->
            entities.map {
                WorkerSummary(
                    it.userId, it.fullName, it.avatarUrl, it.businessName, it.primaryCategoryId, it.startingPriceCents,
                    it.ratingAvg, it.ratingCount, it.completedJobsCount, it.yearsExperience,
                    it.verificationStatus == "approved", it.emergencyService, null,
                )
            }
        }

    override suspend fun refresh(): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val favSnap = firestore.collection("favorites").whereEqualTo("customerId", uid).get().await()
        val workerIds = favSnap.documents.mapNotNull { it.getString("workerId") }

        val workers = workerIds.mapNotNull { id ->
            firestore.collection("workerProfiles").document(id).get().await().takeIf { it.exists() }
        }

        workerSummaryDao.replaceList(
            FAVORITES_LIST_KEY,
            workers.mapIndexed { i, doc ->
                WorkerSummaryEntity(
                    listKey = FAVORITES_LIST_KEY, userId = doc.id,
                    fullName = doc.getString("fullName") ?: "", avatarUrl = doc.getString("avatarUrl"),
                    businessName = doc.getString("businessName"), primaryCategoryId = doc.getString("primaryCategoryId"),
                    startingPriceCents = doc.getLong("startingPriceCents")?.toInt(), ratingAvg = doc.getDouble("ratingAvg") ?: 0.0,
                    ratingCount = (doc.getLong("ratingCount") ?: 0).toInt(), completedJobsCount = (doc.getLong("completedJobsCount") ?: 0).toInt(),
                    yearsExperience = (doc.getLong("yearsExperience") ?: 0).toInt(),
                    verificationStatus = doc.getString("verificationStatus") ?: "unverified",
                    emergencyService = doc.getBoolean("emergencyService") ?: false, distanceKm = null,
                    sortIndex = i, cachedAt = System.currentTimeMillis(),
                )
            },
        )
        favoriteDao.clear(uid)
        favoriteDao.upsertAll(workerIds.map { FavoriteEntity(uid, it, System.currentTimeMillis()) })
    }

    override suspend fun addFavorite(workerId: String): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        firestore.collection("favorites").document("${uid}_$workerId")
            .set(mapOf("customerId" to uid, "workerId" to workerId, "createdAt" to com.google.firebase.Timestamp.now()))
            .await()
        favoriteDao.upsert(FavoriteEntity(uid, workerId, System.currentTimeMillis()))
        refresh()
    }

    override suspend fun removeFavorite(workerId: String): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        firestore.collection("favorites").document("${uid}_$workerId").delete().await()
        favoriteDao.delete(uid, workerId)
        workerSummaryDao.deleteFromList(FAVORITES_LIST_KEY, workerId)
    }

    override fun observeIsFavorite(workerId: String): Flow<Boolean> {
        val uid = auth.currentUser?.uid ?: return flowOf(false)
        return favoriteDao.observeIsFavorite(uid, workerId)
    }
}
