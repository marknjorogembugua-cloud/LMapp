package co.ke.emun.core.data

import co.ke.emun.core.model.Category
import co.ke.emun.core.model.WorkerSummary
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Mirrors `search_workers`'s `returns table (...)` column-for-column (see
 * backend/supabase/migrations/0008_search.sql) — shared by feature/home,
 * feature/search, feature/map, and feature/favorites, all of which call
 * either `search_workers` or `home_feed` (which wraps it) and render the
 * same worker card.
 */
@Serializable
data class WorkerSearchRowDto(
    @SerialName("user_id") val userId: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("business_name") val businessName: String? = null,
    @SerialName("primary_category_id") val primaryCategoryId: String? = null,
    @SerialName("starting_price_cents") val startingPriceCents: Int? = null,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    @SerialName("rating_count") val ratingCount: Int = 0,
    @SerialName("completed_jobs_count") val completedJobsCount: Int = 0,
    @SerialName("years_experience") val yearsExperience: Int = 0,
    @SerialName("verification_status") val verificationStatus: String = "unverified",
    @SerialName("emergency_service") val emergencyService: Boolean = false,
    @SerialName("distance_km") val distanceKm: Double? = null,
) {
    fun toDomain() = WorkerSummary(
        userId = userId,
        fullName = fullName,
        avatarUrl = avatarUrl,
        businessName = businessName,
        primaryCategoryId = primaryCategoryId,
        startingPriceCents = startingPriceCents,
        ratingAvg = ratingAvg,
        ratingCount = ratingCount,
        completedJobsCount = completedJobsCount,
        yearsExperience = yearsExperience,
        isVerified = verificationStatus == "approved",
        emergencyService = emergencyService,
        distanceKm = distanceKm,
    )
}

@Serializable
data class CategoryRowDto(
    val id: String,
    val name: String,
    val slug: String,
    @SerialName("icon_url") val iconUrl: String? = null,
    @SerialName("sort_order") val sortOrder: Int = 0,
) {
    fun toDomain() = Category(id = id, name = name, slug = slug, iconUrl = iconUrl, sortOrder = sortOrder)
}
