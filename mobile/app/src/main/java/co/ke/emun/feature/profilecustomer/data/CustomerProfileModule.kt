package co.ke.emun.feature.profilecustomer.data

import co.ke.emun.feature.profilecustomer.domain.repository.CustomerProfileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class CustomerProfileModule {
    @Binds
    abstract fun bindCustomerProfileRepository(impl: CustomerProfileRepositoryImpl): CustomerProfileRepository
}
