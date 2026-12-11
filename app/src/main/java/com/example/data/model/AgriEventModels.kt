package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class AgriEventCategory(
    val code: String,
    val titleBn: String,
    val titleHi: String,
    val titleEn: String,
    val emoji: String
) {
    AWARENESS_DAY(
        code = "AWARENESS_DAY",
        titleBn = "সচেতনতা দিবস",
        titleHi = "जागरूकता दिवस",
        titleEn = "Awareness Days",
        emoji = "🌍"
    ),
    HARVEST_FESTIVAL(
        code = "HARVEST_FESTIVAL",
        titleBn = "ফসল উৎসব",
        titleHi = "फसल उत्सव",
        titleEn = "Harvest Festivals",
        emoji = "🌾"
    ),
    EXHIBITION_MELA(
        code = "EXHIBITION_MELA",
        titleBn = "কৃষি প্রদর্শনী ও মেলা",
        titleHi = "कृषि प्रदर्शनी व मेला",
        titleEn = "Exhibitions & Melas",
        emoji = "🎪"
    ),
    GOVT_PROGRAM(
        code = "GOVT_PROGRAM",
        titleBn = "সরকারি কৃষি কর্মসূচি",
        titleHi = "सरकारी कृषि कार्यक्रम",
        titleEn = "Govt Programs",
        emoji = "🏛️"
    ),
    FARMER_TRAINING(
        code = "FARMER_TRAINING",
        titleBn = "কৃষক প্রশিক্ষণ ও কর্মশালা",
        titleHi = "किसान प्रशिक्षण व कार्यशाला",
        titleEn = "Farmer Training",
        emoji = "🎓"
    ),
    NURSERY_HORTICULTURE(
        code = "NURSERY_HORTICULTURE",
        titleBn = "নার্সারি ও উদ্যানপালন",
        titleHi = "नर्सरी व बागवानी",
        titleEn = "Nursery & Horticulture",
        emoji = "🌺"
    ),
    MACHINERY_DEMO(
        code = "MACHINERY_DEMO",
        titleBn = "যন্ত্রপাতি প্রদর্শনী",
        titleHi = "कृषि यंत्र प्रदर्शन",
        titleEn = "Machinery Demos",
        emoji = "🚜"
    );

    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> titleBn
        AppLanguage.HINDI -> titleHi
        AppLanguage.ENGLISH -> titleEn
    }

    companion object {
        fun fromCode(code: String?): AgriEventCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AWARENESS_DAY
    }
}

enum class EventRegionFocus(
    val code: String,
    val priorityRank: Int,
    val titleBn: String,
    val titleHi: String,
    val titleEn: String
) {
    NORTH_BENGAL(
        code = "NORTH_BENGAL",
        priorityRank = 1,
        titleBn = "উত্তরবঙ্গ ও শিলিগুড়ি",
        titleHi = "उत्तर बंगाल व सिलीगुड़ी",
        titleEn = "North Bengal & Siliguri"
    ),
    WEST_BENGAL(
        code = "WEST_BENGAL",
        priorityRank = 2,
        titleBn = "পশ্চিমবঙ্গ",
        titleHi = "पश्चिम बंगाल",
        titleEn = "West Bengal"
    ),
    SIKKIM(
        code = "SIKKIM",
        priorityRank = 3,
        titleBn = "সিকিম",
        titleHi = "सिक्किम",
        titleEn = "Sikkim"
    ),
    INDIA_NATIONAL(
        code = "INDIA_NATIONAL",
        priorityRank = 4,
        titleBn = "সমগ্র ভারত ও আন্তর্জাতিক",
        titleHi = "समग्र भारत व अंतर्राष्ट्रीय",
        titleEn = "Pan-India & Global"
    );

    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> titleBn
        AppLanguage.HINDI -> titleHi
        AppLanguage.ENGLISH -> titleEn
    }

    companion object {
        fun fromCode(code: String?): EventRegionFocus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: INDIA_NATIONAL
    }
}

enum class EventDateStatus(val wireValue: String) {
    CONFIRMED("CONFIRMED"),
    DATE_NOT_CONFIRMED("DATE_NOT_CONFIRMED");

