package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ai_knowledge_docs",
    indices = [
        Index(value = ["category", "isActive"]),
        Index(value = ["updatedAtMillis"])
    ]
)
data class AiKnowledgeDocEntity(
    @PrimaryKey val id: String,
    val titleEn: String,
    val titleBn: String,
    val titleHi: String,
    val institution: String,
    val sourceUrl: String,
    val publicationDate: String,
    val verifiedDate: String,
    val category: String,
    val applicableCropIdsCsv: String,
    val regionTag: String,
    val keywordsCsv: String,
    val summaryEn: String,
    val summaryBn: String,
    val summaryHi: String,
    val isCustomAdminAdded: Boolean = false,
    val isActive: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ai_telemetry_logs",
    indices = [
        Index(value = ["userId", "timestampMillis"]),
        Index(value = ["providerUsed", "timestampMillis"])
    ]
)
data class AiTelemetryLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val assistantMode: String, // FARMER_AI, PLANT_PROBLEM, GENERAL_AI
    val cropId: String = "",
    val providerUsed: String, // GEMINI, OPENAI
    val modelUsed: String,
    val fallbackUsed: Boolean = false,
    val success: Boolean = true,
    val errorCode: String = "NONE",
    val errorSummary: String = "",
    val latencyMs: Long = 0L,
    val estimatedTokens: Int = 0,
    val estimatedCostUsd: Double = 0.0,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ai_feedback",
    indices = [
        Index(value = ["timestampMillis"]),
        Index(value = ["reviewStatus"])
    ]
)
data class AiFeedbackEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val assistantMode: String,
    val cropId: String = "",
    val providerUsed: String,
    val helpful: Boolean,
    val messagePreview: String,
    val farmerNote: String = "",
    val reviewStatus: String = "OPEN", // OPEN, REVIEWED
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ai_response_cache",
    indices = [
        Index(value = ["expiresAtMillis"]),
        Index(value = ["language", "cropId"])
    ]
)
data class AiResponseCacheEntity(
    @PrimaryKey val cacheKeyHash: String,
    val assistantMode: String,
    val language: String,
    val cropId: String = "",
    val responseText: String,
    val citationsJson: String = "",
    val providerUsed: String = "GEMINI",
    val modelUsed: String = "gemini-4-hydrogen",
    val hitCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val expiresAtMillis: Long = System.currentTimeMillis() + 86_400_000L * 3
)

@Entity(
    tableName = "soil_health_reports",
    indices = [
        Index(value = ["userId", "createdAtMillis"])
    ]
)
data class SoilHealthReportEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val plotName: String,
    val cropId: String = "",
    val soilType: String = "",
    val ph: Double? = null,
    val ecDsM: Double? = null,
    val organicCarbonPct: Double? = null,
    val nitrogenKgHa: Double? = null,
    val phosphorusKgHa: Double? = null,
    val potassiumKgHa: Double? = null,
    val sulphurPpm: Double? = null,
    val zincPpm: Double? = null,
    val boronPpm: Double? = null,
    val ironPpm: Double? = null,
    val labName: String = "",
    val reportDate: String = "",
    val interpretationSummary: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
