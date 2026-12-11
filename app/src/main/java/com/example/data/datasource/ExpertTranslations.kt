package com.example.data.datasource

import com.example.data.local.entity.ExpertEntity
import com.example.data.model.AppLanguage

object ExpertTranslations {

    private data class LocalizedExpertText(
        val nameBn: String,
        val nameHi: String,
        val nameEn: String,
        val designationBn: String,
        val designationHi: String,
        val designationEn: String,
        val institutionBn: String,
        val institutionHi: String,
        val institutionEn: String,
        val districtsBn: String,
        val districtsHi: String,
        val districtsEn: String,
        val cropsBn: String,
        val cropsHi: String,
        val cropsEn: String,
        val problemsBn: String,
        val problemsHi: String,
        val problemsEn: String
    )

    private val expertMap: Map<String, LocalizedExpertText> = mapOf(
        // Authoritative UBKV Faculty Public Directory Entries (names preserved accurately)
        "ubkv_ayon_roy" to LocalizedExpertText(
            nameBn = "অধ্যাপক অয়ন রায় (Prof. Ayon Roy)",
            nameHi = "प्रो. अयन रॉय (Prof. Ayon Roy)",
            nameEn = "Prof. Ayon Roy",
            designationBn = "অধ্যাপক ও বিভাগীয় প্রধান, উদ্ভিদ রোগতত্ত্ব বিভাগ",
            designationHi = "प्रोफेसर एवं विभागाध्यक्ष, पादप रोग विज्ञान विभाग",
            designationEn = "Professor & Head, Department of Plant Pathology",
            institutionBn = "উত্তর বঙ্গ কৃষি বিশ্ববিদ্যালয় (UBKV), পুণ্ডিবাড়ী, কোচবিহার",
            institutionHi = "उत्तर बंग कृषि विश्वविद्यालय (UBKV), पुंडीबाड़ी, कूचबिहार",
            institutionEn = "Uttar Banga Krishi Viswavidyalaya (UBKV), Pundibari, Cooch Behar",
            districtsBn = "কোচবিহার, জলপাইগুড়ি, আলিপুরদুয়ার, দার্জিলিং, উত্তর ও দক্ষিণ দিনাজপুর, মালদা",
            districtsHi = "कूचबिहार, जलपाईगुड़ी, अलीपुरद्वार, दार्जिलिंग, उत्तर व दक्षिण दिनाजपुर, मालदा",
            districtsEn = "Cooch Behar, Jalpaiguri, Alipurduar, Darjeeling, Uttar Dinajpur, Dakshin Dinajpur, Malda",
            cropsBn = "আলু, ধান, টমেটো, শাকসবজি, মশলা",
            cropsHi = "आलू, धान, टमाटर, सब्जियाँ, मसाले",
            cropsEn = "Potato, Paddy, Tomato, Vegetables, Spices",
            problemsBn = "ছত্রাক ও ব্যাকটেরিয়াজনিত উদ্ভিদ রোগ, নাবী ধসা, উইল্ট ও মাটি-বাহিত রোগ",
            problemsHi = "फफूंद व जीवाणु जनित पादप रोग, पछेती झुलसा, उकठा व मृदा जनित रोग",
            problemsEn = "Fungal & Bacterial Plant Diseases, Late Blight, Wilt, Soil-borne Pathogens"
        ),
        "ubkv_shyamal_sahoo" to LocalizedExpertText(
            nameBn = "অধ্যাপক শ্যামল কুমার সাহু (Prof. Shyamal Kumar Sahoo)",
            nameHi = "प्रो. श्यामल कुमार साहू (Prof. Shyamal Kumar Sahoo)",
            nameEn = "Prof. Shyamal Kumar Sahoo",
            designationBn = "অধ্যাপক, কৃষি কীটতত্ত্ব বিভাগ",
            designationHi = "प्रोफेसर, कृषि कीट विज्ञान विभाग",
            designationEn = "Professor, Department of Agricultural Entomology",
            institutionBn = "উত্তর বঙ্গ কৃষি বিশ্ববিদ্যালয় (UBKV), পুণ্ডিবাড়ী, কোচবিহার",
            institutionHi = "उत्तर बंग कृषि विश्वविद्यालय (UBKV), पुंडीबाड़ी, कूचबिहार",
            institutionEn = "Uttar Banga Krishi Viswavidyalaya (UBKV), Pundibari, Cooch Behar",
            districtsBn = "কোচবিহার, জলপাইগুড়ি, আলিপুরদুয়ার, দার্জিলিং, উত্তর দিনাজপুর, মালদা",
            districtsHi = "कूचबिहार, जलपाईगुड़ी, अलीपुरद्वार, दार्जिलिंग, उत्तर दिनाजपुर, मालदा",
            districtsEn = "Cooch Behar, Jalpaiguri, Alipurduar, Darjeeling, Uttar Dinajpur, Malda",
            cropsBn = "ধান, শাকসবজি, তৈলবীজ, ফল, ডালশস্য",
            cropsHi = "धान, सब्जियाँ, तिलहन, फल, दलहन",
            cropsEn = "Paddy, Vegetables, Oilseeds, Fruits, Pulses",
            problemsBn = "সমন্বিত বালাই ব্যবস্থাপনা (IPM), ফসলের ক্ষতিকর পোকা ও উপকারী পোকা সংরক্ষণ",
            problemsHi = "एकीकृत कीट प्रबंधन (IPM), फसल कीट व मित्र कीट संरक्षण",
            problemsEn = "Integrated Pest Management (IPM), Crop Insect Pests, Beneficial Insects"
        ),
        "ubkv_ganesh_banik" to LocalizedExpertText(
            nameBn = "ড. গণেশ চন্দ্র বণিক (Dr. Ganesh Chandra Banik)",
            nameHi = "डॉ. गणेश चंद्र बनिक (Dr. Ganesh Chandra Banik)",
            nameEn = "Dr. Ganesh Chandra Banik",
            designationBn = "শিক্ষক/গবেষক, মৃত্তিকা বিজ্ঞান ও কৃষি রসায়ন বিভাগ",
            designationHi = "संकाय, मृदा विज्ञान एवं कृषि रसायन विज्ञान विभाग",
            designationEn = "Faculty, Department of Soil Science & Agricultural Chemistry",
            institutionBn = "উত্তর বঙ্গ কৃষি বিশ্ববিদ্যালয় (UBKV), পুণ্ডিবাড়ী, কোচবিহার",
            institutionHi = "उत्तर बंग कृषि विश्वविद्यालय (UBKV), पुंडीबाड़ी, कूचबिहार",
            institutionEn = "Uttar Banga Krishi Viswavidyalaya (UBKV), Pundibari, Cooch Behar",
            districtsBn = "কোচবিহার, জলপাইগুড়ি, আলিপুরদুয়ার, উত্তর ও দক্ষিণ দিনাজপুর, মালদা",
            districtsHi = "कूचबिहार, जलपाईगुड़ी, अलीपुरद्वार, उत्तर व दक्षिण दिनाजपुर, मालदा",
            districtsEn = "Cooch Behar, Jalpaiguri, Alipurduar, Uttar Dinajpur, Dakshin Dinajpur, Malda",
            cropsBn = "মাঠ ফসল, শাকসবজি, চা, তৈলবীজ",
            cropsHi = "मैदानी फसलें, सब्जियाँ, चाय, तिलहन",
            cropsEn = "Field Crops, Vegetables, Tea, Oilseeds",
            problemsBn = "মাটির উর্বরতা, অম্লীয় মাটি ব্যবস্থাপনা, মাটির স্বাস্থ্য ও পুষ্টি",
            problemsHi = "मृदा उर्वरता, अम्लीय मिट्टी प्रबंधन, मृदा स्वास्थ्य व पोषक तत्व",
            problemsEn = "Soil Fertility, Acid Soil Management, Soil Health & Nutrient Availability"
        ),
        "ubkv_ranjit_chatterjee" to LocalizedExpertText(
            nameBn = "অধ্যাপক রঞ্জিত চ্যাটার্জী (Prof. Ranjit Chatterjee)",
            nameHi = "प्रो. रंजीत चटर्जी (Prof. Ranjit Chatterjee)",
            nameEn = "Prof. Ranjit Chatterjee",
            designationBn = "অধ্যাপক, সবজি ও মশলা ফসল বিভাগ",
            designationHi = "प्रोफेसर, सब्जी व मसाला फसल विभाग",
            designationEn = "Professor, Department of Vegetable & Spice Crops",
            institutionBn = "উদ্যানপালন অনুষদ, উত্তর বঙ্গ কৃষি বিশ্ববিদ্যালয় (UBKV)",
            institutionHi = "बागवानी संकाय, उत्तर बंग कृषि विश्वविद्यालय (UBKV)",
            institutionEn = "Faculty of Horticulture, Uttar Banga Krishi Viswavidyalaya (UBKV)",
            districtsBn = "কোচবিহার, জলপাইগুড়ি, আলিপুরদুয়ার, দার্জিলিং, মালদা",
            districtsHi = "कूचबिहार, जलपाईगुड़ी, अलीपुरद्वार, दार्जिलिंग, मालदा",
            districtsEn = "Cooch Behar, Jalpaiguri, Alipurduar, Darjeeling, Malda",
            cropsBn = "টমেটো, বেগুন, বাঁধাকপি, ফুলকপি, মরিচ, আদা, হলুদ",
            cropsHi = "टमाटर, बैंगन, पत्तागोभी, फूलगोभी, मिर्च, अदरक, हल्दी",
            cropsEn = "Tomato, Brinjal, Cabbage, Cauliflower, Chilli, Ginger, Turmeric",
            problemsBn = "সবজি চাষ, সংরক্ষিত উদ্যানপালন ও মশলা ফসল ব্যবস্থাপনা",
            problemsHi = "सब्जी खेती, संरक्षित बागवानी व मसाला फसल प्रबंधन",
            problemsEn = "Vegetable Cultivation, Protected Horticulture, Spice Crop Management"
        ),
        "ubkv_indrajit_sarkar" to LocalizedExpertText(
            nameBn = "অধ্যাপক ইন্দ্রজিৎ সরকার (Prof. Indrajit Sarkar)",
            nameHi = "प्रो. इंद्रजीत सरकार (Prof. Indrajit Sarkar)",
            nameEn = "Prof. Indrajit Sarkar",
            designationBn = "অধ্যাপক, পুষ্পোদ্যান, ভেষজ ও সুগন্ধি উদ্ভিদ বিভাগ",
            designationHi = "प्रोफेसर, पुष्प विज्ञान, औषधीय एवं सुगंधित पादप विभाग",
            designationEn = "Professor, Department of Floriculture, Medicinal & Aromatic Plants",
            institutionBn = "উদ্যানপালন অনুষদ, উত্তর বঙ্গ কৃষি বিশ্ববিদ্যালয় (UBKV)",
            institutionHi = "बागवानी संकाय, उत्तर बंग कृषि विश्वविद्यालय (UBKV)",
            institutionEn = "Faculty of Horticulture, Uttar Banga Krishi Viswavidyalaya (UBKV)",
            districtsBn = "দার্জিলিং, কালিম্পং, কোচবিহার, জলপাইগুড়ি, নদিয়া",
            districtsHi = "दार्जिलिंग, कलिम्पोंग, कूचबिहार, जलपाईगुड़ी, नदिया",
            districtsEn = "Darjeeling, Kalimpong, Cooch Behar, Jalpaiguri, Nadia",
            cropsBn = "গাঁদা, গোলাপ, রজনীগন্ধা, গ্ল্যাডিওলাস, অর্কিড, ভেষজ উদ্ভিদ",
            cropsHi = "गेंदा, गुलाब, रजनीगंधा, ग्लेडियोलस, ऑर्किड, औषधीय पौधे",
            cropsEn = "Marigold, Rose, Tuberose, Gladiolus, Orchids, Medicinal Herbs",
            problemsBn = "বাণিজ্যিক ফুল চাষ, পাহাড়ি শোভাবর্ধনকারী উদ্ভিদ ও ভেষজ বংশবিস্তার",
            problemsHi = "व्यावसायिक पुष्प खेती, पहाड़ी सजावटी फसलें व औषधीय पौध प्रबंधन",
            problemsEn = "Commercial Floriculture, Hill Ornamental Crops, Medicinal & Aromatic Plant Propagation"
        ),
        "ubkv_biplab_mitra" to LocalizedExpertText(
            nameBn = "অধ্যাপক বিপ্লব মিত্র (Prof. Biplab Mitra)",
            nameHi = "प्रो. बिप्लब मित्रा (Prof. Biplab Mitra)",
            nameEn = "Prof. Biplab Mitra",
            designationBn = "অধ্যাপক ও বিভাগীয় প্রধান, কৃষিবিদ্যা (Agronomy) বিভাগ",
            designationHi = "प्रोफेसर एवं विभागाध्यक्ष, सस्य विज्ञान (Agronomy) विभाग",
            designationEn = "Professor & Head, Department of Agronomy",
            institutionBn = "উত্তর বঙ্গ কৃষি বিশ্ববিদ্যালয় (UBKV), পুণ্ডিবাড়ী, কোচবিহার",
            institutionHi = "उत्तर बंग कृषि विश्वविद्यालय (UBKV), पुंडीबाड़ी, कूचबिहार",
            institutionEn = "Uttar Banga Krishi Viswavidyalaya (UBKV), Pundibari, Cooch Behar",
            districtsBn = "কোচবিহার, জলপাইগুড়ি, আলিপুরদুয়ার, উত্তর ও দক্ষিণ দিনাজপুর, মালদা",
            districtsHi = "कूचबिहार, जलपाईगुड़ी, अलीपुरद्वार, उत्तर व दक्षिण दिनाजपुर, मालदा",
            districtsEn = "Cooch Behar, Jalpaiguri, Alipurduar, Uttar Dinajpur, Dakshin Dinajpur, Malda",
            cropsBn = "ধান, গম, ভুট্টা, সরিষা, আলু, পাট",
            cropsHi = "धान, गेहूँ, मक्का, सरसों, आलू, जूट",
            cropsEn = "Rice, Wheat, Maize, Mustard, Potato, Jute",
            problemsBn = "সংরক্ষণশীল কৃষি, শস্য বিন্যাস, বিনা কর্ষণ (Zero Tillage), পুষ্টি ও আগাছা দমন",
            problemsHi = "संरक्षण कृषि, फसल प्रणाली, शून्य जुताई, पोषण व खरपतवार प्रबंधन",
            problemsEn = "Conservation Agriculture, Cropping Systems, Zero Tillage, Nutrient & Weed Management"
        ),
        "ubkv_prodyut_paul" to LocalizedExpertText(
            nameBn = "অধ্যাপক প্রদ্যুৎ কুমার পাল (Prof. Prodyut Kumar Paul)",
            nameHi = "प्रो. प्रद्युत कुमार पॉल (Prof. Prodyut Kumar Paul)",
            nameEn = "Prof. Prodyut Kumar Paul",
            designationBn = "বিভাগীয় প্রধান, ফলবিজ্ঞান ও ফসল-পরবর্তী প্রযুক্তি বিভাগ",
            designationHi = "विभागाध्यक्ष, फल विज्ञान एवं कटाई-उपरांत प्रौद्योगिकी विभाग",
            designationEn = "Head of Department, Department of Pomology & Post Harvest Technology",
            institutionBn = "উদ্যানপালন অনুষদ, উত্তর বঙ্গ কৃষি বিশ্ববিদ্যালয় (UBKV)",
            institutionHi = "बागवानी संकाय, उत्तर बंग कृषि विश्वविद्यालय (UBKV)",
            institutionEn = "Faculty of Horticulture, Uttar Banga Krishi Viswavidyalaya (UBKV)",
            districtsBn = "মালদা, কোচবিহার, জলপাইগুড়ি, আলিপুরদুয়ার, দার্জিলিং, উত্তর ও দক্ষিণ দিনাজপুর",
            districtsHi = "मालदा, कूचबिहार, जलपाईगुड़ी, अलीपुरद्वार, दार्जिलिंग, उत्तर व दक्षिण दिनाजपुर",
            districtsEn = "Malda, Cooch Behar, Jalpaiguri, Alipurduar, Darjeeling, Uttar Dinajpur, Dakshin Dinajpur",
            cropsBn = "আম, আনারস, লিচু, কলা, কমলালেবু, লেবুজাতীয় ফল, কাঁঠাল",
            cropsHi = "आम, अनानास, लीची, केला, संतरा, नींबू वर्गीय फल, कटहल",
            cropsEn = "Mango, Pineapple, Litchi, Banana, Mandarin Orange, Citrus, Jackfruit",
            problemsBn = "ফল বাগান ব্যবস্থাপনা, ফলবিজ্ঞান (Pomology), সংগ্রহোত্তর সংরক্ষণ ও প্রক্রিয়াজাতকরণ",
            problemsHi = "फल बागान प्रबंधन, फल विज्ञान (Pomology), तुड़ाई-उपरांत भंडारण व प्रसंस्करण",
            problemsEn = "Fruit Orchard Management, Pomology, Post-Harvest Handling & Storage"
        ),
        "ubkv_tuhin_roy" to LocalizedExpertText(
            nameBn = "অধ্যাপক তুহিন নারায়ণ রায় (Prof. Tuhin Narayan Roy)",
            nameHi = "प्रो. तुहिन नारायण रॉय (Prof. Tuhin Narayan Roy)",
            nameEn = "Prof. Tuhin Narayan Roy",
            designationBn = "বিভাগীয় প্রধান, কৃষি অর্থনীতি (Agricultural Economics) বিভাগ",
            designationHi = "विभागाध्यक्ष, कृषि अर्थशास्त्र (Agricultural Economics) विभाग",
            designationEn = "Head of Department, Department of Agricultural Economics",
            institutionBn = "উত্তর বঙ্গ কৃষি বিশ্ববিদ্যালয় (UBKV), পুণ্ডিবাড়ী, কোচবিহার",
            institutionHi = "उत्तर बंग कृषि विश्वविद्यालय (UBKV), पुंडीबाड़ी, कूचबिहार",
            institutionEn = "Uttar Banga Krishi Viswavidyalaya (UBKV), Pundibari, Cooch Behar",
            districtsBn = "কোচবিহার, জলপাইগুড়ি, আলিপুরদুয়ার, দার্জিলিং, উত্তর ও দক্ষিণ দিনাজপুর, মালদা",
            districtsHi = "कूचबिहार, जलपाईगुड़ी, अलीपुरद्वार, दार्जिलिंग, उत्तर व दक्षिण दिनाजपुर, मालदा",
            districtsEn = "Cooch Behar, Jalpaiguri, Alipurduar, Darjeeling, Uttar Dinajpur, Dakshin Dinajpur, Malda",
            cropsBn = "মাঠ ফসল, শাকসবজি, পাট, চা, উদ্যান ফসল",
            cropsHi = "मैदानी फसलें, सब्जियाँ, जूट, चाय, बागवानी फसलें",
            cropsEn = "Field Crops, Vegetables, Jute, Tea, Horticulture",
            problemsBn = "খামার অর্থনীতি, কৃষি বিপণন, ব্যয়-লাভ বিশ্লেষণ ও ভ্যালু চেইন",
            problemsHi = "कृषि व्यवसाय प्रबंधन, कृषि विपणन, लागत-लाभ विश्लेषण व मूल्य श्रृंखला",
            problemsEn = "Farm Management Economics, Agricultural Marketing, Cost-Benefit & Crop Value Chains"
        ),

        // 5 Authoritative District Krishi Vigyan Kendras (KVKs)
        "kvk_darjeeling" to LocalizedExpertText(
            nameBn = "দার্জিলিং কৃষি বিজ্ঞান কেন্দ্র (Darjeeling KVK)",
            nameHi = "दार्जिलिंग कृषि विज्ञान केंद्र (Darjeeling KVK)",
            nameEn = "Darjeeling Krishi Vigyan Kendra (ICAR-UBKV)",
            designationBn = "জেলা কৃষি পরামর্শ ও কৃষক প্রশিক্ষণ কেন্দ্র",
            designationHi = "जिला कृषि सलाह एवं किसान प्रशिक्षण केंद्र",
            designationEn = "District Agricultural Advisory & Farmer Training Centre",
            institutionBn = "কালিম্পং / দার্জিলিং KVK, UBKV এবং ICAR জোন V",
            institutionHi = "कलिम्पोंग / दार्जिलिंग KVK, UBKV व ICAR ज़ोन V",
            institutionEn = "Kalimpong / Darjeeling KVK, UBKV & ICAR Zone V",
            districtsBn = "দার্জিলিং, কালিম্পং, কার্শিয়াং, মিরিক",
            districtsHi = "दार्जिलिंग, कलिम्पोंग, कर्सियांग, मिरिक",
            districtsEn = "Darjeeling, Kalimpong, Kurseong, Mirik",
            cropsBn = "বড় এলাচ, কমলালেবু, আদা, জৈব সবজি, ফুল",
            cropsHi = "बड़ी इलायची, संतरा, अदरक, जैविक सब्जियाँ, फूल",
            cropsEn = "Large Cardamom, Mandarin Orange, Ginger, Organic Vegetables, Floriculture",
            problemsBn = "পাহাড়ি ধাপ চাষ, কমলা গাছের ক্ষয়, আদার পচা রোগ, জৈব সার্টিফিকেশন",
            problemsHi = "पहाड़ी सीढ़ीदार खेती, संतरा मुरझान, अदरक सड़न, जैविक प्रमाणन",
            problemsEn = "Hill Terrace Agronomy, Citrus Decline, Ginger Soft Rot, Organic Hill Certification"
        ),
        "kvk_cooch_behar" to LocalizedExpertText(
            nameBn = "কোচবিহার কৃষি বিজ্ঞান কেন্দ্র (Cooch Behar KVK)",
            nameHi = "कूचबिहार कृषि विज्ञान केंद्र (Cooch Behar KVK)",
            nameEn = "Cooch Behar Krishi Vigyan Kendra (UBKV)",
            designationBn = "জেলা কৃষি পরামর্শ, মাটি পরীক্ষা ও বীজ প্রশিক্ষণ",
            designationHi = "जिला कृषि सलाह, मिट्टी जांच व बीज प्रशिक्षण",
            designationEn = "District Agricultural Advisory, Soil Testing & Seed Training",
            institutionBn = "কোচবিহার KVK, পুণ্ডিবাড়ী, UBKV",
            institutionHi = "कूचबिहार KVK, पुंडीबाड़ी, UBKV",
            institutionEn = "Cooch Behar KVK, Pundibari, UBKV",
            districtsBn = "কোচবিহার, দিনহাটা, মাথাভাঙ্গা, তুফানগঞ্জ, মেখলিগঞ্জ",
            districtsHi = "कूचबिहार, दिनहाटा, माथाभांगा, तूफानगंज, मेखलीगंज",
            districtsEn = "Cooch Behar, Dinhata, Mathabhanga, Tufanganj, Mekhliganj",
            cropsBn = "আমন ও বোরো ধান, আলু, পাট, সরিষা, শীতকালীন সবজি, পশুপালন",
            cropsHi = "अमन व बोरो धान, आलू, जूट, सरसों, शीतकालीन सब्जियाँ, पशुपालन",
            cropsEn = "Aman & Boro Paddy, Potato, Jute, Mustard, Winter Vegetables, Livestock",
            problemsBn = "কৃষি সম্প্রসারণ, বীজ উৎপাদন, সয়েল হেলথ কার্ড পরীক্ষা ও মাঠ প্রদর্শনী",
            problemsHi = "कृषि विस्तार, बीज उत्पादन, मृदा स्वास्थ्य कार्ड जांच व किसान पाठशाला",
            problemsEn = "Frontline Extension, Seed Production, Soil Health Card Testing, Farmer Field Schools"
        ),
        "kvk_uttar_dinajpur" to LocalizedExpertText(
            nameBn = "উত্তর দিনাজপুর কৃষি বিজ্ঞান কেন্দ্র (Uttar Dinajpur KVK)",
            nameHi = "उत्तर दिनाजपुर कृषि विज्ञान केंद्र (Uttar Dinajpur KVK)",
            nameEn = "Uttar Dinajpur Krishi Vigyan Kendra (UBKV)",
            designationBn = "জেলা কৃষি সম্প্রসারণ ও পশুপালন পরামর্শ",
            designationHi = "जिला कृषि विस्तार एवं पशुपालन सलाह",
            designationEn = "District Agricultural Extension & Livestock Advisory",
            institutionBn = "উত্তর দিনাজপুর KVK, চোপড়া, UBKV",
            institutionHi = "उत्तर दिनाजपुर KVK, चोपड़ा, UBKV",
            institutionEn = "Uttar Dinajpur KVK, Chopra, UBKV",
            districtsBn = "উত্তর দিনাজপুর, রায়গঞ্জ, ইসলামপুর, চোপড়া, কালিয়াগঞ্জ",
            districtsHi = "उत्तर दिनाजपुर, रायगंज, इस्लामपुर, चोपड़ा, कालियागंज",
            districtsEn = "Uttar Dinajpur, Raiganj, Islampur, Chopra, Kaliaganj",
            cropsBn = "ভুট্টা, ধান, আলু, পাট, আনারস, দুগ্ধ ও পোল্ট্রি",
            cropsHi = "मक्का, धान, आलू, जूट, अनानास, डेयरी व पोल्ट्री",
            cropsEn = "Maize, Paddy, Potato, Jute, Pineapple, Dairy & Poultry",
            problemsBn = "সুষম সার ব্যবহার, ভুট্টার ফল আর্মিওয়ার্ম পরামর্শ, আনারস চাষ",
            problemsHi = "संतुलित उर्वरक उपयोग, मक्का फॉल आर्मीवर्म सलाह, अनानास खेती",
            problemsEn = "Balanced Fertilizer Use, Maize Fall Armyworm Advisory, Pineapple Cultivation"
        ),
        "kvk_dakshin_dinajpur" to LocalizedExpertText(
            nameBn = "দক্ষিণ দিনাজপুর কৃষি বিজ্ঞান কেন্দ্র (Dakshin Dinajpur KVK)",
            nameHi = "दक्षिण दिनाजपुर कृषि विज्ञान केंद्र (Dakshin Dinajpur KVK)",
            nameEn = "Dakshin Dinajpur Krishi Vigyan Kendra (UBKV)",
            designationBn = "জেলা কৃষি পরামর্শ ও মৎস্য চাষ সম্প্রসারণ",
            designationHi = "जिला कृषि सलाह एवं मत्स्य पालन विस्तार",
            designationEn = "District Agricultural Advisory & Aquaculture Extension",
            institutionBn = "দক্ষিণ দিনাজপুর KVK, মাঝিয়ান, UBKV",
            institutionHi = "दक्षिण दिनाजपुर KVK, माझियान, UBKV",
            institutionEn = "Dakshin Dinajpur KVK, Majhian, UBKV",
            districtsBn = "দক্ষিণ দিনাজপুর, বালুরঘাট, গঙ্গারামপুর, পতিরাম",
            districtsHi = "दक्षिण दिनाजपुर, बालुरघाट, गंगारामपुर, पतिराम",
            districtsEn = "Dakshin Dinajpur, Balurghat, Gangarampur, Patiram",
            cropsBn = "ধান, সরিষা, ডালশস্য, শাকসবজি, মিশ্র মৎস্য চাষ",
            cropsHi = "धान, सरसों, दलहन, सब्जियाँ, मिश्रित मत्स्य पालन",
            cropsEn = "Paddy, Mustard, Pulses, Vegetables, Composite Fish Farming",
            problemsBn = "ধান-মাছ সমন্বিত চাষ, পুকুরের জলের মান ও তৈলবীজ-ডালশস্য উৎপাদন",
            problemsHi = "धान-मछली एकीकृत खेती, तालाब जल गुणवत्ता व दलहन-तिलहन उत्पादन",
            problemsEn = "Integrated Rice-Fish Farming, Pond Water Quality, Oilseed & Pulse Productivity"
        ),
        "kvk_malda" to LocalizedExpertText(
            nameBn = "মালদা কৃষি বিজ্ঞান কেন্দ্র (Malda KVK)",
            nameHi = "मालदा कृषि विज्ञान केंद्र (Malda KVK)",
            nameEn = "Malda Krishi Vigyan Kendra (UBKV)",
            designationBn = "উদ্যানপালন, আমবাগান ও জেলা কৃষি পরামর্শ",
            designationHi = "बागवानी, आम बागान व जिला कृषि सलाह",
            designationEn = "Horticulture, Mango Orchard & District Agricultural Advisory",
            institutionBn = "মালদা KVK, রতুয়া, UBKV",
            institutionHi = "मालदा KVK, रतुआ, UBKV",
            institutionEn = "Malda KVK, Ratua, UBKV",
            districtsBn = "মালদা, ইংরেজবাজার, রতুয়া, চাঁচল, গাজোল",
            districtsHi = "मालदा, इंग्लिश बाजार, रतुआ, चांचल, गाजोल",
            districtsEn = "Malda, English Bazar, Ratua, Chanchal, Gazole",
            cropsBn = "আম (হিমসাগর, ফজলি, ল্যাংড়া), লিচু, ভুট্টা, ধান, ডালশস্য, সবজি",
            cropsHi = "आम (हिमसागर, फजली, लंगड़ा), लीची, मक्का, धान, दलहन, सब्जियाँ",
            cropsEn = "Mango (Himsagar, Fazli, Langra), Litchi, Maize, Paddy, Pulses, Vegetables",
            problemsBn = "আমের হপার ও ফ্রুট ফ্লাই দমন, বাগান ছাঁটাই ও ফসল-পরবর্তী সংরক্ষণ",
            problemsHi = "आम का भुनगा व फल मक्खी नियंत्रण, बाग छंटाई व तुड़ाई के बाद देखभाल",
            problemsEn = "Mango Hopper & Fruit Fly Control, Orchard Canopy Management, Post-Harvest Care"
        ),
        "icar_atari_kolkata" to LocalizedExpertText(
            nameBn = "ICAR-ATARI কলকাতা (জোন V সম্প্রসারণ নেটওয়ার্ক)",
            nameHi = "ICAR-ATARI कोलकाता (ज़ोन V कृषि विस्तार नेटवर्क)",
            nameEn = "ICAR-ATARI Kolkata (Zone V Extension Network)",
            designationBn = "আঞ্চলিক কৃষি প্রযুক্তি প্রয়োগ গবেষণা কেন্দ্র",
            designationHi = "क्षेत्रीय कृषि प्रौद्योगिकी अनुप्रयोग अनुसंधान संस्थान",
            designationEn = "Regional Agricultural Technology Application Research Institute",
            institutionBn = "ICAR-ATARI জোন V, সল্টলেক, কলকাতা",
            institutionHi = "ICAR-ATARI ज़ोन V, सॉल्ट लेक, कोलकाता",
            institutionEn = "ICAR-ATARI Zone V, Salt Lake, Kolkata",
            districtsBn = "সমগ্র পশ্চিমবঙ্গ জেলা, ওড়িশা, আন্দামান ও নিকোবর",
            districtsHi = "समस्त पश्चिम बंगाल जिले, ओडिशा, अंडमान व निकोबार",
            districtsEn = "All West Bengal Districts, Andaman & Nicobar, Odisha",
            cropsBn = "জলবায়ু-সহনশীল ফসল, ধান, ডালশস্য, তৈলবীজ, সমন্বিত কৃষি",
            cropsHi = "जलवायु-अनुकूल फसलें, धान, दलहन, तिलहन, एकीकृत कृषि",
            cropsEn = "Climate-Resilient Crops, Rice, Pulses, Oilseeds, Integrated Farming",
            problemsBn = "NICRA জলবায়ু-সহনশীল চাষ, জেলা KVK সমন্বয় ও প্রযুক্তি মূল্যায়ন",
            problemsHi = "NICRA जलवायु-अनुकूल खेती, जिला KVK समन्वय व तकनीक मूल्यांकन",
            problemsEn = "NICRA Climate-Resilient Practices, District KVK Coordination, Technology Assessment"
        ),
        "wb_agri_matir_katha" to LocalizedExpertText(
            nameBn = "কৃষি দপ্তর, পশ্চিমবঙ্গ সরকার (মাটির কথা)",
            nameHi = "कृषि विभाग, पश्चिम बंगाल सरकार (मातिर कथा)",
            nameEn = "Dept. of Agriculture, Govt. of West Bengal (Matir Katha)",
            designationBn = "রাজ্য কৃষি পরামর্শ ও ব্লক কৃষক বন্ধু সহায়তা",
            designationHi = "राज्य कृषि सलाह व ब्लॉक कृषक बंधु सहायता",
            designationEn = "State Agricultural Advisory & Block Krishak Bandhu Support",
            institutionBn = "কৃষি দপ্তর, পশ্চিমবঙ্গ সরকার",
            institutionHi = "कृषि विभाग, पश्चिम बंगाल सरकार",
            institutionEn = "Department of Agriculture, Government of West Bengal",
            districtsBn = "পশ্চিমবঙ্গের সকল ব্লক ও জেলা",
            districtsHi = "पश्चिम बंगाल के सभी ब्लॉक व जिले",
            districtsEn = "All West Bengal Blocks & Districts",
            cropsBn = "ধান, আলু, সরিষা, পাট, ডালশস্য, শাকসবজি",
            cropsHi = "धान, आलू, सरसों, जूट, दलहन, सब्जियाँ",
            cropsEn = "Paddy, Potato, Mustard, Jute, Pulses, Vegetables",
            problemsBn = "ব্লক ভিত্তিক ফসল পরামর্শ, বীজ প্রত্যয়ন, ক্ষুদ্র সেচ ও মাটি পরীক্ষা",
            problemsHi = "ब्लॉक स्तरीय फसल सलाह, बीज प्रमाणन, सूक्ष्म सिंचाई व मिट्टी जांच",
            problemsEn = "Block-level Crop Advisories, Seed Certification, Micro-Irrigation & Soil Testing"
        )
    )

