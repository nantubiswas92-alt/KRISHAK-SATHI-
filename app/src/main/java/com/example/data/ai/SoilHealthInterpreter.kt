package com.example.data.ai

import com.example.data.local.entity.SoilHealthReportEntity
import com.example.data.model.AppLanguage
import java.util.UUID

enum class SoilParameterStatus {
    LOW,
    OPTIMAL,
    HIGH,
    VERY_HIGH,
    ACIDIC,
    ALKALINE,
    SALINE,
    NOT_TESTED
}

data class SoilHealthInput(
    val plotName: String = "",
    val cropId: String = "",
    val soilType: String = "",
    val ph: Double? = null,
    val ecDsM: Double? = null,
    val organicCarbonPct: Double? = null,
    val nitrogenKgHa: Double? = null,
    val phosphorusKgHa: Double? = null,
    val potassiumKgHa: Double? = null,
    val sulphurPpm: Double? = null,
    val zincPpm: Double? = null,
    val boronPpm: Double? = null,
    val ironPpm: Double? = null,
    val labName: String = "",
    val reportDate: String = ""
)

data class SoilParameterFinding(
    val key: String,
    val labelEn: String,
    val labelBn: String,
    val labelHi: String,
    val numericValue: Double?,
    val unit: String,
    val status: SoilParameterStatus,
    val noteEn: String,
    val noteBn: String,
    val noteHi: String
)

data class SoilHealthInterpretation(
    val findings: List<SoilParameterFinding>,
    val testedCount: Int,
    val summaryPromptBlock: String,
    val localizedReport: String,
    val nextSteps: String,
    val caveats: String
)

/**
 * Deterministic ICAR / NBSS&LUP soil health card interpreter.
 * Never fabricates omitted lab parameters; marks missing inputs explicitly as NOT_TESTED.
 */
object SoilHealthInterpreter {

