package com.example.data.notification

import android.util.Log
import com.example.data.local.session.UserSessionManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.example.R

private const val TAG = "KrishakFcmService"

class KrishakSathiMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            ?: UserSessionManager.getSession(applicationContext)?.userId
        if (uid.isNullOrBlank()) return
        val notifManager = OrderNotificationManager(applicationContext)
        runCatching {
            val dbId = getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
                .collection("user_notification_tokens")
                .document(uid)
                .set(
                    mapOf(
                        "userId" to uid,
                        "fcmToken" to token,
                        "notificationsEnabled" to notifManager.hasNotificationPermission(),
                        "preferences" to notifManager.getPreferences().toMap(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
        }.onFailure {
            Log.w(TAG, "Unable to persist refreshed FCM token: ${it.message}")
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val orderId = data["orderId"].orEmpty().ifBlank { "order_push" }
        val eventType = data["eventType"].orEmpty().ifBlank { "STATUS_UPDATE" }
        val title = message.notification?.title ?: data["title"].orEmpty().ifBlank { "Krishak Sathi Update" }
        val body = message.notification?.body ?: data["body"].orEmpty().ifBlank { "Open Krishak Sathi to view your update." }
        val notifManager = OrderNotificationManager(applicationContext)
        when (eventType.uppercase()) {
            "CHAT_MESSAGE" -> notifManager.showConnectAlert(
                dedupId = data["conversationId"].orEmpty().ifBlank { orderId },
                category = NotificationCategory.CHAT_MESSAGES,
                targetRoute = "#connect",
                title = title,
                body = body
            )
            "CROP_OFFER" -> notifManager.showConnectAlert(
                dedupId = orderId,
                category = NotificationCategory.CROP_OFFERS,
                targetRoute = "#marketplace",
                title = title,
                body = body
            )
            "MACHINERY_INQUIRY" -> notifManager.showConnectAlert(
                dedupId = orderId,
                category = NotificationCategory.MACHINERY_INQUIRIES,
                targetRoute = "#connect",
                title = title,
                body = body
            )
            "EXPERT_REPLY" -> notifManager.showConnectAlert(
                dedupId = orderId,
                category = NotificationCategory.EXPERT_REPLIES,
                targetRoute = "#connect",
                title = title,
                body = body
            )
            "PARTNER_UPDATE" -> notifManager.showConnectAlert(
                dedupId = orderId,
                category = NotificationCategory.PARTNER_UPDATES,
                targetRoute = "#partner-dashboard",
                title = title,
                body = body
            )
            else -> notifManager.showLocalNotificationOnce(
                orderId = orderId,
                eventType = eventType,
                title = title,
                body = body
            )
        }
    }
}
