package co.ke.emun.core.storage.sync

/**
 * A feature module implements this and contributes it via a Hilt
 * `@IntoSet` multibinding (see e.g. feature/booking's DI module) so
 * core/storage never needs to know about feature-layer types — SyncWorker
 * just dispatches each queued entry to whichever handler's [entityType]
 * matches, per docs/ARCHITECTURE.md §2.5.
 */
interface SyncQueueHandler {
    val entityType: String

    /** Throw to signal failure — SyncWorker records it and retries later
     * rather than dropping the queued write. */
    suspend fun process(payloadJson: String)
}
