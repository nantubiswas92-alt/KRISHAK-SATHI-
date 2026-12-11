package com.example.data.remote

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.R
import com.example.data.datasource.VerifiedAgriEventsCatalog
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AgriEventItem
import com.example.data.model.EventDateStatus
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.EventMediaStatus
import com.example.data.model.EventNotificationTopic
import com.example.data.model.EventPhotoAsset
import com.example.data.model.EventRegionFocus
import com.example.data.model.EventVideoAsset
import com.example.data.model.PosterTheme
import com.example.data.notification.OrderNotificationManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AgriEventsRepo"

data class UploadedEventMediaResult(
    val storagePath: String,
    val downloadUrl: String,
    val mimeType: String
)

class AgriEventsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val db: FirebaseFirestore? by lazy {
        runCatching {
            val dbId = appContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        }.onFailure {
            Log.w(TAG, "Firestore unavailable for AgriEventsRepository: ${it.message}")
        }.getOrNull()
    }

    private val _eventsFlow = MutableStateFlow(loadMergedEvents())
    private val _photosFlow = MutableStateFlow(loadMergedPhotos())
    private val _videosFlow = MutableStateFlow(loadMergedVideos())
    private val _topicPrefsFlow = MutableStateFlow(loadTopicSubscriptions())

    fun observeEvents(includeUnpublished: Boolean = false): Flow<List<AgriEventItem>> {
        val firestore = db
        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (firestore == null || fbUser == null) {
            return _eventsFlow.map { filterAndSortEvents(it, includeUnpublished) }
        }
        return callbackFlow {
            trySend(filterAndSortEvents(_eventsFlow.value, includeUnpublished))
            val reg = firestore.collection(COLLECTION_EVENTS)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        Log.w(TAG, "Events listener warning: ${error.message}")
                        trySend(filterAndSortEvents(_eventsFlow.value, includeUnpublished))
                        return@addSnapshotListener
                    }
                    val cloudItems = snap?.documents?.mapNotNull { doc ->
                        runCatching { docToEvent(doc.id, doc.data ?: emptyMap()) }.getOrNull()
                    }.orEmpty()
                    val merged = mergeEvents(cloudItems)
                    _eventsFlow.value = merged
                    trySend(filterAndSortEvents(merged, includeUnpublished))
                }
            awaitClose { reg.remove() }
        }
    }

    fun getCurrentEvents(includeUnpublished: Boolean = false): List<AgriEventItem> =
        filterAndSortEvents(_eventsFlow.value, includeUnpublished)

    fun observeGalleryPhotos(includeRestricted: Boolean = false): Flow<List<EventPhotoAsset>> {
        val firestore = db
        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (firestore == null || fbUser == null) {
            return _photosFlow.map { filterPhotos(it, includeRestricted) }
        }
        return callbackFlow {
            trySend(filterPhotos(_photosFlow.value, includeRestricted))
            val reg = firestore.collection(COLLECTION_EVENT_PHOTOS)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        trySend(filterPhotos(_photosFlow.value, includeRestricted))
                        return@addSnapshotListener
                    }
                    val cloudItems = snap?.documents?.mapNotNull { doc ->
                        runCatching { docToPhoto(doc.id, doc.data ?: emptyMap()) }.getOrNull()
                    }.orEmpty()
                    val merged = mergePhotos(cloudItems)
                    _photosFlow.value = merged
                    trySend(filterPhotos(merged, includeRestricted))
                }
            awaitClose { reg.remove() }
        }
    }

    fun getCurrentPhotos(includeRestricted: Boolean = false): List<EventPhotoAsset> =
        filterPhotos(_photosFlow.value, includeRestricted)

    fun observeVideos(includeUnpublished: Boolean = false): Flow<List<EventVideoAsset>> {
        val firestore = db
        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (firestore == null || fbUser == null) {
            return _videosFlow.map { filterVideos(it, includeUnpublished) }
        }
        return callbackFlow {
            trySend(filterVideos(_videosFlow.value, includeUnpublished))
            val reg = firestore.collection(COLLECTION_EVENT_VIDEOS)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        trySend(filterVideos(_videosFlow.value, includeUnpublished))
                        return@addSnapshotListener
                    }
                    val cloudItems = snap?.documents?.mapNotNull { doc ->
                        runCatching { docToVideo(doc.id, doc.data ?: emptyMap()) }.getOrNull()
                    }.orEmpty()
                    val merged = mergeVideos(cloudItems)
                    _videosFlow.value = merged
                    trySend(filterVideos(merged, includeUnpublished))
                }
            awaitClose { reg.remove() }
        }
    }

    fun getCurrentVideos(): List<EventVideoAsset> = _videosFlow.value

    fun observeTopicSubscriptions(): Flow<Map<String, Boolean>> = _topicPrefsFlow.asStateFlow()

    fun getTopicSubscriptions(): Map<String, Boolean> = _topicPrefsFlow.value

    suspend fun setTopicSubscription(topic: EventNotificationTopic, subscribed: Boolean): Result<Unit> {
        val updated = _topicPrefsFlow.value.toMutableMap().apply {
            this[topic.code] = subscribed
        }
        saveTopicSubscriptions(updated)
        _topicPrefsFlow.value = updated

        runCatching {
            val messaging = FirebaseMessaging.getInstance()
            if (subscribed) {
                messaging.subscribeToTopic(topic.fcmTopic).await()
            } else {
                messaging.unsubscribeFromTopic(topic.fcmTopic).await()
            }
        }

        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val firestore = db
        if (fbUser != null && firestore != null) {
            return try {
                val notifMgr = OrderNotificationManager(appContext)
                firestore.collection("user_notification_tokens")
                    .document(fbUser.uid)
                    .set(
                        mapOf(
                            "userId" to fbUser.uid,
                            "notificationsEnabled" to notifMgr.hasNotificationPermission(),
                            "eventTopics" to updated,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    ).await()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Event topic sync deferred: ${e.message}")
                Result.success(Unit) // Local preference already stored cleanly
            }
        }
        return Result.success(Unit)
    }

    // -------------------------------------------------------------------------
    // Admin Operations (Enforced locally AND by Firestore Security Rules)
    // -------------------------------------------------------------------------

    suspend fun adminSaveEvent(event: AgriEventItem): Result<AgriEventItem> {
        if (!UserSessionManager.isAdmin(appContext)) {
            return Result.failure(SecurityException("Administrator verification required to manage agriculture events."))
        }
        val cleanId = event.id.ifBlank { "evt_custom_${UUID.randomUUID().toString().take(8)}" }
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val now = System.currentTimeMillis()
        val sanitized = event.copy(
            id = cleanId,
            titleBn = event.titleBn.ifBlank { event.titleEn }.trim(),
            titleHi = event.titleHi.ifBlank { event.titleEn }.trim(),
            titleEn = event.titleEn.ifBlank { event.titleBn }.trim(),
            confirmedDateIso = if (event.dateStatus() == EventDateStatus.CONFIRMED) event.confirmedDateIso.trim() else "",
            updatedAtMillis = now
        )
        require(sanitized.titleEn.isNotBlank()) { "Event title is required." }
        if (sanitized.dateStatus() == EventDateStatus.CONFIRMED &&
            sanitized.confirmedDateIso.isNotBlank() &&
            !sanitized.confirmedDateIso.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))
        ) {
            return Result.failure(IllegalArgumentException("Confirmed date must follow YYYY-MM-DD format."))
        }

        val currentCustom = loadCustomEventsMutable().apply {
            removeAll { it.id == sanitized.id }
            add(0, sanitized)
        }
        saveCustomEvents(currentCustom)
        _eventsFlow.value = mergeEvents(currentCustom)

        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val firestore = db
        if (fbUser != null && firestore != null) {
            return try {
                firestore.collection(COLLECTION_EVENTS)
                    .document(sanitized.id)
                    .set(eventToFirestoreMap(sanitized))
                    .await()
                Result.success(sanitized)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Cloud save failed for ${sanitized.id}: ${e.message}")
                Result.failure(e)
            }
        }
        return Result.success(sanitized)
    }

    suspend fun adminSetEventLifecycle(
        event: AgriEventItem,
        newStatus: EventLifecycleStatus
    ): Result<AgriEventItem> {
        return adminSaveEvent(event.copy(lifecycleStatusWire = newStatus.wireValue))
    }

    suspend fun adminSavePhotoAsset(photo: EventPhotoAsset): Result<EventPhotoAsset> {
        if (!UserSessionManager.isAdmin(appContext)) {
            return Result.failure(SecurityException("Administrator verification required to manage gallery media."))
        }
        val cleanId = photo.id.ifBlank { "ph_custom_${UUID.randomUUID().toString().take(8)}" }
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val sanitized = photo.copy(id = cleanId)
        val current = loadCustomPhotosMutable().apply {
            removeAll { it.id == sanitized.id }
            add(0, sanitized)
        }
        saveCustomPhotos(current)
        _photosFlow.value = mergePhotos(current)

        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val firestore = db
        if (fbUser != null && firestore != null) {
            return try {
                firestore.collection(COLLECTION_EVENT_PHOTOS)
                    .document(sanitized.id)
                    .set(photoToFirestoreMap(sanitized))
                    .await()
                Result.success(sanitized)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Photo save deferred/failed: ${e.message}")
                Result.failure(e)
            }
        }
        return Result.success(sanitized)
    }

    suspend fun adminSaveVideoAsset(video: EventVideoAsset): Result<EventVideoAsset> {
        if (!UserSessionManager.isAdmin(appContext)) {
            return Result.failure(SecurityException("Administrator verification required to manage event videos."))
        }
        val cleanId = video.id.ifBlank { "vid_custom_${UUID.randomUUID().toString().take(8)}" }
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val sanitized = video.copy(id = cleanId)
        val current = loadCustomVideosMutable().apply {
            removeAll { it.id == sanitized.id }
            add(0, sanitized)
        }
        saveCustomVideos(current)
        _videosFlow.value = mergeVideos(current)

        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val firestore = db
        if (fbUser != null && firestore != null) {
            return try {
                firestore.collection(COLLECTION_EVENT_VIDEOS)
                    .document(sanitized.id)
                    .set(videoToFirestoreMap(sanitized))
                    .await()
                Result.success(sanitized)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
        return Result.success(sanitized)
    }

    suspend fun adminRemoveMediaAsset(photoId: String): Result<Unit> {
        if (!UserSessionManager.isAdmin(appContext)) {
            return Result.failure(SecurityException("Administrator verification required."))
        }
        val existing = _photosFlow.value.firstOrNull { it.id == photoId }
            ?: return Result.failure(IllegalArgumentException("Media item not found"))
        return adminSavePhotoAsset(
            existing.copy(
                mediaStatusWire = EventMediaStatus.RESTRICTED.wireValue,
                downloadAllowed = false
            )
        ).map { Unit }
    }

    suspend fun adminUploadMediaToStorage(
        folder: String,
        uri: Uri,
        ext: String,
        mimeType: String
    ): Result<UploadedEventMediaResult> = withContext(Dispatchers.IO) {
        if (!UserSessionManager.isAdmin(appContext)) {
            return@withContext Result.failure(SecurityException("Administrator verification required."))
        }
        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            ?: return@withContext Result.failure(IllegalStateException("Admin Google Sign-In required before cloud Storage upload."))
        if (fbUser.uid.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Invalid Firebase session."))
        }
        return@withContext try {
            val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("Could not read selected file."))
            require(bytes.isNotEmpty()) { "Selected file is empty." }
            val maxBytes = if (ext.equals("mp4", ignoreCase = true)) 120 * 1024 * 1024 else 15 * 1024 * 1024
            require(bytes.size <= maxBytes) { "File exceeds maximum allowed upload limit." }
            val cleanFolder = folder.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val path = "agri_events/$cleanFolder/${UUID.randomUUID().toString().take(12)}.$ext"
            val ref = Firebase.storage.reference.child(path)
            ref.putBytes(bytes).await()
            val url = ref.downloadUrl.await().toString()
            Result.success(UploadedEventMediaResult(path, url, mimeType))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Storage upload failed: ${e.message}")
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Merging, Sorting (North Bengal / WB / Sikkim first) & Local Persistence
    // -------------------------------------------------------------------------

    private fun filterAndSortEvents(
        source: List<AgriEventItem>,
        includeUnpublished: Boolean
    ): List<AgriEventItem> {
        val visible = if (includeUnpublished) {
            source
        } else {
            source.filter {
                it.lifecycleStatus() == EventLifecycleStatus.PUBLISHED ||
                    it.lifecycleStatus() == EventLifecycleStatus.APPROVED
            }
        }
        return visible.sortedWith(
            compareBy<AgriEventItem> { !it.isFeatured }
                .thenBy { EventRegionFocus.fromCode(it.regionFocusCode).priorityRank }
                .thenBy { if (it.hasConfirmedDate()) 0 else 1 }
                .thenBy { it.resolvedMonthOrZero() }
                .thenBy { it.resolvedDayOrZero() }
        )
    }

    private fun filterPhotos(source: List<EventPhotoAsset>, includeRestricted: Boolean): List<EventPhotoAsset> =
        if (includeRestricted) source else source.filter { it.mediaStatus() == EventMediaStatus.APPROVED }

    private fun filterVideos(source: List<EventVideoAsset>, includeUnpublished: Boolean): List<EventVideoAsset> =
        if (includeUnpublished) source else source.filter { it.mediaStatus() == EventMediaStatus.APPROVED }

    private fun mergeEvents(overrides: List<AgriEventItem>): List<AgriEventItem> {
        val map = LinkedHashMap<String, AgriEventItem>()
        VerifiedAgriEventsCatalog.events.forEach { map[it.id] = it }
        loadCustomEventsMutable().forEach { map[it.id] = it }
        overrides.forEach { map[it.id] = it }
        return map.values.toList()
    }

    private fun mergePhotos(overrides: List<EventPhotoAsset>): List<EventPhotoAsset> {
        val map = LinkedHashMap<String, EventPhotoAsset>()
        VerifiedAgriEventsCatalog.galleryPhotos.forEach { map[it.id] = it }
        loadCustomPhotosMutable().forEach { map[it.id] = it }
        overrides.forEach { map[it.id] = it }
        return map.values.toList()
    }

    private fun mergeVideos(overrides: List<EventVideoAsset>): List<EventVideoAsset> {
        val map = LinkedHashMap<String, EventVideoAsset>()
        VerifiedAgriEventsCatalog.starterVideos.forEach { map[it.id] = it }
        loadCustomVideosMutable().forEach { map[it.id] = it }
        overrides.forEach { map[it.id] = it }
        return map.values.toList()
    }

    private fun loadMergedEvents(): List<AgriEventItem> = filterAndSortEvents(mergeEvents(emptyList()), includeUnpublished = false)
    private fun loadMergedPhotos(): List<EventPhotoAsset> = filterPhotos(mergePhotos(emptyList()), includeRestricted = false)
    private fun loadMergedVideos(): List<EventVideoAsset> = filterVideos(mergeVideos(emptyList()), includeUnpublished = false)

    private fun loadCustomEventsMutable(): MutableList<AgriEventItem> {
        val raw = prefs.getString(KEY_CUSTOM_EVENTS, null) ?: return mutableListOf()
        return runCatching {
            val arr = JSONArray(raw)
            MutableList(arr.length()) { idx -> jsonToEvent(arr.getJSONObject(idx)) }
        }.getOrDefault(mutableListOf())
    }

    private fun saveCustomEvents(list: List<AgriEventItem>) {
        val arr = JSONArray()
        list.forEach { arr.put(eventToJson(it)) }
        prefs.edit().putString(KEY_CUSTOM_EVENTS, arr.toString()).apply()
    }

    private fun loadCustomPhotosMutable(): MutableList<EventPhotoAsset> {
        val raw = prefs.getString(KEY_CUSTOM_PHOTOS, null) ?: return mutableListOf()
        return runCatching {
            val arr = JSONArray(raw)
            MutableList(arr.length()) { idx -> jsonToPhoto(arr.getJSONObject(idx)) }
        }.getOrDefault(mutableListOf())
    }

    private fun saveCustomPhotos(list: List<EventPhotoAsset>) {
        val arr = JSONArray()
        list.forEach { arr.put(photoToJson(it)) }
        prefs.edit().putString(KEY_CUSTOM_PHOTOS, arr.toString()).apply()
    }

    private fun loadCustomVideosMutable(): MutableList<EventVideoAsset> {
        val raw = prefs.getString(KEY_CUSTOM_VIDEOS, null) ?: return mutableListOf()
        return runCatching {
            val arr = JSONArray(raw)
            MutableList(arr.length()) { idx -> jsonToVideo(arr.getJSONObject(idx)) }
        }.getOrDefault(mutableListOf())
    }

    private fun saveCustomVideos(list: List<EventVideoAsset>) {
        val arr = JSONArray()
        list.forEach { arr.put(videoToJson(it)) }
        prefs.edit().putString(KEY_CUSTOM_VIDEOS, arr.toString()).apply()
    }

    private fun loadTopicSubscriptions(): Map<String, Boolean> {
        val defaults = EventNotificationTopic.entries.associate { it.code to true }
        val raw = prefs.getString(KEY_TOPIC_SUBS, null) ?: return defaults
        return runCatching {
            val obj = JSONObject(raw)
            EventNotificationTopic.entries.associate { t ->
                t.code to obj.optBoolean(t.code, true)
            }
        }.getOrDefault(defaults)
    }

    private fun saveTopicSubscriptions(map: Map<String, Boolean>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_TOPIC_SUBS, obj.toString()).apply()
    }

    private fun eventToFirestoreMap(e: AgriEventItem): Map<String, Any> = mapOf(
        "titleBn" to e.titleBn,
        "titleHi" to e.titleHi,
        "titleEn" to e.titleEn,
        "subtitleBn" to e.subtitleBn,
        "subtitleHi" to e.subtitleHi,
        "subtitleEn" to e.subtitleEn,
        "descriptionBn" to e.descriptionBn,
        "descriptionHi" to e.descriptionHi,
        "descriptionEn" to e.descriptionEn,
        "categoryCode" to e.categoryCode,
        "regionFocusCode" to e.regionFocusCode,
        "stateName" to e.stateName,
        "districtName" to e.districtName,
        "venueBn" to e.venueBn,
        "venueHi" to e.venueHi,
        "venueEn" to e.venueEn,
        "organizerBn" to e.organizerBn,
        "organizerHi" to e.organizerHi,
        "organizerEn" to e.organizerEn,
        "registrationInfoBn" to e.registrationInfoBn,
        "registrationInfoHi" to e.registrationInfoHi,
        "registrationInfoEn" to e.registrationInfoEn,
        "dateStatusWire" to e.dateStatusWire,
        "confirmedDateIso" to e.confirmedDateIso,
        "isAnnualRecurring" to e.isAnnualRecurring,
        "recurringMonth" to e.recurringMonth,
        "recurringDay" to e.recurringDay,
        "eventTimeLabel" to e.eventTimeLabel,
        "lifecycleStatusWire" to e.lifecycleStatusWire,
        "isFeatured" to e.isFeatured,
        "downloadAllowed" to e.downloadAllowed,
        "officialSourceName" to e.officialSourceName,
        "officialSourceUrl" to e.officialSourceUrl,
        "posterThemeCode" to e.posterThemeCode,
        "drawableResName" to e.drawableResName,
        "customPhotoUrl" to e.customPhotoUrl,
        "customPosterUrl" to e.customPosterUrl,
        "updatedAtMillis" to e.updatedAtMillis,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun docToEvent(id: String, d: Map<String, Any?>): AgriEventItem = AgriEventItem(
        id = id,
        titleBn = (d["titleBn"] as? String).orEmpty(),
        titleHi = (d["titleHi"] as? String).orEmpty(),
        titleEn = (d["titleEn"] as? String).orEmpty(),
        subtitleBn = (d["subtitleBn"] as? String).orEmpty(),
        subtitleHi = (d["subtitleHi"] as? String).orEmpty(),
        subtitleEn = (d["subtitleEn"] as? String).orEmpty(),
        descriptionBn = (d["descriptionBn"] as? String).orEmpty(),
        descriptionHi = (d["descriptionHi"] as? String).orEmpty(),
        descriptionEn = (d["descriptionEn"] as? String).orEmpty(),
        categoryCode = (d["categoryCode"] as? String).orEmpty(),
        regionFocusCode = (d["regionFocusCode"] as? String).orEmpty(),
        stateName = (d["stateName"] as? String).orEmpty(),
        districtName = (d["districtName"] as? String).orEmpty(),
        venueBn = (d["venueBn"] as? String).orEmpty(),
        venueHi = (d["venueHi"] as? String).orEmpty(),
        venueEn = (d["venueEn"] as? String).orEmpty(),
        organizerBn = (d["organizerBn"] as? String).orEmpty(),
        organizerHi = (d["organizerHi"] as? String).orEmpty(),
        organizerEn = (d["organizerEn"] as? String).orEmpty(),
        registrationInfoBn = (d["registrationInfoBn"] as? String).orEmpty(),
        registrationInfoHi = (d["registrationInfoHi"] as? String).orEmpty(),
        registrationInfoEn = (d["registrationInfoEn"] as? String).orEmpty(),
        dateStatusWire = (d["dateStatusWire"] as? String) ?: EventDateStatus.DATE_NOT_CONFIRMED.wireValue,
        confirmedDateIso = (d["confirmedDateIso"] as? String).orEmpty(),
        isAnnualRecurring = (d["isAnnualRecurring"] as? Boolean) ?: false,
        recurringMonth = (d["recurringMonth"] as? Number)?.toInt() ?: 0,
        recurringDay = (d["recurringDay"] as? Number)?.toInt() ?: 0,
        eventTimeLabel = (d["eventTimeLabel"] as? String).orEmpty(),
        lifecycleStatusWire = (d["lifecycleStatusWire"] as? String) ?: EventLifecycleStatus.PUBLISHED.wireValue,
        isFeatured = (d["isFeatured"] as? Boolean) ?: false,
        downloadAllowed = (d["downloadAllowed"] as? Boolean) ?: true,
        officialSourceName = (d["officialSourceName"] as? String).orEmpty(),
        officialSourceUrl = (d["officialSourceUrl"] as? String).orEmpty(),
        posterThemeCode = (d["posterThemeCode"] as? String).orEmpty(),
        drawableResName = (d["drawableResName"] as? String) ?: "img_event_kisan_mela_1796296525523",
        customPhotoUrl = (d["customPhotoUrl"] as? String).orEmpty(),
        customPosterUrl = (d["customPosterUrl"] as? String).orEmpty(),
        updatedAtMillis = (d["updatedAtMillis"] as? Number)?.toLong() ?: 0L
    )

    private fun photoToFirestoreMap(p: EventPhotoAsset): Map<String, Any> = mapOf(
        "categoryCode" to p.categoryCode,
        "titleBn" to p.titleBn,
        "titleHi" to p.titleHi,
        "titleEn" to p.titleEn,
        "descriptionBn" to p.descriptionBn,
        "descriptionHi" to p.descriptionHi,
        "descriptionEn" to p.descriptionEn,
        "photographerSource" to p.photographerSource,
        "licenseNotice" to p.licenseNotice,
        "uploadDateIso" to p.uploadDateIso,
        "drawableResName" to p.drawableResName,
        "remoteImageUrl" to p.remoteImageUrl,
        "mediaStatusWire" to p.mediaStatusWire,
        "downloadAllowed" to p.downloadAllowed,
        "relatedEventId" to p.relatedEventId,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun docToPhoto(id: String, d: Map<String, Any?>): EventPhotoAsset = EventPhotoAsset(
        id = id,
        categoryCode = (d["categoryCode"] as? String).orEmpty(),
        titleBn = (d["titleBn"] as? String).orEmpty(),
        titleHi = (d["titleHi"] as? String).orEmpty(),
        titleEn = (d["titleEn"] as? String).orEmpty(),
        descriptionBn = (d["descriptionBn"] as? String).orEmpty(),
        descriptionHi = (d["descriptionHi"] as? String).orEmpty(),
        descriptionEn = (d["descriptionEn"] as? String).orEmpty(),
        photographerSource = (d["photographerSource"] as? String).orEmpty(),
        licenseNotice = (d["licenseNotice"] as? String).orEmpty(),
        uploadDateIso = (d["uploadDateIso"] as? String).orEmpty(),
        drawableResName = (d["drawableResName"] as? String).orEmpty(),
        remoteImageUrl = (d["remoteImageUrl"] as? String).orEmpty(),
        mediaStatusWire = (d["mediaStatusWire"] as? String) ?: EventMediaStatus.PENDING.wireValue,
        downloadAllowed = (d["downloadAllowed"] as? Boolean) ?: false,
        relatedEventId = (d["relatedEventId"] as? String).orEmpty()
    )

    private fun videoToFirestoreMap(v: EventVideoAsset): Map<String, Any> = mapOf(
        "titleBn" to v.titleBn,
        "titleHi" to v.titleHi,
        "titleEn" to v.titleEn,
        "descriptionBn" to v.descriptionBn,
        "descriptionHi" to v.descriptionHi,
        "descriptionEn" to v.descriptionEn,
        "categoryCode" to v.categoryCode,
        "regionFocusCode" to v.regionFocusCode,
        "durationLabel" to v.durationLabel,
        "sourceOrLicense" to v.sourceOrLicense,
        "thumbnailResName" to v.thumbnailResName,
        "thumbnailUrl" to v.thumbnailUrl,
        "mp4Url" to v.mp4Url,
        "mediaStatusWire" to v.mediaStatusWire,
        "downloadAllowed" to v.downloadAllowed,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun docToVideo(id: String, d: Map<String, Any?>): EventVideoAsset = EventVideoAsset(
        id = id,
        titleBn = (d["titleBn"] as? String).orEmpty(),
        titleHi = (d["titleHi"] as? String).orEmpty(),
        titleEn = (d["titleEn"] as? String).orEmpty(),
        descriptionBn = (d["descriptionBn"] as? String).orEmpty(),
        descriptionHi = (d["descriptionHi"] as? String).orEmpty(),
        descriptionEn = (d["descriptionEn"] as? String).orEmpty(),
        categoryCode = (d["categoryCode"] as? String).orEmpty(),
        regionFocusCode = (d["regionFocusCode"] as? String).orEmpty(),
        durationLabel = (d["durationLabel"] as? String).orEmpty(),
        sourceOrLicense = (d["sourceOrLicense"] as? String).orEmpty(),
        thumbnailResName = (d["thumbnailResName"] as? String).orEmpty(),
        thumbnailUrl = (d["thumbnailUrl"] as? String).orEmpty(),
        mp4Url = (d["mp4Url"] as? String).orEmpty(),
        mediaStatusWire = (d["mediaStatusWire"] as? String) ?: EventMediaStatus.APPROVED.wireValue,
        downloadAllowed = (d["downloadAllowed"] as? Boolean) ?: false
    )

    private fun eventToJson(e: AgriEventItem): JSONObject = JSONObject().apply {
        put("id", e.id)
        put("titleBn", e.titleBn); put("titleHi", e.titleHi); put("titleEn", e.titleEn)
        put("subtitleBn", e.subtitleBn); put("subtitleHi", e.subtitleHi); put("subtitleEn", e.subtitleEn)
        put("descriptionBn", e.descriptionBn); put("descriptionHi", e.descriptionHi); put("descriptionEn", e.descriptionEn)
        put("categoryCode", e.categoryCode); put("regionFocusCode", e.regionFocusCode)
        put("stateName", e.stateName); put("districtName", e.districtName)
        put("venueBn", e.venueBn); put("venueHi", e.venueHi); put("venueEn", e.venueEn)
        put("organizerBn", e.organizerBn); put("organizerHi", e.organizerHi); put("organizerEn", e.organizerEn)
        put("registrationInfoBn", e.registrationInfoBn); put("registrationInfoHi", e.registrationInfoHi); put("registrationInfoEn", e.registrationInfoEn)
        put("dateStatusWire", e.dateStatusWire); put("confirmedDateIso", e.confirmedDateIso)
        put("isAnnualRecurring", e.isAnnualRecurring); put("recurringMonth", e.recurringMonth); put("recurringDay", e.recurringDay)
        put("eventTimeLabel", e.eventTimeLabel); put("lifecycleStatusWire", e.lifecycleStatusWire)
        put("isFeatured", e.isFeatured); put("downloadAllowed", e.downloadAllowed)
        put("officialSourceName", e.officialSourceName); put("officialSourceUrl", e.officialSourceUrl)
        put("posterThemeCode", e.posterThemeCode); put("drawableResName", e.drawableResName)
        put("customPhotoUrl", e.customPhotoUrl); put("customPosterUrl", e.customPosterUrl)
        put("updatedAtMillis", e.updatedAtMillis)
    }

    private fun jsonToEvent(o: JSONObject): AgriEventItem = AgriEventItem(
        id = o.optString("id"),
        titleBn = o.optString("titleBn"), titleHi = o.optString("titleHi"), titleEn = o.optString("titleEn"),
        subtitleBn = o.optString("subtitleBn"), subtitleHi = o.optString("subtitleHi"), subtitleEn = o.optString("subtitleEn"),
        descriptionBn = o.optString("descriptionBn"), descriptionHi = o.optString("descriptionHi"), descriptionEn = o.optString("descriptionEn"),
        categoryCode = o.optString("categoryCode"), regionFocusCode = o.optString("regionFocusCode"),
        stateName = o.optString("stateName"), districtName = o.optString("districtName"),
        venueBn = o.optString("venueBn"), venueHi = o.optString("venueHi"), venueEn = o.optString("venueEn"),
        organizerBn = o.optString("organizerBn"), organizerHi = o.optString("organizerHi"), organizerEn = o.optString("organizerEn"),
        registrationInfoBn = o.optString("registrationInfoBn"), registrationInfoHi = o.optString("registrationInfoHi"), registrationInfoEn = o.optString("registrationInfoEn"),
        dateStatusWire = o.optString("dateStatusWire", EventDateStatus.DATE_NOT_CONFIRMED.wireValue),
        confirmedDateIso = o.optString("confirmedDateIso"),
        isAnnualRecurring = o.optBoolean("isAnnualRecurring", false),
        recurringMonth = o.optInt("recurringMonth", 0),
        recurringDay = o.optInt("recurringDay", 0),
        eventTimeLabel = o.optString("eventTimeLabel"),
        lifecycleStatusWire = o.optString("lifecycleStatusWire", EventLifecycleStatus.PUBLISHED.wireValue),
        isFeatured = o.optBoolean("isFeatured", false),
        downloadAllowed = o.optBoolean("downloadAllowed", true),
        officialSourceName = o.optString("officialSourceName"),
        officialSourceUrl = o.optString("officialSourceUrl"),
        posterThemeCode = o.optString("posterThemeCode", PosterTheme.ROYAL_GREEN_GOLD.code),
        drawableResName = o.optString("drawableResName", "img_event_kisan_mela_1796296525523"),
        customPhotoUrl = o.optString("customPhotoUrl"),
        customPosterUrl = o.optString("customPosterUrl"),
        updatedAtMillis = o.optLong("updatedAtMillis", 0L)
    )

    private fun photoToJson(p: EventPhotoAsset): JSONObject = JSONObject().apply {
        put("id", p.id); put("categoryCode", p.categoryCode)
        put("titleBn", p.titleBn); put("titleHi", p.titleHi); put("titleEn", p.titleEn)
        put("descriptionBn", p.descriptionBn); put("descriptionHi", p.descriptionHi); put("descriptionEn", p.descriptionEn)
        put("photographerSource", p.photographerSource); put("licenseNotice", p.licenseNotice)
        put("uploadDateIso", p.uploadDateIso); put("drawableResName", p.drawableResName)
        put("remoteImageUrl", p.remoteImageUrl); put("mediaStatusWire", p.mediaStatusWire)
        put("downloadAllowed", p.downloadAllowed); put("relatedEventId", p.relatedEventId)
    }

    private fun jsonToPhoto(o: JSONObject): EventPhotoAsset = EventPhotoAsset(
        id = o.optString("id"), categoryCode = o.optString("categoryCode"),
        titleBn = o.optString("titleBn"), titleHi = o.optString("titleHi"), titleEn = o.optString("titleEn"),
        descriptionBn = o.optString("descriptionBn"), descriptionHi = o.optString("descriptionHi"), descriptionEn = o.optString("descriptionEn"),
        photographerSource = o.optString("photographerSource"), licenseNotice = o.optString("licenseNotice"),
        uploadDateIso = o.optString("uploadDateIso"), drawableResName = o.optString("drawableResName"),
        remoteImageUrl = o.optString("remoteImageUrl"),
        mediaStatusWire = o.optString("mediaStatusWire", EventMediaStatus.PENDING.wireValue),
        downloadAllowed = o.optBoolean("downloadAllowed", false),
        relatedEventId = o.optString("relatedEventId")
    )

    private fun videoToJson(v: EventVideoAsset): JSONObject = JSONObject().apply {
        put("id", v.id)
        put("titleBn", v.titleBn); put("titleHi", v.titleHi); put("titleEn", v.titleEn)
        put("descriptionBn", v.descriptionBn); put("descriptionHi", v.descriptionHi); put("descriptionEn", v.descriptionEn)
        put("categoryCode", v.categoryCode); put("regionFocusCode", v.regionFocusCode)
        put("durationLabel", v.durationLabel); put("sourceOrLicense", v.sourceOrLicense)
        put("thumbnailResName", v.thumbnailResName); put("thumbnailUrl", v.thumbnailUrl)
        put("mp4Url", v.mp4Url); put("mediaStatusWire", v.mediaStatusWire)
        put("downloadAllowed", v.downloadAllowed)
    }

    private fun jsonToVideo(o: JSONObject): EventVideoAsset = EventVideoAsset(
        id = o.optString("id"),
        titleBn = o.optString("titleBn"), titleHi = o.optString("titleHi"), titleEn = o.optString("titleEn"),
        descriptionBn = o.optString("descriptionBn"), descriptionHi = o.optString("descriptionHi"), descriptionEn = o.optString("descriptionEn"),
        categoryCode = o.optString("categoryCode"), regionFocusCode = o.optString("regionFocusCode"),
        durationLabel = o.optString("durationLabel"), sourceOrLicense = o.optString("sourceOrLicense"),
        thumbnailResName = o.optString("thumbnailResName"), thumbnailUrl = o.optString("thumbnailUrl"),
        mp4Url = o.optString("mp4Url"),
        mediaStatusWire = o.optString("mediaStatusWire", EventMediaStatus.APPROVED.wireValue),
        downloadAllowed = o.optBoolean("downloadAllowed", false)
    )

    companion object {
        const val COLLECTION_EVENTS = "agri_events"
        const val COLLECTION_EVENT_PHOTOS = "event_media_assets"
        const val COLLECTION_EVENT_VIDEOS = "event_video_assets"
        private const val PREFS_NAME = "krishak_agri_events_cache_prefs"
        private const val KEY_CUSTOM_EVENTS = "custom_agri_events_json"
        private const val KEY_CUSTOM_PHOTOS = "custom_agri_event_photos_json"
        private const val KEY_CUSTOM_VIDEOS = "custom_agri_event_videos_json"
        private const val KEY_TOPIC_SUBS = "agri_event_topic_subscriptions_json"
    }
}
