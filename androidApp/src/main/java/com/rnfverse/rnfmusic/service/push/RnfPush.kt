package com.rnfverse.rnfmusic.service.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.rnfverse.logger.Logger
import com.rnfverse.rnfmusic.R

/**
 * Instant announcements through Firebase Cloud Messaging.
 *
 * Every install subscribes to the topic [TOPIC]. In the Firebase console, create a notification and
 * target that topic: it reaches all phones within seconds. Nothing is sent to anyone but your own
 * Firebase project (Google delivers the message). If no google-services.json was added to the build,
 * Firebase is not initialised and [start] does nothing.
 */
object RnfPush {
    const val TOPIC = "all"
    const val CHANNEL_ID = "rnf_announcements"

    private const val TAG = "RnfPush"

    // Everything below is logged at warning level so it shows up in Settings -> App log.
    fun start(context: Context) {
        runCatching {
            createChannel(context)
            if (FirebaseApp.getApps(context).isEmpty()) {
                Logger.w(TAG, "Push OFF: Firebase is not initialised (this build has no matching google-services.json)")
                return
            }
            val allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
            Logger.w(TAG, "Push ON. Notifications allowed for the app: $allowed")
            FirebaseMessaging.getInstance().subscribeToTopic(TOPIC).addOnCompleteListener {
                Logger.w(TAG, "Subscribed to topic '$TOPIC': ${it.isSuccessful} ${it.exception?.message.orEmpty()}")
            }
            // The token lets you send a test message to this phone only (Firebase console -> test message).
            FirebaseMessaging.getInstance().token.addOnCompleteListener {
                // Only the tail of the token is logged: logs can be shared, and a full token identifies this phone to the push service.
                Logger.w(TAG, "FCM token: ${if (it.isSuccessful) "..." + it.result.takeLast(6) else "failed: ${it.exception?.message}"}")
            }
        }.onFailure { Logger.w(TAG, "Push not started: ${it.message}") }
    }

    fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Announcements", NotificationManager.IMPORTANCE_DEFAULT),
        )
    }
}

class RnfMessagingService : FirebaseMessagingService() {
    // Messages sent from the Firebase console while the app is closed or in the background are drawn by
    // the system itself. This runs when the app is open, and for messages that carry only data.
    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body = message.notification?.body ?: message.data["body"].orEmpty()
        val url = message.data["url"]
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        RnfPush.createChannel(this)
        val open =
            if (url.isNullOrBlank()) {
                packageManager.getLaunchIntentForPackage(packageName)
            } else {
                Intent(Intent.ACTION_VIEW, url.toUri())
            }?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val pending =
            PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification =
            NotificationCompat
                .Builder(this, RnfPush.CHANNEL_ID)
                .setSmallIcon(R.drawable.mono)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
        NotificationManagerCompat.from(this).notify(System.currentTimeMillis().toInt(), notification)
    }

    override fun onNewToken(token: String) {
        // Topic subscriptions follow the new token automatically once subscribed again.
        RnfPush.start(this)
    }
}
