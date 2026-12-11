package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AppLanguage

/**
 * 20 Core Agricultural Specialist Categories across Agronomy, Pathology,
 * Horticulture, Floriculture, Livestock, Fisheries, Machinery, and Climate-Smart Farming.
 */
object ExpertCategories {
    const val CROP_PRODUCTION = "CROP_PRODUCTION"
    const val PLANT_DISEASE = "PLANT_DISEASE"
    const val ENTOMOLOGY = "ENTOMOLOGY"
    const val SOIL_SCIENCE = "SOIL_SCIENCE"
    const val PLANT_NUTRITION = "PLANT_NUTRITION"
    const val HORTICULTURE = "HORTICULTURE"
    const val FRUIT_SPECIALIST = "FRUIT_SPECIALIST"
    const val FLOWER_CULTIVATION = "FLOWER_CULTIVATION"
    const val VEGETABLE_SPECIALIST = "VEGETABLE_SPECIALIST"
    const val ORGANIC_FARMING = "ORGANIC_FARMING"
    const val IRRIGATION_WATER = "IRRIGATION_WATER"
    const val AGRI_MACHINERY = "AGRI_MACHINERY"
    const val AGRI_ECONOMICS = "AGRI_ECONOMICS"
    const val SEED_NURSERY = "SEED_NURSERY"
    const val AGRI_EXTENSION = "AGRI_EXTENSION"
    const val VETERINARY = "VETERINARY"
    const val FISHERIES = "FISHERIES"
    const val TEA_GARDEN_SPECIALIST = "TEA_GARDEN_SPECIALIST"
    const val HILL_FARMING = "HILL_FARMING"
    const val CLIMATE_SMART_AGRI = "CLIMATE_SMART_AGRI"

    // Legacy compatibility keys mapped cleanly for existing records
    const val CROP_PROTECTION = "CROP_PROTECTION"
    const val POTATO_SPECIALIST = "POTATO_SPECIALIST"
    const val RICE_SPECIALIST = "RICE_SPECIALIST"

    data class CategoryItem(
        val key: String,
        val bengaliName: String,
        val englishName: String,
        val hindiName: String,
        val icon: String
    ) {
        fun getName(lang: AppLanguage): String = when (lang) {
            AppLanguage.BENGALI -> bengaliName
            AppLanguage.HINDI -> hindiName
            AppLanguage.ENGLISH -> englishName
        }
    }

