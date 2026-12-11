package com.example.data.datasource

import com.example.data.local.entity.ExpertArticleEntity
import com.example.data.local.entity.ExpertCategories
import com.example.data.local.entity.ExpertEntity
import com.example.data.local.entity.ExpertVerificationTier
import com.example.data.model.AppLanguage

data class GovtAgriSupportResource(
    val id: String,
    val nameBn: String,
    val nameHi: String,
    val nameEn: String,
    val subtitleBn: String,
    val subtitleHi: String,
    val subtitleEn: String,
    val helplineNumber: String = "",
    val officialUrl: String,
    val availabilityNoteBn: String,
    val availabilityNoteHi: String,
    val availabilityNoteEn: String
) {
    fun getName(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> nameBn
        AppLanguage.HINDI -> nameHi
        AppLanguage.ENGLISH -> nameEn
    }

    fun getSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> subtitleBn
        AppLanguage.HINDI -> subtitleHi
        AppLanguage.ENGLISH -> subtitleEn
    }

    fun getAvailability(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> availabilityNoteBn
        AppLanguage.HINDI -> availabilityNoteHi
        AppLanguage.ENGLISH -> availabilityNoteEn
    }
}

/**
 * Authoritative public institutional agricultural directory records (ICAR, KVK, UBKV, State Agri Dept)
 * plus evidence-based educational guides & verified govt support resources.
 *
 * Honesty guarantee:
 * - Public institutional records are tagged strictly as INSTITUTIONAL_DIRECTORY.
 * - Zero synthetic ratings, reviews, fees, personal phones, or "Online Now" badges are fabricated.
 */
object InstitutionalAgriDirectory {

