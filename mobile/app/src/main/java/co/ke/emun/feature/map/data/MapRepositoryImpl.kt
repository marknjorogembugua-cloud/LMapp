package co.ke.emun.feature.map.data

import co.ke.emun.feature.map.domain.model.WorkerMapPin
import co.ke.emun.feature.map.domain.repository.MapRepository
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MapRepositoryImpl @Inject constructor(
    private val functions: FirebaseFunctions,
) : MapRepository {

    override suspend fun getNearbyWorkerPins(lat: Double, lng: Double, radiusKm: Double): Result<List<WorkerMapPin>> = runCatching {
        val result = functions.getHttpsCallable("getNearbyWorkerPins")
            .call(mapOf("lat" to lat, "lng" to lng, "radiusKm" to radiusKm))
            .await()
        val rows = (result.data as? List<Any?>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()
        rows.map {
            WorkerMapPin(
                userId = it["userId"] as? String ?: "",
                fullName = it["fullName"] as? String ?: "",
                avatarUrl = it["avatarUrl"] as? String,
                ratingAvg = (it["ratingAvg"] as? Number)?.toDouble() ?: 0.0,
                lat = (it["lat"] as? Number)?.toDouble() ?: 0.0,
                lng = (it["lng"] as? Number)?.toDouble() ?: 0.0,
                isAvailable = it["isAvailable"] as? Boolean ?: true,
            )
        }
    }
}
