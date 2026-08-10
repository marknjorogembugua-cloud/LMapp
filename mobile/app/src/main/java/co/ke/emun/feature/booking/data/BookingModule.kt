package co.ke.emun.feature.booking.data

import co.ke.emun.core.storage.sync.SyncQueueHandler
import co.ke.emun.feature.booking.domain.repository.BookingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
abstract class BookingModule {
    @Binds
    abstract fun bindBookingRepository(impl: BookingRepositoryImpl): BookingRepository

    @Binds
    @IntoSet
    abstract fun bindBookingSyncHandler(impl: BookingSyncHandler): SyncQueueHandler
}
