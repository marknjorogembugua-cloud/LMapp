package co.ke.emun.feature.chat.data

import co.ke.emun.core.storage.sync.SyncQueueHandler
import co.ke.emun.feature.chat.domain.repository.ChatRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
abstract class ChatModule {
    @Binds
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository

    @Binds
    @IntoSet
    abstract fun bindChatSyncHandler(impl: ChatSyncHandler): SyncQueueHandler
}