    fun getDisplayName(expert: ExpertEntity, lang: AppLanguage): String {
        val loc = expertMap[expert.id] ?: return stripForNonBengali(expert.name, lang)
        return when (lang) {
            AppLanguage.BENGALI -> loc.nameBn
            AppLanguage.HINDI -> loc.nameHi
            AppLanguage.ENGLISH -> loc.nameEn
        }
    }

    fun getDisplayDesignation(expert: ExpertEntity, lang: AppLanguage): String {
        val loc = expertMap[expert.id] ?: return stripForNonBengali(expert.designation, lang)
        return when (lang) {
            AppLanguage.BENGALI -> loc.designationBn
            AppLanguage.HINDI -> loc.designationHi
            AppLanguage.ENGLISH -> loc.designationEn
        }
    }

    fun getDisplayInstitution(expert: ExpertEntity, lang: AppLanguage): String {
        val loc = expertMap[expert.id] ?: return stripForNonBengali(expert.institution, lang)
        return when (lang) {
            AppLanguage.BENGALI -> loc.institutionBn
            AppLanguage.HINDI -> loc.institutionHi
            AppLanguage.ENGLISH -> loc.institutionEn
        }
    }

    fun getDisplayDistricts(expert: ExpertEntity, lang: AppLanguage): String {
        val loc = expertMap[expert.id] ?: return stripForNonBengali(expert.districtsServed, lang)
        return when (lang) {
            AppLanguage.BENGALI -> loc.districtsBn
            AppLanguage.HINDI -> loc.districtsHi
            AppLanguage.ENGLISH -> loc.districtsEn
        }
    }

