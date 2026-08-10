package co.ke.emun.feature.onboardingworker.domain.usecase

import co.ke.emun.feature.onboardingworker.domain.model.VerificationStatusInfo
import co.ke.emun.feature.onboardingworker.domain.repository.VerificationRepository
import javax.inject.Inject

class GetOwnVerificationStatus @Inject constructor(
    private val repository: VerificationRepository,
) {
    suspend operator fun invoke(): Result<VerificationStatusInfo> = repository.getOwnVerificationStatus()
}