    val ALL_CATEGORIES = listOf(
        CategoryItem(CROP_PRODUCTION, "শস্য উৎপাদন ও কৃষিবিদ্যা", "Crop Production & Agronomy", "फसल उत्पादन व सस्य विज्ञान", "🌾"),
        CategoryItem(PLANT_DISEASE, "উদ্ভিদ রোগ বিশেষজ্ঞ", "Plant Disease Specialist", "पौध रोग विशेषज्ञ", "🔬"),
        CategoryItem(ENTOMOLOGY, "কীটপতঙ্গ ও বালাই দমন", "Pest Management & Entomology", "कीट विज्ञान एवं प्रबंधन", "🐛"),
        CategoryItem(SOIL_SCIENCE, "মৃত্তিকা বিজ্ঞান বিশেষজ্ঞ", "Soil Science Specialist", "मृदा विज्ञान विशेषज्ञ", "🧪"),
        CategoryItem(PLANT_NUTRITION, "সার ও উদ্ভিদ পুষ্টি বিশেষজ্ঞ", "Fertilizer & Plant Nutrition", "उर्वरक व पोषण विशेषज्ञ", "🌿"),
        CategoryItem(HORTICULTURE, "উদ্যানপালন বিশেষজ্ঞ", "Horticulture Specialist", "बागवानी विशेषज्ञ", "🪴"),
        CategoryItem(FRUIT_SPECIALIST, "ফল চাষ বিশেষজ্ঞ", "Fruit Cultivation Specialist", "फल खेती विशेषज्ञ", "🥭"),
        CategoryItem(FLOWER_CULTIVATION, "ফুল ও শোভাবর্ধনকারী উদ্ভিদ", "Flower Cultivation & Floriculture", "पुष्प व सजावटी खेती", "🌸"),
        CategoryItem(VEGETABLE_SPECIALIST, "সবজি চাষ বিশেষজ্ঞ", "Vegetable Farming Specialist", "सब्जी खेती विशेषज्ञ", "🥦"),
        CategoryItem(ORGANIC_FARMING, "জৈব কৃষি বিশেষজ্ঞ", "Organic Farming Specialist", "जैविक खेती विशेषज्ञ", "♻️"),
        CategoryItem(IRRIGATION_WATER, "সেচ ও জল ব্যবস্থাপনা", "Irrigation & Water Management", "सिंचाई व जल प्रबंधन", "💧"),
        CategoryItem(AGRI_MACHINERY, "কৃষি যন্ত্রপাতি বিশেষজ্ঞ", "Agricultural Machinery", "कृषि यंत्र विशेषज्ञ", "🚜"),
        CategoryItem(AGRI_ECONOMICS, "কৃষি অর্থনীতি ও বিপণন", "Agricultural Economics & Marketing", "कृषि अर्थशास्त्र व विपणन", "📊"),
        CategoryItem(SEED_NURSERY, "বীজ প্রযুক্তি ও নার্সারি", "Seed Technology & Nursery", "बीज प्रौद्योगिकी व नर्सरी", "🌱"),
        CategoryItem(AGRI_EXTENSION, "কৃষি সম্প্রসারণ বিশেষজ্ঞ", "Agricultural Extension", "कृषि विस्तार विशेषज्ञ", "📢"),
        CategoryItem(VETERINARY, "পশুপালন ও দুগ্ধ বিশেষজ্ঞ", "Livestock & Dairy Specialist", "पशुपालन व डेयरी विशेषज्ञ", "🐄"),
        CategoryItem(FISHERIES, "মৎস্য চাষ ও জলজ পালন", "Fisheries & Aquaculture", "मत्स्य पालन विशेषज्ञ", "🐟"),
        CategoryItem(TEA_GARDEN_SPECIALIST, "চা চাষ বিশেষজ্ঞ", "Tea Cultivation Specialist", "चाय बागान विशेषज्ञ", "🍵"),
        CategoryItem(HILL_FARMING, "পাহাড়ি কৃষি বিশেষজ্ঞ", "Hill Farming Specialist", "पहाड़ी कृषि विशेषज्ञ", "⛰️"),
        CategoryItem(CLIMATE_SMART_AGRI, "জলবায়ু-সহনশীল কৃষি", "Climate-Smart Agriculture", "जलवायु-अनुकूल कृषि", "🌦️")
    )

    fun matchesCategory(expertCategory: String, filterKey: String): Boolean {
        if (filterKey.isBlank()) return true
        if (expertCategory.equals(filterKey, ignoreCase = true)) return true
        return when (filterKey) {
            ENTOMOLOGY -> expertCategory == CROP_PROTECTION
            CROP_PRODUCTION -> expertCategory == POTATO_SPECIALIST || expertCategory == RICE_SPECIALIST
            else -> false
        }
    }

    fun findDisplayName(categoryKey: String, lang: AppLanguage): String {
        ALL_CATEGORIES.firstOrNull { it.key == categoryKey }?.let { return it.getName(lang) }
        return when (categoryKey) {
            CROP_PROTECTION -> when (lang) {
                AppLanguage.BENGALI -> "ফসল সুরক্ষা ও কীট দমন"
                AppLanguage.HINDI -> "फसल सुरक्षा व कीट नियंत्रण"
                AppLanguage.ENGLISH -> "Crop Protection & Pest Control"
            }
            POTATO_SPECIALIST -> when (lang) {
                AppLanguage.BENGALI -> "আলু চাষ বিশেষজ্ঞ"
                AppLanguage.HINDI -> "आलू की खेती विशेषज्ञ"
                AppLanguage.ENGLISH -> "Potato Farming Specialist"
            }
            RICE_SPECIALIST -> when (lang) {
                AppLanguage.BENGALI -> "ধান চাষ বিশেষজ্ঞ"
                AppLanguage.HINDI -> "धान खेती विशेषज्ञ"
                AppLanguage.ENGLISH -> "Rice Farming Specialist"
            }
            else -> categoryKey
        }
    }
}

/**
 * Three strictly separated verification tiers so public institutional entries
 * are never confused with active, admin-verified KRISHAK SATHI platform consultants.
 */
object ExpertVerificationTier {
    const val INSTITUTIONAL_DIRECTORY = "INSTITUTIONAL_DIRECTORY"
    const val REGISTERED_EXPERT = "REGISTERED_EXPERT"
    const val VERIFIED_PLATFORM_EXPERT = "VERIFIED_PLATFORM_EXPERT"

