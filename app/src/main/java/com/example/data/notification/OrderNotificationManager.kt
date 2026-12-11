package com.example.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.NurseryOrderNotification
import com.example.data.model.NurseryOrderStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "OrderNotificationMgr"

enum class NotificationCategory {
    CHAT_MESSAGES,
    CROP_OFFERS,
    MACHINERY_INQUIRIES,
    NURSERY_ORDERS,
    EXPERT_REPLIES,
    PARTNER_UPDATES
}

data class UserNotificationPreferences(
    val chatMessages: Boolean = true,
    val cropOffers: Boolean = true,
    val machineryInquiries: Boolean = true,
    val nurseryOrders: Boolean = true,
    val expertReplies: Boolean = true,
    val partnerUpdates: Boolean = true
) {
    fun isEnabled(category: NotificationCategory): Boolean = when (category) {
        NotificationCategory.CHAT_MESSAGES -> chatMessages
        NotificationCategory.CROP_OFFERS -> cropOffers
        NotificationCategory.MACHINERY_INQUIRIES -> machineryInquiries
        NotificationCategory.NURSERY_ORDERS -> nurseryOrders
        NotificationCategory.EXPERT_REPLIES -> expertReplies
        NotificationCategory.PARTNER_UPDATES -> partnerUpdates
    }

    fun toMap(): Map<String, Boolean> = mapOf(
        "chatMessages" to chatMessages,
        "cropOffers" to cropOffers,
        "machineryInquiries" to machineryInquiries,
        "nurseryOrders" to nurseryOrders,
        "expertReplies" to expertReplies,
        "partnerUpdates" to partnerUpdates
    )
}

class OrderNotificationManager(private val context: Context) {

