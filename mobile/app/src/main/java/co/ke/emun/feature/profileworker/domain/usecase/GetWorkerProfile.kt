package co.ke.emun.feature.profileworker.domain.usecase

import co.ke.emun.feature.profileworker.domain.model.WorkerProfileDetail
import co.ke.emun.feature.profileworker.domain.repository.WorkerProfileRepository
import javax.inject.Inject

class GetWorkerProfile @Inject constructor(
    private val repository: WorkerProfileRepository,
) {
    suspend operator fun invoke(workerId: String): Result<WorkerProfileDetail> = repository.getWorkerProfile(workerId)
}
