package co.ke.emun.feature.profileworker.data

import co.ke.emun.feature.profileworker.domain.model.WorkerProfileDetail
import co.ke.emun.feature.profileworker.domain.model.WorkerProfileUpdate
import co.ke.emun.feature.profileworker.domain.repository.WorkerProfileRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkerProfileRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : WorkerProfileRepository {

    override suspend fun getWorkerProfile(workerId: String): Result<WorkerProfileDetail> = runCatching {
        val doc = firestore.collection("workerProfiles").document(workerId).get().await()
        if (!doc.exists()) error("Worker not found")
        val portfolio = firestore.collection("workerProfiles").document(workerId)
            .collection("portfolioMedia").get().await()

        WorkerProfileDetail(
            userId = workerId,
            fullName = doc.getString("fullName") ?: "",
            avatarUrl = doc.getString("avatarUrl"),
            phoneNumber = doc.getString("phoneNumber"),
            businessName = doc.getString("businessName"),
            bio = doc.getString("bio"),
            primaryCategoryId = doc.getString("primaryCategoryId"),
            primaryCategoryName = doc.getString("primaryCategoryName"),
            yearsExperience = (doc.getLong("yearsExperience") ?: 0).toInt(),
            county = doc.getString("county"),
            town = doc.getString("town"),
            languages = (doc.get("languages") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
            startingPriceCents = doc.getLong("startingPriceCents")?.toInt(),
            emergencyService = doc.getBoolean("emergencyService") ?: false,
            isPaused = doc.getBoolean("isPaused") ?: false,
            verificationStatus = doc.getString("verificationStatus") ?: "unverified",
            ratingAvg = doc.getDouble("ratingAvg") ?: 0.0,
            ratingCount = (doc.getLong("ratingCount") ?: 0).toInt(),
            completedJobsCount = (doc.getLong("completedJobsCount") ?: 0).toInt(),
            repeatCustomerCount = (doc.getLong("repeatCustomerCount") ?: 0).toInt(),
            portfolioImageUrls = portfolio.documents.mapNotNull { it.getString("url") },
        )
    }

    override suspend fun getOwnWorkerProfile(): Result<WorkerProfileDetail> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return getWorkerProfile(uid)
    }

    override suspend fun updateOwnProfile(update: WorkerProfileUpdate): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        firestore.collection("workerProfiles").document(uid).update(
            mapOf(
                "businessName" to update.businessName,
                "bio" to update.bio,
                "primaryCategoryId" to update.primaryCategoryId,
                "yearsExperience" to update.yearsExperience,
                "county" to update.county,
                "town" to update.town,
                "languages" to update.languages,
                "startingPriceCents" to update.startingPriceCents,
                "emergencyService" to update.emergencyService,
            ),
        ).await()
    }

    override suspend fun setPaused(paused: Boolean): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        firestore.collection("workerProfiles").document(uid).update("isPaused", paused).await()
    }
}
