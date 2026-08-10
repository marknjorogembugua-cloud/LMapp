package co.ke.emun.feature.reviews.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReviewerRefDto(
    @SerialName("full_name") val fullName: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
)

@Serializable
data class ReviewRowDto(
    val id: String,
    val quality: Int? = null,
    val communication: Int? = null,
    val professionalism: Int? = null,
    val value: Int? = null,
    val punctuality: Int? = null,
    @SerialName("would_hire_again") val wouldHireAgain: Boolean? = null,
    val comment: String? = null,
    @SerialName("created_at") val createdAt: String,
    val users: ReviewerRefDto? = null,
) {
    val overallRating: Double
        get() {
            val dims = listOfNotNull(quality, communication, professionalism, value, punctuality)
            return if (dims.isEmpty()) 0.0 else dims.average()
        }
}