    fun getDisplayCrops(expert: ExpertEntity, lang: AppLanguage): String {
        val loc = expertMap[expert.id] ?: return stripForNonBengali(expert.supportedCrops, lang)
        return when (lang) {
            AppLanguage.BENGALI -> loc.cropsBn
            AppLanguage.HINDI -> loc.cropsHi
            AppLanguage.ENGLISH -> loc.cropsEn
        }
    }

    fun getDisplayProblems(expert: ExpertEntity, lang: AppLanguage): String {
        val loc = expertMap[expert.id] ?: return stripForNonBengali(expert.specializedProblems, lang)
        return when (lang) {
            AppLanguage.BENGALI -> loc.problemsBn
            AppLanguage.HINDI -> loc.problemsHi
            AppLanguage.ENGLISH -> loc.problemsEn
        }
    }

    fun getDisplayLanguages(expert: ExpertEntity, lang: AppLanguage): String {
        return when (lang) {
            AppLanguage.BENGALI -> expert.languages
            AppLanguage.HINDI -> expert.languages.replace("বাংলা", "बांग्ला")
            AppLanguage.ENGLISH -> expert.languages.replace("বাংলা", "Bengali").replace("हिन्दी", "Hindi")
        }
    }

    fun getNotAvailableLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> "তথ্য উপলব্ধ নয়"
        AppLanguage.HINDI -> "उपलब्ध नहीं"
        AppLanguage.ENGLISH -> "Not available"
    }

    fun getDisplayFee(fee: String, lang: AppLanguage): String {
        if (fee.isBlank()) {
            return getNotAvailableLabel(lang)
        }
        if (fee.contains("বিনামূল্যে") || fee.contains("Free", ignoreCase = true)) {
            return when (lang) {
                AppLanguage.BENGALI -> "বিনামূল্যে (Free Advisory)"
                AppLanguage.HINDI -> "निःशुल्क (Free Advisory)"
                AppLanguage.ENGLISH -> "Free Advisory"
            }
        }
        return stripForNonBengali(fee, lang)
    }

    fun getAvailabilityLabel(status: String, lang: AppLanguage): String = when (status) {
        "INSTITUTION_DIRECTORY" -> when (lang) {
            AppLanguage.BENGALI -> "পাবলিক ডিরেক্টরি তথ্য"
            AppLanguage.HINDI -> "सार्वजनिक संस्था रिकॉर्ड"
            AppLanguage.ENGLISH -> "Public Directory Record"
        }
        "CONSULTATION_ACTIVE", "ONLINE_NOW", "AVAILABLE_TODAY" -> when (lang) {
            AppLanguage.BENGALI -> "ইন-অ্যাপ পরামর্শ সক্রিয়"
            AppLanguage.HINDI -> "इन-ऐप परामर्श सक्रिय"
            AppLanguage.ENGLISH -> "In-App Consultation Active"
        }
        "APPOINTMENT_ONLY" -> when (lang) {
            AppLanguage.BENGALI -> "পূর্বনির্ধারিত বুকিং"
            AppLanguage.HINDI -> "अपॉइंटमेंट द्वारा"
            AppLanguage.ENGLISH -> "By Appointment"
        }
        else -> when (lang) {
            AppLanguage.BENGALI -> "অনুপলব্ধ"
            AppLanguage.HINDI -> "उपलब्ध नहीं"
            AppLanguage.ENGLISH -> "Unavailable"
        }
    }

    fun getAppointmentStatusLabel(status: String, lang: AppLanguage): String = when (status) {
        "CONFIRMED" -> when (lang) {
            AppLanguage.BENGALI -> "নিশ্চিত (Confirmed)"
            AppLanguage.HINDI -> "पुष्ट (Confirmed)"
            AppLanguage.ENGLISH -> "Confirmed"
        }
        "PENDING" -> when (lang) {
            AppLanguage.BENGALI -> "বিচারাধীন (Pending)"
            AppLanguage.HINDI -> "लंबित (Pending)"
            AppLanguage.ENGLISH -> "Pending"
        }
        "REJECTED" -> when (lang) {
            AppLanguage.BENGALI -> "প্রত্যাখ্যাত (Rejected)"
            AppLanguage.HINDI -> "अस्वीकृत (Rejected)"
            AppLanguage.ENGLISH -> "Rejected"
        }
        "COMPLETED" -> when (lang) {
            AppLanguage.BENGALI -> "সম্পন্ন (Completed)"
            AppLanguage.HINDI -> "पूर्ण (Completed)"
            AppLanguage.ENGLISH -> "Completed"
        }
        "CANCELLED" -> when (lang) {
            AppLanguage.BENGALI -> "বাতিল (Cancelled)"
            AppLanguage.HINDI -> "रद्द (Cancelled)"
            AppLanguage.ENGLISH -> "Cancelled"
        }
        else -> status
    }

    fun getQuestionStatusLabel(status: String, lang: AppLanguage): String = when (status) {
        "OPEN" -> when (lang) {
            AppLanguage.BENGALI -> "নতুন প্রশ্ন (Open)"
            AppLanguage.HINDI -> "नया प्रश्न (Open)"
            AppLanguage.ENGLISH -> "Open"
        }
        "IN_REVIEW" -> when (lang) {
            AppLanguage.BENGALI -> "পর্যালোচনাধীন"
            AppLanguage.HINDI -> "समीक्षाधीन"
            AppLanguage.ENGLISH -> "In Review"
        }
        "ANSWERED" -> when (lang) {
            AppLanguage.BENGALI -> "উত্তর দেওয়া হয়েছে"
            AppLanguage.HINDI -> "उत्तर दिया गया"
            AppLanguage.ENGLISH -> "Answered"
        }
        "FOLLOW_UP" -> when (lang) {
            AppLanguage.BENGALI -> "ফলো-আপ নির্ধারিত"
            AppLanguage.HINDI -> "फॉलो-अप निर्धारित"
            AppLanguage.ENGLISH -> "Follow-Up"
        }
        else -> status
    }

    fun getConsultationMethodLabel(method: String, lang: AppLanguage): String = when (method) {
        "VIDEO_CALL" -> when (lang) {
            AppLanguage.BENGALI -> "ভিডিও কল (অফলাইনে/এখন অপ্রস্তুত)"
            AppLanguage.HINDI -> "वीडियो कॉल (अभी उपलब्ध नहीं)"
            AppLanguage.ENGLISH -> "Video Call (Unavailable)"
        }
        "AUDIO_CALL" -> when (lang) {
            AppLanguage.BENGALI -> "অডিও কল (এখন অপ্রস্তুত)"
            AppLanguage.HINDI -> "ऑडियो कॉल (अभी उपलब्ध नहीं)"
            AppLanguage.ENGLISH -> "Audio Call (Unavailable)"
        }
        "CALLBACK_REQUEST" -> when (lang) {
            AppLanguage.BENGALI -> "কলব্যাক অনুরোধ"
            AppLanguage.HINDI -> "कॉलबैक अनुरोध"
            AppLanguage.ENGLISH -> "Callback Request"
        }
        "CHAT", "IN_APP_ANSWER" -> when (lang) {
            AppLanguage.BENGALI -> "ইন-অ্যাপ চ্যাট ও বার্তা"
            AppLanguage.HINDI -> "इन-ऐप चैट व संदेश"
            AppLanguage.ENGLISH -> "In-App Chat & Advisory"
        }
        "FARM_VISIT" -> when (lang) {
            AppLanguage.BENGALI -> "মাঠে / কেন্দ্রে পরিদর্শন"
            AppLanguage.HINDI -> "खेत / केंद्र विजिट"
            AppLanguage.ENGLISH -> "Field / Centre Visit"
        }
        else -> method
    }

    fun getDisplayAppointmentExpertName(expertId: String, rawName: String, lang: AppLanguage): String {
        val loc = expertMap[expertId]
        if (loc != null) {
            return when (lang) {
                AppLanguage.BENGALI -> loc.nameBn
                AppLanguage.HINDI -> loc.nameHi
                AppLanguage.ENGLISH -> loc.nameEn
            }
        }
        return stripForNonBengali(rawName, lang)
    }

    fun getDisplaySampleText(raw: String, lang: AppLanguage): String {
        if (lang == AppLanguage.BENGALI) return raw
        return when (raw) {
            "সাধারণ ফসল" -> if (lang == AppLanguage.HINDI) "सामान्य फसल" else "General Crop"
            "বিশেষজ্ঞের সার্বিক পরামর্শ" -> if (lang == AppLanguage.HINDI) "विशेषज्ञ का समग्र परामर्श" else "General expert consultation"
            "কৃষক নিজে বাতিল করেছেন" -> if (lang == AppLanguage.HINDI) "किसान द्वारा रद्द किया गया" else "Cancelled by farmer"
            else -> stripForNonBengali(raw, lang)
        }
    }

    private fun stripForNonBengali(raw: String, lang: AppLanguage): String {
        if (lang == AppLanguage.BENGALI) return raw
        val hasBengali = raw.any { it in '\u0980'..'\u09FF' }
        if (!hasBengali) return raw
        val parenMatch = Regex("\\(([^()]+)\\)").findAll(raw)
            .map { it.groupValues[1].trim() }
            .firstOrNull { candidate -> candidate.none { ch -> ch in '\u0980'..'\u09FF' } && candidate.any { ch -> ch.isLetter() } }
        if (parenMatch != null) return parenMatch
        return raw.replace(Regex("[\u0980-\u09FF]+"), "").trim().ifBlank {
            if (lang == AppLanguage.HINDI) "अतिरिक्त जानकारी" else "Additional Info"
        }
    }
}
