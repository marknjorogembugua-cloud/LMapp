package co.ke.emun.feature.trustbadges.data

import co.ke.emun.feature.trustbadges.domain.model.TrustBadge
import co.ke.emun.feature.trustbadges.domain.repository.TrustBadgeRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrustBadgeRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
) : TrustBadgeRepository {

    override suspend fun getBadgesForWorker(workerId: String): Result<List<TrustBadge>> = runCatching {
        val awarded = firestore.collection("workerTrustBadges").whereEqualTo("workerId", workerId).get().await()
        val badgeIds = awarded.documents.mapNotNull { it.getString("badgeId") }
        badgeIds.mapNotNull { id ->
            val doc = firestore.collection("trustBadges").document(id).get().await()
            if (doc.exists()) TrustBadge(doc.getString("code") ?: "", doc.getString("name") ?: "", doc.getString("description")) else null
        }
    }
}
