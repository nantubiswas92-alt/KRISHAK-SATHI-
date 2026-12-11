package com.example.data.weather

import com.example.data.model.AppLanguage

enum class WeatherOperationDomain {
    IRRIGATION,
    SPRAYING,
    HARVESTING,
    SEED_SOWING,
    NURSERY_CARE,
    FERTILIZER,
    MACHINERY,
    STORAGE,
    THUNDERSTORM_HEAVY_RAIN
}

enum class AdvisoryStatusLevel {
    FAVORABLE,
    CAUTION,
    AVOID
}

enum class AdvisoryDeepLinkTarget {
    NONE,
    DOSAGE_CALCULATOR,
    PLANT_PROBLEM,
    NURSERY_MARKET,
    MACHINERY_HUB,
    EXPERTS,
    FARMER_AI
}

data class FarmWeatherAdvisoryItem(
    val domain: WeatherOperationDomain,
    val status: AdvisoryStatusLevel,
    val title: String,
    val headline: String,
    val recommendation: String,
    val uncertaintyNote: String,
    val deepLinkTarget: AdvisoryDeepLinkTarget,
    val deepLinkLabel: String? = null
)

/**
 * Configurable expert-reviewed rule thresholds (not arbitrary LLM numbers).
 * Thresholds follow general ICAR / Agromet IMD advisory ranges for Indian crops.
 */
data class AdvisoryThresholdsConfig(
    val sprayMaxWindKmh: Double = 14.0,
    val sprayMaxGustKmh: Double = 22.0,
    val sprayMaxRainProb6hPct: Int = 35,
    val sprayHighHumidityPct: Int = 88,
    val rainExpectedThresholdMm: Double = 3.0,
    val heavyRainThresholdMm: Double = 25.0,
    val highRainProbPct: Int = 55,
    val highStorageHumidityPct: Int = 78,
    val machineryMudRainMm: Double = 12.0,
    val heatStressTempC: Double = 36.0,
    val coldStressTempC: Double = 10.0,
    val modelSoilMoistWetThreshold: Double = 0.36
)

/**
 * Deterministic agricultural advisory rule engine combining live/cached weather data
 * with crop, growth stage, farm location, optional soil type, and irrigation method.
 *
 * Safety & honesty constraints:
 * - Never promises a weather forecast is guaranteed.
 * - Never computes pesticide dosages or irrigation water volumes from weather alone.
 * - Explicitly marks API soil moisture as a satellite/model estimate.
 */
object SmartFarmingWeatherAdvisor {