    fun interpret(input: SoilHealthInput, language: AppLanguage): SoilHealthInterpretation {
        val isTea = input.cropId.equals("tea", ignoreCase = true)
        val findings = buildList {
            add(evaluatePh(input.ph, isTea))
            add(evaluateEc(input.ecDsM))
            add(evaluateOc(input.organicCarbonPct))
            add(evaluateNitrogen(input.nitrogenKgHa))
            add(evaluatePhosphorus(input.phosphorusKgHa))
            add(evaluatePotassium(input.potassiumKgHa))
            add(evaluateMicro("sulphur", "Sulphur (S)", "সালফার (S)", "सल्फर (S)", input.sulphurPpm, "ppm", 10.0, 25.0))
            add(evaluateMicro("zinc", "Zinc (Zn)", "জিঙ্ক (Zn)", "जिंक (Zn)", input.zincPpm, "ppm", 0.6, 2.0))
            add(evaluateMicro("boron", "Boron (B)", "বোরন (B)", "बोरॉन (B)", input.boronPpm, "ppm", 0.5, 1.5))
            add(evaluateMicro("iron", "Iron (Fe)", "আয়রন (Fe)", "आयरन (Fe)", input.ironPpm, "ppm", 4.5, 20.0))
        }

        val testedCount = findings.count { it.status != SoilParameterStatus.NOT_TESTED }
        val nextSteps = buildNextSteps(findings, isTea, language)
        val caveats = when (language) {
            AppLanguage.BENGALI -> "সতর্কতা: যে মানগুলো পরীক্ষাগারের রিপোর্টে নেই সেগুলোকে NOT_TESTED হিসেবে রাখা হয়েছে। কোনো রাসায়নিক সার বা চুন/জিপসামের চূড়ান্ত মাত্রা প্রয়োগের আগে আপনার স্থানীয় KVK বা মাটি পরীক্ষা কেন্দ্রের অনুমোদিত ডোজ যাচাই করুন।"
            AppLanguage.HINDI -> "सावधानी: जो मान लैब रिपोर्ट में नहीं दिए गए हैं उन्हें NOT_TESTED रखा गया है। किसी भी रासायनिक उर्वरक या चूना/जिप्सम की सटीक मात्रा डालने से पहले अपने नजदीकी KVK या मृदा परीक्षण केंद्र से पुष्टि करें।"
            AppLanguage.ENGLISH -> "Caution: Any omitted lab readings remain marked NOT_TESTED and are never guessed. Confirm exact lime, gypsum, or fertilizer dosages with your local KVK or Soil Health Card officer before field application."
        }

        val localizedReport = buildString {
            val header = when (language) {
                AppLanguage.BENGALI -> "🧪 মাটির স্বাস্থ্য কার্ড বিশ্লেষণ (${input.plotName.ifBlank { "জমি" }})"
                AppLanguage.HINDI -> "🧪 मृदा स्वास्थ्य कार्ड विश्लेषण (${input.plotName.ifBlank { "खेत" }})"
                AppLanguage.ENGLISH -> "🧪 Soil Health Card Interpretation (${input.plotName.ifBlank { "Farm Plot" }})"
            }
            append(header).append("\n")
            if (input.labName.isNotBlank() || input.reportDate.isNotBlank()) {
                append("${input.labName.ifBlank { "Lab" }} • ${input.reportDate.ifBlank { "Date N/A" }}\n")
            }
            append("\n")
            findings.forEach { f ->
                val label = when (language) {
                    AppLanguage.BENGALI -> f.labelBn
                    AppLanguage.HINDI -> f.labelHi
                    AppLanguage.ENGLISH -> f.labelEn
                }
                val note = when (language) {
                    AppLanguage.BENGALI -> f.noteBn
                    AppLanguage.HINDI -> f.noteHi
                    AppLanguage.ENGLISH -> f.noteEn
                }
                val valStr = if (f.numericValue != null) {
                    "${f.numericValue}${if (f.unit.isNotBlank()) " ${f.unit}" else ""}"
                } else {
                    "NOT_TESTED"
                }
                append("• $label: $valStr [${f.status.name}] — $note\n")
            }
            append("\n").append(nextSteps).append("\n\n").append(caveats)
        }

        val summaryPromptBlock = buildString {
            append("[ICAR SOIL HEALTH REPORT INTERPRETER DATA — NEVER FABRICATE MISSING LAB VALUES]:\n")
            if (input.plotName.isNotBlank()) append("- Plot: ${input.plotName}\n")
            if (input.cropId.isNotBlank()) append("- Target CropId: ${input.cropId}\n")
            if (input.soilType.isNotBlank()) append("- Soil Type: ${input.soilType}\n")
            if (input.labName.isNotBlank()) append("- Lab: ${input.labName} (${input.reportDate.ifBlank { "N/A" }})\n")
            findings.forEach { f ->
                val valText = f.numericValue?.let { "$it ${f.unit}".trim() } ?: "NOT_TESTED"
                append("- ${f.labelEn}: $valText (${f.status.name}) -> ${f.noteEn}\n")
            }
            append("- RULE: Any parameter listed as NOT_TESTED above was not provided by the lab. Explicitly state NOT_TESTED and NEVER invent numbers.\n")
        }

        return SoilHealthInterpretation(
            findings = findings,
            testedCount = testedCount,
            summaryPromptBlock = summaryPromptBlock,
            localizedReport = localizedReport,
            nextSteps = nextSteps,
            caveats = caveats
        )
    }

    fun toEntity(
        reportId: String = "soil_${UUID.randomUUID().toString().take(12)}",
        userId: String,
        input: SoilHealthInput,
        language: AppLanguage
    ): SoilHealthReportEntity {
        val interp = interpret(input, language)
        return SoilHealthReportEntity(
            id = reportId,
            userId = userId.ifBlank { "guest" },
            plotName = input.plotName.trim().ifBlank { "My Farm Plot" },
            cropId = input.cropId.trim(),
            soilType = input.soilType.trim(),
            ph = input.ph,
            ecDsM = input.ecDsM,
            organicCarbonPct = input.organicCarbonPct,
            nitrogenKgHa = input.nitrogenKgHa,
            phosphorusKgHa = input.phosphorusKgHa,
            potassiumKgHa = input.potassiumKgHa,
            sulphurPpm = input.sulphurPpm,
            zincPpm = input.zincPpm,
            boronPpm = input.boronPpm,
            ironPpm = input.ironPpm,
            labName = input.labName.trim(),
            reportDate = input.reportDate.trim(),
            interpretationSummary = interp.localizedReport
        )
    }

