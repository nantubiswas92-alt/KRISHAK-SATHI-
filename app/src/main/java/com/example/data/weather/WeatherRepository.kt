package com.example.data.weather

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.dao.WeatherDao
import com.example.data.local.entity.SavedFarmLocationEntity
import com.example.data.local.entity.WeatherCacheEntity
import com.example.data.model.AppLanguage
import com.example.data.model.WeatherContextSnapshot
import com.example.util.L10n
import com.example.util.NetworkConnectivityMonitor
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID

private const val WEATHER_REPO_TAG = "WeatherRepository"

/**
 * Coordinates MET Norway Locationforecast 2.0 (primary India forecast provider),
 * conditional caching (If-Modified-Since / ETag / 304 / Expires / 3h India minimum),
 * in-flight coalescing, Retry-After backoff, offline fallback, IST formatting,
 * and Grounded AI WeatherContextSnapshot assembly.
 */
class WeatherRepository(
    private val context: Context,
    private val weatherService: WeatherService = RetrofitWeatherService(),
    private val weatherDao: WeatherDao = AppDatabase.getInstance(context.applicationContext).weatherDao(),
    private val locationProvider: WeatherLocationProvider = WeatherLocationProvider(context.applicationContext),
    private val alertNotifier: WeatherAlertNotifier = WeatherAlertNotifier(context.applicationContext),
    private val moshi: Moshi = RetrofitWeatherService.defaultMoshi(),
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val isOnlineProvider: () -> Boolean = { NetworkConnectivityMonitor.isCurrentlyOnline() }
) {

    private val openMeteoAdapter = moshi.adapter(OpenMeteoForecastDto::class.java)
    private val metNoAdapter = moshi.adapter(MetNoLocationForecastDto::class.java)
    private val alertListType = Types.newParameterizedType(List::class.java, ImdWeatherAlert::class.java)
    private val alertsAdapter = moshi.adapter<List<ImdWeatherAlert>>(alertListType)

    private val coalesceMutex = Mutex()
    private val inFlightRequests = mutableMapOf<String, Deferred<WeatherSnapshot>>()
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun observeSavedLocations(userId: String): Flow<List<FarmLocation>> {
        val uid = effectiveUid(userId)
        return weatherDao.observeLocationsForUser(uid).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun getSavedLocationsSync(userId: String): List<FarmLocation> {
        val uid = effectiveUid(userId)
        return weatherDao.getLocationsForUserSync(uid).map { it.toDomain() }
    }

    /**
     * Ensures the user has a persisted farming location seeded from their Farmer Profile district/GPS
     * when none exist yet, without silently claiming a different city if GPS is denied.
     */
    suspend fun ensureDefaultLocation(userId: String, profileDistrictHint: String? = null): FarmLocation? {
        val uid = effectiveUid(userId)
        val existing = weatherDao.getLocationsForUserSync(uid)
        if (existing.isNotEmpty()) {
            return existing.firstOrNull { it.isDefault }?.toDomain() ?: existing.first().toDomain()
        }
        val hintMatch = profileDistrictHint?.takeIf { it.isNotBlank() }?.let { hint ->
            IndiaLocationCatalog.searchLocal(hint).firstOrNull()
        }
        if (hintMatch != null) {
            val seeded = IndiaLocationCatalog.toFarmLocation(hintMatch, uid, "${hintMatch.locality} Farm")
                .copy(isDefault = true, updatedAtMillis = nowProvider())
            saveFarmLocation(seeded, setAsDefault = true)
            return seeded
        }
        return null
    }

    suspend fun detectAndSaveCurrentGpsLocation(userId: String, labelOverride: String? = null): Result<FarmLocation> {
        val uid = effectiveUid(userId)
        val gpsResult = locationProvider.getCurrentGpsLocation()
        if (gpsResult.isFailure) {
            return Result.failure(gpsResult.exceptionOrNull() ?: IllegalStateException("Location unavailable"))
        }
        val resolved = gpsResult.getOrThrow()
        // Round shared device GPS coordinates to 2 decimal places by default
        val gpsLat = WeatherCoordinateValidator.roundGps2Decimals(resolved.latitude)
        val gpsLon = WeatherCoordinateValidator.roundGps2Decimals(resolved.longitude)
        val loc = FarmLocation(
            id = "gps_${uid.take(12)}_${String.format(Locale.US, "%.2f_%.2f", gpsLat, gpsLon)}",
            userId = uid,
            label = labelOverride?.takeIf { it.isNotBlank() }
                ?: if (resolved.resolvedFromDeviceGeocoder) resolved.locality else "Current Farm GPS",
            state = resolved.state,
            district = resolved.district,
            locality = resolved.locality,
            pinCode = resolved.pinCode,
            latitude = gpsLat,
            longitude = gpsLon,
            isDefault = true,
            sourceType = LocationSourceType.GPS,
            updatedAtMillis = nowProvider()
        )
        saveFarmLocation(loc, setAsDefault = true)
        return Result.success(loc)
    }

    suspend fun saveFarmLocation(location: FarmLocation, setAsDefault: Boolean = false): FarmLocation {
        val uid = effectiveUid(location.userId)
        val validated = WeatherCoordinateValidator.validate(location.latitude, location.longitude)
        val (normLat, normLon) = if (validated.isSuccess) {
            val pair = validated.getOrThrow()
            if (location.sourceType == LocationSourceType.GPS) {
                WeatherCoordinateValidator.roundGps2Decimals(pair.first) to
                    WeatherCoordinateValidator.roundGps2Decimals(pair.second)
            } else {
                pair
            }
        } else {
            location.latitude to location.longitude
        }
        val existingList = weatherDao.getLocationsForUserSync(uid)
        val shouldDefault = setAsDefault || location.isDefault || existingList.isEmpty()
        if (shouldDefault) {
            weatherDao.clearDefaultFlagForUser(uid)
        }
        val finalLoc = location.copy(
            id = location.id.ifBlank { "loc_${UUID.randomUUID().toString().take(10)}" },
            userId = uid,
            latitude = normLat,
            longitude = normLon,
            isDefault = shouldDefault,
            updatedAtMillis = nowProvider()
        )
        weatherDao.upsertLocation(finalLoc.toEntity())
        syncLocationToFirestore(finalLoc)
        return finalLoc
    }

    suspend fun setDefaultLocation(userId: String, locationId: String) {
        val uid = effectiveUid(userId)
        weatherDao.clearDefaultFlagForUser(uid)
        weatherDao.setDefaultLocationById(uid, locationId)
        val updated = weatherDao.getLocationsForUserSync(uid).firstOrNull { it.id == locationId }?.toDomain()
        if (updated != null) syncLocationToFirestore(updated)
    }

    suspend fun deleteFarmLocation(userId: String, locationId: String) {
        val uid = effectiveUid(userId)
        weatherDao.deleteLocation(uid, locationId)
        val remaining = weatherDao.getLocationsForUserSync(uid)
        if (remaining.isNotEmpty() && remaining.none { it.isDefault }) {
            weatherDao.setDefaultLocationById(uid, remaining.first().id)
        }
        deleteLocationFromFirestore(uid, locationId)
    }

    suspend fun searchPlaces(query: String): List<FarmLocation> {
        val clean = query.trim()
        if (clean.length < 2) return emptyList()

        // Local India States & UTs catalog + PIN match first (instant & offline-safe, starts with Siliguri)
        val localMatches = buildList {
            IndiaLocationCatalog.matchByPinPrefix(clean)?.let { add(it) }
            addAll(IndiaLocationCatalog.searchLocal(clean))
        }.distinctBy { it.id }

        val mappedLocal = localMatches.map { entry ->
            FarmLocation(
                id = "cat_${entry.id}",
                userId = "temp",
                label = entry.locality,
                state = entry.state,
                district = entry.district,
                locality = entry.locality,
                pinCode = if (clean.length == 6 && clean.all { it.isDigit() }) clean else "${entry.samplePinPrefix}001",
                latitude = WeatherCoordinateValidator.truncate4Decimals(entry.latitude),
                longitude = WeatherCoordinateValidator.truncate4Decimals(entry.longitude),
                sourceType = LocationSourceType.MANUAL_CATALOG
            )
        }

        // Optional remote Indian place lookup when online (coordinates truncated <= 4 decimals)
        val remoteResults = if (isOnlineProvider() && !clean.all { it.isDigit() }) {
            weatherService.searchPlaces(clean).getOrDefault(emptyList()).mapNotNull { r ->
                val valid = WeatherCoordinateValidator.validate(r.latitude, r.longitude).getOrNull()
                    ?: return@mapNotNull null
                FarmLocation(
                    id = "om_${r.id}",
                    userId = "temp",
                    label = r.name,
                    state = r.admin1?.takeIf { it.isNotBlank() } ?: "India",
                    district = r.admin2?.takeIf { it.isNotBlank() } ?: r.name,
                    locality = r.name,
                    pinCode = "",
                    latitude = valid.first,
                    longitude = valid.second,
                    sourceType = LocationSourceType.GEOCODED
                )
            }
        } else {
            emptyList()
        }

        return (mappedLocal + remoteResults).distinctBy {
            WeatherCoordinateValidator.coordinateKey(it.latitude, it.longitude)
        }
    }

    /**
     * Fetches weather for a given FarmLocation with:
     * - Coordinate validation & <=4 decimal truncation (2 decimals for GPS)
     * - In-flight coalescing per (provider, coordinateKey)
     * - Conditional HTTP caching (If-Modified-Since / ETag / 304)
     * - Upstream Expires + 3-hour minimum refresh interval for India coordinates
     * - Retry-After respect on HTTP 429 & zero retry storms on failures
     * - Cached fallback & elapsed-period filtering
     */
    suspend fun getWeatherForLocation(
        location: FarmLocation,
        language: AppLanguage = AppLanguage.ENGLISH,
        forceRefresh: Boolean = false
    ): WeatherSnapshot {
        val validated = WeatherCoordinateValidator.validate(location.latitude, location.longitude)
        if (validated.isFailure) {
            return buildUnavailableSnapshot(
                location = location,
                errorMessage = L10n.t("weather_error_invalid_coords", language)
            )
        }

        val (truncatedLat, truncatedLon) = validated.getOrThrow()
        val finalLat = if (location.sourceType == LocationSourceType.GPS) {
            WeatherCoordinateValidator.roundGps2Decimals(truncatedLat)
        } else {
            truncatedLat
        }
        val finalLon = if (location.sourceType == LocationSourceType.GPS) {
            WeatherCoordinateValidator.roundGps2Decimals(truncatedLon)
        } else {
            truncatedLon
        }
        val normalizedLoc = location.copy(latitude = finalLat, longitude = finalLon)
        val provider = if (weatherService.supportsMetNorway) PROVIDER_MET_NORWAY else PROVIDER_OPEN_METEO
        val coordKey = WeatherCoordinateValidator.coordinateKey(finalLat, finalLon)
        val cacheKey = "${provider}_$coordKey"

        // Coalesce concurrent identical coordinate refreshes
        val deferred = coalesceMutex.withLock {
            val existingFlight = inFlightRequests[cacheKey]
            if (existingFlight != null && existingFlight.isActive) {
                existingFlight
            } else {
                val created = repoScope.async {
                    try {
                        executeWeatherFetch(
                            location = normalizedLoc,
                            provider = provider,
                            coordKey = coordKey,
                            cacheKey = cacheKey,
                            language = language,
                            forceRefresh = forceRefresh
                        )
                    } finally {
                        coalesceMutex.withLock {
                            if (inFlightRequests[cacheKey] === this@async) {
                                inFlightRequests.remove(cacheKey)
                            }
                        }
                    }
                }
                inFlightRequests[cacheKey] = created
                created
            }
        }
        return deferred.await()
    }

    private suspend fun executeWeatherFetch(
        location: FarmLocation,
        provider: String,
        coordKey: String,
        cacheKey: String,
        language: AppLanguage,
        forceRefresh: Boolean
    ): WeatherSnapshot {
        val now = nowProvider()
        val minRefreshMs = WeatherCoordinateValidator.minRefreshIntervalMillis(location.latitude, location.longitude)
        val cached = weatherDao.getCachedWeather(cacheKey)
            ?: weatherDao.getCachedWeatherByProviderCoord(provider, coordKey)

        val effectiveFreshUntil = if (cached != null) {
            maxOf(cached.expiresAtMillis, cached.fetchedAtMillis + minRefreshMs)
        } else 0L

        if (cached != null) {
            val withinFreshWindow = now < effectiveFreshUntil
            if (withinFreshWindow) {
                val decoded = decodeCachedSnapshot(cached, location, WeatherFreshnessState.CACHED_FRESH, language, now)
                if (decoded.hasUsableData()) {
                    return decoded
                }
            }

            // Respect upstream Retry-After window (e.g. after 429) without hammering provider
            if (cached.retryAfterUntilMillis > now) {
                val backoffDecoded = decodeCachedSnapshot(
                    cached = cached,
                    location = location,
                    freshness = if (now < effectiveFreshUntil) WeatherFreshnessState.CACHED_FRESH else WeatherFreshnessState.CACHED_STALE,
                    language = language,
                    nowMillis = now
                )
                val waitMins = (((cached.retryAfterUntilMillis - now) / 60_000L) + 1L).coerceAtLeast(1L)
                val msg = L10n.format("weather_error_rate_limit", language, waitMins.toInt())
                return if (backoffDecoded.hasUsableData()) {
                    backoffDecoded.copy(errorMessage = msg)
                } else {
                    buildUnavailableSnapshot(location, msg)
                }
            }
        }

        if (!isOnlineProvider()) {
            if (cached != null) {
                val decoded = decodeCachedSnapshot(
                    cached = cached,
                    location = location,
                    freshness = if (now < effectiveFreshUntil) WeatherFreshnessState.CACHED_FRESH else WeatherFreshnessState.CACHED_STALE,
                    language = language,
                    nowMillis = now
                )
                return if (decoded.hasUsableData()) {
                    decoded.copy(errorMessage = L10n.t("weather_error_offline_cached", language))
                } else {
                    buildUnavailableSnapshot(location, L10n.t("weather_error_unavailable_body", language))
                }
            }
            return buildUnavailableSnapshot(location, L10n.t("weather_error_unavailable_body", language))
        }

        return if (provider == PROVIDER_MET_NORWAY) {
            fetchWithMetNorway(location, provider, coordKey, cacheKey, cached, effectiveFreshUntil, minRefreshMs, language, now)
        } else {
            fetchWithLegacyOpenMeteo(location, provider, coordKey, cacheKey, cached, language, now)
        }
    }

    private suspend fun fetchWithMetNorway(
        location: FarmLocation,
        provider: String,
        coordKey: String,
        cacheKey: String,
        cached: WeatherCacheEntity?,
        effectiveFreshUntil: Long,
        minRefreshMs: Long,
        language: AppLanguage,
        now: Long
    ): WeatherSnapshot {
        val outcome = weatherService.fetchMetNorwayForecast(
            latitude = location.latitude,
            longitude = location.longitude,
            ifModifiedSince = cached?.lastModifiedHeader.orEmpty(),
            etag = cached?.etagHeader.orEmpty()
        )

        when (outcome) {
            is MetNoFetchOutcome.Success -> {
                val imdOutcome = weatherService.fetchOfficialImdAlerts(location.district, location.state)
                val alertsJson = alertsAdapter.toJson(imdOutcome.alerts)
                val nextExpires = maxOf(outcome.expiresAtMillis, now + minRefreshMs)
                val snapshot = MetNoForecastMapper.toSnapshot(
                    location = location,
                    dto = outcome.dto,
                    alerts = imdOutcome.alerts,
                    imdStatus = imdOutcome.status,
                    imdStatusDetail = imdOutcome.detailMessage,
                    fetchedAtMillis = now,
                    nowMillis = now,
                    freshness = WeatherFreshnessState.LIVE,
                    errorMessage = null
                )

                val entity = WeatherCacheEntity(
                    cacheKey = cacheKey,
                    provider = provider,
                    coordinateKey = coordKey,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    forecastJson = outcome.rawJson,
                    imdAlertsJson = alertsJson,
                    imdStatusName = imdOutcome.status.name,
                    imdStatusDetail = imdOutcome.detailMessage,
                    sourceName = MetNoForecastMapper.PRIMARY_SOURCE_NAME,
                    providerTimestampIso = snapshot.providerTimestampIso,
                    forecastValidUntilIso = snapshot.forecastValidUntilIso,
                    fetchedAtMillis = now,
                    expiresAtMillis = nextExpires,
                    lastModifiedHeader = outcome.lastModifiedHeader,
                    etagHeader = outcome.etagHeader,
                    retryAfterUntilMillis = 0L
                )
                weatherDao.upsertCachedWeather(entity)
                alertNotifier.notifySevereConditionsIfOptedIn(snapshot, language)
                return snapshot
            }

            is MetNoFetchOutcome.NotModified -> {
                val nextExpires = maxOf(outcome.expiresAtMillis, now + minRefreshMs)
                if (cached != null) {
                    weatherDao.updateCacheMetadataOn304(
                        cacheKey = cached.cacheKey,
                        fetchedAtMillis = now,
                        expiresAtMillis = nextExpires,
                        lastModifiedHeader = outcome.lastModifiedHeader,
                        etagHeader = outcome.etagHeader,
                        retryAfterUntilMillis = 0L
                    )
                    val refreshedCache = cached.copy(
                        fetchedAtMillis = now,
                        expiresAtMillis = nextExpires,
                        lastModifiedHeader = outcome.lastModifiedHeader,
                        etagHeader = outcome.etagHeader,
                        retryAfterUntilMillis = 0L
                    )
                    val decoded = decodeCachedSnapshot(
                        cached = refreshedCache,
                        location = location,
                        freshness = WeatherFreshnessState.CACHED_FRESH,
                        language = language,
                        nowMillis = now
                    )
                    if (decoded.hasUsableData()) return decoded
                }
                return buildUnavailableSnapshot(location, L10n.t("weather_error_unavailable_body", language))
            }

            is MetNoFetchOutcome.Error -> {
                val retryUntil = outcome.retryAfterSeconds?.let { now + it * 1000L } ?: 0L
                if (cached != null && retryUntil > 0L) {
                    weatherDao.updateRetryAfter(cached.cacheKey, retryUntil)
                }
                val friendlyMsg = if (outcome.httpCode == 429) {
                    val waitMins = ((outcome.retryAfterSeconds ?: 300L) / 60L).coerceAtLeast(1L)
                    L10n.format("weather_error_rate_limit", language, waitMins.toInt())
                } else {
                    outcome.message.ifBlank { L10n.t("weather_error_unavailable_body", language) }
                }

                if (cached != null) {
                    val state = if (now < effectiveFreshUntil) {
                        WeatherFreshnessState.CACHED_FRESH
                    } else {
                        WeatherFreshnessState.CACHED_STALE
                    }
                    val decoded = decodeCachedSnapshot(cached, location, state, language, now)
                    if (decoded.hasUsableData()) {
                        return decoded.copy(errorMessage = friendlyMsg)
                    }
                }
                return buildUnavailableSnapshot(location, friendlyMsg)
            }
        }
    }

    private suspend fun fetchWithLegacyOpenMeteo(
        location: FarmLocation,
        provider: String,
        coordKey: String,
        cacheKey: String,
        cached: WeatherCacheEntity?,
        language: AppLanguage,
        now: Long
    ): WeatherSnapshot {
        val forecastResult = weatherService.fetchForecast(location.latitude, location.longitude)
        if (forecastResult.isSuccess) {
            val dto = forecastResult.getOrThrow()
            val imdOutcome = weatherService.fetchOfficialImdAlerts(location.district, location.state)
            val json = openMeteoAdapter.toJson(dto)
            val alertsJson = alertsAdapter.toJson(imdOutcome.alerts)
            val providerTime = dto.current?.time?.takeIf { it.isNotBlank() }
                ?: dto.hourly?.time?.firstOrNull().orEmpty()
            val validUntil = dto.daily?.time?.lastOrNull()?.let { "${it}T23:59" } ?: ""
            val minRefreshMs = WeatherCoordinateValidator.minRefreshIntervalMillis(location.latitude, location.longitude)

            val cacheEntity = WeatherCacheEntity(
                cacheKey = cacheKey,
                provider = provider,
                coordinateKey = coordKey,
                latitude = location.latitude,
                longitude = location.longitude,
                forecastJson = json,
                imdAlertsJson = alertsJson,
                imdStatusName = imdOutcome.status.name,
                imdStatusDetail = imdOutcome.detailMessage,
                sourceName = LEGACY_SOURCE_NAME,
                providerTimestampIso = providerTime,
                forecastValidUntilIso = validUntil,
                fetchedAtMillis = now,
                expiresAtMillis = now + minRefreshMs
            )
            weatherDao.upsertCachedWeather(cacheEntity)

            val snapshot = buildSnapshotFromOpenMeteoDto(
                location = location,
                dto = dto,
                alerts = imdOutcome.alerts,
                imdStatus = imdOutcome.status,
                imdStatusDetail = imdOutcome.detailMessage,
                fetchedAtMillis = now,
                providerTimestampIso = providerTime,
                forecastValidUntilIso = validUntil,
                freshness = WeatherFreshnessState.LIVE,
                errorMessage = null
            )
            alertNotifier.notifySevereConditionsIfOptedIn(snapshot, language)
            return snapshot
        }

        val failureMsg = forecastResult.exceptionOrNull()?.localizedMessage
            ?: L10n.t("weather_error_unavailable_body", language)
        if (cached != null) {
            val decoded = decodeCachedSnapshot(cached, location, WeatherFreshnessState.CACHED_STALE, language, now)
            if (decoded.hasUsableData()) return decoded.copy(errorMessage = failureMsg)
        }
        return buildUnavailableSnapshot(location, failureMsg)
    }

    /**
     * Retrieves most recent cached or live snapshot for the Home weather card & AI Assistant
     * without making excessive network calls or inventing fake numbers when unavailable.
     */
    suspend fun getQuickContextSnapshot(
        userId: String,
        language: AppLanguage,
        profileDistrictHint: String? = null,
        refreshIfMissing: Boolean = true
    ): WeatherContextSnapshot? {
        val location = ensureDefaultLocation(userId, profileDistrictHint)
        val now = nowProvider()
        if (location != null) {
            val provider = if (weatherService.supportsMetNorway) PROVIDER_MET_NORWAY else PROVIDER_OPEN_METEO
            val coordKey = WeatherCoordinateValidator.coordinateKey(location.latitude, location.longitude)
            val cacheKey = "${provider}_$coordKey"
            val cached = weatherDao.getCachedWeather(cacheKey)
                ?: weatherDao.getCachedWeatherByProviderCoord(provider, coordKey)
            val minRefreshMs = WeatherCoordinateValidator.minRefreshIntervalMillis(location.latitude, location.longitude)
            val snapshot = when {
                cached != null && now < maxOf(cached.expiresAtMillis, cached.fetchedAtMillis + minRefreshMs) ->
                    decodeCachedSnapshot(cached, location, WeatherFreshnessState.CACHED_FRESH, language, now)
                refreshIfMissing && isOnlineProvider() ->
                    withTimeoutOrNull(4_500L) {
                        getWeatherForLocation(location, language, forceRefresh = false)
                    } ?: cached?.let { decodeCachedSnapshot(it, location, WeatherFreshnessState.CACHED_STALE, language, now) }
                cached != null ->
                    decodeCachedSnapshot(cached, location, WeatherFreshnessState.CACHED_STALE, language, now)
                else -> null
            }
            if (snapshot != null && snapshot.hasUsableData()) {
                return toWeatherContextSnapshot(snapshot, language)
            }
        } else {
            val recent = weatherDao.getMostRecentCachedWeather()
            if (recent != null) {
                val fallbackLoc = IndiaLocationCatalog.findNearestCatalogEntry(recent.latitude, recent.longitude)
                    .let { IndiaLocationCatalog.toFarmLocation(it, effectiveUid(userId), it.locality) }
                val snap = decodeCachedSnapshot(recent, fallbackLoc, WeatherFreshnessState.CACHED_STALE, language, now)
                if (snap.hasUsableData()) return toWeatherContextSnapshot(snap, language)
            }
        }
        return null
    }

    fun toWeatherContextSnapshot(snapshot: WeatherSnapshot, language: AppLanguage): WeatherContextSnapshot {
        val unavailable = L10n.t("weather_value_unavailable", language)
        val cur = snapshot.current
        val today = snapshot.daily.firstOrNull()
        val region = snapshot.location.displayTitle()
        val condition = cur?.let { WmoWeatherMapper.getConditionLabel(it.weatherCode, language) } ?: unavailable
        val tempStr = if (cur != null && today?.tempMaxC != null && today.tempMinC != null) {
            "${cur.tempC.toInt()}°C (Max ${today.tempMaxC.toInt()}°C / Min ${today.tempMinC.toInt()}°C)"
        } else if (cur != null) {
            "${cur.tempC.toInt()}°C"
        } else unavailable

        val precipDisplay = cur?.precipitationMm?.let { mm ->
            val pHours = cur.precipPeriodHours
            val periodText = if (pHours != null) {
                " (${L10n.format("weather_precip_next_hours", language, pHours)})"
            } else ""
            "${String.format(Locale.US, "%.1f", mm)} mm$periodText"
        } ?: today?.precipitationSumMm?.let { sumMm ->
            "${String.format(Locale.US, "%.1f", sumMm)} mm (${L10n.t("weather_today", language)})"
        } ?: unavailable

        val rainStr = if (cur?.rainProbabilityPct != null) {
            "${cur.rainProbabilityPct}% • $precipDisplay"
        } else {
            precipDisplay
        }

        val windDir = cur?.windDirectionDeg?.let { WmoWeatherMapper.getWindCompassLabel(it, language) }.orEmpty()
        val windStr = if (cur?.windSpeedKmh != null) {
            "${cur.windSpeedKmh.toInt()} km/h${if (windDir.isNotBlank()) " $windDir" else ""}"
        } else unavailable

        val advisories = SmartFarmingWeatherAdvisor.generateAdvisories(
            snapshot = snapshot,
            cropName = "",
            cropStage = CropStageOption.VEGETATIVE,
            soilType = snapshot.location.soilType,
            irrigationMethod = snapshot.location.irrigationMethod,
            language = language
        )
        val fieldSummary = advisories
            .filter { it.domain == WeatherOperationDomain.IRRIGATION || it.domain == WeatherOperationDomain.HARVESTING }
            .joinToString(" | ") { it.headline }

        val formattedTime = formatTimestamp(snapshot.fetchedAtMillis)
        val imdNote = if (snapshot.officialAlerts.isNotEmpty()) {
            snapshot.officialAlerts.joinToString("; ") { "${it.severity}: ${it.title} (${it.area})" }
        } else {
            snapshot.imdStatusDetail
        }
        return WeatherContextSnapshot(
            regionLabel = region,
            observedCondition = condition,
            tempSummary = tempStr,
            rainProbability = rainStr,
            humidity = cur?.humidityPct?.let { "$it%" } ?: unavailable,
            windSpeed = windStr,
            advisorySummary = fieldSummary,
            isLiveTelemetry = snapshot.freshness == WeatherFreshnessState.LIVE || snapshot.freshness == WeatherFreshnessState.CACHED_FRESH,
            sourceName = snapshot.sourceName,
            fetchedAtDisplay = formattedTime,
            forecastValidTime = snapshot.forecastValidUntilIso,
            isStaleCache = snapshot.freshness == WeatherFreshnessState.CACHED_STALE,
            windGustsSummary = cur?.windGustsKmh?.let { "${it.toInt()} km/h" } ?: unavailable,
            soilMoistureModelNote = cur?.modelSoilMoistureM3PerM3?.let {
                "Model Estimate ${String.format(Locale.US, "%.2f", it)} m³/m³ (non-sensor)"
            }.orEmpty(),
            imdAlertSummary = imdNote
        )
    }

    private fun decodeCachedSnapshot(
        cached: WeatherCacheEntity,
        location: FarmLocation,
        freshness: WeatherFreshnessState,
        language: AppLanguage,
        nowMillis: Long
    ): WeatherSnapshot {
        val alerts = try {
            alertsAdapter.fromJson(cached.imdAlertsJson).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        val imdStatus = runCatching { ImdAuthorizationStatus.valueOf(cached.imdStatusName) }
            .getOrDefault(ImdAuthorizationStatus.NOT_CONFIGURED)

        if (cached.provider == PROVIDER_MET_NORWAY || cached.forecastJson.contains("\"timeseries\"")) {
            val metDto = try {
                metNoAdapter.fromJson(cached.forecastJson) ?: MetNoLocationForecastDto()
            } catch (_: Exception) {
                MetNoLocationForecastDto()
            }
            return MetNoForecastMapper.toSnapshot(
                location = location,
                dto = metDto,
                alerts = alerts,
                imdStatus = imdStatus,
                imdStatusDetail = cached.imdStatusDetail,
                fetchedAtMillis = cached.fetchedAtMillis,
                nowMillis = nowMillis,
                freshness = freshness,
                errorMessage = null
            )
        }

        val dto = try {
            openMeteoAdapter.fromJson(cached.forecastJson) ?: OpenMeteoForecastDto()
        } catch (_: Exception) {
            OpenMeteoForecastDto()
        }
        return buildSnapshotFromOpenMeteoDto(
            location = location,
            dto = dto,
            alerts = alerts,
            imdStatus = imdStatus,
            imdStatusDetail = cached.imdStatusDetail,
            fetchedAtMillis = cached.fetchedAtMillis,
            providerTimestampIso = cached.providerTimestampIso,
            forecastValidUntilIso = cached.forecastValidUntilIso,
            freshness = freshness,
            errorMessage = null
        )
    }

    private fun buildSnapshotFromOpenMeteoDto(
        location: FarmLocation,
        dto: OpenMeteoForecastDto,
        alerts: List<ImdWeatherAlert>,
        imdStatus: ImdAuthorizationStatus,
        imdStatusDetail: String,
        fetchedAtMillis: Long,
        providerTimestampIso: String,
        forecastValidUntilIso: String,
        freshness: WeatherFreshnessState,
        errorMessage: String?
    ): WeatherSnapshot {
        val hourlyDto = dto.hourly
        val currentDto = dto.current
        val dailyDto = dto.daily

        val hourlyList = mutableListOf<HourlyForecastPoint>()
        if (hourlyDto != null) {
            val currentHourPrefix = currentDto?.time?.take(13)
            val startIndex = if (!currentHourPrefix.isNullOrBlank()) {
                hourlyDto.time.indexOfFirst { it.startsWith(currentHourPrefix) }.coerceAtLeast(0)
            } else 0
            val endIndex = (startIndex + 24).coerceAtMost(hourlyDto.time.size)
            for (i in startIndex until endIndex) {
                val iso = hourlyDto.time.getOrNull(i).orEmpty()
                val label = if (iso.length >= 16) iso.substring(11, 16) else iso
                hourlyList.add(
                    HourlyForecastPoint(
                        timeIso = iso,
                        hourLabel = label,
                        tempC = hourlyDto.temperature2m.getOrNull(i),
                        rainProbabilityPct = hourlyDto.precipitationProbability.getOrNull(i),
                        precipitationMm = hourlyDto.precipitation.getOrNull(i),
                        weatherCode = hourlyDto.weatherCode.getOrNull(i) ?: 0,
                        windSpeedKmh = hourlyDto.windSpeed10m.getOrNull(i),
                        windGustsKmh = hourlyDto.windGusts10m.getOrNull(i),
                        soilMoistureModelEst = hourlyDto.soilMoisture0To7cm.getOrNull(i),
                        precipPeriodHours = if (hourlyDto.precipitation.getOrNull(i) != null) 1 else null
                    )
                )
            }
        }

        val dailyList = mutableListOf<DailyForecastPoint>()
        if (dailyDto != null) {
            for (i in dailyDto.time.indices) {
                dailyList.add(
                    DailyForecastPoint(
                        dateIso = dailyDto.time.getOrNull(i).orEmpty(),
                        weatherCode = dailyDto.weatherCode.getOrNull(i) ?: 0,
                        tempMaxC = dailyDto.temperature2mMax.getOrNull(i),
                        tempMinC = dailyDto.temperature2mMin.getOrNull(i),
                        sunriseIso = dailyDto.sunrise.getOrNull(i).orEmpty(),
                        sunsetIso = dailyDto.sunset.getOrNull(i).orEmpty(),
                        precipitationSumMm = dailyDto.precipitationSum.getOrNull(i),
                        rainProbabilityMaxPct = dailyDto.precipitationProbabilityMax.getOrNull(i),
                        windSpeedMaxKmh = dailyDto.windSpeed10mMax.getOrNull(i),
                        windGustsMaxKmh = dailyDto.windGusts10mMax.getOrNull(i)
                    )
                )
            }
        }

        val today = dailyList.firstOrNull()
        val nearestHour = hourlyList.firstOrNull()
        val current = currentDto?.let { c ->
            CurrentWeatherConditions(
                tempC = c.temperature2m,
                feelsLikeC = c.apparentTemperature,
                humidityPct = c.relativeHumidity2m,
                precipitationMm = c.precipitation,
                rainMm = c.rain,
                rainProbabilityPct = nearestHour?.rainProbabilityPct ?: today?.rainProbabilityMaxPct,
                weatherCode = c.weatherCode,
                cloudCoverPct = c.cloudCover,
                windSpeedKmh = c.windSpeed10m,
                windDirectionDeg = c.windDirection10m,
                windGustsKmh = c.windGusts10m,
                isDay = c.isDay == 1,
                sunriseIso = today?.sunriseIso.orEmpty(),
                sunsetIso = today?.sunsetIso.orEmpty(),
                observationTimeIso = c.time,
                modelSoilMoistureM3PerM3 = nearestHour?.soilMoistureModelEst,
                precipPeriodHours = 1,
                tempAvailable = true,
                feelsLikeAvailable = true
            )
        }

        val periods24h = hourlyList.take(24).map { h ->
            FieldWorkPeriodItem(
                timeIso = h.timeIso,
                istRangeLabel = "${h.hourLabel} IST",
                periodHours = h.precipPeriodHours ?: 1,
                tempC = h.tempC,
                precipitationMm = h.precipitationMm,
                windSpeedKmh = h.windSpeedKmh,
                windDirectionDeg = h.windDirectionDeg,
                humidityPct = h.humidityPct,
                weatherCode = h.weatherCode
            )
        }
        val fwSummary = FieldWork24hSummary(
            periods = periods24h,
            maxWindKmh = periods24h.mapNotNull { it.windSpeedKmh }.maxOrNull(),
            totalRain24hMm = if (periods24h.isNotEmpty() && periods24h.all { it.precipitationMm != null }) {
                periods24h.mapNotNull { it.precipitationMm }.sum()
            } else null,
            isStale = freshness == WeatherFreshnessState.CACHED_STALE || freshness == WeatherFreshnessState.UNAVAILABLE,
            hasMissingData = periods24h.isEmpty() || periods24h.any { !it.hasCompleteRainAndWind() },
            isTooCoarse = periods24h.any { (it.periodHours ?: 99) > 6 },
            disabledReason = when {
                freshness == WeatherFreshnessState.CACHED_STALE -> FieldWorkDisabledReason.STALE_CACHE
                periods24h.isEmpty() || periods24h.any { !it.hasCompleteRainAndWind() } -> FieldWorkDisabledReason.MISSING_DATA
                periods24h.any { (it.periodHours ?: 99) > 6 } -> FieldWorkDisabledReason.TOO_COARSE
                else -> null
            }
        )

        return WeatherSnapshot(
            location = location,
            current = current,
            hourly = hourlyList,
            daily = dailyList,
            officialAlerts = alerts,
            imdStatus = imdStatus,
            imdStatusDetail = imdStatusDetail,
            sourceName = LEGACY_SOURCE_NAME,
            attributionText = MetNoForecastMapper.MET_NO_ATTRIBUTION,
            fetchedAtMillis = fetchedAtMillis,
            providerTimestampIso = providerTimestampIso,
            forecastValidUntilIso = forecastValidUntilIso,
            freshness = freshness,
            errorMessage = errorMessage,
            fieldWork24h = fwSummary,
            isModelForecast = true
        )
    }

    private fun buildUnavailableSnapshot(location: FarmLocation, errorMessage: String): WeatherSnapshot = WeatherSnapshot(
        location = location,
        current = null,
        hourly = emptyList(),
        daily = emptyList(),
        officialAlerts = emptyList(),
        imdStatus = ImdAuthorizationStatus.NOT_CONFIGURED,
        imdStatusDetail = "",
        sourceName = MetNoForecastMapper.PRIMARY_SOURCE_NAME,
        attributionText = MetNoForecastMapper.MET_NO_ATTRIBUTION,
        fetchedAtMillis = 0L,
        providerTimestampIso = "",
        forecastValidUntilIso = "",
        freshness = WeatherFreshnessState.UNAVAILABLE,
        errorMessage = errorMessage,
        fieldWork24h = FieldWork24hSummary(
            periods = emptyList(),
            maxWindKmh = null,
            totalRain24hMm = null,
            isStale = true,
            hasMissingData = true,
            isTooCoarse = true,
            disabledReason = FieldWorkDisabledReason.MISSING_DATA
        ),
        isModelForecast = true
    )

    private suspend fun syncLocationToFirestore(location: FarmLocation) {
        val activeUid = try {
            Firebase.auth.currentUser?.uid
        } catch (_: Exception) {
            null
        }
        if (activeUid.isNullOrBlank() || activeUid != location.userId) return
        withContext(Dispatchers.IO) {
            withTimeoutOrNull(3_000L) {
                try {
                    val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                    val payload = hashMapOf(
                        "userId" to location.userId,
                        "label" to location.label,
                        "state" to location.state,
                        "district" to location.district,
                        "locality" to location.locality,
                        "pinCode" to location.pinCode,
                        "latitude" to location.latitude,
                        "longitude" to location.longitude,
                        "isDefault" to location.isDefault,
                        "soilType" to location.soilType.code,
                        "irrigationMethod" to location.irrigationMethod.code,
                        "alertsOptIn" to location.alertsOptIn,
                        "sourceType" to location.sourceType.wireValue,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    db.collection("farm_locations").document(location.id).set(payload).await()
                    val savedLocPayload = hashMapOf(
                        "label" to location.label,
                        "state" to location.state,
                        "district" to location.district,
                        "locality" to location.locality,
                        "pinCode" to location.pinCode,
                        "latitude" to location.latitude,
                        "longitude" to location.longitude,
                        "isDefault" to location.isDefault,
                        "sourceType" to location.sourceType.wireValue,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    db.collection("users").document(activeUid)
                        .collection("savedLocations").document(location.id)
                        .set(savedLocPayload)
                        .await()
                } catch (e: Exception) {
                    Log.w(WEATHER_REPO_TAG, "Skipping remote farm_location sync: ${e.message}")
                }
            }
        }
    }

    private suspend fun deleteLocationFromFirestore(userId: String, locationId: String) {
        val activeUid = try {
            Firebase.auth.currentUser?.uid
        } catch (_: Exception) {
            null
        }
        if (activeUid.isNullOrBlank() || activeUid != userId) return
        withContext(Dispatchers.IO) {
            withTimeoutOrNull(2_500L) {
                try {
                    val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                    db.collection("farm_locations").document(locationId).delete().await()
                    db.collection("users").document(activeUid)
                        .collection("savedLocations").document(locationId)
                        .delete()
                        .await()
                } catch (e: Exception) {
                    Log.w(WEATHER_REPO_TAG, "Skipping remote farm_location delete: ${e.message}")
                }
            }
        }
    }

    private fun effectiveUid(userId: String): String = userId.ifBlank { "guest" }

    private fun SavedFarmLocationEntity.toDomain(): FarmLocation = FarmLocation(
        id = id,
        userId = userId,
        label = label,
        state = state,
        district = district,
        locality = locality,
        pinCode = pinCode,
        latitude = latitude,
        longitude = longitude,
        isDefault = isDefault,
        soilType = SoilTypeOption.entries.firstOrNull { it.code == soilTypeCode } ?: SoilTypeOption.LOAM,
        irrigationMethod = IrrigationMethodOption.entries.firstOrNull { it.code == irrigationMethodCode }
            ?: IrrigationMethodOption.RAINFED,
        alertsOptIn = alertsOptIn,
        sourceType = LocationSourceType.entries.firstOrNull { it.wireValue == sourceType }
            ?: LocationSourceType.MANUAL_CATALOG,
        updatedAtMillis = updatedAtMillis
    )

    private fun FarmLocation.toEntity(): SavedFarmLocationEntity = SavedFarmLocationEntity(
        id = id,
        userId = userId,
        label = label,
        state = state,
        district = district,
        locality = locality,
        pinCode = pinCode,
        latitude = latitude,
        longitude = longitude,
        isDefault = isDefault,
        soilTypeCode = soilType.code,
        irrigationMethodCode = irrigationMethod.code,
        alertsOptIn = alertsOptIn,
        sourceType = sourceType.wireValue,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        const val PROVIDER_MET_NORWAY = "MET_NORWAY"
        const val PROVIDER_OPEN_METEO = "OPEN_METEO"
        const val LEGACY_SOURCE_NAME = "Open-Meteo Forecast API"
        const val PRIMARY_SOURCE_NAME = MetNoForecastMapper.PRIMARY_SOURCE_NAME
        const val CACHE_FRESH_TTL_MILLIS = 3 * 60 * 60 * 1000L
        const val CACHE_STALE_WARN_MILLIS = 6 * 60 * 60 * 1000L

        fun formatTimestamp(millis: Long): String = MetNoForecastMapper.formatIstTimestamp(millis)
    }
}
