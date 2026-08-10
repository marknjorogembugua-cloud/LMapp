package co.ke.emun.core.notifications

import android.app.PendingIntent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import co.ke.emun.MainActivity
import co.ke.emun.R
import co.ke.emun.feature.notifications.domain.usecase.RegisterDeviceToken
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Receives FCM pushes sent by the `booking-notify` Edge Function (see
 * docs/ARCHITECTURE.md §3.6). Registered in AndroidManifest.xml; requires
 * `google-services.json` to actually receive anything — see
 * mobile/README.md.
 */
@AndroidEntryPoint
class EmunMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var registerDeviceToken: RegisterDeviceToken

    private val serviceScope = CoroutineScope(Dispatchers.IO)

    override fun onNewToken(token: String) {
        serviceScope.launch { registerDeviceToken(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body = message.notification?.body ?: message.data["body"]

        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            android.content.Intent(this, MainActivity::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(this, BOOKING_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(R.drawable.ic_notification)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(this).notify(System.currentTimeMillis().toInt(), notification)
    }
}
