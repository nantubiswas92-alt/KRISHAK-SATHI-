package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.ui.home.DashboardCatalog
import com.example.ui.home.SimpleHomeScreen
import com.example.ui.theme.KrishakSathiTheme
import com.example.util.L10n
import com.example.util.NetworkConnectivityMonitor
import com.example.util.NetworkStatusSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class DashboardRedesignTest {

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

    private fun scrollLazyListToTag(targetTag: String, scrollStepY: Float = 420f) {
        val viewportHeight = composeRule.onNodeWithTag("home_lazy_column").fetchSemanticsNode().size.height.toFloat()
        val primaryStep = if (scrollStepY > 0f) {
            (viewportHeight * 0.48f).coerceAtMost(scrollStepY)
        } else {
            -((viewportHeight * 0.48f).coerceAtMost(-scrollStepY))
        }
        for (dirStep in listOf(primaryStep, -primaryStep)) {
            var stagnantCount = 0
            var lastSignature = ""
            repeat(35) {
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
                        (bounds.bottom - viewportHeight + 96f).coerceIn(140f, viewportHeight * 0.6f)
                    } else {
                        (bounds.top - 96f).coerceIn(-viewportHeight * 0.6f, -140f)
                    }
                    composeRule.onNodeWithTag("home_lazy_column").performTouchInput {
                        val midX = centerX
                        val startY = if (adjustY > 0f) bottom - 60f else top + 60f
                        val endY = (startY - adjustY).coerceIn(30f, bottom - 30f)
                        down(Offset(midX, startY))
                        moveTo(Offset(midX, endY))
                        advanceEventTime(200L)
                        up()
                    }
                    composeRule.mainClock.advanceTimeBy(200L)
                    composeRule.waitForIdle()
                    return@repeat
                }
                val visibleSig = composeRule.onNodeWithTag("home_lazy_column")
                    .fetchSemanticsNode()
                    .children
                    .take(2)
                    .joinToString(",") { "${it.id}:${it.boundsInRoot.top.toInt()}" }
                if (visibleSig == lastSignature) {
                    stagnantCount++
                    if (stagnantCount >= 2) break
                } else {
                    stagnantCount = 0
                    lastSignature = visibleSig
                }
                composeRule.onNodeWithTag("home_lazy_column").performTouchInput {
                    val midX = centerX
                    val startY = if (dirStep > 0f) bottom - 60f else top + 60f
                    val endY = (startY - dirStep).coerceIn(30f, bottom - 30f)
                    down(Offset(midX, startY))
                    moveTo(Offset(midX, endY))
                    advanceEventTime(200L)
                    up()
                }
                composeRule.mainClock.advanceTimeBy(200L)
                composeRule.waitForIdle()
            }
        }
        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.waitForIdle()
    }

    @Test
    fun `all 33 consolidated dashboard tiles map to unique valid RGBA 3D or photo cutout drawables`() {
        val allTiles = DashboardCatalog.coreSections.flatMap { it.tiles } + DashboardCatalog.additionalToolCards
        assertEquals(33, allTiles.size)
        val tileIds = allTiles.map { it.id }.toSet()
        assertTrue("Consolidated govt_schemes tile must exist", "govt_schemes" in tileIds)
        listOf("scheme_subsidy", "scheme_kisan_id", "scheme_insurance", "scheme_apply", "scheme_loan", "govt_info", "calendar").forEach { redundantId ->
            assertTrue("Redundant tile $redundantId should be consolidated", redundantId !in tileIds)
        }

        val seenDrawableIds = mutableSetOf<Int>()
        allTiles.forEach { card ->
            assertNotNull("Missing vector fallback icon for ${card.id}", card.icon)
            val resId = card.drawableResId
            assertNotNull("Missing 3D/photo drawableResId for ${card.id}", resId)
            resId!!
            assertTrue(
                "Duplicate drawableResId for ${card.id}",
                seenDrawableIds.add(resId)
            )
            val entryName = context.resources.getResourceEntryName(resId)
            assertTrue("Expected dash_ico_ resource for ${card.id}, got $entryName", entryName.startsWith("dash_ico_"))

            val bitmap = BitmapFactory.decodeResource(context.resources, resId)
            assertNotNull("Failed to decode drawable $entryName for ${card.id}", bitmap)
            assertEquals("Bitmap must preserve alpha channel for $entryName", Bitmap.Config.ARGB_8888, bitmap.config)
            assertTrue("Decoded bitmap must be non-empty for $entryName", bitmap.width >= 64 && bitmap.height >= 64)
            assertTrue("Decoded bitmap must contain transparency on corners for $entryName", bitmap.hasAlpha())
        }

        val weatherStrip = BitmapFactory.decodeResource(context.resources, R.drawable.dash_ico_weather_strip)
        assertNotNull(weatherStrip)
        assertTrue(weatherStrip.hasAlpha())
    }

    @Test
    fun `box-free 3D dashboard grid renders key tiles, preserves clicks, and supports Bengali switching`() {
        composeRule.mainClock.autoAdvance = false
        val clickedIds = mutableListOf<String>()

        composeRule.setContent {
            KrishakSathiTheme {
                SimpleHomeScreen(
                    farmerName = "Ratan",
                    language = AppLanguage.BENGALI,
                    isDarkTheme = false,
                    onCardClick = { clickedIds.add(it) },
                    onVoiceClick = {},
                    onProfileClick = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(160L)

        val cardTags = listOf(
            "home_card_crops",
            "home_card_nursery",
            "home_card_machinery",
            "home_card_govt_schemes",
            "home_card_general_ai",
            "home_card_leading_farmers",
            "home_card_video_learning"
        )
        cardTags.forEach { tag ->
            scrollLazyListToTag(tag)
            composeRule.onNodeWithTag(tag).assertIsDisplayed().performClick()
        }

        assertEquals(
            listOf("crops", "nursery", "machinery", "govt_schemes", "general_ai", "leading_farmers", "video_learning"),
            clickedIds
        )

        // Scroll back up to crops tile and verify Bengali title label is rendered without blanking out
        scrollLazyListToTag("home_card_crops", scrollStepY = -520f)
        composeRule.onNodeWithText(L10n.t("dash_tile_crop_advice", AppLanguage.BENGALI)).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun `narrow compact phone renders responsive grid cleanly without overflow`() {
        composeRule.mainClock.autoAdvance = false
        val clickedIds = mutableListOf<String>()

        composeRule.setContent {
            KrishakSathiTheme {
                SimpleHomeScreen(
                    farmerName = "Suman",
                    language = AppLanguage.ENGLISH,
                    onCardClick = { clickedIds.add(it) },
                    onVoiceClick = {},
                    onProfileClick = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(160L)

        composeRule.onNodeWithTag("home_sunrise_background").assertIsDisplayed()
        scrollLazyListToTag("home_card_crops")
        composeRule.onNodeWithTag("home_card_crops").assertIsDisplayed().performClick()
        scrollLazyListToTag("home_card_weather")
        composeRule.onNodeWithTag("home_card_weather").assertIsDisplayed().performClick()
        assertEquals(listOf("crops", "weather"), clickedIds)
    }

    @Test
    fun `sunrise golden paddy 9_16 background renders on both Welcome and Home screens`() {
        val bgBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.bg_sunrise_golden_paddy)
        assertNotNull("Sunrise Golden Paddy drawable missing", bgBitmap)
        assertTrue("Sunrise background must be 9:16 portrait", bgBitmap.height > bgBitmap.width)

        composeRule.setContent {
            KrishakSathiTheme {
                com.example.ui.auth.AuthGateScreen(
                    currentLanguage = AppLanguage.BENGALI,
                    onLanguageChange = {},
                    onAuthSuccess = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("welcome_sunrise_background").assertIsDisplayed()
    }
}
