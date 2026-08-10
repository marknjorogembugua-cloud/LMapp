package co.ke.emun.core.model

/**
 * Shared across feature/home, feature/search, feature/map, and
 * feature/favorites — all four render the same "worker card" shape, backed
 * by the same `search_workers`/`home_feed` RPCs (see
 * backend/supabase/migrations/0008_search.sql), so it lives in `core/model`
 * rather than being duplicated per feature or owned by any single one.
 */
data class WorkerSummary(
    val userId: String,
    val fullName: String,
    val avatarUrl: String?,
    val businessName: String?,
    val primaryCategoryId: String?,
    val startingPriceCents: Int?,
    val ratingAvg: Double,
    val ratingCount: Int,
    val completedJobsCount: Int,
    val yearsExperience: Int,
    val isVerified: Boolean,
    val emergencyService: Boolean,
    val distanceKm: Double?,
)
