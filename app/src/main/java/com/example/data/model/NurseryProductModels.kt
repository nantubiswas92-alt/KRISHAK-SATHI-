package com.example.data.model

import com.google.firebase.firestore.IgnoreExtraProperties
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class NurseryProductCategory(
    val code: String,
    val translationKey: String,
    val bnName: String,
    val hiName: String,
    val enName: String,
    val emoji: String
) {
    FRUIT_PLANTS("fruit_plants", "cat_fruit_plants", "ফল গাছ", "फल के पौधे", "Fruit Plants", "🥭"),
    FLOWER_PLANTS("flower_plants", "cat_flower_plants", "ফুল ও বাগান", "फूलों के पौधे", "Flower Plants", "🌸"),
    INDOOR_PLANTS("indoor_plants", "cat_indoor_plants", "ইনডোর গাছ", "इंडोर पौधे", "Indoor Plants", "🪴"),
    OUTDOOR_PLANTS("outdoor_plants", "cat_outdoor_plants", "আউটডোর গাছ", "आउटडोर पौधे", "Outdoor Plants", "🌳"),
    VEGETABLE_PLANTS("vegetable_plants", "cat_vegetable_plants", "সবজি চারা", "सब्जी के पौधे", "Vegetable Plants", "🥬"),
    MEDICINAL_PLANTS("medicinal_plants", "cat_medicinal_plants", "ঔষধি গাছ", "औषधीय पौधे", "Medicinal Plants", "🌿"),
    SEEDS("seeds", "cat_seeds", "উন্নত বীজ", "उन्नत बीज", "Seeds", "🌾"),
    FERTILIZERS("fertilizers", "cat_fertilizers", "জৈব ও রাসায়নিক সার", "उर्वरक व खाद", "Fertilizers", "🧪"),
    GARDENING_TOOLS("gardening_tools", "cat_gardening_tools", "বাগান যন্ত্রপাতি", "बागवानी उपकरण", "Gardening Tools", "✂️"),
    POTS_ACCESSORIES("pots_accessories", "cat_pots_accessories", "টব ও আনুষাঙ্গিক", "गमले और सहायक सामग्री", "Pots & Accessories", "🏺");

    fun getDisplayName(lang: AppLanguage): String {
        return when (lang) {
            AppLanguage.BENGALI -> bnName
            AppLanguage.HINDI -> hiName
            AppLanguage.ENGLISH -> enName
        }
    }

    companion object {
        fun fromCode(code: String?): NurseryProductCategory {
            return values().firstOrNull { it.code.equals(code, ignoreCase = true) } ?: FRUIT_PLANTS
        }
    }
}

