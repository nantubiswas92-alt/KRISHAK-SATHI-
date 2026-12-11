package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Context identifiers linking real-time 1:1 chats, quotation requests, and verified reviews
 * to real marketplace objects or consultations inside KRISHAK SATHI.
 */
object ConnectContextType {
    const val DIRECTORY = "DIRECTORY"
    const val NURSERY_PRODUCT = "NURSERY_PRODUCT"
    const val CROP_LISTING = "CROP_LISTING"
    const val CROP_ORDER = "CROP_ORDER"
    const val MACHINERY_LISTING = "MACHINERY_LISTING"
    const val MACHINERY_BOOKING = "MACHINERY_BOOKING"
    const val NURSERY_ORDER = "NURSERY_ORDER"
    const val EXPERT_CONSULTATION = "EXPERT_CONSULTATION"
    const val SUPPORT = "SUPPORT"

    fun label(type: String, lang: AppLanguage): String = when (type) {
        NURSERY_PRODUCT -> when (lang) {
            AppLanguage.BENGALI -> "নার্সারি চারা"
            AppLanguage.HINDI -> "नर्सरी पौधा"
            AppLanguage.ENGLISH -> "Nursery Product"
        }
        CROP_LISTING -> when (lang) {
            AppLanguage.BENGALI -> "ফসল তালিকা"
            AppLanguage.HINDI -> "फसल सूची"
            AppLanguage.ENGLISH -> "Crop Listing"
        }
        CROP_ORDER -> when (lang) {
            AppLanguage.BENGALI -> "ফসল অর্ডার"
            AppLanguage.HINDI -> "फसल ऑर्डर"
            AppLanguage.ENGLISH -> "Crop Order"
        }
        MACHINERY_LISTING -> when (lang) {
            AppLanguage.BENGALI -> "কৃষি যন্ত্র"
            AppLanguage.HINDI -> "कृषि मशीनरी"
            AppLanguage.ENGLISH -> "Machinery"
        }
        MACHINERY_BOOKING -> when (lang) {
            AppLanguage.BENGALI -> "ভাড়া বুকিং"
            AppLanguage.HINDI -> "किराया बुकिंग"
            AppLanguage.ENGLISH -> "Rental Booking"
        }
        NURSERY_ORDER -> when (lang) {
            AppLanguage.BENGALI -> "ডেলিভারি / অর্ডার"
            AppLanguage.HINDI -> "डिलीवरी / ऑर्डर"
            AppLanguage.ENGLISH -> "Nursery Delivery"
        }
        EXPERT_CONSULTATION -> when (lang) {
            AppLanguage.BENGALI -> "বিশেষজ্ঞ পরামর্শ"
            AppLanguage.HINDI -> "विशेषज्ञ सलाह"
            AppLanguage.ENGLISH -> "Expert Consultation"
        }
        SUPPORT -> when (lang) {
            AppLanguage.BENGALI -> "সহায়তা"
            AppLanguage.HINDI -> "सहायता"
            AppLanguage.ENGLISH -> "Support"
        }
        else -> when (lang) {
            AppLanguage.BENGALI -> "সরাসরি সংযোগ"
            AppLanguage.HINDI -> "सीधा संपर्क"
            AppLanguage.ENGLISH -> "Direct Connect"
        }
    }
}

object QuotationStatus {
    const val OPEN = "OPEN"
    const val QUOTED = "QUOTED"
    const val ACCEPTED = "ACCEPTED"
    const val DECLINED = "DECLINED"
}

object ConsultationStatus {
    const val OPEN = "OPEN"
    const val ASSIGNED = "ASSIGNED"
    const val ANSWERED = "ANSWERED"
    const val CLOSED = "CLOSED"
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantRoles: Map<String, String> = emptyMap(),
    val contextType: String = ConnectContextType.DIRECTORY,
    val contextId: String = "",
    val contextTitle: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageAtMillis: Long = 0L,
    val unreadCount: Map<String, Int> = emptyMap(),
    val blockedByUserIds: List<String> = emptyList(),
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun counterpartyId(myUid: String): String =
        participantIds.firstOrNull { it != myUid } ?: participantIds.firstOrNull().orEmpty()

    fun counterpartyName(myUid: String): String {
        val other = counterpartyId(myUid)
        return participantNames[other]?.takeIf { it.isNotBlank() } ?: "KRISHAK SATHI User"
    }

    fun counterpartyRole(myUid: String): String {
        val other = counterpartyId(myUid)
        return participantRoles[other].orEmpty()
    }

    fun unreadFor(myUid: String): Int = (unreadCount[myUid] ?: 0).coerceAtLeast(0)

    fun blockedByMe(myUid: String): Boolean = blockedByUserIds.contains(myUid)

    fun blockedByCounterparty(myUid: String): Boolean {
        val other = counterpartyId(myUid)
        return other.isNotBlank() && blockedByUserIds.contains(other)
    }

    fun chatBlocked(): Boolean = blockedByUserIds.isNotEmpty() || status == "BLOCKED"
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val attachmentName: String = "",
    val attachmentDownloadUrl: String = "",
    val attachmentMimeType: String = "",
    val clientCreatedAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuotationRequest(
    @DocumentId val id: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val requesterPhone: String = "",
    val partnerId: String = "",
    val partnerName: String = "",
    val contextType: String = ConnectContextType.DIRECTORY,
    val contextId: String = "",
    val itemTitle: String = "",
    val requestedQty: String = "",
    val unit: String = "unit",
    val targetPrice: Double = 0.0,
    val location: String = "",
    val notes: String = "",
    val status: String = QuotationStatus.OPEN,
    val partnerQuotedPrice: Double = 0.0,
    val partnerResponseNote: String = "",
    val conversationId: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpertConsultation(
    @DocumentId val id: String = "",
    val farmerId: String = "",
    val farmerName: String = "",
    val expertUserId: String = "",
    val expertName: String = "",
    val cropName: String = "",
    val district: String = "",
    val symptomDescription: String = "",
    val photoName: String = "",
    val photoDownloadUrl: String = "",
    val status: String = ConsultationStatus.OPEN,
    val expertReply: String = "",
    val respondedByExpertId: String = "",
    val respondedByExpertName: String = "",
    val conversationId: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PartnerReview(
    @DocumentId val id: String = "",
    val partnerId: String = "",
    val reviewerUserId: String = "",
    val reviewerName: String = "",
    val transactionType: String = ConnectContextType.NURSERY_ORDER,
    val transactionId: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val verifiedTransaction: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBlockEntry(
    @DocumentId val id: String = "",
    val blockerUserId: String = "",
    val blockedUserId: String = "",
    val blockedUserName: String = "",
    val reason: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null
)
