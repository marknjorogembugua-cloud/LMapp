package co.ke.emun.feature.reviews.data

import co.ke.emun.feature.reviews.domain.model.Review
import co.ke.emun.feature.reviews.domain.model.ReviewInput
import co.ke.emun.feature.reviews.domain.repository.ReviewsRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.postgrest.postgrest
import io.github.jan_tennert.supabase.postgrest.query.Columns
import io.github.jan_tennert.supabase.postgrest.query.Order
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReviewsRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
) : ReviewsRepository {

    override suspend fun submitReview(bookingId: String, input: ReviewInput): Result<Unit> = runCatching {
        supabase.postgrest.rpc(
            "submit_review",
            buildJsonObject {
                put("p_booking_id", bookingId)
                put("p_quality", input.quality)
                put("p_communication", input.communication)
                put("p_professionalism", input.professionalism)
                put("p_value", input.value)
                put("p_punctuality", input.punctuality)
                put("p_would_hire_again", input.wouldHireAgain)
                put("p_comment", input.comment?.let { JsonPrimitive(it) } ?: kotlinx.serialization.json.JsonNull)
            },
        )
        Unit
    }

    override suspend fun getReviewsForWorker(workerId: String): Result<List<Review>> = runCatching {
        supabase.postgrest.from("reviews")
            .select(
                columns = Columns.raw(
                    "id, quality, communication, professionalism, value, punctuality, would_hire_again, comment, " +
                        "created_at, users!reviews_reviewer_id_fkey(full_name, avatar_url)",
                ),
            ) {
                filter {
                    eq("reviewee_id", workerId)
                    eq("direction", "customer_to_worker")
                    eq("status", "visible")
                }
                order("created_at", Order.DESCENDING)
                limit(20)
            }
            .decodeList<ReviewRowDto>()
            .map {
                Review(
                    id = it.id,
                    reviewerName = it.users?.fullName ?: "Customer",
                    reviewerAvatarUrl = it.users?.avatarUrl,
                    overallRating = it.overallRating,
                    wouldHireAgain = it.wouldHireAgain,
                    comment = it.comment,
                    createdAtEpochMillis = Instant.parse(it.createdAt).toEpochMilli(),
                )
            }
    }
}
