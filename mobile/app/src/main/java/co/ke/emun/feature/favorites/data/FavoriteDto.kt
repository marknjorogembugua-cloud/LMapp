package co.ke.emun.feature.favorites.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FavoriteRowDto(
    @SerialName("worker_id") val workerId: String,
    @SerialName("worker_profiles") val workerProfile: FavoritedWorkerProfileDto? = null,
)

@Serializable
data class FavoritedWorkerProfileDto(
    @SerialName("user_id") val userId: String,
    @SerialName("business_name") val businessName: String? = null,
    @SerialName("primary_category_id") val primaryCategoryId: String? = null,
    @SerialName("starting_price_cents") val startingPriceCents: Int? = null,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    @SerialName("rating_count") val ratingCount: Int = 0,
    @SerialName("completed_jobs_count") val completedJobsCount: Int = 0,
    @SerialName("years_experience") val yearsExperience: Int = 0,
    @SerialName("verification_status") val verificationStatus: String = "unverified",
    @SerialName("emergency_service") val emergencyService: Boolean = false,
    val users: FavoritedUserDto? = null,
)

@Serializable
data class FavoritedUserDto(
    @SerialName("full_name") val fullName: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
)

@Serializable
data class InsertFavoriteDto(
    @SerialName("customer_id") val customerId: String,
    @SerialName("worker_id") val workerId: String,
)