    fun getBadgeLabel(lang: AppLanguage): String = when (this) {
        CONFIRMED -> when (lang) {
            AppLanguage.BENGALI -> "নিশ্চিত তারিখ"
            AppLanguage.HINDI -> "निश्चित तिथि"
            AppLanguage.ENGLISH -> "Confirmed Date"
        }
        DATE_NOT_CONFIRMED -> when (lang) {
            AppLanguage.BENGALI -> "তারিখ এখনও নির্ধারিত হয়নি"
            AppLanguage.HINDI -> "तिथि अभी निश्चित नहीं है"
            AppLanguage.ENGLISH -> "Date Not Confirmed"
        }
    }

    companion object {
        fun fromWire(value: String?): EventDateStatus =
            if (value.equals("CONFIRMED", ignoreCase = true)) CONFIRMED else DATE_NOT_CONFIRMED
    }
}

enum class EventLifecycleStatus(val wireValue: String) {
    DRAFT("DRAFT"),
    APPROVED("APPROVED"),
    PUBLISHED("PUBLISHED"),
    ARCHIVED("ARCHIVED");

    fun getLabel(lang: AppLanguage): String = when (this) {
        DRAFT -> when (lang) {
            AppLanguage.BENGALI -> "খসড়া"
            AppLanguage.HINDI -> "ड्राफ्ट"
            AppLanguage.ENGLISH -> "Draft"
        }
        APPROVED -> when (lang) {
            AppLanguage.BENGALI -> "অনুমোদিত"
            AppLanguage.HINDI -> "स्वीकृत"
            AppLanguage.ENGLISH -> "Approved"
        }
        PUBLISHED -> when (lang) {
            AppLanguage.BENGALI -> "প্রকাশিত"
            AppLanguage.HINDI -> "प्रकाशित"
            AppLanguage.ENGLISH -> "Published"
        }
        ARCHIVED -> when (lang) {
            AppLanguage.BENGALI -> "আর্কাইভ"
            AppLanguage.HINDI -> "संग्रहीत"
            AppLanguage.ENGLISH -> "Archived"
        }
    }

    companion object {
        fun fromWire(value: String?): EventLifecycleStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: PUBLISHED
    }
}

enum class EventMediaStatus(val wireValue: String) {
    APPROVED("APPROVED"),
    PENDING("PENDING"),
    RESTRICTED("RESTRICTED");

