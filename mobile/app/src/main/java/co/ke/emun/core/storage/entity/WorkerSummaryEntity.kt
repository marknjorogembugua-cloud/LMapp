package co.ke.emun.core.storage.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local cache of a `search_workers`/`home_feed` row (see
 * backend/supabase/migrations/0008_search.sql) — enough fields to render a
 * worker card offline. [listKey] lets the same table serve multiple cached
 * lists (e.g. "search:<query-hash>", "home:nearby", "home:topRated",
 * "favorites") without them clobbering each other.
 */
@Entity(tableName = "worker_summaries", primaryKeys = ["listKey", "userId"])
data class WorkerSummaryEntity(
    val listKey: String,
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
    val verificationStatus: String,
    val emergencyService: Boolean,
    val distanceKm: Double?,
    val sortIndex: Int,
    val cachedAt: Long,
)
