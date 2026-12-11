package com.example.data.weather

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Validated coordinate utilities enforcing MET Norway policy:
 * - Finite checks & valid geographic bounds [-90, 90] x [-180, 180]
 * - Maximum 4 decimal places for upstream API requests & cache keys
 * - Default 2 decimal places when device GPS is shared
 */
object WeatherCoordinateValidator {

    const val INDIA_MIN_REFRESH_MILLIS = 3 * 60 * 60 * 1000L
    const val DEFAULT_MIN_REFRESH_MILLIS = 60 * 60 * 1000L

    fun validate(latitude: Double, longitude: Double): Result<Pair<Double, Double>> {
        if (!latitude.isFinite() || !longitude.isFinite()) {
            return Result.failure(IllegalArgumentException("Invalid non-finite coordinates."))
        }
        if (latitude < -90.0 || latitude > 90.0 || longitude < -180.0 || longitude > 180.0) {
            return Result.failure(IllegalArgumentException("Coordinates out of geographic range."))
        }
        return Result.success(truncate4Decimals(latitude) to truncate4Decimals(longitude))
    }

    fun truncate4Decimals(value: Double): Double = roundToDecimals(value, 4)

    fun roundGps2Decimals(value: Double): Double = roundToDecimals(value, 2)

    fun roundToDecimals(value: Double, scale: Int): Double {
        if (!value.isFinite()) return value
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP).toDouble()
    }

    fun formatQueryCoord(value: Double, maxScale: Int = 4): String {
        if (!value.isFinite()) return "0"
        val rounded = BigDecimal.valueOf(value).setScale(maxScale, RoundingMode.HALF_UP).stripTrailingZeros()
        val plain = rounded.toPlainString()
        return if (plain == "-0") "0" else plain
    }

    fun coordinateKey(latitude: Double, longitude: Double): String {
        val lat = if (latitude.isFinite()) truncate4Decimals(latitude) else 0.0
        val lon = if (longitude.isFinite()) truncate4Decimals(longitude) else 0.0
        return String.format(Locale.US, "%.4f_%.4f", lat, lon)
    }

    fun isIndiaCoordinate(latitude: Double, longitude: Double): Boolean {
        return latitude in 6.0..38.0 && longitude in 68.0..98.0
    }

    fun minRefreshIntervalMillis(latitude: Double, longitude: Double): Long {
        return if (isIndiaCoordinate(latitude, longitude)) {
            INDIA_MIN_REFRESH_MILLIS
        } else {
            DEFAULT_MIN_REFRESH_MILLIS
        }
    }
}

@JsonClass(generateAdapter = true)
data class MetNoLocationForecastDto(
    val type: String? = null,
    val geometry: MetNoGeometryDto? = null,
    val properties: MetNoPropertiesDto? = null
)

@JsonClass(generateAdapter = true)
data class MetNoGeometryDto(
    val type: String? = null,
    val coordinates: List<Double>? = null
)

