package co.ke.emun.feature.home.domain.repository

import co.ke.emun.feature.home.domain.model.HomeFeed

interface HomeRepository {
    suspend fun getHomeFeed(lat: Double?, lng: Double?): Result<HomeFeed>
}
