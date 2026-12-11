package com.example.data.remote

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.R
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AppUserRole
import com.example.data.model.ChatMessage
import com.example.data.model.ConnectContextType
import com.example.data.model.ConsultationStatus
import com.example.data.model.Conversation
import com.example.data.model.ExpertConsultation
import com.example.data.model.PartnerReview
import com.example.data.model.QuotationRequest
import com.example.data.model.QuotationStatus
import com.example.data.model.UserBlockEntry
import com.example.data.repository.TrustAndSafetyRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

private const val CONNECT_TAG = "ConnectRepository"

/**
 * Unified Connect Ecosystem repository managing:
 * - Real-time 1:1 conversations & messages (`conversations/{id}`, `conversations/{id}/messages`)
 * - Direct quotation & purchase requests (`quotation_requests`)
 * - Real verified agricultural expert consultations (`expert_consultations`)
 * - Transaction-verified partner reviews (`partner_reviews` -> updates `public_partners` aggregates)
 * - User block list & Trust/Safety report delegation (`user_blocks`, `fraud_reports`)
 */
class ConnectRepository(private val context: Context) {

    private val db: FirebaseFirestore? by lazy {
        try {
            val dbId = context.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        } catch (e: Exception) {
            Log.e(CONNECT_TAG, "Firestore init failed: ${e.message}")
            null
        }
    }

    private fun requireCloudUid(): String {
        val currentUser = Firebase.auth.currentUser
        if (!UserSessionManager.hasCloudFirebaseSession(context) || currentUser == null || currentUser.uid.isBlank()) {
            throw IllegalStateException("Please sign in with Google to use Connect messaging and consultations.")
        }
        return currentUser.uid
    }

    fun buildDeterministicConversationId(
        uidA: String,
        uidB: String,
        contextType: String,
        contextId: String
    ): String {
        val pair = listOf(uidA.trim(), uidB.trim()).sorted().joinToString("_")
        val cleanType = contextType.trim().uppercase().replace(Regex("[^A-Z0-9_]"), "_").take(24)
        val cleanCtx = contextId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
        return if (cleanCtx.isBlank()) "${pair}_$cleanType" else "${pair}_${cleanType}_$cleanCtx"
    }