    private fun evaluatePh(ph: Double?, isTea: Boolean): SoilParameterFinding {
        if (ph == null) return notTested("ph", "Soil pH", "মাটির pH", "मिट्टी का pH", "")
        val status = if (isTea) {
            when {
                ph < 4.5 -> SoilParameterStatus.ACIDIC
                ph <= 5.5 -> SoilParameterStatus.OPTIMAL
                else -> SoilParameterStatus.ALKALINE
            }
        } else {
            when {
                ph < 5.5 -> SoilParameterStatus.ACIDIC
                ph <= 7.5 -> SoilParameterStatus.OPTIMAL
                else -> SoilParameterStatus.ALKALINE
            }
        }
        val (noteEn, noteBn, noteHi) = when (status) {
            SoilParameterStatus.OPTIMAL -> Triple(
                if (isTea) "Ideal acidic pH range (4.5–5.5) for tea roots." else "Neutral/ideal pH (5.5–7.5) for most crops.",
                if (isTea) "চা গাছের জন্য উপযুক্ত অম্লীয় pH (৪.৫–৫.৫)।" else "অধিকাংশ ফসলের জন্য আদর্শ pH মাত্রা (৫.৫–৭.৫)।",
                if (isTea) "चाय की जड़ों के लिए उपयुक्त अम्लीय pH (4.5–5.5)।" else "अधिकांश फसलों के लिए उपयुक्त pH स्तर (5.5–7.5)।"
            )
            SoilParameterStatus.ACIDIC -> Triple(
                if (isTea) "Strongly acidic (<4.5); verify KVK dolomite guidance before liming tea." else "Acidic soil (<5.5); consider agricultural lime/dolomite per KVK dose.",
                if (isTea) "অতিরিক্ত অম্লতা (<৪.৫); চায়ের জমিতে KVK-র পরামর্শ নিয়ে ডোলোমাইট বিচার করুন।" else "অম্লীয় মাটি (<৫.৫); KVK-র পরামর্শে চুন/ডোলোমাইট ব্যবহার বিবেচনা করুন।",
                if (isTea) "अत्यधिक अम्लीय (<4.5); चाय में डोलोमाइट के लिए KVK सलाह लें।" else "अम्लीय मिट्टी (<5.5); KVK की सलाह पर कृषि चूना/डोलोमाइट पर विचार करें।"
            )
            else -> Triple(
                if (isTea) "Too high for tea (>5.5); avoid liming and maintain organic mulch." else "Alkaline soil (>7.5); add well-rotted FYM/compost and check gypsum need at KVK.",
                if (isTea) "চায়ের জন্য বেশি pH (>৫.৫); চুন দেবেন না, জৈব মাল্চ বজায় রাখুন।" else "ক্ষারীয় মাটি (>৭.৫); পচা গোবর সার/কম্পোস্ট দিন ও KVK-তে জিপসাম যাচাই করুন।",
                if (isTea) "चाय के लिए अधिक pH (>5.5); चूना न डालें, जैविक मल्च बढ़ाएं।" else "क्षारीय मिट्टी (>7.5); सड़ी गोबर खाद डालें और KVK से जिप्सम की जांच कराएं।"
            )
        }
        return SoilParameterFinding("ph", "Soil pH", "মাটির pH", "मिट्टी का pH", ph, "", status, noteEn, noteBn, noteHi)
    }

