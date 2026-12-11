package com.example.data.weather

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

data class ImdAlertsFetchOutcome(
    val status: ImdAuthorizationStatus,
    val alerts: List<ImdWeatherAlert> = emptyList(),
    val detailMessage: String = ""
)

sealed class MetNoFetchOutcome {
    data class Success(
        val dto: MetNoLocationForecastDto,
        val rawJson: String,
        val expiresAtMillis: Long,
        val lastModifiedHeader: String,
        val etagHeader: String
    ) : MetNoFetchOutcome()

    data class NotModified(
        val expiresAtMillis: Long,
        val lastModifiedHeader: String,
        val etagHeader: String
    ) : MetNoFetchOutcome()

    data class Error(
        val httpCode: Int?,
        val retryAfterSeconds: Long?,
        val message: String
    ) : MetNoFetchOutcome()
}

/**
 * Modular Weather Service abstraction supporting MET Norway Locationforecast 2.0 (primary for India),
 * optional authorized IMD alerts, and place lookup.
 */
interface WeatherService {
    val supportsMetNorway: Boolean get() = false

    suspend fun fetchMetNorwayForecast(
        latitude: Double,
        longitude: Double,
        ifModifiedSince: String = "",
        etag: String = ""
    ): MetNoFetchOutcome = MetNoFetchOutcome.Error(null, null, "MET Norway provider not enabled")

    suspend fun fetchForecast(latitude: Double, longitude: Double): Result<OpenMeteoForecastDto>
    suspend fun searchPlaces(query: String): Result<List<OpenMeteoGeocodingResultDto>>
    suspend fun fetchOfficialImdAlerts(district: String, state: String): ImdAlertsFetchOutcome
}

private interface OpenMeteoForecastApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String =
            "temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,rain,weather_code,cloud_cover,wind_speed_10m,wind_direction_10m,wind_gusts_10m,is_day",
        @Query("hourly") hourly: String =
            "temperature_2m,precipitation_probability,precipitation,weather_code,wind_speed_10m,wind_gusts_10m,soil_moisture_0_to_7cm",
        @Query("daily") daily: String =
            "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_sum,precipitation_probability_max,wind_speed_10m_max,wind_gusts_10m_max",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7
    ): OpenMeteoForecastDto
}

private interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json",
        @Query("countryCode") countryCode: String = "IN"
    ): OpenMeteoGeocodingDto
}