    val starterDirectoryEntries: List<ExpertEntity> = listOf(
        // 1. Uttar Banga Krishi Viswavidyalaya (UBKV) Public Head of Departments Directory
        ExpertEntity(
            id = "ubkv_ayon_roy",
            name = "Prof. Ayon Roy",
            designation = "Professor & Head, Department of Plant Pathology",
            qualification = "",
            category = ExpertCategories.PLANT_DISEASE,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-UBKV-PATH-01",
            institution = "Uttar Banga Krishi Viswavidyalaya (UBKV), Pundibari, Cooch Behar",
            languages = "বাংলা, English, हिन्दी",
            districtsServed = "Cooch Behar, Jalpaiguri, Alipurduar, Darjeeling, Uttar Dinajpur, Dakshin Dinajpur, Malda",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🏛️",
            supportedCrops = "Potato, Paddy, Tomato, Vegetables, Spices",
            specializedProblems = "Fungal & Bacterial Plant Diseases, Late Blight, Wilt, Soil-borne Pathogens",
            phone = "",
            email = "",
            bio = "Public Head of Department directory listing from the Department of Plant Pathology, UBKV Pundibari. Contact and advisory schedules are managed directly through the university department.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "UBKV Official Head of Departments Directory (ubkv.ac.in/head-of-departments/)",
            lastVerifiedDate = "2026-09",
            consultationHours = "",
            officialPortalUrl = "https://www.ubkv.ac.in/head-of-departments/",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),
        ExpertEntity(
            id = "ubkv_shyamal_sahoo",
            name = "Prof. Shyamal Kumar Sahoo",
            designation = "Professor & Head, Department of Agricultural Entomology",
            qualification = "",
            category = ExpertCategories.ENTOMOLOGY,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-UBKV-ENTO-02",
            institution = "Uttar Banga Krishi Viswavidyalaya (UBKV), Pundibari, Cooch Behar",
            languages = "বাংলা, English, हिन्दी",
            districtsServed = "Cooch Behar, Jalpaiguri, Alipurduar, Darjeeling, Uttar Dinajpur, Malda",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🏛️",
            supportedCrops = "Paddy, Vegetables, Oilseeds, Fruits, Pulses",
            specializedProblems = "Integrated Pest Management (IPM), Crop Insect Pests, Beneficial Insects",
            phone = "",
            email = "",
            bio = "Public Head of Department directory listing from the Department of Agricultural Entomology, UBKV Pundibari. Schedule advisory visits through official university channels.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "UBKV Official Head of Departments Directory (ubkv.ac.in/head-of-departments/)",
            lastVerifiedDate = "2026-09",
            consultationHours = "",
            officialPortalUrl = "https://www.ubkv.ac.in/head-of-departments/",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),
        ExpertEntity(
            id = "ubkv_ganesh_banik",
            name = "Dr. Ganesh Chandra Banik",
            designation = "Head of Department, Department of Soil Science & Agricultural Chemistry",
            qualification = "",
            category = ExpertCategories.SOIL_SCIENCE,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-UBKV-SOIL-03",
            institution = "Uttar Banga Krishi Viswavidyalaya (UBKV), Pundibari, Cooch Behar",
            languages = "বাংলা, English",
            districtsServed = "Cooch Behar, Jalpaiguri, Alipurduar, Uttar Dinajpur, Dakshin Dinajpur, Malda",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🏛️",
            supportedCrops = "Field Crops, Vegetables, Tea, Oilseeds",
            specializedProblems = "Soil Fertility, Acid Soil Management, Soil Health & Nutrient Availability",
            phone = "",
            email = "",
            bio = "Public Head of Department directory listing from the Department of Soil Science & Agricultural Chemistry, UBKV Pundibari.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "UBKV Official Head of Departments Directory (ubkv.ac.in/head-of-departments/)",
            lastVerifiedDate = "2026-09",
            consultationHours = "",
            officialPortalUrl = "https://www.ubkv.ac.in/head-of-departments/",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),
        ExpertEntity(
            id = "ubkv_ranjit_chatterjee",
            name = "Prof. Ranjit Chatterjee",
            designation = "Professor & Head, Department of Vegetable & Spice Crops",
            qualification = "",
            category = ExpertCategories.VEGETABLE_SPECIALIST,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-UBKV-VEG-04",
            institution = "Faculty of Horticulture, Uttar Banga Krishi Viswavidyalaya (UBKV)",
            languages = "বাংলা, English, हिन्दी",
            districtsServed = "Cooch Behar, Jalpaiguri, Alipurduar, Darjeeling, Malda",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🏛️",
            supportedCrops = "Tomato, Brinjal, Cabbage, Cauliflower, Chilli, Ginger, Turmeric",
            specializedProblems = "Vegetable Cultivation, Protected Horticulture, Spice Crop Management",
            phone = "",
            email = "",
            bio = "Public Head of Department directory listing from the Department of Vegetable & Spice Crops, Faculty of Horticulture, UBKV Pundibari.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "UBKV Official Head of Departments Directory (ubkv.ac.in/head-of-departments/)",
            lastVerifiedDate = "2026-09",
            consultationHours = "",
            officialPortalUrl = "https://www.ubkv.ac.in/head-of-departments/",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),
        ExpertEntity(
            id = "ubkv_indrajit_sarkar",
            name = "Prof. Indrajit Sarkar",
            designation = "Professor & Head, Department of Floriculture, Medicinal & Aromatic Plants",
            qualification = "",
            category = ExpertCategories.FLOWER_CULTIVATION,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-UBKV-FLOR-05",
            institution = "Faculty of Horticulture, Uttar Banga Krishi Viswavidyalaya (UBKV)",
            languages = "বাংলা, English",
            districtsServed = "Darjeeling, Kalimpong, Cooch Behar, Jalpaiguri, Nadia",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🏛️",
            supportedCrops = "Marigold, Rose, Tuberose, Gladiolus, Orchids, Medicinal Herbs",
            specializedProblems = "Commercial Floriculture, Hill Ornamental Crops, Medicinal & Aromatic Plant Propagation",
            phone = "",
            email = "",
            bio = "Public Head of Department directory listing from the Department of Floriculture, Medicinal & Aromatic Plants, UBKV Pundibari.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "UBKV Official Head of Departments Directory (ubkv.ac.in/head-of-departments/)",
            lastVerifiedDate = "2026-09",
            consultationHours = "",
            officialPortalUrl = "https://www.ubkv.ac.in/head-of-departments/",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),
        ExpertEntity(
            id = "ubkv_biplab_mitra",
            name = "Prof. Biplab Mitra",
            designation = "Professor & Head, Department of Agronomy",
            qualification = "",
            category = ExpertCategories.CROP_PRODUCTION,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-UBKV-AGRO-06",
            institution = "Uttar Banga Krishi Viswavidyalaya (UBKV), Pundibari, Cooch Behar",
            languages = "বাংলা, English, हिन्दी",
            districtsServed = "Cooch Behar, Jalpaiguri, Alipurduar, Uttar Dinajpur, Dakshin Dinajpur, Malda",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🏛️",
            supportedCrops = "Rice, Wheat, Maize, Mustard, Potato, Jute",
            specializedProblems = "Conservation Agriculture, Cropping Systems, Zero Tillage, Nutrient & Weed Management",
            phone = "",
            email = "",
            bio = "Public Head of Department directory listing from the Department of Agronomy, UBKV Pundibari.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "UBKV Official Head of Departments Directory (ubkv.ac.in/head-of-departments/)",
            lastVerifiedDate = "2026-09",
            consultationHours = "",
            officialPortalUrl = "https://www.ubkv.ac.in/head-of-departments/",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),
        ExpertEntity(
            id = "ubkv_prodyut_paul",
            name = "Prof. Prodyut Kumar Paul",
            designation = "Head of Department, Department of Pomology & Post Harvest Technology",
            qualification = "",
            category = ExpertCategories.FRUIT_SPECIALIST,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-UBKV-POMO-07",
            institution = "Faculty of Horticulture, Uttar Banga Krishi Viswavidyalaya (UBKV)",
            languages = "বাংলা, English, हिन्दी",
            districtsServed = "Malda, Cooch Behar, Jalpaiguri, Alipurduar, Darjeeling, Uttar Dinajpur, Dakshin Dinajpur",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🏛️",
            supportedCrops = "Mango, Pineapple, Litchi, Banana, Mandarin Orange, Citrus, Jackfruit",
            specializedProblems = "Fruit Orchard Management, Pomology, Post-Harvest Handling & Storage",
            phone = "",
            email = "",
            bio = "Public Head of Department directory listing from the Department of Pomology & Post Harvest Technology, Faculty of Horticulture, UBKV Pundibari.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "UBKV Official Head of Departments Directory (ubkv.ac.in/head-of-departments/)",
            lastVerifiedDate = "2026-09",
            consultationHours = "",
            officialPortalUrl = "https://www.ubkv.ac.in/head-of-departments/",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),
        ExpertEntity(
            id = "ubkv_tuhin_roy",
            name = "Prof. Tuhin Narayan Roy",
            designation = "Head of Department, Department of Agricultural Economics",
            qualification = "",
            category = ExpertCategories.AGRI_ECONOMICS,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-UBKV-ECON-08",
            institution = "Uttar Banga Krishi Viswavidyalaya (UBKV), Pundibari, Cooch Behar",
            languages = "বাংলা, English, हिन्दी",
            districtsServed = "Cooch Behar, Jalpaiguri, Alipurduar, Darjeeling, Uttar Dinajpur, Dakshin Dinajpur, Malda",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🏛️",
            supportedCrops = "Field Crops, Vegetables, Jute, Tea, Horticulture",
            specializedProblems = "Farm Management Economics, Agricultural Marketing, Cost-Benefit & Crop Value Chains",
            phone = "",
            email = "",
            bio = "Public Head of Department directory listing from the Department of Agricultural Economics, UBKV Pundibari.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "UBKV Official Head of Departments Directory (ubkv.ac.in/head-of-departments/)",
            lastVerifiedDate = "2026-09",
            consultationHours = "",
            officialPortalUrl = "https://www.ubkv.ac.in/head-of-departments/",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),

        // 2. Krishi Vigyan Kendras (ICAR-KVK North Bengal Network)
        ExpertEntity(
            id = "kvk_darjeeling",
            name = "Darjeeling Krishi Vigyan Kendra (ICAR-UBKV)",
            designation = "District Agricultural Advisory & Farmer Training Centre",
            qualification = "ICAR-Approved Krishi Vigyan Kendra",
            category = ExpertCategories.HILL_FARMING,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-KVK-DARJ-07",
            institution = "Kalimpong / Darjeeling KVK, UBKV & ICAR Zone V",
            languages = "বাংলা, English, हिन्दी",
            districtsServed = "Darjeeling, Kalimpong, Kurseong, Mirik",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "⛰️",
            supportedCrops = "Large Cardamom, Mandarin Orange, Ginger, Organic Vegetables, Floriculture",
            specializedProblems = "Hill Terrace Agronomy, Citrus Decline, Ginger Soft Rot, Organic Hill Certification",
            phone = "",
            email = "",
            bio = "Official district KVK centre serving hill farmers with on-farm demonstrations, soil testing, and frontline extension training.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "ICAR KVK Official Portal (kvk.icar.gov.in)",
            lastVerifiedDate = "2026-09",
            consultationHours = "Working Days — Contact through District KVK Office / Kisan Sarathi",
            officialPortalUrl = "https://kvk.icar.gov.in",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),
        ExpertEntity(
            id = "kvk_cooch_behar",
            name = "Cooch Behar Krishi Vigyan Kendra (UBKV)",
            designation = "District Agricultural Advisory, Soil Testing & Seed Training",
            qualification = "ICAR-Approved Krishi Vigyan Kendra",
            category = ExpertCategories.AGRI_EXTENSION,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-KVK-COB-08",
            institution = "Cooch Behar KVK, Pundibari, UBKV",
            languages = "বাংলা, English, हिन्दी",
            districtsServed = "Cooch Behar, Dinhata, Mathabhanga, Tufanganj, Mekhliganj",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🌾",
            supportedCrops = "Aman & Boro Paddy, Potato, Jute, Mustard, Winter Vegetables, Livestock",
            specializedProblems = "Frontline Extension, Seed Production, Soil Health Card Testing, Farmer Field Schools",
            phone = "",
            email = "",
            bio = "Official district KVK attached to UBKV Pundibari for technical farmer training, demonstrations, and seed advisory.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "ICAR KVK Official Portal (kvk.icar.gov.in)",
            lastVerifiedDate = "2026-09",
            consultationHours = "Working Days — Contact through District KVK Office / Kisan Sarathi",
            officialPortalUrl = "https://kvk.icar.gov.in",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),
        ExpertEntity(
            id = "kvk_uttar_dinajpur",
            name = "Uttar Dinajpur Krishi Vigyan Kendra (UBKV)",
            designation = "District Agricultural Extension & Livestock Advisory",
            qualification = "ICAR-Approved Krishi Vigyan Kendra",
            category = ExpertCategories.PLANT_NUTRITION,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-KVK-UD-09",
            institution = "Uttar Dinajpur KVK, Chopra, UBKV",
            languages = "বাংলা, English, हिन्दी",
            districtsServed = "Uttar Dinajpur, Raiganj, Islampur, Chopra, Kaliaganj",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🌿",
            supportedCrops = "Maize, Paddy, Potato, Jute, Pineapple, Dairy & Poultry",
            specializedProblems = "Balanced Fertilizer Use, Maize Fall Armyworm Advisory, Pineapple Cultivation",
            phone = "",
            email = "",
            bio = "Official ICAR-UBKV district extension center providing scientific crop, soil, and allied enterprise advisories.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "ICAR KVK Official Portal (kvk.icar.gov.in)",
            lastVerifiedDate = "2026-09",
            consultationHours = "Working Days — Contact through District KVK Office / Kisan Sarathi",
            officialPortalUrl = "https://kvk.icar.gov.in",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),
        ExpertEntity(
            id = "kvk_dakshin_dinajpur",
            name = "Dakshin Dinajpur Krishi Vigyan Kendra (UBKV)",
            designation = "District Agricultural Advisory & Aquaculture Extension",
            qualification = "ICAR-Approved Krishi Vigyan Kendra",
            category = ExpertCategories.FISHERIES,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-KVK-DD-10",
            institution = "Dakshin Dinajpur KVK, Majhian, UBKV",
            languages = "বাংলা, English",
            districtsServed = "Dakshin Dinajpur, Balurghat, Gangarampur, Patiram",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🐟",
            supportedCrops = "Paddy, Mustard, Pulses, Vegetables, Composite Fish Farming",
            specializedProblems = "Integrated Rice-Fish Farming, Pond Water Quality, Oilseed & Pulse Productivity",
            phone = "",
            email = "",
            bio = "Official ICAR-UBKV KVK center supporting Dakshin Dinajpur farmers with crop diversification and composite aquaculture advisory.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "ICAR KVK Official Portal (kvk.icar.gov.in)",
            lastVerifiedDate = "2026-09",
            consultationHours = "Working Days — Contact through District KVK Office / Kisan Sarathi",
            officialPortalUrl = "https://kvk.icar.gov.in",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),
        ExpertEntity(
            id = "kvk_malda",
            name = "Malda Krishi Vigyan Kendra (UBKV)",
            designation = "Horticulture, Mango Orchard & District Agricultural Advisory",
            qualification = "ICAR-Approved Krishi Vigyan Kendra",
            category = ExpertCategories.FRUIT_SPECIALIST,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-KVK-MLD-11",
            institution = "Malda KVK, Ratua, UBKV",
            languages = "বাংলা, English, हिन्दी",
            districtsServed = "Malda, English Bazar, Ratua, Chanchal, Gazole",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🥭",
            supportedCrops = "Mango (Himsagar, Fazli, Langra), Litchi, Maize, Paddy, Pulses, Vegetables",
            specializedProblems = "Mango Hopper & Fruit Fly Control, Orchard Canopy Management, Post-Harvest Care",
            phone = "",
            email = "",
            bio = "Official ICAR-UBKV KVK center in Malda specializing in mango orchard health, fruit crop pests, and frontline farmer training.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "ICAR KVK Official Portal (kvk.icar.gov.in)",
            lastVerifiedDate = "2026-09",
            consultationHours = "Working Days — Contact through District KVK Office / Kisan Sarathi",
            officialPortalUrl = "https://kvk.icar.gov.in",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),

        // 3. ICAR & State Department Public Directory Entries
        ExpertEntity(
            id = "icar_atari_kolkata",
            name = "ICAR-ATARI Kolkata (Zone V Extension Network)",
            designation = "Regional Agricultural Technology Application Research Institute",
            qualification = "ICAR National Extension Zone V",
            category = ExpertCategories.CLIMATE_SMART_AGRI,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-ICAR-ATARI-12",
            institution = "ICAR-ATARI Zone V, Salt Lake, Kolkata",
            languages = "বাংলা, English, हिन्दी",
            districtsServed = "All West Bengal Districts, Andaman & Nicobar, Odisha",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🌦️",
            supportedCrops = "Climate-Resilient Crops, Rice, Pulses, Oilseeds, Integrated Farming",
            specializedProblems = "NICRA Climate-Resilient Practices, District KVK Coordination, Technology Assessment",
            phone = "",
            email = "",
            bio = "Public institutional listing for ICAR-ATARI Zone V coordinating KVK agricultural technology outreach and climate-resilient village programmes.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "ICAR Official Network (icar.org.in)",
            lastVerifiedDate = "2026-09",
            consultationHours = "Official Working Hours via Portal",
            officialPortalUrl = "https://icar.org.in",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "INSTITUTION_OFFICE"
        ),
        ExpertEntity(
            id = "wb_agri_matir_katha",
            name = "Dept. of Agriculture, Govt. of West Bengal (Matir Katha)",
            designation = "State Agricultural Advisory & Block Krishak Bandhu Support",
            qualification = "State Government Agriculture Department",
            category = ExpertCategories.SEED_NURSERY,
            yearsExperience = 0,
            registrationId = "PUBLIC-DIR-WB-AGRI-13",
            institution = "Department of Agriculture, Government of West Bengal",
            languages = "বাংলা, English",
            districtsServed = "All West Bengal Blocks & Districts",
            availabilityStatus = "INSTITUTION_DIRECTORY",
            consultationFee = "",
            isVerified = false,
            rating = 0.0,
            reviewCount = 0,
            photoAvatar = "🏛️",
            supportedCrops = "Paddy, Potato, Mustard, Jute, Pulses, Vegetables",
            specializedProblems = "Block-level Crop Advisories, Seed Certification, Micro-Irrigation & Soil Testing",
            phone = "1800-180-1551",
            email = "",
            bio = "Official State Department of Agriculture advisory resource connecting farmers with Block ADA offices and Kisan Call Centre 1800-180-1551.",
            verificationTier = ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
            verificationSource = "Govt. of West Bengal Official Portal (wb.gov.in)",
            lastVerifiedDate = "2026-09",
            consultationHours = "Kisan Call Centre: 6:00 AM – 10:00 PM Daily (Toll-Free)",
            officialPortalUrl = "https://wb.gov.in",
            regionState = "West Bengal",
            inAppConsultationEnabled = false,
            ownerConsentStatus = "PUBLIC_DIRECTORY_RECORD",
            consultationMethodsCsv = "GOVT_HELPLINE"
        )
    )

