package com.example.data.weather

import com.example.data.model.AppLanguage
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.Locale

@JsonClass(generateAdapter = true)
data class OpenMeteoForecastDto(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val elevation: Double? = null,
    val timezone: String = "Asia/Kolkata",
    @Json(name = "timezone_abbreviation") val timezoneAbbreviation: String? = null,
    @Json(name = "generationtime_ms") val generationTimeMs: Double? = null,
    val current: OpenMeteoCurrentDto? = null,
    val hourly: OpenMeteoHourlyDto? = null,
    val daily: OpenMeteoDailyDto? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoCurrentDto(
    val time: String = "",
    @Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int = 0,
    @Json(name = "apparent_temperature") val apparentTemperature: Double = 0.0,
    val precipitation: Double = 0.0,
    val rain: Double = 0.0,
    @Json(name = "weather_code") val weatherCode: Int = 0,
    @Json(name = "cloud_cover") val cloudCover: Int = 0,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double = 0.0,
    @Json(name = "wind_direction_10m") val windDirection10m: Int = 0,
    @Json(name = "wind_gusts_10m") val windGusts10m: Double = 0.0,
    @Json(name = "is_day") val isDay: Int = 1
)

@JsonClass(generateAdapter = true)
data class OpenMeteoHourlyDto(
    val time: List<String> = emptyList(),
    @Json(name = "temperature_2m") val temperature2m: List<Double?> = emptyList(),
    @Json(name = "precipitation_probability") val precipitationProbability: List<Int?> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int?> = emptyList(),
    @Json(name = "wind_speed_10m") val windSpeed10m: List<Double?> = emptyList(),
    @Json(name = "wind_gusts_10m") val windGusts10m: List<Double?> = emptyList(),
    @Json(name = "soil_moisture_0_to_7cm") val soilMoisture0To7cm: List<Double?> = emptyList()
)

@JsonClass(generateAdapter = true)
data class OpenMeteoDailyDto(
    val time: List<String> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int?> = emptyList(),
    @Json(name = "temperature_2m_max") val temperature2mMax: List<Double?> = emptyList(),
    @Json(name = "temperature_2m_min") val temperature2mMin: List<Double?> = emptyList(),
    val sunrise: List<String?> = emptyList(),
    val sunset: List<String?> = emptyList(),
    @Json(name = "precipitation_sum") val precipitationSum: List<Double?> = emptyList(),
    @Json(name = "precipitation_probability_max") val precipitationProbabilityMax: List<Int?> = emptyList(),
    @Json(name = "wind_speed_10m_max") val windSpeed10mMax: List<Double?> = emptyList(),
    @Json(name = "wind_gusts_10m_max") val windGusts10mMax: List<Double?> = emptyList()
)

@JsonClass(generateAdapter = true)
data class OpenMeteoGeocodingDto(
    val results: List<OpenMeteoGeocodingResultDto>? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoGeocodingResultDto(
    val id: Long = 0L,
    val name: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val country: String? = null,
    @Json(name = "country_code") val countryCode: String? = null,
    val admin1: String? = null,
    val admin2: String? = null,
    val admin3: String? = null,
    val timezone: String? = null
)

enum class LocationSourceType(val wireValue: String) {
    GPS("GPS"),
    MANUAL_CATALOG("MANUAL_CATALOG"),
    GEOCODED("GEOCODED")
}

enum class SoilTypeOption(val code: String) {
    LOAM("LOAM"),
    CLAY("CLAY"),
    SANDY("SANDY"),
    ALLUVIAL("ALLUVIAL"),
    HILL_TERRACE("HILL_TERRACE");

    fun getLabel(lang: AppLanguage): String = when (this) {
        LOAM -> when (lang) {
            AppLanguage.BENGALI -> "দোআঁশ মাটি"
            AppLanguage.HINDI -> "दोमट मिट्टी"
            AppLanguage.ENGLISH -> "Loam Soil"
        }
        CLAY -> when (lang) {
            AppLanguage.BENGALI -> "এঁটেল মাটি"
            AppLanguage.HINDI -> "चिकनी मिट्टी"
            AppLanguage.ENGLISH -> "Clay Soil"
        }
        SANDY -> when (lang) {
            AppLanguage.BENGALI -> "বেলে মাটি"
            AppLanguage.HINDI -> "बलुई मिट्टी"
            AppLanguage.ENGLISH -> "Sandy Soil"
        }
        ALLUVIAL -> when (lang) {
            AppLanguage.BENGALI -> "পলি মাটি"
            AppLanguage.HINDI -> "जलोढ़ मिट्टी"
            AppLanguage.ENGLISH -> "Alluvial Soil"
        }
        HILL_TERRACE -> when (lang) {
            AppLanguage.BENGALI -> "পাহাড়ি ঢালু মাটি"
            AppLanguage.HINDI -> "पहाड़ी सीढ़ीदार मिट्टी"
            AppLanguage.ENGLISH -> "Hill / Terrace Soil"
        }
    }
}

enum class IrrigationMethodOption(val code: String) {
    RAINFED("RAINFED"),
    DRIP("DRIP"),
    SPRINKLER("SPRINKLER"),
    FLOOD("FLOOD"),
    CHANNEL("CHANNEL");

    fun getLabel(lang: AppLanguage): String = when (this) {
        RAINFED -> when (lang) {
            AppLanguage.BENGALI -> "বৃষ্টি-নির্ভর"
            AppLanguage.HINDI -> "वर्षा आधारित"
            AppLanguage.ENGLISH -> "Rainfed"
        }
        DRIP -> when (lang) {
            AppLanguage.BENGALI -> "ড্রিপ সেচ (বিন্দু সেচ)"
            AppLanguage.HINDI -> "ड्रिप सिंचाई"
            AppLanguage.ENGLISH -> "Drip Irrigation"
        }
        SPRINKLER -> when (lang) {
            AppLanguage.BENGALI -> "স্প্রিঙ্কলার সেচ"
            AppLanguage.HINDI -> "स्प्रिंकलर सिंचाई"
            AppLanguage.ENGLISH -> "Sprinkler"
        }
        FLOOD -> when (lang) {
            AppLanguage.BENGALI -> "প্লাবন সেচ"
            AppLanguage.HINDI -> "सतही / बाढ़ सिंचाई"
            AppLanguage.ENGLISH -> "Surface / Flood"
        }
        CHANNEL -> when (lang) {
            AppLanguage.BENGALI -> "নালা / খাল সেচ"
            AppLanguage.HINDI -> "नाली / नहर सिंचाई"
            AppLanguage.ENGLISH -> "Furrow / Canal"
        }
    }
}

enum class CropStageOption(val code: String) {
    SEED_SOWING("SEED_SOWING"),
    NURSERY("NURSERY"),
    VEGETATIVE("VEGETATIVE"),
    FLOWERING_FRUITING("FLOWERING_FRUITING"),
    HARVEST_MATURITY("HARVEST_MATURITY"),
    POST_HARVEST_STORAGE("POST_HARVEST_STORAGE");

    fun getLabel(lang: AppLanguage): String = when (this) {
        SEED_SOWING -> when (lang) {
            AppLanguage.BENGALI -> "বীজ বপন ও অঙ্কুরোদগম"
            AppLanguage.HINDI -> "बीज बुवाई व अंकुरण"
            AppLanguage.ENGLISH -> "Sowing & Germination"
        }
        NURSERY -> when (lang) {
            AppLanguage.BENGALI -> "নার্সারি ও চারা"
            AppLanguage.HINDI -> "नर्सरी व पौध"
            AppLanguage.ENGLISH -> "Nursery & Seedlings"
        }
        VEGETATIVE -> when (lang) {
            AppLanguage.BENGALI -> "বৃদ্ধি ও পাতা পর্যায়"
            AppLanguage.HINDI -> "वानस्पतिक वृद्धि"
            AppLanguage.ENGLISH -> "Vegetative Growth"
        }
        FLOWERING_FRUITING -> when (lang) {
            AppLanguage.BENGALI -> "ফুল ও ফল ধারণ"
            AppLanguage.HINDI -> "फूल व फल अवस्था"
            AppLanguage.ENGLISH -> "Flowering & Fruiting"
        }
        HARVEST_MATURITY -> when (lang) {
            AppLanguage.BENGALI -> "ফসল পরিপক্ক ও কাটা"
            AppLanguage.HINDI -> "पकना व कटाई"
            AppLanguage.ENGLISH -> "Harvest & Maturity"
        }
        POST_HARVEST_STORAGE -> when (lang) {
            AppLanguage.BENGALI -> "ফসল তোলা ও সংরক্ষণ"
            AppLanguage.HINDI -> "कटाई के बाद भंडारण"
            AppLanguage.ENGLISH -> "Post-Harvest Storage"
        }
    }
}

enum class WeatherFreshnessState {
    LIVE,
    CACHED_FRESH,
    CACHED_STALE,
    UNAVAILABLE
}

enum class WeatherVisualType {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    HEAVY_RAIN,
    THUNDERSTORM
}

enum class ImdAuthorizationStatus {
    AUTHORIZED_AVAILABLE,
    UNAUTHORIZED_OR_WHITELIST_REQUIRED,
    NOT_CONFIGURED,
    NETWORK_ERROR
}

enum class AlertSeverity {
    WATCH,
    YELLOW,
    ORANGE,
    RED
}

data class FarmLocation(
    val id: String,
    val userId: String,
    val label: String,
    val state: String,
    val district: String,
    val locality: String = "",
    val pinCode: String = "",
    val latitude: Double,
    val longitude: Double,
    val isDefault: Boolean = false,
    val soilType: SoilTypeOption = SoilTypeOption.LOAM,
    val irrigationMethod: IrrigationMethodOption = IrrigationMethodOption.RAINFED,
    val alertsOptIn: Boolean = false,
    val sourceType: LocationSourceType = LocationSourceType.MANUAL_CATALOG,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun displayTitle(): String {
        val parts = listOf(locality.takeIf { it.isNotBlank() }, district.takeIf { it.isNotBlank() }, state.takeIf { it.isNotBlank() })
            .filterNotNull()
            .distinct()
        return if (parts.isEmpty()) label else parts.joinToString(", ")
    }

    fun cacheKey(): String = WeatherCoordinateValidator.coordinateKey(latitude, longitude)
}

data class FieldWorkPeriodItem(
    val timeIso: String,
    val istRangeLabel: String,
    val periodHours: Int?,
    val tempC: Double?,
    val precipitationMm: Double?,
    val windSpeedKmh: Double?,
    val windDirectionDeg: Int?,
    val humidityPct: Int?,
    val weatherCode: Int
) {
    fun hasCompleteRainAndWind(): Boolean = precipitationMm != null && windSpeedKmh != null
}

enum class FieldWorkDisabledReason {
    STALE_CACHE,
    MISSING_DATA,
    TOO_COARSE
}

data class FieldWork24hSummary(
    val periods: List<FieldWorkPeriodItem>,
    val maxWindKmh: Double?,
    val totalRain24hMm: Double?,
    val isStale: Boolean,
    val hasMissingData: Boolean,
    val isTooCoarse: Boolean,
    val disabledReason: FieldWorkDisabledReason?
) {
    val indicatorsEnabled: Boolean
        get() = !isStale && !hasMissingData && !isTooCoarse && periods.isNotEmpty()
}

data class CurrentWeatherConditions(
    val tempC: Double,
    val feelsLikeC: Double,
    val humidityPct: Int?,
    val precipitationMm: Double?,
    val rainMm: Double?,
    val rainProbabilityPct: Int?,
    val weatherCode: Int,
    val cloudCoverPct: Int?,
    val windSpeedKmh: Double?,
    val windDirectionDeg: Int?,
    val windGustsKmh: Double?,
    val isDay: Boolean,
    val sunriseIso: String,
    val sunsetIso: String,
    val observationTimeIso: String,
    val modelSoilMoistureM3PerM3: Double? = null,
    val precipPeriodHours: Int? = null,
    val tempAvailable: Boolean = true,
    val feelsLikeAvailable: Boolean = false
)

data class HourlyForecastPoint(
    val timeIso: String,
    val hourLabel: String,
    val tempC: Double?,
    val rainProbabilityPct: Int?,
    val precipitationMm: Double?,
    val weatherCode: Int,
    val windSpeedKmh: Double?,
    val windGustsKmh: Double?,
    val soilMoistureModelEst: Double? = null,
    val precipPeriodHours: Int? = null,
    val instantMillis: Long = 0L,
    val periodEndMillis: Long = 0L,
    val humidityPct: Int? = null,
    val windDirectionDeg: Int? = null
)

data class DailyForecastPoint(
    val dateIso: String,
    val weatherCode: Int,
    val tempMaxC: Double?,
    val tempMinC: Double?,
    val sunriseIso: String,
    val sunsetIso: String,
    val precipitationSumMm: Double?,
    val rainProbabilityMaxPct: Int?,
    val windSpeedMaxKmh: Double?,
    val windGustsMaxKmh: Double?,
    val humidityAvgPct: Int? = null,
    val dayLabelIst: String = ""
)

data class ImdWeatherAlert(
    val id: String,
    val title: String,
    val category: String,
    val severity: AlertSeverity,
    val area: String,
    val issuedAt: String,
    val validUntil: String,
    val sourceName: String,
    val details: String,
    val isFromOfficialImd: Boolean = true
)

data class WeatherSnapshot(
    val location: FarmLocation,
    val current: CurrentWeatherConditions?,
    val hourly: List<HourlyForecastPoint>,
    val daily: List<DailyForecastPoint>,
    val officialAlerts: List<ImdWeatherAlert>,
    val imdStatus: ImdAuthorizationStatus,
    val imdStatusDetail: String,
    val sourceName: String,
    val attributionText: String,
    val fetchedAtMillis: Long,
    val providerTimestampIso: String,
    val forecastValidUntilIso: String,
    val freshness: WeatherFreshnessState,
    val errorMessage: String? = null,
    val fieldWork24h: FieldWork24hSummary? = null,
    val isModelForecast: Boolean = true,
    val providerLicenseUrl: String = "https://creativecommons.org/licenses/by/4.0/",
    val providerHomeUrl: String = "https://www.met.no/",
    val officialImdPortalUrl: String = "https://mausam.imd.gov.in/"
) {
    fun hasUsableData(): Boolean = current != null || daily.isNotEmpty() || hourly.isNotEmpty()
}

object WmoWeatherMapper {
    fun toVisualType(weatherCode: Int, isDay: Boolean = true): WeatherVisualType = when (weatherCode) {
        0, 1 -> if (isDay) WeatherVisualType.CLEAR_DAY else WeatherVisualType.CLEAR_NIGHT
        2 -> WeatherVisualType.PARTLY_CLOUDY
        3 -> WeatherVisualType.CLOUDY
        45, 48 -> WeatherVisualType.FOG
        51, 53, 55, 56, 57 -> WeatherVisualType.DRIZZLE
        61, 63, 66, 80, 81 -> WeatherVisualType.RAIN
        65, 67, 82 -> WeatherVisualType.HEAVY_RAIN
        71, 73, 75, 77, 85, 86 -> WeatherVisualType.CLOUDY
        95, 96, 99 -> WeatherVisualType.THUNDERSTORM
        else -> WeatherVisualType.PARTLY_CLOUDY
    }

    fun getConditionLabel(weatherCode: Int, lang: AppLanguage): String = when (weatherCode) {
        0 -> when (lang) {
            AppLanguage.BENGALI -> "পরিষ্কার আকাশ"
            AppLanguage.HINDI -> "साफ आसमान"
            AppLanguage.ENGLISH -> "Clear sky"
        }
        1 -> when (lang) {
            AppLanguage.BENGALI -> "প্রধানত পরিষ্কার"
            AppLanguage.HINDI -> "मुख्यतः साफ"
            AppLanguage.ENGLISH -> "Mainly clear"
        }
        2 -> when (lang) {
            AppLanguage.BENGALI -> "আংশিক মেঘলা"
            AppLanguage.HINDI -> "आंशिक बादल"
            AppLanguage.ENGLISH -> "Partly cloudy"
        }
        3 -> when (lang) {
            AppLanguage.BENGALI -> "মেঘাচ্ছন্ন"
            AppLanguage.HINDI -> "घने बादल"
            AppLanguage.ENGLISH -> "Overcast"
        }
        45, 48 -> when (lang) {
            AppLanguage.BENGALI -> "কুয়াশাচ্ছন্ন"
            AppLanguage.HINDI -> "कोहरा / धुंध"
            AppLanguage.ENGLISH -> "Foggy"
        }
        51, 53, 55, 56, 57 -> when (lang) {
            AppLanguage.BENGALI -> "গুঁড়ি গুঁড়ি বৃষ্টি"
            AppLanguage.HINDI -> "हल्की फुहार"
            AppLanguage.ENGLISH -> "Drizzle"
        }
        61, 63, 80, 81 -> when (lang) {
            AppLanguage.BENGALI -> "বৃষ্টিপাত"
            AppLanguage.HINDI -> "वर्षा"
            AppLanguage.ENGLISH -> "Rain"
        }
        65, 67, 82 -> when (lang) {
            AppLanguage.BENGALI -> "ভারী বৃষ্টি"
            AppLanguage.HINDI -> "भारी बारिश"
            AppLanguage.ENGLISH -> "Heavy rain"
        }
        95, 96, 99 -> when (lang) {
            AppLanguage.BENGALI -> "বজ্রসহ ঝড়বৃষ্টি"
            AppLanguage.HINDI -> "गरज-चमक व आंधी"
            AppLanguage.ENGLISH -> "Thunderstorm"
        }
        else -> when (lang) {
            AppLanguage.BENGALI -> "পরিবর্তনশীল আবহাওয়া"
            AppLanguage.HINDI -> "परिवर्तनशील मौसम"
            AppLanguage.ENGLISH -> "Variable weather"
        }
    }

    fun getWindCompassLabel(deg: Int, lang: AppLanguage): String {
        val dirsEn = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val dirsBn = listOf("উত্তর", "উঃ-পূর্ব", "পূর্ব", "দঃ-পূর্ব", "দক্ষিণ", "দঃ-পশ্চিম", "পশ্চিম", "উঃ-পশ্চিম")
        val dirsHi = listOf("उत्तर", "उ-पूर्व", "पूर्व", "द-पूर्व", "दक्षिण", "द-पश्चिम", "पश्चिम", "उ-पश्चिम")
        val idx = (((deg % 360) + 360) % 360 + 22) / 45 % 8
        return when (lang) {
            AppLanguage.BENGALI -> dirsBn[idx]
            AppLanguage.HINDI -> dirsHi[idx]
            AppLanguage.ENGLISH -> dirsEn[idx]
        }
    }
}
