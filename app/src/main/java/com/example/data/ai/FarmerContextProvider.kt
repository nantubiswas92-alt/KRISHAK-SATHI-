package com.example.data.ai

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ExpertCategories
import com.example.data.local.entity.ExpertEntity
import com.example.data.local.entity.ExpertVerificationTier
import com.example.data.local.entity.FarmActivityLogEntity
import com.example.data.local.entity.FarmPlotEntity
import com.example.data.local.entity.SoilHealthReportEntity
import com.example.data.model.AppLanguage
import com.example.data.model.FarmerCrop
import com.example.data.model.FarmerProfile
import com.example.data.model.MasterCrop
import com.example.data.model.TeaGarden
import com.example.data.model.WeatherContextSnapshot
import com.example.data.weather.WeatherRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private const val CONTEXT_TAG = "FarmerContextProvider"

data class FarmerAiContextBundle(
    val profile: FarmerProfile? = null,
    val crops: List<FarmerCrop> = emptyList(),
    val teaGardens: List<TeaGarden> = emptyList(),
    val farmPlots: List<FarmPlotEntity> = emptyList(),
    val recentActivities: List<FarmActivityLogEntity> = emptyList(),
    val soilReports: List<SoilHealthReportEntity> = emptyList(),
    val weather: WeatherContextSnapshot,
    val matchedExperts: List<ExpertEntity> = emptyList(),
    val promptBlock: String
)

/**
 * Safely aggregates ONLY the signed-in farmer's authorized profile/crop records,
 * opt-in farm memory (saved plots, diary logs, soil health reports),
 * real fetched/cached weather from WeatherRepository (with explicit source, timestamp, and
 * model-estimate disclosures — never invented weather telemetry), and matching verified experts.
 */
