package co.ke.emun.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.content.getSystemService

const val BOOKING_CHANNEL_ID = "bookings"

/** Called once from EmunApp.onCreate() — see docs/SRS.md FR-NOTIF-1 for the
 * event types this covers (booking lifecycle, payments, reviews). A single
 * channel is enough at this stage; split further only if users actually ask
 * to mute one category but not another. */
fun createNotificationChannels(context: Context) {
    val channel = NotificationChannel(
        BOOKING_CHANNEL_ID,
        "Bookings & payments",
        NotificationManager.IMPORTANCE_HIGH,
    ).apply {
        description = "New booking requests, status updates, and payment confirmations"
    }
    context.getSystemService<NotificationManager>()?.createNotificationChannel(channel)
}
