package co.ke.emun.core.storage

import androidx.room.Database
import androidx.room.RoomDatabase
import co.ke.emun.core.storage.dao.BookingDao
import co.ke.emun.core.storage.dao.CategoryDao
import co.ke.emun.core.storage.dao.ChatConversationDao
import co.ke.emun.core.storage.dao.ChatMessageDao
import co.ke.emun.core.storage.dao.FavoriteDao
import co.ke.emun.core.storage.dao.SyncQueueDao
import co.ke.emun.core.storage.dao.WorkerSummaryDao
import co.ke.emun.core.storage.entity.BookingEntity
import co.ke.emun.core.storage.entity.CategoryEntity
import co.ke.emun.core.storage.entity.ChatConversationEntity
import co.ke.emun.core.storage.entity.ChatMessageEntity
import co.ke.emun.core.storage.entity.FavoriteEntity
import co.ke.emun.core.storage.entity.SyncQueueEntity
import co.ke.emun.core.storage.entity.WorkerSummaryEntity

@Database(
    entities = [
        CategoryEntity::class,
        WorkerSummaryEntity::class,
        BookingEntity::class,
        ChatConversationEntity::class,
        ChatMessageEntity::class,
        FavoriteEntity::class,
        SyncQueueEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class EmunDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun workerSummaryDao(): WorkerSummaryDao
    abstract fun bookingDao(): BookingDao
    abstract fun chatConversationDao(): ChatConversationDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun syncQueueDao(): SyncQueueDao
}