    companion object {
        fun fromWire(value: String?): EventMediaStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class EventGalleryCategory(
    val code: String,
    val titleBn: String,
    val titleHi: String,
    val titleEn: String
) {
    FARMERS("FARMERS", "কৃষক", "किसान", "Farmers"),
    CROPS("CROPS", "ফসল", "फसलें", "Crops"),
    HARVESTING("HARVESTING", "ফসল কাটা", "फसल कटाई", "Harvesting"),
    FLOWERS("FLOWERS", "ফুল", "फूल", "Flowers"),
    NURSERY("NURSERY", "নার্সারি", "नर्सरी", "Nursery"),
    MACHINERY("MACHINERY", "কৃষি যন্ত্রপাতি", "कृषि यंत्र", "Agricultural Machinery"),
    ORGANIC_FARMING("ORGANIC_FARMING", "জৈব চাষ", "जैविक खेती", "Organic Farming"),
    SOIL_CONSERVATION("SOIL_CONSERVATION", "মাটি সংরক্ষণ", "मृदा संरक्षण", "Soil Conservation"),
    FESTIVALS("FESTIVALS", "কৃষি উৎসব", "कृषि उत्सव", "Agriculture Festivals"),
    TRAINING("TRAINING", "কৃষক প্রশিক্ষণ", "किसान प्रशिक्षण", "Farmer Training"),
    EXHIBITIONS("EXHIBITIONS", "কৃষি প্রদর্শনী", "कृषि प्रदर्शनियाँ", "Agricultural Exhibitions");

    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> titleBn
        AppLanguage.HINDI -> titleHi
        AppLanguage.ENGLISH -> titleEn
    }

    companion object {
        fun fromCode(code: String?): EventGalleryCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CROPS
    }
}

enum class PosterTheme(
    val code: String,
    val titleBn: String,
    val titleHi: String,
    val titleEn: String,
    val bgTopHex: Long,
    val bgBottomHex: Long,
    val accentHex: Long,
    val textInkHex: Long
) {
    ROYAL_GREEN_GOLD(
        code = "ROYAL_GREEN_GOLD",
        titleBn = "রয়্যাল গ্রিন ও গোল্ড",
        titleHi = "रॉयल ग्रीन व गोल्ड",
        titleEn = "Royal Green & Gold",
        bgTopHex = 0xFF0A3222L,
        bgBottomHex = 0xFF146B45L,
        accentHex = 0xFFD6B56DL,
        textInkHex = 0xFFFFFFFFL
    ),
    NATURAL_AGRICULTURE(
        code = "NATURAL_AGRICULTURE",
        titleBn = "প্রাকৃতিক কৃষি",
        titleHi = "प्राकृतिक कृषि",
        titleEn = "Natural Agriculture",
        bgTopHex = 0xFF1B4332L,
        bgBottomHex = 0xFF40916CL,
        accentHex = 0xFFE9F4EBL,
        textInkHex = 0xFFFFFFFFL
    ),
    TRADITIONAL_HARVEST(
        code = "TRADITIONAL_HARVEST",
        titleBn = "ঐতিহ্যবাহী নবান্ন ও ফসল",
        titleHi = "पारंपरिक फसल उत्सव",
        titleEn = "Traditional Harvest Festival",
        bgTopHex = 0xFF5A2A0CL,
        bgBottomHex = 0xFF9C5418L,
        accentHex = 0xFFFDE68AL,
        textInkHex = 0xFFFFFBF2L
    ),
    MODERN_TECH(
        code = "MODERN_TECH",
        titleBn = "আধুনিক কৃষি প্রযুক্তি",
        titleHi = "आधुनिक कृषि तकनीक",
        titleEn = "Modern Agri Technology",
        bgTopHex = 0xFF0B2F3AL,
        bgBottomHex = 0xFF0F6B60L,
        accentHex = 0xFF86EFACL,
        textInkHex = 0xFFFFFFFFL
    ),
    FARMER_APPRECIATION(
        code = "FARMER_APPRECIATION",
        titleBn = "কৃষক সম্মাননা",
        titleHi = "किसान सम्मान",
        titleEn = "Farmer Appreciation",
        bgTopHex = 0xFF103D2BL,
        bgBottomHex = 0xFF2D5E40L,
        accentHex = 0xFFFACC15L,
        textInkHex = 0xFFF8F6EEL
    ),
    ENVIRONMENT_SUSTAINABILITY(
        code = "ENVIRONMENT_SUSTAINABILITY",
        titleBn = "পরিবেশ ও স্থায়িত্ব",
        titleHi = "पर्यावरण व स्थिरता",
        titleEn = "Environment & Sustainability",
        bgTopHex = 0xFF084C38L,
        bgBottomHex = 0xFF2F855AL,
        accentHex = 0xFFBBF7D0L,
        textInkHex = 0xFFFFFFFFL
    );

    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> titleBn
        AppLanguage.HINDI -> titleHi
        AppLanguage.ENGLISH -> titleEn
    }

    companion object {
        fun fromCode(code: String?): PosterTheme =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ROYAL_GREEN_GOLD
    }
}

