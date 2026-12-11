package com.example.data.location

import com.example.data.weather.IndiaLocationCatalog

/**
 * Built-in offline-first hierarchical directory for Indian States -> Districts -> Blocks -> Villages.
 * Merged seamlessly with live Firestore `/administrativeLocations/india/{states,districts,blocks,villages}` records.
 */
object AdministrativeLocationCatalog {

    val states: List<AdminLocationState> = listOf(
        AdminLocationState("WB", "West Bengal", "পশ্চিমবঙ্গ", "पश्चिम बंगाल"),
        AdminLocationState("BR", "Bihar", "বিহার", "बिहार"),
        AdminLocationState("AS", "Assam", "আসাম", "असम"),
        AdminLocationState("SK", "Sikkim", "সিকিম", "सिक्किम"),
        AdminLocationState("UP", "Uttar Pradesh", "উত্তর প্রদেশ", "उत्तर प्रदेश"),
        AdminLocationState("PB", "Punjab", "পাঞ্জাব", "पंजाब"),
        AdminLocationState("HR", "Haryana", "হরিয়ানা", "हरियाणा"),
        AdminLocationState("MH", "Maharashtra", "মহারাষ্ট্র", "महाराष्ट्र"),
        AdminLocationState("MP", "Madhya Pradesh", "মধ্য প্রদেশ", "मध्य प्रदेश"),
        AdminLocationState("OD", "Odisha", "ওড়িশা", "ओडिशा"),
        AdminLocationState("GJ", "Gujarat", "গুজরাট", "गुजरात"),
        AdminLocationState("RJ", "Rajasthan", "রাজস্থান", "राजस्थान"),
        AdminLocationState("TN", "Tamil Nadu", "তামিলনাড়ু", "तमिलनाडु"),
        AdminLocationState("KA", "Karnataka", "কর্ণাটক", "कर्नाटक"),
        AdminLocationState("AP", "Andhra Pradesh", "অন্ধ্র প্রদেশ", "आंध्र प्रदेश"),
        AdminLocationState("TG", "Telangana", "তেলেঙ্গানা", "तेलंगाना"),
        AdminLocationState("AR", "Arunachal Pradesh", "অরুণাচল প্রদেশ", "अरुणाचल प्रदेश"),
        AdminLocationState("CG", "Chhattisgarh", "ছত্তিশগড়", "छत्तीसगढ़"),
        AdminLocationState("GA", "Goa", "গোয়া", "गोवा"),
        AdminLocationState("HP", "Himachal Pradesh", "হিমাচল প্রদেশ", "हिमाचल प्रदेश"),
        AdminLocationState("JH", "Jharkhand", "ঝাড়খণ্ড", "झारखंड"),
        AdminLocationState("KL", "Kerala", "কেরল", "केरल"),
        AdminLocationState("MN", "Manipur", "মণিপুর", "मणिपुर"),
        AdminLocationState("ML", "Meghalaya", "মেঘালয়", "मेघालय"),
        AdminLocationState("MZ", "Mizoram", "মিজোরাম", "मिजोरम"),
        AdminLocationState("NL", "Nagaland", "নাগাল্যান্ড", "नागालैंड"),
        AdminLocationState("TR", "Tripura", "ত্রিপুরা", "त्रिपुरा"),
        AdminLocationState("UK", "Uttarakhand", "উত্তরাখণ্ড", "उत्तराखंड"),
        AdminLocationState("AN", "Andaman and Nicobar Islands", "আন্দামান ও নিকোবর দ্বীপপুঞ্জ", "अंडमान और निकोबार द्वीप समूह"),
        AdminLocationState("CH", "Chandigarh", "চণ্ডীগড়", "चंडीगढ़"),
        AdminLocationState("DN", "Dadra and Nagar Haveli and Daman and Diu", "দাদরা ও নগর হাভেলি এবং দমন ও দিউ", "दादरा और नगर हवेली और दमन और दीव"),
        AdminLocationState("DL", "Delhi", "দিল্লি", "दिल्ली"),
        AdminLocationState("JK", "Jammu and Kashmir", "জম্মু ও কাশ্মীর", "जम्मू और कश्मीर"),
        AdminLocationState("LA", "Ladakh", "লাদাখ", "लद्दाख"),
        AdminLocationState("LD", "Lakshadweep", "লাক্ষাদ্বীপ", "लक्षद्वीप"),
        AdminLocationState("PY", "Puducherry", "পুদুচেরি", "पुडुचेरी")
    )

    private val stateCodeByName: Map<String, String> = states.associateBy(
        keySelector = { it.name.lowercase() },
        valueTransform = { it.code }
    )

