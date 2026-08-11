package co.ke.emun.feature.reviews.data

import co.ke.emun.feature.reviews.domain.model.Review
import co.ke.emun.feature.reviews.domain.model.ReviewInput
import co.ke.emun.feature.reviews.domain.repository.ReviewsRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReviewsRepositoryImpl @Inject constructor(
    private val functions: FirebaseFunctions,
    private val firestore: FirebaseFirestore,
) : ReviewsRepository {

    override suspend fun submitReview(bookingId: String, input: ReviewInput): Result<Unit> = runCatching {
        functions.getHttpsCallable("submitReview").call(
            mapOf(
                "bookingId" to bookingId, "quality" to input.quality, "communication" to input.communication,
                "professionalism" to input.professionalism, "value" to input.value, "punctuality" to input.punctuality,
                "wouldHireAgain" to input.wouldHireAgain, "comment" to input.comment,
            ),
        ).await()
        Unit
    }

    override suspend fun getReviewsForWorker(workerId: String): Result<List<Review>> = runCatching {
        firestore.collection("reviews")
            .whereEqualTo("revieweeId", workerId).whereEqualTo("direction", "customer_to_worker").whereEqualTo("status", "visible")
            .orderBy("createdAt", Query.Direction.DESCENDING).limit(20)
            .get().await()
            .documents.map { doc ->
                val dims = listOfNotNull(doc.getLong("quality"), doc.getLong("communication"), doc.getLong("professionalism"), doc.getLong("value"), doc.getLong("punctuality"))
                Review(
                    id = doc.id,
                    reviewerName = doc.getString("reviewerName") ?: "Customer",
                    reviewerAvatarUrl = doc.getString("reviewerAvatarUrl"),
                    overallRating = if (dims.isEmpty()) 0.0 else dims.average(),
                    wouldHireAgain = doc.getBoolean("wouldHireAgain"),
                    comment = doc.getString("comment"),
                    createdAtEpochMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                )
            }
    }
}
