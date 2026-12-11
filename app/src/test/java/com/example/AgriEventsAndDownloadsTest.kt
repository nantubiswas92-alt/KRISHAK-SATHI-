package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.datasource.VerifiedAgriEventsCatalog
import com.example.data.local.session.UserSession
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AgriEventCategory
import com.example.data.model.AppLanguage
import com.example.data.model.DownloadFileFormat
import com.example.data.model.EventDateStatus
import com.example.data.model.EventGalleryCategory
import com.example.data.model.EventMediaStatus
import com.example.data.model.EventNotificationTopic
import com.example.data.model.EventRegionFocus
import com.example.data.model.EventVideoAsset
import com.example.data.model.PosterFormat
import com.example.data.model.PosterTheme
import com.example.data.remote.AgriEventsRepository
import com.example.ui.events.AgriEventsScreen
import com.example.ui.theme.KrishakSathiTheme
import com.example.util.AgriEventDownloadManager
import com.example.util.AgriEventPosterRenderer
import com.example.util.L10n
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AgriEventsAndDownloadsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        UserSessionManager.clearSession(context)
        context.getSharedPreferences("krishak_agri_events_cache_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @After
    fun tearDown() {
        UserSessionManager.clearSession(context)
    }

    @Test
    fun `directory prioritizes North Bengal first and covers required awareness days and festivals`() {
        val repo = AgriEventsRepository(context)
        val sorted = repo.getCurrentEvents()
        assertTrue("Expected at least 15 events", sorted.size >= 15)

        val firstFeatured = sorted.first()
        assertEquals(EventRegionFocus.NORTH_BENGAL, firstFeatured.regionFocus())

        // Verify unfeatured region ordering puts WB/Sikkim ahead of national awareness days
        val firstNonFeaturedByRegion = sorted.filter { !it.isFeatured }
            .map { it.regionFocus().priorityRank }
        assertTrue(firstNonFeaturedByRegion == firstNonFeaturedByRegion.sorted())

        // Verify required categories exist
        AgriEventCategory.entries.forEach { cat ->
            assertTrue("Missing event in category $cat", sorted.any { it.category() == cat })
        }

        // Verify key UN/India observances
        val ids = sorted.map { it.id }.toSet()
        listOf(
            "evt_day_kisan_diwas",
            "evt_day_world_soil",
            "evt_day_world_food",
            "evt_day_environment",
            "evt_day_earth",
            "evt_day_world_water",
            "evt_day_plant_health",
            "evt_day_world_bee",
            "evt_day_biodiversity",
            "evt_day_pulses",
            "evt_day_fisheries",
            "evt_wb_nabanna"
        ).forEach { requiredId ->
            assertTrue("Missing catalog event $requiredId", requiredId in ids)
        }
    }

    @Test
    fun `date honesty enforces Date Not Confirmed on variable regional schedules`() {
        val kisanDiwas = VerifiedAgriEventsCatalog.events.first { it.id == "evt_day_kisan_diwas" }
        assertTrue(kisanDiwas.hasConfirmedDate())
        assertEquals(EventDateStatus.CONFIRMED, kisanDiwas.dateStatus())
        assertEquals(12, kisanDiwas.resolvedMonthOrZero())
        assertEquals(23, kisanDiwas.resolvedDayOrZero())

        val soilDay = VerifiedAgriEventsCatalog.events.first { it.id == "evt_day_world_soil" }
        assertTrue(soilDay.hasConfirmedDate())
        assertEquals(12, soilDay.resolvedMonthOrZero())
        assertEquals(5, soilDay.resolvedDayOrZero())

        val nabanna = VerifiedAgriEventsCatalog.events.first { it.id == "evt_wb_nabanna" }
        assertFalse(nabanna.hasConfirmedDate())
        assertEquals(EventDateStatus.DATE_NOT_CONFIRMED, nabanna.dateStatus())
        assertEquals("Date Not Confirmed", nabanna.getDateDisplay(AppLanguage.ENGLISH))
        assertEquals("তারিখ এখনও নির্ধারিত হয়নি", nabanna.getDateDisplay(AppLanguage.BENGALI))
        assertEquals("तिथि अभी निश्चित नहीं है", nabanna.getDateDisplay(AppLanguage.HINDI))

        val nbMela = VerifiedAgriEventsCatalog.events.first { it.id == "evt_nb_kisan_mela" }
        assertFalse(nbMela.hasConfirmedDate())
        assertEquals(EventDateStatus.DATE_NOT_CONFIRMED, nbMela.dateStatus())
    }

    @Test
    fun `gallery covers all 11 categories with approved attribution and download gates`() {
        val photos = VerifiedAgriEventsCatalog.galleryPhotos
        EventGalleryCategory.entries.forEach { cat ->
            val catPhotos = photos.filter { it.category() == cat && it.canDownload() }
            assertTrue("Expected approved downloadable photo for $cat", catPhotos.isNotEmpty())
            catPhotos.forEach { p ->
                assertTrue(p.photographerSource.isNotBlank())
                assertTrue(p.licenseNotice.isNotBlank())
            }
        }

        val restricted = photos.first().copy(
            mediaStatusWire = EventMediaStatus.RESTRICTED.wireValue,
            downloadAllowed = true
        )
        assertFalse(restricted.canDownload())
        val disabled = photos.first().copy(downloadAllowed = false)
        assertFalse(disabled.canDownload())
    }

    @Test
    fun `poster studio renders exact bitmap dimensions across themes formats and languages`() {
        val sampleEvent = VerifiedAgriEventsCatalog.events.first()

        val sq = AgriEventPosterRenderer.renderPosterBitmap(
            context, sampleEvent, AppLanguage.BENGALI,
            PosterTheme.ROYAL_GREEN_GOLD, PosterFormat.SQUARE_1080X1080
        )
        assertEquals(1080, sq.width)
        assertEquals(1080, sq.height)
        sq.recycle()

        val a4 = AgriEventPosterRenderer.renderPosterBitmap(
            context, sampleEvent, AppLanguage.HINDI,
            PosterTheme.TRADITIONAL_HARVEST, PosterFormat.PRINT_A4
        )
        assertEquals(1240, a4.width)
        assertEquals(1754, a4.height)
        a4.recycle()

        val wide = AgriEventPosterRenderer.renderPosterBitmap(
            context, sampleEvent, AppLanguage.ENGLISH,
            PosterTheme.MODERN_TECH, PosterFormat.BANNER_1920X1080
        )
        assertEquals(1920, wide.width)
        assertEquals(1080, wide.height)
        wide.recycle()
    }

    @Test
    fun `download manager exports real PNG JPG WEBP PDF CSV ICS and bulk ZIP files`() = runBlocking {
        val confirmedEvent = VerifiedAgriEventsCatalog.events.first { it.id == "evt_day_kisan_diwas" }
        val unconfirmedEvent = VerifiedAgriEventsCatalog.events.first { it.id == "evt_nb_kisan_mela" }
        val photo = VerifiedAgriEventsCatalog.galleryPhotos.first()

        // Poster formats
        listOf(
            DownloadFileFormat.PNG,
            DownloadFileFormat.JPG,
            DownloadFileFormat.WEBP,
            DownloadFileFormat.PDF
        ).forEach { fmt ->
            val res = AgriEventDownloadManager.exportPoster(
                context, confirmedEvent, AppLanguage.ENGLISH,
                PosterTheme.ROYAL_GREEN_GOLD, PosterFormat.SQUARE_1080X1080, fmt
            )
            assertTrue("Poster export failed for $fmt: ${res.exceptionOrNull()}", res.isSuccess)
            val file = res.getOrThrow().cacheFile
            assertTrue(file.exists() && file.length() > 500)
            if (fmt == DownloadFileFormat.PDF) {
                val header = file.readBytes().take(5).toByteArray().toString(Charsets.US_ASCII)
                assertEquals("%PDF-", header)
            }
        }

        // Gallery photo download + restricted failure gate
        val phJpg = AgriEventDownloadManager.exportGalleryPhoto(context, photo, DownloadFileFormat.JPG)
        assertTrue(phJpg.isSuccess)
        assertTrue(phJpg.getOrThrow().cacheFile.length() > 500)

        val phBlocked = AgriEventDownloadManager.exportGalleryPhoto(
            context,
            photo.copy(downloadAllowed = false),
            DownloadFileFormat.PNG
        )
        assertTrue(phBlocked.isFailure)

        // Event Details PDF
        val detailsPdf = AgriEventDownloadManager.exportEventDetailsPdf(context, confirmedEvent, AppLanguage.BENGALI)
        assertTrue(detailsPdf.isSuccess)
        val pdfBytes = detailsPdf.getOrThrow().cacheFile.readBytes()
        assertEquals("%PDF-", pdfBytes.take(5).toByteArray().toString(Charsets.US_ASCII))

        // CSV Directory
        val csvRes = AgriEventDownloadManager.exportEventsCsv(
            context,
            VerifiedAgriEventsCatalog.events,
            AppLanguage.ENGLISH
        )
        assertTrue(csvRes.isSuccess)
        val csvText = csvRes.getOrThrow().cacheFile.readText(Charsets.UTF_8)
        assertTrue(csvText.contains("id,title,category"))
        assertTrue(csvText.contains("evt_day_kisan_diwas"))

        // ICS Calendar (Confirmed passes, Unconfirmed fails safely)
        val icsOk = AgriEventDownloadManager.exportEventIcs(context, confirmedEvent, AppLanguage.ENGLISH)
        assertTrue(icsOk.isSuccess)
        val icsText = icsOk.getOrThrow().cacheFile.readText(Charsets.UTF_8)
        assertTrue(icsText.contains("BEGIN:VCALENDAR"))
        assertTrue(icsText.contains("BEGIN:VEVENT"))
        assertTrue(icsText.contains("20261223"))

        val icsUnconfirmed = AgriEventDownloadManager.exportEventIcs(context, unconfirmedEvent, AppLanguage.ENGLISH)
        assertTrue("Unconfirmed date must not fabricate ICS date", icsUnconfirmed.isFailure)

        // Bulk ZIP archive verification via ZipInputStream
        val zipRes = AgriEventDownloadManager.exportBulkZipCollection(
            context = context,
            events = VerifiedAgriEventsCatalog.events,
            photos = VerifiedAgriEventsCatalog.galleryPhotos,
            language = AppLanguage.ENGLISH,
            posterTheme = PosterTheme.ROYAL_GREEN_GOLD
        )
        assertTrue("ZIP export failed: ${zipRes.exceptionOrNull()}", zipRes.isSuccess)
        val zipBytes = zipRes.getOrThrow().cacheFile.readBytes()
        assertEquals('P'.code.toByte(), zipBytes[0])
        assertEquals('K'.code.toByte(), zipBytes[1])

        val entryNames = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entryNames.add(entry.name)
                entry = zis.nextEntry
            }
        }
        assertTrue("Expected photos/ in ZIP", entryNames.any { it.startsWith("photos/") && it.endsWith(".jpg") })
        assertTrue("Expected posters/ in ZIP", entryNames.any { it.startsWith("posters/") && it.endsWith(".png") })
        assertTrue("Expected CSV in ZIP", entryNames.any { it.endsWith(".csv") })
    }

    @Test
    fun `starter video slots stay unplayable until admin publishes authorized mp4`() = runBlocking {
        val repo = AgriEventsRepository(context)
        val starter = repo.getCurrentVideos()
        assertTrue(starter.isNotEmpty())
        assertTrue(starter.all { !it.isPlayableMp4() && !it.canDownloadMp4() })

        // Non-admin cannot publish event or video
        UserSessionManager.saveSession(
            context,
            UserSession(
                userId = "farmer_1",
                userName = "Ramesh",
                email = "farmer@example.com",
                authProvider = UserSession.PROVIDER_GOOGLE
            )
        )
        val deniedEventSave = repo.adminSaveEvent(
            VerifiedAgriEventsCatalog.events.first().copy(id = "evt_denied_test")
        )
        assertTrue(deniedEventSave.isFailure)
        assertTrue(deniedEventSave.exceptionOrNull() is SecurityException)

        // Admin session can publish verified event & authorized MP4 video
        UserSessionManager.saveSession(
            context,
            UserSession(
                userId = "admin_suman",
                userName = "Suman Admin",
                email = UserSessionManager.ADMIN_EMAIL,
                role = UserSession.ROLE_ADMIN,
                authProvider = UserSession.PROVIDER_GOOGLE
            )
        )
        assertTrue(UserSessionManager.isAdmin(context))

        val videoRes = repo.adminSaveVideoAsset(
            EventVideoAsset(
                id = "vid_admin_mp4_1",
                titleBn = "কৃষি মেলা ভিডিও",
                titleHi = "कृषि मेला वीडियो",
                titleEn = "Kisan Mela Highlight MP4",
                descriptionBn = "বিবরণ",
                descriptionHi = "विवरण",
                descriptionEn = "Highlights",
                categoryCode = AgriEventCategory.EXHIBITION_MELA.code,
                regionFocusCode = EventRegionFocus.NORTH_BENGAL.code,
                durationLabel = "01:15",
                sourceOrLicense = "Admin Authorized",
                thumbnailResName = "img_event_kisan_mela_1796296525523",
                mp4Url = "https://cdn.example.com/agri_mela.mp4",
                mediaStatusWire = EventMediaStatus.APPROVED.wireValue,
                downloadAllowed = true
            )
        )
        assertTrue(videoRes.isSuccess)
        val savedVideo = videoRes.getOrThrow()
        assertTrue(savedVideo.isPlayableMp4())
        assertTrue(savedVideo.canDownloadMp4())

        // Topic subscription toggle persists locally across repository instances
        val subRes = repo.setTopicSubscription(EventNotificationTopic.AWARENESS_DAYS, false)
        assertTrue(subRes.isSuccess)
        val freshRepo = AgriEventsRepository(context)
        assertEquals(false, freshRepo.getTopicSubscriptions()[EventNotificationTopic.AWARENESS_DAYS.code])
    }

    @Test
    fun `verified catalog Hindi and English fields contain zero Bengali script leakage`() {
        val bengaliRegex = Regex("[\u0980-\u09FF]")
        VerifiedAgriEventsCatalog.events.forEach { ev ->
            assertFalse("Bengali leaked into EN title of ${ev.id}", bengaliRegex.containsMatchIn(ev.titleEn))
            assertFalse("Bengali leaked into HI title of ${ev.id}", bengaliRegex.containsMatchIn(ev.titleHi))
            assertFalse("Bengali leaked into EN desc of ${ev.id}", bengaliRegex.containsMatchIn(ev.descriptionEn))
            assertFalse("Bengali leaked into HI desc of ${ev.id}", bengaliRegex.containsMatchIn(ev.descriptionHi))
        }
        VerifiedAgriEventsCatalog.galleryPhotos.forEach { ph ->
            assertFalse("Bengali leaked into EN photo title ${ph.id}", bengaliRegex.containsMatchIn(ph.titleEn))
            assertFalse("Bengali leaked into HI photo title ${ph.id}", bengaliRegex.containsMatchIn(ph.titleHi))
        }
        VerifiedAgriEventsCatalog.starterVideos.forEach { vid ->
            assertFalse("Bengali leaked into EN video title ${vid.id}", bengaliRegex.containsMatchIn(vid.titleEn))
            assertFalse("Bengali leaked into HI video title ${vid.id}", bengaliRegex.containsMatchIn(vid.titleHi))
        }
    }

    private fun scrollEventsListToTag(targetTag: String) {
        val listNode = composeRule.onNodeWithTag("agri_events_lazy_column")
        val viewportHeight = listNode.fetchSemanticsNode().size.height.toFloat()
        repeat(24) {
            val placed = composeRule.onAllNodesWithTag(targetTag, useUnmergedTree = true)
                .fetchSemanticsNodes()
                .firstOrNull { it.layoutInfo.isPlaced && it.boundsInRoot.height > 1f }
            if (placed != null && placed.boundsInRoot.top >= 0f && placed.boundsInRoot.bottom <= viewportHeight - 8f) {
                return
            }
            listNode.performTouchInput {
                val midX = centerX
                down(androidx.compose.ui.geometry.Offset(midX, bottom - 80f))
                moveTo(androidx.compose.ui.geometry.Offset(midX, top + 120f))
                advanceEventTime(180L)
                up()
            }
            composeRule.mainClock.advanceTimeBy(160L)
            composeRule.waitForIdle()
        }
    }

    @Test
    fun `events screen UI tabs render trilingual headings and gate admin tab properly`() {
        // Non-admin farmer session -> 7 tabs (no events_tab_7)
        UserSessionManager.saveSession(
            context,
            UserSession(
                userId = "farmer_ui_1",
                userName = "Bimal",
                email = "bimal@example.com",
                authProvider = UserSession.PROVIDER_GOOGLE
            )
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            KrishakSathiTheme(language = AppLanguage.BENGALI) {
                AgriEventsScreen(
                    language = AppLanguage.BENGALI,
                    initialTab = 0,
                    onBack = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("events_screen_title").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText(L10n.t("le_events_home_title", AppLanguage.BENGALI)).fetchSemanticsNodes().size >= 2)
        assertEquals(0, composeRule.onAllNodesWithTag("events_tab_7").fetchSemanticsNodes().size)

        // Calendar Tab
        composeRule.onNodeWithTag("events_tab_1").performClick()
        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.onNodeWithTag("events_cal_month_label").assertIsDisplayed()

        // Poster Studio Tab (scroll down inside LazyColumn to see download button below poster preview)
        composeRule.onNodeWithTag("events_tab_row").performScrollToNode(hasTestTag("events_tab_3"))
        composeRule.onNodeWithTag("events_tab_3").performClick()
        composeRule.mainClock.advanceTimeBy(250L)
        scrollEventsListToTag("poster_studio_download_btn")
        composeRule.onNodeWithTag("poster_studio_download_btn").assertIsDisplayed()

        // Download Center Tab
        composeRule.onNodeWithTag("events_tab_row").performScrollToNode(hasTestTag("events_tab_4"))
        composeRule.onNodeWithTag("events_tab_4").performClick()
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.waitForIdle()
        scrollEventsListToTag("events_download_zip_btn")
        composeRule.onNodeWithTag("events_download_zip_btn").assertIsDisplayed()

        // Alerts Tab
        composeRule.onNodeWithTag("events_tab_row").performScrollToNode(hasTestTag("events_tab_6"))
        composeRule.onNodeWithTag("events_tab_6").performClick()
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.waitForIdle()
        scrollEventsListToTag("event_topic_toggle_awareness_days")
        composeRule.onNodeWithTag("event_topic_toggle_awareness_days").assertIsDisplayed()
    }

    @Test
    fun `admin user sees Admin Event Management tab and publish controls`() {
        UserSessionManager.saveSession(
            context,
            UserSession(
                userId = "admin_ui_1",
                userName = "Suman",
                email = UserSessionManager.ADMIN_EMAIL,
                role = UserSession.ROLE_ADMIN,
                authProvider = UserSession.PROVIDER_GOOGLE
            )
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            KrishakSathiTheme(language = AppLanguage.ENGLISH) {
                AgriEventsScreen(
                    language = AppLanguage.ENGLISH,
                    initialTab = 7,
                    onBack = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("events_tab_7").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_event_title_en_input").assertIsDisplayed()
        scrollEventsListToTag("admin_publish_event_btn")
        composeRule.onNodeWithTag("admin_publish_event_btn").assertIsDisplayed()
    }
}
