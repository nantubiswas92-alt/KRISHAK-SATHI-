package com.example.data.repository

import android.content.Context
import android.os.Environment
import com.example.data.datasource.InstitutionalAgriDirectory
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ConsultationAppointmentEntity
import com.example.data.local.entity.ConsultationMessageEntity
import com.example.data.local.entity.ExpertArticleEntity
import com.example.data.local.entity.ExpertAuditLogEntity
import com.example.data.local.entity.ExpertCallbackRequestEntity
import com.example.data.local.entity.ExpertEntity
import com.example.data.local.entity.ExpertQuestionEntity
import com.example.data.local.entity.ExpertReviewEntity
import com.example.data.local.entity.ExpertVerificationTier
import com.example.data.local.entity.SavedExpertArticleEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AppUserRole
import com.example.data.model.PublicPartnerProfile
import com.example.data.remote.ConnectRepository
import com.example.data.remote.PartnerRoleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.io.File
import java.util.UUID

class ExpertRepository(private val context: Context) {
    private val db = AppDatabase.getInstance(context)
    val dao = db.expertConsultationDao()
    private val partnerRoleRepo = PartnerRoleRepository(context)
    private val connectRepo = ConnectRepository(context)

    val verifiedExperts: Flow<List<ExpertEntity>> = dao.getVerifiedExperts()
    val allExperts: Flow<List<ExpertEntity>> = dao.getAllExperts()

    /**
     * Unified canonical stream merging local Room records (institutional directory + any locally
     * verified/registered specialists) AND real Firestore-approved Agricultural Expert partners
     * without erasing either source or fabricating partner entries.
     */
    fun observeUnifiedExperts(): Flow<List<ExpertEntity>> {
        return combine(
            dao.getAllExperts(),
            partnerRoleRepo.observePublicPartners(AppUserRole.AGRICULTURAL_EXPERT)
        ) { localExperts, cloudExpertPartners ->
            val cloudMapped = cloudExpertPartners
                .filter { it.isPubliclyAvailable() }
                .map { partner -> mapCloudPartnerToExpertEntity(partner) }

            val merged = LinkedHashMap<String, ExpertEntity>()
            cloudMapped.forEach { merged[it.id] = it }
            localExperts.forEach { local ->
                if (!merged.containsKey(local.id)) {
                    merged[local.id] = local
                }
            }
            merged.values.sortedWith(
                compareByDescending<ExpertEntity> { it.verificationTier == ExpertVerificationTier.VERIFIED_PLATFORM_EXPERT }
                    .thenByDescending { it.isVerified }
                    .thenByDescending { it.inAppConsultationEnabled }
                    .thenBy { it.name }
            )
        }
    }

    private fun mapCloudPartnerToExpertEntity(p: PublicPartnerProfile): ExpertEntity {
        val location = listOf(p.district, p.state).filter { it.isNotBlank() }.joinToString(", ")
        return ExpertEntity(
            id = "partner_${p.userId}",
            name = p.businessName.ifBlank { p.cityOrTown },
            designation = p.qualifications.ifBlank { "KRISHAK SATHI Verified Agricultural Specialist" },
            qualification = p.qualifications,
            category = com.example.data.local.entity.ExpertCategories.CROP_PRODUCTION,
            yearsExperience = 0,
            registrationId = "PARTNER-${p.userId.take(12)}",
            institution = location.ifBlank { "KRISHAK SATHI Verified Partner" },
            languages = p.languagesCsv.ifBlank { "বাংলা, English" },
            districtsServed = p.serviceArea.ifBlank { location },
            availabilityStatus = if (p.active && !p.suspended) "CONSULTATION_ACTIVE" else "UNAVAILABLE",
            consultationFee = "",
            isVerified = p.platformVerified && !p.suspended,
            rating = if (p.ratingCount > 0) p.ratingAverage else 0.0,
            reviewCount = p.ratingCount,
            photoAvatar = "👨‍🔬",
            supportedCrops = "",
            specializedProblems = p.expertiseSummary,
            phone = p.businessPhone,
            email = "",
            bio = p.expertiseSummary,
            verificationTier = if (p.platformVerified) {
                ExpertVerificationTier.VERIFIED_PLATFORM_EXPERT
            } else {
                ExpertVerificationTier.REGISTERED_EXPERT
            },
            verificationSource = "KRISHAK SATHI Admin Partner Verification",
            lastVerifiedDate = "",
            consultationHours = "",
            officialPortalUrl = "",
            regionState = p.state.ifBlank { "West Bengal" },
            inAppConsultationEnabled = p.platformVerified && p.active && !p.suspended,
            ownerConsentStatus = "PARTNER_CONSENTED",
            consultationMethodsCsv = "CHAT,CALLBACK_REQUEST"
        )
    }

