package co.ke.emun.feature.reviews.domain.repository

import co.ke.emun.feature.reviews.domain.model.Review
import co.ke.emun.feature.reviews.domain.model.ReviewInput

interface ReviewsRepository {
    suspend fun submitReview(bookingId: String, input: ReviewInput): Result<Unit>
    suspend fun getReviewsForWorker(workerId: String): Result<List<Review>>
}
