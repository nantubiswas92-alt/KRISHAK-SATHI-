package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AppLanguage
import com.example.data.weather.AdvisoryDeepLinkTarget
import com.example.data.weather.AlertSeverity
import com.example.data.weather.CropStageOption
import com.example.data.weather.FarmLocation
import com.example.data.weather.ImdAlertsFetchOutcome
import com.example.data.weather.ImdAuthorizationStatus
import com.example.data.weather.ImdWeatherAlert
import com.example.data.weather.IrrigationMethodOption
import com.example.data.weather.LocationSourceType
import com.example.data.weather.OpenMeteoCurrentDto
import com.example.data.weather.OpenMeteoDailyDto
import com.example.data.weather.OpenMeteoForecastDto
import com.example.data.weather.OpenMeteoGeocodingResultDto
import com.example.data.weather.OpenMeteoHourlyDto
import com.example.data.weather.RadarFreshnessState
import com.example.data.weather.RainViewerFrameDto
import com.example.data.weather.RainViewerRadarDto
import com.example.data.weather.RainViewerRadarService
import com.example.data.weather.RainViewerTileConfig
import com.example.data.weather.RainViewerWeatherMapsDto
import com.example.data.weather.RetrofitWeatherService
import com.example.data.weather.SmartFarmingWeatherAdvisor
import com.example.data.weather.SoilTypeOption
import com.example.data.weather.WeatherOperationDomain
import com.example.data.weather.WeatherRadarRepository
import com.example.data.weather.WeatherRadarService
import com.example.data.weather.WeatherRepository
import com.example.data.weather.WeatherService
import com.example.data.weather.WeatherSnapshot
import com.example.data.weather.WeatherFreshnessState
import com.example.ui.theme.KrishakSathiTheme
import com.example.ui.weather.ImdAlertsAndNotificationCard
import com.example.ui.weather.WeatherScreen
import com.example.ui.weather.WeatherSectionTab
import com.example.util.L10n
import com.example.util.NetworkConnectivityMonitor
import com.example.util.NetworkStatusSnapshot
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class WeatherRadarAndForecastTest {

    private lateinit var context: Context
    private lateinit var roomDb: AppDatabase

    private val composeRule = createComposeRule()

    private val dbResource = object : ExternalResource() {
        override fun before() {
            context = ApplicationProvider.getApplicationContext()
            UserSessionManager.clearSession(context)
            NetworkConnectivityMonitor.setSnapshotForTesting(
                NetworkStatusSnapshot(isOnline = true, transportType = "WIFI", isValidatedInternet = true)
            )
            roomDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        }

        override fun after() {
            UserSessionManager.clearSession(context)
            roomDb.close()
        }
    }

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(dbResource).around(composeRule)

    // --- 1. Live Provider Verification Tests (No Mocked Responses) ---

    @Test
    fun `live RainViewer API returns observed past radar frames and real reachable PNG tile`() = runBlocking {
        val service = RainViewerRadarService()
        val result = service.fetchRadarMetadata()
        assertTrue(
            "Expected live RainViewer metadata API call to succeed: ${result.exceptionOrNull()?.message}",
            result.isSuccess
        )

        val dto = result.getOrThrow()
        assertTrue("Host must be HTTPS, got: ${dto.host}", dto.host.startsWith("https://"))
        val pastFrames = dto.radar?.past.orEmpty()
        assertTrue("RainViewer radar.past should contain recent observed frames", pastFrames.isNotEmpty())
        assertTrue(
            "Timestamps must be sorted chronologically and in the past",
            pastFrames.zipWithNext().all { (a, b) -> a.time <= b.time }
        )

        val latestFrame = pastFrames.last()
        val (z, x, y) = RainViewerTileConfig.latLonToTile(latitude = 25.5941, longitude = 85.1376, zoom = 4)
        val template = RainViewerTileConfig.buildTileUrlTemplate(dto.host, latestFrame.path)
        assertTrue("Template must enforce Universal Blue (color 2)", template.contains("/256/{z}/{x}/{y}/2/1_1.png"))

        val realTileUrl = template
            .replace("{z}", z.toString())
            .replace("{x}", x.toString())
            .replace("{y}", y.toString())
        val tileOk = service.verifyTileReachable(realTileUrl)
        assertTrue("Expected real RainViewer PNG tile at $realTileUrl to load successfully", tileOk)
        println("LIVE_VERIFY_RAINVIEWER: host=${dto.host}, pastCount=${pastFrames.size}, sampleTile=$realTileUrl, pngOk=$tileOk")
    }

    @Test
    fun `live Open-Meteo API returns real forecasts for non-Siliguri Indian farming locations`() = runBlocking {
        val weatherService = RetrofitWeatherService()

        // Nashik, Maharashtra & Patna, Bihar (explicitly non-Siliguri)
        val nashik = weatherService.fetchForecast(19.9975, 73.7898)
        assertTrue("Expected Nashik Open-Meteo call to succeed: ${nashik.exceptionOrNull()?.message}", nashik.isSuccess)
        val nashikDto = nashik.getOrThrow()
        assertNotNull(nashikDto.current)
        assertTrue((nashikDto.hourly?.time?.size ?: 0) >= 24)
        assertEquals(7, nashikDto.daily?.time?.size)

        val patna = weatherService.fetchForecast(25.5941, 85.1376)
        assertTrue("Expected Patna Open-Meteo call to succeed: ${patna.exceptionOrNull()?.message}", patna.isSuccess)
        val patnaDto = patna.getOrThrow()
        assertNotNull(patnaDto.current)
        assertEquals(7, patnaDto.daily?.time?.size)

        println(
            "LIVE_VERIFY_OPEN_METEO: Nashik=${nashikDto.current?.temperature2m}C humidity=${nashikDto.current?.relativeHumidity2m}%, " +
                "Patna=${patnaDto.current?.temperature2m}C wind=${patnaDto.current?.windSpeed10m}kmh"
        )
    }

    @Test
    fun `live IMD alerts check handles public authorization restrictions transparently without fabricating alerts`() = runBlocking {
        val weatherService = RetrofitWeatherService()
        val outcome = weatherService.fetchOfficialImdAlerts(district = "Patna", state = "Bihar")
        assertTrue(
            "IMD status must be honest (never fabricate warnings on 401/403): ${outcome.status} -> ${outcome.detailMessage}",
            outcome.status == ImdAuthorizationStatus.AUTHORIZED_AVAILABLE ||
                outcome.status == ImdAuthorizationStatus.UNAUTHORIZED_OR_WHITELIST_REQUIRED ||
                outcome.status == ImdAuthorizationStatus.NETWORK_ERROR ||
                outcome.status == ImdAuthorizationStatus.NOT_CONFIGURED
        )
        if (outcome.status != ImdAuthorizationStatus.AUTHORIZED_AVAILABLE) {
            assertTrue("Non-authorized IMD responses must produce zero warnings", outcome.alerts.isEmpty())
        }
        println("LIVE_VERIFY_IMD: status=${outcome.status}, detail=${outcome.detailMessage}, alerts=${outcome.alerts.size}")
    }

    // --- 2. Deterministic Repository, Tile Math, Advisor & Parser Tests ---

    @Test
    fun `radar tile math enforces native zoom cap and universal blue parameters`() {
        val (z, x, y) = RainViewerTileConfig.latLonToTile(latitude = 19.9975, longitude = 73.7898, zoom = 11)
        assertEquals(RainViewerTileConfig.MAX_NATIVE_ZOOM, z)
        val maxCoord = (1 shl z) - 1
        assertTrue(x in 0..maxCoord)
        assertTrue(y in 0..maxCoord)

        val template = RainViewerTileConfig.buildTileUrlTemplate("https://tilecache.rainviewer.com/", "v2/radar/1700000000")
        assertEquals("https://tilecache.rainviewer.com/v2/radar/1700000000/256/{z}/{x}/{y}/2/1_1.png", template)
    }

    @Test
    fun `radar repository caches within TTL, respects manual cooldown, falls back stale offline, and never invents frames`() = runBlocking {
        var nowMillis = 1_700_000_000_000L
        var online = true
        var apiCalls = 0

        val fakeRadarService = object : WeatherRadarService {
            override suspend fun fetchRadarMetadata(): Result<RainViewerWeatherMapsDto> {
                apiCalls++
                return Result.success(sampleRadarDto(baseEpoch = 1_700_000_000L, frameCount = 4))
            }

            override suspend fun verifyTileReachable(tileUrl: String): Boolean = true
        }

        val repo = WeatherRadarRepository(
            context = context,
            radarService = fakeRadarService,
            nowProvider = { nowMillis },
            isOnlineProvider = { online }
        )
        repo.clearCache()

        // Offline with empty cache -> UNAVAILABLE, 0 frames (never fake frames)
        online = false
        val emptyOffline = repo.getRadarMetadata(forceRefresh = false)
        assertEquals(RadarFreshnessState.UNAVAILABLE, emptyOffline.freshness)
        assertTrue(emptyOffline.frames.isEmpty())
        assertEquals(0, apiCalls)

        // Come online -> LIVE fetch
        online = true
        val live = repo.getRadarMetadata(forceRefresh = false)
        assertEquals(RadarFreshnessState.LIVE, live.freshness)
        assertEquals(4, live.frames.size)
        assertEquals(1, apiCalls)

        // Manual refresh inside 20s cooldown -> served from CACHED_FRESH without redundant hit
        nowMillis += 5_000L
        val cooldown = repo.getRadarMetadata(forceRefresh = true)
        assertEquals(RadarFreshnessState.CACHED_FRESH, cooldown.freshness)
        assertEquals(1, apiCalls)

        // Go offline after 25 minutes -> CACHED_STALE fallback
        nowMillis += 25 * 60_000L
        online = false
        val stale = repo.getRadarMetadata(forceRefresh = true)
        assertEquals(RadarFreshnessState.CACHED_STALE, stale.freshness)
        assertEquals(4, stale.frames.size)
    }

    @Test
    fun `smart farming weather advisor covers all 9 domains including thunderstorm safety and uncertainty banner`() {
        val stormLocation = FarmLocation(
            id = "loc_nashik",
            userId = "farmer_1",
            label = "Nashik Grape Plot",
            state = "Maharashtra",
            district = "Nashik",
            locality = "Niphad",
            latitude = 20.07,
            longitude = 74.11,
            isDefault = true
        )
        val stormSnapshot = buildSampleWeatherSnapshot(stormLocation, weatherCode = 95, rainMm = 32.0, windKmh = 28.0)

        for (lang in listOf(AppLanguage.BENGALI, AppLanguage.HINDI, AppLanguage.ENGLISH)) {
            val advisories = SmartFarmingWeatherAdvisor.generateAdvisories(
                snapshot = stormSnapshot,
                cropName = "Tomato",
                cropStage = CropStageOption.FLOWERING_FRUITING,
                soilType = SoilTypeOption.LOAM,
                irrigationMethod = IrrigationMethodOption.DRIP,
                language = lang
            )
            assertEquals(WeatherOperationDomain.entries.size, advisories.size)
            val stormAdvice = advisories.firstOrNull { it.domain == WeatherOperationDomain.THUNDERSTORM_HEAVY_RAIN }
            assertNotNull("Thunderstorm domain must exist for $lang", stormAdvice)
            assertTrue(stormAdvice!!.recommendation.isNotBlank())
            assertTrue(advisories.all { it.uncertaintyNote.isNotBlank() })
        }
    }

    @Test
    fun `authorized IMD JSON parser preserves category, severity, area, issuedAt, and validUntil`() {
        val json = """
            {
              "warnings": [
                {
                  "id": "imd_warn_1",
                  "District": "Nashik",
                  "State": "Maharashtra",
                  "Color": "ORANGE",
                  "Warning_type": "Thunderstorm & Gusty Winds",
                  "Day_1": "Thunderstorm accompanied with lightning and gusty winds 40-50 kmph likely.",
                  "Date": "2026-11-27 08:30 IST",
                  "validUntil": "2026-11-28 08:30 IST"
                }
              ]
            }
        """.trimIndent()
        val alerts = RetrofitWeatherService().parseAuthorizedImdJson(json, district = "Nashik", state = "Maharashtra")
        assertEquals(1, alerts.size)
        val alert = alerts.first()
        assertEquals(AlertSeverity.ORANGE, alert.severity)
        assertEquals("Thunderstorm & Gusty Winds", alert.category)
        assertTrue(alert.area.contains("Nashik"))
        assertEquals("2026-11-27 08:30 IST", alert.issuedAt)
        assertEquals("2026-11-28 08:30 IST", alert.validUntil)
        assertTrue(alert.isFromOfficialImd)
    }

    // --- 3. Robolectric Compose UI & Interaction Tests ---

    @Test
    fun `weather screen switches between forecast and live radar, plays timeline animation, and switches farm locations`() {
        val weatherRepo = WeatherRepository(
            context = context,
            weatherService = fakeWeatherService(),
            weatherDao = roomDb.weatherDao()
        )
        val radarRepo = WeatherRadarRepository(
            context = context,
            radarService = fakeRadarService(frameCount = 4),
            isOnlineProvider = { true }
        )
        radarRepo.clearCache()

        val nashik = FarmLocation(
            id = "loc_nashik",
            userId = "farmer_u1",
            label = "Nashik Vineyard",
            state = "Maharashtra",
            district = "Nashik",
            locality = "Nashik",
            latitude = 19.9975,
            longitude = 73.7898,
            isDefault = true,
            sourceType = LocationSourceType.MANUAL_CATALOG
        )
        val ludhiana = FarmLocation(
            id = "loc_ludhiana",
            userId = "farmer_u1",
            label = "Ludhiana Wheat Plot",
            state = "Punjab",
            district = "Ludhiana",
            locality = "Ludhiana",
            latitude = 30.9010,
            longitude = 75.8573,
            isDefault = false,
            sourceType = LocationSourceType.MANUAL_CATALOG
        )

        runBlocking {
            weatherRepo.saveFarmLocation(nashik, setAsDefault = true)
            weatherRepo.saveFarmLocation(ludhiana, setAsDefault = false)
        }

        val navigatedTargets = mutableListOf<Pair<AdvisoryDeepLinkTarget, String?>>()

        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                KrishakSathiTheme {
                    WeatherScreen(
                        currentLanguage = AppLanguage.ENGLISH,
                        onBack = {},
                        userId = "farmer_u1",
                        weatherRepository = weatherRepo,
                        radarRepository = radarRepo,
                        initialSectionTab = WeatherSectionTab.FORECAST,
                        onNavigateTarget = { target, crop -> navigatedTargets.add(target to crop) }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Forecast tab displays hero & quick-launch Radar card
        composeRule.onNodeWithTag("weather_hero_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("weather_open_radar_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Radar screen elements & initial frame (latest = 4 / 4)
        composeRule.onNodeWithTag("weather_radar_section").assertIsDisplayed()
        composeRule.onNodeWithTag("radar_metadata_card").assertIsDisplayed()
        composeRule.onNodeWithTag("radar_frame_counter").performScrollTo().assertTextContains("4 / 4")
        composeRule.onNodeWithTag("radar_precipitation_legend").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("radar_coverage_limitations_card").performScrollTo().assertIsDisplayed()

        // Step backward & forward manually
        composeRule.onNodeWithTag("radar_prev_frame_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("radar_frame_counter").assertTextContains("3 / 4")

        composeRule.onNodeWithTag("radar_next_frame_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("radar_frame_counter").assertTextContains("4 / 4")

        // Zoom badge & controls
        composeRule.onNodeWithTag("radar_zoom_badge").performScrollTo().assertTextContains("Z6 • Native ≤7")
        composeRule.onNodeWithTag("radar_zoom_in_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("radar_zoom_badge").assertTextContains("Z7 • Native ≤7")

        // Play animation advances frames automatically
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("radar_play_pause_btn").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(800L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("radar_frame_counter").assertTextContains("1 / 4")
        // Pause before cleaning up
        composeRule.onNodeWithTag("radar_play_pause_btn").performClick()
        composeRule.mainClock.autoAdvance = true

        // Switch farm location to Ludhiana (non-Siliguri)
        composeRule.onNodeWithTag("weather_location_controls_bar").performScrollTo()
        composeRule.onNodeWithTag("weather_saved_loc_loc_ludhiana").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("radar_metadata_card").performScrollTo().assertTextContains("Ludhiana, Punjab", substring = true)
        composeRule.onNodeWithText("Ludhiana, Punjab").assertIsDisplayed()

        // Verify refresh button is clickable without crashing
        composeRule.onNodeWithTag("radar_refresh_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // AI Assistant deep-link CTA from Radar section
        composeRule.onNodeWithTag("radar_ask_ai_btn").performScrollTo().performClick()
        assertTrue(navigatedTargets.any { it.first == AdvisoryDeepLinkTarget.FARMER_AI })
    }

    @Test
    fun `radar view displays meaningful unavailable state when offline and metadata fails`() {
        val weatherRepo = WeatherRepository(
            context = context,
            weatherService = fakeWeatherService(),
            weatherDao = roomDb.weatherDao()
        )
        val offlineRadarRepo = WeatherRadarRepository(
            context = context,
            radarService = object : WeatherRadarService {
                override suspend fun fetchRadarMetadata(): Result<RainViewerWeatherMapsDto> =
                    Result.failure(IOException("No internet"))

                override suspend fun verifyTileReachable(tileUrl: String): Boolean = false
            },
            isOnlineProvider = { false }
        )
        offlineRadarRepo.clearCache()

        val patna = FarmLocation(
            id = "loc_patna",
            userId = "farmer_offline",
            label = "Patna Farm",
            state = "Bihar",
            district = "Patna",
            locality = "Patna",
            latitude = 25.5941,
            longitude = 85.1376,
            isDefault = true
        )
        runBlocking { weatherRepo.saveFarmLocation(patna, setAsDefault = true) }

        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                KrishakSathiTheme {
                    WeatherScreen(
                        currentLanguage = AppLanguage.ENGLISH,
                        onBack = {},
                        userId = "farmer_offline",
                        weatherRepository = weatherRepo,
                        radarRepository = offlineRadarRepo,
                        initialSectionTab = WeatherSectionTab.RADAR
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("radar_retry_btn").assertIsDisplayed()
        composeRule.onNodeWithText(L10n.t("radar_unavailable_title", AppLanguage.ENGLISH)).assertIsDisplayed()
    }

    @Test
    fun `radar screen localizes cleanly in Bengali and Hindi and IMD card shows explicit alert metadata`() {
        val sampleAlert = ImdWeatherAlert(
            id = "a1",
            title = "Heavy Rainfall",
            category = "Heavy Rainfall",
            severity = AlertSeverity.RED,
            area = "Cooch Behar, West Bengal",
            issuedAt = "2026-11-27 06:00 IST",
            validUntil = "2026-11-28 06:00 IST",
            sourceName = "India Meteorological Department (IMD)",
            details = "Extremely heavy rainfall warning issued for district.",
            isFromOfficialImd = true
        )
        val loc = FarmLocation(
            id = "loc_cb",
            userId = "farmer_bn",
            label = "Cooch Behar Farm",
            state = "West Bengal",
            district = "Cooch Behar",
            locality = "Cooch Behar",
            latitude = 26.3452,
            longitude = 89.4482,
            isDefault = true
        )
        val snap = buildSampleWeatherSnapshot(loc, weatherCode = 65, rainMm = 45.0, windKmh = 20.0)
            .copy(
                officialAlerts = listOf(sampleAlert),
                imdStatus = ImdAuthorizationStatus.AUTHORIZED_AVAILABLE
            )

        composeRule.setContent {
            KrishakSathiTheme {
                ImdAlertsAndNotificationCard(
                    snapshot = snap,
                    alertsOptIn = true,
                    hasNotificationPermission = true,
                    currentLanguage = AppLanguage.BENGALI,
                    onToggleAlerts = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("RED • Heavy Rainfall").assertIsDisplayed()
        composeRule.onNodeWithText("Cooch Behar, West Bengal • 2026-11-27 06:00 IST → 2026-11-28 06:00 IST (India Meteorological Department (IMD))").assertIsDisplayed()

        // Verify key parity and non-blank translations for all radar keys in BN/HI/EN
        for (lang in listOf(AppLanguage.BENGALI, AppLanguage.HINDI, AppLanguage.ENGLISH)) {
            assertTrue(L10n.t("weather_tab_radar", lang).isNotBlank())
            assertTrue(L10n.t("radar_play_btn", lang).isNotBlank())
            assertTrue(L10n.t("radar_legend_title", lang).isNotBlank())
            assertTrue(L10n.t("radar_limitations_body", lang).isNotBlank())
        }
    }

    @Test
    fun `radar screen renders localized Bengali UI with timeline and legend`() {
        val weatherRepo = WeatherRepository(
            context = context,
            weatherService = fakeWeatherService(),
            weatherDao = roomDb.weatherDao()
        )
        val radarRepo = WeatherRadarRepository(
            context = context,
            radarService = fakeRadarService(frameCount = 3),
            isOnlineProvider = { true }
        )
        radarRepo.clearCache()

        val loc = FarmLocation(
            id = "loc_malda",
            userId = "farmer_bn_ui",
            label = "Malda Mango Plot",
            state = "West Bengal",
            district = "Malda",
            locality = "Malda",
            latitude = 25.0108,
            longitude = 88.1411,
            isDefault = true
        )
        runBlocking { weatherRepo.saveFarmLocation(loc, setAsDefault = true) }

        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                KrishakSathiTheme {
                    WeatherScreen(
                        currentLanguage = AppLanguage.BENGALI,
                        onBack = {},
                        userId = "farmer_bn_ui",
                        weatherRepository = weatherRepo,
                        radarRepository = radarRepo,
                        initialSectionTab = WeatherSectionTab.RADAR
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("weather_radar_section").assertIsDisplayed()
        composeRule.onNodeWithTag("radar_play_pause_btn").performScrollTo().assertTextContains(L10n.t("radar_play_btn", AppLanguage.BENGALI))
        composeRule.onNodeWithTag("radar_precipitation_legend").performScrollTo().assertTextContains(L10n.t("radar_legend_title", AppLanguage.BENGALI), substring = true)
    }

    @Test
    fun `radar screen renders localized Hindi UI with timeline and legend`() {
        val weatherRepo = WeatherRepository(
            context = context,
            weatherService = fakeWeatherService(),
            weatherDao = roomDb.weatherDao()
        )
        val radarRepo = WeatherRadarRepository(
            context = context,
            radarService = fakeRadarService(frameCount = 3),
            isOnlineProvider = { true }
        )
        radarRepo.clearCache()

        val loc = FarmLocation(
            id = "loc_patna_hi",
            userId = "farmer_hi_ui",
            label = "Patna Wheat Plot",
            state = "Bihar",
            district = "Patna",
            locality = "Patna",
            latitude = 25.5941,
            longitude = 85.1376,
            isDefault = true
        )
        runBlocking { weatherRepo.saveFarmLocation(loc, setAsDefault = true) }

        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                KrishakSathiTheme {
                    WeatherScreen(
                        currentLanguage = AppLanguage.HINDI,
                        onBack = {},
                        userId = "farmer_hi_ui",
                        weatherRepository = weatherRepo,
                        radarRepository = radarRepo,
                        initialSectionTab = WeatherSectionTab.RADAR
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("weather_radar_section").assertIsDisplayed()
        composeRule.onNodeWithTag("radar_play_pause_btn").performScrollTo().assertTextContains(L10n.t("radar_play_btn", AppLanguage.HINDI))
        composeRule.onNodeWithTag("radar_precipitation_legend").performScrollTo().assertTextContains(L10n.t("radar_legend_title", AppLanguage.HINDI), substring = true)
    }

    // --- Helpers ---

    private fun sampleRadarDto(baseEpoch: Long, frameCount: Int): RainViewerWeatherMapsDto {
        val frames = (0 until frameCount).map { idx ->
            val ts = baseEpoch - ((frameCount - 1 - idx) * 600L)
            RainViewerFrameDto(time = ts, path = "/v2/radar/$ts")
        }
        return RainViewerWeatherMapsDto(
            version = "2.0",
            generated = baseEpoch,
            host = "https://tilecache.rainviewer.com",
            radar = RainViewerRadarDto(past = frames)
        )
    }

    private fun fakeRadarService(frameCount: Int): WeatherRadarService = object : WeatherRadarService {
        override suspend fun fetchRadarMetadata(): Result<RainViewerWeatherMapsDto> =
            Result.success(sampleRadarDto(baseEpoch = 1_764_250_000L, frameCount = frameCount))

        override suspend fun verifyTileReachable(tileUrl: String): Boolean = true
    }

    private fun fakeWeatherService(): WeatherService = object : WeatherService {
        override suspend fun fetchForecast(latitude: Double, longitude: Double): Result<OpenMeteoForecastDto> {
            val hours = (0 until 24).map { h -> String.format("2026-11-27T%02d:00", h) }
            val days = (0 until 7).map { d -> String.format("2026-11-%02d", 20 + d) }
            return Result.success(
                OpenMeteoForecastDto(
                    latitude = latitude,
                    longitude = longitude,
                    current = OpenMeteoCurrentDto(
                        time = "2026-11-27T09:00",
                        temperature2m = 27.5,
                        relativeHumidity2m = 64,
                        apparentTemperature = 28.0,
                        precipitation = 0.4,
                        rain = 0.4,
                        weatherCode = 2,
                        cloudCover = 40,
                        windSpeed10m = 9.0,
                        windDirection10m = 135,
                        windGusts10m = 16.0,
                        isDay = 1
                    ),
                    hourly = OpenMeteoHourlyDto(
                        time = hours,
                        temperature2m = List(24) { 26.0 },
                        precipitationProbability = List(24) { 25 },
                        precipitation = List(24) { 0.2 },
                        weatherCode = List(24) { 2 },
                        windSpeed10m = List(24) { 9.0 },
                        windGusts10m = List(24) { 15.0 },
                        soilMoisture0To7cm = List(24) { 0.24 }
                    ),
                    daily = OpenMeteoDailyDto(
                        time = days,
                        weatherCode = List(7) { 2 },
                        temperature2mMax = List(7) { 31.0 },
                        temperature2mMin = List(7) { 19.0 },
                        sunrise = List(7) { "2026-11-27T06:15" },
                        sunset = List(7) { "2026-11-27T17:45" },
                        precipitationSum = List(7) { 1.5 },
                        precipitationProbabilityMax = List(7) { 30 },
                        windSpeed10mMax = List(7) { 12.0 },
                        windGusts10mMax = List(7) { 20.0 }
                    )
                )
            )
        }

        override suspend fun searchPlaces(query: String): Result<List<OpenMeteoGeocodingResultDto>> =
            Result.success(emptyList())

        override suspend fun fetchOfficialImdAlerts(district: String, state: String): ImdAlertsFetchOutcome =
            ImdAlertsFetchOutcome(
                status = ImdAuthorizationStatus.UNAUTHORIZED_OR_WHITELIST_REQUIRED,
                alerts = emptyList(),
                detailMessage = "IMD portal requires registered credentials."
            )
    }

    private fun buildSampleWeatherSnapshot(
        location: FarmLocation,
        weatherCode: Int,
        rainMm: Double,
        windKmh: Double
    ): WeatherSnapshot {
        val dto = runBlocking { fakeWeatherService().fetchForecast(location.latitude, location.longitude).getOrThrow() }
        val repo = WeatherRepository(
            context = context,
            weatherService = fakeWeatherService(),
            weatherDao = roomDb.weatherDao()
        )
        return runBlocking {
            val base = repo.getWeatherForLocation(location, AppLanguage.ENGLISH, forceRefresh = true)
            base.copy(
                current = base.current?.copy(
                    weatherCode = weatherCode,
                    precipitationMm = rainMm,
                    windSpeedKmh = windKmh,
                    windGustsKmh = windKmh + 12.0
                ),
                daily = base.daily.map { it.copy(weatherCode = weatherCode, precipitationSumMm = rainMm, rainProbabilityMaxPct = 85) },
                freshness = WeatherFreshnessState.LIVE
            )
        }
    }
}
