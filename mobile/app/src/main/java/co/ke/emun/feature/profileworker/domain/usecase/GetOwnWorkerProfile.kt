package co.ke.emun.feature.profileworker.domain.usecase

import co.ke.emun.feature.profileworker.domain.model.WorkerProfileDetail
import co.ke.emun.feature.profileworker.domain.repository.WorkerProfileRepository
import javax.inject.Inject

class GetOwnWorkerProfile @Inject constructor(
    private val repository: WorkerProfileRepository,
) {
    suspend operator fun invoke(): Result<WorkerProfileDetail> = repository.getOwnWorkerProfile()
}
