package co.ke.emun.core.storage.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import co.ke.emun.core.storage.entity.WorkerSummaryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkerSummaryDao {
    @Query("SELECT * FROM worker_summaries WHERE listKey = :listKey ORDER BY sortIndex ASC")
    fun observeList(listKey: String): Flow<List<WorkerSummaryEntity>>

    @Query("SELECT * FROM worker_summaries WHERE listKey = :listKey ORDER BY sortIndex ASC")
    suspend fun getListOnce(listKey: String): List<WorkerSummaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(workers: List<WorkerSummaryEntity>)

    @Query("DELETE FROM worker_summaries WHERE listKey = :listKey")
    suspend fun clearList(listKey: String)

    @Query("DELETE FROM worker_summaries WHERE listKey = :listKey AND userId = :userId")
    suspend fun deleteFromList(listKey: String, userId: String)

    @Transaction
    suspend fun replaceList(listKey: String, workers: List<WorkerSummaryEntity>) {
        clearList(listKey)
        upsertAll(workers)
    }
}