enum class NurseryOrderStatus(
    val code: String,
    val enLabel: String,
    val bnLabel: String,
    val hiLabel: String
) {
    ORDER_PLACED("ORDER_PLACED", "Order Placed (Awaiting Seller)", "অর্ডার জমা হয়েছে (বিক্রেতার অপেক্ষায়)", "ऑर्डर दर्ज (विक्रेता की प्रतीक्षा)"),
    SELLER_ACCEPTED("SELLER_ACCEPTED", "Seller Accepted", "বিক্রেতা অনুমোদন করেছেন", "विक्रेता द्वारा स्वीकृत"),
    PACKING("PACKING", "Packing Saplings", "চারা প্যাকিং চলছে", "पौधों की पैकिंग जारी"),
    READY_FOR_DISPATCH("READY_FOR_DISPATCH", "Ready for Dispatch / Pickup", "ডেলিভারি / পিকআপের জন্য প্রস্তুত", "डिस्पैच / पिकअप के लिए तैयार"),
    PICKED_UP("PICKED_UP", "Picked Up by Partner", "ডেলিভারি পার্টনার সংগ্রহ করেছেন", "पार्टनर द्वारा पिकअप किया गया"),
    OUT_FOR_DELIVERY("OUT_FOR_DELIVERY", "Out for Delivery", "ডেলিভারির পথে", "डिलीवरी के लिए निकला"),
    DELIVERED("DELIVERED", "Delivered", "সফলভাবে ডেলিভারি সম্পন্ন", "सफलतापूर्वक डिलीवर"),
    REJECTED_BY_SELLER("REJECTED_BY_SELLER", "Rejected by Seller", "বিক্রেতা প্রত্যাখ্যান করেছেন", "विक्रेता द्वारा अस्वीकृत"),
    CANCELLED_BY_CUSTOMER("CANCELLED_BY_CUSTOMER", "Cancelled by Customer", "ক্রেতা বাতিল করেছেন", "ग्राहक द्वारा रद्द"),
    FAILED_DELIVERY("FAILED_DELIVERY", "Delivery Failed", "ডেলিভারি ব্যর্থ হয়েছে", "डिलीवरी असफल"),
    DISPUTED("DISPUTED", "Under Dispute Review", "অভিযোগ পর্যালোচনাধীন", "विवाद समीक्षाधीन");

    fun getDisplayName(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> bnLabel
        AppLanguage.HINDI -> hiLabel
        AppLanguage.ENGLISH -> enLabel
    }

    val isTerminal: Boolean
        get() = this in setOf(DELIVERED, REJECTED_BY_SELLER, CANCELLED_BY_CUSTOMER, FAILED_DELIVERY, DISPUTED)

    val canCustomerCancel: Boolean
        get() = this in setOf(ORDER_PLACED, SELLER_ACCEPTED, PACKING, READY_FOR_DISPATCH)

    val allowsLiveGpsTracking: Boolean
        get() = this == PICKED_UP || this == OUT_FOR_DELIVERY

    companion object {
        fun fromCode(raw: String?): NurseryOrderStatus {
            return when (raw?.trim()?.uppercase(Locale.US)) {
                "NEW", "ORDER_PLACED" -> ORDER_PLACED
                "ACCEPTED", "SELLER_ACCEPTED" -> SELLER_ACCEPTED
                "PACKING" -> PACKING
                "READY_FOR_DISPATCH" -> READY_FOR_DISPATCH
                "PICKED_UP" -> PICKED_UP
                "DISPATCHED", "OUT_FOR_DELIVERY" -> OUT_FOR_DELIVERY
                "COMPLETED", "DELIVERED" -> DELIVERED
                "REJECTED_BY_SELLER" -> REJECTED_BY_SELLER
                "CANCELLED", "CANCELLED_BY_CUSTOMER" -> CANCELLED_BY_CUSTOMER
                "FAILED_DELIVERY" -> FAILED_DELIVERY
                "DISPUTED" -> DISPUTED
                else -> ORDER_PLACED
            }
        }
    }
}

enum class FulfillmentMode(val code: String) {
    HOME_DELIVERY("HOME_DELIVERY"),
    SELF_PICKUP("SELF_PICKUP");

    fun getDisplayName(lang: AppLanguage): String = when (this) {
        HOME_DELIVERY -> when (lang) {
            AppLanguage.BENGALI -> "হোম ডেলিভারি"
            AppLanguage.HINDI -> "होम डिलीवरी"
            AppLanguage.ENGLISH -> "Home Delivery"
        }
        SELF_PICKUP -> when (lang) {
            AppLanguage.BENGALI -> "নার্সারি থেকে নিজে সংগ্রহ"
            AppLanguage.HINDI -> "नर्सरी से स्वयं पिकअप"
            AppLanguage.ENGLISH -> "Self-Pickup from Nursery"
        }
    }

    companion object {
        fun fromCode(raw: String?): FulfillmentMode =
            values().firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: HOME_DELIVERY
    }
}

enum class PaymentStatus(val code: String) {
    COD_PENDING("COD_PENDING"),
    COLLECTED("COLLECTED"),
    NOT_APPLICABLE("NOT_APPLICABLE");

    fun getDisplayName(lang: AppLanguage): String = when (this) {
        COD_PENDING -> when (lang) {
            AppLanguage.BENGALI -> "ক্যাশ অন ডেলিভারি (বিক্রেতার অনুমোদনের অপেক্ষায়)"
            AppLanguage.HINDI -> "कैश ऑन डिलीवरी (विक्रेता स्वीकृति शेष)"
            AppLanguage.ENGLISH -> "Cash on Delivery (Pending Seller Acceptance)"
        }
        COLLECTED -> when (lang) {
            AppLanguage.BENGALI -> "নগদ মূল্য পরিশোধিত"
            AppLanguage.HINDI -> "नकद भुगतान प्राप्त"
            AppLanguage.ENGLISH -> "Cash Collected on Delivery"
        }
        NOT_APPLICABLE -> when (lang) {
            AppLanguage.BENGALI -> "প্রযোজ্য নয় (বাতিল)"
            AppLanguage.HINDI -> "लागू नहीं (रद्द)"
            AppLanguage.ENGLISH -> "N/A (Cancelled / Rejected)"
        }
    }

    companion object {
        fun fromCode(raw: String?): PaymentStatus =
            values().firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: COD_PENDING
    }
}

