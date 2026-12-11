package com.example.data.weather

import android.content.Context
import android.content.SharedPreferences
import com.example.util.NetworkConnectivityMonitor
import com.squareup.moshi.Moshi

/**
 * Coordinates RainViewer radar frame metadata fetching, SharedPreferences caching,
 * API rate-limit cooldown, and transparent offline/stale fallback.
 * Never invents or hardcodes historical frame IDs when the API is unavailable.
 */
class WeatherRadarRepository(
    context: Context,
    private val radarService: WeatherRadarService = RainViewerRadarService(),
    private val moshi: Moshi = RetrofitWeatherService.defaultMoshi(),
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val isOnlineProvider: () -> Boolean = { NetworkConnectivityMonitor.isCurrentlyOnline() }
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(RADAR_PREF_NAME, Context.MODE_PRIVATE)
    private val dtoAdapter = moshi.adapter(RainViewerWeatherMapsDto::class.java)

    suspend fun getRadarMetadata(forceRefresh: Boolean = false): RadarMetadataSnapshot {
        val now = nowProvider()
        val cachedJson = prefs.getString(KEY_RADAR_JSON, null)
        val cachedAt = prefs.getLong(KEY_RADAR_FETCHED_AT, 0L)
        val cachedDto = cachedJson?.let { runCatching { dtoAdapter.fromJson(it) }.getOrNull() }

        if (cachedDto != null && cachedAt > 0L) {
            val ageMillis = (now - cachedAt).coerceAtLeast(0L)
            val withinFreshTtl = ageMillis <= RADAR_CACHE_FRESH_TTL_MILLIS
            val withinCooldown = ageMillis <= RADAR_MANUAL_COOLDOWN_MILLIS
            if (!forceRefresh && withinFreshTtl) {
                return mapDtoToSnapshot(
                    dto = cachedDto,
                    fetchedAtMillis = cachedAt,
                    freshness = RadarFreshnessState.CACHED_FRESH
                )
            }
            if (forceRefresh && withinCooldown && isOnlineProvider()) {
                return mapDtoToSnapshot(
                    dto = cachedDto,
                    fetchedAtMillis = cachedAt,
                    freshness = RadarFreshnessState.CACHED_FRESH
                )
            }
        }

        if (!isOnlineProvider()) {
            if (cachedDto != null && cachedAt > 0L && (now - cachedAt) <= RADAR_STALE_MAX_AGE_MILLIS) {
                return mapDtoToSnapshot(
                    dto = cachedDto,
                    fetchedAtMillis = cachedAt,
                    freshness = RadarFreshnessState.CACHED_STALE,
                    errorMessage = "Device offline — showing previously cached radar frames."
                )
            }
            return unavailableSnapshot("Device offline and no valid radar metadata cached.")
        }

        val remoteResult = radarService.fetchRadarMetadata()
        if (remoteResult.isSuccess) {
            val dto = remoteResult.getOrThrow()
            val serialized = dtoAdapter.toJson(dto)
            prefs.edit()
                .putString(KEY_RADAR_JSON, serialized)
                .putLong(KEY_RADAR_FETCHED_AT, now)
                .apply()

            return mapDtoToSnapshot(
                dto = dto,
                fetchedAtMillis = now,
                freshness = RadarFreshnessState.LIVE,
                errorMessage = if (dto.radar?.past.isNullOrEmpty()) {
                    "RainViewer returned no active radar frames at this moment."
                } else null
            )
        }

        val errorMsg = remoteResult.exceptionOrNull()?.localizedMessage
            ?: "Unable to load RainViewer radar metadata."
        if (cachedDto != null && cachedAt > 0L && (now - cachedAt) <= RADAR_STALE_MAX_AGE_MILLIS) {
            return mapDtoToSnapshot(
                dto = cachedDto,
                fetchedAtMillis = cachedAt,
                freshness = RadarFreshnessState.CACHED_STALE,
                errorMessage = errorMsg
            )
        }

        return unavailableSnapshot(errorMsg)
    }

    suspend fun verifySampleTileForLocation(
        snapshot: RadarMetadataSnapshot,
        latitude: Double,
        longitude: Double
    ): Boolean {
        val latest = snapshot.frames.lastOrNull() ?: return false
        val (z, x, y) = RainViewerTileConfig.latLonToTile(
            latitude = latitude,
            longitude = longitude,
            zoom = RainViewerTileConfig.DEFAULT_DISPLAY_ZOOM.coerceAtMost(RainViewerTileConfig.MAX_NATIVE_ZOOM)
        )
        return radarService.verifyTileReachable(latest.buildTileUrl(z, x, y))
    }

    fun clearCache() {
        prefs.edit().clear().apply()
    }

    private fun mapDtoToSnapshot(
        dto: RainViewerWeatherMapsDto,
        fetchedAtMillis: Long,
        freshness: RadarFreshnessState,
        errorMessage: String? = null
    ): RadarMetadataSnapshot {
        val host = dto.host.trim().trimEnd('/')
        val frames = dto.radar?.past
            .orEmpty()
            .filter { it.time > 0L && it.path.isNotBlank() && host.startsWith("https://") }
            .sortedBy { it.time }
            .map { frame ->
                RadarFrame(
                    epochSeconds = frame.time,
                    path = frame.path.trim(),
                    tileUrlTemplate = RainViewerTileConfig.buildTileUrlTemplate(host, frame.path)
                )
            }
        return RadarMetadataSnapshot(
            host = host,
            generatedEpochSec = dto.generated,
            frames = frames,
            fetchedAtMillis = fetchedAtMillis,
            freshness = if (frames.isEmpty() && freshness == RadarFreshnessState.LIVE) {
                RadarFreshnessState.UNAVAILABLE
            } else freshness,
            errorMessage = errorMessage
        )
    }

    private fun unavailableSnapshot(errorMessage: String): RadarMetadataSnapshot = RadarMetadataSnapshot(
        host = "",
        generatedEpochSec = 0L,
        frames = emptyList(),
        fetchedAtMillis = 0L,
        freshness = RadarFreshnessState.UNAVAILABLE,
        errorMessage = errorMessage
    )

    companion object {
        private const val RADAR_PREF_NAME = "krishak_radar_cache"
        private const val KEY_RADAR_JSON = "radar_weather_maps_json"
        private const val KEY_RADAR_FETCHED_AT = "radar_fetched_at_millis"

        const val RADAR_CACHE_FRESH_TTL_MILLIS = 10 * 60 * 1000L
        const val RADAR_MANUAL_COOLDOWN_MILLIS = 20 * 1000L
        const val RADAR_STALE_MAX_AGE_MILLIS = 2 * 60 * 60 * 1000L
    }
}