    private fun evaluateEc(ec: Double?): SoilParameterFinding {
        if (ec == null) return notTested("ec", "Electrical Conductivity (EC)", "লবণাক্ততা (EC)", "विद्युत चालकता (EC)", "dS/m")
        val status = when {
            ec <= 1.0 -> SoilParameterStatus.OPTIMAL
            ec <= 2.0 -> SoilParameterStatus.HIGH
            else -> SoilParameterStatus.SALINE
        }
        val (en, bn, hi) = when (status) {
            SoilParameterStatus.OPTIMAL -> Triple("Safe non-saline EC (≤1.0 dS/m).", "স্বাভাবিক ও নিরাপদ মাত্রা (≤১.০ dS/m)।", "सामान्य और सुरक्षित स्तर (≤1.0 dS/m)।")
            SoilParameterStatus.HIGH -> Triple("Slightly elevated salts (1.0–2.0 dS/m); maintain drainage.", "সামান্য লবণ বেশি (১.০–২.০ dS/m); জল নিকাশী ভালো রাখুন।", "लवण स्तर थोड़ा अधिक (1.0–2.0 dS/m); जल निकासी सुधारें।")
            else -> Triple("Saline (>2.0 dS/m); leach with good water & drainage, consult KVK.", "উচ্চ লবণাক্ততা (>২.০ dS/m); জল নিকাশী ও KVK পরামর্শ জরুরি।", "उच्च लवणता (>2.0 dS/m); बेहतर जल निकासी और KVK सलाह लें।")
        }
        return SoilParameterFinding("ec", "Electrical Conductivity (EC)", "লবণাক্ততা (EC)", "विद्युत चालकता (EC)", ec, "dS/m", status, en, bn, hi)
    }

    private fun evaluateOc(oc: Double?): SoilParameterFinding {
        if (oc == null) return notTested("oc", "Organic Carbon (OC)", "জৈব কার্বন (OC)", "जैविक कार्बन (OC)", "%")
        val status = when {
            oc < 0.5 -> SoilParameterStatus.LOW
            oc <= 0.75 -> SoilParameterStatus.OPTIMAL
            else -> SoilParameterStatus.HIGH
        }
        val (en, bn, hi) = when (status) {
            SoilParameterStatus.LOW -> Triple("Low (<0.5%); enrich soil with FYM, vermicompost, or green manuring.", "কম (<০.৫%); গোবর সার, কেঁচো সার বা সবুজ সার বাড়ান।", "कम (<0.5%); गोबर खाद, वर्मीकम्पोस्ट या हरी खाद बढ़ाएं।")
            SoilParameterStatus.OPTIMAL -> Triple("Medium/adequate organic carbon (0.5–0.75%).", "মাঝারি ও ভালো জৈব কার্বন (০.৫–০.৭৫%)।", "मध्यम/पर्याप्त जैविक कार्बन (0.5–0.75%)।")
            else -> Triple("High organic carbon (>0.75%); continue balanced organic recycling.", "উচ্চ জৈব কার্বন (>০.৭৫%); জৈব পদার্থ বজায় রাখুন।", "उच्च जैविक कार्बन (>0.75%); जैविक संतुलन बनाए रखें।")
        }
        return SoilParameterFinding("oc", "Organic Carbon (OC)", "জৈব কার্বন (OC)", "जैविक कार्बन (OC)", oc, "%", status, en, bn, hi)
    }

    private fun evaluateNitrogen(n: Double?): SoilParameterFinding {
        if (n == null) return notTested("n", "Available Nitrogen (N)", "নাইট্রোজেন (N)", "नाइट्रोजन (N)", "kg/ha")
        val status = when {
            n < 280.0 -> SoilParameterStatus.LOW
            n <= 560.0 -> SoilParameterStatus.OPTIMAL
            else -> SoilParameterStatus.HIGH
        }
        val (en, bn, hi) = when (status) {
            SoilParameterStatus.LOW -> Triple("Low (<280 kg/ha); use split doses plus green manure/biofertilizer.", "কম (<২৮০ kg/ha); ধাপে ধাপে নাইট্রোজেন ও জৈব সার দিন।", "कम (<280 kg/ha); विभाजित खुराक और जैव उर्वरक दें।")
            SoilParameterStatus.OPTIMAL -> Triple("Medium/adequate N (280–560 kg/ha).", "পর্যাপ্ত মাত্রা (২৮০–৫৬০ kg/ha)।", "मध्यम/पर्याप्त मात्रा (280–560 kg/ha)।")
            else -> Triple("High N (>560 kg/ha); avoid excess urea to prevent lodging & pests.", "বেশি (>৫৬০ kg/ha); অতিরিক্ত ইউরিয়া দেবেন না।", "अधिक (>560 kg/ha); अतिरिक्त यूरिया से बचें।")
        }
        return SoilParameterFinding("n", "Available Nitrogen (N)", "নাইট্রোজেন (N)", "नाइट्रोजन (N)", n, "kg/ha", status, en, bn, hi)
    }

