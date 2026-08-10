package co.ke.emun.core.storage.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import co.ke.emun.core.storage.dao.SyncQueueDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Drains `sync_queue` in FIFO order whenever WorkManager decides
 * conditions are met (see [SyncScheduler] for the NetworkType.CONNECTED
 * constraint) — offline writes made in feature/booking, feature/chat, etc.
 * get flushed here without any of those modules needing to know about
 * WorkManager directly.
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncQueueDao: SyncQueueDao,
    private val handlers: Set<@JvmSuppressWildcards SyncQueueHandler>,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val handlersByType = handlers.associateBy { it.entityType }
        var anyFailure = false

        for (entry in syncQueueDao.all()) {
            val handler = handlersByType[entry.entityType]
            if (handler == null) {
                // No registered handler for this entityType — drop it rather
                // than retry forever; this shouldn't happen outside of a
                // build where a feature module's DI binding was removed.
                syncQueueDao.remove(entry.id)
                continue
            }
            try {
                handler.process(entry.payloadJson)
                syncQueueDao.remove(entry.id)
            } catch (t: Throwable) {
                syncQueueDao.recordFailure(entry.id, t.message ?: "unknown error")
                anyFailure = true
            }
        }

        return if (anyFailure) Result.retry() else Result.success()
    }
}