    companion object {
        const val CHANNEL_ID_NURSERY_ORDERS = "krishak_nursery_orders"
        const val CHANNEL_ID_CONNECT_ALERTS = "krishak_connect_alerts"
        private const val PREF_NAME = "krishak_order_notifications_pref"
        private const val KEY_DELIVERED_KEYS = "key_dedup_notifs"
        private const val KEY_LOCAL_NOTIFS = "key_local_notifs"
        private const val KEY_PREF_CHAT = "pref_notif_chat_messages"
        private const val KEY_PREF_CROP = "pref_notif_crop_offers"
        private const val KEY_PREF_MACHINERY = "pref_notif_machinery_inquiries"
        private const val KEY_PREF_NURSERY = "pref_notif_nursery_orders"
        private const val KEY_PREF_EXPERT = "pref_notif_expert_replies"
        private const val KEY_PREF_PARTNER = "pref_notif_partner_updates"
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val _localNotificationsFlow = MutableStateFlow<List<NurseryOrderNotification>>(loadLocalNotifications())
    private val _preferencesFlow = MutableStateFlow(loadPreferences())

    private val db: FirebaseFirestore? by lazy {
        try {
            val dbId = context.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        } catch (e: Exception) {
            Log.e(TAG, "Firestore init failed: ${e.message}")
            null
        }
    }

    fun getPreferences(): UserNotificationPreferences = _preferencesFlow.value

    fun observePreferences(): Flow<UserNotificationPreferences> = _preferencesFlow.asStateFlow()

    suspend fun updatePreferences(updated: UserNotificationPreferences): Result<Unit> {
        prefs.edit()
            .putBoolean(KEY_PREF_CHAT, updated.chatMessages)
            .putBoolean(KEY_PREF_CROP, updated.cropOffers)
            .putBoolean(KEY_PREF_MACHINERY, updated.machineryInquiries)
            .putBoolean(KEY_PREF_NURSERY, updated.nurseryOrders)
            .putBoolean(KEY_PREF_EXPERT, updated.expertReplies)
            .putBoolean(KEY_PREF_PARTNER, updated.partnerUpdates)
            .apply()
        _preferencesFlow.value = updated

        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return Result.success(Unit)
        val firestore = db ?: return Result.success(Unit)
        return try {
            firestore.collection("user_notification_tokens")
                .document(authUser.uid)
                .set(
                    mapOf(
                        "userId" to authUser.uid,
                        "notificationsEnabled" to hasNotificationPermission(),
                        "preferences" to updated.toMap(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Notification preferences cloud sync deferred: ${e.message}")
            Result.failure(e)
        }
    }

    private fun loadPreferences(): UserNotificationPreferences {
        return UserNotificationPreferences(
            chatMessages = prefs.getBoolean(KEY_PREF_CHAT, true),
            cropOffers = prefs.getBoolean(KEY_PREF_CROP, true),
            machineryInquiries = prefs.getBoolean(KEY_PREF_MACHINERY, true),
            nurseryOrders = prefs.getBoolean(KEY_PREF_NURSERY, true),
            expertReplies = prefs.getBoolean(KEY_PREF_EXPERT, true),
            partnerUpdates = prefs.getBoolean(KEY_PREF_PARTNER, true)
        )
    }

    fun ensureChannelCreated() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID_NURSERY_ORDERS) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID_NURSERY_ORDERS,
                    "Nursery Order & Delivery Updates",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Real-time notifications for nursery orders, seller acceptance, dispatch, OTP handover, and delivery."
                }
                mgr.createNotificationChannel(channel)
            }
            if (mgr.getNotificationChannel(CHANNEL_ID_CONNECT_ALERTS) == null) {
                val connectChannel = NotificationChannel(
                    CHANNEL_ID_CONNECT_ALERTS,
                    "Krishak Connect Messages & Offers",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts for direct farmer/partner chats, crop buyer offers, machinery quotations, expert replies, and partner verification."
                }
                mgr.createNotificationChannel(connectChannel)
            }
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    suspend fun syncFcmTokenForCurrentUser(): Result<String> {
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            ?: return Result.failure(IllegalStateException("Sign-in required for FCM token sync"))
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        return try {
            val token = runCatching { FirebaseMessaging.getInstance().token.await() }.getOrDefault("")
            val payload = hashMapOf<String, Any>(
                "userId" to authUser.uid,
                "fcmToken" to token,
                "notificationsEnabled" to hasNotificationPermission(),
                "preferences" to getPreferences().toMap(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("user_notification_tokens").document(authUser.uid).set(payload).await()
            Result.success(token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "FCM token sync deferred: ${e.message}")
            Result.failure(e)
        }
    }

    fun observeNotificationsForUser(userId: String): Flow<List<NurseryOrderNotification>> {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return _localNotificationsFlow.asStateFlow()
        val firestore = db
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (firestore == null || authUser == null) {
            return _localNotificationsFlow.asStateFlow()
        }
        return callbackFlow {
            val reg = firestore.collection("nursery_order_notifications")
                .whereEqualTo("recipientUserId", cleanUid)
                .orderBy("createdAtMillis", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        Log.w(TAG, "Order notification listener error: ${error.message}")
                        trySend(_localNotificationsFlow.value.filter { it.recipientUserId == cleanUid })
                        return@addSnapshotListener
                    }
                    val cloudList = snap?.documents?.mapNotNull { doc ->
                        val ordId = doc.getString("orderId").orEmpty()
                        val recUid = doc.getString("recipientUserId").orEmpty()
                        val ev = doc.getString("eventType").orEmpty()
                        val title = doc.getString("title").orEmpty()
                        val body = doc.getString("body").orEmpty()
                        if (ordId.isBlank() || title.isBlank()) return@mapNotNull null
                        NurseryOrderNotification(
                            id = doc.id,
                            orderId = ordId,
                            recipientUserId = recUid,
                            eventType = ev,
                            title = title,
                            body = body,
                            isRead = doc.getBoolean("isRead") ?: false,
                            createdAtMillis = doc.getLong("createdAtMillis") ?: System.currentTimeMillis()
                        )
                    } ?: emptyList()

                    cloudList.filter { !it.isRead }.forEach { notif ->
                        showLocalNotificationOnce(
                            orderId = notif.orderId,
                            eventType = "${notif.eventType}_${notif.recipientUserId}",
                            title = notif.title,
                            body = notif.body
                        )
                    }
                    trySend(cloudList)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun publishOrderEventNotification(
        orderId: String,
        recipientUserId: String,
        eventType: String,
        title: String,
        body: String
    ): Result<Unit> {
        if (orderId.isBlank() || recipientUserId.isBlank()) return Result.success(Unit)
        val notifId = "${orderId}_${eventType}_${recipientUserId}"
        val record = NurseryOrderNotification(
            id = notifId,
            orderId = orderId,
            recipientUserId = recipientUserId,
            eventType = eventType,
            title = title,
            body = body,
            isRead = false,
            createdAtMillis = System.currentTimeMillis()
        )
        addLocalNotification(record)

        val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (currentUid == recipientUserId) {
            showLocalNotificationOnce(orderId, "${eventType}_$recipientUserId", title, body)
        }

        val firestore = db
        if (firestore != null && !currentUid.isNullOrBlank()) {
            return try {
                val docRef = firestore.collection("nursery_order_notifications").document(notifId)
                val payload = hashMapOf<String, Any>(
                    "orderId" to orderId,
                    "recipientUserId" to recipientUserId,
                    "eventType" to eventType,
                    "title" to title,
                    "body" to body,
                    "isRead" to false,
                    "createdAtMillis" to record.createdAtMillis,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Deterministic ID already created -> ignore duplicate safely
                Log.w(TAG, "Notification cloud publish skipped or failed for $notifId: ${e.message}")
                Result.failure(e)
            }
        }
        return Result.success(Unit)
    }

    suspend fun markNotificationRead(notifId: String) {
        val updated = _localNotificationsFlow.value.map {
            if (it.id == notifId) it.copy(isRead = true) else it
        }
        _localNotificationsFlow.value = updated
        saveLocalNotifications(updated)

        val firestore = db ?: return
        if (runCatching { Firebase.auth.currentUser }.getOrNull() == null) return
        runCatching {
            firestore.collection("nursery_order_notifications").document(notifId)
                .update(mapOf("isRead" to true, "readAtMillis" to System.currentTimeMillis()))
                .await()
        }
    }

    fun showLocalNotificationOnce(orderId: String, eventType: String, title: String, body: String) {
        if (!_preferencesFlow.value.isEnabled(NotificationCategory.NURSERY_ORDERS)) return
        dispatchLocalNotificationOnce(
            dedupKey = "${orderId.trim()}:${eventType.trim()}",
            channelId = CHANNEL_ID_NURSERY_ORDERS,
            targetRoute = "#nursery-market",
            orderId = orderId,
            title = title,
            body = body
        )
    }

    fun showConnectAlert(
        dedupId: String,
        category: NotificationCategory,
        targetRoute: String,
        title: String,
        body: String
    ) {
        if (!_preferencesFlow.value.isEnabled(category)) return
        dispatchLocalNotificationOnce(
            dedupKey = "${category.name}:${dedupId.trim()}",
            channelId = CHANNEL_ID_CONNECT_ALERTS,
            targetRoute = targetRoute,
            orderId = null,
            title = title,
            body = body
        )
    }

    private fun dispatchLocalNotificationOnce(
        dedupKey: String,
        channelId: String,
        targetRoute: String,
        orderId: String?,
        title: String,
        body: String
    ) {
        val seen = prefs.getStringSet(KEY_DELIVERED_KEYS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (dedupKey in seen) return
        seen.add(dedupKey)
        if (seen.size > 200) {
            seen.remove(seen.first())
        }
        prefs.edit().putStringSet(KEY_DELIVERED_KEYS, seen).apply()

        if (!hasNotificationPermission()) return
        ensureChannelCreated()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("target_route", targetRoute)
            if (!orderId.isNullOrBlank()) {
                putExtra("order_id", orderId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            dedupKey.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(dedupKey.hashCode(), notification)
        }.onFailure {
            Log.w(TAG, "Unable to show local notification: ${it.message}")
        }
    }

    fun buildStatusTitleAndBody(
        orderNumber: String,
        status: NurseryOrderStatus,
        lang: AppLanguage
    ): Pair<String, String> {
        val title = when (lang) {
            AppLanguage.BENGALI -> "নার্সারি অর্ডার #$orderNumber"
            AppLanguage.HINDI -> "नर्सरी ऑर्डर #$orderNumber"
            AppLanguage.ENGLISH -> "Nursery Order #$orderNumber"
        }
        val body = status.getDisplayName(lang)
        return title to body
    }

    private fun addLocalNotification(notif: NurseryOrderNotification) {
        val current = _localNotificationsFlow.value.toMutableList()
        if (current.none { it.id == notif.id }) {
            current.add(0, notif)
            val trimmed = current.take(80)
            _localNotificationsFlow.value = trimmed
            saveLocalNotifications(trimmed)
        }
    }

    private fun loadLocalNotifications(): List<NurseryOrderNotification> {
        return runCatching {
            val raw = prefs.getString(KEY_LOCAL_NOTIFS, null) ?: return emptyList()
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val o = arr.getJSONObject(idx)
                NurseryOrderNotification(
                    id = o.optString("id"),
                    orderId = o.optString("orderId"),
                    recipientUserId = o.optString("recipientUserId"),
                    eventType = o.optString("eventType"),
                    title = o.optString("title"),
                    body = o.optString("body"),
                    isRead = o.optBoolean("isRead", false),
                    createdAtMillis = o.optLong("createdAtMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveLocalNotifications(list: List<NurseryOrderNotification>) {
        val arr = JSONArray()
        list.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("orderId", n.orderId)
                    put("recipientUserId", n.recipientUserId)
                    put("eventType", n.eventType)
                    put("title", n.title)
                    put("body", n.body)
                    put("isRead", n.isRead)
                    put("createdAtMillis", n.createdAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_LOCAL_NOTIFS, arr.toString()).apply()
    }
}
