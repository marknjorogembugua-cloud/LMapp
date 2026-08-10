package co.ke.emun.feature.profileworker.domain.usecase

import co.ke.emun.feature.profileworker.domain.repository.WorkerProfileRepository
import javax.inject.Inject

class ToggleWorkerPaused @Inject constructor(
    private val repository: WorkerProfileRepository,
) {
    suspend operator fun invoke(paused: Boolean): Result<Unit> = repository.setPaused(paused)
}
