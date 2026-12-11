package com.example.data.remote

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AppLanguage
import com.example.data.model.DeliveryAssignmentStatus
import com.example.data.model.DeliveryPartnerProfile
import com.example.data.model.DeliveryPartnerStatus
import com.example.data.model.NurseryDeliveryTracking
import com.example.data.model.NurseryOrder
import com.example.data.model.NurseryOrderStatus
import com.example.data.model.OrderOtpUtil
import com.example.data.model.PaymentStatus
import com.example.data.notification.OrderNotificationManager
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "NurseryDeliveryRepo"

class NurseryDeliveryRepository(
    private val context: Context,
    private val productRepo: NurseryProductRepository = NurseryProductRepository(context)
) {

    private val db: FirebaseFirestore? by lazy {
        try {
            val dbId = context.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        } catch (e: Exception) {
            Log.e(TAG, "Firestore init failed: ${e.message}")
            null
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val notifManager by lazy { OrderNotificationManager(context) }
    private val prefs = context.applicationContext.getSharedPreferences("krishak_delivery_partners_pref", Context.MODE_PRIVATE)
    private val trackingPrefs = context.applicationContext.getSharedPreferences("krishak_delivery_tracking_pref", Context.MODE_PRIVATE)

    private val _partnersFlow = MutableStateFlow<List<DeliveryPartnerProfile>>(loadPartnersFromDisk())
    val allPartnersFlow: Flow<List<DeliveryPartnerProfile>> = _partnersFlow.asStateFlow()

    private val _trackingFlow = MutableStateFlow<Map<String, NurseryDeliveryTracking>>(loadTrackingFromDisk())
    private val _activeTrackedOrderId = MutableStateFlow<String?>(null)
    val activeTrackedOrderId: Flow<String?> = _activeTrackedOrderId.asStateFlow()

    private var activeLocationCallback: LocationCallback? = null

    fun observePartnerProfile(userId: String): Flow<DeliveryPartnerProfile?> {
        val cleanId = userId.trim()
        return _partnersFlow.asStateFlow().map { list ->
            list.firstOrNull { it.userId == cleanId }
        }
    }

    fun observeApprovedAvailablePartners(): Flow<List<DeliveryPartnerProfile>> {
        return _partnersFlow.asStateFlow().map { list ->
            list.filter { it.isApproved && it.status == DeliveryPartnerStatus.APPROVED.code }
        }
    }

    fun observeAssignedOrders(driverUserId: String): Flow<List<NurseryOrder>> {
        val cleanId = driverUserId.trim()
        val firestore = db
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (firestore == null || authUser == null || cleanId.isBlank()) {
            return productRepo.allOrdersFlow.map { list ->
                list.filter { it.deliveryPartnerId == cleanId }.sortedByDescending { it.updatedDateMillis }
            }
        }
        return callbackFlow {
            val reg = firestore.collection("nursery_orders")
                .whereEqualTo("deliveryPartnerId", authUser.uid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.w(TAG, "Driver orders snapshot error: ${err.message}")
                        return@addSnapshotListener
                    }
                    val orders = snap?.documents?.mapNotNull { NurseryRepositorySupport.docToOrder(it) }
                        ?.sortedByDescending { it.updatedDateMillis }
                        ?: emptyList()
                    trySend(orders)
                }
            awaitClose { reg.remove() }
        }
    }

    fun observeTrackingForOrder(orderId: String): Flow<NurseryDeliveryTracking?> {
        val cleanId = orderId.trim()
        val firestore = db
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (firestore == null || authUser == null || cleanId.isBlank()) {
            return _trackingFlow.asStateFlow().map { it[cleanId] }
        }
        return callbackFlow {
            val reg = firestore.collection("nursery_delivery_tracking").document(cleanId)
                .addSnapshotListener { doc, err ->
                    if (err != null) {
                        Log.w(TAG, "Tracking snapshot error: ${err.message}")
                        trySend(_trackingFlow.value[cleanId])
                        return@addSnapshotListener
                    }
                    val parsed = doc?.takeIf { it.exists() }?.let { docToTracking(it) }
                    if (parsed != null) {
                        cacheTracking(parsed)
                    }
                    trySend(parsed ?: _trackingFlow.value[cleanId])
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun pullDeliveryPartnersFromFirestore(): Result<Int> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            ?: return Result.failure(IllegalStateException("Sign-in required"))
        return try {
            val docs = mutableMapOf<String, DocumentSnapshot>()
            firestore.collection("delivery_partners")
                .whereEqualTo("status", DeliveryPartnerStatus.APPROVED.code)
                .get().await().documents.forEach { docs[it.id] = it }

            runCatching {
                val ownDoc = firestore.collection("delivery_partners").document(authUser.uid).get().await()
                if (ownDoc.exists()) docs[ownDoc.id] = ownDoc
            }

            if (UserSessionManager.isAdmin(context)) {
                runCatching {
                    firestore.collection("delivery_partners").get().await().documents.forEach { docs[it.id] = it }
                }
            }

            val merged = _partnersFlow.value.associateBy { it.userId }.toMutableMap()
            docs.values.mapNotNull { docToPartner(it) }.forEach { merged[it.userId] = it }
            val finalList = merged.values.sortedByDescending { it.updatedAtMillis }
            _partnersFlow.value = finalList
            savePartnersToDisk(finalList)
            Result.success(docs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitDeliveryPartnerApplication(profile: DeliveryPartnerProfile): Result<Unit> {
        return try {
            if (profile.userId.isBlank()) return Result.failure(SecurityException("Sign-in required"))
            if (profile.fullName.trim().length < 2) return Result.failure(IllegalArgumentException("Full name required"))
            if (profile.phone.trim().length < 6) return Result.failure(IllegalArgumentException("Phone number required"))
            if (profile.serviceArea.trim().length < 2) return Result.failure(IllegalArgumentException("Service area required"))

            val now = System.currentTimeMillis()
            // Strict anti-self-approval: new or edited applications MUST start PENDING with isApproved = false
            val sanitized = profile.copy(
                status = DeliveryPartnerStatus.PENDING.code,
                isApproved = false,
                isAvailable = false,
                locationSharingConsent = false,
                appliedAtMillis = profile.appliedAtMillis.takeIf { it > 0L } ?: now,
                updatedAtMillis = now
            )
            val prev = _partnersFlow.value
            val next = (prev.filterNot { it.userId == sanitized.userId } + sanitized).sortedByDescending { it.updatedAtMillis }
            _partnersFlow.value = next
            savePartnersToDisk(next)

            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                try {
                    val payload = partnerToFirestoreMap(sanitized)
                    payload["updatedAt"] = FieldValue.serverTimestamp()
                    firestore.collection("delivery_partners").document(sanitized.userId).set(payload).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _partnersFlow.value = prev
                    savePartnersToDisk(prev)
                    return Result.failure(e)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminReviewDeliveryPartner(
        partnerUserId: String,
        approved: Boolean,
        adminEmail: String,
        noteOrReason: String
    ): Result<Unit> {
        return try {
            if (!UserSessionManager.isAdmin(context)) {
                return Result.failure(SecurityException("Admin authorization required"))
            }
            val prev = _partnersFlow.value
            val existing = prev.firstOrNull { it.userId == partnerUserId }
                ?: return Result.failure(NoSuchElementException("Delivery partner application not found"))

            val now = System.currentTimeMillis()
            val updated = existing.copy(
                status = if (approved) DeliveryPartnerStatus.APPROVED.code else DeliveryPartnerStatus.REJECTED.code,
                isApproved = approved,
                isAvailable = if (approved) existing.isAvailable else false,
                adminNotes = if (approved) noteOrReason.trim() else existing.adminNotes,
                rejectionReason = if (!approved) noteOrReason.trim() else "",
                reviewedByAdminEmail = adminEmail,
                updatedAtMillis = now
            )
            val next = prev.map { if (it.userId == partnerUserId) updated else it }
            _partnersFlow.value = next
            savePartnersToDisk(next)

            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                try {
                    firestore.collection("delivery_partners").document(partnerUserId).update(
                        mapOf(
                            "status" to updated.status,
                            "isApproved" to updated.isApproved,
                            "isAvailable" to updated.isAvailable,
                            "adminNotes" to updated.adminNotes,
                            "rejectionReason" to updated.rejectionReason,
                            "reviewedByAdminEmail" to adminEmail,
                            "updatedAtMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _partnersFlow.value = prev
                    savePartnersToDisk(prev)
                    return Result.failure(e)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAvailabilityAndConsent(
        partnerUserId: String,
        isAvailable: Boolean,
        locationSharingConsent: Boolean
    ): Result<Unit> {
        return try {
            val prev = _partnersFlow.value
            val existing = prev.firstOrNull { it.userId == partnerUserId }
                ?: return Result.failure(NoSuchElementException("Profile not found"))
            if (!existing.isApproved || existing.status != DeliveryPartnerStatus.APPROVED.code) {
                return Result.failure(SecurityException("Only approved delivery partners can toggle duty availability"))
            }
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                isAvailable = isAvailable,
                locationSharingConsent = locationSharingConsent,
                updatedAtMillis = now
            )
            _partnersFlow.value = prev.map { if (it.userId == partnerUserId) updated else it }
            savePartnersToDisk(_partnersFlow.value)

            if (!locationSharingConsent) {
                _activeTrackedOrderId.value?.let { ordId ->
                    stopGpsTracking(ordId, partnerUserId, "STOPPED_BY_PARTNER")
                }
            }

            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                try {
                    firestore.collection("delivery_partners").document(partnerUserId).update(
                        mapOf(
                            "isAvailable" to isAvailable,
                            "locationSharingConsent" to locationSharingConsent,
                            "updatedAtMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _partnersFlow.value = prev
                    savePartnersToDisk(prev)
                    return Result.failure(e)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------
    // Assigned Order Transitions (Driver Role)
    // -------------------------------------------------------------

    suspend fun respondToAssignment(
        order: NurseryOrder,
        driverUserId: String,
        accept: Boolean,
        lang: AppLanguage = AppLanguage.BENGALI
    ): Result<Unit> {
        return try {
            val profile = _partnersFlow.value.firstOrNull { it.userId == driverUserId }
            if (profile?.isApproved != true) return Result.failure(SecurityException("Approved delivery partner role required"))
            if (order.deliveryPartnerId != driverUserId) return Result.failure(SecurityException("Order is not assigned to you"))
            if (order.normalizedAssignmentStatus != DeliveryAssignmentStatus.ASSIGNED) {
                return Result.failure(IllegalStateException("Assignment already responded to"))
            }
            val now = System.currentTimeMillis()
            val nextAssignment = if (accept) DeliveryAssignmentStatus.ACCEPTED.code else DeliveryAssignmentStatus.REJECTED.code
            val updated = if (accept) {
                order.copy(deliveryAssignmentStatus = nextAssignment, updatedDateMillis = now)
            } else {
                order.copy(
                    deliveryPartnerId = "",
                    deliveryPartnerName = "",
                    deliveryPartnerPhone = "",
                    deliveryAssignmentStatus = nextAssignment,
                    updatedDateMillis = now
                )
            }

            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                val updates = hashMapOf<String, Any>(
                    "deliveryAssignmentStatus" to nextAssignment,
                    "updatedDateMillis" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!accept) {
                    updates["deliveryPartnerId"] = ""
                    updates["deliveryPartnerName"] = ""
                    updates["deliveryPartnerPhone"] = ""
                }
                firestore.collection("nursery_orders").document(order.id).update(updates).await()
            }
            productRepo.updateOrderFromDeliveryAction(updated)
            notifManager.publishOrderEventNotification(
                orderId = order.id,
                recipientUserId = order.sellerUserId,
                eventType = "DELIVERY_$nextAssignment",
                title = "Delivery $nextAssignment #${order.orderNumber}",
                body = "${profile.fullName} responded: $nextAssignment"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markOrderPickedUp(
        order: NurseryOrder,
        driverUserId: String,
        lang: AppLanguage = AppLanguage.BENGALI
    ): Result<Unit> {
        return try {
            if (order.deliveryPartnerId != driverUserId) return Result.failure(SecurityException("Unauthorized driver"))
            if (order.normalizedStatus != NurseryOrderStatus.READY_FOR_DISPATCH ||
                order.normalizedAssignmentStatus != DeliveryAssignmentStatus.ACCEPTED
            ) {
                return Result.failure(IllegalStateException("Order must be READY_FOR_DISPATCH & ACCEPTED before pickup"))
            }
            val now = System.currentTimeMillis()
            val updated = order.copy(
                status = NurseryOrderStatus.PICKED_UP.code,
                pickedUpAtMillis = now,
                updatedDateMillis = now
            )
            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                firestore.collection("nursery_orders").document(order.id).update(
                    mapOf(
                        "status" to NurseryOrderStatus.PICKED_UP.code,
                        "pickedUpAtMillis" to now,
                        "updatedDateMillis" to now,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            productRepo.updateOrderFromDeliveryAction(updated)
            val (t, b) = notifManager.buildStatusTitleAndBody(order.orderNumber, NurseryOrderStatus.PICKED_UP, lang)
            notifManager.publishOrderEventNotification(order.id, order.customerId, "PICKED_UP", t, b)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markOutForDelivery(
        order: NurseryOrder,
        driverUserId: String,
        lang: AppLanguage = AppLanguage.BENGALI
    ): Result<Unit> {
        return try {
            if (order.deliveryPartnerId != driverUserId) return Result.failure(SecurityException("Unauthorized driver"))
            if (order.normalizedStatus != NurseryOrderStatus.PICKED_UP) {
                return Result.failure(IllegalStateException("Pick up order before starting transit"))
            }
            val now = System.currentTimeMillis()
            val updated = order.copy(
                status = NurseryOrderStatus.OUT_FOR_DELIVERY.code,
                outForDeliveryAtMillis = now,
                updatedDateMillis = now
            )
            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                firestore.collection("nursery_orders").document(order.id).update(
                    mapOf(
                        "status" to NurseryOrderStatus.OUT_FOR_DELIVERY.code,
                        "outForDeliveryAtMillis" to now,
                        "updatedDateMillis" to now,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            productRepo.updateOrderFromDeliveryAction(updated)
            val (t, b) = notifManager.buildStatusTitleAndBody(order.orderNumber, NurseryOrderStatus.OUT_FOR_DELIVERY, lang)
            notifManager.publishOrderEventNotification(order.id, order.customerId, "OUT_FOR_DELIVERY", t, b)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyOtpAndCompleteDelivery(
        order: NurseryOrder,
        driverUserId: String,
        enteredOtp: String,
        lang: AppLanguage = AppLanguage.BENGALI
    ): Result<Unit> {
        return try {
            if (order.deliveryPartnerId != driverUserId) return Result.failure(SecurityException("Unauthorized driver"))
            if (order.normalizedStatus != NurseryOrderStatus.OUT_FOR_DELIVERY) {
                return Result.failure(IllegalStateException("Order must be OUT_FOR_DELIVERY before OTP completion"))
            }
            val cleanOtp = enteredOtp.trim()
            if (cleanOtp.length != 6) return Result.failure(IllegalArgumentException("Enter the 6-digit OTP from customer"))
            val computedHash = OrderOtpUtil.hashOtp(order.id, cleanOtp)
            if (order.deliveryOtpHash.isNotBlank() && computedHash != order.deliveryOtpHash) {
                return Result.failure(IllegalArgumentException("Invalid 6-digit OTP"))
            }
            val now = System.currentTimeMillis()
            val updated = order.copy(
                status = NurseryOrderStatus.DELIVERED.code,
                paymentStatus = PaymentStatus.COLLECTED.code,
                verifiedOtpHash = computedHash,
                deliveredAtMillis = now,
                updatedDateMillis = now
            )
            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                firestore.collection("nursery_orders").document(order.id).update(
                    mapOf(
                        "status" to NurseryOrderStatus.DELIVERED.code,
                        "paymentStatus" to PaymentStatus.COLLECTED.code,
                        "verifiedOtpHash" to computedHash,
                        "deliveredAtMillis" to now,
                        "updatedDateMillis" to now,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            productRepo.updateOrderFromDeliveryAction(updated)
            stopGpsTracking(order.id, driverUserId, "STOPPED_DELIVERED")
            val (t, b) = notifManager.buildStatusTitleAndBody(order.orderNumber, NurseryOrderStatus.DELIVERED, lang)
            notifManager.publishOrderEventNotification(order.id, order.customerId, "DELIVERED", t, b)
            notifManager.publishOrderEventNotification(order.id, order.sellerUserId, "DELIVERED_SELLER", t, b)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markDeliveryFailed(
        order: NurseryOrder,
        driverUserId: String,
        failureReason: String,
        lang: AppLanguage = AppLanguage.BENGALI
    ): Result<Unit> {
        return try {
            val cleanReason = failureReason.trim()
            if (cleanReason.length < 3) return Result.failure(IllegalArgumentException("Please enter failure reason"))
            if (order.deliveryPartnerId != driverUserId) return Result.failure(SecurityException("Unauthorized driver"))
            if (order.normalizedStatus !in setOf(NurseryOrderStatus.PICKED_UP, NurseryOrderStatus.OUT_FOR_DELIVERY)) {
                return Result.failure(IllegalStateException("Delivery can only fail while in transit"))
            }
            val now = System.currentTimeMillis()
            val updated = order.copy(
                status = NurseryOrderStatus.FAILED_DELIVERY.code,
                failureReason = cleanReason,
                updatedDateMillis = now
            )
            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                firestore.collection("nursery_orders").document(order.id).update(
                    mapOf(
                        "status" to NurseryOrderStatus.FAILED_DELIVERY.code,
                        "failureReason" to cleanReason,
                        "updatedDateMillis" to now,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            productRepo.updateOrderFromDeliveryAction(updated)
            stopGpsTracking(order.id, driverUserId, "STOPPED_FAILED")
            val (t, b) = notifManager.buildStatusTitleAndBody(order.orderNumber, NurseryOrderStatus.FAILED_DELIVERY, lang)
            notifManager.publishOrderEventNotification(order.id, order.customerId, "FAILED_DELIVERY", t, "$b: $cleanReason")
            notifManager.publishOrderEventNotification(order.id, order.sellerUserId, "FAILED_DELIVERY_SELLER", t, "$b: $cleanReason")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------
    // Live FusedLocation GPS Tracking (Strictly Consent & Status Gated)
    // -------------------------------------------------------------

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun startActiveDeliveryGpsTracking(order: NurseryOrder, driverUserId: String): Result<Unit> {
        if (!order.normalizedStatus.allowsLiveGpsTracking) {
            return Result.failure(IllegalStateException("GPS sharing is only permitted during PICKED_UP or OUT_FOR_DELIVERY"))
        }
        val profile = _partnersFlow.value.firstOrNull { it.userId == driverUserId }
        if (profile?.isApproved != true || !profile.locationSharingConsent) {
            return Result.failure(SecurityException("Opt-in location sharing consent required"))
        }
        if (!hasLocationPermission()) {
            scope.launch { stopGpsTracking(order.id, driverUserId, "STOPPED_PERMISSION_REVOKED") }
            return Result.failure(SecurityException("Location permission not granted"))
        }

        stopLocalLocationCallbackOnly()
        _activeTrackedOrderId.value = order.id

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        runCatching {
            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null && hasLocationPermission()) {
                    scope.launch {
                        publishRealGpsCoordinates(order.id, driverUserId, loc.latitude, loc.longitude)
                    }
                }
            }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 8000L)
            .setMinUpdateIntervalMillis(5000L)
            .setMinUpdateDistanceMeters(10f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                if (!hasLocationPermission()) {
                    scope.launch { stopGpsTracking(order.id, driverUserId, "STOPPED_PERMISSION_REVOKED") }
                    return
                }
                scope.launch {
                    publishRealGpsCoordinates(order.id, driverUserId, loc.latitude, loc.longitude)
                }
            }
        }
        activeLocationCallback = callback
        return try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun publishRealGpsCoordinates(
        orderId: String,
        driverUserId: String,
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0 || (latitude == 0.0 && longitude == 0.0)) {
            return Result.failure(IllegalArgumentException("Invalid GPS coordinates"))
        }
        val now = System.currentTimeMillis()
        val tracking = NurseryDeliveryTracking(
            orderId = orderId,
            deliveryPartnerId = driverUserId,
            latitude = latitude,
            longitude = longitude,
            isTrackingActive = true,
            statusSummary = "ACTIVE",
            lastLocationTimestampMillis = now,
            updatedAtMillis = now
        )
        cacheTracking(tracking)

        val firestore = db
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (firestore != null && authUser != null) {
            return try {
                firestore.collection("nursery_delivery_tracking").document(orderId).set(
                    mapOf(
                        "orderId" to orderId,
                        "deliveryPartnerId" to driverUserId,
                        "latitude" to latitude,
                        "longitude" to longitude,
                        "isTrackingActive" to true,
                        "statusSummary" to "ACTIVE",
                        "lastLocationTimestampMillis" to now,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
        return Result.success(Unit)
    }

    suspend fun stopGpsTracking(
        orderId: String,
        driverUserId: String,
        reasonSummary: String = "STOPPED_BY_PARTNER"
    ) {
        stopLocalLocationCallbackOnly()
        if (_activeTrackedOrderId.value == orderId) {
            _activeTrackedOrderId.value = null
        }
        val existing = _trackingFlow.value[orderId]
        val stopped = NurseryDeliveryTracking(
            orderId = orderId,
            deliveryPartnerId = driverUserId,
            latitude = existing?.latitude,
            longitude = existing?.longitude,
            isTrackingActive = false,
            statusSummary = reasonSummary,
            lastLocationTimestampMillis = existing?.lastLocationTimestampMillis ?: 0L,
            updatedAtMillis = System.currentTimeMillis()
        )
        cacheTracking(stopped)

        val firestore = db ?: return
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return
        runCatching {
            firestore.collection("nursery_delivery_tracking").document(orderId).set(
                mapOf(
                    "orderId" to orderId,
                    "deliveryPartnerId" to driverUserId,
                    "isTrackingActive" to false,
                    "statusSummary" to reasonSummary,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }.onFailure {
            Log.w(TAG, "Stop tracking cloud update deferred: ${it.message}")
        }
    }

    private fun stopLocalLocationCallbackOnly() {
        val cb = activeLocationCallback ?: return
        runCatching {
            LocationServices.getFusedLocationProviderClient(context).removeLocationUpdates(cb)
        }
        activeLocationCallback = null
    }

    // -------------------------------------------------------------
    // Serialization Helpers
    // -------------------------------------------------------------

    private fun cacheTracking(t: NurseryDeliveryTracking) {
        val next = _trackingFlow.value.toMutableMap()
        next[t.orderId] = t
        _trackingFlow.value = next
        val arr = JSONArray()
        next.values.forEach { tr ->
            arr.put(JSONObject().apply {
                put("orderId", tr.orderId)
                put("deliveryPartnerId", tr.deliveryPartnerId)
                if (tr.latitude != null) put("latitude", tr.latitude)
                if (tr.longitude != null) put("longitude", tr.longitude)
                put("isTrackingActive", tr.isTrackingActive)
                put("statusSummary", tr.statusSummary)
                put("lastLocationTimestampMillis", tr.lastLocationTimestampMillis)
                put("updatedAtMillis", tr.updatedAtMillis)
            })
        }
        trackingPrefs.edit().putString("tracking_map", arr.toString()).apply()
    }

    private fun loadTrackingFromDisk(): Map<String, NurseryDeliveryTracking> {
        return runCatching {
            val raw = trackingPrefs.getString("tracking_map", null) ?: return emptyMap()
            val arr = JSONArray(raw)
            val map = mutableMapOf<String, NurseryDeliveryTracking>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val tr = NurseryDeliveryTracking(
                    orderId = o.optString("orderId"),
                    deliveryPartnerId = o.optString("deliveryPartnerId"),
                    latitude = if (o.has("latitude")) o.optDouble("latitude") else null,
                    longitude = if (o.has("longitude")) o.optDouble("longitude") else null,
                    isTrackingActive = o.optBoolean("isTrackingActive", false),
                    statusSummary = o.optString("statusSummary", "LOCATION_UNAVAILABLE"),
                    lastLocationTimestampMillis = o.optLong("lastLocationTimestampMillis", 0L),
                    updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                )
                if (tr.orderId.isNotBlank()) map[tr.orderId] = tr
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun docToTracking(doc: DocumentSnapshot): NurseryDeliveryTracking? {
        val oid = doc.getString("orderId")?.takeIf { it.isNotBlank() } ?: doc.id
        return NurseryDeliveryTracking(
            orderId = oid,
            deliveryPartnerId = doc.getString("deliveryPartnerId").orEmpty(),
            latitude = doc.getDouble("latitude"),
            longitude = doc.getDouble("longitude"),
            isTrackingActive = doc.getBoolean("isTrackingActive") ?: false,
            statusSummary = doc.getString("statusSummary") ?: "LOCATION_UNAVAILABLE",
            lastLocationTimestampMillis = (doc.get("lastLocationTimestampMillis") as? Number)?.toLong() ?: 0L,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    private fun partnerToFirestoreMap(p: DeliveryPartnerProfile): HashMap<String, Any> = hashMapOf(
        "userId" to p.userId,
        "fullName" to p.fullName,
        "phone" to p.phone,
        "vehicleType" to p.vehicleType,
        "vehicleNumber" to p.vehicleNumber,
        "licenseDocumentName" to p.licenseDocumentName,
        "serviceArea" to p.serviceArea,
        "district" to p.district,
        "status" to p.status,
        "isApproved" to p.isApproved,
        "isAvailable" to p.isAvailable,
        "locationSharingConsent" to p.locationSharingConsent,
        "adminNotes" to p.adminNotes,
        "rejectionReason" to p.rejectionReason,
        "reviewedByAdminEmail" to p.reviewedByAdminEmail,
        "appliedAtMillis" to p.appliedAtMillis,
        "updatedAtMillis" to p.updatedAtMillis
    )

    private fun docToPartner(doc: DocumentSnapshot): DeliveryPartnerProfile? {
        val uid = doc.getString("userId")?.takeIf { it.isNotBlank() } ?: doc.id
        val name = doc.getString("fullName")?.takeIf { it.isNotBlank() } ?: return null
        return DeliveryPartnerProfile(
            userId = uid,
            fullName = name,
            phone = doc.getString("phone").orEmpty(),
            vehicleType = doc.getString("vehicleType") ?: "Motorbike",
            vehicleNumber = doc.getString("vehicleNumber").orEmpty(),
            licenseDocumentName = doc.getString("licenseDocumentName").orEmpty(),
            serviceArea = doc.getString("serviceArea").orEmpty(),
            district = doc.getString("district") ?: "Darjeeling",
            status = doc.getString("status") ?: DeliveryPartnerStatus.PENDING.code,
            isApproved = doc.getBoolean("isApproved") ?: false,
            isAvailable = doc.getBoolean("isAvailable") ?: false,
            locationSharingConsent = doc.getBoolean("locationSharingConsent") ?: false,
            adminNotes = doc.getString("adminNotes").orEmpty(),
            rejectionReason = doc.getString("rejectionReason").orEmpty(),
            reviewedByAdminEmail = doc.getString("reviewedByAdminEmail").orEmpty(),
            appliedAtMillis = (doc.get("appliedAtMillis") as? Number)?.toLong() ?: System.currentTimeMillis(),
            updatedAtMillis = (doc.get("updatedAtMillis") as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    private fun savePartnersToDisk(list: List<DeliveryPartnerProfile>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("userId", p.userId)
                put("fullName", p.fullName)
                put("phone", p.phone)
                put("vehicleType", p.vehicleType)
                put("vehicleNumber", p.vehicleNumber)
                put("licenseDocumentName", p.licenseDocumentName)
                put("serviceArea", p.serviceArea)
                put("district", p.district)
                put("status", p.status)
                put("isApproved", p.isApproved)
                put("isAvailable", p.isAvailable)
                put("locationSharingConsent", p.locationSharingConsent)
                put("adminNotes", p.adminNotes)
                put("rejectionReason", p.rejectionReason)
                put("reviewedByAdminEmail", p.reviewedByAdminEmail)
                put("appliedAtMillis", p.appliedAtMillis)
                put("updatedAtMillis", p.updatedAtMillis)
            })
        }
        prefs.edit().putString("partners_list", arr.toString()).apply()
    }

    private fun loadPartnersFromDisk(): List<DeliveryPartnerProfile> {
        return runCatching {
            val raw = prefs.getString("partners_list", null) ?: return emptyList()
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val o = arr.getJSONObject(idx)
                DeliveryPartnerProfile(
                    userId = o.optString("userId"),
                    fullName = o.optString("fullName"),
                    phone = o.optString("phone"),
                    vehicleType = o.optString("vehicleType", "Motorbike"),
                    vehicleNumber = o.optString("vehicleNumber"),
                    licenseDocumentName = o.optString("licenseDocumentName"),
                    serviceArea = o.optString("serviceArea"),
                    district = o.optString("district", "Darjeeling"),
                    status = o.optString("status", DeliveryPartnerStatus.PENDING.code),
                    isApproved = o.optBoolean("isApproved", false),
                    isAvailable = o.optBoolean("isAvailable", false),
                    locationSharingConsent = o.optBoolean("locationSharingConsent", false),
                    adminNotes = o.optString("adminNotes"),
                    rejectionReason = o.optString("rejectionReason"),
                    reviewedByAdminEmail = o.optString("reviewedByAdminEmail"),
                    appliedAtMillis = o.optLong("appliedAtMillis", 0L),
                    updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }
}
