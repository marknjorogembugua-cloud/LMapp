package co.ke.emun.feature.home.domain.usecase

import co.ke.emun.feature.home.domain.model.HomeFeed
import co.ke.emun.feature.home.domain.repository.HomeRepository
import javax.inject.Inject

class GetHomeFeed @Inject constructor(
    private val repository: HomeRepository,
) {
    suspend operator fun invoke(lat: Double?, lng: Double?): Result<HomeFeed> = repository.getHomeFeed(lat, lng)
}