    private fun evaluatePhosphorus(p: Double?): SoilParameterFinding {
        if (p == null) return notTested("p", "Available Phosphorus (P)", "ফসফরাস (P)", "फॉस्फोरस (P)", "kg/ha")
        val status = when {
            p < 10.0 -> SoilParameterStatus.LOW
            p <= 25.0 -> SoilParameterStatus.OPTIMAL
            else -> SoilParameterStatus.HIGH
        }
        val (en, bn, hi) = when (status) {
            SoilParameterStatus.LOW -> Triple("Low (<10 kg/ha); apply basal phosphorus/PSB near root zone.", "কম (<১০ kg/ha); বীজ বপনের সময় ফসফরাস ও PSB ব্যবহার করুন।", "कम (<10 kg/ha); बुवाई के समय फॉस्फोरस और PSB दें।")
            SoilParameterStatus.OPTIMAL -> Triple("Adequate available P (10–25 kg/ha).", "সঠিক মাত্রা (১০–২৫ kg/ha)।", "सही स्तर (10–25 kg/ha)।")
            else -> Triple("High P (>25 kg/ha); reduce extra phosphatic fertilizer.", "বেশি (>২৫ kg/ha); বাড়তি ফসফেট সার কমিয়ে দিন।", "अधिक (>25 kg/ha); अतिरिक्त फॉस्फेट उर्वरक कम करें।")
        }
        return SoilParameterFinding("p", "Available Phosphorus (P)", "ফসফরাস (P)", "फॉस्फोरस (P)", p, "kg/ha", status, en, bn, hi)
    }

    private fun evaluatePotassium(k: Double?): SoilParameterFinding {
        if (k == null) return notTested("k", "Available Potassium (K)", "পটাশিয়াম (K)", "पोटाशियम (K)", "kg/ha")
        val status = when {
            k < 110.0 -> SoilParameterStatus.LOW
            k <= 280.0 -> SoilParameterStatus.OPTIMAL
            else -> SoilParameterStatus.HIGH
        }
        val (en, bn, hi) = when (status) {
            SoilParameterStatus.LOW -> Triple("Low (<110 kg/ha); improves stress tolerance when supplemented.", "কম (<১১০ kg/ha); রোগ প্রতিরোধ ক্ষমতা বাড়াতে পরিমিত পটাশ দিন।", "कम (<110 kg/ha); रोग प्रतिरोधक क्षमता के लिए संतुलित पोटाश दें।")
            SoilParameterStatus.OPTIMAL -> Triple("Adequate available K (110–280 kg/ha).", "সঠিক মাত্রা (১১০–২৮০ kg/ha)।", "पर्याप्त मात्रा (110–280 kg/ha)।")
            else -> Triple("High K (>280 kg/ha); cut excess potash application.", "বেশি (>২৮০ kg/ha); অতিরিক্ত পটাশ সার এড়িয়ে চলুন।", "अधिक (>280 kg/ha); अतिरिक्त पोटाश न डालें।")
        }
        return SoilParameterFinding("k", "Available Potassium (K)", "পটাশিয়াম (K)", "पोटाशियम (K)", k, "kg/ha", status, en, bn, hi)
    }

    private fun evaluateMicro(
        key: String,
        labelEn: String,
        labelBn: String,
        labelHi: String,
        value: Double?,
        unit: String,
        lowCutoff: Double,
        highCutoff: Double
    ): SoilParameterFinding {
        if (value == null) return notTested(key, labelEn, labelBn, labelHi, unit)
        val status = when {
            value < lowCutoff -> SoilParameterStatus.LOW
            value <= highCutoff -> SoilParameterStatus.OPTIMAL
            else -> SoilParameterStatus.HIGH
        }
        val (en, bn, hi) = when (status) {
            SoilParameterStatus.LOW -> Triple(
                "Deficient (<$lowCutoff $unit); consult KVK for targeted micronutrient schedule.",
                "ঘাটতি (<$lowCutoff $unit); KVK পরামর্শে নির্দিষ্ট অনুখাদ্য প্রয়োগ করুন।",
                "कमी (<$lowCutoff $unit); KVK की सलाह पर सूक्ष्म पोषक तत्व दें।"
            )
            SoilParameterStatus.OPTIMAL -> Triple(
                "Sufficient ($lowCutoff–$highCutoff $unit).",
                "পর্যাপ্ত মাত্রা ($lowCutoff–$highCutoff $unit)।",
                "पर्याप्त स्तर ($lowCutoff–$highCutoff $unit)।"
            )
            else -> Triple(
                "Above threshold (>$highCutoff $unit); do not over-apply micronutrient.",
                "প্রয়োজনের বেশি (>$highCutoff $unit); বাড়তি অনুখাদ্য দেবেন না।",
                "अधिक स्तर (>$highCutoff $unit); अतिरिक्त सूक्ष्म पोषक न डालें।"
            )
        }
        return SoilParameterFinding(key, labelEn, labelBn, labelHi, value, unit, status, en, bn, hi)
    }

