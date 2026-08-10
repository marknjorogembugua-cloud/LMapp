package co.ke.emun.feature.trustbadges.data

import co.ke.emun.feature.trustbadges.domain.repository.TrustBadgeRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class TrustBadgeModule {
    @Binds
    abstract fun bindTrustBadgeRepository(impl: TrustBadgeRepositoryImpl): TrustBadgeRepository
}
