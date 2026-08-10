package co.ke.emun.core.storage.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import co.ke.emun.core.storage.entity.SyncQueueEntity

@Dao
interface SyncQueueDao {
    @Insert
    suspend fun enqueue(entry: SyncQueueEntity): Long

    @Query("SELECT * FROM sync_queue ORDER BY createdAt ASC")
    suspend fun all(): List<SyncQueueEntity>

    @Query("DELETE FROM sync_queue WHERE id = :id")
    suspend fun remove(id: Long)

    @Query("UPDATE sync_queue SET retryCount = retryCount + 1, lastError = :error WHERE id = :id")
    suspend fun recordFailure(id: Long, error: String)

    @Query("SELECT COUNT(*) FROM sync_queue")
    suspend fun count(): Int
}