    fun observeUserConversations(userId: String): Flow<List<Conversation>> {
        val firestore = db
        val activeUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (firestore == null || activeUid.isNullOrBlank() || activeUid != userId || !UserSessionManager.hasCloudFirebaseSession(context)) {
            return flowOf(emptyList())
        }
        return firestore.collection("conversations")
            .whereArrayContains("participantIds", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java)
                    .sortedByDescending { it.lastMessageAtMillis }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(CONNECT_TAG, "Conversations observer fallback: ${e.message}")
                emit(emptyList())
            }
    }

    fun observeConversation(conversationId: String): Flow<Conversation?> {
        val firestore = db
        val activeUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (firestore == null || conversationId.isBlank() || activeUid.isNullOrBlank()) {
            return flowOf(null)
        }
        return firestore.collection("conversations")
            .document(conversationId)
            .snapshots()
            .map { snap -> snap.toObject(Conversation::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(null)
            }
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> {
        val firestore = db
        val activeUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (firestore == null || conversationId.isBlank() || activeUid.isNullOrBlank()) {
            return flowOf(emptyList())
        }
        return firestore.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .orderBy("clientCreatedAtMillis")
            .snapshots()
            .map { snap -> snap.toObjects(ChatMessage::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(CONNECT_TAG, "Messages observer fallback: ${e.message}")
                emit(emptyList())
            }
    }

    fun observeBlockedUsers(userId: String): Flow<List<UserBlockEntry>> {
        val firestore = db
        val activeUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (firestore == null || activeUid.isNullOrBlank() || activeUid != userId) {
            return flowOf(emptyList())
        }
        return firestore.collection("user_blocks")
            .whereEqualTo("blockerUserId", userId)
            .snapshots()
            .map { snap -> snap.toObjects(UserBlockEntry::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
    }

    suspend fun startOrGetConversation(
        otherUserId: String,
        otherUserName: String,
        otherUserRoleLabel: String,
        myName: String,
        myRoleLabel: String,
        contextType: String = ConnectContextType.DIRECTORY,
        contextId: String = "",
        contextTitle: String = ""
    ): Result<String> = runCatching {
        val myUid = requireCloudUid()
        val firestore = db ?: error("Cloud Firestore unavailable")
        val targetUid = otherUserId.trim()
        require(targetUid.isNotBlank()) { "Partner user account ID is required to start chat." }
        require(targetUid != myUid) { "You cannot start a conversation with yourself." }

        val convId = buildDeterministicConversationId(myUid, targetUid, contextType, contextId)
        val blockSnap = runCatching {
            firestore.collection("user_blocks").document("${myUid}_$targetUid").get().await()
        }.getOrNull()
        val blockedOtherWay = runCatching {
            firestore.collection("user_blocks").document("${targetUid}_$myUid").get().await()
        }.getOrNull()
        if (blockSnap?.exists() == true || blockedOtherWay?.exists() == true) {
            error("Chat unavailable because one of the participants has blocked this contact.")
        }

        val docRef = firestore.collection("conversations").document(convId)
        val existing = docRef.get().await()
        if (!existing.exists()) {
            val now = System.currentTimeMillis()
            val sortedIds = listOf(myUid, targetUid).sorted()
            val payload = hashMapOf<String, Any>(
                "participantIds" to sortedIds,
                "participantNames" to mapOf(
                    myUid to myName.ifBlank { "Farmer" }.take(100),
                    targetUid to otherUserName.ifBlank { "Partner" }.take(100)
                ),
                "participantRoles" to mapOf(
                    myUid to myRoleLabel.ifBlank { AppUserRole.FARMER_CUSTOMER.enLabel }.take(80),
                    targetUid to otherUserRoleLabel.ifBlank { "Partner" }.take(80)
                ),
                "contextType" to contextType.trim().take(40),
                "contextId" to contextId.trim().take(80),
                "contextTitle" to contextTitle.trim().take(140),
                "lastMessageText" to "",
                "lastMessageSenderId" to "",
                "lastMessageAtMillis" to now,
                "unreadCount" to mapOf(myUid to 0, targetUid to 0),
                "blockedByUserIds" to emptyList<String>(),
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } else {
            val patch = hashMapOf<String, Any>(
                "participantNames.$myUid" to myName.ifBlank { "Farmer" }.take(100),
                "participantNames.$targetUid" to otherUserName.ifBlank { "Partner" }.take(100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (contextTitle.isNotBlank()) patch["contextTitle"] = contextTitle.trim().take(140)
            runCatching { docRef.update(patch).await() }
        }
        convId
    }

    suspend fun sendMessage(
        conversationId: String,
        senderName: String,
        text: String,
        attachmentUri: Uri? = null,
        attachmentDisplayName: String = ""
    ): Result<Unit> = runCatching {
        val myUid = requireCloudUid()
        val firestore = db ?: error("Cloud Firestore unavailable")
        val trimmed = text.trim()
        require(trimmed.isNotBlank() || attachmentUri != null) { "Please enter a message or choose a photo." }

        val convRef = firestore.collection("conversations").document(conversationId)
        val convSnap = convRef.get().await()
        require(convSnap.exists()) { "Conversation not found." }
        val conv = convSnap.toObject(Conversation::class.java) ?: error("Invalid conversation.")
        require(myUid in conv.participantIds) { "You are not a participant of this conversation." }
        if (conv.chatBlocked()) {
            error("Cannot send messages because this conversation is currently blocked.")
        }

        var downloadUrl = ""
        var resolvedFileName = attachmentDisplayName.trim()
        var mimeType = ""
        if (attachmentUri != null) {
            mimeType = context.contentResolver.getType(attachmentUri).orEmpty()
            if (resolvedFileName.isBlank()) {
                resolvedFileName = "photo_${System.currentTimeMillis()}.jpg"
            }
            val uploaded = MachineryImageStorageManager.uploadConnectAttachmentPhoto(
                context = context,
                folderScope = conversationId,
                uri = attachmentUri
            ).getOrNull()
            if (uploaded != null) {
                downloadUrl = uploaded.downloadUrl
            }
        }

        val now = System.currentTimeMillis()
        val msgId = "msg_${now}_${UUID.randomUUID().toString().take(6)}"
        val msgRef = convRef.collection("messages").document(msgId)
        val otherUid = conv.counterpartyId(myUid)
        val prevOtherUnread = (conv.unreadCount[otherUid] ?: 0).coerceAtLeast(0)
        val preview = when {
            trimmed.isNotBlank() -> trimmed.take(120)
            resolvedFileName.isNotBlank() -> "Photo: ${resolvedFileName.take(80)}"
            else -> "Photo attachment"
        }

        val batch = firestore.batch()
        batch.set(
            msgRef,
            hashMapOf<String, Any>(
                "conversationId" to conversationId,
                "senderId" to myUid,
                "senderName" to senderName.ifBlank { "User" }.take(100),
                "text" to trimmed.take(1500),
                "attachmentName" to resolvedFileName.take(120),
                "attachmentDownloadUrl" to downloadUrl,
                "attachmentMimeType" to mimeType.take(60),
                "clientCreatedAtMillis" to now,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        val convUpdates = hashMapOf<String, Any>(
            "lastMessageText" to preview,
            "lastMessageSenderId" to myUid,
            "lastMessageAtMillis" to now,
            "unreadCount.$myUid" to 0,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (otherUid.isNotBlank()) {
            convUpdates["unreadCount.$otherUid"] = prevOtherUnread + 1
        }
        batch.update(convRef, convUpdates)
        batch.commit().await()
    }

    suspend fun markConversationRead(conversationId: String) {
        val myUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
        val firestore = db ?: return
        if (conversationId.isBlank()) return
        runCatching {
            firestore.collection("conversations")
                .document(conversationId)
                .update("unreadCount.$myUid", 0)
                .await()
        }
    }

    suspend fun blockUser(
        blockedUserId: String,
        blockedUserName: String,
        conversationId: String? = null,
        reason: String = ""
    ): Result<Unit> = runCatching {
        val myUid = requireCloudUid()
        val firestore = db ?: error("Cloud Firestore unavailable")
        val targetUid = blockedUserId.trim()
        require(targetUid.isNotBlank() && targetUid != myUid) { "Invalid user to block." }

        val batch = firestore.batch()
        val blockRef = firestore.collection("user_blocks").document("${myUid}_$targetUid")
        batch.set(
            blockRef,
            hashMapOf<String, Any>(
                "blockerUserId" to myUid,
                "blockedUserId" to targetUid,
                "blockedUserName" to blockedUserName.ifBlank { "User" }.take(100),
                "reason" to reason.trim().take(240),
                "createdAtMillis" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        if (!conversationId.isNullOrBlank()) {
            val convRef = firestore.collection("conversations").document(conversationId)
            batch.update(
                convRef,
                mapOf(
                    "blockedByUserIds" to FieldValue.arrayUnion(myUid),
                    "status" to "BLOCKED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun unblockUser(
        blockedUserId: String,
        conversationId: String? = null
    ): Result<Unit> = runCatching {
        val myUid = requireCloudUid()
        val firestore = db ?: error("Cloud Firestore unavailable")
        val targetUid = blockedUserId.trim()
        require(targetUid.isNotBlank()) { "Invalid user ID." }

        firestore.collection("user_blocks").document("${myUid}_$targetUid").delete().await()
        if (!conversationId.isNullOrBlank()) {
            val convRef = firestore.collection("conversations").document(conversationId)
            val snap = convRef.get().await()
            val conv = snap.toObject(Conversation::class.java)
            val remaining = conv?.blockedByUserIds?.filter { it != myUid }.orEmpty()
            convRef.update(
                mapOf(
                    "blockedByUserIds" to remaining,
                    "status" to if (remaining.isEmpty()) "ACTIVE" else "BLOCKED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun reportPartnerOrChat(
        targetType: String,
        targetId: String,
        targetName: String,
        targetOwnerUserId: String,
        reasonCode: String,
        description: String,
        reporterName: String
    ): Result<Unit> {
        val myUid = runCatching { requireCloudUid() }.getOrElse {
            return Result.failure(it)
        }
        return TrustAndSafetyRepository(context).submitFraudReport(
            targetType = targetType,
            targetId = targetId,
            targetName = targetName,
            sellerUserId = targetOwnerUserId,
            reasonCode = reasonCode,
            description = description,
            reporterUserId = myUid,
            reporterName = reporterName
        ).map { Unit }
    }

    // --- Quotation Requests ---

    fun observeIncomingQuotations(partnerId: String): Flow<List<QuotationRequest>> {
        val firestore = db
        val activeUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (firestore == null || activeUid.isNullOrBlank() || activeUid != partnerId) {
            return flowOf(emptyList())
        }
        return firestore.collection("quotation_requests")
            .whereEqualTo("partnerId", partnerId)
            .snapshots()
            .map { snap -> snap.toObjects(QuotationRequest::class.java).sortedByDescending { it.createdAtMillis } }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
    }

    fun observeOutgoingQuotations(requesterId: String): Flow<List<QuotationRequest>> {
        val firestore = db
        val activeUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (firestore == null || activeUid.isNullOrBlank() || activeUid != requesterId) {
            return flowOf(emptyList())
        }
        return firestore.collection("quotation_requests")
            .whereEqualTo("requesterId", requesterId)
            .snapshots()
            .map { snap -> snap.toObjects(QuotationRequest::class.java).sortedByDescending { it.createdAtMillis } }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
    }

    suspend fun submitQuotationRequest(
        partnerId: String,
        partnerName: String,
        requesterName: String,
        requesterPhone: String,
        contextType: String,
        contextId: String,
        itemTitle: String,
        requestedQty: String,
        unit: String,
        targetPrice: Double,
        location: String,
        notes: String
    ): Result<String> = runCatching {
        val myUid = requireCloudUid()
        val firestore = db ?: error("Cloud Firestore unavailable")
        require(partnerId.isNotBlank() && partnerId != myUid) { "Valid partner required." }
        require(itemTitle.isNotBlank()) { "Please specify the product or service needed." }
        require(requestedQty.isNotBlank()) { "Please enter requested quantity or duration." }

        val convId = startOrGetConversation(
            otherUserId = partnerId,
            otherUserName = partnerName,
            otherUserRoleLabel = "Partner",
            myName = requesterName,
            myRoleLabel = AppUserRole.FARMER_CUSTOMER.enLabel,
            contextType = contextType,
            contextId = contextId.ifBlank { "quote_${System.currentTimeMillis()}" },
            contextTitle = itemTitle
        ).getOrDefault("")

        val now = System.currentTimeMillis()
        val quoteId = "qt_${now}_${UUID.randomUUID().toString().take(6)}"
        val payload = hashMapOf<String, Any>(
            "requesterId" to myUid,
            "requesterName" to requesterName.ifBlank { "Farmer" }.take(100),
            "requesterPhone" to requesterPhone.trim().take(20),
            "partnerId" to partnerId.trim(),
            "partnerName" to partnerName.ifBlank { "Partner" }.take(120),
            "contextType" to contextType.trim().take(40),
            "contextId" to contextId.trim().take(80),
            "itemTitle" to itemTitle.trim().take(140),
            "requestedQty" to requestedQty.trim().take(60),
            "unit" to unit.trim().ifBlank { "unit" }.take(24),
            "targetPrice" to targetPrice.coerceAtLeast(0.0),
            "location" to location.trim().take(160),
            "notes" to notes.trim().take(500),
            "status" to QuotationStatus.OPEN,
            "partnerQuotedPrice" to 0.0,
            "partnerResponseNote" to "",
            "conversationId" to convId,
            "createdAtMillis" to now,
            "updatedAtMillis" to now,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("quotation_requests").document(quoteId).set(payload).await()
        if (convId.isNotBlank()) {
            sendMessage(
                conversationId = convId,
                senderName = requesterName,
                text = "Quotation request: $itemTitle ($requestedQty $unit)" +
                    if (targetPrice > 0) " • Target ₹${targetPrice.toInt()}" else ""
            )
        }
        quoteId
    }

    suspend fun respondToQuotation(
        quotationId: String,
        newStatus: String,
        quotedPrice: Double,
        responseNote: String
    ): Result<Unit> = runCatching {
        requireCloudUid()
        val firestore = db ?: error("Cloud Firestore unavailable")
        firestore.collection("quotation_requests")
            .document(quotationId)
            .update(
                mapOf(
                    "status" to newStatus,
                    "partnerQuotedPrice" to quotedPrice.coerceAtLeast(0.0),
                    "partnerResponseNote" to responseNote.trim().take(400),
                    "updatedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    // --- Real Agricultural Expert Consultations (No Fake Auto-Replies) ---

    fun observeMyConsultations(farmerId: String): Flow<List<ExpertConsultation>> {
        val firestore = db
        val activeUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (firestore == null || activeUid.isNullOrBlank() || activeUid != farmerId) {
            return flowOf(emptyList())
        }
        return firestore.collection("expert_consultations")
            .whereEqualTo("farmerId", farmerId)
            .snapshots()
            .map { snap -> snap.toObjects(ExpertConsultation::class.java).sortedByDescending { it.createdAtMillis } }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
    }

    fun observeExpertConsultationDesk(): Flow<List<ExpertConsultation>> {
        val firestore = db
        val activeUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (firestore == null || activeUid.isNullOrBlank()) return flowOf(emptyList())
        val isAllowed = UserSessionManager.isAdmin(context) ||
            AppUserRole.AGRICULTURAL_EXPERT in UserSessionManager.getApprovedRoles(context)
        if (!isAllowed) return flowOf(emptyList())

        return firestore.collection("expert_consultations")
            .snapshots()
            .map { snap -> snap.toObjects(ExpertConsultation::class.java).sortedByDescending { it.createdAtMillis } }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
    }

    suspend fun submitExpertConsultation(
        farmerName: String,
        cropName: String,
        district: String,
        symptomDescription: String,
        targetExpertUserId: String = "",
        targetExpertName: String = "",
        photoUri: Uri? = null,
        photoName: String = ""
    ): Result<String> = runCatching {
        val myUid = requireCloudUid()
        val firestore = db ?: error("Cloud Firestore unavailable")
        require(cropName.trim().length >= 2) { "Please enter crop name." }
        require(symptomDescription.trim().length >= 10) { "Please describe symptoms in at least 10 characters." }

        val now = System.currentTimeMillis()
        val consultationId = "cons_${now}_${UUID.randomUUID().toString().take(6)}"
        var downloadUrl = ""
        if (photoUri != null) {
            val uploaded = MachineryImageStorageManager.uploadConnectAttachmentPhoto(
                context = context,
                folderScope = consultationId,
                uri = photoUri
            ).getOrNull()
            if (uploaded != null) {
                downloadUrl = uploaded.downloadUrl
            }
        }

        val initialStatus = if (targetExpertUserId.isNotBlank()) ConsultationStatus.ASSIGNED else ConsultationStatus.OPEN
        val payload = hashMapOf<String, Any>(
            "farmerId" to myUid,
            "farmerName" to farmerName.ifBlank { "Farmer" }.take(100),
            "expertUserId" to targetExpertUserId.trim(),
            "expertName" to targetExpertName.trim().take(120),
            "cropName" to cropName.trim().take(80),
            "district" to district.trim().take(80),
            "symptomDescription" to symptomDescription.trim().take(1500),
            "photoName" to photoName.trim().take(120),
            "photoDownloadUrl" to downloadUrl,
            "status" to initialStatus,
            "expertReply" to "",
            "respondedByExpertId" to "",
            "respondedByExpertName" to "",
            "conversationId" to "",
            "createdAtMillis" to now,
            "updatedAtMillis" to now,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("expert_consultations").document(consultationId).set(payload).await()
        consultationId
    }

    suspend fun respondToExpertConsultation(
        consultationId: String,
        expertDisplayName: String,
        replyText: String
    ): Result<Unit> = runCatching {
        val myUid = requireCloudUid()
        val firestore = db ?: error("Cloud Firestore unavailable")
        val isVerifiedExpertOrAdmin = UserSessionManager.isAdmin(context) ||
            AppUserRole.AGRICULTURAL_EXPERT in UserSessionManager.getApprovedRoles(context)
        require(isVerifiedExpertOrAdmin) { "Only Admin-approved Agricultural Experts or Administrators can reply to consultations." }
        require(replyText.trim().length >= 10) { "Please provide a meaningful agronomic reply (at least 10 characters)." }

        firestore.collection("expert_consultations")
            .document(consultationId)
            .update(
                mapOf(
                    "status" to ConsultationStatus.ANSWERED,
                    "expertReply" to replyText.trim().take(2000),
                    "respondedByExpertId" to myUid,
                    "respondedByExpertName" to expertDisplayName.ifBlank { "Verified Agri Expert" }.take(120),
                    "updatedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    // --- Transaction-Verified Partner Reviews (0/0 when unseeded) ---

    fun observePartnerReviews(partnerId: String): Flow<List<PartnerReview>> {
        val firestore = db
        if (firestore == null || partnerId.isBlank()) return flowOf(emptyList())
        return firestore.collection("partner_reviews")
            .whereEqualTo("partnerId", partnerId)
            .snapshots()
            .map { snap -> snap.toObjects(PartnerReview::class.java).sortedByDescending { it.createdAtMillis } }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
    }

    suspend fun submitVerifiedPartnerReview(
        partnerId: String,
        reviewerName: String,
        transactionType: String,
        transactionId: String,
        rating: Int,
        comment: String
    ): Result<Unit> = runCatching {
        val myUid = requireCloudUid()
        val firestore = db ?: error("Cloud Firestore unavailable")
        val cleanTxnId = transactionId.trim()
        require(partnerId.isNotBlank() && partnerId != myUid) { "Cannot review yourself." }
        require(cleanTxnId.isNotBlank()) { "A verified order, booking, or consultation ID is required." }
        require(rating in 1..5) { "Rating must be between 1 and 5 stars." }
        require(comment.trim().length >= 4) { "Please enter a brief review comment." }

        val reviewDocId = "${transactionType.trim().uppercase()}_${cleanTxnId.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_$myUid"
        val now = System.currentTimeMillis()
        firestore.collection("partner_reviews")
            .document(reviewDocId)
            .set(
                hashMapOf<String, Any>(
                    "partnerId" to partnerId,
                    "reviewerUserId" to myUid,
                    "reviewerName" to reviewerName.ifBlank { "Farmer" }.take(100),
                    "transactionType" to transactionType.trim().take(40),
                    "transactionId" to cleanTxnId.take(80),
                    "rating" to rating,
                    "comment" to comment.trim().take(600),
                    "verifiedTransaction" to true,
                    "createdAtMillis" to now,
                    "createdAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()

        val allReviews = firestore.collection("partner_reviews")
            .whereEqualTo("partnerId", partnerId)
            .get()
            .await()
            .toObjects(PartnerReview::class.java)
        val count = allReviews.size
        val avg = if (count > 0) allReviews.map { it.rating.toDouble() }.average() else 0.0
        firestore.collection("public_partners")
            .document(partnerId)
            .set(
                mapOf(
                    "ratingAverage" to avg,
                    "ratingCount" to count,
                    "updatedAtMillis" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
    }
}
