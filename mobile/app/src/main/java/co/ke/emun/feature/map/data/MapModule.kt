package co.ke.emun.feature.map.data

import co.ke.emun.feature.map.domain.repository.MapRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class MapModule {
    @Binds
    abstract fun bindMapRepository(impl: MapRepositoryImpl): MapRepository
}
