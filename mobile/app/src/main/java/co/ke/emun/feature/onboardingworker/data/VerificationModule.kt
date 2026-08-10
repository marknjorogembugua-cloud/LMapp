package co.ke.emun.feature.onboardingworker.data

import co.ke.emun.feature.onboardingworker.domain.repository.VerificationRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class VerificationModule {
    @Binds
    abstract fun bindVerificationRepository(impl: VerificationRepositoryImpl): VerificationRepository
}