    val districts: List<AdminLocationDistrict> by lazy {
        val base = IndiaLocationCatalog.entries.map { entry ->
            val stCode = stateCodeByName[entry.state.lowercase()] ?: entry.id.substringBefore('_').uppercase()
            val dCode = "${stCode}_${entry.district.uppercase().replace(Regex("[^A-Z0-9]+"), "_")}"
            AdminLocationDistrict(
                code = dCode,
                stateCode = stCode,
                name = entry.district,
                latitude = entry.latitude,
                longitude = entry.longitude,
                samplePinPrefix = entry.samplePinPrefix
            )
        }.distinctBy { it.code }
        val extra = listOf(
            AdminLocationDistrict("SK_EAST_SIKKIM", "SK", "Gangtok", "গ্যাংটক", "गंगटोक", 27.3314, 88.6138, "737"),
            AdminLocationDistrict("SK_NAMCHI", "SK", "Namchi", "নামচি", "नामची", 27.1670, 88.3639, "737")
        )
        (base + extra).distinctBy { it.code }
    }

    val blocks: List<AdminLocationBlock> = listOf(
        // Darjeeling & Siliguri Terai
        AdminLocationBlock("WB_DARJEELING_MATIGARA", "WB", "WB_DARJEELING", "Matigara", "মাটিগাড়া", "माटीगाड़ा", 26.7165, 88.3852),
        AdminLocationBlock("WB_DARJEELING_NAXALBARI", "WB", "WB_DARJEELING", "Naxalbari", "নকশালবাড়ি", "नक्सलबाड़ी", 26.6836, 88.1984),
        AdminLocationBlock("WB_DARJEELING_PHANSIDEWA", "WB", "WB_DARJEELING", "Phansidewa", "ফাঁসিদেওয়া", "फांसीदेवा", 26.5833, 88.3667),
        AdminLocationBlock("WB_DARJEELING_KHARIBARI", "WB", "WB_DARJEELING", "Kharibari", "খড়িবাড়ি", "खरीबाड़ी", 26.5594, 88.1489),
        AdminLocationBlock("WB_DARJEELING_KURSEONG", "WB", "WB_DARJEELING", "Kurseong", "কার্শিয়াং", "कुर्सियांग", 26.8821, 88.2789),
        // Kalimpong
        AdminLocationBlock("WB_KALIMPONG_I", "WB", "WB_KALIMPONG", "Kalimpong I", "কালিম্পং ১", "कालिम्पोंग I", 27.0594, 88.4695),
        AdminLocationBlock("WB_KALIMPONG_GORUBATHAN", "WB", "WB_KALIMPONG", "Gorubathan", "গরুবাথান", "गोरुबाथान", 26.9600, 88.7050),
        // Jalpaiguri
        AdminLocationBlock("WB_JALPAIGURI_SADAR", "WB", "WB_JALPAIGURI", "Jalpaiguri Sadar", "জলপাইগুড়ি সদর", "जलपाईगुड़ी सदर", 26.5435, 88.7205),
        AdminLocationBlock("WB_JALPAIGURI_RAJGANJ", "WB", "WB_JALPAIGURI", "Rajganj", "রাজগঞ্জ", "राजगंज", 26.5504, 88.5131),
        AdminLocationBlock("WB_JALPAIGURI_MAL", "WB", "WB_JALPAIGURI", "Malbazar", "মালবাজার", "मालबाजार", 26.8664, 88.7420),
        AdminLocationBlock("WB_JALPAIGURI_DHUPGURI", "WB", "WB_JALPAIGURI", "Dhupguri", "ধূপগুড়ি", "धूपगुड़ी", 26.5974, 89.0110),
        // Alipurduar & Cooch Behar
        AdminLocationBlock("WB_ALIPURDUAR_I", "WB", "WB_ALIPURDUAR", "Alipurduar I", "আলিপুরদুয়ার ১", "अलीपुरद्वार I", 26.4892, 89.5271),
        AdminLocationBlock("WB_ALIPURDUAR_FALAKATA", "WB", "WB_ALIPURDUAR", "Falakata", "ফালাকাটা", "फालाकाटा", 26.5269, 89.2054),
        AdminLocationBlock("WB_COOCH_BEHAR_I", "WB", "WB_COOCH_BEHAR", "Cooch Behar I", "কোচবিহার ১", "कूचबिहार I", 26.3242, 89.4510),
        AdminLocationBlock("WB_COOCH_BEHAR_DINHATA", "WB", "WB_COOCH_BEHAR", "Dinhata I", "দিনহাটা ১", "दिनहाटा I", 26.1325, 89.4694),
        // Malda, Nadia, Hooghly, Bardhaman, Birbhum
        AdminLocationBlock("WB_MALDA_ENGLISH_BAZAR", "WB", "WB_MALDA", "English Bazar", "ইংলিশ বাজার", "इंग्लिश बाजार", 25.0108, 88.1411),
        AdminLocationBlock("WB_NADIA_KRISHNANAGAR_I", "WB", "WB_NADIA", "Krishnanagar I", "কৃষ্ণনগর ১", "कृष्णनगर I", 23.4013, 88.5016),
        AdminLocationBlock("WB_NADIA_RANAGHAT_I", "WB", "WB_NADIA", "Ranaghat I", "রানাঘাট ১", "राणाघाट I", 23.1790, 88.5673),
        AdminLocationBlock("WB_HOOGHLY_SINGUR", "WB", "WB_HOOGHLY", "Singur", "সিঙ্গুর", "सिंगूर", 22.8118, 88.2314),
        AdminLocationBlock("WB_HOOGHLY_TARAKESWAR", "WB", "WB_HOOGHLY", "Tarakeswar", "তারকেশ্বর", "तारकेश्वर", 22.8856, 88.0153),
        AdminLocationBlock("WB_PURBA_BARDHAMAN_MEMARI", "WB", "WB_PURBA_BARDHAMAN", "Memari I", "মেমারি ১", "मेमारी I", 23.1753, 88.0972),
        AdminLocationBlock("WB_BIRBHUM_BOLPUR", "WB", "WB_BIRBHUM", "Bolpur Sriniketan", "বোলপুর শ্রীনিকেতন", "बोलपुर श्रीनिकेतन", 23.6687, 87.6946),
        // Sikkim, Assam, Bihar, Punjab, Maharashtra
        AdminLocationBlock("SK_EAST_PAKYONG", "SK", "SK_EAST_SIKKIM", "Pakyong", "পাকয়ং", "पाक्योंग", 27.2412, 88.5940),
        AdminLocationBlock("AS_DIBRUGARH_BARBARUAH", "AS", "AS_DIBRUGARH", "Barbaruah", "বরবরুয়া", "बरबरुआ", 27.4106, 94.8442),
        AdminLocationBlock("BR_PATNA_DANAPUR", "BR", "BR_PATNA", "Danapur", "দানাপুর", "दानापुर", 25.6368, 85.0462),
        AdminLocationBlock("PB_LUDHIANA_I", "PB", "PB_LUDHIANA", "Ludhiana I", "লুধিয়ানা ১", "लुधियाना I", 30.9010, 75.8573),
        AdminLocationBlock("MH_NASHIK_NIPHAD", "MH", "MH_NASHIK", "Niphad", "নিফাদ", "निफाड़", 20.0757, 74.1066)
    )