class RetrofitWeatherService(
    forecastBaseUrl: String = "https://api.open-meteo.com/",
    geocodingBaseUrl: String = "https://geocoding-api.open-meteo.com/",
    private val metNoBaseUrl: String = BuildConfig.WEATHER_PROXY_URL,
    private val weatherUserAgent: String = BuildConfig.WEATHER_USER_AGENT,
    private val imdEndpointUrl: String = BuildConfig.IMD_API_PROXY_URL,
    private val imdApiKey: String = BuildConfig.IMD_API_KEY,
    private val okHttpClient: OkHttpClient = defaultOkHttpClient(),
    private val moshi: Moshi = defaultMoshi(),
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) : WeatherService {

    override val supportsMetNorway: Boolean = true

    private val metNoAdapter by lazy { moshi.adapter(MetNoLocationForecastDto::class.java) }

    private val forecastApi: OpenMeteoForecastApi by lazy {
        Retrofit.Builder()
            .baseUrl(forecastBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoForecastApi::class.java)
    }

    private val geocodingApi: OpenMeteoGeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl(geocodingBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoGeocodingApi::class.java)
    }

    override suspend fun fetchMetNorwayForecast(
        latitude: Double,
        longitude: Double,
        ifModifiedSince: String,
        etag: String
    ): MetNoFetchOutcome {
        val validated = WeatherCoordinateValidator.validate(latitude, longitude)
        if (validated.isFailure) {
            return MetNoFetchOutcome.Error(
                httpCode = 400,
                retryAfterSeconds = null,
                message = validated.exceptionOrNull()?.message ?: "Invalid coordinates."
            )
        }
        val (validLat, validLon) = validated.getOrThrow()
        val latStr = WeatherCoordinateValidator.formatQueryCoord(validLat, 4)
        val lonStr = WeatherCoordinateValidator.formatQueryCoord(validLon, 4)
        val endpointUrl = buildMetNoUrl(latStr, lonStr)
        val ua = resolvedUserAgent()

        return withContext(Dispatchers.IO) {
            try {
                val reqBuilder = Request.Builder()
                    .url(endpointUrl)
                    .get()
                    .header("Accept", "application/json")
                    .header("User-Agent", ua)
                if (ifModifiedSince.isNotBlank()) {
                    reqBuilder.header("If-Modified-Since", ifModifiedSince.trim())
                }
                if (etag.isNotBlank()) {
                    reqBuilder.header("If-None-Match", etag.trim())
                }

                okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val now = clockMillis()
                    val expiresMillis = parseExpiresMillis(resp.header("Expires"), resp.header("Cache-Control"), now)
                    val lastModified = resp.header("Last-Modified").orEmpty()
                    val respEtag = resp.header("ETag").orEmpty()

                    when {
                        resp.code == 304 -> MetNoFetchOutcome.NotModified(
                            expiresAtMillis = expiresMillis,
                            lastModifiedHeader = lastModified.ifBlank { ifModifiedSince },
                            etagHeader = respEtag.ifBlank { etag }
                        )
                        resp.code == 429 || resp.code == 503 -> {
                            val retrySec = parseRetryAfterSeconds(resp.header("Retry-After"), now)
                            MetNoFetchOutcome.Error(
                                httpCode = resp.code,
                                retryAfterSeconds = retrySec,
                                message = "Weather rate limit (${resp.code}). Please wait before retrying."
                            )
                        }
                        !resp.isSuccessful -> {
                            MetNoFetchOutcome.Error(
                                httpCode = resp.code,
                                retryAfterSeconds = null,
                                message = "Weather provider returned HTTP ${resp.code}."
                            )
                        }
                        else -> {
                            val bodyStr = resp.body?.string().orEmpty()
                            if (bodyStr.isBlank()) {
                                return@withContext MetNoFetchOutcome.Error(
                                    httpCode = resp.code,
                                    retryAfterSeconds = null,
                                    message = "Empty response from weather provider."
                                )
                            }
                            val parsed = try {
                                metNoAdapter.fromJson(bodyStr)
                            } catch (e: Exception) {
                                return@withContext MetNoFetchOutcome.Error(
                                    httpCode = resp.code,
                                    retryAfterSeconds = null,
                                    message = "Malformed weather JSON: ${e.localizedMessage ?: "parse error"}"
                                )
                            }
                            if (parsed?.properties?.timeseries == null) {
                                return@withContext MetNoFetchOutcome.Error(
                                    httpCode = resp.code,
                                    retryAfterSeconds = null,
                                    message = "Missing forecast timeseries in weather payload."
                                )
                            }
                            MetNoFetchOutcome.Success(
                                dto = parsed,
                                rawJson = bodyStr,
                                expiresAtMillis = expiresMillis,
                                lastModifiedHeader = lastModified,
                                etagHeader = respEtag
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                MetNoFetchOutcome.Error(
                    httpCode = null,
                    retryAfterSeconds = null,
                    message = e.localizedMessage ?: "Unable to connect to weather provider."
                )
            }
        }
    }

    internal fun buildMetNoUrl(latStr: String, lonStr: String): String {
        val rawBase = metNoBaseUrl.trim().ifBlank { "https://api.met.no/" }
        val normalizedBase = if (rawBase.endsWith("/")) rawBase else "$rawBase/"
        return if (normalizedBase.contains("api.met.no", ignoreCase = true)) {
            "${normalizedBase}weatherapi/locationforecast/2.0/compact?lat=$latStr&lon=$lonStr"
        } else {
            "${normalizedBase}api/weather?lat=$latStr&lon=$lonStr"
        }
    }

    internal fun resolvedUserAgent(): String {
        val configured = weatherUserAgent.trim()
        return if (configured.isNotBlank() && configured.contains("KrishakSathi", ignoreCase = true)) {
            configured
        } else {
            "KrishakSathi/1.0 (https://krishaksathi.app; sarkarsuman94473@gmail.com)"
        }
    }

    private fun parseExpiresMillis(expiresHeader: String?, cacheControlHeader: String?, nowMillis: Long): Long {
        if (!expiresHeader.isNullOrBlank()) {
            try {
                val parsed = ZonedDateTime.parse(expiresHeader.trim(), DateTimeFormatter.RFC_1123_DATE_TIME)
                return parsed.toInstant().toEpochMilli()
            } catch (_: Exception) {
            }
        }
        if (!cacheControlHeader.isNullOrBlank()) {
            val maxAgeMatch = Regex("max-age=(\\d+)", RegexOption.IGNORE_CASE).find(cacheControlHeader)
            val secs = maxAgeMatch?.groupValues?.getOrNull(1)?.toLongOrNull()
            if (secs != null && secs > 0L) {
                return nowMillis + secs * 1000L
            }
        }
        return 0L
    }

    private fun parseRetryAfterSeconds(retryAfterHeader: String?, nowMillis: Long): Long {
        val clean = retryAfterHeader?.trim().orEmpty()
        if (clean.isBlank()) return 300L
        clean.toLongOrNull()?.let { secs ->
            return secs.coerceAtLeast(30L)
        }
        return try {
            val zdt = ZonedDateTime.parse(clean, DateTimeFormatter.RFC_1123_DATE_TIME)
            ((zdt.toInstant().toEpochMilli() - nowMillis) / 1000L).coerceAtLeast(30L)
        } catch (_: Exception) {
            300L
        }
    }

    override suspend fun fetchForecast(latitude: Double, longitude: Double): Result<OpenMeteoForecastDto> {
        return withContext(Dispatchers.IO) {
            try {
                val dto = forecastApi.getForecast(latitude = latitude, longitude = longitude)
                Result.success(dto)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    override suspend fun searchPlaces(query: String): Result<List<OpenMeteoGeocodingResultDto>> {
        val clean = query.trim()
        if (clean.length < 2) return Result.success(emptyList())
        return withContext(Dispatchers.IO) {
            try {
                val dto = geocodingApi.search(name = clean)
                Result.success(dto.results.orEmpty())
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    /**
     * Queries IMD's warning endpoint cleanly. If IMD responds with HTTP 401/403 (IP whitelisting
     * or institutional key required), returns UNAUTHORIZED_OR_WHITELIST_REQUIRED transparently
     * without ever inventing fake official warnings.
     */
    override suspend fun fetchOfficialImdAlerts(district: String, state: String): ImdAlertsFetchOutcome {
        val endpoint = imdEndpointUrl.trim()
        if (endpoint.isBlank() || !endpoint.startsWith("https://")) {
            return ImdAlertsFetchOutcome(
                status = ImdAuthorizationStatus.NOT_CONFIGURED,
                detailMessage = "IMD endpoint not configured; check mausam.imd.gov.in directly."
            )
        }
        return withContext(Dispatchers.IO) {
            try {
                val reqBuilder = Request.Builder()
                    .url(endpoint)
                    .get()
                    .header("Accept", "application/json")
                val cleanImdKey = imdApiKey.trim()
                if (cleanImdKey.isNotBlank() && cleanImdKey != "UNSET_CONFIGURE_IN_AI_STUDIO_SECRETS") {
                    reqBuilder.header("X-API-Key", cleanImdKey)
                }
                okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val bodyText = resp.body?.string().orEmpty()
                    if (resp.code == 401 || resp.code == 403) {
                        val serverReason = parseImdErrorReason(bodyText)
                        return@withContext ImdAlertsFetchOutcome(
                            status = ImdAuthorizationStatus.UNAUTHORIZED_OR_WHITELIST_REQUIRED,
                            detailMessage = if (serverReason.isNotBlank()) {
                                "IMD API HTTP ${resp.code}: $serverReason"
                            } else {
                                "IMD API HTTP ${resp.code}: IP whitelisting or authorized IMD credential required."
                            }
                        )
                    }
                    if (!resp.isSuccessful) {
                        return@withContext ImdAlertsFetchOutcome(
                            status = ImdAuthorizationStatus.NETWORK_ERROR,
                            detailMessage = "IMD API returned HTTP ${resp.code}."
                        )
                    }
                    val trimmed = bodyText.trim()
                    if (trimmed.startsWith("<")) {
                        return@withContext ImdAlertsFetchOutcome(
                            status = ImdAuthorizationStatus.UNAUTHORIZED_OR_WHITELIST_REQUIRED,
                            detailMessage = "IMD portal requires registered API credentials / token authorization."
                        )
                    }
                    val parsed = parseAuthorizedImdJson(trimmed, district, state)
                    ImdAlertsFetchOutcome(
                        status = ImdAuthorizationStatus.AUTHORIZED_AVAILABLE,
                        alerts = parsed,
                        detailMessage = if (parsed.isEmpty()) {
                            "Authorized IMD feed checked for $district: no active warning issued."
                        } else {
                            "Active IMD advisories retrieved for $district."
                        }
                    )
                }
            } catch (e: Exception) {
                ImdAlertsFetchOutcome(
                    status = ImdAuthorizationStatus.NETWORK_ERROR,
                    detailMessage = e.localizedMessage ?: "Unable to reach IMD service."
                )
            }
        }
    }

    internal fun parseAuthorizedImdJson(jsonText: String, district: String, state: String): List<ImdWeatherAlert> {
        if (jsonText.isBlank()) return emptyList()
        val items = mutableListOf<JSONObject>()
        val trimmed = jsonText.trim()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let(items::add)
            }
        } else if (trimmed.startsWith("{")) {
            val obj = JSONObject(trimmed)
            val arr = obj.optJSONArray("warnings") ?: obj.optJSONArray("data") ?: obj.optJSONArray("alerts")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let(items::add)
                }
            } else {
                items.add(obj)
            }
        }

        val targetDistrict = district.trim().lowercase()
        val targetState = state.trim().lowercase()
        return items.mapIndexedNotNull { idx, obj ->
            val areaDistrict = obj.optString("District", obj.optString("district", obj.optString("area", ""))).trim()
            val areaState = obj.optString("State", obj.optString("state", "")).trim()
            val areaMatches = areaDistrict.isBlank() ||
                areaDistrict.lowercase().contains(targetDistrict) ||
                targetDistrict.contains(areaDistrict.lowercase()) ||
                (targetState.isNotBlank() && areaState.lowercase().contains(targetState))
            if (!areaMatches) return@mapIndexedNotNull null

            val warningMsg = listOf(
                obj.optString("Day_1", ""),
                obj.optString("warning", ""),
                obj.optString("Warning", ""),
                obj.optString("message", ""),
                obj.optString("details", "")
            ).firstOrNull { it.isNotBlank() && !it.equals("No Warning", ignoreCase = true) }
                ?: return@mapIndexedNotNull null

            val colorCode = obj.optString("Color", obj.optString("severity", obj.optString("color", "YELLOW"))).uppercase()
            val severity = when {
                colorCode.contains("RED") || colorCode == "4" -> AlertSeverity.RED
                colorCode.contains("ORANGE") || colorCode == "3" -> AlertSeverity.ORANGE
                colorCode.contains("YELLOW") || colorCode == "2" -> AlertSeverity.YELLOW
                else -> AlertSeverity.WATCH
            }
            val category = obj.optString("category", obj.optString("Warning_type", "IMD Advisory")).ifBlank { "IMD Advisory" }
            val area = listOf(areaDistrict, areaState).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "$district, $state" }
            val issuedAt = obj.optString("Date", obj.optString("issuedAt", "")).ifBlank { "Official IMD Issue Time" }
            val validUntil = obj.optString("validUntil", obj.optString("valid_upto", "24h window"))

            ImdWeatherAlert(
                id = obj.optString("id", "imd_${district.lowercase()}_$idx"),
                title = category,
                category = category,
                severity = severity,
                area = area,
                issuedAt = issuedAt,
                validUntil = validUntil,
                sourceName = "India Meteorological Department (IMD)",
                details = warningMsg,
                isFromOfficialImd = true
            )
        }
    }

    private fun parseImdErrorReason(bodyText: String): String {
        return try {
            val obj = JSONObject(bodyText)
            obj.optString("message").ifBlank { obj.optString("error") }
        } catch (_: Exception) {
            bodyText.take(120).trim()
        }
    }

    companion object {
        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .retryOnConnectionFailure(false)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()

        fun defaultMoshi(): Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }
}
