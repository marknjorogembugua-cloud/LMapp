package co.ke.emun.feature.map.domain.repository

import co.ke.emun.feature.map.domain.model.WorkerMapPin

interface MapRepository {
    suspend fun getNearbyWorkerPins(lat: Double, lng: Double, radiusKm: Double): Result<List<WorkerMapPin>>
}
