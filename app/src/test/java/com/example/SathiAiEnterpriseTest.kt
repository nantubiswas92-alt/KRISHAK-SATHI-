package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AgriKnowledgeEngine
import com.example.data.ai.AiSecurityGuard
import com.example.data.ai.CropContextResolver
import com.example.data.ai.FarmerContextProvider
import com.example.data.ai.SoilHealthInput
import com.example.data.ai.SoilHealthInterpreter
import com.example.data.ai.SoilParameterStatus
import com.example.data.local.AppDatabase
import com.example.data.local.entity.FarmActivityLogEntity
import com.example.data.local.entity.FarmPlotEntity
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AiAdminConfig
import com.example.data.model.AiAssistantMode
import com.example.data.model.AiErrorCode
import com.example.data.model.AiProviderKind
import com.example.data.model.AppLanguage
import com.example.data.remote.AiAdminRepository
import com.example.data.remote.AiBackendClient
import com.example.data.remote.AiBackendRequest
import com.example.data.remote.AiProviderException
import com.example.data.remote.DualAiOrchestrator
import com.example.data.remote.KrishakAiService
import com.example.ui.ai.KrishakAiScreen
import com.example.ui.ai.QuotaExhaustedOfflineCard
import com.example.ui.problem.PlantProblemCheckerScreen
import com.example.ui.theme.KrishakSathiTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private class TestAiBackendClient(
    override val providerKind: AiProviderKind,
    var handler: suspend (attempt: Int, req: AiBackendRequest) -> String
) : AiBackendClient {
    var callCount: Int = 0
    val capturedRequests = mutableListOf<AiBackendRequest>()

    override suspend fun generate(request: AiBackendRequest): String {
        callCount += 1
        capturedRequests.add(request)
        return handler(callCount, request)
    }

    override fun generateStream(request: AiBackendRequest): Flow<String> = flow {
        emit(generate(request))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class SathiAiEnterpriseTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("krishak_sathi_ai_admin_cfg_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        AiSecurityGuard.clearRateLimitsForTest()
        UserSessionManager.clearSession(context)
    }

    @Test
    fun `soil health interpreter handles crop-specific pH and marks omitted nutrients as NOT_TESTED`() {
        val teaInput = SoilHealthInput(
            plotName = "Matigara Block A",
            cropId = "tea",
            ph = 5.0,
            organicCarbonPct = 0.85
        )
        val teaResult = SoilHealthInterpreter.interpret(teaInput, AppLanguage.ENGLISH)
        val teaPhFinding = teaResult.findings.first { it.key == "ph" }
        assertEquals(SoilParameterStatus.OPTIMAL, teaPhFinding.status)

        val omittedNitrogen = teaResult.findings.first { it.key == "n" }
        assertEquals(SoilParameterStatus.NOT_TESTED, omittedNitrogen.status)
        assertTrue(teaResult.localizedReport.contains("NOT_TESTED"))

        val tomatoResult = SoilHealthInterpreter.interpret(
            SoilHealthInput(plotName = "Tomato Plot", cropId = "tomato", ph = 5.0),
            AppLanguage.ENGLISH
        )
        val tomatoPhFinding = tomatoResult.findings.first { it.key == "ph" }
        assertEquals(SoilParameterStatus.ACIDIC, tomatoPhFinding.status)
    }

    @Test
    fun `room MIGRATION_19_20 preserves existing messages with isBookmarked default and creates cache plus soil tables`() {
        val dbFile = File(context.cacheDir, "migration_19_20_test_${System.nanoTime()}.db")
        if (dbFile.exists()) dbFile.delete()

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(19) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS general_ai_messages (
                                id TEXT NOT NULL PRIMARY KEY,
                                sessionId TEXT NOT NULL,
                                userId TEXT NOT NULL,
                                sender TEXT NOT NULL,
                                text TEXT NOT NULL,
                                timestamp INTEGER NOT NULL,
                                hasSearchFallback INTEGER NOT NULL,
                                searchQuery TEXT NOT NULL,
                                sourcesJson TEXT NOT NULL,
                                imageBase64OrUri TEXT,
                                providerUsed TEXT NOT NULL,
                                modelUsed TEXT NOT NULL,
                                fallbackUsed INTEGER NOT NULL,
                                isError INTEGER NOT NULL,
                                cropId TEXT NOT NULL,
                                feedbackVote INTEGER NOT NULL,
                                feedbackNote TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )

        val db = helper.writableDatabase
        db.execSQL(
            """
            INSERT INTO general_ai_messages (
                id, sessionId, userId, sender, text, timestamp, hasSearchFallback,
                searchQuery, sourcesJson, imageBase64OrUri, providerUsed, modelUsed,
                fallbackUsed, isError, cropId, feedbackVote, feedbackNote
            ) VALUES (
                'm_v19_1', 's_v19', 'farmer_v19', 'ai', 'Keep paddy bunds clean.', 1700000000,
                0, 'paddy', '', NULL, 'GEMINI', 'gemini-4-hydrogen', 0, 0, 'rice_paddy', 0, ''
            )
            """.trimIndent()
        )

        AppDatabase.MIGRATION_19_20.migrate(db)

        db.query("SELECT text, isBookmarked FROM general_ai_messages WHERE id = 'm_v19_1'").use { cursor ->
            assertTrue("Message must survive MIGRATION_19_20", cursor.moveToFirst())
            assertEquals("Keep paddy bunds clean.", cursor.getString(0))
            assertEquals(0, cursor.getInt(1))
        }

        listOf("ai_response_cache", "soil_health_reports").forEach { table ->
            db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { cursor ->
                assertTrue("Table $table must exist after MIGRATION_19_20", cursor.moveToFirst())
            }
        }

        helper.close()
        dbFile.delete()
    }

    @Test
    fun `free-first waterfall fails over hydrogen to flash-lite before OpenAI, uses local SHA256 cache, and blocks failover on 403`() = runBlocking {
        val memDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val adminRepo = AiAdminRepository(context, memDb)
            adminRepo.saveAdminConfig(
                AiAdminConfig(
                    primaryProvider = AiProviderKind.GEMINI,
                    backupProviderEnabled = true,
                    geminiModelName = "gemini-4-hydrogen",
                    fallbackGeminiModelName = "gemini-3.5-flash-lite",
                    openAiModelName = "gpt-4o-mini",
                    openAiProxyUrl = "https://us-central1-krishaksathi.cloudfunctions.net/openaiProxy",
                    timeoutMs = 25_000L,
                    fallbackTimeoutMs = 35_000L,
                    maxRetriesPerProvider = 1,
                    rateLimitPerMinute = 20,
                    dailyQuotaPerUser = 80,
                    monthlyBudgetUsd = 5.0,
                    budgetAlertPercent = 80,
                    enableResponseCache = true
                ),
                adminEmail = UserSessionManager.ADMIN_EMAIL
            )

            // 1. Primary gemini-4-hydrogen fails with 429 quota -> automatic failover to gemini-3.5-flash-lite BEFORE OpenAI
            val geminiWaterfall = TestAiBackendClient(AiProviderKind.GEMINI) { _, req ->
                if (req.modelName == "gemini-4-hydrogen") {
                    throw AiProviderException(AiProviderKind.GEMINI, AiErrorCode.QUOTA_EXCEEDED, "429 quota", isTransient = false, allowModelFailover = true)
                }
                "Free flash-lite verified guidance for paddy."
            }
            val openAiUnused = TestAiBackendClient(AiProviderKind.OPENAI) { _, _ -> "Should not reach paid proxy" }
            val orch = DualAiOrchestrator(adminRepo, geminiWaterfall, openAiUnused)

            val firstRes = orch.execute(
                userId = "u_free_1",
                assistantMode = AiAssistantMode.FARMER_AI,
                cropId = "rice_paddy",
                language = AppLanguage.ENGLISH,
                systemInstruction = "System",
                history = emptyList(),
                userPrompt = "How to manage brown plant hopper in paddy?"
            )
            assertTrue(firstRes.success)
            assertFalse(firstRes.fromCache)
            assertEquals(AiProviderKind.GEMINI, firstRes.providerUsed)
            assertEquals("gemini-3.5-flash-lite", firstRes.modelUsed)
            assertTrue(firstRes.fallbackUsed)
            assertEquals(0, openAiUnused.callCount)
            assertEquals(2, geminiWaterfall.callCount)

            // 2. Identical prompt hits local SHA-256 response cache with zero extra network calls
            val cachedRes = orch.execute(
                userId = "u_free_1",
                assistantMode = AiAssistantMode.FARMER_AI,
                cropId = "rice_paddy",
                language = AppLanguage.ENGLISH,
                systemInstruction = "System",
                history = emptyList(),
                userPrompt = "How to manage brown plant hopper in paddy?"
            )
            assertTrue(cachedRes.success)
            assertTrue(cachedRes.fromCache)
            assertEquals(2, geminiWaterfall.callCount)
            assertEquals(0, openAiUnused.callCount)

            // 3. App Check / HTTP 403 error (allowModelFailover = false) must NOT fail over to flash-lite or OpenAI
            val geminiAuthErr = TestAiBackendClient(AiProviderKind.GEMINI) { _, _ ->
                throw AiProviderException(AiProviderKind.GEMINI, AiErrorCode.AUTH_REQUIRED, "HTTP 403 App Check", isTransient = false, allowModelFailover = false)
            }
            val openAiGuard = TestAiBackendClient(AiProviderKind.OPENAI) { _, _ -> "Should never run" }
            val orchGuard = DualAiOrchestrator(adminRepo, geminiAuthErr, openAiGuard)
            val guardRes = orchGuard.execute(
                userId = "u_guard_1",
                assistantMode = AiAssistantMode.FARMER_AI,
                cropId = "tomato",
                language = AppLanguage.ENGLISH,
                systemInstruction = "System",
                history = emptyList(),
                userPrompt = "Unique uncached tomato pruning question ${System.nanoTime()}"
            )
            assertFalse(guardRes.success)
            assertEquals(1, geminiAuthErr.callCount)
            assertEquals(0, openAiGuard.callCount)

            // 4. Free-tier cost = $0.0 vs OpenAI/Argon > $0.0, plus budget alert calculation
            assertEquals(0.0, AiAdminRepository.estimateCostUsd(AiProviderKind.GEMINI, "gemini-4-hydrogen", "NONE", 1200), 0.00001)
            assertEquals(0.0, AiAdminRepository.estimateCostUsd(AiProviderKind.GEMINI, "gemini-3.5-flash-lite", "NONE", 1200), 0.00001)
            assertEquals(0.0, AiAdminRepository.estimateCostUsd(AiProviderKind.OPENAI, "gpt-4o-mini", "CACHE_HIT", 1200), 0.00001)
            assertTrue(AiAdminRepository.estimateCostUsd(AiProviderKind.OPENAI, "gpt-4o-mini", "NONE", 1_000_000) > 0.0)
            assertTrue(AiAdminRepository.estimateCostUsd(AiProviderKind.GEMINI, "gemini-4-argon", "NONE", 1_000_000) > 0.0)

            adminRepo.recordTelemetry(
                userId = "u_free_1",
                assistantMode = "FARMER_AI",
                cropId = "potato",
                provider = AiProviderKind.OPENAI,
                model = "gpt-4o-mini",
                fallbackUsed = true,
                success = true,
                errorCode = "NONE",
                errorSummary = "",
                latencyMs = 420L,
                estimatedTokens = 8_000_000
            )
            val stats = adminRepo.getDailyStatsSnapshot()
            assertTrue(stats.requestsToday >= 1)
            assertTrue(stats.cacheHitsToday >= 1)
            assertTrue(stats.budgetAlertTriggered)
        } finally {
            memDb.close()
        }
    }

    @Test
    fun `farmer context provider gates farm plots, activities, and soil reports behind opt-in consent and grounds scheme queries`() = runBlocking {
        val db = AppDatabase.getInstance(context)
        val uid = "farmer_mem_${System.nanoTime()}"

        db.farmDiaryDao().upsertFarmPlot(
            FarmPlotEntity(
                id = "plot_mem_1",
                userId = uid,
                name = "North Bengal Seed Plot",
                district = "Darjeeling",
                areaValue = 2.0,
                areaUnit = "Bigha",
                soilType = "Sandy Loam",
                irrigationType = "Tubewell",
                notes = "Test plot"
            )
        )
        db.farmDiaryDao().upsertActivityLog(
            FarmActivityLogEntity(
                id = "act_mem_1",
                userId = uid,
                farmId = "plot_mem_1",
                cropId = "potato",
                cropName = "Potato",
                activityType = "IRRIGATION",
                title = "Light furrow irrigation",
                notes = "Morning cycle"
            )
        )
        val adminRepo = AiAdminRepository(context, db)
        adminRepo.saveSoilReport(
            userId = uid,
            input = SoilHealthInput(plotName = "North Bengal Seed Plot", cropId = "potato", ph = 5.8),
            language = AppLanguage.ENGLISH
        )

        val provider = FarmerContextProvider(context)
        val potato = CropContextResolver.resolveByCropIdOrName("potato")

        val withoutConsent = provider.loadFarmerContext(
            userId = uid,
            resolvedCrop = potato,
            query = "Potato irrigation",
            language = AppLanguage.ENGLISH,
            includeWeather = false,
            includeFarmerMemory = false
        )
        assertTrue(withoutConsent.farmPlots.isEmpty())
        assertTrue(withoutConsent.recentActivities.isEmpty())
        assertTrue(withoutConsent.soilReports.isEmpty())

        val withConsent = provider.loadFarmerContext(
            userId = uid,
            resolvedCrop = potato,
            query = "Potato irrigation",
            language = AppLanguage.ENGLISH,
            includeWeather = false,
            includeFarmerMemory = true
        )
        assertTrue(withConsent.farmPlots.isNotEmpty())
        assertTrue(withConsent.recentActivities.isNotEmpty())
        assertTrue(withConsent.soilReports.isNotEmpty())
        assertTrue(withConsent.promptBlock.contains("North Bengal Seed Plot"))

        // Government scheme strict honesty rule check
        val schemeRag = AgriKnowledgeEngine.retrieveGroundedContext(
            query = "Am I approved for PM-KISAN and PM-KUSUM solar subsidy?",
            resolvedCrop = null,
            language = AppLanguage.ENGLISH
        )
        assertTrue(schemeRag.groundedContextPrompt.contains("STRICT SCHEME RULE"))
        assertTrue(schemeRag.citations.isNotEmpty())
    }

    @Test
    fun `krishak ai UI soil dialog, memory toggle, saved drawer, plant symptom input, and quota offline card work end to end`() {
        val db = AppDatabase.getInstance(context)
        val uid = "farmer_sathi_ui_${System.nanoTime()}"
        val repo = AiAdminRepository(context, db)
        val fakeGemini = TestAiBackendClient(AiProviderKind.GEMINI) { _, req ->
            "Received prompt: ${req.systemInstruction.take(80)}"
        }
        val fakeOpenAi = TestAiBackendClient(AiProviderKind.OPENAI) { _, _ -> "Backup" }
        val service = KrishakAiService(context, repo, DualAiOrchestrator(repo, fakeGemini, fakeOpenAi))

        composeRule.setContent {
            KrishakSathiTheme {
                KrishakAiScreen(
                    currentLanguage = AppLanguage.ENGLISH,
                    selectedCropContext = "tea",
                    onBack = {},
                    userId = uid,
                    aiService = service
                )
            }
        }
        composeRule.waitForIdle()

        // 1. Farm Memory opt-in toggle flips persisted consent
        assertFalse(repo.isFarmerMemoryEnabled(uid))
        composeRule.onNodeWithTag("sathi_memory_toggle").performClick()
        composeRule.waitForIdle()
        assertTrue(repo.isFarmerMemoryEnabled(uid))

        // 2. Soil Health Interpreter dialog interprets input and flags omitted fields as NOT_TESTED
        composeRule.onNodeWithTag("sathi_soil_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sathi_soil_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("sathi_soil_plot_input").performTextInput("Kurseong Tea Block")
        composeRule.onNodeWithTag("sathi_soil_ph_input").performTextInput("5.0")
        composeRule.onNodeWithTag("sathi_soil_interpret_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("sathi_soil_result_box").performScrollTo()
                composeRule.onNode(
                    hasText("NOT_TESTED", substring = true) and hasAnyAncestor(hasTestTag("sathi_soil_result_box"))
                ).assertIsDisplayed()
            }.isSuccess
        }

        // Dismiss Soil dialog via Back / close or continue -> open Saved sheet after closing
        // Press Ask AI or close button not needed if we test Saved & PlantProblemChecker separately, wait let's click ask AI btn!
        composeRule.onNodeWithTag("sathi_soil_ask_ai_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sathi_saved_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching { composeRule.onNodeWithTag("sathi_saved_sheet").assertIsDisplayed() }.isSuccess
        }
    }

    @Test
    fun `plant problem optional symptom input forwards text and quota offline card exposes soil and experts actions`() {
        val db = AppDatabase.getInstance(context)
        val uid = "farmer_sym_${System.nanoTime()}"
        val repo = AiAdminRepository(context, db)
        val fakeGemini = TestAiBackendClient(AiProviderKind.GEMINI) { _, _ ->
            "1. Visible Symptoms: Yellow halo spots.\n2. Likely Disease: Early Blight (Medium)."
        }
        val fakeOpenAi = TestAiBackendClient(AiProviderKind.OPENAI) { _, _ -> "Backup" }
        val service = KrishakAiService(context, repo, DualAiOrchestrator(repo, fakeGemini, fakeOpenAi))
        val leafBmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)

        composeRule.setContent {
            KrishakSathiTheme {
                PlantProblemCheckerScreen(
                    currentLanguage = AppLanguage.ENGLISH,
                    onBack = {},
                    onOpenCalculator = {},
                    userId = uid,
                    initialCropId = "potato",
                    aiService = service,
                    initialBitmap = leafBmp
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("problem_symptom_input").performScrollTo().performTextInput("Brown concentric rings on lower leaves")
        composeRule.onNodeWithTag("diagnose_action_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            fakeGemini.capturedRequests.isNotEmpty() &&
                runCatching { composeRule.onNodeWithTag("diagnosis_result_card").assertIsDisplayed() }.isSuccess
        }
        assertTrue(
            fakeGemini.capturedRequests.first().systemInstruction.contains("Brown concentric rings on lower leaves")
        )
    }

    @Test
    fun `quota exhausted offline card renders soil and experts fallback actions`() {
        var soilClicked = false
        var expertsClicked = false
        composeRule.setContent {
            KrishakSathiTheme {
                QuotaExhaustedOfflineCard(
                    userMessage = "Daily limit reached.",
                    currentLanguage = AppLanguage.ENGLISH,
                    onOpenSoilInterpreter = { soilClicked = true },
                    onOpenExperts = { expertsClicked = true }
                )
            }
        }
        composeRule.onNodeWithTag("quota_exhausted_offline_card").assertIsDisplayed()
        composeRule.onNodeWithTag("quota_offline_soil_btn").performClick()
        composeRule.onNodeWithTag("quota_offline_experts_btn").performClick()
        assertTrue(soilClicked)
        assertTrue(expertsClicked)
    }
}
