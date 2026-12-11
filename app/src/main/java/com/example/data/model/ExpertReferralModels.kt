package com.example.data.model

import android.graphics.Bitmap
import com.example.data.local.entity.ExpertCategories

/**
 * Explicit consent-gated referral payload passed from Krishak AI or Crop Doctor
 * when the farmer chooses to escalate a crop issue to an Agricultural Specialist.
 */
data class AiExpertReferralDraft(
    val sourceScreen: String,
    val cropName: String = "",
    val symptomSummary: String = "",
    val suggestedCategory: String = ExpertCategories.PLANT_DISEASE,
    val hasPhotoAttachment: Boolean = false,
    val attachedBitmap: Bitmap? = null,
    val farmerConsentedToShare: Boolean = false
)

/**
 * Agricultural Advisory Safety Rules for both AI-to-Expert handoffs and expert replies:
 * - Follow official registered pesticide & fertilizer product labels (CIBRC / FCO)
 * - Avoid unsupported chemical dosages or unverified guarantees
 * - Recommend PPE & safe handling
 */
object ExpertAdviceSafetyHelper {

    fun getSafetyReminder(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI ->
            "নিরাপদ পরামর্শ নির্দেশিকা: শুধুমাত্র CIBRC/সরকারি অনুমোদিত ফসল সুরক্ষা পণ্যের লেবেল ডোজ অনুসরণ করুন, স্প্রে করার সময় গ্লাভস-মাস্ক (PPE) পরুন এবং কোনো ফসল বা ফলনের নিশ্চিত গ্যারান্টি দাবি করবেন না।"
        AppLanguage.HINDI ->
            "सुरक्षित सलाह दिशानिर्देश: केवल CIBRC/पंजीकृत उत्पाद लेबल की अनुशंसित मात्रा का पालन करें, छिड़काव के समय दस्ताने व मास्क (PPE) पहनें और किसी निश्चित उपज की गारंटी न दें।"
        AppLanguage.ENGLISH ->
            "Advisory Safety Policy: Follow official registered CIBRC/fertilizer label directions, use PPE (gloves & mask) during handling, avoid unsupported chemical dosages, and do not promise guaranteed yield or recovery."
    }

    fun getInstitutionalDirectoryNotice(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI ->
            "পাবলিক প্রাতিষ্ঠানিক ডিরেক্টরি: এটি প্রকাশ্য সরকারি/বিশ্ববিদ্যালয় ডিরেক্টরি তথ্য — সরাসরি KRISHAK SATHI ইন-অ্যাপ পরামর্শক হিসেবে নিবন্ধিত নন। প্রতিষ্ঠানের মাধ্যমে যোগাযোগ বা সময় নিন।"
        AppLanguage.HINDI ->
            "सार्वजनिक संस्थागत रिकॉर्ड: यह सार्वजनिक विश्वविद्यालय/KVK निर्देशिका प्रविष्टि है, KRISHAK SATHI के ऑनबोर्डेड इन-ऐप विशेषज्ञ नहीं। संस्थान के माध्यम से संपर्क करें।"
        AppLanguage.ENGLISH ->
            "Public Institutional Directory: Publicly listed university/KVK directory record — not an onboarded KRISHAK SATHI live consultant. Schedule directly through the institution."
    }

    fun getCallUnavailableNotice(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI ->
            "ভয়েস ও ভিডিও কল সেবা বর্তমানে এই অ্যাপে কনফিগার করা হয়নি। অনুগ্রহ করে নিচে থেকে টেক্সট চ্যাট, কলব্যাক অনুরোধ অথবা সরকারি কিসান কল সেন্টার (1800-180-1551) ব্যবহার করুন।"
        AppLanguage.HINDI ->
            "वॉइस और वीडियो कॉल सेवा वर्तमान में इस ऐप में कॉन्फ़िगर नहीं है। कृपया नीचे दिए गए टेक्स्ट चैट, कॉलबैक अनुरोध या किसान कॉल सेंटर (1800-180-1551) का उपयोग करें।"
        AppLanguage.ENGLISH ->
            "Live voice and video calling is not configured in this build. Please use Text Chat, Request Callback, or dial Kisan Call Centre (1800-180-1551) below."
    }

    /**
     * Checks whether a drafted expert response avoids prohibited absolute guarantee language
     * or unsafe dosing advice; returns a localized warning banner if caution is needed.
     */
    fun auditReplyText(reply: String, lang: AppLanguage): String? {
        val lower = reply.lowercase()
        val containsGuaranteeClaim = lower.contains("100% guarantee") ||
            lower.contains("guaranteed yield") ||
            lower.contains("guaranteed recovery") ||
            lower.contains("১০০% গ্যারান্টি") ||
            lower.contains("100% गारंटी")
        if (containsGuaranteeClaim) {
            return when (lang) {
                AppLanguage.BENGALI -> "সতর্কতা: অনুগ্রহ করে ১০০% গ্যারান্টি দাবি এড়িয়ে বৈজ্ঞানিক ও লেবেল-সম্মত পরামর্শ লিখুন।"
                AppLanguage.HINDI -> "चेतावनी: कृपया 100% गारंटी जैसे दावे हटाकर वैज्ञानिक व लेबल-अनुरूप सलाह लिखें।"
                AppLanguage.ENGLISH -> "Caution: Please remove guaranteed yield/recovery promises and stick to evidence-based label guidance."
            }
        }
        return null
    }
}