    fun generateAdvisories(
        snapshot: WeatherSnapshot,
        cropName: String,
        cropStage: CropStageOption,
        soilType: SoilTypeOption,
        irrigationMethod: IrrigationMethodOption,
        language: AppLanguage,
        config: AdvisoryThresholdsConfig = AdvisoryThresholdsConfig()
    ): List<FarmWeatherAdvisoryItem> {
        val current = snapshot.current ?: return emptyList()
        val next6h = snapshot.hourly.take(6)
        val today = snapshot.daily.firstOrNull()
        val tomorrow = snapshot.daily.getOrNull(1)
        val next48hRainMm = (today?.precipitationSumMm ?: 0.0) + (tomorrow?.precipitationSumMm ?: 0.0)
        val maxRainProb6h = next6h.mapNotNull { it.rainProbabilityPct }.maxOrNull() ?: current.rainProbabilityPct
        val rainSum6h = next6h.mapNotNull { it.precipitationMm }.sum()
        val hasRainProb48h = today?.rainProbabilityMaxPct != null || tomorrow?.rainProbabilityMaxPct != null
        val maxRainProb48h = maxOf(today?.rainProbabilityMaxPct ?: 0, tomorrow?.rainProbabilityMaxPct ?: 0)
        val next3DaysRainMm = snapshot.daily.take(3).mapNotNull { it.precipitationSumMm }.sum()
        val windKmh = current.windSpeedKmh ?: 0.0
        val gustKmh = current.windGustsKmh ?: windKmh
        val humidityPct = current.humidityPct ?: 0
        val hasStormAlert = snapshot.officialAlerts.any { it.severity == AlertSeverity.RED || it.severity == AlertSeverity.ORANGE } ||
            current.weatherCode >= 95 ||
            snapshot.daily.take(2).any { it.weatherCode >= 95 }

        val cleanCrop = cropName.ifBlank {
            when (language) {
                AppLanguage.BENGALI -> "আপনার ফসল"
                AppLanguage.HINDI -> "आपकी फसल"
                AppLanguage.ENGLISH -> "your crop"
            }
        }

        val uncertaintyBanner = when (language) {
            AppLanguage.BENGALI -> "আবহাওয়া পূর্বাভাস পরিবর্তনশীল — মাঠে কাজ শুরুর আগে স্থানীয় আকাশ ও মাটির আর্দ্রতা হাত দিয়ে দেখে নিশ্চিত হোন।"
            AppLanguage.HINDI -> "मौसम पूर्वानुमान बदल सकता है — खेत में कार्य से पहले स्थानीय आकाश और मिट्टी की नमी स्वयं जाँचें।"
            AppLanguage.ENGLISH -> "Forecasts carry uncertainty — verify local sky conditions and field moisture physically before fieldwork."
        }

        val soilModel = current.modelSoilMoistureM3PerM3
        val soilModelNote = if (soilModel != null) {
            when (language) {
                AppLanguage.BENGALI -> " (মডেল-ভিত্তিক মাটির আর্দ্রতা: ${String.format("%.2f", soilModel)} m³/m³ — সরাসরি সেন্সর নয়)।"
                AppLanguage.HINDI -> " (मॉडल-आधारित मिट्टी नमी अनुमान: ${String.format("%.2f", soilModel)} m³/m³ — प्रत्यक्ष सेंसर नहीं)।"
                AppLanguage.ENGLISH -> " (Model-estimated soil moisture: ${String.format("%.2f", soilModel)} m³/m³ — not a field sensor)."
            }
        } else ""

        // A. IRRIGATION MANAGEMENT
        val irrigationStatus = when {
            next48hRainMm >= config.heavyRainThresholdMm || (hasRainProb48h && maxRainProb48h >= 70) -> AdvisoryStatusLevel.AVOID
            next48hRainMm >= config.rainExpectedThresholdMm || (hasRainProb48h && maxRainProb48h >= config.highRainProbPct) -> AdvisoryStatusLevel.CAUTION
            else -> AdvisoryStatusLevel.FAVORABLE
        }
        val irrigationHeadline = when (irrigationStatus) {
            AdvisoryStatusLevel.AVOID -> tr(
                language,
                "আগামী ৪৮ ঘণ্টায় বৃষ্টির সম্ভাবনা (~${String.format("%.1f", next48hRainMm)} মিমি) — সেচ স্থগিত রাখুন",
                "अगले 48 घंटों में बारिश के संकेत (~${String.format("%.1f", next48hRainMm)} मिमी) — सिंचाई रोकें",
                "Rain likely within 48h (~${String.format("%.1f", next48hRainMm)} mm) — pause irrigation"
            )
            AdvisoryStatusLevel.CAUTION -> tr(
                language,
                "মাঝারি বৃষ্টির ইঙ্গিত ও তাপমাত্রা ${current.tempC.toInt()}°C — হালকা পর্যবেক্ষণ করুন",
                "हल्की बारिश के संकेत व तापमान ${current.tempC.toInt()}°C — मिट्टी जांचकर निर्णय लें",
                "Possible light rain & ${current.tempC.toInt()}°C — check soil before irrigating"
            )
            AdvisoryStatusLevel.FAVORABLE -> tr(
                language,
                "শুষ্ক আবহাওয়া — প্রয়োজন অনুযায়ী সেচ পরিকল্পনা করুন",
                "शुष्क मौसम — आवश्यकता अनुसार सिंचाई की योजना बनाएँ",
                "Dry window — schedule irrigation based on soil feel"
            )
        }
        val irrigationBody = buildString {
            append(
                when (irrigationStatus) {
                    AdvisoryStatusLevel.AVOID -> tr(
                        language,
                        "$cleanCrop (${cropStage.getLabel(language)}) জমিতে আজ সেচ না দেওয়াই নিরাপদ এবং জল নিকাশী নালা পরিষ্কার রাখুন।",
                        "$cleanCrop (${cropStage.getLabel(language)}) में आज सिंचाई टालें और जल निकासी नाली साफ रखें।",
                        "Hold irrigation for $cleanCrop (${cropStage.getLabel(language)}) and keep field drainage clear."
                    )
                    AdvisoryStatusLevel.CAUTION -> tr(
                        language,
                        "${soilType.getLabel(language)} ও ${irrigationMethod.getLabel(language)} পদ্ধতিতে আর্দ্রতা পরীক্ষা করে তবেই সেচ দিন।",
                        "${soilType.getLabel(language)} व ${irrigationMethod.getLabel(language)} पद्धति में जड़ क्षेत्र की नमी देखकर ही पानी दें।",
                        "Check root-zone moisture first for ${soilType.getLabel(language)} under ${irrigationMethod.getLabel(language)}."
                    )
                    AdvisoryStatusLevel.FAVORABLE -> tr(
                        language,
                        "সকাল বা সন্ধ্যায় ${irrigationMethod.getLabel(language)} পদ্ধতিতে হালকা সেচ দিলে বাষ্পীভবন কম হবে। জলের সঠিক পরিমাণ স্থানীয় মাটি ও KVK নির্দেশ অনুযায়ী ঠিক করুন।",
                        "सुबह या शाम ${irrigationMethod.getLabel(language)} से हल्की सिंचाई करने पर वाष्पीकरण कम होगा। मात्रा मिट्टी व KVK सलाह से तय करें।",
                        "Irrigate in early morning or evening via ${irrigationMethod.getLabel(language)} to minimize evaporation; confirm schedule with field need."
                    )
                }
            )
            if ((soilModel ?: 0.0) >= config.modelSoilMoistWetThreshold) {
                append(" ")
                append(
                    tr(
                        language,
                        "মডেল পূর্বাভাস অনুযায়ী ওপরের মাটি ইতিমধ্যে আর্দ্র থাকতে পারে।",
                        "मॉडल अनुमान के अनुसार ऊपरी मिट्टी पहले से नम हो सकती है।",
                        "Model indicates topsoil may already hold moisture."
                    )
                )
            }
            append(soilModelNote)
        }

        // B. WIND & RAIN FIELD-WORK TIMING (never issues universal spray approval or chemical instructions)
        val fieldWorkStale = snapshot.freshness == WeatherFreshnessState.CACHED_STALE ||
            snapshot.freshness == WeatherFreshnessState.UNAVAILABLE ||
            snapshot.fieldWork24h?.indicatorsEnabled == false
        val sprayStatus = when {
            fieldWorkStale || hasStormAlert || rainSum6h >= 1.0 || (maxRainProb6h ?: 0) >= 55 || windKmh > config.sprayMaxWindKmh || gustKmh > config.sprayMaxGustKmh ->
                AdvisoryStatusLevel.AVOID
            (maxRainProb6h ?: 0) >= config.sprayMaxRainProb6hPct || windKmh >= 10.0 || humidityPct >= config.sprayHighHumidityPct || current.tempC >= config.heatStressTempC ->
                AdvisoryStatusLevel.CAUTION
            else -> AdvisoryStatusLevel.CAUTION
        }
        val sprayHeadline = when {
            fieldWorkStale -> tr(
                language,
                "মাঠের কাজ নির্দেশক নিষ্ক্রিয় — আবহাওয়া তথ্য পুরনো বা অসম্পূর্ণ",
                "खेत कार्य संकेतक निष्क्रिय — मौसम डेटा पुराना या अधूरा है",
                "Field-work indicator disabled — weather data stale, missing, or too coarse"
            )
            sprayStatus == AdvisoryStatusLevel.AVOID -> tr(
                language,
                "দমকা হাওয়া (${windKmh.toInt()} কিমি/ঘণ্টা) বা বৃষ্টির ঝুঁকি — খোলা মাঠের সূক্ষ্ম কাজ স্থগিত রাখুন",
                "तेज हवा (${windKmh.toInt()} किमी/घंटा) या बारिश जोखिम — नाजुक खेत कार्य टालें",
                "Hold sensitive fieldwork — wind ${windKmh.toInt()} km/h or upcoming rain"
            )
            else -> tr(
                language,
                "বাতাস (${windKmh.toInt()} কিমি/ঘণ্টা) — স্থানীয় আকাশ ও KVK নির্দেশ দেখে সিদ্ধান্ত নিন",
                "हवा (${windKmh.toInt()} किमी/घंटा) — स्थानीय मौसम व KVK सलाह देखकर निर्णय लें",
                "Check local wind (${windKmh.toInt()} km/h) & field conditions before starting"
            )
        }
        val sprayBody = tr(
            language,
            "আবহাওয়া মডেল স্থানীয় ঝোড়ো হাওয়া বা হঠাৎ বৃষ্টি পুরোপুরি ধরতে নাও পারে। যেকোনো কৃষি কাজের সিদ্ধান্ত মাঠের প্রকৃত অবস্থা এবং অনুমোদিত KVK/বিশেষজ্ঞের পরামর্শ অনুযায়ী নিন।",
            "मौसम मॉडल स्थानीय हवा के झोंकों या अचानक बारिश को पूरी तरह नहीं दर्शा सकता। खेत का निर्णय स्थानीय परिस्थिति व KVK विशेषज्ञ की सलाह से लें।",
            "Forecast models do not capture micro-scale gusts or local showers. Confirm actual field conditions and consult authorized local KVK guidance before fieldwork."
        )

        // C. HARVESTING TIMING
        val harvestStatus = when {
            hasStormAlert || next3DaysRainMm >= config.heavyRainThresholdMm || (today?.rainProbabilityMaxPct ?: 0) >= 65 -> AdvisoryStatusLevel.AVOID
            next3DaysRainMm >= config.rainExpectedThresholdMm || humidityPct >= config.highStorageHumidityPct -> AdvisoryStatusLevel.CAUTION
            else -> AdvisoryStatusLevel.FAVORABLE
        }
        val harvestHeadline = when (harvestStatus) {
            AdvisoryStatusLevel.AVOID -> tr(
                language,
                "ঝড়বৃষ্টি বা ভারী বৃষ্টির পূর্বাভাস — কাটা পিছিয়ে দিন ও পাকা ফসল ঢেকে রাখুন",
                "आंधी-बारिश का पूर्वानुमान — कटाई टालें और पकी फसल ढकें",
                "Wet/storm risk ahead — delay harvest and protect mature crop"
            )
            AdvisoryStatusLevel.CAUTION -> tr(
                language,
                "হালকা বৃষ্টি বা আর্দ্রতা (${humidityPct}%) — রোদ দেখে অল্প অংশ কাটুন",
                "हल्की बारिश या उच्च नमी (${humidityPct}%) — मौसम देखकर कटाई करें",
                "Moisture/humidity (${humidityPct}%) — harvest only if drying shelter ready"
            )
            AdvisoryStatusLevel.FAVORABLE -> tr(
                language,
                "শুকনো পূর্বাভাস (${next3DaysRainMm.toInt()} মিমি/৩ দিন) — ফসল কাটা ও শুকানোর ভালো সুযোগ",
                "शुष्क पूर्वानुमान (${next3DaysRainMm.toInt()} मिमी/3 दिन) — कटाई व सुखाने के लिए अनुकूल",
                "Dry forecast window — favorable for harvesting & sun-drying"
            )
        }
        val harvestBody = if (cropStage == CropStageOption.HARVEST_MATURITY) {
            tr(
                language,
                "কাটা ফসল দ্রুত নিরাপদ স্থানে সরান এবং ত্রিপল বা শুকনো মাচা প্রস্তুত রাখুন।",
                "कटी हुई उपज तुरंत सुरक्षित स्थान पर ले जाएँ व तिरपाल तैयार रखें।",
                "Move cut produce quickly under shelter and keep tarpaulins handy against sudden showers."
            )
        } else {
            tr(
                language,
                "ফসল পরিপক্ক হলে পরবর্তী ৪৮–৭২ ঘণ্টা বৃষ্টির সম্ভাবনা কম দেখে কাটার পরিকল্পনা করুন।",
                "फसल पकने पर अगले 48-72 घंटों का शुष्क पूर्वानुमान देखकर ही कटाई योजना बनाएँ।",
                "Plan upcoming harvest around a 48–72h low-rain forecast window."
            )
        }

        // D. SEED SOWING & TRANSPLANTING
        val sowingStatus = when {
            hasStormAlert || next48hRainMm >= config.heavyRainThresholdMm -> AdvisoryStatusLevel.AVOID
            current.tempC >= config.heatStressTempC || current.tempC <= config.coldStressTempC || next48hRainMm >= 10.0 -> AdvisoryStatusLevel.CAUTION
            else -> AdvisoryStatusLevel.FAVORABLE
        }
        val sowingHeadline = when (sowingStatus) {
            AdvisoryStatusLevel.AVOID -> tr(
                language,
                "ভারী বৃষ্টির ঝুঁকি — বীজ ভেসে যাওয়া এড়াতে বপন/রোপণ অপেক্ষা করুন",
                "भारी बारिश जोखिम — बीज बहने से बचाने को बुवाई/रोपाई रोकें",
                "Heavy rain risk — delay sowing/transplanting to prevent washout"
            )
            AdvisoryStatusLevel.CAUTION -> tr(
                language,
                "তাপমাত্রা ${current.tempC.toInt()}°C বা বৃষ্টির ইঙ্গিত — উঁচু বেড ও হালকা ছায়ায় রোপণ করুন",
                "तापमान ${current.tempC.toInt()}°C या बारिश संकेत — मेड़/उठी क्यारी में सावधानी रखें",
                "Temp ${current.tempC.toInt()}°C / rain chance — use raised beds & drainage"
            )
            AdvisoryStatusLevel.FAVORABLE -> tr(
                language,
                "সহনীয় তাপমাত্রা (${current.tempC.toInt()}°C) — বীজ বপন ও চারা রোপণের উপযুক্ত",
                "अनुकूल तापमान (${current.tempC.toInt()}°C) — बुवाई और रोपाई के लिए अच्छा समय",
                "Suitable temp (${current.tempC.toInt()}°C) — good for sowing & transplanting"
            )
        }
        val sowingBody = tr(
            language,
            "${soilType.getLabel(language)} অনুযায়ী বীজ শোধন করে রোপণ করুন; প্রবল রোদে বিকেলে চারা বসানো ভালো।",
            "${soilType.getLabel(language)} के अनुसार बीज उपचार करें; तेज धूप में शाम के समय रोपाई बेहतर होती है।",
            "Treat seeds appropriately for ${soilType.getLabel(language)}; transplant seedlings during cooler evening hours."
        )

        // E. NURSERY & SEEDLING CARE
        val nurseryStatus = when {
            hasStormAlert || current.tempC >= config.heatStressTempC || next48hRainMm >= config.heavyRainThresholdMm -> AdvisoryStatusLevel.AVOID
            humidityPct >= config.sprayHighHumidityPct || current.tempC <= config.coldStressTempC || gustKmh >= 30.0 -> AdvisoryStatusLevel.CAUTION
            else -> AdvisoryStatusLevel.FAVORABLE
        }
        val nurseryHeadline = when {
            current.tempC >= config.heatStressTempC -> tr(
                language,
                "উচ্চ তাপ (${current.tempC.toInt()}°C) — নার্সারিতে শেড-নেট ও হালকা কুয়াশা স্প্রে জরুরি",
                "तेज गर्मी (${current.tempC.toInt()}°C) — नर्सरी में शेड-नेट व हल्की नमी जरूरी",
                "High heat (${current.tempC.toInt()}°C) — use shade-net & protect tender seedlings"
            )
            hasStormAlert || next48hRainMm >= config.heavyRainThresholdMm -> tr(
                language,
                "ঝড়বৃষ্টি সতর্কতা — নার্সারি বেডে পলিথিন ছাউনি ও নিকাশী নিশ্চিত করুন",
                "आंधी-बारिश चेतावनी — नर्सरी क्यारी को ढकें व जल निकासी बनाए रखें",
                "Storm/heavy rain watch — cover nursery beds and drain standing water"
            )
            humidityPct >= config.sprayHighHumidityPct -> tr(
                language,
                "উচ্চ আর্দ্রতা (${humidityPct}%) — চারা পচা (Damping-off) রোগের নজরদারি বাড়ান",
                "उच्च नमी (${humidityPct}%) — पौध गलन (डैम्पिंग-ऑफ) पर नजर रखें",
                "High humidity (${humidityPct}%) — watch seedlings for damping-off"
            )
            else -> tr(
                language,
                "নার্সারি চারা পরিচর্যার জন্য অনুকূল আবহাওয়া",
                "नर्सरी पौध देखभाल के लिए अनुकूल मौसम",
                "Favorable conditions for nursery & seedling care"
            )
        }
        val nurseryBody = tr(
            language,
            "চারার গোড়ায় জল জমতে দেবেন না। সুস্থ চারা নির্বাচন বা নার্সারি সহায়তার জন্য যাচাইকৃত নার্সারি বাজার দেখুন।",
            "पौध की जड़ों में पानी न रुकने दें। स्वस्थ पौध के लिए सत्यापित नर्सरी बाज़ार देखें।",
            "Prevent waterlogging in seedbeds; inspect leaves daily or consult verified nurseries for healthy stock."
        )

        // F. FERTILIZER APPLICATION
        val fertStatus = when {
            next48hRainMm >= 20.0 || maxRainProb48h >= 65 -> AdvisoryStatusLevel.AVOID
            rainSum6h >= 1.0 || current.tempC >= config.heatStressTempC -> AdvisoryStatusLevel.CAUTION
            else -> AdvisoryStatusLevel.FAVORABLE
        }
        val fertHeadline = when (fertStatus) {
            AdvisoryStatusLevel.AVOID -> tr(
                language,
                "বৃষ্টির আগে রাসায়নিক সার দেবেন না — পুষ্টি ধুয়ে যাওয়ার ঝুঁকি",
                "भारी बारिश से पहले खाद न डालें — पोषक तत्व बहने का खतरा",
                "Avoid fertilizer before heavy rain — high nutrient runoff risk"
            )
            AdvisoryStatusLevel.CAUTION -> tr(
                language,
                "আর্দ্রতা ও হালকা বৃষ্টির ইঙ্গিত — অল্প মাত্রায় ও বিকেলে প্রয়োগ করুন",
                "हल्की बारिश/गर्मी संकेत — संतुलित व शाम को प्रयोग करें",
                "Caution — split application or apply in cooler hours"
            )
            AdvisoryStatusLevel.FAVORABLE -> tr(
                language,
                "মাটিতে পরিমিত রস থাকলে টপ-ড্রেসিংয়ের ভালো সময়",
                "मिट्टी में हल्की नमी होने पर टॉप-ड्रेसिंग के लिए उपयुक्त",
                "Suitable for top-dressing when field soil is moist (not flooded)"
            )
        }
        val fertBody = tr(
            language,
            "জলমগ্ন জমিতে ইউরিয়া বা সার ছিটাবেন না। মাটির স্বাস্থ্য কার্ড (Soil Health Card) অনুযায়ী সার ব্যবহার করুন।",
            "जलभराव वाले खेत में उर्वरक न डालें। मृदा स्वास्थ्य कार्ड के अनुसार खाद का संतुलित उपयोग करें।",
            "Never apply top-dress fertilizer into standing water or parched cracked soil; follow Soil Health Card doses."
        )

        // G. MACHINERY & FIELD OPERATIONS
        val machStatus = when {
            hasStormAlert || next48hRainMm >= config.heavyRainThresholdMm || gustKmh >= 35.0 -> AdvisoryStatusLevel.AVOID
            rainSum6h >= config.machineryMudRainMm || windKmh > config.sprayMaxWindKmh -> AdvisoryStatusLevel.CAUTION
            else -> AdvisoryStatusLevel.FAVORABLE
        }
        val machHeadline = when (machStatus) {
            AdvisoryStatusLevel.AVOID -> tr(
                language,
                "কাদা বা দমকা হাওয়া (${gustKmh.toInt()} কিমি/ঘণ্টা) — ট্রাক্টর চালানো ঝুঁকিপূর্ণ",
                "गीली मिट्टी या तेज झोंके (${gustKmh.toInt()} किमी/घंटा) — मशीन संचालन टालें",
                "Muddy soil or strong gusts (${gustKmh.toInt()} km/h) — pause heavy machinery"
            )
            AdvisoryStatusLevel.CAUTION -> tr(
                language,
                "মাটির ধরন ও বাতাস দেখে টিলার/ট্রাক্টর চালান",
                "खेत की मजबूती व हवा जांचकर ट्रैक्टर चलाएँ",
                "Check field traction & wind before machinery work"
            )
            AdvisoryStatusLevel.FAVORABLE -> tr(
                language,
                "জমি চাষ, রোটাভেটর ও যন্ত্রপাতি ব্যবহারের উপযোগী আবহাওয়া",
                "जुताई, रोटावेटर व कृषि मशीनरी संचालन के लिए अनुकूल मौसम",
                "Good conditions for tractor tillage, harvesting & farm machinery"
            )
        }
        val machBody = tr(
            language,
            "ভেজা ${soilType.getLabel(language)}-তে ভারী যন্ত্র চালালে মাটি শক্ত হয়ে যায়; মাঠের অবস্থা বুঝে যন্ত্র ব্যবহার করুন।",
            "गीली ${soilType.getLabel(language)} में भारी मशीनरी से मिट्टी दबती है; खेत की स्थिति देखकर मशीन चलाएँ।",
            "Avoid compacting wet ${soilType.getLabel(language)} with heavy tractors; confirm firm field footing first."
        )

        // H. POST-HARVEST STORAGE & DRYING
        val storageStatus = when {
            humidityPct >= 85 || hasStormAlert -> AdvisoryStatusLevel.AVOID
            humidityPct >= config.highStorageHumidityPct || (today?.rainProbabilityMaxPct ?: 0) >= 50 -> AdvisoryStatusLevel.CAUTION
            else -> AdvisoryStatusLevel.FAVORABLE
        }
        val storageHeadline = when (storageStatus) {
            AdvisoryStatusLevel.AVOID -> tr(
                language,
                "অতিরিক্ত আর্দ্রতা (${humidityPct}%) — রোদে শুকানো বন্ধ ও ছত্রাক/পোকা প্রতিরোধ জরুরি",
                "अत्यधिक नमी (${humidityPct}%) — खुली धूप में न सुखाएँ, फफूंद से बचाएँ",
                "Very humid (${humidityPct}%) — avoid open drying; inspect stored grain for mold"
            )
            AdvisoryStatusLevel.CAUTION -> tr(
                language,
                "মাঝারি থেকে বেশি আর্দ্রতা (${humidityPct}%) — বস্তা কাঠের পাটাতনের ওপর রাখুন",
                "नमी अधिक (${humidityPct}%) — बोरियाँ लकड़ी के फट्टों पर रखें",
                "Elevated humidity (${humidityPct}%) — keep sacks off damp floors on pallets"
            )
            AdvisoryStatusLevel.FAVORABLE -> tr(
                language,
                "আর্দ্রতা স্বাভাবিক ও রোদ থাকায় ফসল শুকানো ও গুদামজাত করার উপযোগী",
                "नमी सामान्य व धूप होने से अनाज सुखाने व भंडारण के लिए अच्छा समय",
                "Good drying conditions — air out grain/spices and seal moisture-proof bags"
            )
        }
        val storageBody = tr(
            language,
            "দানা বা বীজ গুদামে তোলার আগে ভালোভাবে শুকিয়ে নিন, মেঝে থেকে উঁচুতে রাখুন এবং ছিদ্রহীন পলিথিন বা সুপার-গ্রেইন ব্যাগ ব্যবহার করুন।",
            "अनाज व बीज को भंडारण से पहले अच्छी तरह सुखाएँ, दीवार से दूर ऊँचाई पर रखें और वायुरोधी बैग प्रयोग करें।",
            "Dry harvested grain thoroughly before sealing, stack sacks on pallets away from walls, and inspect weekly."
        )

        return listOf(
            FarmWeatherAdvisoryItem(
                domain = WeatherOperationDomain.IRRIGATION,
                status = irrigationStatus,
                title = tr(language, "ক. সেচ ব্যবস্থাপনা", "क. सिंचाई प्रबंधन", "A. Irrigation Management"),
                headline = irrigationHeadline,
                recommendation = irrigationBody,
                uncertaintyNote = uncertaintyBanner,
                deepLinkTarget = AdvisoryDeepLinkTarget.FARMER_AI,
                deepLinkLabel = tr(language, "AI সেচ পরামর্শ", "AI सिंचाई सलाह", "Ask AI Irrigation")
            ),
            FarmWeatherAdvisoryItem(
                domain = WeatherOperationDomain.SPRAYING,
                status = sprayStatus,
                title = tr(language, "খ. বাতাস ও বৃষ্টি মাঠ পর্যবেক্ষণ", "ख. हवा व बारिश खेत मार्गदर्शन", "B. Wind & Rain Field Timing"),
                headline = sprayHeadline,
                recommendation = sprayBody,
                uncertaintyNote = uncertaintyBanner,
                deepLinkTarget = AdvisoryDeepLinkTarget.EXPERTS,
                deepLinkLabel = tr(language, "বিশেষজ্ঞ পরামর্শ", "विशेषज्ञ सलाह", "Ask KVK / Expert")
            ),
            FarmWeatherAdvisoryItem(
                domain = WeatherOperationDomain.HARVESTING,
                status = harvestStatus,
                title = tr(language, "গ. ফসল কাটার সময়সূচী", "ग. कटाई का समय", "C. Harvesting Timing"),
                headline = harvestHeadline,
                recommendation = harvestBody,
                uncertaintyNote = uncertaintyBanner,
                deepLinkTarget = AdvisoryDeepLinkTarget.PLANT_PROBLEM,
                deepLinkLabel = tr(language, "ফসল স্বাস্থ্য পরীক্ষা", "फसल स्वास्थ्य जाँच", "Check Crop Health")
            ),
            FarmWeatherAdvisoryItem(
                domain = WeatherOperationDomain.SEED_SOWING,
                status = sowingStatus,
                title = tr(language, "ঘ. বীজ বপন ও রোপণ", "घ. बुवाई व रोपाई", "D. Seed Sowing & Transplanting"),
                headline = sowingHeadline,
                recommendation = sowingBody,
                uncertaintyNote = uncertaintyBanner,
                deepLinkTarget = AdvisoryDeepLinkTarget.EXPERTS,
                deepLinkLabel = tr(language, "বিশেষজ্ঞ পরামর্শ", "कृषि विशेषज्ञ सलाह", "Consult Expert")
            ),
            FarmWeatherAdvisoryItem(
                domain = WeatherOperationDomain.NURSERY_CARE,
                status = nurseryStatus,
                title = tr(language, "ঙ. নার্সারি ও চারা পরিচর্যা", "ङ. नर्सरी व पौध देखभाल", "E. Nursery Care"),
                headline = nurseryHeadline,
                recommendation = nurseryBody,
                uncertaintyNote = uncertaintyBanner,
                deepLinkTarget = AdvisoryDeepLinkTarget.NURSERY_MARKET,
                deepLinkLabel = tr(language, "নার্সারি বাজার", "नर्सरी बाज़ार", "Browse Nurseries")
            ),
            FarmWeatherAdvisoryItem(
                domain = WeatherOperationDomain.FERTILIZER,
                status = fertStatus,
                title = tr(language, "চ. সার প্রয়োগ নির্দেশিকা", "च. उर्वरक उपयोग सलाह", "F. Fertilizer Application"),
                headline = fertHeadline,
                recommendation = fertBody,
                uncertaintyNote = uncertaintyBanner,
                deepLinkTarget = AdvisoryDeepLinkTarget.FARMER_AI,
                deepLinkLabel = tr(language, "AI সার পরামর্শ", "AI खाद सलाह", "Ask AI Nutrients")
            ),
            FarmWeatherAdvisoryItem(
                domain = WeatherOperationDomain.MACHINERY,
                status = machStatus,
                title = tr(language, "ছ. কৃষি যন্ত্রপাতি পরিচালনা", "छ. मशीनरी संचालन", "G. Machinery Operations"),
                headline = machHeadline,
                recommendation = machBody,
                uncertaintyNote = uncertaintyBanner,
                deepLinkTarget = AdvisoryDeepLinkTarget.MACHINERY_HUB,
                deepLinkLabel = tr(language, "যন্ত্রপাতি হাব", "मशीनरी हब", "Machinery Hub")
            ),
            FarmWeatherAdvisoryItem(
                domain = WeatherOperationDomain.STORAGE,
                status = storageStatus,
                title = tr(language, "জ. ফসল শুকানো ও সংরক্ষণ", "ज. कटाई उपरांत भंडारण", "H. Post-Harvest Storage"),
                headline = storageHeadline,
                recommendation = storageBody,
                uncertaintyNote = uncertaintyBanner,
                deepLinkTarget = AdvisoryDeepLinkTarget.EXPERTS,
                deepLinkLabel = tr(language, "গুদাম ও KVK সহায়তা", "भंडारण व KVK सलाह", "KVK Storage Help")
            ),
            run {
                val stormHeavyStatus = when {
                    hasStormAlert || next48hRainMm >= config.heavyRainThresholdMm -> AdvisoryStatusLevel.AVOID
                    maxRainProb48h >= 55 || gustKmh >= 28.0 -> AdvisoryStatusLevel.CAUTION
                    else -> AdvisoryStatusLevel.FAVORABLE
                }
                val stormHeadline = when (stormHeavyStatus) {
                    AdvisoryStatusLevel.AVOID -> tr(
                        language,
                        "বজ্রপাত ও ভারী বৃষ্টির ঝুঁকি — খোলা মাঠ ও গাছের নিচে থাকা বিপজ্জনক",
                        "आकाशीय बिजली व भारी बारिश जोखिम — खुले खेत या पेड़ के नीचे न रुकें",
                        "Thunderstorm / heavy rain risk — stay clear of open fields & trees"
                    )
                    AdvisoryStatusLevel.CAUTION -> tr(
                        language,
                        "মেঘ ও ঝোড়ো হাওয়ার সম্ভাবনা — রাডার ও নিকাশী নালা নজরদারিতে রাখুন",
                        "गरज-बदली व तेज हवा की संभावना — रडार व जल निकासी तैयार रखें",
                        "Storm / gust buildup possible — watch radar movement & clear field drains"
                    )
                    AdvisoryStatusLevel.FAVORABLE -> tr(
                        language,
                        "বর্তমানে বজ্রপাত বা অতি ভারী বৃষ্টির তীব্র সংকেত নেই",
                        "वर्तमान में आकाशीय बिजली या अति भारी बारिश का तीव्र संकेत नहीं",
                        "No immediate thunderstorm or heavy rainfall buildup indicated"
                    )
                }
                val stormBody = tr(
                    language,
                    "বজ্রপাতের সময় সেচের বৈদ্যুতিক পাম্প বন্ধ রাখুন, বড় গাছ ও ধাতব খুঁটি থেকে দূরে থাকুন এবং জমির আল ও জল নিকাশী নালা খোলা রাখুন।",
                    "बिजली चमकते समय सिंचाई पंप बंद करें, ऊँचे पेड़ व धातु के खंभों से दूर पक्के आश्रय में रहें और मेड़ की जल निकासी खुली रखें।",
                    "Switch off electric irrigation pumps during lightning, avoid standing under tall trees or metal poles, and keep field bund drainage outlets clear."
                )
                FarmWeatherAdvisoryItem(
                    domain = WeatherOperationDomain.THUNDERSTORM_HEAVY_RAIN,
                    status = stormHeavyStatus,
                    title = tr(language, "ঝ. ভারী বৃষ্টি ও বজ্রপাত সুরক্ষা", "झ. भारी बारिश व आकाशीय बिजली सुरक्षा", "I. Heavy Rain & Thunderstorm Safety"),
                    headline = stormHeadline,
                    recommendation = stormBody,
                    uncertaintyNote = uncertaintyBanner,
                    deepLinkTarget = AdvisoryDeepLinkTarget.FARMER_AI,
                    deepLinkLabel = tr(language, "AI সুরক্ষা নির্দেশিকা", "AI सुरक्षा सलाह", "Ask AI Safety")
                )
            }
        )
    }

    private fun tr(lang: AppLanguage, bn: String, hi: String, en: String): String = when (lang) {
        AppLanguage.BENGALI -> bn
        AppLanguage.HINDI -> hi
        AppLanguage.ENGLISH -> en
    }
}