    fun getAppointmentsForFarmer(farmerId: String): Flow<List<ConsultationAppointmentEntity>> =
        dao.getAppointmentsForFarmer(farmerId)

    fun getAppointmentsForExpert(expertId: String): Flow<List<ConsultationAppointmentEntity>> =
        dao.getAppointmentsForExpert(expertId)

    fun getAllAppointments(): Flow<List<ConsultationAppointmentEntity>> =
        dao.getAllAppointments()

    fun observeMessages(expertId: String, farmerId: String): Flow<List<ConsultationMessageEntity>> =
        dao.getMessages(expertId, farmerId)

    fun getQuestionsForFarmer(farmerId: String): Flow<List<ExpertQuestionEntity>> =
        dao.getQuestionsForFarmer(farmerId)

    fun getAllQuestions(): Flow<List<ExpertQuestionEntity>> =
        dao.getAllQuestions()

    fun getCallbacksForFarmer(farmerId: String): Flow<List<ExpertCallbackRequestEntity>> =
        dao.getCallbacksForFarmer(farmerId)

    fun getAllCallbacks(): Flow<List<ExpertCallbackRequestEntity>> =
        dao.getAllCallbacks()

    fun getPublishedArticles(): Flow<List<ExpertArticleEntity>> =
        dao.getPublishedArticles()

    fun getAllArticles(): Flow<List<ExpertArticleEntity>> =
        dao.getAllArticles()

    fun getSavedArticleIds(userId: String): Flow<List<String>> =
        dao.getSavedArticleIds(userId)

    fun getReviews(expertId: String): Flow<List<ExpertReviewEntity>> =
        dao.getReviewsForExpert(expertId)

    fun getAuditLogs(): Flow<List<ExpertAuditLogEntity>> =
        dao.getAuditLogs()

