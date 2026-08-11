package co.ke.emun.core.data

import co.ke.emun.core.model.Category
import co.ke.emun.core.model.WorkerSummary

// Callable Cloud Functions return raw Any? (Map/List, matching the JSON
// response) rather than a typed decode the way Postgrest's decodeList<T>()
// did — these helpers centralize the casting instead of repeating it in
// every feature that calls searchWorkers/getHomeFeed/getNearbyWorkerPins.

@Suppress("UNCHECKED_CAST")
fun Any?.asMap(): Map<String, Any?> = this as? Map<String, Any?> ?: emptyMap()

@Suppress("UNCHECKED_CAST")
fun Any?.asMapList(): List<Map<String, Any?>> = (this as? List<Any?>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()

fun Map<String, Any?>.toWorkerSummary(): WorkerSummary = WorkerSummary(
    userId = this["id"] as? String ?: this["userId"] as? String ?: "",
    fullName = this["fullName"] as? String ?: "",
    avatarUrl = this["avatarUrl"] as? String,
    businessName = this["businessName"] as? String,
    primaryCategoryId = this["primaryCategoryId"] as? String,
    startingPriceCents = (this["startingPriceCents"] as? Number)?.toInt(),
    ratingAvg = (this["ratingAvg"] as? Number)?.toDouble() ?: 0.0,
    ratingCount = (this["ratingCount"] as? Number)?.toInt() ?: 0,
    completedJobsCount = (this["completedJobsCount"] as? Number)?.toInt() ?: 0,
    yearsExperience = (this["yearsExperience"] as? Number)?.toInt() ?: 0,
    isVerified = this["verificationStatus"] == "approved",
    emergencyService = this["emergencyService"] as? Boolean ?: false,
    distanceKm = (this["distanceKm"] as? Number)?.toDouble(),
)

fun Map<String, Any?>.toCategory(): Category = Category(
    id = this["id"] as? String ?: "",
    name = this["name"] as? String ?: "",
    slug = this["slug"] as? String ?: "",
    iconUrl = this["iconUrl"] as? String,
    sortOrder = (this["sortOrder"] as? Number)?.toInt() ?: 0,
)
