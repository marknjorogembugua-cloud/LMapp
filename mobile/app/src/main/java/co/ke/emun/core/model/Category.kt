package co.ke.emun.core.model

/** Shared across feature/home, feature/search, and feature/profileworker's
 * category picker — same reasoning as WorkerSummary. */
data class Category(
    val id: String,
    val name: String,
    val slug: String,
    val iconUrl: String?,
    val sortOrder: Int,
)
