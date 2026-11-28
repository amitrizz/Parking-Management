package com.parkingmanager.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.parkingmanager.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_ID = "parking_expiry_channel"
    }

    fun ensureChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(channel)
    }

    fun showExpiryNotification(vehicleNumber: String, parkingId: Long) {
        postNotification(
            id = (parkingId * 10 + 1).toInt(),
            title = context.getString(R.string.notif_expiry_title),
            body = "$vehicleNumber — मासिक पार्किंग आज समाप्त हो गई है। कृपया नवीनीकरण करें।"
        )
    }

    fun showReminderNotification(vehicleNumber: String, parkingId: Long, dayNumber: Int) {
        postNotification(
            id = (parkingId * 10 + 1 + dayNumber).toInt(),
            title = context.getString(R.string.notif_reminder_title),
            body = "$vehicleNumber — ग्रेस पीरियड दिन $dayNumber/3। कृपया भुगतान दर्ज करें।"
        )
    }

    fun showInactiveNotification(vehicleNumber: String, parkingId: Long) {
        postNotification(
            id = (parkingId * 10 + 9).toInt(),
            title = context.getString(R.string.notif_inactive_title),
            body = "$vehicleNumber — भुगतान न होने के कारण पार्किंग निष्क्रिय हो गई है।"
        )
    }

    private fun postNotification(id: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(id, notification)
    }
}

