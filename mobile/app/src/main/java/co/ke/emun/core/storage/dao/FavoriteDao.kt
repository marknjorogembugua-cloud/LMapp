package co.ke.emun.core.storage.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import co.ke.emun.core.storage.entity.FavoriteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites WHERE customerId = :customerId ORDER BY cachedAt DESC")
    fun observeAll(customerId: String): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE customerId = :customerId AND workerId = :workerId)")
    fun observeIsFavorite(customerId: String, workerId: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE customerId = :customerId AND workerId = :workerId")
    suspend fun delete(customerId: String, workerId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(favorites: List<FavoriteEntity>)

    @Query("DELETE FROM favorites WHERE customerId = :customerId")
    suspend fun clear(customerId: String)
}
