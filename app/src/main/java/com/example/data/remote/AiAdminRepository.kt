package com.example.data.remote

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.R
import com.example.data.ai.AiSecurityGuard
import com.example.data.ai.SoilHealthInput
import com.example.data.ai.SoilHealthInterpreter
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AiFeedbackEntity
import com.example.data.local.entity.AiKnowledgeDocEntity
import com.example.data.local.entity.AiResponseCacheEntity
import com.example.data.local.entity.AiTelemetryLogEntity
import com.example.data.local.entity.SoilHealthReportEntity
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AiAdminConfig
import com.example.data.model.AiAdminStatusSnapshot
import com.example.data.model.AiAssistantMode
import com.example.data.model.AiDailyStatsSnapshot
import com.example.data.model.AiProviderHealth
import com.example.data.model.AiProviderKind
import com.example.data.model.AiSourceCitation
import com.example.data.model.AppLanguage
import com.example.ui.ai.AiCitationsCodec
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

private const val ADMIN_AI_TAG = "AiAdminRepository"

/**
 * Manages Admin AI provider configuration, dual-provider health status, RAG knowledge docs,
 * free-first response cache, per-user opt-in farm memory consent, soil health reports,
 * anonymized telemetry logs, and farmer feedback review.
 * Never persists raw API keys, tokens, or unredacted user prompts in SharedPreferences or Firestore.
 */
