package com.example

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.AppLanguage
import com.example.data.remote.AiAdminRepository
import com.example.data.remote.AiBackendClient
import com.example.data.remote.AiBackendRequest
import com.example.data.remote.DualAiOrchestrator
import com.example.data.remote.GeneralAiService
import com.example.data.model.AiProviderKind
import com.example.ui.ai.GeneralAiScreen
import com.example.ui.home.DashboardCatalog
import com.example.ui.home.LivingEarthHomeCatalog
import com.example.ui.home.SimpleHomeScreen
import com.example.ui.marketplace.MarketplaceScreen
import com.example.ui.theme.KrishakSathiTheme
import com.example.util.NetworkConnectivityMonitor
import com.example.util.NetworkStatusSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class DuplicateCleanupVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        NetworkConnectivityMonitor.setSnapshotForTesting(
            NetworkStatusSnapshot(isOnline = true, transportType = "WIFI", isValidatedInternet = true)
        )
    }

    @Test
    fun `GeneralAiScreen has single voice input icon button without duplicate tag`() {
        val db = AppDatabase.getInstance(context)
        val repo = AiAdminRepository(context, db)
        val stubClient = object : AiBackendClient {
            override val providerKind = AiProviderKind.GEMINI
            override suspend fun generate(request: AiBackendRequest) = "ok"
            override fun generateStream(request: AiBackendRequest): Flow<String> = flowOf("ok")
        }
        val service = GeneralAiService(context, repo, DualAiOrchestrator(repo, stubClient, stubClient))

        composeRule.setContent {
            KrishakSathiTheme {
                GeneralAiScreen(
                    userId = "dedup_test_user",
                    currentLanguage = AppLanguage.ENGLISH,
                    onBack = {},
                    aiService = service
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("general_ai_voice_btn").assertCountEquals(1)
    }

    @Test
    fun `Extra 12-card Home grid is removed while canonical Dashboard cards and Agri Events footer link work without duplicates`() {
        val catalogIds = (DashboardCatalog.coreSections.flatMap { it.tiles } + DashboardCatalog.additionalToolCards).map { it.id }
        assertEquals(catalogIds.distinct().size, catalogIds.size)
        assertTrue("calendar" !in catalogIds)
        assertTrue("expert" in catalogIds)

        var eventsOpened = 0
        val clickedCards = mutableListOf<String>()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            KrishakSathiTheme {
                SimpleHomeScreen(
                    farmerName = "Ratan",
                    language = AppLanguage.ENGLISH,
                    onCardClick = { clickedCards.add(it) },
                    onVoiceClick = {},
                    onProfileClick = {},
                    onOpenAgriEvents = { eventsOpened++ }
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.waitForIdle()

        // Redundant 12-card grid and redundant standalone cards are removed
        composeRule.onAllNodesWithTag("home_events_entry_card").assertCountEquals(0)
        composeRule.onAllNodesWithTag("home_expert_showcase").assertCountEquals(0)
        LivingEarthHomeCatalog.primaryServiceIds.forEach { id ->
            composeRule.onAllNodesWithTag("home_primary_service_$id").assertCountEquals(0)
        }

        // Canonical DashboardCatalog core card ("crops") and ("expert") render cleanly
        val listNode = composeRule.onNodeWithTag("home_lazy_column")
        fun scrollToTag(tag: String) {
            repeat(28) {
                val found = composeRule.onAllNodesWithTag(tag, useUnmergedTree = true)
                    .fetchSemanticsNodes()
                    .any { it.layoutInfo.isPlaced && it.boundsInRoot.height > 1f }
                if (found) return
                listNode.performTouchInput {
                    down(androidx.compose.ui.geometry.Offset(centerX, bottom - 80f))
                    moveTo(androidx.compose.ui.geometry.Offset(centerX, top + 120f))
                    advanceEventTime(180L)
                    up()
                }
                composeRule.mainClock.advanceTimeBy(160L)
                composeRule.waitForIdle()
            }
        }

        scrollToTag("home_card_crops")
        composeRule.onNodeWithTag("home_card_crops").assertIsDisplayed().performClick()
        scrollToTag("home_card_expert")
        composeRule.onNodeWithTag("home_card_expert").assertIsDisplayed().performClick()
        assertEquals(listOf("crops", "expert"), clickedCards)

        // Footer Agri Events link renders cleanly and opens Agri Events screen
        scrollToTag("footer_link_agri_events")
        composeRule.onNodeWithTag("footer_link_agri_events").assertIsDisplayed().performClick()
        assertEquals(1, eventsOpened)
    }

    @Test
    fun `MarketplaceScreen respects initialTab for Produce and Orders routes`() {
        composeRule.setContent {
            KrishakSathiTheme {
                MarketplaceScreen(
                    currentLanguage = AppLanguage.ENGLISH,
                    userId = "market_tab_test_u",
                    farmerName = "Ratan",
                    onBack = {},
                    onSellClick = {},
                    initialTab = 3
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("My Orders (0)").assertIsSelected()
    }
}