    fun getLabel(tier: String, lang: AppLanguage): String = when (tier) {
        VERIFIED_PLATFORM_EXPERT -> when (lang) {
            AppLanguage.BENGALI -> "যাচাইকৃত KRISHAK SATHI বিশেষজ্ঞ"
            AppLanguage.HINDI -> "सत्यापित KRISHAK SATHI विशेषज्ञ"
            AppLanguage.ENGLISH -> "Verified KRISHAK SATHI Expert"
        }
        REGISTERED_EXPERT -> when (lang) {
            AppLanguage.BENGALI -> "নিবন্ধিত (যাচাইকরণ অপেক্ষমাণ)"
            AppLanguage.HINDI -> "पंजीकृत (सत्यापन लंबित)"
            AppLanguage.ENGLISH -> "Registered (Pending Verification)"
        }
        else -> when (lang) {
            AppLanguage.BENGALI -> "প্রাতিষ্ঠানিক ডিরেক্টরি (পাবলিক তথ্য)"
            AppLanguage.HINDI -> "संस्थागत निर्देशिका (सार्वजनिक रिकॉर्ड)"
            AppLanguage.ENGLISH -> "Institutional Directory (Public Record)"
        }
    }
}

@Entity(
    tableName = "agriculture_experts",
    indices = [
        Index(value = ["category"]),
        Index(value = ["isVerified"]),
        Index(value = ["registrationId"], unique = true)
    ]
)
data class ExpertEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val designation: String,
    val qualification: String,
    val category: String,
    val yearsExperience: Int,
    val registrationId: String,
    val institution: String,
    val languages: String, // e.g. "বাংলা, English, हिन्दी"
    val districtsServed: String, // e.g. "Darjeeling, Cooch Behar"
    val availabilityStatus: String, // "INSTITUTION_DIRECTORY", "APPOINTMENT_ONLY", "CONSULTATION_ACTIVE", "UNAVAILABLE"
    val consultationFee: String, // Empty if unconfigured / schedule via institution
    val isVerified: Boolean = false,
    val rating: Double = 0.0,
    val reviewCount: Int = 0,
    val photoAvatar: String = "👨‍🔬",
    val supportedCrops: String = "",
    val specializedProblems: String = "",
    val phone: String = "",
    val email: String = "",
    val bio: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    // Additive v18 fields preserving full backwards compatibility
    val verificationTier: String = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
    val verificationSource: String = "",
    val lastVerifiedDate: String = "",
    val consultationHours: String = "",
    val officialPortalUrl: String = "",
    val regionState: String = "West Bengal",
    val inAppConsultationEnabled: Boolean = false,
    val ownerConsentStatus: String = "PUBLIC_DIRECTORY_RECORD",
    val consultationMethodsCsv: String = "INSTITUTION_OFFICE"
)

@Entity(
    tableName = "consultation_appointments",
    indices = [
        Index(value = ["farmerId"]),
        Index(value = ["expertId"]),
        Index(value = ["expertId", "scheduledDate", "scheduledTimeSlot"], unique = true)
    ]
)
data class ConsultationAppointmentEntity(
    @PrimaryKey
    val id: String,
    val farmerId: String,
    val farmerName: String,
    val expertId: String,
    val expertName: String,
    val expertCategory: String,
    val cropName: String,
    val problemDescription: String,
    val consultationMethod: String, // "CHAT", "CALLBACK_REQUEST", "FARM_VISIT", "AUDIO_CALL", "VIDEO_CALL"
    val scheduledDate: String, // "YYYY-MM-DD"
    val scheduledTimeSlot: String, // "10:00 AM - 10:30 AM"
    val status: String, // "PENDING", "CONFIRMED", "REJECTED", "COMPLETED", "CANCELLED"
    val meetingNotes: String = "",
    val fee: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    // Additive v18 fields
    val growthStage: String = "",
    val attachmentPhotoUri: String = "",
    val followUpReminderDate: String = "",
    val expertFollowUpNotes: String = ""
)

