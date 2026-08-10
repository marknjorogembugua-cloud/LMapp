package co.ke.emun.feature.trustbadges.domain.repository

import co.ke.emun.feature.trustbadges.domain.model.TrustBadge

interface TrustBadgeRepository {
    suspend fun getBadgesForWorker(workerId: String): Result<List<TrustBadge>>
}
