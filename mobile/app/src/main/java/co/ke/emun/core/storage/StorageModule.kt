package co.ke.emun.core.storage

import android.content.Context
import androidx.room.Room
import co.ke.emun.core.storage.dao.BookingDao
import co.ke.emun.core.storage.dao.CategoryDao
import co.ke.emun.core.storage.dao.ChatConversationDao
import co.ke.emun.core.storage.dao.ChatMessageDao
import co.ke.emun.core.storage.dao.FavoriteDao
import co.ke.emun.core.storage.dao.SyncQueueDao
import co.ke.emun.core.storage.dao.WorkerSummaryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): EmunDatabase =
        Room.databaseBuilder(context, EmunDatabase::class.java, "emun.db")
            // Offline cache only (never the source of truth for auth/money) —
            // safe to drop and rebuild from the server on a schema bump
            // rather than hand-writing migrations at this stage.
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideCategoryDao(db: EmunDatabase): CategoryDao = db.categoryDao()

    @Provides
    fun provideWorkerSummaryDao(db: EmunDatabase): WorkerSummaryDao = db.workerSummaryDao()

    @Provides
    fun provideBookingDao(db: EmunDatabase): BookingDao = db.bookingDao()

    @Provides
    fun provideChatConversationDao(db: EmunDatabase): ChatConversationDao = db.chatConversationDao()

    @Provides
    fun provideChatMessageDao(db: EmunDatabase): ChatMessageDao = db.chatMessageDao()

    @Provides
    fun provideFavoriteDao(db: EmunDatabase): FavoriteDao = db.favoriteDao()

    @Provides
    fun provideSyncQueueDao(db: EmunDatabase): SyncQueueDao = db.syncQueueDao()
}