class AiAdminRepository(
    context: Context,
    private val db: AppDatabase = AppDatabase.getInstance(context)
) {
    private val appContext = context.applicationContext
    private val aiDao = db.aiIntelligenceDao()
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _configState = MutableStateFlow(loadLocalConfig())
    val configState: StateFlow<AiAdminConfig> = _configState.asStateFlow()

    private val _statusState = MutableStateFlow(initialStatus(_configState.value))
    val statusState: StateFlow<AiAdminStatusSnapshot> = _statusState.asStateFlow()

    private fun initialStatus(cfg: AiAdminConfig): AiAdminStatusSnapshot {
        return AiAdminStatusSnapshot(
            geminiHealth = AiProviderHealth.ONLINE,
            openAiHealth = if (cfg.hasValidOpenAiProxy()) AiProviderHealth.ONLINE else AiProviderHealth.UNCONFIGURED,
            lastError = null
        )
    }

    private fun getFirestoreOrNull(): FirebaseFirestore? {
        return try {
            val dbId = appContext.getString(R.string.firestore_database_id)
            if (dbId.isNotBlank()) FirebaseFirestore.getInstance(dbId) else null
        } catch (_: Exception) {
            null
        }
    }

    fun getCurrentConfig(): AiAdminConfig = _configState.value

    private fun loadLocalConfig(): AiAdminConfig {
        return AiAdminConfig(
            primaryProvider = AiProviderKind.fromWire(
                prefs.getString(KEY_PRIMARY_PROVIDER, AiProviderKind.GEMINI.wireValue)
            ),
            backupProviderEnabled = prefs.getBoolean(KEY_BACKUP_ENABLED, false),
            geminiModelName = prefs.getString(KEY_GEMINI_MODEL, "gemini-4-hydrogen")
                .orEmpty().ifBlank { "gemini-4-hydrogen" },
            fallbackGeminiModelName = prefs.getString(KEY_FALLBACK_GEMINI_MODEL, "gemini-3.5-flash-lite")
                .orEmpty().ifBlank { "gemini-3.5-flash-lite" },
            openAiModelName = prefs.getString(KEY_OPENAI_MODEL, "gpt-4o-mini")
                .orEmpty().ifBlank { "gpt-4o-mini" },
            openAiProxyUrl = prefs.getString(KEY_OPENAI_PROXY_URL, "").orEmpty(),
            timeoutMs = prefs.getLong(KEY_TIMEOUT_MS, 25_000L).coerceIn(5_000L, 60_000L),
            fallbackTimeoutMs = prefs.getLong(KEY_FALLBACK_TIMEOUT_MS, 35_000L).coerceIn(5_000L, 60_000L),
            maxRetriesPerProvider = prefs.getInt(KEY_MAX_RETRIES, 1).coerceIn(0, 1),
            rateLimitPerMinute = prefs.getInt(KEY_RATE_LIMIT_PER_MIN, 8).coerceIn(1, 60),
            dailyQuotaPerUser = prefs.getInt(KEY_DAILY_QUOTA, 80).coerceIn(5, 500),
            monthlyBudgetUsd = prefs.getFloat(KEY_MONTHLY_BUDGET_USD, 5.0f).toDouble().coerceIn(0.0, 500.0),
            budgetAlertPercent = prefs.getInt(KEY_BUDGET_ALERT_PERCENT, 80).coerceIn(10, 100),
            enableRagCitations = prefs.getBoolean(KEY_ENABLE_RAG, true),
            enableWeatherContext = prefs.getBoolean(KEY_ENABLE_WEATHER, true),
            enableResponseCache = prefs.getBoolean(KEY_ENABLE_RESPONSE_CACHE, true)
        )
    }

    private fun persistLocalConfig(clean: AiAdminConfig) {
        prefs.edit()
            .putString(KEY_PRIMARY_PROVIDER, clean.primaryProvider.wireValue)
            .putBoolean(KEY_BACKUP_ENABLED, clean.backupProviderEnabled)
            .putString(KEY_GEMINI_MODEL, clean.geminiModelName)
            .putString(KEY_FALLBACK_GEMINI_MODEL, clean.fallbackGeminiModelName)
            .putString(KEY_OPENAI_MODEL, clean.openAiModelName)
            .putString(KEY_OPENAI_PROXY_URL, clean.openAiProxyUrl)
            .putLong(KEY_TIMEOUT_MS, clean.timeoutMs)
            .putLong(KEY_FALLBACK_TIMEOUT_MS, clean.fallbackTimeoutMs)
            .putInt(KEY_MAX_RETRIES, clean.maxRetriesPerProvider)
            .putInt(KEY_RATE_LIMIT_PER_MIN, clean.rateLimitPerMinute)
            .putInt(KEY_DAILY_QUOTA, clean.dailyQuotaPerUser)
            .putFloat(KEY_MONTHLY_BUDGET_USD, clean.monthlyBudgetUsd.toFloat())
            .putInt(KEY_BUDGET_ALERT_PERCENT, clean.budgetAlertPercent)
            .putBoolean(KEY_ENABLE_RAG, clean.enableRagCitations)
            .putBoolean(KEY_ENABLE_WEATHER, clean.enableWeatherContext)
            .putBoolean(KEY_ENABLE_RESPONSE_CACHE, clean.enableResponseCache)
            .commit()

        _configState.value = clean
        _statusState.value = _statusState.value.copy(
            openAiHealth = if (clean.hasValidOpenAiProxy()) AiProviderHealth.ONLINE else AiProviderHealth.UNCONFIGURED
        )
    }

    suspend fun saveAdminConfig(config: AiAdminConfig, adminEmail: String): Result<Unit> {
        val trimmedProxy = config.openAiProxyUrl.trim()
        if (trimmedProxy.isNotEmpty() && (!trimmedProxy.startsWith("https://", ignoreCase = true) || trimmedProxy.contains(" ") || trimmedProxy.length <= 12)) {
            return Result.failure(IllegalArgumentException("OpenAI proxy URL must be a valid https:// endpoint."))
        }

        val clean = config.copy(
            geminiModelName = config.geminiModelName.trim().ifBlank { "gemini-4-hydrogen" },
            fallbackGeminiModelName = config.fallbackGeminiModelName.trim().ifBlank { "gemini-3.5-flash-lite" },
            openAiModelName = config.openAiModelName.trim().ifBlank { "gpt-4o-mini" },
            openAiProxyUrl = trimmedProxy,
            timeoutMs = config.timeoutMs.coerceIn(5_000L, 60_000L),
            fallbackTimeoutMs = config.fallbackTimeoutMs.coerceIn(5_000L, 60_000L),
            maxRetriesPerProvider = config.maxRetriesPerProvider.coerceIn(0, 1),
            rateLimitPerMinute = config.rateLimitPerMinute.coerceIn(1, 60),
            dailyQuotaPerUser = config.dailyQuotaPerUser.coerceIn(5, 500),
            monthlyBudgetUsd = config.monthlyBudgetUsd.coerceIn(0.0, 500.0),
            budgetAlertPercent = config.budgetAlertPercent.coerceIn(10, 100)
        )
        persistLocalConfig(clean)

        try {
            val authUser = Firebase.auth.currentUser
            val firestore = getFirestoreOrNull()
            if (authUser != null && firestore != null && authUser.email.equals(UserSessionManager.ADMIN_EMAIL, ignoreCase = true)) {
                val payload = hashMapOf<String, Any>(
                    "primaryProvider" to clean.primaryProvider.wireValue,
                    "backupProviderEnabled" to clean.backupProviderEnabled,
                    "geminiModelName" to clean.geminiModelName,
                    "fallbackGeminiModelName" to clean.fallbackGeminiModelName,
                    "openAiModelName" to clean.openAiModelName,
                    "openAiProxyUrl" to clean.openAiProxyUrl,
                    "timeoutMs" to clean.timeoutMs,
                    "fallbackTimeoutMs" to clean.fallbackTimeoutMs,
                    "maxRetriesPerProvider" to clean.maxRetriesPerProvider,
                    "rateLimitPerMinute" to clean.rateLimitPerMinute,
                    "dailyQuotaPerUser" to clean.dailyQuotaPerUser,
                    "monthlyBudgetUsd" to clean.monthlyBudgetUsd,
                    "budgetAlertPercent" to clean.budgetAlertPercent,
                    "enableRagCitations" to clean.enableRagCitations,
                    "enableWeatherContext" to clean.enableWeatherContext,
                    "enableResponseCache" to clean.enableResponseCache,
                    "updatedByAdmin" to adminEmail.ifBlank { UserSessionManager.ADMIN_EMAIL }.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.collection("ai_admin_config").document("active").set(payload).await()
            }
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Firestore ai_admin_config sync skipped (local saved): ${e.message}")
        }
        return Result.success(Unit)
    }

    suspend fun syncConfigFromCloud() {
        try {
            if (Firebase.auth.currentUser == null) return
            val firestore = getFirestoreOrNull() ?: return
            val snap = firestore.collection("ai_admin_config").document("active").get().await()
            if (!snap.exists()) return
            val remote = AiAdminConfig(
                primaryProvider = AiProviderKind.fromWire(snap.getString("primaryProvider")),
                backupProviderEnabled = snap.getBoolean("backupProviderEnabled") ?: false,
                geminiModelName = snap.getString("geminiModelName")?.takeIf { it.isNotBlank() } ?: "gemini-4-hydrogen",
                fallbackGeminiModelName = snap.getString("fallbackGeminiModelName")?.takeIf { it.isNotBlank() } ?: "gemini-3.5-flash-lite",
                openAiModelName = snap.getString("openAiModelName")?.takeIf { it.isNotBlank() } ?: "gpt-4o-mini",
                openAiProxyUrl = snap.getString("openAiProxyUrl").orEmpty().takeIf { it.startsWith("https://", true) }.orEmpty(),
                timeoutMs = (snap.getLong("timeoutMs") ?: 25_000L).coerceIn(5_000L, 60_000L),
                fallbackTimeoutMs = (snap.getLong("fallbackTimeoutMs") ?: 35_000L).coerceIn(5_000L, 60_000L),
                maxRetriesPerProvider = (snap.getLong("maxRetriesPerProvider") ?: 1L).toInt().coerceIn(0, 1),
                rateLimitPerMinute = (snap.getLong("rateLimitPerMinute") ?: 8L).toInt().coerceIn(1, 60),
                dailyQuotaPerUser = (snap.getLong("dailyQuotaPerUser") ?: 80L).toInt().coerceIn(5, 500),
                monthlyBudgetUsd = (snap.getDouble("monthlyBudgetUsd") ?: 5.0).coerceIn(0.0, 500.0),
                budgetAlertPercent = (snap.getLong("budgetAlertPercent") ?: 80L).toInt().coerceIn(10, 100),
                enableRagCitations = snap.getBoolean("enableRagCitations") ?: true,
                enableWeatherContext = snap.getBoolean("enableWeatherContext") ?: true,
                enableResponseCache = snap.getBoolean("enableResponseCache") ?: true
            )
            persistLocalConfig(remote)
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Unable to sync ai_admin_config from cloud: ${e.message}")
        }
    }

    // ---- Opt-in Farmer Farm-Memory Consent ----
    fun isFarmerMemoryEnabled(userId: String): Boolean {
        val uid = userId.ifBlank { "guest" }
        return prefs.getBoolean("$KEY_MEMORY_CONSENT_PREFIX$uid", false)
    }

    fun setFarmerMemoryEnabled(userId: String, enabled: Boolean) {
        val uid = userId.ifBlank { "guest" }
        prefs.edit().putBoolean("$KEY_MEMORY_CONSENT_PREFIX$uid", enabled).commit()
    }

    // ---- Free-First AI Response Cache ----
    fun buildCacheKeyHash(
        assistantMode: AiAssistantMode,
        cropId: String,
        language: AppLanguage,
        normalizedPrompt: String
    ): String {
        val canonical = "${assistantMode.wireValue}|${cropId.trim().lowercase()}|${language.name}|${normalizedPrompt.trim().lowercase()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun lookupCachedResponse(
        assistantMode: AiAssistantMode,
        cropId: String,
        language: AppLanguage,
        normalizedPrompt: String
    ): AiResponseCacheEntity? {
        return try {
            val now = System.currentTimeMillis()
            val hash = buildCacheKeyHash(assistantMode, cropId, language, normalizedPrompt)
            val hit = aiDao.getCachedResponse(hash, now)
            if (hit != null) {
                aiDao.incrementCacheHit(hash)
            }
            hit
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Cache lookup failed: ${e.message}")
            null
        }
    }

    suspend fun saveCachedResponse(
        assistantMode: AiAssistantMode,
        cropId: String,
        language: AppLanguage,
        normalizedPrompt: String,
        responseText: String,
        citations: List<AiSourceCitation>,
        providerUsed: AiProviderKind,
        modelUsed: String,
        ttlMillis: Long = 3 * 86_400_000L
    ) {
        if (responseText.isBlank()) return
        try {
            val now = System.currentTimeMillis()
            val hash = buildCacheKeyHash(assistantMode, cropId, language, normalizedPrompt)
            aiDao.upsertCachedResponse(
                AiResponseCacheEntity(
                    cacheKeyHash = hash,
                    assistantMode = assistantMode.wireValue,
                    language = language.name,
                    cropId = cropId.trim().lowercase(),
                    responseText = responseText,
                    citationsJson = AiCitationsCodec.encode(citations),
                    providerUsed = providerUsed.wireValue,
                    modelUsed = modelUsed,
                    hitCount = 0,
                    createdAtMillis = now,
                    expiresAtMillis = now + ttlMillis
                )
            )
            aiDao.pruneExpiredCache(now)
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Cache save failed: ${e.message}")
        }
    }

    suspend fun clearResponseCache() {
        aiDao.clearResponseCache()
    }

    // ---- Soil Health Reports ----
    fun observeSoilReports(userId: String): Flow<List<SoilHealthReportEntity>> =
        aiDao.observeSoilReports(userId.ifBlank { "guest" })

    suspend fun getSoilReportsOnce(userId: String): List<SoilHealthReportEntity> =
        aiDao.getSoilReportsOnce(userId.ifBlank { "guest" })

    suspend fun saveSoilReport(
        userId: String,
        input: SoilHealthInput,
        language: AppLanguage
    ): SoilHealthReportEntity {
        val safeUserId = userId.ifBlank { "guest" }
        val entity = SoilHealthInterpreter.toEntity(
            userId = safeUserId,
            input = input,
            language = language
        )
        aiDao.upsertSoilReport(entity)
        try {
            val authUid = Firebase.auth.currentUser?.uid
            val firestore = getFirestoreOrNull()
            if (authUid != null && authUid == safeUserId && firestore != null) {
                val payload = hashMapOf<String, Any?>(
                    "plotName" to entity.plotName.take(120),
                    "cropId" to entity.cropId.take(64),
                    "soilType" to entity.soilType.take(60),
                    "ph" to entity.ph,
                    "ecDsM" to entity.ecDsM,
                    "organicCarbonPct" to entity.organicCarbonPct,
                    "nitrogenKgHa" to entity.nitrogenKgHa,
                    "phosphorusKgHa" to entity.phosphorusKgHa,
                    "potassiumKgHa" to entity.potassiumKgHa,
                    "sulphurPpm" to entity.sulphurPpm,
                    "zincPpm" to entity.zincPpm,
                    "boronPpm" to entity.boronPpm,
                    "ironPpm" to entity.ironPpm,
                    "labName" to entity.labName.take(120),
                    "reportDate" to entity.reportDate.take(32),
                    "interpretationSummary" to entity.interpretationSummary.take(2500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.collection("users").document(safeUserId)
                    .collection("soilReports").document(entity.id)
                    .set(payload)
                    .await()
            }
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Firestore soilReport sync skipped: ${e.message}")
        }
        return entity
    }

    suspend fun deleteSoilReport(reportId: String, userId: String) {
        val safeUserId = userId.ifBlank { "guest" }
        aiDao.deleteSoilReport(reportId, safeUserId)
        try {
            val authUid = Firebase.auth.currentUser?.uid
            val firestore = getFirestoreOrNull()
            if (authUid != null && authUid == safeUserId && firestore != null) {
                firestore.collection("users").document(safeUserId)
                    .collection("soilReports").document(reportId)
                    .delete()
                    .await()
            }
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Firestore delete soilReport skipped: ${e.message}")
        }
    }

    // ---- Daily & Monthly Budget Stats ----
    fun observeDailyStats(): Flow<AiDailyStatsSnapshot> {
        return combine(aiDao.getRecentTelemetry(500), _configState) { logs, cfg ->
            computeDailyStats(logs, cfg)
        }
    }

    suspend fun getDailyStatsSnapshot(): AiDailyStatsSnapshot {
        val now = System.currentTimeMillis()
        val monthAgo = now - 30L * 86_400_000L
        val logs = aiDao.getTelemetrySinceSync(monthAgo)
        return computeDailyStats(logs, _configState.value)
    }

    private fun computeDailyStats(logs: List<AiTelemetryLogEntity>, cfg: AiAdminConfig): AiDailyStatsSnapshot {
        val now = System.currentTimeMillis()
        val dayAgo = now - 86_400_000L
        val monthAgo = now - 30L * 86_400_000L
        val todayLogs = logs.filter { it.timestampMillis >= dayAgo }
        val monthLogs = logs.filter { it.timestampMillis >= monthAgo }

        val requestsToday = todayLogs.count { it.errorCode != "CACHE_HIT" }
        val cacheHitsToday = todayLogs.count { it.errorCode == "CACHE_HIT" }
        val failuresToday = todayLogs.count { !it.success }
        val tokensToday = todayLogs.sumOf { it.estimatedTokens }
        val tokensMonth = monthLogs.sumOf { it.estimatedTokens }
        val costMonth = monthLogs.sumOf { it.estimatedCostUsd }

        val budgetPct = if (cfg.monthlyBudgetUsd > 0.0) {
            ((costMonth / cfg.monthlyBudgetUsd) * 100.0).toInt().coerceAtLeast(0)
        } else {
            0
        }
        return AiDailyStatsSnapshot(
            requestsToday = requestsToday,
            cacheHitsToday = cacheHitsToday,
            failuresToday = failuresToday,
            tokensToday = tokensToday,
            tokensMonth = tokensMonth,
            estimatedCostMonthUsd = costMonth,
            budgetUsedPercent = budgetPct,
            budgetAlertTriggered = cfg.monthlyBudgetUsd > 0.0 && budgetPct >= cfg.budgetAlertPercent
        )
    }

    suspend fun syncKnowledgeDocsFromCloud() {
        try {
            if (Firebase.auth.currentUser == null) return
            val firestore = getFirestoreOrNull() ?: return
            val snap = firestore.collection("ai_knowledge_docs").get().await()
            val docs = snap.documents.mapNotNull { doc ->
                val titleEn = doc.getString("titleEn") ?: return@mapNotNull null
                val url = doc.getString("sourceUrl") ?: return@mapNotNull null
                val summaryEn = doc.getString("summaryEn") ?: return@mapNotNull null
                AiKnowledgeDocEntity(
                    id = doc.id,
                    titleEn = titleEn,
                    titleBn = doc.getString("titleBn").orEmpty(),
                    titleHi = doc.getString("titleHi").orEmpty(),
                    institution = doc.getString("institution") ?: "ICAR",
                    sourceUrl = url,
                    publicationDate = doc.getString("publicationDate") ?: "2026-11-17",
                    verifiedDate = doc.getString("verifiedDate") ?: "2026-11-17",
                    category = doc.getString("category") ?: "AGRONOMY",
                    applicableCropIdsCsv = doc.getString("applicableCropIdsCsv").orEmpty(),
                    regionTag = doc.getString("regionTag") ?: "West Bengal",
                    keywordsCsv = doc.getString("keywordsCsv").orEmpty(),
                    summaryEn = summaryEn,
                    summaryBn = doc.getString("summaryBn").orEmpty(),
                    summaryHi = doc.getString("summaryHi").orEmpty(),
                    isCustomAdminAdded = true,
                    isActive = doc.getBoolean("isActive") ?: true,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            if (docs.isNotEmpty()) {
                aiDao.upsertKnowledgeDocs(docs)
            }
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Unable to sync ai_knowledge_docs: ${e.message}")
        }
    }

    suspend fun syncTelemetryAndFeedbackForAdmin() {
        try {
            val authUser = Firebase.auth.currentUser ?: return
            if (!authUser.email.equals(UserSessionManager.ADMIN_EMAIL, ignoreCase = true)) return
            val firestore = getFirestoreOrNull() ?: return

            val fbSnap = firestore.collection("ai_feedback")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .await()
            fbSnap.documents.forEach { d ->
                aiDao.insertFeedback(
                    AiFeedbackEntity(
                        id = d.id,
                        userId = d.getString("userId") ?: "farmer",
                        assistantMode = d.getString("assistantMode") ?: "FARMER_AI",
                        cropId = d.getString("cropId").orEmpty(),
                        providerUsed = d.getString("providerUsed") ?: "GEMINI",
                        helpful = d.getBoolean("helpful") ?: true,
                        messagePreview = d.getString("messagePreview").orEmpty(),
                        farmerNote = d.getString("farmerNote").orEmpty(),
                        reviewStatus = d.getString("reviewStatus") ?: "OPEN",
                        timestampMillis = d.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
                    )
                )
            }
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Unable to sync admin telemetry/feedback: ${e.message}")
        }
    }

    fun observeCustomKnowledgeDocs(): Flow<List<AiKnowledgeDocEntity>> = aiDao.getAllKnowledgeDocs()

    suspend fun getCustomKnowledgeDocsSync(): List<AiKnowledgeDocEntity> = aiDao.getActiveKnowledgeDocsSync()

    suspend fun saveCustomKnowledgeDoc(doc: AiKnowledgeDocEntity) {
        aiDao.upsertKnowledgeDoc(doc)
        try {
            val authUser = Firebase.auth.currentUser
            val firestore = getFirestoreOrNull()
            if (authUser != null && firestore != null && authUser.email.equals(UserSessionManager.ADMIN_EMAIL, ignoreCase = true)) {
                val payload = hashMapOf<String, Any>(
                    "titleEn" to doc.titleEn.take(200),
                    "titleBn" to doc.titleBn.take(200),
                    "titleHi" to doc.titleHi.take(200),
                    "institution" to doc.institution.take(150),
                    "sourceUrl" to doc.sourceUrl.take(500),
                    "publicationDate" to doc.publicationDate,
                    "verifiedDate" to doc.verifiedDate,
                    "category" to doc.category.take(60),
                    "applicableCropIdsCsv" to doc.applicableCropIdsCsv,
                    "regionTag" to doc.regionTag,
                    "keywordsCsv" to doc.keywordsCsv,
                    "summaryEn" to doc.summaryEn.take(1500),
                    "summaryBn" to doc.summaryBn.take(1500),
                    "summaryHi" to doc.summaryHi.take(1500),
                    "isActive" to doc.isActive,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.collection("ai_knowledge_docs").document(doc.id).set(payload).await()
            }
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Firestore ai_knowledge_docs sync skipped: ${e.message}")
        }
    }

    suspend fun deleteCustomKnowledgeDoc(id: String) {
        aiDao.deleteKnowledgeDoc(id)
        try {
            val authUser = Firebase.auth.currentUser
            val firestore = getFirestoreOrNull()
            if (authUser != null && firestore != null && authUser.email.equals(UserSessionManager.ADMIN_EMAIL, ignoreCase = true)) {
                firestore.collection("ai_knowledge_docs").document(id).delete().await()
            }
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Firestore delete ai_knowledge_docs skipped: ${e.message}")
        }
    }

    fun observeTelemetry(limit: Int = 80): Flow<List<AiTelemetryLogEntity>> = aiDao.getRecentTelemetry(limit)

    suspend fun clearLocalTelemetry() {
        aiDao.clearTelemetry()
    }

    fun observeFeedback(limit: Int = 80): Flow<List<AiFeedbackEntity>> = aiDao.getRecentFeedback(limit)

    suspend fun submitFeedback(
        userId: String,
        assistantMode: String,
        cropId: String,
        providerUsed: String,
        helpful: Boolean,
        messagePreview: String,
        farmerNote: String = ""
    ) {
        val safeUserId = userId.ifBlank { "guest" }
        val cleanPreview = AiSecurityGuard.redactTechnicalError(messagePreview).take(240)
        val cleanNote = AiSecurityGuard.redactTechnicalError(farmerNote).take(300)
        val entity = AiFeedbackEntity(
            id = "fb_${UUID.randomUUID()}",
            userId = safeUserId,
            assistantMode = assistantMode,
            cropId = cropId.take(64),
            providerUsed = AiProviderKind.fromWire(providerUsed).wireValue,
            helpful = helpful,
            messagePreview = cleanPreview,
            farmerNote = cleanNote,
            reviewStatus = "OPEN"
        )
        aiDao.insertFeedback(entity)

        try {
            val authUid = Firebase.auth.currentUser?.uid
            val firestore = getFirestoreOrNull()
            if (authUid != null && firestore != null) {
                val payload = hashMapOf<String, Any>(
                    "userId" to authUid,
                    "assistantMode" to assistantMode,
                    "cropId" to entity.cropId,
                    "providerUsed" to entity.providerUsed,
                    "helpful" to helpful,
                    "messagePreview" to cleanPreview,
                    "farmerNote" to cleanNote,
                    "reviewStatus" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.collection("ai_feedback").document(entity.id).set(payload).await()
            }
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Firestore ai_feedback sync skipped: ${e.message}")
        }
    }

    suspend fun markFeedbackReviewed(id: String) {
        aiDao.updateFeedbackStatus(id, "REVIEWED")
        try {
            val authUser = Firebase.auth.currentUser
            val firestore = getFirestoreOrNull()
            if (authUser != null && firestore != null && authUser.email.equals(UserSessionManager.ADMIN_EMAIL, ignoreCase = true)) {
                firestore.collection("ai_feedback").document(id).update(
                    mapOf(
                        "reviewStatus" to "REVIEWED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Firestore feedback review update skipped: ${e.message}")
        }
    }

    suspend fun getUserRequestsTodayCount(userId: String): Int {
        val dayAgo = System.currentTimeMillis() - 86_400_000L
        return aiDao.countUserTelemetrySince(userId.ifBlank { "guest" }, dayAgo)
    }

    fun updateProviderHealth(provider: AiProviderKind, health: AiProviderHealth, errorMsg: String?) {
        val cleanErr = errorMsg?.let { AiSecurityGuard.redactTechnicalError(it) }
        _statusState.value = when (provider) {
            AiProviderKind.GEMINI -> _statusState.value.copy(geminiHealth = health, lastError = cleanErr)
            AiProviderKind.OPENAI -> _statusState.value.copy(openAiHealth = health, lastError = cleanErr)
        }
    }

    suspend fun recordTelemetry(
        userId: String,
        assistantMode: String,
        cropId: String,
        provider: AiProviderKind,
        model: String,
        fallbackUsed: Boolean,
        success: Boolean,
        errorCode: String,
        errorSummary: String,
        latencyMs: Long,
        estimatedTokens: Int
    ) {
        val safeUserId = userId.ifBlank { "guest" }
        val costUsd = estimateCostUsd(provider, model, errorCode, estimatedTokens)
        val logId = "tel_${UUID.randomUUID()}"
        val redactedError = if (errorSummary.isBlank()) "" else AiSecurityGuard.redactTechnicalError(errorSummary).take(200)

        aiDao.insertTelemetry(
            AiTelemetryLogEntity(
                id = logId,
                userId = safeUserId,
                assistantMode = assistantMode,
                cropId = cropId.take(64),
                providerUsed = provider.wireValue,
                modelUsed = model.take(64),
                fallbackUsed = fallbackUsed,
                success = success,
                errorCode = errorCode.take(40),
                errorSummary = redactedError,
                latencyMs = latencyMs.coerceAtLeast(0L),
                estimatedTokens = estimatedTokens.coerceAtLeast(0),
                estimatedCostUsd = costUsd
            )
        )

        try {
            val authUid = Firebase.auth.currentUser?.uid
            val firestore = getFirestoreOrNull()
            if (authUid != null && firestore != null) {
                val payload = hashMapOf<String, Any>(
                    "userId" to authUid,
                    "assistantMode" to assistantMode,
                    "cropId" to cropId.take(64),
                    "providerUsed" to provider.wireValue,
                    "modelUsed" to model.take(64),
                    "fallbackUsed" to fallbackUsed,
                    "success" to success,
                    "errorCode" to errorCode.take(40),
                    "errorSummary" to redactedError,
                    "latencyMs" to latencyMs.coerceAtLeast(0L),
                    "estimatedTokens" to estimatedTokens.coerceAtLeast(0),
                    "estimatedCostUsd" to costUsd,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                firestore.collection("ai_telemetry_logs").document(logId).set(payload).await()
            }
        } catch (e: Exception) {
            Log.w(ADMIN_AI_TAG, "Firestore ai_telemetry_logs sync skipped: ${e.message}")
        }
    }

    companion object {
        private const val PREFS_NAME = "krishak_sathi_ai_admin_cfg_v1"
        private const val KEY_PRIMARY_PROVIDER = "primary_provider"
        private const val KEY_BACKUP_ENABLED = "backup_enabled"
        private const val KEY_GEMINI_MODEL = "gemini_model"
        private const val KEY_FALLBACK_GEMINI_MODEL = "fallback_gemini_model"
        private const val KEY_OPENAI_MODEL = "openai_model"
        private const val KEY_OPENAI_PROXY_URL = "openai_proxy_url"
        private const val KEY_TIMEOUT_MS = "timeout_ms"
        private const val KEY_FALLBACK_TIMEOUT_MS = "fallback_timeout_ms"
        private const val KEY_MAX_RETRIES = "max_retries"
        private const val KEY_RATE_LIMIT_PER_MIN = "rate_limit_per_min"
        private const val KEY_DAILY_QUOTA = "daily_quota"
        private const val KEY_MONTHLY_BUDGET_USD = "monthly_budget_usd"
        private const val KEY_BUDGET_ALERT_PERCENT = "budget_alert_percent"
        private const val KEY_ENABLE_RAG = "enable_rag"
        private const val KEY_ENABLE_WEATHER = "enable_weather"
        private const val KEY_ENABLE_RESPONSE_CACHE = "enable_response_cache"
        private const val KEY_MEMORY_CONSENT_PREFIX = "farmer_memory_consent_"

        fun estimateTokens(promptText: String, responseText: String): Int {
            val totalChars = promptText.length + responseText.length
            return ((totalChars + 3) / 4).coerceAtLeast(1)
        }

        fun estimateCostUsd(
            provider: AiProviderKind,
            model: String,
            errorCode: String,
            estimatedTokens: Int
        ): Double {
            if (errorCode == "CACHE_HIT" || estimatedTokens <= 0) return 0.0
            val m = model.lowercase()
            return when {
                provider == AiProviderKind.OPENAI -> (estimatedTokens / 1_000_000.0) * 0.60
                m.contains("argon") -> (estimatedTokens / 1_000_000.0) * 1.25
                // Free-tier Firebase AI Logic models (gemini-4-hydrogen, gemini-3.5-flash-lite, gemini-3.8-flash)
                else -> 0.0
            }
        }
    }
}