    suspend fun bookAppointment(
        appointment: ConsultationAppointmentEntity,
        currentLanguage: AppLanguage = AppLanguage.BENGALI
    ): Result<Unit> {
        val targetExpert = dao.getExpertById(appointment.expertId)
        if (targetExpert != null &&
            targetExpert.verificationTier == ExpertVerificationTier.INSTITUTIONAL_DIRECTORY &&
            !targetExpert.inAppConsultationEnabled
        ) {
            val msg = when (currentLanguage) {
                AppLanguage.BENGALI -> "এটি একটি পাবলিক প্রাতিষ্ঠানিক ডিরেক্টরি তথ্য — সরাসরি ইন-অ্যাপ স্লট বুকিং এই প্রোফাইলের জন্য সক্রিয় নয়।"
                AppLanguage.HINDI -> "यह सार्वजनिक संस्थागत निर्देशिका प्रविष्टि है — इस प्रोफ़ाइल के लिए लाइव इन-ऐप स्लॉट बुकिंग सक्रिय नहीं है।"
                AppLanguage.ENGLISH -> "This is a public institutional directory listing — live in-app slot booking is not enabled unless the specialist registers and consents."
            }
            return Result.failure(IllegalStateException(msg))
        }

        val conflict = dao.checkDoubleBooking(
            expertId = appointment.expertId,
            date = appointment.scheduledDate,
            timeSlot = appointment.scheduledTimeSlot
        )
        if (conflict != null) {
            val conflictMsg = when (currentLanguage) {
                AppLanguage.BENGALI -> "এই সময়সূচীতে বিশেষজ্ঞ অন্য কৃষকের সাথে পরামর্শে ব্যস্ত আছেন। অনুগ্রহ করে অন্য সময় বেছে নিন।"
                AppLanguage.HINDI -> "इस समय स्लॉट में विशेषज्ञ अन्य किसान के साथ परामर्श में व्यस्त हैं। कृपया कोई दूसरा समय चुनें।"
                AppLanguage.ENGLISH -> "This expert is already booked for the selected time slot. Please choose another slot."
            }
            return Result.failure(IllegalStateException(conflictMsg))
        }
        return try {
            dao.insertAppointment(appointment)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentStatus(id: String, status: String, notes: String = "") {
        dao.updateAppointmentStatus(id, status, notes)
    }

    suspend fun updateAppointmentFollowUp(
        id: String,
        status: String,
        notes: String,
        followUpDate: String,
        followUpNotes: String
    ) {
        dao.updateAppointmentFollowUp(id, status, notes, followUpDate, followUpNotes)
    }

    suspend fun sendMessage(message: ConsultationMessageEntity) {
        dao.insertMessage(message)
    }

    suspend fun submitQuestion(question: ExpertQuestionEntity): Result<Unit> {
        return try {
            dao.insertQuestion(question)
            // Optional best-effort sync to Firestore expert_consultations if signed into cloud Firebase
            val symptomSummary = buildString {
                if (question.cropVariety.isNotBlank()) append("Variety: ${question.cropVariety}. ")
                if (question.growthStage.isNotBlank()) append("Stage: ${question.growthStage}. ")
                if (question.soilInfo.isNotBlank()) append("Soil: ${question.soilInfo}. ")
                append(question.description)
                if (question.consentSharedAiContext && question.aiReferralSummary.isNotBlank()) {
                    append("\n[Shared AI Summary with Farmer Consent]: ${question.aiReferralSummary.take(400)}")
                }
            }
            runCatching {
                connectRepo.submitExpertConsultation(
                    farmerName = question.farmerName,
                    cropName = question.cropName,
                    district = question.district.ifBlank { question.state },
                    symptomDescription = symptomSummary.take(1400),
                    targetExpertUserId = if (question.expertId.startsWith("partner_")) {
                        question.expertId.removePrefix("partner_")
                    } else "",
                    targetExpertName = question.expertName
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun answerQuestion(
        questionId: String,
        status: String,
        reply: String,
        notes: String,
        respondedByName: String,
        followUpDate: String = ""
    ) {
        dao.updateQuestionReply(
            questionId = questionId,
            status = status,
            reply = reply,
            notes = notes,
            respondedByName = respondedByName,
            followUpDate = followUpDate,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun requestCallback(request: ExpertCallbackRequestEntity): Result<Unit> {
        return try {
            dao.insertCallbackRequest(request)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCallbackStatus(id: String, status: String) {
        dao.updateCallbackStatus(id, status)
    }

    suspend fun submitReview(review: ExpertReviewEntity) {
        dao.insertReview(review)
        val reviews = dao.getReviewsSnapshotForExpert(review.expertId)
        if (reviews.isNotEmpty()) {
            val avg = reviews.map { it.rating }.average()
            dao.updateExpertReviewStats(review.expertId, avg, reviews.size)
        }
    }

    suspend fun applyForExpert(expert: ExpertEntity) {
        val sanitized = expert.copy(
            isVerified = false,
            verificationTier = ExpertVerificationTier.REGISTERED_EXPERT,
            rating = 0.0,
            reviewCount = 0,
            inAppConsultationEnabled = false
        )
        dao.insertExpert(sanitized)
    }

    suspend fun verifyOrRejectExpert(
        expertId: String,
        expertName: String,
        approve: Boolean,
        reason: String,
        adminName: String,
        newTier: String = if (approve) ExpertVerificationTier.VERIFIED_PLATFORM_EXPERT else ExpertVerificationTier.REGISTERED_EXPERT,
        verificationSource: String = "KRISHAK SATHI Admin Review",
        inAppEnabled: Boolean = approve
    ) {
        val current = dao.getExpertById(expertId)
        if (current != null) {
            val availability = when {
                approve && inAppEnabled -> "CONSULTATION_ACTIVE"
                newTier == ExpertVerificationTier.INSTITUTIONAL_DIRECTORY -> "INSTITUTION_DIRECTORY"
                else -> "UNAVAILABLE"
            }
            val consent = if (inAppEnabled && approve) "EXPERT_CONSENTED" else current.ownerConsentStatus
            dao.updateExpertVerificationProfile(
                expertId = expertId,
                isVerified = approve && newTier == ExpertVerificationTier.VERIFIED_PLATFORM_EXPERT,
                tier = newTier,
                inAppEnabled = approve && inAppEnabled,
                availabilityStatus = availability,
                verificationSource = verificationSource,
                lastVerifiedDate = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date()),
                consentStatus = consent
            )
        } else {
            dao.updateVerificationStatus(expertId, approve)
        }
        dao.insertAuditLog(
            ExpertAuditLogEntity(
                id = UUID.randomUUID().toString(),
                expertId = expertId,
                expertName = expertName,
                adminAction = if (approve) "APPROVED" else "REJECTED",
                reason = reason,
                adminName = adminName
            )
        )
    }

    suspend fun adminUpsertExpertRecord(
        expert: ExpertEntity,
        adminName: String,
        isNew: Boolean,
        reason: String = if (isNew) "Added verified directory/specialist record" else "Updated expert profile by Admin"
    ): Result<Unit> {
        val currentList = dao.getAllExpertsSnapshot()
        val normalizedReg = expert.registrationId.trim().lowercase()
        val normalizedName = expert.name.trim().lowercase()
        val normalizedInst = expert.institution.trim().lowercase()

        val duplicate = currentList.firstOrNull { existing ->
            existing.id != expert.id && (
                (normalizedReg.isNotBlank() && existing.registrationId.trim().lowercase() == normalizedReg) ||
                    (normalizedName.isNotBlank() && existing.name.trim().lowercase() == normalizedName &&
                        existing.institution.trim().lowercase() == normalizedInst)
                )
        }
        if (duplicate != null) {
            return Result.failure(
                IllegalStateException("Duplicate expert record found for ${duplicate.name} (${duplicate.registrationId}).")
            )
        }

        val sanitized = expert.copy(
            lastVerifiedDate = expert.lastVerifiedDate.ifBlank {
                java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date())
            }
        )
        dao.insertExpert(sanitized)
        dao.insertAuditLog(
            ExpertAuditLogEntity(
                id = UUID.randomUUID().toString(),
                expertId = sanitized.id,
                expertName = sanitized.name,
                adminAction = if (isNew) "ADDED" else "EDITED",
                reason = reason,
                adminName = adminName
            )
        )
        return Result.success(Unit)
    }

    suspend fun suspendOrRemoveExpert(
        expertId: String,
        expertName: String,
        reason: String,
        adminName: String
    ) {
        dao.updateExpertVerificationProfile(
            expertId = expertId,
            isVerified = false,
            tier = ExpertVerificationTier.REGISTERED_EXPERT,
            inAppEnabled = false,
            availabilityStatus = "UNAVAILABLE",
            verificationSource = "Suspended by Admin",
            lastVerifiedDate = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date()),
            consentStatus = "SUSPENDED"
        )
        dao.insertAuditLog(
            ExpertAuditLogEntity(
                id = UUID.randomUUID().toString(),
                expertId = expertId,
                expertName = expertName,
                adminAction = "SUSPENDED",
                reason = reason,
                adminName = adminName
            )
        )
    }

    suspend fun publishArticle(article: ExpertArticleEntity) {
        dao.insertArticle(article)
    }

    suspend fun toggleSaveArticle(userId: String, articleId: String, currentlySaved: Boolean) {
        if (currentlySaved) {
            dao.removeArticleBookmark(userId, articleId)
        } else {
            dao.saveArticleBookmark(
                SavedExpertArticleEntity(
                    id = "${userId}_$articleId",
                    userId = userId,
                    articleId = articleId
                )
            )
        }
    }

    /**
     * Writes an offline-readable agricultural guide (.txt) inside the app's Download directory
     * (compatible with FileProvider `app_downloads` and Android scoped storage with zero permissions).
     */
    fun exportArticleToLocalDownload(article: ExpertArticleEntity, lang: AppLanguage): Result<File> {
        return try {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.filesDir, "downloads")
            if (!baseDir.exists()) baseDir.mkdirs()
            val safeName = article.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(baseDir, "krishak_guide_${safeName}_${lang.code}.txt")
            val content = buildString {
                appendLine("KRISHAK SATHI — Agricultural Education Guide")
                appendLine("=========================================")
                appendLine(article.getTitle(lang))
                appendLine("Author / Source: ${article.authorName}")
                appendLine("Citation: ${article.sourceCitation}")
                appendLine()
                appendLine(article.getSummary(lang))
                appendLine()
                appendLine(article.getBody(lang))
                appendLine()
                appendLine("Safety Notice:")
                appendLine(article.safetyDisclaimer)
            }
            file.writeText(content)
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Non-destructive startup seeding:
     * - Inserts authoritative ICAR / KVK / UBKV institutional directory records via INSERT IGNORE
     *   without deleting or overwriting existing user/partner/expert rows.
     * - Seeds initial evidence-based Farmer Education articles via INSERT IGNORE.
     * - Never creates fake reviews, fake ratings, or fake "Online Now" consultants.
     */
    suspend fun seedInitialExpertsIfEmpty() {
        dao.insertExpertsIgnore(InstitutionalAgriDirectory.starterDirectoryEntries)
        dao.insertArticlesIgnore(InstitutionalAgriDirectory.starterEducationArticles)
    }
}
