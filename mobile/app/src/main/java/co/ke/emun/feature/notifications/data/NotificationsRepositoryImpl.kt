package co.ke.emun.feature.notifications.data

import co.ke.emun.feature.notifications.domain.model.AppNotification
import co.ke.emun.feature.notifications.domain.repository.NotificationsRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationsRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : NotificationsRepository {

    override suspend fun getNotifications(): Result<List<AppNotification>> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        firestore.collection("notifications").whereEqualTo("userId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING).limit(50)
            .get().await()
            .documents.map { doc ->
                AppNotification(
                    id = doc.id, type = doc.getString("type") ?: "", title = doc.getString("title") ?: "",
                    body = doc.getString("body"), isRead = doc.getString("readStatus") == "read",
                    createdAtEpochMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                )
            }
    }

    override suspend fun markRead(notificationId: String): Result<Unit> = runCatching {
        firestore.collection("notifications").document(notificationId).update("readStatus", "read").await()
    }

    override suspend fun markAllRead(): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val unread = firestore.collection("notifications").whereEqualTo("userId", uid).whereEqualTo("readStatus", "unread").get().await()
        val batch = firestore.batch()
        unread.documents.forEach { batch.update(it.reference, "readStatus", "read") }
        batch.commit().await()
    }

    override suspend fun registerDeviceToken(fcmToken: String): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        firestore.collection("deviceTokens").document(fcmToken)
            .set(mapOf("userId" to uid, "platform" to "android", "createdAt" to com.google.firebase.Timestamp.now()))
            .await()
    }

    override suspend fun deregisterDeviceToken(fcmToken: String): Result<Unit> = runCatching {
        firestore.collection("deviceTokens").document(fcmToken).delete().await()
    }
}