enum class PosterFormat(
    val code: String,
    val widthPx: Int,
    val heightPx: Int,
    val titleBn: String,
    val titleHi: String,
    val titleEn: String,
    val specLabel: String
) {
    STORIES_1080X1920(
        code = "STORIES_1080X1920",
        widthPx = 1080,
        heightPx = 1920,
        titleBn = "স্টোরি / স্ট্যাটাস",
        titleHi = "स्टोरी / स्टेटस",
        titleEn = "Story Format",
        specLabel = "1080×1920"
    ),
    SOCIAL_1080X1350(
        code = "SOCIAL_1080X1350",
        widthPx = 1080,
        heightPx = 1350,
        titleBn = "সোশ্যাল পোস্ট",
        titleHi = "सोशल पोस्ट",
        titleEn = "Social Feed",
        specLabel = "1080×1350"
    ),
    SQUARE_1080X1080(
        code = "SQUARE_1080X1080",
        widthPx = 1080,
        heightPx = 1080,
        titleBn = "স্কোয়ার পোস্টার",
        titleHi = "स्क्वायर पोस्टर",
        titleEn = "Square Poster",
        specLabel = "1080×1080"
    ),
    BANNER_1920X1080(
        code = "BANNER_1920X1080",
        widthPx = 1920,
        heightPx = 1080,
        titleBn = "ওয়েবসাইট / স্টেজ ব্যানার",
        titleHi = "वेबसाइट / मंच बैनर",
        titleEn = "Wide Banner",
        specLabel = "1920×1080"
    ),
    PRINT_A4(
        code = "PRINT_A4",
        widthPx = 1240,
        heightPx = 1754,
        titleBn = "A4 প্রিন্ট পোস্টার",
        titleHi = "A4 प्रिंट पोस्टर",
        titleEn = "A4 Print Ready",
        specLabel = "A4 (1240×1754)"
    );

    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> titleBn
        AppLanguage.HINDI -> titleHi
        AppLanguage.ENGLISH -> titleEn
    }
}

enum class DownloadFileFormat(
    val ext: String,
    val mimeType: String,
    val label: String
) {
    PNG("png", "image/png", "PNG"),
    JPG("jpg", "image/jpeg", "JPG"),
    WEBP("webp", "image/webp", "WebP"),
    PDF("pdf", "application/pdf", "PDF"),
    MP4("mp4", "video/mp4", "MP4"),
    CSV("csv", "text/csv", "CSV"),
    ICS("ics", "text/calendar", "ICS Calendar"),
    ZIP("zip", "application/zip", "ZIP Pack")
}