    val villages: List<AdminLocationVillage> = listOf(
        // Matigara
        AdminLocationVillage("WB_DJ_MAT_PATHARGHATA", "WB", "WB_DARJEELING", "WB_DARJEELING_MATIGARA", "Patharghata GP", "পাথরঘাটা", "पाथरघाटा", "734010", 26.7340, 88.3680),
        AdminLocationVillage("WB_DJ_MAT_SHIVMANDIR", "WB", "WB_DARJEELING", "WB_DARJEELING_MATIGARA", "Atharakhai (Shivmandir)", "শিবমন্দির / আঠারোখাই", "शिवमंदिर", "734011", 26.7115, 88.3532),
        AdminLocationVillage("WB_DJ_MAT_CHAMPASARI", "WB", "WB_DARJEELING", "WB_DARJEELING_MATIGARA", "Champasari", "চম্পাসারি", "चंपासारी", "734003", 26.7420, 88.4190),
        // Naxalbari
        AdminLocationVillage("WB_DJ_NAX_HATIGHISA", "WB", "WB_DARJEELING", "WB_DARJEELING_NAXALBARI", "Hatighisa", "হাতিঘিসা", "हातीघिसा", "734429", 26.6960, 88.2480),
        AdminLocationVillage("WB_DJ_NAX_MONIRAM", "WB", "WB_DARJEELING", "WB_DARJEELING_NAXALBARI", "Moniram", "মনিরাম", "मनिराम", "734429", 26.6780, 88.2100),
        // Phansidewa & Kharibari
        AdminLocationVillage("WB_DJ_PHA_BIDHANNAGAR", "WB", "WB_DARJEELING", "WB_DARJEELING_PHANSIDEWA", "Bidhannagar", "বিধাননগর", "बिधाननगर", "734426", 26.5295, 88.2256),
        AdminLocationVillage("WB_DJ_KHA_RANIGANJ", "WB", "WB_DARJEELING", "WB_DARJEELING_KHARIBARI", "Raniganj Panishali", "রানীগঞ্জ পানিশালী", "रानीगंज पानीशाली", "734427", 26.5800, 88.1650),
        // Kurseong & Kalimpong
        AdminLocationVillage("WB_DJ_KUR_MAKAIBARI", "WB", "WB_DARJEELING", "WB_DARJEELING_KURSEONG", "Makaibari Tea Village", "মকাইবাড়ি", "मकाईबाड़ी", "734203", 26.8548, 88.2602),
        AdminLocationVillage("WB_KP_PUDUNG", "WB", "WB_KALIMPONG", "WB_KALIMPONG_I", "Pudung Khasmahal", "পুদুং খাসমহল", "पुदुंग", "734301", 27.0490, 88.4580),
        // Jalpaiguri & Rajganj & Mal
        AdminLocationVillage("WB_JP_RAJ_SUKHANI", "WB", "WB_JALPAIGURI", "WB_JALPAIGURI_RAJGANJ", "Sukhani", "সুখানী", "सुखानी", "735134", 26.5820, 88.5320),
        AdminLocationVillage("WB_JP_RAJ_AMBari", "WB", "WB_JALPAIGURI", "WB_JALPAIGURI_RAJGANJ", "Ambari Falakata", "আম্বারি ফালাকাটা", "अंबारी फालाकाटा", "735135", 26.6120, 88.4980),
        AdminLocationVillage("WB_JP_MAL_ODLABARI", "WB", "WB_JALPAIGURI", "WB_JALPAIGURI_MAL", "Odlabari", "ওদলাবাড়ি", "ओदलाबाड़ी", "735222", 26.8421, 88.6256),
        AdminLocationVillage("WB_JP_DHU_BANARHAT", "WB", "WB_JALPAIGURI", "WB_JALPAIGURI_DHUPGURI", "Banarhat", "বানারহাট", "बानरहाट", "735202", 26.7876, 89.0282),
        // Hooghly & Bardhaman & Birbhum
        AdminLocationVillage("WB_HG_SIN_KAMARKUNDU", "WB", "WB_HOOGHLY", "WB_HOOGHLY_SINGUR", "Kamarkundu", "কামারকুন্ডু", "कमरकुंडू", "712407", 22.8336, 88.2022),
        AdminLocationVillage("WB_BD_MEM_SATGECHHIA", "WB", "WB_PURBA_BARDHAMAN", "WB_PURBA_BARDHAMAN_MEMARI", "Satgechhia", "সাতগেছিয়া", "सातगेछिया", "713422", 23.1640, 88.1490),
        AdminLocationVillage("WB_BR_BOL_SRINIKETAN", "WB", "WB_BIRBHUM", "WB_BIRBHUM_BOLPUR", "Sriniketan", "শ্রীনিকেতন", "श्रीनिकेतन", "731236", 23.6710, 87.6610),
        // Other states
        AdminLocationVillage("SK_PK_ASSAM_LINGZEY", "SK", "SK_EAST_SIKKIM", "SK_EAST_PAKYONG", "Assam Lingzey", "আসাম লিংজে", "असम लिंग्ज़े", "737135", 27.2720, 88.6210),
        AdminLocationVillage("AS_DB_BAR_LEPETKATTA", "AS", "AS_DIBRUGARH", "AS_DIBRUGARH_BARBARUAH", "Lepetkatta", "লেপেটকাটা", "लेपेटकाटा", "786006", 27.3833, 94.8410),
        AdminLocationVillage("PB_LD_PAU_FARM", "PB", "PB_LUDHIANA", "PB_LUDHIANA_I", "Hambran Belt", "হাম্বরান", "हम्ब्रान", "141110", 30.9584, 75.7362),
        AdminLocationVillage("MH_NS_NIP_PIMPRAS", "MH", "MH_NASHIK", "MH_NASHIK_NIPHAD", "Pimpalgaon Baswant", "পিম্পলগাঁও বসওয়ান্ত", "पिंपलगांव बसवंत", "422209", 20.1670, 73.9910)
    )

    fun districtsForState(stateCode: String): List<AdminLocationDistrict> =
        districts.filter { it.stateCode.equals(stateCode, ignoreCase = true) }

    fun blocksForDistrict(districtCode: String): List<AdminLocationBlock> =
        blocks.filter { it.districtCode.equals(districtCode, ignoreCase = true) }

    fun villagesForBlock(blockCode: String): List<AdminLocationVillage> =
        villages.filter { it.blockCode.equals(blockCode, ignoreCase = true) }
}
