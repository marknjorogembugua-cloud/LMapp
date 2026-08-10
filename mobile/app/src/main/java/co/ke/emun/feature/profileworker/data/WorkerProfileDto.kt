package co.ke.emun.feature.profileworker.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WorkerProfileRowDto(
    @SerialName("user_id") val userId: String,
    @SerialName("business_name") val businessName: String? = null,
    val bio: String? = null,
    @SerialName("primary_category_id") val primaryCategoryId: String? = null,
    @SerialName("years_experience") val yearsExperience: Int = 0,
    val county: String? = null,
    val town: String? = null,
    val languages: List<String> = emptyList(),
    @SerialName("starting_price_cents") val startingPriceCents: Int? = null,
    @SerialName("emergency_service") val emergencyService: Boolean = false,
    @SerialName("is_paused") val isPaused: Boolean = false,
    @SerialName("verification_status") val verificationStatus: String = "unverified",
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    @SerialName("rating_count") val ratingCount: Int = 0,
    @SerialName("completed_jobs_count") val completedJobsCount: Int = 0,
    @SerialName("repeat_customer_count") val repeatCustomerCount: Int = 0,
    val users: UserRefDto? = null,
    val categories: CategoryRefDto? = null,
    @SerialName("portfolio_media") val portfolioMedia: List<PortfolioMediaRefDto> = emptyList(),
)

@Serializable
data class UserRefDto(
    @SerialName("full_name") val fullName: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("phone_number") val phoneNumber: String? = null,
)

@Serializable
data class CategoryRefDto(val name: String)

@Serializable
data class PortfolioMediaRefDto(val url: String)

@Serializable
data class UpdatePausedDto(@SerialName("is_paused") val isPaused: Boolean)

@Serializable
data class UpdateWorkerProfileDto(
    @SerialName("business_name") val businessName: String?,
    val bio: String?,
    @SerialName("primary_category_id") val primaryCategoryId: String?,
    @SerialName("years_experience") val yearsExperience: Int,
    val county: String?,
    val town: String?,
    val languages: List<String>,
    @SerialName("starting_price_cents") val startingPriceCents: Int?,
    @SerialName("emergency_service") val emergencyService: Boolean,
)
