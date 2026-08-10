package co.ke.emun.feature.reviews.domain.usecase

import co.ke.emun.feature.reviews.domain.model.Review
import co.ke.emun.feature.reviews.domain.model.ReviewInput
import co.ke.emun.feature.reviews.domain.repository.ReviewsRepository
import javax.inject.Inject

class SubmitReview @Inject constructor(
    private val repository: ReviewsRepository,
) {
    suspend operator fun invoke(bookingId: String, input: ReviewInput): Result<Unit> {
        val dims = listOf(input.quality, input.communication, input.professionalism, input.value, input.punctuality)
        if (dims.any { it !in 1..5 }) {
            return Result.failure(IllegalArgumentException("Ratings must be between 1 and 5"))
        }
        return repository.submitReview(bookingId, input)
    }
}

class GetWorkerReviews @Inject constructor(
    private val repository: ReviewsRepository,
) {
    suspend operator fun invoke(workerId: String): Result<List<Review>> = repository.getReviewsForWorker(workerId)
}
