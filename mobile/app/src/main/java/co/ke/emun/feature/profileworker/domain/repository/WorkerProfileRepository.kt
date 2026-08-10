package co.ke.emun.feature.profileworker.domain.repository

import co.ke.emun.feature.profileworker.domain.model.WorkerProfileDetail
import co.ke.emun.feature.profileworker.domain.model.WorkerProfileUpdate

interface WorkerProfileRepository {
    suspend fun getWorkerProfile(workerId: String): Result<WorkerProfileDetail>
    suspend fun getOwnWorkerProfile(): Result<WorkerProfileDetail>
    suspend fun updateOwnProfile(update: WorkerProfileUpdate): Result<Unit>
    suspend fun setPaused(paused: Boolean): Result<Unit>
}