@JsonClass(generateAdapter = true)
data class MetNoPropertiesDto(
    val meta: MetNoMetaDto? = null,
    val timeseries: List<MetNoTimeSeriesEntryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MetNoMetaDto(
    @Json(name = "updated_at") val updatedAt: String = "",
    val units: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class MetNoTimeSeriesEntryDto(
    val time: String = "",
    val data: MetNoTimeSeriesDataDto? = null
)

@JsonClass(generateAdapter = true)
data class MetNoTimeSeriesDataDto(
    val instant: MetNoInstantBlockDto? = null,
    @Json(name = "next_1_hours") val next1Hours: MetNoPeriodBlockDto? = null,
    @Json(name = "next_6_hours") val next6Hours: MetNoPeriodBlockDto? = null,
    @Json(name = "next_12_hours") val next12Hours: MetNoPeriodBlockDto? = null
)

@JsonClass(generateAdapter = true)
data class MetNoInstantBlockDto(
    val details: MetNoInstantDetailsDto? = null
)

@JsonClass(generateAdapter = true)
data class MetNoInstantDetailsDto(
    @Json(name = "air_temperature") val airTemperature: Double? = null,
    @Json(name = "relative_humidity") val relativeHumidity: Double? = null,
    @Json(name = "wind_speed") val windSpeedMps: Double? = null,
    @Json(name = "wind_from_direction") val windFromDirectionDeg: Double? = null,
    @Json(name = "wind_speed_of_gust") val windSpeedOfGustMps: Double? = null,
    @Json(name = "cloud_area_fraction") val cloudAreaFractionPct: Double? = null,
    @Json(name = "air_pressure_at_sea_level") val pressureHpa: Double? = null
)

@JsonClass(generateAdapter = true)
data class MetNoPeriodBlockDto(
    val summary: MetNoPeriodSummaryDto? = null,
    val details: MetNoPeriodDetailsDto? = null
)

@JsonClass(generateAdapter = true)
data class MetNoPeriodSummaryDto(
    @Json(name = "symbol_code") val symbolCode: String? = null
)

@JsonClass(generateAdapter = true)
data class MetNoPeriodDetailsDto(
    @Json(name = "precipitation_amount") val precipitationAmountMm: Double? = null,
    @Json(name = "probability_of_precipitation") val probabilityOfPrecipitationPct: Double? = null
)

object MetNoSymbolMapper {
    fun symbolToWmoCode(symbolCode: String?): Int {
        val base = symbolCode?.trim()?.lowercase(Locale.US)
            ?.substringBefore("_day")
            ?.substringBefore("_night")
            ?.substringBefore("_polartwilight")
            .orEmpty()
        return when {
            base.contains("thunder") -> 95
            base.contains("heavyrain") -> 65
            base.contains("lightrain") || base.contains("drizzle") -> 51
            base.contains("rain") -> 61
            base.contains("sleet") || base.contains("snow") -> 71
            base == "fog" -> 45
            base == "cloudy" -> 3
            base == "partlycloudy" -> 2
            base == "fair" -> 1
            base == "clearsky" -> 0
            else -> 2
        }
    }

    fun isDaySymbol(symbolCode: String?, istZonedTime: ZonedDateTime): Boolean {
        val raw = symbolCode?.lowercase(Locale.US).orEmpty()
        if (raw.endsWith("_night")) return false
        if (raw.endsWith("_day")) return true
        val hour = istZonedTime.hour
        return hour in 6..17
    }
}

object MetNoForecastMapper {

    val IST_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
    private val IST_HOUR_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val IST_DATE_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.ENGLISH)

    private data class ParsedIntervalCandidate(
        val startMillis: Long,
        val endMillis: Long,
        val periodHours: Int,
        val precipMm: Double?,
        val istDate: LocalDate
    )

    private data class ParsedEntry(
        val timeIso: String,
        val instantMillis: Long,
        val istZoned: ZonedDateTime,
        val istDate: LocalDate,
        val periodHours: Int?,
        val periodEndMillis: Long,
        val tempC: Double?,
        val humidityPct: Int?,
        val windSpeedKmh: Double?,
        val windDirectionDeg: Int?,
        val windGustsKmh: Double?,
        val cloudCoverPct: Int?,
        val precipitationMm: Double?,
        val rainProbPct: Int?,
        val symbolCode: String,
        val weatherCode: Int,
        val isDay: Boolean,
        val rawData: MetNoTimeSeriesDataDto?
    )

    fun formatIstTimestamp(millis: Long): String {
        if (millis <= 0L) return "Unavailable"
        return IST_DATE_TIME_FORMAT.format(Instant.ofEpochMilli(millis).atZone(IST_ZONE)) + " IST"
    }

    fun formatIstDateTimeFromIso(isoUtc: String): String {
        if (isoUtc.isBlank()) return ""
        return try {
            val zdt = Instant.parse(isoUtc).atZone(IST_ZONE)
            IST_DATE_TIME_FORMAT.format(zdt) + " IST"
        } catch (_: Exception) {
            isoUtc
        }
    }

    fun toSnapshot(
        location: FarmLocation,
        dto: MetNoLocationForecastDto,
        alerts: List<ImdWeatherAlert>,
        imdStatus: ImdAuthorizationStatus,
        imdStatusDetail: String,
        fetchedAtMillis: Long,
        nowMillis: Long,
        freshness: WeatherFreshnessState,
        errorMessage: String? = null,
        sourceName: String = PRIMARY_SOURCE_NAME,
        attributionText: String = MET_NO_ATTRIBUTION
    ): WeatherSnapshot {
        val props = dto.properties
        val rawSeries = props?.timeseries.orEmpty()

        val parsedEntries = rawSeries.mapNotNull { entry ->
            val instant = runCatching { Instant.parse(entry.time) }.getOrNull() ?: return@mapNotNull null
            val instantMillis = instant.toEpochMilli()
            val istZdt = instant.atZone(IST_ZONE)
            val istDate = istZdt.toLocalDate()
            val data = entry.data
            val inst = data?.instant?.details

            val chosenBlock: Pair<Int, MetNoPeriodBlockDto>? = when {
                data?.next1Hours != null -> 1 to data.next1Hours
                data?.next6Hours != null -> 6 to data.next6Hours
                data?.next12Hours != null -> 12 to data.next12Hours
                else -> null
            }
            val periodHours = chosenBlock?.first
            val periodEndMillis = instantMillis + ((periodHours ?: 1) * 3_600_000L)
            val symbolCode = chosenBlock?.second?.summary?.symbolCode
                ?: data?.next6Hours?.summary?.symbolCode
                ?: data?.next12Hours?.summary?.symbolCode
                ?: ""
            val precipMm = chosenBlock?.second?.details?.precipitationAmountMm
            val rainProbPct = chosenBlock?.second?.details?.probabilityOfPrecipitationPct?.roundToInt()

            val windSpeedKmh = inst?.windSpeedMps?.let { it * 3.6 }
            val windGustKmh = inst?.windSpeedOfGustMps?.let { it * 3.6 }

            ParsedEntry(
                timeIso = entry.time,
                instantMillis = instantMillis,
                istZoned = istZdt,
                istDate = istDate,
                periodHours = periodHours,
                periodEndMillis = periodEndMillis,
                tempC = inst?.airTemperature,
                humidityPct = inst?.relativeHumidity?.roundToInt(),
                windSpeedKmh = windSpeedKmh,
                windDirectionDeg = inst?.windFromDirectionDeg?.roundToInt(),
                windGustsKmh = windGustKmh,
                cloudCoverPct = inst?.cloudAreaFractionPct?.roundToInt(),
                precipitationMm = precipMm,
                rainProbPct = rainProbPct,
                symbolCode = symbolCode,
                weatherCode = MetNoSymbolMapper.symbolToWmoCode(symbolCode),
                isDay = MetNoSymbolMapper.isDaySymbol(symbolCode, istZdt),
                rawData = data
            )
        }.sortedBy { it.instantMillis }

        // Keep only non-elapsed periods relative to nowMillis
        val activeAndUpcoming = parsedEntries.filter { it.periodEndMillis > nowMillis }

        // Current period: latest non-elapsed entry starting at or before nowMillis, else earliest upcoming
        val currentEntry = activeAndUpcoming.lastOrNull { it.instantMillis <= nowMillis }
            ?: activeAndUpcoming.firstOrNull()

        // Non-overlapping precipitation intervals (prefer finest periodHours first: 1h -> 6h -> 12h)
        val candidates = mutableListOf<ParsedIntervalCandidate>()
        activeAndUpcoming.forEach { entry ->
            val data = entry.rawData ?: return@forEach
            data.next1Hours?.let { blk ->
                candidates.add(
                    ParsedIntervalCandidate(
                        startMillis = entry.instantMillis,
                        endMillis = entry.instantMillis + 3_600_000L,
                        periodHours = 1,
                        precipMm = blk.details?.precipitationAmountMm,
                        istDate = entry.istDate
                    )
                )
            }
            data.next6Hours?.let { blk ->
                candidates.add(
                    ParsedIntervalCandidate(
                        startMillis = entry.instantMillis,
                        endMillis = entry.instantMillis + 6 * 3_600_000L,
                        periodHours = 6,
                        precipMm = blk.details?.precipitationAmountMm,
                        istDate = entry.istDate
                    )
                )
            }
            data.next12Hours?.let { blk ->
                candidates.add(
                    ParsedIntervalCandidate(
                        startMillis = entry.instantMillis,
                        endMillis = entry.instantMillis + 12 * 3_600_000L,
                        periodHours = 12,
                        precipMm = blk.details?.precipitationAmountMm,
                        istDate = entry.istDate
                    )
                )
            }
        }

        val acceptedIntervals = selectNonOverlappingIntervals(candidates)

        // Upcoming hourly / sub-daily forecast periods (hide elapsed periods)
        val hourlyList = activeAndUpcoming.take(24).map { entry ->
            HourlyForecastPoint(
                timeIso = entry.timeIso,
                hourLabel = IST_HOUR_FORMAT.format(entry.istZoned),
                tempC = entry.tempC,
                rainProbabilityPct = entry.rainProbPct,
                precipitationMm = entry.precipitationMm,
                weatherCode = entry.weatherCode,
                windSpeedKmh = entry.windSpeedKmh,
                windGustsKmh = entry.windGustsKmh,
                soilMoistureModelEst = null,
                precipPeriodHours = entry.periodHours,
                instantMillis = entry.instantMillis,
                periodEndMillis = entry.periodEndMillis,
                humidityPct = entry.humidityPct,
                windDirectionDeg = entry.windDirectionDeg
            )
        }

        // Group by IST calendar date for up to 7 days
        val acceptedByDate = acceptedIntervals.groupBy { it.istDate }
        val dailyList = activeAndUpcoming
            .groupBy { it.istDate }
            .entries
            .sortedBy { it.key }
            .take(7)
            .map { (date, entriesForDay) ->
                val temps = entriesForDay.mapNotNull { it.tempC }
                val winds = entriesForDay.mapNotNull { it.windSpeedKmh }
                val gusts = entriesForDay.mapNotNull { it.windGustsKmh }
                val hums = entriesForDay.mapNotNull { it.humidityPct }
                val dayPrecipIntervals = acceptedByDate[date].orEmpty()
                val nonNullPrecipValues = dayPrecipIntervals.mapNotNull { it.precipMm }
                val precipSum = if (nonNullPrecipValues.isNotEmpty()) nonNullPrecipValues.sum() else null
                val rainProbs = entriesForDay.mapNotNull { it.rainProbPct }
                val representativeCode = entriesForDay.maxByOrNull { it.weatherCode }?.weatherCode ?: 2

                DailyForecastPoint(
                    dateIso = date.toString(),
                    weatherCode = representativeCode,
                    tempMaxC = temps.maxOrNull(),
                    tempMinC = temps.minOrNull(),
                    sunriseIso = "",
                    sunsetIso = "",
                    precipitationSumMm = precipSum,
                    rainProbabilityMaxPct = rainProbs.maxOrNull(),
                    windSpeedMaxKmh = winds.maxOrNull(),
                    windGustsMaxKmh = gusts.maxOrNull(),
                    humidityAvgPct = if (hums.isNotEmpty()) hums.average().roundToInt() else null,
                    dayLabelIst = date.format(DateTimeFormatter.ofPattern("EEE, dd MMM", Locale.ENGLISH))
                )
            }

        val current = currentEntry?.takeIf { it.tempC != null }?.let { c ->
            CurrentWeatherConditions(
                tempC = c.tempC!!,
                feelsLikeC = c.tempC,
                humidityPct = c.humidityPct,
                precipitationMm = c.precipitationMm,
                rainMm = c.precipitationMm,
                rainProbabilityPct = c.rainProbPct,
                weatherCode = c.weatherCode,
                cloudCoverPct = c.cloudCoverPct,
                windSpeedKmh = c.windSpeedKmh,
                windDirectionDeg = c.windDirectionDeg,
                windGustsKmh = c.windGustsKmh,
                isDay = c.isDay,
                sunriseIso = "",
                sunsetIso = "",
                observationTimeIso = c.timeIso,
                modelSoilMoistureM3PerM3 = null,
                precipPeriodHours = c.periodHours,
                tempAvailable = true,
                feelsLikeAvailable = false
            )
        }

        val fieldWork24h = buildFieldWork24hSummary(
            activeEntries = activeAndUpcoming,
            acceptedIntervals = acceptedIntervals,
            nowMillis = nowMillis,
            freshness = freshness
        )

        val providerTimestampIso = props?.meta?.updatedAt?.takeIf { it.isNotBlank() }
            ?: currentEntry?.timeIso.orEmpty()
        val forecastValidUntilIso = activeAndUpcoming.lastOrNull()?.let {
            Instant.ofEpochMilli(it.periodEndMillis).atZone(IST_ZONE).toLocalDate().toString()
        }.orEmpty()

        return WeatherSnapshot(
            location = location,
            current = current,
            hourly = hourlyList,
            daily = dailyList,
            officialAlerts = alerts,
            imdStatus = imdStatus,
            imdStatusDetail = imdStatusDetail,
            sourceName = sourceName,
            attributionText = attributionText,
            fetchedAtMillis = fetchedAtMillis,
            providerTimestampIso = providerTimestampIso,
            forecastValidUntilIso = forecastValidUntilIso,
            freshness = freshness,
            errorMessage = errorMessage,
            fieldWork24h = fieldWork24h,
            isModelForecast = true
        )
    }

    private fun selectNonOverlappingIntervals(
        candidates: List<ParsedIntervalCandidate>
    ): List<ParsedIntervalCandidate> {
        val sorted = candidates.sortedWith(
            compareBy<ParsedIntervalCandidate> { it.periodHours }.thenBy { it.startMillis }
        )
        val accepted = mutableListOf<ParsedIntervalCandidate>()
        for (cand in sorted) {
            val overlaps = accepted.any { cand.startMillis < it.endMillis && cand.endMillis > it.startMillis }
            if (!overlaps) {
                accepted.add(cand)
            }
        }
        return accepted.sortedBy { it.startMillis }
    }

    private fun buildFieldWork24hSummary(
        activeEntries: List<ParsedEntry>,
        acceptedIntervals: List<ParsedIntervalCandidate>,
        nowMillis: Long,
        freshness: WeatherFreshnessState
    ): FieldWork24hSummary {
        val horizonEnd = nowMillis + 24 * 3_600_000L
        val entriesByStart = activeEntries.associateBy { it.instantMillis }

        // Prefer accepted non-overlapping intervals within next 24h so we never double-count 1h vs 6h
        val intervals24h = acceptedIntervals.filter { it.startMillis < horizonEnd && it.endMillis > nowMillis }
        val periodItems: List<FieldWorkPeriodItem> = if (intervals24h.isNotEmpty()) {
            intervals24h.map { iv ->
                val instantEntry = entriesByStart[iv.startMillis]
                val startZdt = Instant.ofEpochMilli(iv.startMillis).atZone(IST_ZONE)
                val endZdt = Instant.ofEpochMilli(iv.endMillis).atZone(IST_ZONE)
                val rangeLabel = "${IST_HOUR_FORMAT.format(startZdt)}–${IST_HOUR_FORMAT.format(endZdt)} IST"
                FieldWorkPeriodItem(
                    timeIso = instantEntry?.timeIso ?: Instant.ofEpochMilli(iv.startMillis).toString(),
                    istRangeLabel = rangeLabel,
                    periodHours = iv.periodHours,
                    tempC = instantEntry?.tempC,
                    precipitationMm = iv.precipMm,
                    windSpeedKmh = instantEntry?.windSpeedKmh,
                    windDirectionDeg = instantEntry?.windDirectionDeg,
                    humidityPct = instantEntry?.humidityPct,
                    weatherCode = instantEntry?.weatherCode ?: 2
                )
            }
        } else {
            activeEntries.filter { it.instantMillis < horizonEnd && it.periodEndMillis > nowMillis }.map { entry ->
                val endZdt = Instant.ofEpochMilli(entry.periodEndMillis).atZone(IST_ZONE)
                val rangeLabel = "${IST_HOUR_FORMAT.format(entry.istZoned)}–${IST_HOUR_FORMAT.format(endZdt)} IST"
                FieldWorkPeriodItem(
                    timeIso = entry.timeIso,
                    istRangeLabel = rangeLabel,
                    periodHours = entry.periodHours,
                    tempC = entry.tempC,
                    precipitationMm = entry.precipitationMm,
                    windSpeedKmh = entry.windSpeedKmh,
                    windDirectionDeg = entry.windDirectionDeg,
                    humidityPct = entry.humidityPct,
                    weatherCode = entry.weatherCode
                )
            }
        }

        val isStale = freshness == WeatherFreshnessState.CACHED_STALE || freshness == WeatherFreshnessState.UNAVAILABLE
        val hasMissingData = periodItems.isEmpty() || periodItems.any { !it.hasCompleteRainAndWind() }
        val isTooCoarse = periodItems.isNotEmpty() && periodItems.any { (it.periodHours ?: 99) > 6 }

        val disabledReason = when {
            isStale -> FieldWorkDisabledReason.STALE_CACHE
            hasMissingData -> FieldWorkDisabledReason.MISSING_DATA
            isTooCoarse -> FieldWorkDisabledReason.TOO_COARSE
            else -> null
        }

        val nonNullRains = periodItems.mapNotNull { it.precipitationMm }
        val totalRain = if (nonNullRains.isNotEmpty() && periodItems.all { it.precipitationMm != null }) {
            nonNullRains.sum()
        } else {
            null
        }
        val maxWind = if (periodItems.isNotEmpty() && periodItems.all { it.windSpeedKmh != null }) {
            periodItems.mapNotNull { it.windSpeedKmh }.maxOrNull()
        } else {
            null
        }

        return FieldWork24hSummary(
            periods = periodItems,
            maxWindKmh = maxWind,
            totalRain24hMm = totalRain,
            isStale = isStale,
            hasMissingData = hasMissingData,
            isTooCoarse = isTooCoarse,
            disabledReason = disabledReason
        )
    }

    const val PRIMARY_SOURCE_NAME = "MET Norway Locationforecast 2.0 (Model forecast)"
    const val MET_NO_ATTRIBUTION = "Weather forecast by MET Norway (CC BY 4.0) • Official India warnings: IMD Mausam (mausam.imd.gov.in)"
}