    private fun notTested(
        key: String,
        labelEn: String,
        labelBn: String,
        labelHi: String,
        unit: String
    ) = SoilParameterFinding(
        key = key,
        labelEn = labelEn,
        labelBn = labelBn,
        labelHi = labelHi,
        numericValue = null,
        unit = unit,
        status = SoilParameterStatus.NOT_TESTED,
        noteEn = "Not tested / omitted in report",
        noteBn = "পরীক্ষিত নয় / রিপোর্টে উল্লেখ নেই",
        noteHi = "परीक्षण नहीं किया गया / रिपोर्ट में नहीं"
    )

    private fun buildNextSteps(
        findings: List<SoilParameterFinding>,
        isTea: Boolean,
        language: AppLanguage
    ): String {
        val lows = findings.filter { it.status == SoilParameterStatus.LOW || it.status == SoilParameterStatus.ACIDIC }
        val highs = findings.filter { it.status == SoilParameterStatus.HIGH || it.status == SoilParameterStatus.ALKALINE || it.status == SoilParameterStatus.SALINE }
        return when (language) {
            AppLanguage.BENGALI -> buildString {
                append("📌 পরবর্তী পদক্ষেপ:\n")
                if (lows.isNotEmpty()) {
                    append("• যে উপাদান কম/অম্লীয়: ${lows.joinToString(", ") { it.labelBn }}\n")
                }
                if (highs.isNotEmpty()) {
                    append("• যে উপাদান বেশি/ক্ষারীয়: ${highs.joinToString(", ") { it.labelBn }}\n")
                }
                append("• প্রতি ২–৩ বছরে একবার সরকারি মাটি স্বাস্থ্য কার্ড পরীক্ষা করান এবং জৈব পদার্থ বাড়ান।")
                if (isTea) append(" (চায়ের বাগানে pH ৪.৫–৫.৫ বজায় রাখুন।)")
            }
            AppLanguage.HINDI -> buildString {
                append("📌 अगले कदम:\n")
                if (lows.isNotEmpty()) {
                    append("• कम या अम्लीय तत्व: ${lows.joinToString(", ") { it.labelHi }}\n")
                }
                if (highs.isNotEmpty()) {
                    append("• अधिक या क्षारीय तत्व: ${highs.joinToString(", ") { it.labelHi }}\n")
                }
                append("• हर 2–3 वर्ष में मृदा स्वास्थ्य कार्ड जांच कराएं और जैविक खाद का उपयोग बढ़ाएं।")
                if (isTea) append(" (चाय बागान के लिए pH 4.5–5.5 बनाए रखें।)")
            }
            AppLanguage.ENGLISH -> buildString {
                append("📌 Practical Next Steps:\n")
                if (lows.isNotEmpty()) {
                    append("• Focus areas (low/acidic): ${lows.joinToString(", ") { it.labelEn }}\n")
                }
                if (highs.isNotEmpty()) {
                    append("• Moderation areas (high/alkaline/saline): ${highs.joinToString(", ") { it.labelEn }}\n")
                }
                append("• Pair compost/FYM with targeted nutrients and re-test every 2–3 years at a Soil Health Card lab.")
                if (isTea) append(" (Maintain acidic pH 4.5–5.5 for tea plots.)")
            }
        }
    }
}
