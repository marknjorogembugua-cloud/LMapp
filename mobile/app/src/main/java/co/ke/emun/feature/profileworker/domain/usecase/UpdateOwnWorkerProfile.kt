package co.ke.emun.feature.profileworker.domain.usecase

import co.ke.emun.feature.profileworker.domain.model.WorkerProfileUpdate
import co.ke.emun.feature.profileworker.domain.repository.WorkerProfileRepository
import javax.inject.Inject

class UpdateOwnWorkerProfile @Inject constructor(
    private val repository: WorkerProfileRepository,
) {
    suspend operator fun invoke(update: WorkerProfileUpdate): Result<Unit> {
        if (update.yearsExperience < 0) {
            return Result.failure(IllegalArgumentException("Years of experience can't be negative"))
        }
        if (update.startingPriceCents != null && update.startingPriceCents <= 0) {
            return Result.failure(IllegalArgumentException("Starting price must be greater than zero"))
        }
        return repository.updateOwnProfile(update)
    }
}
