package co.ke.emun.core.storage.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A pending offline write, flushed in [createdAt] order by SyncWorker (see
 * core/storage/sync/SyncWorker.kt) once connectivity returns — see
 * docs/ARCHITECTURE.md §2.5.
 *
 * [entityType] is a dotted handler key (e.g. "booking.create",
 * "chat.send_message") that SyncWorker dispatches to the matching
 * [co.ke.emun.core.storage.sync.SyncQueueHandler] — feature modules
 * register their own handler rather than core/storage knowing about every
 * feature, keeping the dependency direction feature -> core, not the
 * reverse.
 */
@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val payloadJson: String,
    val createdAt: Long,
    val retryCount: Int = 0,
    val lastError: String? = null,
)