class FarmerContextProvider(
    private val context: Context,
    private val weatherRepository: WeatherRepository = WeatherRepository(context.applicationContext)
) {
    private val db: AppDatabase by lazy { AppDatabase.getInstance(context.applicationContext) }

    fun unavailableWeatherSnapshot(language: AppLanguage, districtHint: String? = null): WeatherContextSnapshot {
        val region = districtHint?.takeIf { it.isNotBlank() } ?: when (language) {
            AppLanguage.BENGALI -> "লোকেশন নির্বাচিত নয়"
            AppLanguage.HINDI -> "स्थान चयनित नहीं"
            AppLanguage.ENGLISH -> "No farm location selected"
        }
        return when (language) {
            AppLanguage.BENGALI -> WeatherContextSnapshot(
                regionLabel = region,
                observedCondition = "লাইভ আবহাওয়া তথ্য অনুপলব্ধ",
                tempSummary = "—",
                rainProbability = "—",
                humidity = "—",
                windSpeed = "—",
                advisorySummary = "লাইভ পূর্বাভাসের জন্য আবহাওয়া বিভাগে আপনার খামারের লোকেশন নির্বাচন করুন অথবা mausam.imd.gov.in দেখুন।",
                isLiveTelemetry = false,
                sourceName = "Unavailable",
                fetchedAtDisplay = "—"
            )
            AppLanguage.HINDI -> WeatherContextSnapshot(
                regionLabel = region,
                observedCondition = "लाइव मौसम डेटा उपलब्ध नहीं",
                tempSummary = "—",
                rainProbability = "—",
                humidity = "—",
                windSpeed = "—",
                advisorySummary = "लाइव पूर्वानुमान के लिए मौसम स्क्रीन में अपना खेत स्थान चुनें या mausam.imd.gov.in देखें।",
                isLiveTelemetry = false,
                sourceName = "Unavailable",
                fetchedAtDisplay = "—"
            )
            AppLanguage.ENGLISH -> WeatherContextSnapshot(
                regionLabel = region,
                observedCondition = "Weather telemetry unavailable",
                tempSummary = "—",
                rainProbability = "—",
                humidity = "—",
                windSpeed = "—",
                advisorySummary = "Select a farm location in the Weather screen (or check mausam.imd.gov.in) to retrieve live forecast data.",
                isLiveTelemetry = false,
                sourceName = "Unavailable",
                fetchedAtDisplay = "—"
            )
        }
    }

    suspend fun loadFarmerContext(
        userId: String,
        resolvedCrop: MasterCrop?,
        query: String,
        language: AppLanguage,
        includeWeather: Boolean = true,
        includeFarmerMemory: Boolean = false
    ): FarmerAiContextBundle {
        var profile: FarmerProfile? = null
        var crops: List<FarmerCrop> = emptyList()
        var gardens: List<TeaGarden> = emptyList()
        var farmPlots: List<FarmPlotEntity> = emptyList()
        var recentActivities: List<FarmActivityLogEntity> = emptyList()
        var soilReports: List<SoilHealthReportEntity> = emptyList()

        val activeAuthUid = try {
            Firebase.auth.currentUser?.uid
        } catch (_: Exception) {
            null
        }

        // Strict privacy rule: only query Firestore documents belonging strictly to the signed-in userId
        if (!activeAuthUid.isNullOrBlank() && activeAuthUid == userId) {
            withTimeoutOrNull(2_500L) {
                try {
                    val firestore = FirebaseFirestore.getInstance(
                        context.getString(R.string.firestore_database_id)
                    )
                    val profSnap = firestore.collection("farmers").document(userId).get().await()
                    if (profSnap.exists()) {
                        profile = profSnap.toObject(FarmerProfile::class.java)
                    }
                    val cropSnap = firestore.collection("farmer_crops")
                        .whereEqualTo("farmerId", userId)
                        .limit(8)
                        .get()
                        .await()
                    crops = cropSnap.toObjects(FarmerCrop::class.java)

                    if (resolvedCrop?.cropId == "tea" || query.contains("tea", true) || query.contains("চা") || query.contains("चाय")) {
                        val teaSnap = firestore.collection("tea_gardens")
                            .whereEqualTo("farmerId", userId)
                            .limit(3)
                            .get()
                            .await()
                        gardens = teaSnap.toObjects(TeaGarden::class.java)
                    }
                } catch (e: Exception) {
                    Log.w(CONTEXT_TAG, "Skipping remote farmer context fetch: ${e.message}")
                }
            }
        }

        // Consent-gated Farm Memory (plots, recent field diary logs, and soil health card history)
        if (includeFarmerMemory) {
            farmPlots = runCatching {
                db.farmDiaryDao().getFarmPlotsOnce(userId).take(4)
            }.getOrDefault(emptyList())

            recentActivities = runCatching {
                db.farmDiaryDao().getActivityLogsOnce(userId).take(4)
            }.getOrDefault(emptyList())

            soilReports = runCatching {
                db.aiIntelligenceDao().getSoilReportsOnce(userId).take(2)
            }.getOrDefault(emptyList())
        }

        val weather = if (includeWeather) {
            weatherRepository.getQuickContextSnapshot(
                userId = userId,
                language = language,
                profileDistrictHint = profile?.district,
                refreshIfMissing = true
            ) ?: unavailableWeatherSnapshot(language, profile?.district)
        } else {
            unavailableWeatherSnapshot(language, profile?.district)
        }

        val experts = try {
            val allPool = db.expertConsultationDao().getAllExperts().first()
            val candidatePool = allPool.filter {
                it.isVerified || it.verificationTier == ExpertVerificationTier.INSTITUTIONAL_DIRECTORY
            }
            matchExperts(candidatePool, resolvedCrop, query)
        } catch (e: Exception) {
            Log.w(CONTEXT_TAG, "Unable to query experts: ${e.message}")
            emptyList()
        }

        val promptBlock = buildString {
            if (profile != null || crops.isNotEmpty() || gardens.isNotEmpty()) {
                append("\n[AUTHORIZED FARMER CONTEXT]:\n")
                profile?.let { p ->
                    val location = listOf(p.village, p.district, p.state).filter { it.isNotBlank() }.joinToString(", ")
                    if (location.isNotBlank()) append("- Location: $location\n")
                    if (p.farmSize > 0) append("- Farm Size: ${p.farmSize} ${p.farmSizeUnit}\n")
                    if (p.mainCrops.isNotBlank()) append("- Main Crops: ${p.mainCrops}\n")
                }
                if (crops.isNotEmpty()) {
                    append("- Farmer's Registered Crops: ")
                    append(
                        crops.joinToString("; ") { c ->
                            "${c.cropName}${if (c.variety.isNotBlank()) " (${c.variety})" else ""}, planted ${c.plantingDate.ifBlank { "N/A" }}, area ${c.landArea} ${c.landUnit}"
                        }
                    )
                    append("\n")
                }
                if (gardens.isNotEmpty()) {
                    append("- Tea Gardens: ")
                    append(
                        gardens.joinToString("; ") { g ->
                            "${g.gardenName} (${g.totalLand} ${g.landUnit}, variety ${g.teaVariety}, last pruning ${g.lastPruningDate.ifBlank { "N/A" }})"
                        }
                    )
                    append("\n")
                }
            }

            if (includeFarmerMemory && (farmPlots.isNotEmpty() || recentActivities.isNotEmpty() || soilReports.isNotEmpty())) {
                append("\n[OPT-IN FARM MEMORY (FARMER APPROVED)]:\n")
                if (farmPlots.isNotEmpty()) {
                    append("- Farm Plots: ")
                    append(
                        farmPlots.joinToString("; ") { fp ->
                            "${fp.name} (${fp.areaValue} ${fp.areaUnit}, Soil: ${fp.soilType}, Irrigation: ${fp.irrigationType}, ${fp.district})"
                        }
                    )
                    append("\n")
                }
                if (recentActivities.isNotEmpty()) {
                    append("- Recent Field Logs: ")
                    append(
                        recentActivities.joinToString("; ") { log ->
                            "${log.activityType} ${log.cropName}: ${log.title} ${log.quantityText}".trim()
                        }
                    )
                    append("\n")
                }
                if (soilReports.isNotEmpty()) {
                    soilReports.forEach { sr ->
                        append("- Soil Report (${sr.plotName}, ${sr.reportDate.ifBlank { "Saved" }}): ")
                        append("pH=${sr.ph ?: "NOT_TESTED"}, OC=${sr.organicCarbonPct ?: "NOT_TESTED"}%, N=${sr.nitrogenKgHa ?: "NOT_TESTED"}, P=${sr.phosphorusKgHa ?: "NOT_TESTED"}, K=${sr.potassiumKgHa ?: "NOT_TESTED"}, Zn=${sr.zincPpm ?: "NOT_TESTED"}, B=${sr.boronPpm ?: "NOT_TESTED"}\n")
                    }
                }
            }

            if (includeWeather) {
                if (weather.sourceName != "Unavailable" && weather.tempSummary != "—") {
                    val freshnessTag = when {
                        weather.isStaleCache -> "CACHED / POTENTIALLY STALE — NOT LIVE"
                        weather.isLiveTelemetry -> "RECENT API FORECAST"
                        else -> "CACHED FORECAST"
                    }
                    append("\n[REAL PROVIDER WEATHER DATA ($freshnessTag)]:\n")
                    append("- Location: ${weather.regionLabel}\n")
                    append("- Source: ${weather.sourceName} | Updated: ${weather.fetchedAtDisplay} | Forecast Valid Until: ${weather.forecastValidTime.ifBlank { "7 days" }}\n")
                    append("- Conditions: ${weather.observedCondition} | Temp: ${weather.tempSummary} | Rain: ${weather.rainProbability} | Humidity: ${weather.humidity} | Wind: ${weather.windSpeed}\n")
                    if (weather.soilMoistureModelNote.isNotBlank()) {
                        append("- Soil Moisture: ${weather.soilMoistureModelNote}\n")
                    }
                    if (weather.imdAlertSummary.isNotBlank()) {
                        append("- IMD Official Alerts Status: ${weather.imdAlertSummary}\n")
                    }
                    if (weather.advisorySummary.isNotBlank()) {
                        append("- Agromet Summary: ${weather.advisorySummary}\n")
                    }
                    append("- STRICT WEATHER HONESTY RULE: State the source & timestamp, distinguish forecast/model estimates from guaranteed weather, and tell the farmer to verify physical field moisture before spraying or irrigating.\n")
                } else {
                    append("\n[WEATHER STATUS: UNAVAILABLE]:\n")
                    append("- Live weather could not be retrieved for ${weather.regionLabel}. NEVER invent temperatures, humidity, wind speeds, or rainfall! Advise the farmer to set/refresh their location in the Weather screen.\n")
                }
            }

            if (experts.isNotEmpty()) {
                append("\n[KRISHAK SATHI EXPERTS & INSTITUTIONAL DIRECTORY]:\n")
                experts.forEach { ex ->
                    val tierTag = if (ex.isVerified) "Verified Platform Expert" else "Public Institutional Directory"
                    val contactStr = if (ex.phone.isNotBlank()) "Contact: ${ex.phone}" else "Contact: Official institution portal"
                    append("- ${ex.name} ($tierTag) | ${ex.institution} | Crops: ${ex.supportedCrops} | $contactStr\n")
                }
                append("- IMPORTANT: Never invent any other expert phone numbers, credentials, or live availability.\n")
            }
        }

        return FarmerAiContextBundle(
            profile = profile,
            crops = crops,
            teaGardens = gardens,
            farmPlots = farmPlots,
            recentActivities = recentActivities,
            soilReports = soilReports,
            weather = weather,
            matchedExperts = experts,
            promptBlock = promptBlock
        )
    }

    internal fun matchExperts(
        experts: List<ExpertEntity>,
        resolvedCrop: MasterCrop?,
        query: String
    ): List<ExpertEntity> {
        val qLower = query.lowercase()
        val cropTokens = buildList {
            resolvedCrop?.let {
                add(it.nameEn.lowercase())
                add(it.nameBn.substringBefore("(").trim().lowercase())
                add(it.nameHi.substringBefore("(").trim().lowercase())
            }
        }
        return experts
            .map { ex ->
                val blob = "${ex.supportedCrops} ${ex.specializedProblems} ${ex.category} ${ex.designation}".lowercase()
                var score = if (ex.isVerified) 3 else 0
                if (cropTokens.any { tok -> tok.length >= 2 && blob.contains(tok) }) score += 10
                if (qLower.contains("soil") || qLower.contains("ph") || qLower.contains("npk") || qLower.contains("মাটি") || qLower.contains("मिट्टी")) {
                    if (ex.category.contains("SOIL", true)) score += 8
                }
                if (qLower.contains("blight") || qLower.contains("disease") || qLower.contains("spot") || qLower.contains("রোগ") || qLower.contains("रोग")) {
                    if (ex.category == ExpertCategories.PLANT_DISEASE) score += 7
                }
                if (qLower.contains("pest") || qLower.contains("insect") || qLower.contains("পোকা") || qLower.contains("कीट")) {
                    if (ex.category == ExpertCategories.ENTOMOLOGY) score += 7
                }
                if (qLower.contains("flower") || qLower.contains("rose") || qLower.contains("marigold") || qLower.contains("ফুল") || qLower.contains("फूल")) {
                    if (ex.category == ExpertCategories.FLOWER_CULTIVATION) score += 7
                }
                if (qLower.contains("mango") || qLower.contains("litchi") || qLower.contains("fruit") || qLower.contains("pomology") || qLower.contains("harvest") || qLower.contains("আম") || qLower.contains("লিচু") || qLower.contains("ফল") || qLower.contains("आम") || qLower.contains("लीची") || qLower.contains("फल")) {
                    if (ex.category == ExpertCategories.FRUIT_SPECIALIST) score += 7
                }
                if (qLower.contains("vegetable") || qLower.contains("tomato") || qLower.contains("brinjal") || qLower.contains("cabbage") || qLower.contains("spice") || qLower.contains("ginger") || qLower.contains("সবজি") || qLower.contains("টমেটো") || qLower.contains("सब्जी") || qLower.contains("टमाटर")) {
                    if (ex.category == ExpertCategories.VEGETABLE_SPECIALIST) score += 7
                }
                if (qLower.contains("market") || qLower.contains("price") || qLower.contains("economics") || qLower.contains("cost") || qLower.contains("profit") || qLower.contains("loan") || qLower.contains("দাম") || qLower.contains("বাজার") || qLower.contains("অর্থনীতি") || qLower.contains("बाजार") || qLower.contains("भाव") || qLower.contains("अर्थशास्त्र")) {
                    if (ex.category == ExpertCategories.AGRI_ECONOMICS) score += 7
                }
                if (qLower.contains("rice") || qLower.contains("paddy") || qLower.contains("wheat") || qLower.contains("maize") || qLower.contains("agronomy") || qLower.contains("ধান") || qLower.contains("গম") || qLower.contains("धान") || qLower.contains("गेहूं")) {
                    if (ex.category == ExpertCategories.CROP_PRODUCTION) score += 6
                }
                if (qLower.contains("fish") || qLower.contains("মাছ") || qLower.contains("मछली")) {
                    if (ex.category == ExpertCategories.FISHERIES) score += 8
                }
                if (qLower.contains("cow") || qLower.contains("dairy") || qLower.contains("গরু") || qLower.contains("गाय")) {
                    if (ex.category.contains("VETERINARY", true)) score += 8
                }
                if (qLower.contains("organic") || qLower.contains("জৈব") || qLower.contains("जैविक")) {
                    if (ex.category.contains("ORGANIC", true)) score += 6
                }
                ex to score
            }
            .sortedByDescending { it.second }
            .take(2)
            .map { it.first }
    }
}