data class AgriEventItem(
    val id: String,
    val titleBn: String,
    val titleHi: String,
    val titleEn: String,
    val subtitleBn: String,
    val subtitleHi: String,
    val subtitleEn: String,
    val descriptionBn: String,
    val descriptionHi: String,
    val descriptionEn: String,
    val categoryCode: String,
    val regionFocusCode: String,
    val stateName: String,
    val districtName: String,
    val venueBn: String,
    val venueHi: String,
    val venueEn: String,
    val organizerBn: String,
    val organizerHi: String,
    val organizerEn: String,
    val registrationInfoBn: String,
    val registrationInfoHi: String,
    val registrationInfoEn: String,
    val dateStatusWire: String,
    val confirmedDateIso: String = "", // e.g. "2026-12-23" when CONFIRMED; empty when DATE_NOT_CONFIRMED
    val isAnnualRecurring: Boolean = false,
    val recurringMonth: Int = 0, // 1..12
    val recurringDay: Int = 0,   // 1..31
    val eventTimeLabel: String = "",
    val lifecycleStatusWire: String = EventLifecycleStatus.PUBLISHED.wireValue,
    val isFeatured: Boolean = false,
    val downloadAllowed: Boolean = true,
    val officialSourceName: String = "",
    val officialSourceUrl: String = "",
    val posterThemeCode: String = PosterTheme.ROYAL_GREEN_GOLD.code,
    val drawableResName: String = "img_event_kisan_mela_1796296525523",
    val customPhotoUrl: String = "",
    val customPosterUrl: String = "",
    val updatedAtMillis: Long = 0L
) {
    fun category(): AgriEventCategory = AgriEventCategory.fromCode(categoryCode)
    fun regionFocus(): EventRegionFocus = EventRegionFocus.fromCode(regionFocusCode)
    fun dateStatus(): EventDateStatus = EventDateStatus.fromWire(dateStatusWire)
    fun lifecycleStatus(): EventLifecycleStatus = EventLifecycleStatus.fromWire(lifecycleStatusWire)
    fun posterTheme(): PosterTheme = PosterTheme.fromCode(posterThemeCode)

    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> titleBn.ifBlank { titleEn }
        AppLanguage.HINDI -> titleHi.ifBlank { titleEn }
        AppLanguage.ENGLISH -> titleEn.ifBlank { titleBn }
    }

    fun getSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> subtitleBn.ifBlank { subtitleEn }
        AppLanguage.HINDI -> subtitleHi.ifBlank { subtitleEn }
        AppLanguage.ENGLISH -> subtitleEn.ifBlank { subtitleBn }
    }

    fun getDescription(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> descriptionBn.ifBlank { descriptionEn }
        AppLanguage.HINDI -> descriptionHi.ifBlank { descriptionEn }
        AppLanguage.ENGLISH -> descriptionEn.ifBlank { descriptionBn }
    }

    fun getVenue(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> venueBn.ifBlank { venueEn }
        AppLanguage.HINDI -> venueHi.ifBlank { venueEn }
        AppLanguage.ENGLISH -> venueEn.ifBlank { venueBn }
    }

    fun getOrganizer(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> organizerBn.ifBlank { organizerEn }
        AppLanguage.HINDI -> organizerHi.ifBlank { organizerEn }
        AppLanguage.ENGLISH -> organizerEn.ifBlank { organizerBn }
    }

    fun getRegistrationInfo(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> registrationInfoBn.ifBlank { registrationInfoEn }
        AppLanguage.HINDI -> registrationInfoHi.ifBlank { registrationInfoEn }
        AppLanguage.ENGLISH -> registrationInfoEn.ifBlank { registrationInfoBn }
    }

    fun hasConfirmedDate(): Boolean =
        dateStatus() == EventDateStatus.CONFIRMED &&
            (confirmedDateIso.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) || (isAnnualRecurring && recurringMonth in 1..12 && recurringDay in 1..31))

    fun getDateDisplay(lang: AppLanguage): String {
        if (!hasConfirmedDate()) {
            return EventDateStatus.DATE_NOT_CONFIRMED.getBadgeLabel(lang)
        }
        val parts = confirmedDateIso.split("-")
        val monthNum = if (parts.size == 3) parts[1].toIntOrNull() ?: recurringMonth else recurringMonth
        val dayNum = if (parts.size == 3) parts[2].toIntOrNull() ?: recurringDay else recurringDay
        val yearStr = if (parts.size == 3 && !isAnnualRecurring) " ${parts[0]}" else ""
        val monthName = monthLabel(monthNum, lang)
        val suffix = if (isAnnualRecurring) {
            when (lang) {
                AppLanguage.BENGALI -> " (বার্ষিক)"
                AppLanguage.HINDI -> " (वार्षिक)"
                AppLanguage.ENGLISH -> " (Annual)"
            }
        } else ""
        return "$dayNum $monthName$yearStr$suffix".trim()
    }

    fun resolvedMonthOrZero(): Int {
        val parts = confirmedDateIso.split("-")
        return if (parts.size == 3) parts[1].toIntOrNull() ?: recurringMonth else recurringMonth
    }

    fun resolvedDayOrZero(): Int {
        val parts = confirmedDateIso.split("-")
        return if (parts.size == 3) parts[2].toIntOrNull() ?: recurringDay else recurringDay
    }

    @DrawableRes
    fun resolveDrawableResId(): Int = resolveEventDrawableResId(drawableResName)

    companion object {
        fun monthLabel(month: Int, lang: AppLanguage): String = when (month) {
            1 -> when (lang) { AppLanguage.BENGALI -> "জানুয়ারি"; AppLanguage.HINDI -> "जनवरी"; AppLanguage.ENGLISH -> "January" }
            2 -> when (lang) { AppLanguage.BENGALI -> "ফেব্রুয়ারি"; AppLanguage.HINDI -> "फ़रवरी"; AppLanguage.ENGLISH -> "February" }
            3 -> when (lang) { AppLanguage.BENGALI -> "মার্চ"; AppLanguage.HINDI -> "मार्च"; AppLanguage.ENGLISH -> "March" }
            4 -> when (lang) { AppLanguage.BENGALI -> "এপ্রিল"; AppLanguage.HINDI -> "अप्रैल"; AppLanguage.ENGLISH -> "April" }
            5 -> when (lang) { AppLanguage.BENGALI -> "মে"; AppLanguage.HINDI -> "मई"; AppLanguage.ENGLISH -> "May" }
            6 -> when (lang) { AppLanguage.BENGALI -> "জুন"; AppLanguage.HINDI -> "जून"; AppLanguage.ENGLISH -> "June" }
            7 -> when (lang) { AppLanguage.BENGALI -> "জুলাই"; AppLanguage.HINDI -> "जुलाई"; AppLanguage.ENGLISH -> "July" }
            8 -> when (lang) { AppLanguage.BENGALI -> "আগস্ট"; AppLanguage.HINDI -> "अगस्त"; AppLanguage.ENGLISH -> "August" }
            9 -> when (lang) { AppLanguage.BENGALI -> "সেপ্টেম্বর"; AppLanguage.HINDI -> "सितंबर"; AppLanguage.ENGLISH -> "September" }
            10 -> when (lang) { AppLanguage.BENGALI -> "অক্টোবর"; AppLanguage.HINDI -> "अक्टूबर"; AppLanguage.ENGLISH -> "October" }
            11 -> when (lang) { AppLanguage.BENGALI -> "নভেম্বর"; AppLanguage.HINDI -> "नवंबर"; AppLanguage.ENGLISH -> "November" }
            12 -> when (lang) { AppLanguage.BENGALI -> "ডিসেম্বর"; AppLanguage.HINDI -> "दिसंबर"; AppLanguage.ENGLISH -> "December" }
            else -> ""
        }
    }
}

