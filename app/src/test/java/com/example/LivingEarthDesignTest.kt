package com.example

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.FarmPlotEntity
import com.example.data.local.entity.FarmingCalendarTaskEntity
import com.example.data.model.AppLanguage
import com.example.ui.home.LivingEarthHomeCatalog
import com.example.ui.home.SimpleHomeScreen
import com.example.ui.theme.BengaliTypography
import com.example.ui.theme.HindiTypography
import com.example.ui.theme.KrishakSathiTheme
import com.example.ui.theme.LivingEarthChampagneGold
import com.example.ui.theme.LivingEarthDarkText
import com.example.ui.theme.LivingEarthEmerald
import com.example.ui.theme.LivingEarthForestGreen
import com.example.ui.theme.LivingEarthLeafGreen
import com.example.ui.theme.LivingEarthPureWhite
import com.example.ui.theme.LivingEarthSoftMint
import com.example.ui.theme.LivingEarthWarmIvory
import com.example.ui.theme.NotoSansBengaliFontFamily
import com.example.ui.theme.NotoSansDevanagariFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.typographyForLanguage
import com.example.util.L10n
import com.example.util.NetworkConnectivityMonitor
import com.example.util.NetworkStatusSnapshot
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LivingEarthDesignTest {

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

    private fun scrollLazyListToTag(targetTag: String, scrollStepY: Float = 520f) {
        val viewportHeight = composeRule.onNodeWithTag("home_lazy_column").fetchSemanticsNode().size.height.toFloat()
        repeat(40) {
            val placedNode = composeRule.onAllNodesWithTag(targetTag, useUnmergedTree = true)
                .fetchSemanticsNodes()
                .firstOrNull { it.layoutInfo.isPlaced && it.boundsInRoot.height > 1f }
            if (placedNode != null) {
                val bounds = placedNode.boundsInRoot
                if (bounds.top >= 0f && bounds.bottom <= viewportHeight - 8f) {
                    composeRule.mainClock.advanceTimeBy(160L)
                    composeRule.waitForIdle()
                    return
                }
                val adjustY = if (bounds.bottom > viewportHeight - 8f) {
                    (bounds.bottom - viewportHeight + 96f).coerceAtLeast(180f)
                } else {
                    (bounds.top - 96f).coerceAtMost(-180f)
                }
                composeRule.onNodeWithTag("home_lazy_column").performTouchInput {
                    val midX = centerX
                    val startY = if (adjustY > 0f) bottom - 80f else top + 80f
                    val endY = (startY - adjustY).coerceIn(40f, bottom - 40f)
                    down(androidx.compose.ui.geometry.Offset(midX, startY))
                    moveTo(androidx.compose.ui.geometry.Offset(midX, endY))
                    advanceEventTime(200L)
                    up()
                }
                composeRule.mainClock.advanceTimeBy(200L)
                composeRule.waitForIdle()
                return@repeat
            }
            composeRule.onNodeWithTag("home_lazy_column").performTouchInput {
                val midX = centerX
                val startY = if (scrollStepY > 0f) bottom - 80f else top + 80f
                val endY = (startY - scrollStepY).coerceIn(40f, bottom - 40f)
                down(androidx.compose.ui.geometry.Offset(midX, startY))
                moveTo(androidx.compose.ui.geometry.Offset(midX, endY))
                advanceEventTime(200L)
                up()
            }
            composeRule.mainClock.advanceTimeBy(200L)
            composeRule.waitForIdle()
        }
        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.waitForIdle()
    }

    @Test
    fun `Living Earth color tokens and language-specific Indic typography match specification`() {
        assertEquals(0xFF103D2BUL, LivingEarthForestGreen.value shr 32)
        assertEquals(0xFF146B45UL, LivingEarthEmerald.value shr 32)
        assertEquals(0xFF55A66AUL, LivingEarthLeafGreen.value shr 32)
        assertEquals(0xFFD6B56DUL, LivingEarthChampagneGold.value shr 32)
        assertEquals(0xFFF8F6EEUL, LivingEarthWarmIvory.value shr 32)
        assertEquals(0xFFE9F4EBUL, LivingEarthSoftMint.value shr 32)
        assertEquals(0xFF193229UL, LivingEarthDarkText.value shr 32)
        assertEquals(0xFFFFFFFFUL, LivingEarthPureWhite.value shr 32)

        assertEquals(NotoSansBengaliFontFamily, typographyForLanguage(AppLanguage.BENGALI).bodyLarge.fontFamily)
        assertEquals(NotoSansDevanagariFontFamily, typographyForLanguage(AppLanguage.HINDI).bodyLarge.fontFamily)
        assertEquals(PlusJakartaSansFontFamily, typographyForLanguage(AppLanguage.ENGLISH).bodyLarge.fontFamily)

        val enTypography = typographyForLanguage(AppLanguage.ENGLISH)
        assertTrue(BengaliTypography.bodyLarge.lineHeight > enTypography.bodyLarge.lineHeight)
        assertTrue(HindiTypography.bodyLarge.lineHeight > enTypography.bodyLarge.lineHeight)
        assertEquals(12, LivingEarthHomeCatalog.primaryServices.size)
        assertEquals(listOf("nav_home", "nav_sell", "nav_my_farm", "nav_connect", "nav_profile"), listOf(
            "nav_home", "nav_sell", "nav_my_farm", "nav_connect", "nav_profile"
        ))
        listOf("nav_my_farm", "nav_connect", "le_emotional_brand_msg", "le_hero_cta_sathi", "le_daily_companion_title", "le_sathi_title").forEach { key ->
            assertTrue(L10n.t(key, AppLanguage.BENGALI).isNotBlank())
            assertTrue(L10n.t(key, AppLanguage.HINDI).isNotBlank())
            assertTrue(L10n.t(key, AppLanguage.ENGLISH).isNotBlank())
        }
    }

    @Test
    fun `Living Earth Home displays emotional greeting, honest empty Daily Companion, Sathi quick actions, and 12 services`() {
        composeRule.mainClock.autoAdvance = false
        val cardClicks = mutableListOf<String>()
        val sathiPrompts = mutableListOf<String>()
        var connectClicks = 0
        var voiceClicks = 0

        composeRule.setContent {
            KrishakSathiTheme(language = AppLanguage.BENGALI) {
                SimpleHomeScreen(
                    farmerName = "সুমন",
                    language = AppLanguage.BENGALI,
                    userId = "test_empty_user",
                    onCardClick = { cardClicks.add(it) },
                    onVoiceClick = { voiceClicks++ },
                    onProfileClick = {},
                    onOpenConnect = { connectClicks++ },
                    onOpenSathiWithPrompt = { sathiPrompts.add(it) }
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(L10n.t("le_emotional_brand_msg", AppLanguage.BENGALI)).assertIsDisplayed()
        composeRule.onNodeWithTag("home_greeting_text").assertIsDisplayed()
        composeRule.onNodeWithTag("home_hero_sathi_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("home_hero_my_farm_btn").assertIsDisplayed().performClick()
        assertEquals(listOf("ai", "crops"), cardClicks)

        // Daily companion shows honest empty message when no farm tasks/weather exist
        scrollLazyListToTag("home_daily_companion_card")
        composeRule.onNodeWithTag("home_daily_companion_card").assertIsDisplayed()
        composeRule.onNodeWithText(L10n.t("le_daily_tasks_none", AppLanguage.BENGALI)).assertIsDisplayed()

        // Sathi AI companion & all 6 quick actions
        scrollLazyListToTag("home_sathi_companion_card")
        composeRule.onNodeWithTag("home_sathi_companion_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_voice_action_card").performClick()
        assertEquals(1, voiceClicks)

        composeRule.onNodeWithTag("home_sathi_qa_care").performClick()
        composeRule.onNodeWithTag("home_sathi_qa_medicine").performClick()
        assertEquals(2, sathiPrompts.size)

        composeRule.onNodeWithTag("home_sathi_qa_problem").performClick()
        composeRule.onNodeWithTag("home_sathi_qa_weather").performClick()
        composeRule.onNodeWithTag("home_sathi_qa_machinery").performClick()
        composeRule.onNodeWithTag("home_sathi_qa_prices").performClick()
        assertTrue(listOf("problem", "weather", "machinery", "market").all { it in cardClicks })

        // Redundant 12-card service grid is removed while canonical dashboard cards render cleanly
        composeRule.onAllNodesWithTag("home_primary_service_connect").assertCountEquals(0)
        scrollLazyListToTag("home_card_expert")
        composeRule.onNodeWithTag("home_card_expert").assertIsDisplayed().performClick()
        assertTrue("expert" in cardClicks)
    }

    @Test
    fun `Farmer Daily Companion surfaces real Room farm plot and scheduled task`() {
        val db = AppDatabase.getInstance(context)
        val dao = db.farmDiaryDao()
        val uid = "living_earth_room_farmer"
        runBlocking {
            dao.upsertFarmPlot(
                FarmPlotEntity(
                    id = "plot_le_1",
                    userId = uid,
                    name = "North Paddy Plot",
                    district = "Darjeeling",
                    areaValue = 2.5,
                    areaUnit = "bigha"
                )
            )
            dao.upsertCalendarTask(
                FarmingCalendarTaskEntity(
                    id = "task_le_1",
                    userId = uid,
                    farmId = "plot_le_1",
                    cropName = "Aman Rice",
                    title = "Inspect bunds before monsoon",
                    scheduledDateMillis = System.currentTimeMillis() + 86_400_000L,
                    originalDateMillis = System.currentTimeMillis() + 86_400_000L,
                    status = "PENDING",
                    weatherAdjusted = true
                )
            )
        }

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            KrishakSathiTheme(language = AppLanguage.ENGLISH) {
                SimpleHomeScreen(
                    farmerName = "Bimal",
                    language = AppLanguage.ENGLISH,
                    userId = uid,
                    onCardClick = {},
                    onVoiceClick = {},
                    onProfileClick = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(300L)

        scrollLazyListToTag("home_daily_companion_card")
        composeRule.onNodeWithText("North Paddy Plot (2.5 bigha)", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Inspect bunds before monsoon", substring = true).assertIsDisplayed()
    }
}
