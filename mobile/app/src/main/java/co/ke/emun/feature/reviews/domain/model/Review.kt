package co.ke.emun.feature.reviews.domain.model

data class ReviewInput(
    val quality: Int,
    val communication: Int,
    val professionalism: Int,
    val value: Int,
    val punctuality: Int,
    val wouldHireAgain: Boolean,
    val comment: String?,
)

data class Review(
    val id: String,
    val reviewerName: String,
    val reviewerAvatarUrl: String?,
    val overallRating: Double,
    val wouldHireAgain: Boolean?,
    val comment: String?,
    val createdAtEpochMillis: Long,
)