data class EventPhotoAsset(
    val id: String,
    val categoryCode: String,
    val titleBn: String,
    val titleHi: String,
    val titleEn: String,
    val descriptionBn: String,
    val descriptionHi: String,
    val descriptionEn: String,
    val photographerSource: String,
    val licenseNotice: String,
    val uploadDateIso: String,
    val drawableResName: String,
    val remoteImageUrl: String = "",
    val mediaStatusWire: String = EventMediaStatus.APPROVED.wireValue,
    val downloadAllowed: Boolean = true,
    val relatedEventId: String = ""
) {
    fun category(): EventGalleryCategory = EventGalleryCategory.fromCode(categoryCode)
    fun mediaStatus(): EventMediaStatus = EventMediaStatus.fromWire(mediaStatusWire)
    fun canDownload(): Boolean = mediaStatus() == EventMediaStatus.APPROVED && downloadAllowed

    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> titleBn.ifBlank { titleEn }
        AppLanguage.HINDI -> titleHi.ifBlank { titleEn }
        AppLanguage.ENGLISH -> titleEn.ifBlank { titleBn }
    }

    fun getDescription(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> descriptionBn.ifBlank { descriptionEn }
        AppLanguage.HINDI -> descriptionHi.ifBlank { descriptionEn }
        AppLanguage.ENGLISH -> descriptionEn.ifBlank { descriptionBn }
    }

    @DrawableRes
    fun resolveDrawableResId(): Int = resolveEventDrawableResId(drawableResName)
}

data class EventVideoAsset(
    val id: String,
    val titleBn: String,
    val titleHi: String,
    val titleEn: String,
    val descriptionBn: String,
    val descriptionHi: String,
    val descriptionEn: String,
    val categoryCode: String,
    val regionFocusCode: String,
    val durationLabel: String,
    val sourceOrLicense: String,
    val thumbnailResName: String,
    val thumbnailUrl: String = "",
    val mp4Url: String = "",
    val mediaStatusWire: String = EventMediaStatus.APPROVED.wireValue,
    val downloadAllowed: Boolean = false
) {
    fun mediaStatus(): EventMediaStatus = EventMediaStatus.fromWire(mediaStatusWire)
    fun isPlayableMp4(): Boolean =
        mediaStatus() == EventMediaStatus.APPROVED &&
            (mp4Url.startsWith("https://", ignoreCase = true) || mp4Url.startsWith("content://", ignoreCase = true))

    fun canDownloadMp4(): Boolean = isPlayableMp4() && downloadAllowed

    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> titleBn.ifBlank { titleEn }
        AppLanguage.HINDI -> titleHi.ifBlank { titleEn }
        AppLanguage.ENGLISH -> titleEn.ifBlank { titleBn }
    }

    fun getDescription(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> descriptionBn.ifBlank { descriptionEn }
        AppLanguage.HINDI -> descriptionHi.ifBlank { descriptionEn }
        AppLanguage.ENGLISH -> descriptionEn.ifBlank { descriptionBn }
    }

    @DrawableRes
    fun resolveThumbnailResId(): Int = resolveEventDrawableResId(thumbnailResName)
}