@Entity(
    tableName = "consultation_messages",
    indices = [
        Index(value = ["expertId", "farmerId", "timestamp"]),
        Index(value = ["farmerId"])
    ]
)
data class ConsultationMessageEntity(
    @PrimaryKey
    val id: String,
    val expertId: String,
    val farmerId: String,
    val senderRole: String, // "FARMER" or "EXPERT"
    val senderName: String,
    val messageText: String,
    val attachmentPhotoUri: String? = null,
    val cropContext: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(
    tableName = "expert_reviews",
    indices = [
        Index(value = ["expertId"]),
        Index(value = ["farmerId"])
    ]
)
data class ExpertReviewEntity(
    @PrimaryKey
    val id: String,
    val expertId: String,
    val farmerId: String,
    val farmerName: String,
    val rating: Int,
    val reviewText: String,
    val crop: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expert_audit_logs",
    indices = [
        Index(value = ["expertId", "timestamp"])
    ]
)
data class ExpertAuditLogEntity(
    @PrimaryKey
    val id: String,
    val expertId: String,
    val expertName: String,
    val adminAction: String, // "APPROVED", "REJECTED", "SUSPENDED", "ACTIVATED", "DIRECTORY_VERIFIED"
    val reason: String,
    val adminName: String = "KRISHAK SATHI Admin",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expert_questions",
    indices = [
        Index(value = ["farmerId", "createdAtMillis"]),
        Index(value = ["expertId", "status"]),
        Index(value = ["problemCategory"])
    ]
)
data class ExpertQuestionEntity(
    @PrimaryKey
    val id: String,
    val farmerId: String,
    val farmerName: String,
    val expertId: String = "",
    val expertName: String = "",
    val cropName: String,
    val cropVariety: String = "",
    val growthStage: String = "",
    val problemCategory: String,
    val description: String,
    val district: String = "",
    val state: String = "West Bengal",
    val soilInfo: String = "",
    val photoUri: String = "",
    val videoRef: String = "",
    val preferredLanguage: String = "bn",
    val preferredMethod: String = "IN_APP_ANSWER",
    val consentSharedAiContext: Boolean = false,
    val aiReferralSummary: String = "",
    val status: String = "OPEN", // "OPEN", "IN_REVIEW", "ANSWERED", "FOLLOW_UP", "CLOSED"
    val expertReply: String = "",
    val expertNotes: String = "",
    val respondedByName: String = "",
    val followUpDate: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expert_callbacks",
    indices = [
        Index(value = ["farmerId", "createdAtMillis"]),
        Index(value = ["expertId", "status"])
    ]
)
data class ExpertCallbackRequestEntity(
    @PrimaryKey
    val id: String,
    val farmerId: String,
    val farmerName: String,
    val farmerPhone: String,
    val expertId: String,
    val expertName: String,
    val cropTopic: String,
    val preferredTimeWindow: String,
    val notes: String = "",
    val status: String = "REQUESTED", // "REQUESTED", "SCHEDULED", "COMPLETED", "CANCELLED"
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expert_articles",
    indices = [
        Index(value = ["categoryKey"]),
        Index(value = ["status", "createdAtMillis"])
    ]
)
data class ExpertArticleEntity(
    @PrimaryKey
    val id: String,
    val authorExpertId: String,
    val authorName: String,
    val categoryKey: String,
    val titleBn: String,
    val titleHi: String,
    val titleEn: String,
    val summaryBn: String,
    val summaryHi: String,
    val summaryEn: String,
    val bodyBn: String,
    val bodyHi: String,
    val bodyEn: String,
    val sourceCitation: String,
    val safetyDisclaimer: String,
    val status: String = "PUBLISHED", // "DRAFT", "PUBLISHED"
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> titleBn.ifBlank { titleEn }
        AppLanguage.HINDI -> titleHi.ifBlank { titleEn }
        AppLanguage.ENGLISH -> titleEn.ifBlank { titleBn }
    }

    fun getSummary(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> summaryBn.ifBlank { summaryEn }
        AppLanguage.HINDI -> summaryHi.ifBlank { summaryEn }
        AppLanguage.ENGLISH -> summaryEn.ifBlank { summaryBn }
    }

    fun getBody(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> bodyBn.ifBlank { bodyEn }
        AppLanguage.HINDI -> bodyHi.ifBlank { bodyEn }
        AppLanguage.ENGLISH -> bodyEn.ifBlank { bodyBn }
    }
}

@Entity(
    tableName = "saved_expert_articles",
    indices = [
        Index(value = ["userId", "articleId"], unique = true)
    ]
)
data class SavedExpertArticleEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val articleId: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)
