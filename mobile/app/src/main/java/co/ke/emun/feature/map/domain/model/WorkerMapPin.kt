package co.ke.emun.feature.map.domain.model

data class WorkerMapPin(
    val userId: String,
    val fullName: String,
    val avatarUrl: String?,
    val ratingAvg: Double,
    val lat: Double,
    val lng: Double,
    val isAvailable: Boolean,
)