enum class DeliveryAssignmentStatus(val code: String) {
    UNASSIGNED("UNASSIGNED"),
    ASSIGNED("ASSIGNED"),
    ACCEPTED("ACCEPTED"),
    REJECTED("REJECTED");

    companion object {
        fun fromCode(raw: String?): DeliveryAssignmentStatus =
            values().firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: UNASSIGNED
    }
}

enum class DeliveryPartnerStatus(val code: String) {
    NOT_APPLIED("NOT_APPLIED"),
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED"),
    SUSPENDED("SUSPENDED");

    companion object {
        fun fromCode(raw: String?): DeliveryPartnerStatus =
            values().firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@IgnoreExtraProperties
data class NurseryProduct(
    val id: String = "",
    val nurseryId: String = "",
    val nurseryName: String = "",
    val sellerUserId: String = "",
    val productName: String = "",
    val category: String = NurseryProductCategory.FRUIT_PLANTS.code,
    val variety: String = "",
    val plantAge: String = "",
    val images: List<String> = emptyList(),
    val description: String = "",
    val regularPrice: Double = 0.0,
    val discountPrice: Double? = null,
    val availableStock: Int = 10,
    val reservedStock: Int = 0,
    val plantSize: String = "১-২ ফুট (Medium)",
    val plantType: String = "কলম চারা (Grafted)",
    val plantCareInstructions: String = "",
    val deliveryCharge: Double = 0.0,
    val deliveryAvailable: Boolean = true,
    val deliveryRadiusKm: Int = 30,
    val serviceAreasCsv: String = "",
    val productLocation: String = "Siliguri / Jalpaiguri",
    val isApproved: Boolean = true,
    val status: String = "ACTIVE", // "ACTIVE", "OUT_OF_STOCK", "DRAFT", "ARCHIVED"
    val lastOrderId: String = "",
    val linkedPlantId: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val effectivePrice: Double
        get() = if (discountPrice != null && discountPrice > 0.0 && discountPrice < regularPrice) discountPrice else regularPrice

    val isActuallyInStock: Boolean
        get() = status == "ACTIVE" && (availableStock - reservedStock) > 0

    val freeStock: Int
        get() = (availableStock - reservedStock).coerceAtLeast(0)

    fun getDisplayName(lang: AppLanguage): String = com.example.data.datasource.NurseryTranslations.getProductName(this, lang)
    fun getDisplayNurseryName(lang: AppLanguage): String = com.example.data.datasource.NurseryTranslations.getProductNurseryName(this, lang)
    fun getDisplayDescription(lang: AppLanguage): String = com.example.data.datasource.NurseryTranslations.getProductDescription(this, lang)
    fun getDisplaySize(lang: AppLanguage): String = com.example.data.datasource.NurseryTranslations.getProductSize(this, lang)
    fun getDisplayType(lang: AppLanguage): String = com.example.data.datasource.NurseryTranslations.getProductType(this, lang)
    fun getDisplayCare(lang: AppLanguage): String = com.example.data.datasource.NurseryTranslations.getProductCare(this, lang)
    fun getDisplayLocation(lang: AppLanguage): String = com.example.data.datasource.NurseryTranslations.getProductLocation(this, lang)
}

@IgnoreExtraProperties
data class NurseryOrderItem(
    val productId: String = "",
    val productName: String = "",
    val category: String = "",
    val quantity: Int = 1,
    val unitPrice: Double = 0.0,
    val totalPrice: Double = 0.0
)

@IgnoreExtraProperties
data class NurseryOrder(
    val id: String = "",
    val orderNumber: String = OrderOtpUtil.generateOrderNumber(),
    val nurseryId: String = "",
    val nurseryName: String = "",
    val sellerUserId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val fulfillmentMode: String = FulfillmentMode.HOME_DELIVERY.code,
    val items: List<NurseryOrderItem> = emptyList(),
    val subtotalAmount: Double = 0.0,
    val deliveryCharge: Double = 0.0,
    val totalAmount: Double = 0.0,
    val status: String = NurseryOrderStatus.ORDER_PLACED.code,
    val paymentMethod: String = "CASH_ON_DELIVERY",
    val paymentStatus: String = PaymentStatus.COD_PENDING.code,
    val deliveryPartnerId: String = "",
    val deliveryPartnerName: String = "",
    val deliveryPartnerPhone: String = "",
    val deliveryAssignmentStatus: String = DeliveryAssignmentStatus.UNASSIGNED.code,
    val deliveryOtpHash: String = "",
    val verifiedOtpHash: String = "",
    val cancellationReason: String = "",
    val failureReason: String = "",
    val disputeReason: String = "",
    val customerLatitude: Double? = null,
    val customerLongitude: Double? = null,
    val nurseryLatitude: Double? = null,
    val nurseryLongitude: Double? = null,
    val orderDateMillis: Long = System.currentTimeMillis(),
    val updatedDateMillis: Long = System.currentTimeMillis(),
    val pickedUpAtMillis: Long = 0L,
    val outForDeliveryAtMillis: Long = 0L,
    val deliveredAtMillis: Long = 0L,
    val notes: String = ""
) {
    val normalizedStatus: NurseryOrderStatus
        get() = NurseryOrderStatus.fromCode(status)

    val normalizedFulfillment: FulfillmentMode
        get() = FulfillmentMode.fromCode(fulfillmentMode)

    val normalizedPaymentStatus: PaymentStatus
        get() = PaymentStatus.fromCode(paymentStatus)

    val normalizedAssignmentStatus: DeliveryAssignmentStatus
        get() = DeliveryAssignmentStatus.fromCode(deliveryAssignmentStatus)
}

@IgnoreExtraProperties
data class NurseryCartItem(
    val userId: String = "",
    val productId: String = "",
    val nurseryId: String = "",
    val sellerUserId: String = "",
    val nurseryName: String = "",
    val productName: String = "",
    val category: String = "",
    val imageUrl: String = "",
    val unitPrice: Double = 0.0,
    val quantity: Int = 1,
    val deliveryCharge: Double = 0.0,
    val deliveryAvailable: Boolean = true,
    val serviceAreasCsv: String = "",
    val maxAvailableStock: Int = 1,
    val addedAtMillis: Long = System.currentTimeMillis()
) {
    val lineSubtotal: Double get() = unitPrice * quantity
}

@IgnoreExtraProperties
data class DeliveryPartnerProfile(
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val vehicleType: String = "Motorbike",
    val vehicleNumber: String = "",
    val licenseDocumentName: String = "",
    val serviceArea: String = "",
    val district: String = "Darjeeling",
    val status: String = DeliveryPartnerStatus.PENDING.code,
    val isApproved: Boolean = false,
    val isAvailable: Boolean = false,
    val locationSharingConsent: Boolean = false,
    val adminNotes: String = "",
    val rejectionReason: String = "",
    val reviewedByAdminEmail: String = "",
    val appliedAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val normalizedStatus: DeliveryPartnerStatus
        get() = DeliveryPartnerStatus.fromCode(status)
}

@IgnoreExtraProperties
data class NurseryDeliveryTracking(
    val orderId: String = "",
    val deliveryPartnerId: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isTrackingActive: Boolean = false,
    val statusSummary: String = "LOCATION_UNAVAILABLE",
    val lastLocationTimestampMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    val hasValidCoordinates: Boolean
        get() = isTrackingActive &&
            latitude != null && longitude != null &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0 &&
            !(latitude == 0.0 && longitude == 0.0) &&
            lastLocationTimestampMillis > 0L
}

@IgnoreExtraProperties
data class NurseryOrderNotification(
    val id: String = "",
    val orderId: String = "",
    val recipientUserId: String = "",
    val eventType: String = "",
    val title: String = "",
    val body: String = "",
    val isRead: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class SellerDashboardMetrics(
    val totalProducts: Int = 0,
    val activeProducts: Int = 0,
    val outOfStockProducts: Int = 0,
    val newOrdersCount: Int = 0,
    val acceptedOrdersCount: Int = 0,
    val completedOrdersCount: Int = 0,
    val totalSalesAmount: Double = 0.0
)

object OrderOtpUtil {
    private val secureRandom = SecureRandom()

    fun generateOrderId(): String {
        val compactUuid = UUID.randomUUID().toString().replace("-", "").take(12)
        return "ord_${System.currentTimeMillis()}_$compactUuid"
    }

    fun generateOrderNumber(): String {
        val dayStr = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val suffix = (1000 + secureRandom.nextInt(9000))
        val tag = UUID.randomUUID().toString().replace("-", "").take(4).uppercase(Locale.US)
        return "KSN-$dayStr-$suffix$tag"
    }

    fun generateSixDigitOtp(): String {
        val code = 100000 + secureRandom.nextInt(900000)
        return code.toString()
    }

    fun hashOtp(orderId: String, otpCode: String): String {
        val input = "${orderId.trim()}:${otpCode.trim()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
