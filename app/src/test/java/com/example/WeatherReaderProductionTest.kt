package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.session.UserSessionManager
import com.example.data.location.AdministrativeLocationCatalog
import com.example.data.model.AppLanguage
import com.example.data.weather.CropStageOption
import com.example.data.weather.FarmLocation
import com.example.data.weather.FieldWorkDisabledReason
import com.example.data.weather.ImdAlertsFetchOutcome
import com.example.data.weather.ImdAuthorizationStatus
import com.example.data.weather.IndiaLocationCatalog
import com.example.data.weather.IrrigationMethodOption
import com.example.data.weather.LocationSourceType
import com.example.data.weather.MetNoFetchOutcome
import com.example.data.weather.MetNoForecastMapper
import com.example.data.weather.MetNoLocationForecastDto
import com.example.data.weather.OpenMeteoForecastDto
import com.example.data.weather.OpenMeteoGeocodingResultDto
import com.example.data.weather.RadarFreshnessState
import com.example.data.weather.RainViewerWeatherMapsDto
import com.example.data.weather.RetrofitWeatherService
import com.example.data.weather.SmartFarmingWeatherAdvisor
import com.example.data.weather.SoilTypeOption
import com.example.data.weather.WeatherCoordinateValidator
import com.example.data.weather.WeatherFreshnessState
import com.example.data.weather.WeatherRadarRepository
import com.example.data.weather.WeatherRadarService
import com.example.data.weather.WeatherRepository
import com.example.data.weather.WeatherService
import com.example.ui.theme.KrishakSathiTheme
import com.example.ui.weather.WeatherScreen
import com.example.ui.weather.WeatherSectionTab
import com.example.util.BengaliStrings
import com.example.util.EnglishStrings
import com.example.util.HindiStrings
import com.example.util.L10n
import com.example.util.NetworkConnectivityMonitor
import com.example.util.NetworkStatusSnapshot
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class WeatherReaderProductionTest {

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

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val metNoAdapter = moshi.adapter(MetNoLocationForecastDto::class.java)

    // 1. All 28 States + 8 UTs covered, starting with Siliguri & North Bengal
    @Test
    fun `india catalogs cover all 28 states and 8 UTs starting with Siliguri`() {
        val entries = IndiaLocationCatalog.entries
        assertTrue(entries.first().locality.contains("Siliguri", ignoreCase = true))
        val uniqueRegions = entries.map { it.state }.distinct()
        assertEquals(36, uniqueRegions.size)
        assertTrue(uniqueRegions.containsAll(listOf(
            "West Bengal", "Maharashtra", "Punjab", "Delhi", "Ladakh",
            "Andaman and Nicobar Islands", "Puducherry", "Jammu and Kashmir"
        )))
        assertEquals(36, AdministrativeLocationCatalog.states.size)
        assertEquals("734", IndiaLocationCatalog.searchLocal("Siliguri").first().samplePinPrefix)
    }

    // 2. Denied location does not fabricate fake city coordinates
    @Test
    fun `denied location with empty history never invents fake city`() = runBlocking {
        val repo = WeatherRepository(
            context = context,
            weatherService = fakeMetNoService { _, _ -> MetNoFetchOutcome.Error(500, null, "unused") },
            weatherDao = roomDb.weatherDao()
        )
        val loc = repo.ensureDefaultLocation("fresh_user_denied_gps", profileDistrictHint = null)
        assertNull("Without GPS or profile hint, default location must remain null", loc)
    }

    // 3. No universal safe-to-spray claims or pesticide instructions in Weather/Notif/Advisor
    @Test
    fun `weather strings and advisories avoid universal safe to spray claims across EN BN HI`() {
        val weatherKeys = EnglishStrings.keys.filter {
            it.startsWith("weather_") || it == "card_weather_sub" || it.startsWith("notif_weather_")
        }
        assertTrue(weatherKeys.contains("weather_fieldwork_24h_title"))
        for (key in weatherKeys) {
            val en = EnglishStrings[key].orEmpty().lowercase()
            val bn = BengaliStrings[key].orEmpty()
            val hi = HindiStrings[key].orEmpty()
            assertFalse("Prohibited safe-to-spray claim in EN $key", en.contains("safe to spray") || en.contains("ideal for preventive bio-fungicide") || en.contains("suitable for pesticide"))
            assertTrue("Missing BN key $key", bn.isNotBlank())
            assertTrue("Missing HI key $key", hi.isNotBlank())
        }
        val loc = siliguriLocation()
        val sampleDto = buildMetNoDto(
            startIso = "2026-12-07T18:00:00Z",
            periods = listOf(1 to 0.0, 1 to 0.0, 1 to 0.0)
        )
        val snap = MetNoForecastMapper.toSnapshot(
            location = loc,
            dto = sampleDto,
            alerts = emptyList(),
            imdStatus = ImdAuthorizationStatus.NOT_CONFIGURED,
            imdStatusDetail = "",
            fetchedAtMillis = Instant.parse("2026-12-07T18:00:00Z").toEpochMilli(),
            nowMillis = Instant.parse("2026-12-07T18:00:00Z").toEpochMilli(),
            freshness = WeatherFreshnessState.LIVE
        )
        for (lang in AppLanguage.entries) {
            val adv = SmartFarmingWeatherAdvisor.generateAdvisories(
                snapshot = snap,
                cropName = "Tomato",
                cropStage = CropStageOption.VEGETATIVE,
                soilType = SoilTypeOption.LOAM,
                irrigationMethod = IrrigationMethodOption.RAINFED,
                language = lang
            )
            adv.forEach { item ->
                assertFalse("No safe to spray guarantee in advisor: ${item.recommendation}", item.recommendation.lowercase().contains("safe to spray"))
            }
        }
    }

    // 4. IST UTC->IST midnight rollover formatting & m/s -> km/h conversion
    @Test
    fun `met no mapper converts UTC midnight rollover to next IST day and mps to kmh`() {
        val dto = metNoAdapter.fromJson(
            """
            {
              "properties": {
                "meta": { "updated_at": "2026-12-07T18:00:00Z" },
                "timeseries": [
                  {
                    "time": "2026-12-07T20:00:00Z",
                    "data": {
                      "instant": {
                        "details": {
                          "air_temperature": 18.5,
                          "relative_humidity": 76.2,
                          "wind_speed": 2.5,
                          "wind_from_direction": 90.0,
                          "wind_speed_of_gust": 5.0,
                          "cloud_area_fraction": 35.0
                        }
                      },
                      "next_1_hours": {
                        "summary": { "symbol_code": "clearsky_night" },
                        "details": { "precipitation_amount": 0.4, "probability_of_precipitation": 42.0 }
                      }
                    }
                  }
                ]
              }
            }
            """.trimIndent()
        )!!
        val now = Instant.parse("2026-12-07T19:30:00Z").toEpochMilli()
        val snap = MetNoForecastMapper.toSnapshot(
            location = siliguriLocation(),
            dto = dto,
            alerts = emptyList(),
            imdStatus = ImdAuthorizationStatus.NOT_CONFIGURED,
            imdStatusDetail = "",
            fetchedAtMillis = now,
            nowMillis = now,
            freshness = WeatherFreshnessState.LIVE
        )
        // 20:00 UTC on Dec 7 == 01:30 IST on Dec 8!
        assertEquals("2026-12-08", snap.daily.first().dateIso)
        assertEquals("01:30", snap.hourly.first().hourLabel)
        // 2.5 m/s * 3.6 = 9.0 km/h, 5.0 m/s * 3.6 = 18.0 km/h
        assertEquals(9.0, snap.current?.windSpeedKmh ?: -1.0, 0.01)
        assertEquals(18.0, snap.current?.windGustsKmh ?: -1.0, 0.01)
        assertEquals(1, snap.current?.precipPeriodHours)
        assertEquals(42, snap.current?.rainProbabilityPct)
    }

    // 5. Missing values remain null -> displayed as "Unavailable", never 0 or 0%
    @Test
    fun `missing MET Norway fields remain null and render Unavailable without fake zeros`() {
        val dto = metNoAdapter.fromJson(
            """
            {
              "properties": {
                "meta": { "updated_at": "2026-12-07T12:00:00Z" },
                "timeseries": [
                  {
                    "time": "2026-12-07T12:00:00Z",
                    "data": {
                      "instant": {
                        "details": {
                          "air_temperature": 23.0
                        }
                      },
                      "next_6_hours": {
                        "summary": { "symbol_code": "partlycloudy_day" },
                        "details": {}
                      }
                    }
                  }
                ]
              }
            }
            """.trimIndent()
        )!!
        val now = Instant.parse("2026-12-07T12:00:00Z").toEpochMilli()
        val snap = MetNoForecastMapper.toSnapshot(
            location = siliguriLocation(),
            dto = dto,
            alerts = emptyList(),
            imdStatus = ImdAuthorizationStatus.NOT_CONFIGURED,
            imdStatusDetail = "",
            fetchedAtMillis = now,
            nowMillis = now,
            freshness = WeatherFreshnessState.LIVE
        )
        assertNotNull(snap.current)
        assertNull(snap.current?.humidityPct)
        assertNull(snap.current?.precipitationMm)
        assertNull(snap.current?.rainProbabilityPct)
        assertNull(snap.current?.windSpeedKmh)

        val repo = WeatherRepository(
            context = context,
            weatherService = fakeMetNoService { _, _ -> MetNoFetchOutcome.Error(500, null, "unused") },
            weatherDao = roomDb.weatherDao(),
            nowProvider = { now }
        )
        val ctx = repo.toWeatherContextSnapshot(snap, AppLanguage.ENGLISH)
        assertEquals("Unavailable", ctx.humidity)
        assertEquals("Unavailable", ctx.rainProbability)
        assertEquals("Unavailable", ctx.windSpeed)
        assertEquals(FieldWorkDisabledReason.MISSING_DATA, snap.fieldWork24h?.disabledReason)
        assertFalse(snap.fieldWork24h!!.indicatorsEnabled)
    }

    // 6. Coordinate validation, <=4 decimals truncation & GPS 2-decimal default rounding
    @Test
    fun `coordinate validator blocks invalid coordinates, truncates query to 4 decimals, and rounds GPS to 2 decimals`() = runBlocking {
        assertTrue(WeatherCoordinateValidator.validate(Double.NaN, 88.39).isFailure)
        assertTrue(WeatherCoordinateValidator.validate(95.0, 88.39).isFailure)
        assertTrue(WeatherCoordinateValidator.validate(26.72, -181.0).isFailure)

        assertEquals("26.7272", WeatherCoordinateValidator.formatQueryCoord(26.7271899, 4))
        assertEquals(26.73, WeatherCoordinateValidator.roundGps2Decimals(26.7271899), 0.0001)
        assertEquals(88.40, WeatherCoordinateValidator.roundGps2Decimals(88.395312), 0.0001)

        var requestedUrl = ""
        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                requestedUrl = chain.request().url.toString()
                assertTrue(chain.request().header("User-Agent").orEmpty().isNotBlank())
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(429)
                    .message("Too Many Requests")
                    .header("Retry-After", "60")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val svc = RetrofitWeatherService(okHttpClient = mockClient)
        val out = svc.fetchMetNorwayForecast(26.7271899, 88.3953123)
        assertTrue(out is MetNoFetchOutcome.Error)
        assertEquals(429, (out as MetNoFetchOutcome.Error).httpCode)
        assertEquals(60L, out.retryAfterSeconds)
        assertTrue("Expected lat truncated to <=4 decimals in $requestedUrl", requestedUrl.contains("lat=26.7272"))
        assertTrue("Expected lon truncated to <=4 decimals in $requestedUrl", requestedUrl.contains("lon=88.3953"))

        // Bad coords blocked at Repository before service call
        var calls = 0
        val repo = WeatherRepository(
            context = context,
            weatherService = fakeMetNoService { _, _ ->
                calls++
                MetNoFetchOutcome.Error(500, null, "should not be called")
            },
            weatherDao = roomDb.weatherDao()
        )
        val badLoc = siliguriLocation().copy(latitude = Double.POSITIVE_INFINITY)
        val snap = repo.getWeatherForLocation(badLoc, AppLanguage.ENGLISH)
        assertEquals(0, calls)
        assertEquals(WeatherFreshnessState.UNAVAILABLE, snap.freshness)
    }

    // 7. Zero double-counting of overlapping 1h vs 6h precipitation intervals
    @Test
    fun `overlapping next_1_hours and next_6_hours are never double counted in daily or 24h totals`() {
        val json = """
            {
              "properties": {
                "meta": { "updated_at": "2026-12-08T00:00:00Z" },
                "timeseries": [
                  {
                    "time": "2026-12-08T01:00:00Z",
                    "data": {
                      "instant": { "details": { "air_temperature": 22.0, "wind_speed": 2.0 } },
                      "next_1_hours": { "summary": { "symbol_code": "lightrain_day" }, "details": { "precipitation_amount": 1.5 } },
                      "next_6_hours": { "summary": { "symbol_code": "rain_day" }, "details": { "precipitation_amount": 6.0 } }
                    }
                  },
                  {
                    "time": "2026-12-08T02:00:00Z",
                    "data": {
                      "instant": { "details": { "air_temperature": 23.0, "wind_speed": 2.0 } },
                      "next_1_hours": { "summary": { "symbol_code": "lightrain_day" }, "details": { "precipitation_amount": 1.0 } }
                    }
                  }
                ]
              }
            }
        """.trimIndent()
        val dto = metNoAdapter.fromJson(json)!!
        val now = Instant.parse("2026-12-08T01:00:00Z").toEpochMilli()
        val snap = MetNoForecastMapper.toSnapshot(
            location = siliguriLocation(),
            dto = dto,
            alerts = emptyList(),
            imdStatus = ImdAuthorizationStatus.NOT_CONFIGURED,
            imdStatusDetail = "",
            fetchedAtMillis = now,
            nowMillis = now,
            freshness = WeatherFreshnessState.LIVE
        )
        // Only the two non-overlapping next_1_hours intervals (1.5 + 1.0 = 2.5mm) should be summed, NOT 1.5+6.0+1.0=8.5mm!
        assertEquals(2.5, snap.daily.first().precipitationSumMm ?: -1.0, 0.01)
        assertEquals(2.5, snap.fieldWork24h?.totalRain24hMm ?: -1.0, 0.01)
    }

    // 8. Elapsed periods stripped both during parse and when decoding cached responses later
    @Test
    fun `elapsed forecast periods are hidden from hourly and fieldwork summaries`() {
        val dto = metNoAdapter.fromJson(
            """
            {
              "properties": {
                "meta": { "updated_at": "2026-12-08T00:00:00Z" },
                "timeseries": [
                  {
                    "time": "2026-12-08T00:00:00Z",
                    "data": {
                      "instant": { "details": { "air_temperature": 19.0, "wind_speed": 1.0 } },
                      "next_1_hours": { "summary": { "symbol_code": "clearsky_day" }, "details": { "precipitation_amount": 0.0 } }
                    }
                  },
                  {
                    "time": "2026-12-08T03:00:00Z",
                    "data": {
                      "instant": { "details": { "air_temperature": 24.0, "wind_speed": 2.0 } },
                      "next_1_hours": { "summary": { "symbol_code": "fair_day" }, "details": { "precipitation_amount": 0.2 } }
                    }
                  }
                ]
              }
            }
            """.trimIndent()
        )!!
        // At 02:30Z, the 00:00Z..01:00Z interval has already elapsed!
        val now = Instant.parse("2026-12-08T02:30:00Z").toEpochMilli()
        val snap = MetNoForecastMapper.toSnapshot(
            location = siliguriLocation(),
            dto = dto,
            alerts = emptyList(),
            imdStatus = ImdAuthorizationStatus.NOT_CONFIGURED,
            imdStatusDetail = "",
            fetchedAtMillis = now,
            nowMillis = now,
            freshness = WeatherFreshnessState.CACHED_FRESH
        )
        assertEquals(1, snap.hourly.size)
        assertEquals("2026-12-08T03:00:00Z", snap.hourly.first().timeIso)
        assertEquals(24.0, snap.current?.tempC ?: -1.0, 0.01)
    }

    // 9. 3-hour India cooldown + Conditional 304 Not Modified header update
    @Test
    fun `repository enforces 3h India minimum interval and merges 304 conditional cache`() = runBlocking {
        var nowMs = Instant.parse("2026-12-08T03:00:00Z").toEpochMilli()
        val calls = AtomicInteger(0)
        var capturedIfModifiedSince = ""
        var capturedEtag = ""

        val sampleDto = buildMetNoDto(
            startIso = "2026-12-08T03:00:00Z",
            periods = listOf(1 to 0.0, 1 to 0.5, 1 to 0.0, 6 to 0.0, 6 to 0.0)
        )
        val rawJson = metNoAdapter.toJson(sampleDto)

        val repo = WeatherRepository(
            context = context,
            weatherService = object : WeatherService {
                override val supportsMetNorway: Boolean = true
                override suspend fun fetchMetNorwayForecast(
                    latitude: Double,
                    longitude: Double,
                    ifModifiedSince: String,
                    etag: String
                ): MetNoFetchOutcome {
                    val count = calls.incrementAndGet()
                    capturedIfModifiedSince = ifModifiedSince
                    capturedEtag = etag
                    return if (count == 1) {
                        MetNoFetchOutcome.Success(
                            dto = sampleDto,
                            rawJson = rawJson,
                            expiresAtMillis = nowMs + 60 * 60_000L, // shorter than 3h India minimum!
                            lastModifiedHeader = "Tue, 08 Dec 2026 03:00:00 GMT",
                            etagHeader = "W/\"etag-1\""
                        )
                    } else {
                        MetNoFetchOutcome.NotModified(
                            expiresAtMillis = nowMs + 4 * 60 * 60_000L,
                            lastModifiedHeader = "Tue, 08 Dec 2026 06:00:00 GMT",
                            etagHeader = "W/\"etag-2\""
                        )
                    }
                }

                override suspend fun fetchForecast(latitude: Double, longitude: Double): Result<OpenMeteoForecastDto> =
                    Result.failure(UnsupportedOperationException())

                override suspend fun searchPlaces(query: String): Result<List<OpenMeteoGeocodingResultDto>> =
                    Result.success(emptyList())

                override suspend fun fetchOfficialImdAlerts(district: String, state: String) =
                    ImdAlertsFetchOutcome(ImdAuthorizationStatus.NOT_CONFIGURED)
            },
            weatherDao = roomDb.weatherDao(),
            nowProvider = { nowMs },
            isOnlineProvider = { true }
        )

        val loc = siliguriLocation()
        val live = repo.getWeatherForLocation(loc, AppLanguage.ENGLISH, forceRefresh = true)
        assertEquals(WeatherFreshnessState.LIVE, live.freshness)
        assertEquals(1, calls.get())

        // After 2 hours (< 3h India minimum, even though Expires was 1h) -> served from cache without network call
        nowMs += 2 * 60 * 60_000L
        val cachedInside3h = repo.getWeatherForLocation(loc, AppLanguage.ENGLISH, forceRefresh = true)
        assertEquals(WeatherFreshnessState.CACHED_FRESH, cachedInside3h.freshness)
        assertEquals(1, calls.get())

        // After 3h 5m -> revalidates using If-Modified-Since & ETag, receives 304 Not Modified
        nowMs += 65 * 60_000L
        val revalidated = repo.getWeatherForLocation(loc, AppLanguage.ENGLISH, forceRefresh = false)
        assertEquals(2, calls.get())
        assertEquals("Tue, 08 Dec 2026 03:00:00 GMT", capturedIfModifiedSince)
        assertEquals("W/\"etag-1\"", capturedEtag)
        assertEquals(WeatherFreshnessState.CACHED_FRESH, revalidated.freshness)
    }

    // 10. In-flight coalescing guarantees single upstream fetch under concurrent callers
    @Test
    fun `concurrent identical coordinate requests coalesce into single upstream fetch`() = runBlocking {
        val nowMs = Instant.parse("2026-12-08T04:00:00Z").toEpochMilli()
        val upstreamCalls = AtomicInteger(0)
        val sampleDto = buildMetNoDto(startIso = "2026-12-08T04:00:00Z", periods = listOf(1 to 0.0, 1 to 0.2))
        val rawJson = metNoAdapter.toJson(sampleDto)

        val repo = WeatherRepository(
            context = context,
            weatherService = fakeMetNoService { _, _ ->
                upstreamCalls.incrementAndGet()
                delay(120L)
                MetNoFetchOutcome.Success(
                    dto = sampleDto,
                    rawJson = rawJson,
                    expiresAtMillis = nowMs + 3 * 60 * 60_000L,
                    lastModifiedHeader = "lm",
                    etagHeader = "et"
                )
            },
            weatherDao = roomDb.weatherDao(),
            nowProvider = { nowMs },
            isOnlineProvider = { true }
        )

        val loc = siliguriLocation()
        val results = (1..5).map {
            async(Dispatchers.IO) {
                repo.getWeatherForLocation(loc, AppLanguage.ENGLISH)
            }
        }.awaitAll()

        assertEquals(1, upstreamCalls.get())
        assertEquals(5, results.size)
        assertTrue(results.all { it.hasUsableData() })
    }

    // 11. Rate-limit (429 Retry-After) + Offline cache fallback + Cold offline unavailable
    @Test
    fun `handles 429 retry-after backoff without retry storm and serves offline fallback`() = runBlocking {
        var nowMs = Instant.parse("2026-12-08T05:00:00Z").toEpochMilli()
        var online = false
        val calls = AtomicInteger(0)

        val repo = WeatherRepository(
            context = context,
            weatherService = fakeMetNoService { _, _ ->
                calls.incrementAndGet()
                MetNoFetchOutcome.Error(httpCode = 429, retryAfterSeconds = 900L, message = "429")
            },
            weatherDao = roomDb.weatherDao(),
            nowProvider = { nowMs },
            isOnlineProvider = { online }
        )

        val loc = siliguriLocation()
        // Cold offline -> UNAVAILABLE, 0 upstream calls
        val coldOffline = repo.getWeatherForLocation(loc, AppLanguage.ENGLISH)
        assertEquals(WeatherFreshnessState.UNAVAILABLE, coldOffline.freshness)
        assertFalse(coldOffline.hasUsableData())
        assertEquals(0, calls.get())

        // Seed stale cache, then hit 429 when online -> returns stale cached fallback and persists retryAfter
        val seedDto = buildMetNoDto(startIso = "2026-12-08T05:00:00Z", periods = listOf(1 to 0.0, 1 to 1.0))
        roomDb.weatherDao().upsertCachedWeather(
            com.example.data.local.entity.WeatherCacheEntity(
                cacheKey = "MET_NORWAY_26.7271_88.3953",
                provider = WeatherRepository.PROVIDER_MET_NORWAY,
                coordinateKey = "26.7271_88.3953",
                latitude = 26.7271,
                longitude = 88.3953,
                forecastJson = metNoAdapter.toJson(seedDto),
                imdAlertsJson = "[]",
                imdStatusName = "NOT_CONFIGURED",
                imdStatusDetail = "",
                sourceName = MetNoForecastMapper.PRIMARY_SOURCE_NAME,
                providerTimestampIso = "2026-12-08T05:00:00Z",
                forecastValidUntilIso = "2026-12-15",
                fetchedAtMillis = nowMs - 4 * 60 * 60_000L,
                expiresAtMillis = nowMs - 1_000L
            )
        )
        online = true
        val rateLimited = repo.getWeatherForLocation(loc, AppLanguage.ENGLISH)
        assertEquals(1, calls.get())
        assertEquals(WeatherFreshnessState.CACHED_STALE, rateLimited.freshness)
        assertTrue(rateLimited.errorMessage.orEmpty().contains("429"))

        // Subsequent attempt within 900s Retry-After does NOT hammer network!
        nowMs += 60_000L
        val blockedByCooldown = repo.getWeatherForLocation(loc, AppLanguage.ENGLISH)
        assertEquals(1, calls.get())
        assertEquals(WeatherFreshnessState.CACHED_STALE, blockedByCooldown.freshness)
    }

    // 12. Field-work TOO_COARSE disabled state & Compose WeatherScreen UI rendering + Attribution
    @Test
    fun `fieldwork disables on coarse intervals and WeatherScreen renders model badge and MET Norway links`() {
        val nowMs = Instant.parse("2026-12-08T06:00:00Z").toEpochMilli()
        val coarseDto = buildMetNoDto(startIso = "2026-12-08T06:00:00Z", periods = listOf(12 to 2.0))
        val coarseSnap = MetNoForecastMapper.toSnapshot(
            location = siliguriLocation(),
            dto = coarseDto,
            alerts = emptyList(),
            imdStatus = ImdAuthorizationStatus.NOT_CONFIGURED,
            imdStatusDetail = "",
            fetchedAtMillis = nowMs,
            nowMillis = nowMs,
            freshness = WeatherFreshnessState.LIVE
        )
        assertEquals(FieldWorkDisabledReason.TOO_COARSE, coarseSnap.fieldWork24h?.disabledReason)
        assertFalse(coarseSnap.fieldWork24h!!.indicatorsEnabled)

        val rawJson = metNoAdapter.toJson(coarseDto)
        val weatherRepo = WeatherRepository(
            context = context,
            weatherService = fakeMetNoService { _, _ ->
                MetNoFetchOutcome.Success(coarseDto, rawJson, nowMs + 3 * 3_600_000L, "lm", "et")
            },
            weatherDao = roomDb.weatherDao(),
            nowProvider = { nowMs },
            isOnlineProvider = { true }
        )
        runBlocking { weatherRepo.saveFarmLocation(siliguriLocation(), setAsDefault = true) }

        val radarRepo = WeatherRadarRepository(
            context = context,
            radarService = object : WeatherRadarService {
                override suspend fun fetchRadarMetadata(): Result<RainViewerWeatherMapsDto> =
                    Result.success(RainViewerWeatherMapsDto())
                override suspend fun verifyTileReachable(tileUrl: String): Boolean = true
            },
            isOnlineProvider = { true }
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                KrishakSathiTheme {
                    WeatherScreen(
                        currentLanguage = AppLanguage.ENGLISH,
                        onBack = {},
                        userId = "farmer_metno_test",
                        weatherRepository = weatherRepo,
                        radarRepository = radarRepo,
                        initialSectionTab = WeatherSectionTab.FORECAST
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("weather_model_forecast_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("weather_fieldwork_24h_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("weather_fieldwork_disabled_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("weather_metno_attribution_btn").performScrollTo()
            .assertTextContains("MET Norway (CC BY 4.0)", substring = true)
        composeRule.onNodeWithTag("weather_ccby_license_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("weather_footer_imd_btn").performScrollTo().assertIsDisplayed()
    }

    // 13. Room MIGRATION_18_19 preserves legacy weather_cache rows cleanly
    @Test
    fun `room MIGRATION_18_19 preserves legacy weather_cache rows with new schema columns`() {
        val dbFile = File(context.cacheDir, "migration_18_19_test_${System.currentTimeMillis()}.db")
        if (dbFile.exists()) dbFile.delete()

        val v18Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(18) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `weather_cache` (
                                `cacheKey` TEXT NOT NULL PRIMARY KEY,
                                `latitude` REAL NOT NULL,
                                `longitude` REAL NOT NULL,
                                `forecastJson` TEXT NOT NULL,
                                `imdAlertsJson` TEXT NOT NULL,
                                `imdStatusName` TEXT NOT NULL,
                                `imdStatusDetail` TEXT NOT NULL,
                                `sourceName` TEXT NOT NULL,
                                `providerTimestampIso` TEXT NOT NULL,
                                `forecastValidUntilIso` TEXT NOT NULL,
                                `fetchedAtMillis` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `weather_cache` VALUES (
                                '26.7271_88.3953', 26.7271, 88.3953, '{"current":{}}', '[]',
                                'NOT_CONFIGURED', '', 'Legacy', '2026-12-07T00:00', '2026-12-14', 1765000000000
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val rawV18 = v18Helper.writableDatabase
        AppDatabase.MIGRATION_18_19.migrate(rawV18)

        rawV18.query("SELECT provider, coordinateKey, expiresAtMillis, lastModifiedHeader, etagHeader, retryAfterUntilMillis FROM weather_cache WHERE cacheKey='26.7271_88.3953'")
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("OPEN_METEO", cursor.getString(0))
                assertEquals("26.7271_88.3953", cursor.getString(1))
                assertEquals(0L, cursor.getLong(2))
                assertEquals("", cursor.getString(3))
                assertEquals("", cursor.getString(4))
                assertEquals(0L, cursor.getLong(5))
            }
        v18Helper.close()
        dbFile.delete()
    }

    // --- Helpers ---

    private fun siliguriLocation(): FarmLocation = FarmLocation(
        id = "loc_siliguri",
        userId = "farmer_metno_test",
        label = "Siliguri Primary Farm",
        state = "West Bengal",
        district = "Darjeeling",
        locality = "Siliguri",
        pinCode = "734001",
        latitude = 26.7271,
        longitude = 88.3953,
        isDefault = true,
        sourceType = LocationSourceType.MANUAL_CATALOG
    )

    private fun fakeMetNoService(
        onFetch: suspend (Double, Double) -> MetNoFetchOutcome
    ): WeatherService = object : WeatherService {
        override val supportsMetNorway: Boolean = true
        override suspend fun fetchMetNorwayForecast(
            latitude: Double,
            longitude: Double,
            ifModifiedSince: String,
            etag: String
        ): MetNoFetchOutcome = onFetch(latitude, longitude)

        override suspend fun fetchForecast(latitude: Double, longitude: Double): Result<OpenMeteoForecastDto> =
            Result.failure(UnsupportedOperationException())

        override suspend fun searchPlaces(query: String): Result<List<OpenMeteoGeocodingResultDto>> =
            Result.success(emptyList())

        override suspend fun fetchOfficialImdAlerts(district: String, state: String) =
            ImdAlertsFetchOutcome(ImdAuthorizationStatus.NOT_CONFIGURED)
    }

    private fun buildMetNoDto(
        startIso: String,
        periods: List<Pair<Int, Double>>
    ): MetNoLocationForecastDto {
        val base = Instant.parse(startIso)
        var offsetHours = 0L
        val entriesJson = periods.joinToString(",") { (hours, rainMm) ->
            val t = base.plusSeconds(offsetHours * 3600L).toString()
            offsetHours += hours
            val periodKey = when (hours) {
                1 -> "next_1_hours"
                6 -> "next_6_hours"
                else -> "next_12_hours"
            }
            """
            {
              "time": "$t",
              "data": {
                "instant": {
                  "details": {
                    "air_temperature": 25.0,
                    "relative_humidity": 65.0,
                    "wind_speed": 2.0,
                    "wind_from_direction": 120.0,
                    "wind_speed_of_gust": 4.0,
                    "cloud_area_fraction": 20.0
                  }
                },
                "$periodKey": {
                  "summary": { "symbol_code": "fair_day" },
                  "details": { "precipitation_amount": $rainMm }
                }
              }
            }
            """.trimIndent()
        }
        return metNoAdapter.fromJson(
            """
            {
              "properties": {
                "meta": { "updated_at": "$startIso" },
                "timeseries": [$entriesJson]
              }
            }
            """.trimIndent()
        )!!
    }
}
