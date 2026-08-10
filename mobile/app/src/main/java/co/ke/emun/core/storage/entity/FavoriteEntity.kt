package co.ke.emun.core.storage.entity

import androidx.room.Entity

/**
 * Membership-only ("is worker X favorited by customer Y") — the actual
 * favorited-worker display data (name, avatar, rating, etc. for the
 * favorites list screen) is cached separately in [WorkerSummaryEntity]
 * under listKey `"favorites"`, the same pattern every other worker list
 * uses, rather than duplicating those fields here.
 */
@Entity(tableName = "favorites", primaryKeys = ["customerId", "workerId"])
data class FavoriteEntity(
    val customerId: String,
    val workerId: String,
    val cachedAt: Long,
)
