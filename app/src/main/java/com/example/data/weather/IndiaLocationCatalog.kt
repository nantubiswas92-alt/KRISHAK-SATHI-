package com.example.data.weather

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class IndianDistrictEntry(
    val id: String,
    val state: String,
    val district: String,
    val locality: String,
    val samplePinPrefix: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Verified Indian agricultural district & city coordinate directory supporting
 * fallback selection when GPS permission is denied or user adds multiple farm locations.
 */
object IndiaLocationCatalog {

    val entries: List<IndianDistrictEntry> = listOf(
        // West Bengal (Siliguri & nearby North Bengal priority locations first)
        IndianDistrictEntry("wb_siliguri", "West Bengal", "Darjeeling", "Siliguri", "734", 26.7100, 88.4285),
        IndianDistrictEntry("wb_matigara", "West Bengal", "Darjeeling", "Matigara (Siliguri)", "734", 26.7165, 88.3852),
        IndianDistrictEntry("wb_naxalbari", "West Bengal", "Darjeeling", "Naxalbari (Siliguri)", "734", 26.6836, 88.1984),
        IndianDistrictEntry("wb_bagdogra", "West Bengal", "Darjeeling", "Bagdogra (Siliguri)", "734", 26.6812, 88.3286),
        IndianDistrictEntry("wb_darjeeling", "West Bengal", "Darjeeling", "Darjeeling Hills", "734", 27.0410, 88.2663),
        IndianDistrictEntry("wb_kalimpong", "West Bengal", "Kalimpong", "Kalimpong", "734", 27.0594, 88.4695),
        IndianDistrictEntry("wb_jalpaiguri", "West Bengal", "Jalpaiguri", "Jalpaiguri", "735", 26.5435, 88.7205),
        IndianDistrictEntry("wb_alipurduar", "West Bengal", "Alipurduar", "Alipurduar", "736", 26.4892, 89.5271),
        IndianDistrictEntry("wb_cooch_behar", "West Bengal", "Cooch Behar", "Cooch Behar", "736", 26.3242, 89.4510),
        IndianDistrictEntry("wb_uttar_dinajpur", "West Bengal", "Uttar Dinajpur", "Raiganj", "733", 25.6164, 88.1256),
        IndianDistrictEntry("wb_dakshin_dinajpur", "West Bengal", "Dakshin Dinajpur", "Balurghat", "733", 25.2215, 88.7689),
        IndianDistrictEntry("wb_malda", "West Bengal", "Malda", "Malda", "732", 25.0108, 88.1411),
        IndianDistrictEntry("wb_murshidabad", "West Bengal", "Murshidabad", "Berhampore", "742", 24.1003, 88.2515),
        IndianDistrictEntry("wb_nadia", "West Bengal", "Nadia", "Krishnanagar", "741", 23.4013, 88.5016),
        IndianDistrictEntry("wb_hooghly", "West Bengal", "Hooghly", "Chinsurah", "712", 22.8950, 88.4025),
        IndianDistrictEntry("wb_purba_bardhaman", "West Bengal", "Purba Bardhaman", "Bardhaman", "713", 23.2324, 87.8615),
        IndianDistrictEntry("wb_birbhum", "West Bengal", "Birbhum", "Suri", "731", 23.9102, 87.5270),
        IndianDistrictEntry("wb_bankura", "West Bengal", "Bankura", "Bankura", "722", 23.2313, 87.0784),
        IndianDistrictEntry("wb_purba_medinipur", "West Bengal", "Purba Medinipur", "Tamluk", "721", 22.2974, 87.9219),
        IndianDistrictEntry("wb_paschim_medinipur", "West Bengal", "Paschim Medinipur", "Midnapore", "721", 22.4257, 87.3199),
        IndianDistrictEntry("wb_north_24_parganas", "West Bengal", "North 24 Parganas", "Barasat", "700", 22.7228, 88.4806),
        IndianDistrictEntry("wb_south_24_parganas", "West Bengal", "South 24 Parganas", "Baruipur", "743", 22.3654, 88.4316),

        // Remaining All Indian States & Union Territories
        IndianDistrictEntry("ap_guntur", "Andhra Pradesh", "Guntur", "Guntur", "522", 16.3067, 80.4365),
        IndianDistrictEntry("ar_itanagar", "Arunachal Pradesh", "Papum Pare", "Itanagar", "791", 27.0844, 93.6053),
        IndianDistrictEntry("as_guwahati", "Assam", "Kamrup Metro", "Guwahati", "781", 26.1445, 91.7362),
        IndianDistrictEntry("as_dibrugarh", "Assam", "Dibrugarh", "Dibrugarh (Tea Belt)", "786", 27.4728, 94.9120),
        IndianDistrictEntry("as_jorhat", "Assam", "Jorhat", "Jorhat", "785", 26.7509, 94.2037),
        IndianDistrictEntry("br_patna", "Bihar", "Patna", "Patna", "800", 25.5941, 85.1376),
        IndianDistrictEntry("br_purnia", "Bihar", "Purnia", "Purnia", "854", 25.7771, 87.4753),
        IndianDistrictEntry("br_muzaffarpur", "Bihar", "Muzaffarpur", "Muzaffarpur", "842", 26.1197, 85.3910),
        IndianDistrictEntry("cg_raipur", "Chhattisgarh", "Raipur", "Raipur", "492", 21.2514, 81.6296),
        IndianDistrictEntry("ga_panaji", "Goa", "North Goa", "Panaji", "403", 15.4909, 73.8278),
        IndianDistrictEntry("gj_anand", "Gujarat", "Anand", "Anand", "388", 22.5645, 72.9289),
        IndianDistrictEntry("hr_karnal", "Haryana", "Karnal", "Karnal", "132", 29.6857, 76.9905),
        IndianDistrictEntry("hp_shimla", "Himachal Pradesh", "Shimla", "Shimla", "171", 31.1048, 77.1734),
        IndianDistrictEntry("jh_ranchi", "Jharkhand", "Ranchi", "Ranchi", "834", 23.3441, 85.3096),
        IndianDistrictEntry("ka_bengaluru_rural", "Karnataka", "Bengaluru Rural", "Bengaluru", "560", 12.9716, 77.5946),
        IndianDistrictEntry("kl_thrissur", "Kerala", "Thrissur", "Thrissur", "680", 10.5276, 76.2144),
        IndianDistrictEntry("mp_indore", "Madhya Pradesh", "Indore", "Indore", "452", 22.7196, 75.8577),
        IndianDistrictEntry("mh_nashik", "Maharashtra", "Nashik", "Nashik", "422", 19.9975, 73.7898),
        IndianDistrictEntry("mh_pune", "Maharashtra", "Pune", "Pune", "411", 18.5204, 73.8567),
        IndianDistrictEntry("mn_imphal", "Manipur", "Imphal West", "Imphal", "795", 24.8170, 93.9368),
        IndianDistrictEntry("ml_shillong", "Meghalaya", "East Khasi Hills", "Shillong", "793", 25.5788, 91.8933),
        IndianDistrictEntry("mz_aizawl", "Mizoram", "Aizawl", "Aizawl", "796", 23.7271, 92.7176),
        IndianDistrictEntry("nl_kohima", "Nagaland", "Kohima", "Kohima", "797", 25.6751, 94.1086),
        IndianDistrictEntry("od_cuttack", "Odisha", "Cuttack", "Cuttack", "753", 20.4625, 85.8830),
        IndianDistrictEntry("od_sambalpur", "Odisha", "Sambalpur", "Sambalpur", "768", 21.4669, 83.9812),
        IndianDistrictEntry("pb_ludhiana", "Punjab", "Ludhiana", "Ludhiana", "141", 30.9010, 75.8573),
        IndianDistrictEntry("rj_jaipur", "Rajasthan", "Jaipur", "Jaipur", "302", 26.9124, 75.7873),
        IndianDistrictEntry("sk_gangtok", "Sikkim", "Gangtok", "Gangtok", "737", 27.3314, 88.6138),
        IndianDistrictEntry("tn_coimbatore", "Tamil Nadu", "Coimbatore", "Coimbatore", "641", 11.0168, 76.9558),
        IndianDistrictEntry("tg_hyderabad", "Telangana", "Hyderabad", "Hyderabad", "500", 17.3850, 78.4867),
        IndianDistrictEntry("tr_agartala", "Tripura", "West Tripura", "Agartala", "799", 23.8315, 91.2868),
        IndianDistrictEntry("up_lucknow", "Uttar Pradesh", "Lucknow", "Lucknow", "226", 26.8467, 80.9462),
        IndianDistrictEntry("up_varanasi", "Uttar Pradesh", "Varanasi", "Varanasi", "221", 25.3176, 82.9739),
        IndianDistrictEntry("up_agra", "Uttar Pradesh", "Agra", "Agra", "282", 27.1767, 78.0081),
        IndianDistrictEntry("uk_dehradun", "Uttarakhand", "Dehradun", "Dehradun", "248", 30.3165, 78.0322),

        // All 8 Union Territories
        IndianDistrictEntry("an_portblair", "Andaman and Nicobar Islands", "South Andaman", "Sri Vijaya Puram (Port Blair)", "744", 11.6234, 92.7265),
        IndianDistrictEntry("ch_chandigarh", "Chandigarh", "Chandigarh", "Chandigarh", "160", 30.7333, 76.7794),
        IndianDistrictEntry("dn_silvassa", "Dadra and Nagar Haveli and Daman and Diu", "Dadra and Nagar Haveli", "Silvassa", "396", 20.2734, 73.0192),
        IndianDistrictEntry("dl_newdelhi", "Delhi", "New Delhi", "New Delhi (Pusa ICAR)", "110", 28.6369, 77.1520),
        IndianDistrictEntry("jk_srinagar", "Jammu and Kashmir", "Srinagar", "Srinagar", "190", 34.0837, 74.7973),
        IndianDistrictEntry("la_leh", "Ladakh", "Leh", "Leh", "194", 34.1526, 77.5771),
        IndianDistrictEntry("ld_kavaratti", "Lakshadweep", "Lakshadweep", "Kavaratti", "682", 10.5667, 72.6417),
        IndianDistrictEntry("py_puducherry", "Puducherry", "Puducherry", "Puducherry", "605", 11.9416, 79.8083)
    )

    val states: List<String> = entries.map { it.state }.distinct()

    fun districtsForState(state: String): List<IndianDistrictEntry> =
        entries.filter { it.state.equals(state, ignoreCase = true) }

    fun searchLocal(query: String): List<IndianDistrictEntry> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return entries
        return entries.filter {
            it.locality.lowercase().contains(q) ||
                it.district.lowercase().contains(q) ||
                it.state.lowercase().contains(q) ||
                (q.length >= 3 && q.startsWith(it.samplePinPrefix))
        }
    }

    fun matchByPinPrefix(pinCode: String): IndianDistrictEntry? {
        val clean = pinCode.filter { it.isDigit() }
        if (clean.length < 3) return null
        val prefix = clean.take(3)
        return entries.firstOrNull { it.samplePinPrefix == prefix }
    }

    fun findNearestCatalogEntry(lat: Double, lon: Double): IndianDistrictEntry {
        return entries.minBy { distanceKm(lat, lon, it.latitude, it.longitude) }
    }

    fun toFarmLocation(entry: IndianDistrictEntry, userId: String, labelOverride: String? = null): FarmLocation {
        return FarmLocation(
            id = "loc_${entry.id}_${userId.take(12)}",
            userId = userId,
            label = labelOverride?.takeIf { it.isNotBlank() } ?: "${entry.locality} Farm",
            state = entry.state,
            district = entry.district,
            locality = entry.locality,
            pinCode = if (entry.samplePinPrefix.length == 3) "${entry.samplePinPrefix}001" else "",
            latitude = entry.latitude,
            longitude = entry.longitude,
            isDefault = false,
            sourceType = LocationSourceType.MANUAL_CATALOG
        )
    }

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
