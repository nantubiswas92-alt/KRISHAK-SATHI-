package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.AiFeedbackEntity
import com.example.data.local.entity.AiKnowledgeDocEntity
import com.example.data.local.entity.AiResponseCacheEntity
import com.example.data.local.entity.AiTelemetryLogEntity
import com.example.data.local.entity.SoilHealthReportEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AiIntelligenceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKnowledgeDoc(doc: AiKnowledgeDocEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKnowledgeDocs(docs: List<AiKnowledgeDocEntity>)

    @Query("SELECT * FROM ai_knowledge_docs WHERE isActive = 1 ORDER BY updatedAtMillis DESC")
    suspend fun getActiveKnowledgeDocsSync(): List<AiKnowledgeDocEntity>

    @Query("SELECT * FROM ai_knowledge_docs ORDER BY updatedAtMillis DESC")
    fun getAllKnowledgeDocs(): Flow<List<AiKnowledgeDocEntity>>

    @Query("DELETE FROM ai_knowledge_docs WHERE id = :id")
    suspend fun deleteKnowledgeDoc(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTelemetry(log: AiTelemetryLogEntity)

    @Query("SELECT * FROM ai_telemetry_logs ORDER BY timestampMillis DESC LIMIT :limit")
    fun getRecentTelemetry(limit: Int = 80): Flow<List<AiTelemetryLogEntity>>

    @Query("SELECT * FROM ai_telemetry_logs ORDER BY timestampMillis DESC LIMIT :limit")
    suspend fun getRecentTelemetrySync(limit: Int = 80): List<AiTelemetryLogEntity>

    @Query("SELECT * FROM ai_telemetry_logs WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis DESC")
    suspend fun getTelemetrySinceSync(sinceMillis: Long): List<AiTelemetryLogEntity>

    @Query("SELECT COUNT(*) FROM ai_telemetry_logs WHERE userId = :userId AND timestampMillis >= :sinceMillis AND success = 1 AND errorCode != 'CACHE_HIT'")
    suspend fun countUserTelemetrySince(userId: String, sinceMillis: Long): Int

    @Query("DELETE FROM ai_telemetry_logs")
    suspend fun clearTelemetry()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(fb: AiFeedbackEntity)

    @Query("SELECT * FROM ai_feedback ORDER BY timestampMillis DESC LIMIT :limit")
    fun getRecentFeedback(limit: Int = 80): Flow<List<AiFeedbackEntity>>

    @Query("UPDATE ai_feedback SET reviewStatus = :status WHERE id = :id")
    suspend fun updateFeedbackStatus(id: String, status: String)

    // Response cache (cost optimization for repeated non-personalized FAQ/agronomy queries)
    @Query("SELECT * FROM ai_response_cache WHERE cacheKeyHash = :keyHash AND expiresAtMillis > :nowMillis LIMIT 1")
    suspend fun getCachedResponse(keyHash: String, nowMillis: Long = System.currentTimeMillis()): AiResponseCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedResponse(entry: AiResponseCacheEntity)

    @Query("UPDATE ai_response_cache SET hitCount = hitCount + 1 WHERE cacheKeyHash = :keyHash")
    suspend fun incrementCacheHit(keyHash: String)

    @Query("DELETE FROM ai_response_cache WHERE expiresAtMillis <= :nowMillis")
    suspend fun pruneExpiredCache(nowMillis: Long = System.currentTimeMillis())

    @Query("DELETE FROM ai_response_cache")
    suspend fun clearResponseCache()

    // Soil Health Reports
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSoilReport(report: SoilHealthReportEntity)

    @Query("SELECT * FROM soil_health_reports WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeSoilReports(userId: String): Flow<List<SoilHealthReportEntity>>

    @Query("SELECT * FROM soil_health_reports WHERE userId = :userId ORDER BY createdAtMillis DESC")
    suspend fun getSoilReportsOnce(userId: String): List<SoilHealthReportEntity>

    @Query("DELETE FROM soil_health_reports WHERE id = :id AND userId = :userId")
    suspend fun deleteSoilReport(id: String, userId: String)
}
