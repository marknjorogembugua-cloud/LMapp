package co.ke.emun.feature.trustbadges.domain.usecase

import co.ke.emun.feature.trustbadges.domain.model.TrustBadge
import co.ke.emun.feature.trustbadges.domain.repository.TrustBadgeRepository
import javax.inject.Inject

class GetWorkerBadges @Inject constructor(
    private val repository: TrustBadgeRepository,
) {
    suspend operator fun invoke(workerId: String): Result<List<TrustBadge>> = repository.getBadgesForWorker(workerId)
}
