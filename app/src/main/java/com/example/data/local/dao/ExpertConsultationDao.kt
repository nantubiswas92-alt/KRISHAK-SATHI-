package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ConsultationAppointmentEntity
import com.example.data.local.entity.ConsultationMessageEntity
import com.example.data.local.entity.ExpertArticleEntity
import com.example.data.local.entity.ExpertAuditLogEntity
import com.example.data.local.entity.ExpertCallbackRequestEntity
import com.example.data.local.entity.ExpertEntity
import com.example.data.local.entity.ExpertQuestionEntity
import com.example.data.local.entity.ExpertReviewEntity
import com.example.data.local.entity.SavedExpertArticleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpertConsultationDao {

    // --- Experts & Institutional Directory ---
    @Query("SELECT * FROM agriculture_experts WHERE isVerified = 1 ORDER BY rating DESC, reviewCount DESC")
    fun getVerifiedExperts(): Flow<List<ExpertEntity>>

    @Query("SELECT * FROM agriculture_experts ORDER BY isVerified DESC, createdAt DESC")
    fun getAllExperts(): Flow<List<ExpertEntity>>

    @Query("SELECT * FROM agriculture_experts ORDER BY isVerified DESC, createdAt DESC")
    suspend fun getAllExpertsSnapshot(): List<ExpertEntity>

    @Query("SELECT * FROM agriculture_experts WHERE id = :id LIMIT 1")
    suspend fun getExpertById(id: String): ExpertEntity?

    @Query("SELECT * FROM agriculture_experts WHERE isVerified = 1 AND category = :category ORDER BY rating DESC")
    fun getVerifiedExpertsByCategory(category: String): Flow<List<ExpertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExperts(experts: List<ExpertEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExpertsIgnore(experts: List<ExpertEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpert(expert: ExpertEntity)

    @Update
    suspend fun updateExpert(expert: ExpertEntity)

    @Query("UPDATE agriculture_experts SET isVerified = :isVerified WHERE id = :expertId")
    suspend fun updateVerificationStatus(expertId: String, isVerified: Boolean)

    @Query("""
        UPDATE agriculture_experts 
        SET isVerified = :isVerified,
            verificationTier = :tier,
            inAppConsultationEnabled = :inAppEnabled,
            availabilityStatus = :availabilityStatus,
            verificationSource = :verificationSource,
            lastVerifiedDate = :lastVerifiedDate,
            ownerConsentStatus = :consentStatus
        WHERE id = :expertId
    """)
    suspend fun updateExpertVerificationProfile(
        expertId: String,
        isVerified: Boolean,
        tier: String,
        inAppEnabled: Boolean,
        availabilityStatus: String,
        verificationSource: String,
        lastVerifiedDate: String,
        consentStatus: String
    )

    @Query("UPDATE agriculture_experts SET rating = :rating, reviewCount = :reviewCount WHERE id = :expertId")
    suspend fun updateExpertReviewStats(expertId: String, rating: Double, reviewCount: Int)

    @Query("SELECT COUNT(*) FROM agriculture_experts")
    suspend fun getExpertCount(): Int

    // --- Appointments ---
    @Query("SELECT * FROM consultation_appointments WHERE farmerId = :farmerId ORDER BY createdAt DESC")
    fun getAppointmentsForFarmer(farmerId: String): Flow<List<ConsultationAppointmentEntity>>

    @Query("SELECT * FROM consultation_appointments WHERE expertId = :expertId ORDER BY createdAt DESC")
    fun getAppointmentsForExpert(expertId: String): Flow<List<ConsultationAppointmentEntity>>

    @Query("SELECT * FROM consultation_appointments ORDER BY createdAt DESC")
    fun getAllAppointments(): Flow<List<ConsultationAppointmentEntity>>

    @Query("""
        SELECT * FROM consultation_appointments 
        WHERE expertId = :expertId 
          AND scheduledDate = :date 
          AND scheduledTimeSlot = :timeSlot 
          AND status IN ('CONFIRMED', 'PENDING') 
        LIMIT 1
    """)
    suspend fun checkDoubleBooking(
        expertId: String,
        date: String,
        timeSlot: String
    ): ConsultationAppointmentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAppointment(appointment: ConsultationAppointmentEntity)

    @Query("UPDATE consultation_appointments SET status = :status, meetingNotes = :notes WHERE id = :id")
    suspend fun updateAppointmentStatus(id: String, status: String, notes: String = "")

    @Query("""
        UPDATE consultation_appointments 
        SET status = :status, meetingNotes = :notes, followUpReminderDate = :followUpDate, expertFollowUpNotes = :followUpNotes 
        WHERE id = :id
    """)
    suspend fun updateAppointmentFollowUp(
        id: String,
        status: String,
        notes: String,
        followUpDate: String,
        followUpNotes: String
    )

    // --- Messages (1-to-1 Chat) ---
    @Query("""
        SELECT * FROM consultation_messages 
        WHERE (expertId = :expertId AND farmerId = :farmerId)
        ORDER BY timestamp ASC
    """)
    fun getMessages(expertId: String, farmerId: String): Flow<List<ConsultationMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ConsultationMessageEntity)

    // --- Structured Farmer Questions ---
    @Query("SELECT * FROM expert_questions WHERE farmerId = :farmerId ORDER BY updatedAtMillis DESC")
    fun getQuestionsForFarmer(farmerId: String): Flow<List<ExpertQuestionEntity>>

    @Query("SELECT * FROM expert_questions ORDER BY updatedAtMillis DESC")
    fun getAllQuestions(): Flow<List<ExpertQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: ExpertQuestionEntity)

    @Query("""
        UPDATE expert_questions 
        SET status = :status,
            expertReply = :reply,
            expertNotes = :notes,
            respondedByName = :respondedByName,
            followUpDate = :followUpDate,
            updatedAtMillis = :updatedAtMillis
        WHERE id = :questionId
    """)
    suspend fun updateQuestionReply(
        questionId: String,
        status: String,
        reply: String,
        notes: String,
        respondedByName: String,
        followUpDate: String,
        updatedAtMillis: Long
    )

    // --- Callback Requests ---
    @Query("SELECT * FROM expert_callbacks WHERE farmerId = :farmerId ORDER BY createdAtMillis DESC")
    fun getCallbacksForFarmer(farmerId: String): Flow<List<ExpertCallbackRequestEntity>>

    @Query("SELECT * FROM expert_callbacks ORDER BY createdAtMillis DESC")
    fun getAllCallbacks(): Flow<List<ExpertCallbackRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallbackRequest(callback: ExpertCallbackRequestEntity)

    @Query("UPDATE expert_callbacks SET status = :status WHERE id = :id")
    suspend fun updateCallbackStatus(id: String, status: String)

    // --- Farmer Education Center Articles & Bookmarks ---
    @Query("SELECT * FROM expert_articles WHERE status = 'PUBLISHED' ORDER BY createdAtMillis DESC")
    fun getPublishedArticles(): Flow<List<ExpertArticleEntity>>

    @Query("SELECT * FROM expert_articles ORDER BY createdAtMillis DESC")
    fun getAllArticles(): Flow<List<ExpertArticleEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertArticlesIgnore(articles: List<ExpertArticleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArticle(article: ExpertArticleEntity)

    @Query("SELECT articleId FROM saved_expert_articles WHERE userId = :userId")
    fun getSavedArticleIds(userId: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveArticleBookmark(saved: SavedExpertArticleEntity)

    @Query("DELETE FROM saved_expert_articles WHERE userId = :userId AND articleId = :articleId")
    suspend fun removeArticleBookmark(userId: String, articleId: String)

    // --- Reviews ---
    @Query("SELECT * FROM expert_reviews WHERE expertId = :expertId ORDER BY createdAt DESC")
    fun getReviewsForExpert(expertId: String): Flow<List<ExpertReviewEntity>>

    @Query("SELECT * FROM expert_reviews WHERE expertId = :expertId")
    suspend fun getReviewsSnapshotForExpert(expertId: String): List<ExpertReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: ExpertReviewEntity)

    // --- Admin Audit Logs ---
    @Query("SELECT * FROM expert_audit_logs ORDER BY timestamp DESC")
    fun getAuditLogs(): Flow<List<ExpertAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: ExpertAuditLogEntity)
}
