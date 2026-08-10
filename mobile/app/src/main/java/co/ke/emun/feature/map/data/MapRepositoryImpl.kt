package co.ke.emun.feature.map.data

import co.ke.emun.feature.map.domain.model.WorkerMapPin
import co.ke.emun.feature.map.domain.repository.MapRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class WorkerMapPinDto(
    @SerialName("user_id") val userId: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    val lat: Double,
    val lng: Double,
    @SerialName("is_available") val isAvailable: Boolean,
)

@Singleton
class MapRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
) : MapRepository {

    override suspend fun getNearbyWorkerPins(lat: Double, lng: Double, radiusKm: Double): Result<List<WorkerMapPin>> =
        runCatching {
            supabase.postgrest.rpc(
                "map_nearby_workers",
                buildJsonObject {
                    put("p_lat", JsonPrimitive(lat))
                    put("p_lng", JsonPrimitive(lng))
                    put("p_radius_km", JsonPrimitive(radiusKm))
                },
            ).decodeList<WorkerMapPinDto>().map {
                WorkerMapPin(
                    userId = it.userId,
                    fullName = it.fullName,
                    avatarUrl = it.avatarUrl,
                    ratingAvg = it.ratingAvg,
                    lat = it.lat,
                    lng = it.lng,
                    isAvailable = it.isAvailable,
                )
            }
        }
}
