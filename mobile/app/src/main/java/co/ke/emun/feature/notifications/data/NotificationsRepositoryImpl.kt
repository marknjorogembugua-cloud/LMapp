package co.ke.emun.feature.notifications.data

import co.ke.emun.feature.notifications.domain.model.AppNotification
import co.ke.emun.feature.notifications.domain.repository.NotificationsRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.auth.auth
import io.github.jan_tennert.supabase.postgrest.postgrest
import io.github.jan_tennert.supabase.postgrest.query.Order
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

// No Room cache for this module (unlike bookings/chat/search): notifications
// are read-mostly, low-value offline, and the source of truth is refreshed
// on every screen open, so a network-only repository is a deliberate
// simplification rather than a gap — see docs/ARCHITECTURE.md §2.5, which
// scopes offline-first to browsing/booking/chat, not this list.
@Singleton
class NotificationsRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
) : NotificationsRepository {

    override suspend fun getNotifications(): Result<List<AppNotification>> = runCatching {
        supabase.postgrest.from("notifications")
            .select { order("created_at", Order.DESCENDING); limit(50) }
            .decodeList<NotificationRowDto>()
            .map {
                AppNotification(
                    id = it.id,
                    type = it.type,
                    title = it.title,
                    body = it.body,
                    isRead = it.readStatus == "read",
                    createdAtEpochMillis = Instant.parse(it.createdAt).toEpochMilli(),
                )
            }
    }

    override suspend fun markRead(notificationId: String): Result<Unit> = runCatching {
        supabase.postgrest.from("notifications")
            .update(UpdateReadStatusDto()) { filter { eq("id", notificationId) } }
        Unit
    }

    override suspend fun markAllRead(): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        supabase.postgrest.from("notifications")
            .update(UpdateReadStatusDto()) { filter { eq("user_id", userId); eq("read_status", "unread") } }
        Unit
    }

    override suspend fun registerDeviceToken(fcmToken: String): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        // device_tokens.id is the PK (auto-generated), but fcm_token has its
        // own unique constraint — the upsert must target THAT column for
        // conflict resolution, or a re-registration of the same token (e.g.
        // token refresh callback firing twice) inserts a duplicate row
        // instead of updating.
        supabase.postgrest.from("device_tokens")
            .upsert(InsertDeviceTokenDto(userId, fcmToken)) { onConflict = "fcm_token" }
        Unit
    }

    override suspend fun deregisterDeviceToken(fcmToken: String): Result<Unit> = runCatching {
        supabase.postgrest.from("device_tokens").delete { filter { eq("fcm_token", fcmToken) } }
        Unit
    }
}