    val govtSupportResources: List<GovtAgriSupportResource> = listOf(
        GovtAgriSupportResource(
            id = "govt_kcc",
            nameBn = "কিসান কল সেন্টার (Kisan Call Centre)",
            nameHi = "किसान कॉल सेंटर (Kisan Call Centre)",
            nameEn = "Kisan Call Centre (Dept. of Agriculture & Farmers Welfare)",
            subtitleBn = "টোল-ফ্রি কৃষি বিশেষজ্ঞ হেল্পলাইন — ২২টি ভারতীয় ভাষায় সরাসরি পরামর্শ",
            subtitleHi = "टोल-फ्री कृषि विशेषज्ञ हेल्पलाइन — 22 भारतीय भाषाओं में सीधी सलाह",
            subtitleEn = "Toll-free national agricultural helpline across 22 Indian languages",
            helplineNumber = "18001801551",
            officialUrl = "https://dackkms.gov.in",
            availabilityNoteBn = "প্রতিদিন সকাল ৬টা থেকে রাত ১০টা (সপ্তাহে ৭ দিন বিনামূল্যে)",
            availabilityNoteHi = "प्रतिदिन सुबह 6:00 बजे से रात 10:00 बजे तक (निःशुल्क)",
            availabilityNoteEn = "Daily 6:00 AM – 10:00 PM (Toll-Free 1800-180-1551)"
        ),
        GovtAgriSupportResource(
            id = "govt_kisan_sarathi",
            nameBn = "কিসান সারথি পোর্টাল (ICAR Kisan Sarathi)",
            nameHi = "किसान सारथी पोर्टल (ICAR Kisan Sarathi)",
            nameEn = "Kisan Sarathi — ICAR & MeitY Digital Advisory",
            subtitleBn = "নিকটস্থ KVK কৃষি বিজ্ঞানীদের কাছ থেকে ব্যক্তিগত ফসল ও পশুপালন পরামর্শ",
            subtitleHi = "नजदीकी KVK कृषि वैज्ञानिकों से फसल व पशुपालन पर सीधी सलाह",
            subtitleEn = "Connects farmers directly with KVK scientists for local advisories",
            officialUrl = "https://kisansarathi.in",
            availabilityNoteBn = "অফিসিয়াল ICAR পোর্টাল ও নিবন্ধিত KVK নেটওয়ার্ক",
            availabilityNoteHi = "आधिकारिक ICAR पोर्टल एवं पंजीकृत KVK नेटवर्क",
            availabilityNoteEn = "Official ICAR portal & district KVK network"
        ),
        GovtAgriSupportResource(
            id = "govt_kvk_portal",
            nameBn = "কৃষি বিজ্ঞান কেন্দ্র পোর্টাল (ICAR KVK Portal)",
            nameHi = "कृषि विज्ञान केंद्र पोर्टल (ICAR KVK Portal)",
            nameEn = "Krishi Vigyan Kendra (KVK) National Portal",
            subtitleBn = "আপনার জেলার KVK অফিস, মাটি পরীক্ষা কেন্দ্র ও কৃষক প্রশিক্ষণ সূচি খুঁজুন",
            subtitleHi = "अपने जिले का KVK केंद्र, मिट्टी जांच व किसान प्रशिक्षण कार्यक्रम देखें",
            subtitleEn = "Locate your district KVK office, soil testing lab, and farmer trainings",
            officialUrl = "https://kvk.icar.gov.in",
            availabilityNoteBn = "ভারতীয় কৃষি গবেষণা পরিষদ (ICAR) পরিচালিত",
            availabilityNoteHi = "भारतीय कृषि अनुसंधान परिषद (ICAR) द्वारा संचालित",
            availabilityNoteEn = "Operated by Indian Council of Agricultural Research (ICAR)"
        ),
        GovtAgriSupportResource(
            id = "govt_ubkv",
            nameBn = "উত্তর বঙ্গ কৃষি বিশ্ববিদ্যালয় (UBKV পুঁড়িবাড়ী)",
            nameHi = "उत्तर बंग कृषि विश्वविद्यालय (UBKV पुंडीबाड़ी)",
            nameEn = "Uttar Banga Krishi Viswavidyalaya (UBKV)",
            subtitleBn = "উত্তরবঙ্গের কৃষি গবেষণা, উদ্যানপালন ও শস্য বিশেষজ্ঞ প্রতিষ্ঠান",
            subtitleHi = "उत्तर बंगाल का प्रमुख कृषि अनुसंधान व बागवानी विश्वविद्यालय",
            subtitleEn = "Public Agricultural University for North Bengal research and extension",
            officialUrl = "https://www.ubkv.ac.in",
            availabilityNoteBn = "অফিসিয়াল বিশ্ববিদ্যালয় ওয়েবসাইট",
            availabilityNoteHi = "आधिकारिक विश्वविद्यालय पोर्टल",
            availabilityNoteEn = "Official public agricultural university portal"
        ),
        GovtAgriSupportResource(
            id = "govt_icar",
            nameBn = "ভারতীয় কৃষি গবেষণা পরিষদ (ICAR)",
            nameHi = "भारतीय कृषि अनुसंधान परिषद (ICAR)",
            nameEn = "Indian Council of Agricultural Research (ICAR)",
            subtitleBn = "জাতীয় কৃষি গবেষণা বুলেটিন, শস্য জাত ও বিজ্ঞানসম্মত নির্দেশিকা",
            subtitleHi = "राष्ट्रीय कृषि अनुसंधान बुलेटिन, फसल किस्में व वैज्ञानिक निर्देशिका",
            subtitleEn = "National agricultural research bulletins, varieties & advisory guides",
            officialUrl = "https://icar.org.in",
            availabilityNoteBn = "ভারত সরকার অনুমোদিত গবেষণা সংস্থা",
            availabilityNoteHi = "भारत सरकार की आधिकारिक कृषि अनुसंधान संस्था",
            availabilityNoteEn = "Apex agricultural research organization under Govt. of India"
        )
    )

