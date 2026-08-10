package co.ke.emun.feature.profileworker.data

import co.ke.emun.feature.profileworker.domain.repository.WorkerProfileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class WorkerProfileModule {
    @Binds
    abstract fun bindWorkerProfileRepository(impl: WorkerProfileRepositoryImpl): WorkerProfileRepository
}