enum class EventNotificationTopic(
    val code: String,
    val fcmTopic: String,
    val titleBn: String,
    val titleHi: String,
    val titleEn: String
) {
    AWARENESS_DAYS("awareness_days", "agri_events_awareness", "কৃষি সচেতনতা দিবস", "कृषि जागरूकता दिवस", "Agricultural Awareness Days"),
    HARVEST_FESTIVALS("harvest_festivals", "agri_events_festivals", "ফসল ও নবান্ন উৎসব", "फसल व कटाई उत्सव", "Harvest & Regional Festivals"),
    EXHIBITIONS_MELAS("exhibitions_melas", "agri_events_exhibitions", "কৃষি মেলা ও প্রদর্শনী", "कृषि मेला व प्रदर्शनी", "Agricultural Exhibitions & Kisan Melas"),
    FARMER_TRAINING("farmer_training", "agri_events_training", "কৃষক প্রশিক্ষণ ও কর্মশালা", "किसान प्रशिक्षण व कार्यशाला", "Farmer Training & Workshops"),
    NURSERY_HORTICULTURE("nursery_horticulture", "agri_events_nursery", "নার্সারি ও উদ্যানপালন অনুষ্ঠান", "नर्सरी व बागवानी कार्यक्रम", "Nursery & Horticulture Events"),
    GOVT_PROGRAMS("govt_programs", "agri_events_govt", "সরকারি কৃষি কর্মসূচি", "सरकारी कृषि कार्यक्रम", "Government Agri Programs");

    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> titleBn
        AppLanguage.HINDI -> titleHi
        AppLanguage.ENGLISH -> titleEn
    }
}

@DrawableRes
fun resolveEventDrawableResId(name: String): Int = when (name) {
    "img_event_kisan_mela_1796296525523" -> R.drawable.img_event_kisan_mela_1796296525523
    "img_event_nabanna_harvest_1796296527315" -> R.drawable.img_event_nabanna_harvest_1796296527315
    "img_event_soil_bee_nature_1796296526138" -> R.drawable.img_event_soil_bee_nature_1796296526138
    "img_event_farmer_training_1796296527293" -> R.drawable.img_event_farmer_training_1796296527293
    "img_event_horticulture_fair_1796296528005" -> R.drawable.img_event_horticulture_fair_1796296528005
    "img_royal_agri_hero_1795520197823" -> R.drawable.img_royal_agri_hero_1795520197823
    "img_rice_paddy_1794803719617" -> R.drawable.img_rice_paddy_1794803719617
    "img_rose_flower_1794803719416" -> R.drawable.img_rose_flower_1794803719416
    "img_marigold_flower_1794803720119" -> R.drawable.img_marigold_flower_1794803720119
    "img_nursery_saplings_tray_1795520198312" -> R.drawable.img_nursery_saplings_tray_1795520198312
    "img_citrus_orchard_fresh_1795520199038" -> R.drawable.img_citrus_orchard_fresh_1795520199038
    "img_tea_leaves_1793343045221" -> R.drawable.img_tea_leaves_1793343045221
    "img_mustard_crop_1794803721161" -> R.drawable.img_mustard_crop_1794803721161
    "img_mango_1793343080850" -> R.drawable.img_mango_1793343080850
    "img_turmeric_spice_1794803720155" -> R.drawable.img_turmeric_spice_1794803720155
    "img_video_soil_prep" -> R.drawable.img_video_soil_prep
    "img_video_paddy_irrigation" -> R.drawable.img_video_paddy_irrigation
    "img_video_seed_germination" -> R.drawable.img_video_seed_germination
    "mach_20_malkit_combine_harvester" -> R.drawable.mach_20_malkit_combine_harvester
    "mach_02_vst_shakti_130di_power_tiller" -> R.drawable.mach_02_vst_shakti_130di_power_tiller
    else -> R.drawable.img_event_kisan_mela_1796296525523
}
