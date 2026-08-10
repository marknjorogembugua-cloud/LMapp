package co.ke.emun.feature.map.domain.usecase

import co.ke.emun.feature.map.domain.model.WorkerMapPin
import co.ke.emun.feature.map.domain.repository.MapRepository
import javax.inject.Inject

class GetNearbyWorkerPins @Inject constructor(
    private val repository: MapRepository,
) {
    suspend operator fun invoke(lat: Double, lng: Double, radiusKm: Double = 25.0): Result<List<WorkerMapPin>> =
        repository.getNearbyWorkerPins(lat, lng, radiusKm)
}
