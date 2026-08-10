package co.ke.emun.feature.onboardingworker.domain.usecase

import co.ke.emun.feature.onboardingworker.domain.repository.VerificationRepository
import javax.inject.Inject

class EnsureWorkerProfileExists @Inject constructor(
    private val repository: VerificationRepository,
) {
    suspend operator fun invoke(): Result<Unit> = repository.ensureWorkerProfileExists()
}