    val starterEducationArticles: List<ExpertArticleEntity> = listOf(
        ExpertArticleEntity(
            id = "art_late_blight_potato",
            authorExpertId = "ubkv_ayon_roy",
            authorName = "ICAR-CPRI & UBKV Plant Pathology Reference",
            categoryKey = ExpertCategories.PLANT_DISEASE,
            titleBn = "আলু ও টমেটোর নাবী ধসা (Late Blight) চেনার উপায় ও প্রাথমিক সুরক্ষা",
            titleHi = "आलू और टमाटर में पछेती झुलसा (Late Blight) की पहचान व सुरक्षा",
            titleEn = "Recognizing & Preventing Late Blight in Potato and Tomato",
            summaryBn = "শীতের কুয়াশা ও উচ্চ আর্দ্রতায় পাতার কিনারায় ভেজা কালচে দাগ দ্রুত ছড়ায় — আগাম নজরদারি ও স্যানিটেশন পদ্ধতি।",
            summaryHi = "सर्दियों में कोहरे और उच्च नमी में पत्तियों के किनारों पर गीले काले धब्बे तेजी से फैलते हैं — समय पर पहचान व प्रबंधन।",
            summaryEn = "Cool, foggy, humid weather accelerates Late Blight spread on leaves and stems. Learn early field scouting and hygiene steps.",
            bodyBn = """
                ১. প্রাথমিক লক্ষণ: পাতার কিনারায় ও ডগায় জল-ভেজা হালকা সবুজ থেকে বাদামি-কালো দাগ দেখা যায়। ভোরের শিশিরে পাতার নিচে সাদা তুলোর মতো ছত্রাকের আস্তরণ দেখা যায়।
                ২. অনুকূল আবহাওয়া: তাপমাত্রা ১০°-২০° সেলসিয়াস এবং আপেক্ষিক আর্দ্রতা ৮০% এর বেশি থাকলে রোগ দ্রুত ছড়ায়।
                ৩. প্রতিরোধমূলক ব্যবস্থা: রোগমুক্ত ও প্রত্যয়িত বীজ ব্যবহার করুন। জমিতে জল জমতে দেবেন না এবং আক্রান্ত পাতা ও আগাছা সরিয়ে ধ্বংস করুন।
                ৪. অনুমোদিত চিকিৎসা: নিকটস্থ কৃষি অফিসার বা KVK বিশেষজ্ঞের পরামর্শ ও প্যাকেটের অনুমোদিত CIBRC ডোজ অনুযায়ী ছত্রাকনাশক ব্যবহার করুন। কখনোই নিজ থেকে অতিরিক্ত ডোজ মেশাবেন না।
            """.trimIndent(),
            bodyHi = """
                1. प्रारंभिक लक्षण: पत्तियों के किनारों और सिरों पर पानी से भीगे भूरे-काले धब्बे दिखते हैं। सुबह ओस में पत्ती के निचले हिस्से पर सफेद रुई जैसी परत नजर आ सकती है।
                2. अनुकूल मौसम: 10°-20°C तापमान और 80% से अधिक नमी होने पर यह रोग तेजी से फैलता है।
                3. रोकथाम के उपाय: प्रमाणित और रोग-मुक्त बीज का प्रयोग करें। खेत में जलभराव न होने दें तथा संक्रमित पत्तियों को नष्ट करें।
                4. सुरक्षित उपचार: नजदीकी कृषि अधिकारी या KVK विशेषज्ञ की सलाह व पैकेट पर दिए CIBRC लेबल के अनुसार ही फफूंदनाशक प्रयोग करें।
            """.trimIndent(),
            bodyEn = """
                1. Early Symptoms: Water-soaked pale green to dark brown/black lesions on leaf margins and tips. Under morning dew, a whitish fungal growth may appear beneath the leaf.
                2. Favorable Weather: Cool temperatures (10°-20°C) combined with >80% relative humidity speed up spread.
                3. Preventive Hygiene: Plant certified disease-free seed tubers, maintain good ridge drainage, and destroy early infected foliage or cull piles.
                4. Label-Compliant Treatment: Consult a qualified agronomist or KVK office and strictly follow CIBRC label rates and PPE precautions before any fungicide application.
            """.trimIndent(),
            sourceCitation = "ICAR-CPRI / UBKV Extension Advisory Guide",
            safetyDisclaimer = "Always verify crop stage, weather forecast, and registered product label instructions with your local KVK or Agriculture Officer before spraying. Wear mask, gloves, and eye protection."
        ),
        ExpertArticleEntity(
            id = "art_ipm_pest_control",
            authorExpertId = "ubkv_shyamal_sahoo",
            authorName = "ICAR-NCIPM / Entomological Advisory Guide",
            categoryKey = ExpertCategories.ENTOMOLOGY,
            titleBn = "সমন্বিত বালাই ব্যবস্থাপনা (IPM): বিষমুক্ত ও কম খরচে পোকা দমন",
            titleHi = "एकीकृत कीट प्रबंधन (IPM): कम लागत में सुरक्षित कीट नियंत्रण",
            titleEn = "Integrated Pest Management (IPM): Low-Cost Field Protection",
            summaryBn = "হলুদ আঠালো ফাঁদ, ফেরোমন ট্র্যাপ, টি-আকৃতির খুঁটি এবং উপকারী পোকা সংরক্ষণের মাধ্যমে কীটনাশক খরচ কমান।",
            summaryHi = "पीला स्टिकी ट्रैप, फेरोमोन ट्रैप, T-आकार की बर्ड पर्च और मित्र कीट संरक्षण से रासायनिक छिड़काव कम करें।",
            summaryEn = "Reduce unnecessary chemical sprays using pheromone traps, yellow sticky cards, bird perches, and beneficial insect conservation.",
            bodyBn = """
                • জমি পর্যবেক্ষণ (Scouting): সপ্তাহে অন্তত ২ বার জমিতে ঘুরে পাতার নিচে ডিম বা শূককীট পরীক্ষা করুন।
                • যান্ত্রিক দমন: সাদা মাছি, জাব পোকা ও থ্রিপসের জন্য হলুদ/নীল আঠালো ফাঁদ এবং মাজরা বা ফল ছিদ্রকারী পোকার জন্য ফেরোমন ফাঁদ ব্যবহার করুন।
                • জৈবিক সুরক্ষা: লেডিবার্ড বিটল ও মাকড়সার মতো উপকারী পোকা বাঁচিয়ে রাখুন। প্রয়োজনে নিম তেল (Azadirachtin) বা ট্রাইকোকার্ড ব্যবহার করুন।
                • নিরাপদ স্প্রে: কেবলমাত্র অর্থনৈতিক ক্ষতির সীমা (ETL) অতিক্রম করলে বিশেষজ্ঞের পরামর্শে সঠিক কীটনাশক প্রয়োগ করুন।
            """.trimIndent(),
            bodyHi = """
                • नियमित खेत निगरानी: सप्ताह में कम से कम दो बार पत्तियों के निचले हिस्से में अंडे व इल्ली की जांच करें।
                • यांत्रिक उपाय: सफेद मक्खी, माहू व थ्रिप्स के लिए पीले/नीले चिपचिपे ट्रैप तथा तना/फल छेदक के लिए फेरोमोन ट्रैप लगाएं।
                • जैविक नियंत्रण: लेडीबर्ड बीटल व मकड़ियों जैसे मित्र कीटों को बचाएं; प्रारंभिक अवस्था में नीम आधारित अर्क का उपयोग करें।
                • सुरक्षित छिड़काव: केवल आर्थिक क्षति स्तर (ETL) पार होने पर ही विशेषज्ञ व लेबल निर्देश के अनुसार अनुशंसित दवा डालें।
            """.trimIndent(),
            bodyEn = """
                • Weekly Field Scouting: Inspect undersides of leaves twice a week to catch pest buildup early.
                • Mechanical Traps: Place yellow/blue sticky traps for whiteflies, aphids, and thrips, and crop-specific pheromone traps for borers.
                • Biological Conservation: Protect ladybird beetles, spiders, and parasitic wasps by avoiding broad-spectrum sprays early in the season.
                • Threshold-Based Intervention: Only spray recommended products at or above the Economic Threshold Level (ETL), wearing full PPE.
            """.trimIndent(),
            sourceCitation = "ICAR National Centre for Integrated Pest Management (NCIPM)",
            safetyDisclaimer = "Avoid mixing incompatible pesticides. Follow waiting period (PHI) before harvesting vegetables or fruits."
        ),
        ExpertArticleEntity(
            id = "art_soil_testing_acid",
            authorExpertId = "ubkv_ganesh_banik",
            authorName = "Soil Health Card & North Bengal Soil Advisory",
            categoryKey = ExpertCategories.SOIL_SCIENCE,
            titleBn = "সঠিক মাটি পরীক্ষা পদ্ধতি ও অম্ল মাটি সংশোধন গাইড",
            titleHi = "सही मिट्टी जांच विधि व अम्लीय मिट्टी सुधार मार्गदर्शिका",
            titleEn = "How to Collect Soil Samples & Improve Acidic Farm Soils",
            summaryBn = "উত্তরবঙ্গের অম্লীয় মাটিতে ফসফরাস ও বোরনের কার্যকারিতা বাড়াতে ডোলোমাইট বা চুন প্রয়োগ এবং জিগজ্যাগ স্যাম্পলিং।",
            summaryHi = "अम्लीय मिट्टी में पोषक तत्वों की उपलब्धता बढ़ाने के लिए सही मिट्टी नमूना संग्रह व संतुलित सुधार विधि।",
            summaryEn = "Learn zigzag V-cut soil sampling for Soil Health Card labs and why pH balancing unlocks fertilizer efficiency.",
            bodyBn = """
                ১. নমুনা সংগ্রহের সময়: ফসল কাটার পর এবং সার দেওয়ার আগে জমি থেকে নমুনা নিন।
                ২. ভি-আকৃতির গর্ত (V-Cut): জমির ৮-১০টি স্থান থেকে ৬ ইঞ্চি (১৫ সেমি) গভীরতার ভি-আকৃতির মাটি সংগ্রহ করে ভালোভাবে মিশিয়ে ৫০০ গ্রাম নমুনা পরীক্ষাগারে পাঠান।
                ৩. অম্লত্ব সংশোধন: pH ৫.৫-এর নিচে হলে মাটি পরীক্ষার রিপোর্ট অনুযায়ী চাষের ১৫-২১ দিন আগে পরিমাণমতো কৃষি চুন বা ডোলোমাইট প্রয়োগ করুন।
                ৪. জৈব কার্বন বৃদ্ধি: প্রতি মৌসুমে ভালো পচা গোবর সার, কেঁচো সার বা ধইঞ্চা সবুজ সার ব্যবহার করুন।
            """.trimIndent(),
            bodyHi = """
                1. नमूना लेने का समय: फसल कटाई के बाद और खेत में खाद डालने से पहले मिट्टी का नमूना लें।
                2. V-आकार विधि: खेत के 8-10 स्थानों से 6 इंच (15 सेमी) गहराई तक V-आकार का गड्ढा खोदकर मिट्टी लें, अच्छी तरह मिलाएं और 500 ग्राम साफ थैली में लैब भेजें।
                3. pH सुधार: यदि मिट्टी अधिक अम्लीय (pH 5.5 से कम) हो तो मृदा स्वास्थ्य कार्ड रिपोर्ट के अनुसार बुवाई से 15-21 दिन पहले डोलोमाइट/चूना मिलाएं।
                4. जैविक कार्बन: अच्छी सड़ी गोबर खाद, वर्मीकम्पोस्ट या ढैंचा हरी खाद का नियमित उपयोग करें।
            """.trimIndent(),
            bodyEn = """
                1. Sampling Timing: Collect samples after harvest and before applying basal fertilizers or manure.
                2. Zigzag V-Cut Method: Dig 8-10 V-shaped pits 15 cm deep across the plot, mix thoroughly on a clean cloth, quarter down to 500 g, and submit to your nearest Soil Testing Lab or KVK.
                3. Soil pH Correction: Strongly acidic soils (pH < 5.5) lock up phosphorus; apply agricultural lime/dolomite strictly per lab recommendation 2-3 weeks before sowing.
                4. Organic Matter: Incorporate well-decomposed FYM, vermicompost, or green manure (Dhaincha) to sustain soil microbes.
            """.trimIndent(),
            sourceCitation = "Soil Health Card Scheme (soilhealth.dac.gov.in) & State Soil Labs",
            safetyDisclaimer = "Do not apply lime and chemical nitrogen/phosphorus fertilizers on the same day; keep a 15-day gap as advised by your soil scientist."
        ),
        ExpertArticleEntity(
            id = "art_fertilizer_irrigation",
            authorExpertId = "ubkv_biplab_mitra",
            authorName = "Agronomy & Micro-Irrigation Advisory",
            categoryKey = ExpertCategories.IRRIGATION_WATER,
            titleBn = "সুষম সার প্রয়োগ, স্প্লিট ডোজ এবং আধুনিক ড্রিপ সেচ পরিকল্পনা",
            titleHi = "संतुलित उर्वरक प्रबंधन, विभाजित खुराक व सिंचाई योजना",
            titleEn = "Balanced Fertilizer Scheduling & Efficient Irrigation Planning",
            summaryBn = "নাইট্রোজেন অপচয় রোধে ইউরিয়া ৩ কিস্তিতে প্রয়োগ, মাটির আর্দ্রতা দেখে সেচ এবং সংকটকালীন বৃদ্ধি পর্যায়ে জল ব্যবস্থাপনা।",
            summaryHi = "नाइट्रोजन की बचत के लिए यूरिया की किस्तों में प्रयोग, मिट्टी की नमी की जांच व क्रांतिक अवस्थाओं पर सिंचाई।",
            summaryEn = "Split nitrogen applications around critical crop growth stages and check root-zone soil moisture before irrigating.",
            bodyBn = """
                • বেসাল ডোজ: রোপণের সময় সম্পূর্ণ ফসফেট (SSP/DAP) ও পটাশ (MOP) এবং এক-তৃতীয়াংশ নাইট্রোজেন প্রয়োগ করুন।
                • টপ ড্রেসিং: বাকি ইউরিয়া রোপণের ২১ দিন ও ৪২-৪৫ দিন পর মাটি ভেজা অবস্থায় কিন্তু জল জমে না থাকা অবস্থায় দিন।
                • সংকটকালীন সেচ: ধানে কুশি বের হওয়া ও শীষ আসার সময়, আলুতে স্টোলন ও কন্দ গঠনের সময় হালকা সেচ সবচেয়ে জরুরি।
                • আবহাওয়া যাচাই: ভারী বৃষ্টির পূর্বাভাস থাকলে সেচ ও সার প্রয়োগ পিছিয়ে দিন।
            """.trimIndent(),
            bodyHi = """
                • बेसल खुराक: बुवाई/रोपाई के समय फॉस्फोरस और पोटाश की अनुशंसित मात्रा के साथ नाइट्रोजन का एक तिहाई भाग दें।
                • टॉप ड्रेसिंग: शेष यूरिया को कल्ले निकलने और फूल/बाली आने से पहले हल्की नमी में विभाजित कर दें।
                • क्रांतिक सिंचाई अवस्थाएं: धान में कल्ले व बाली बनते समय तथा आलू में कंद बनते समय हल्की व नियमित सिंचाई जरूरी होती है।
                • मौसम जांच: भारी वर्षा का पूर्वानुमान होने पर छिड़काव, खाद और सिंचाई टाल दें।
            """.trimIndent(),
            bodyEn = """
                • Basal Application: Incorporate full recommended phosphorus and potash alongside well-rotted compost and 1/3rd nitrogen at sowing/planting.
                • Split Top-Dressing: Apply remaining nitrogen in 2 splits matched to active tillering/vegetative growth and pre-flowering/panicle initiation.
                • Critical Irrigation Stages: Avoid waterlogging; apply light irrigation at crown root, tillering, flowering, and tuber/fruit bulking stages.
                • Check Field & Forecast: Physically test soil moisture 5-7 cm deep before irrigating, and check the 48-hour forecast prior to fertilizer dressing.
            """.trimIndent(),
            sourceCitation = "ICAR Agronomy & PMKSY Per Drop More Crop Manual",
            safetyDisclaimer = "Exact fertilizer kg/bigha or kg/acre varies by Soil Health Card report and crop variety. Verify with your block agriculture officer."
        ),
        ExpertArticleEntity(
            id = "art_floriculture_horticulture",
            authorExpertId = "ubkv_indrajit_sarkar",
            authorName = "UBKV Horticulture & Floriculture Reference",
            categoryKey = ExpertCategories.FLOWER_CULTIVATION,
            titleBn = "গাঁদা, গোলাপ ও রজনীগন্ধা ফুল চাষ ও নার্সারি পরিচর্যা",
            titleHi = "गेंदा, गुलाब व रजनीगंधा पुष्प खेती और नर्सरी देखभाल",
            titleEn = "Commercial Floriculture: Marigold, Rose & Tuberose Field Care",
            summaryBn = "সঠিক চারা নির্বাচন, পিঞ্চিং (মাথা ছাঁটাই), জল নিকাশী এবং উৎসবের বাজার লক্ষ্য করে রোপণ সূচি।",
            summaryHi = "स्वस्थ पौध चयन, पिंचिंग (शीर्ष कटाई), जल निकासी व त्योहारों के बाजार के अनुसार रोपाई समय।",
            summaryEn = "Practical steps on nursery bed sterilization, pinching in marigold for higher bloom count, and post-harvest flower grading.",
            bodyBn = """
                • চারা ও কন্দ শোধন: রোপণের আগে সুস্থ রজনীগন্ধা কন্দ বা গোলাপের কলম অনুমোদিত ছত্রাকনাশক বা ট্রাইকোডার্মা দ্রবণে শোধন করে নিন।
                • পিঞ্চিং (Pinching): গাঁদা গাছে রোপণের ৩৫-৪০ দিন পর ডগার শীর্ষ অংশ আলতো করে ভেঙে দিলে শাখা ও ফুলের সংখ্যা বাড়ে।
                • জল নিকাশী: ফুলের বাগানে জল জমলে গোড়া পচা রোগ হয়; তাই উঁচু বেডে চাষ করা ভালো।
                • তোলা ও প্যাকিং: খুব ভোরে কুঁড়ি অবস্থায় ফুল কেটে ছায়ায় গ্রেডিং করে ঝুড়িতে সাজান।
            """.trimIndent(),
            bodyHi = """
                • पौध व कंद उपचार: रोपाई से पहले रजनीगंधा के कंद या पौध को ट्राइकोडर्मा या अनुशंसित फफूंदनाशक घोल से उपचारित करें।
                • पिंचिंग (शीर्ष तोड़ाई): गेंदा रोपाई के 35-40 दिन बाद ऊपरी कोमल सिरा तोड़ने से अधिक शाखाएं और फूल आते हैं।
                • जल निकासी: फूल की खेती में उठी हुई क्यारियों (Raised Beds) का प्रयोग करें ताकि जड़ सड़न न हो।
                • तुड़ाई व ग्रेडिंग: सुबह ठंडे समय में कली अवस्था पर फूल तोड़कर छाया में पैक करें।
            """.trimIndent(),
            bodyEn = """
                • Clean Planting Material: Treat tuberose bulbs or rose grafts in clean trichoderma/recommended solution before planting on raised, well-drained beds.
                • Pinching for Yield: Gently pinch apical shoots of marigold 35-40 days after transplanting to promote lateral branching and uniform blooms.
                • Microclimate & Drainage: Prevent standing water in root zones to curb collar rot and Botrytis blight.
                • Early Harvest Handling: Cut flowers at right bud maturity early in the morning, grade in shade, and hydrate stems before market transport.
            """.trimIndent(),
            sourceCitation = "ICAR-DFR (Directorate of Floricultural Research) & UBKV",
            safetyDisclaimer = "Consult local horticultural officers for variety suitability in plains vs. hill elevations."
        ),
        ExpertArticleEntity(
            id = "art_organic_crop_calendar",
            authorExpertId = "kvk_darjeeling",
            authorName = "ICAR-KVK Organic & Seasonal Crop Planning Guide",
            categoryKey = ExpertCategories.ORGANIC_FARMING,
            titleBn = "জৈব সার, ট্রাইকোডার্মা কম্পোস্ট ও মৌসুমী শস্য পর্যায়",
            titleHi = "जैविक खाद, ट्राइकोडर्मा कम्पोस्ट व मौसमी फसल चक्र",
            titleEn = "Organic Soil Enrichment, Trichoderma Composting & Crop Rotation",
            summaryBn = "একই জমিতে বারবার একই পরিবারের ফসল না করে ডালশস্য-সবজি আবর্তন এবং জৈব ছত্রাকনাশক তৈরির ধাপ।",
            summaryHi = "फसल चक्र में दलहन-सब्जी बदलाव व खेत पर ट्राइकोडर्मा समृद्ध जैविक खाद तैयार करने की विधि।",
            summaryEn = "Break soil-borne disease cycles with legume rotation and prepare trichoderma-enriched vermicompost safely.",
            bodyBn = """
                ১. শস্য আবর্তন (Crop Rotation): আলু বা টমেটোর (Solanaceae) পর সেই জমিতে মটর, মুগ বা ঢেঁড়স লাগালে মাটির রোগজীবাণু কমে ও নাইট্রোজেন বাড়ে।
                ২. ট্রাইকোডার্মা সমৃদ্ধ কম্পোস্ট: ১০০ কেজি ছায়ায় রাখা ভেজা কেঁচো সার বা পচা গোবরের সাথে ১ কেজি ট্রাইকোডার্মা ভিরিডি মিশিয়ে ১৫ দিন আর্দ্র অবস্থায় চাপা রাখুন।
                ৩. পাতার মালচিং: খড় বা শুকনো পাতা দিয়ে মালচিং করলে মাটির রস বজায় থাকে ও আগাছা কমে।
            """.trimIndent(),
            bodyHi = """
                1. फसल चक्र (Crop Rotation): आलू या टमाटर के बाद दलहन (मूंग, मटर) या भिंडी उगाने से मिट्टी जनित रोग कम होते हैं और उर्वरता बढ़ती है।
                2. ट्राइकोडर्मा संवर्धित खाद: छाया में रखे 100 किग्रा नमीयुक्त वर्मीकम्पोस्ट/गोबर खाद में 1 किग्रा ट्राइकोडर्मा विरिडी मिलाकर 15 दिन ढक कर रखें।
                3. मल्चिंग: सूखी पुआल या पत्तों से मल्चिंग करने से नमी टिकती है और खरपतवार कम होते हैं।
            """.trimIndent(),
            bodyEn = """
                1. Legume-Inclusive Crop Rotation: Follow heavy-feeding Solanaceae crops (potato/tomato/brinjal) with pulses or brassicas to disrupt wilt/nematode cycles and fix nitrogen.
                2. Enriched Organic Compost: Mix 1 kg certified Trichoderma viride culture per 100 kg moist shade-cured FYM/vermicompost and keep covered for 15 days before basal application.
                3. Mulching: Natural straw mulching conserves moisture, moderates root temperature, and suppresses weeds cleanly.
            """.trimIndent(),
            sourceCitation = "National Centre for Organic and Natural Farming (NCONF) & KVK",
            safetyDisclaimer = "Avoid mixing bio-fertilizers or Trichoderma directly with chemical fungicides in the same batch."
        )
    )
}
