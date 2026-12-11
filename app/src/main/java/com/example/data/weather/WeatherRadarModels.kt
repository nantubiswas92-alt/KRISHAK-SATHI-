package com.example.data.weather

import com.example.data.model.AppLanguage
import com.squareup.moshi.JsonClass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

/**
 * RainViewer Weather Maps API v2 DTOs (`https://api.rainviewer.com/public/weather-maps.json`).
 * Note: Under RainViewer's current public API policy, only historical observed `radar.past`
 * frames (past ~2 hours, 10-minute intervals) are provided; future nowcast frames are not supported.
 */
@JsonClass(generateAdapter = true)
data class RainViewerWeatherMapsDto(
    val version: String = "2.0",
    val generated: Long = 0L,
    val host: String = "",
    val radar: RainViewerRadarDto? = null
)

@JsonClass(generateAdapter = true)
data class RainViewerRadarDto(
    val past: List<RainViewerFrameDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RainViewerFrameDto(
    val time: Long = 0L,
    val path: String = ""
)

enum class RadarFreshnessState {
    LIVE,
    CACHED_FRESH,
    CACHED_STALE,
    UNAVAILABLE
}

data class RadarFrame(
    val epochSeconds: Long,
    val path: String,
    val tileUrlTemplate: String
) {
    fun buildTileUrl(z: Int, x: Int, y: Int): String {
        val safeZ = z.coerceIn(0, RainViewerTileConfig.MAX_NATIVE_ZOOM)
        return tileUrlTemplate
            .replace("{z}", safeZ.toString())
            .replace("{x}", x.toString())
            .replace("{y}", y.toString())
    }

    fun formatLocalTime(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("hh:mm a", Locale.ENGLISH).apply {
            timeZone = TimeZone.getDefault()
        }
        val frameMillis = epochSeconds * 1000L
        val timeLabel = formatter.format(Date(frameMillis))
        val diffMins = ((nowMillis - frameMillis) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMins < 5L -> "$timeLabel (Latest)"
            diffMins < 180L -> "$timeLabel (-${diffMins}m)"
            else -> {
                val dateFmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).apply {
                    timeZone = TimeZone.getDefault()
                }
                dateFmt.format(Date(frameMillis))
            }
        }
    }
}

data class RadarMetadataSnapshot(
    val host: String,
    val generatedEpochSec: Long,
    val frames: List<RadarFrame>,
    val fetchedAtMillis: Long,
    val freshness: RadarFreshnessState,
    val sourceName: String = SOURCE_NAME,
    val attributionText: String = ATTRIBUTION_TEXT,
    val errorMessage: String? = null
) {
    fun hasFrames(): Boolean = frames.isNotEmpty()

    companion object {
        const val SOURCE_NAME = "RainViewer Weather Maps API (v2)"
        const val ATTRIBUTION_TEXT =
            "Radar: RainViewer.com (Observed past frames; non-commercial public tier, max zoom 7, Universal Blue) • Map: © OpenStreetMap contributors"
    }
}

data class RadarLegendStep(
    val colorHex: Long,
    val labelBn: String,
    val labelHi: String,
    val labelEn: String
) {
    fun getLabel(language: AppLanguage): String = when (language) {
        AppLanguage.BENGALI -> labelBn
        AppLanguage.HINDI -> labelHi
        AppLanguage.ENGLISH -> labelEn
    }
}

/**
 * RainViewer Weather Maps API public-tier constants and Slippy Map math.
 * Current public API constraints:
 * - Tile size: 256 (or 512)
 * - Max native zoom: 7 (Leaflet stretches tiles gracefully above zoom 7 via `maxNativeZoom: 7`)
 * - Color scheme: 2 (Universal Blue; only active color palette on public free tier)
 * - Options: 1_1 (smooth=1, snow=1)
 */
object RainViewerTileConfig {
    const val TILE_SIZE = 256
    const val MAX_NATIVE_ZOOM = 7
    const val MAX_DISPLAY_ZOOM = 12
    const val DEFAULT_DISPLAY_ZOOM = 6
    const val COLOR_SCHEME_UNIVERSAL_BLUE = 2
    const val OPTIONS_SMOOTH_SNOW = "1_1"

    fun buildTileUrlTemplate(host: String, path: String): String {
        val cleanHost = host.trim().trimEnd('/')
        val cleanPath = if (path.trim().startsWith("/")) path.trim() else "/${path.trim()}"
        return "$cleanHost$cleanPath/$TILE_SIZE/{z}/{x}/{y}/$COLOR_SCHEME_UNIVERSAL_BLUE/$OPTIONS_SMOOTH_SNOW.png"
    }

    /**
     * Converts WGS84 coordinates to standard Slippy Map (z, x, y) tile coordinates.
     */
    fun latLonToTile(latitude: Double, longitude: Double, zoom: Int): Triple<Int, Int, Int> {
        val safeZ = zoom.coerceIn(0, MAX_NATIVE_ZOOM)
        val n = 1 shl safeZ
        val clampedLat = latitude.coerceIn(-85.05112878, 85.05112878)
        val latRad = Math.toRadians(clampedLat)
        val x = floor(((longitude + 180.0) / 360.0) * n).toInt().coerceIn(0, n - 1)
        val y = floor((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).toInt().coerceIn(0, n - 1)
        return Triple(safeZ, x, y)
    }

    /**
     * RainViewer Universal Blue (color scheme 2) precipitation intensity scale.
     */
    val universalBlueLegend: List<RadarLegendStep> = listOf(
        RadarLegendStep(
            colorHex = 0xFF88DDEE,
            labelBn = "হালকা গুঁড়ি বৃষ্টি",
            labelHi = "हल्की फुहार",
            labelEn = "Drizzle"
        ),
        RadarLegendStep(
            colorHex = 0xFF0099FF,
            labelBn = "হালকা বৃষ্টি",
            labelHi = "हल्की बारिश",
            labelEn = "Light"
        ),
        RadarLegendStep(
            colorHex = 0xFF0044CC,
            labelBn = "মাঝারি বৃষ্টি",
            labelHi = "मध्यम बारिश",
            labelEn = "Moderate"
        ),
        RadarLegendStep(
            colorHex = 0xFFFFCC00,
            labelBn = "ভারী বৃষ্টি",
            labelHi = "तेज बारिश",
            labelEn = "Heavy"
        ),
        RadarLegendStep(
            colorHex = 0xFFFF3B00,
            labelBn = "তীব্র বর্ষণ / ঝড়",
            labelHi = "अति भारी / आंधी",
            labelEn = "Intense / Storm"
        ),
        RadarLegendStep(
            colorHex = 0xFFD00088,
            labelBn = "অতি তীব্র / শিলাবৃষ্টি ঝুঁকি",
            labelHi = "अत्यंत तीव्र / ओलावृष्टि",
            labelEn = "Extreme / Hail"
        )
    )
}
