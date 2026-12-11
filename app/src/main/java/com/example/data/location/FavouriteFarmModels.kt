package com.example.data.location

import androidx.annotation.Keep
import com.example.data.model.AppLanguage
import com.example.data.weather.FarmLocation
import com.example.data.weather.LocationSourceType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class AdminLocationState(
    val code: String = "",
    val name: String = "",
    val nameBn: String = "",
    val nameHi: String = "",
    val updatedAt: Timestamp? = null
) {
    fun getLocalizedName(language: AppLanguage): String = when (language) {
        AppLanguage.BENGALI -> nameBn.ifBlank { name }
        AppLanguage.HINDI -> nameHi.ifBlank { name }
        AppLanguage.ENGLISH -> name
    }
}

@Keep
@IgnoreExtraProperties
data class AdminLocationDistrict(
    val code: String = "",
    val stateCode: String = "",
    val name: String = "",
    val nameBn: String = "",
    val nameHi: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val samplePinPrefix: String = "",
    val updatedAt: Timestamp? = null
) {
    fun getLocalizedName(language: AppLanguage): String = when (language) {
        AppLanguage.BENGALI -> nameBn.ifBlank { name }
        AppLanguage.HINDI -> nameHi.ifBlank { name }
        AppLanguage.ENGLISH -> name
    }
}

@Keep
@IgnoreExtraProperties
data class AdminLocationBlock(
    val code: String = "",
    val stateCode: String = "",
    val districtCode: String = "",
    val name: String = "",
    val nameBn: String = "",
    val nameHi: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val updatedAt: Timestamp? = null
) {
    fun getLocalizedName(language: AppLanguage): String = when (language) {
        AppLanguage.BENGALI -> nameBn.ifBlank { name }
        AppLanguage.HINDI -> nameHi.ifBlank { name }
        AppLanguage.ENGLISH -> name
    }
}

@Keep
@IgnoreExtraProperties
data class AdminLocationVillage(
    val code: String = "",
    val stateCode: String = "",
    val districtCode: String = "",
    val blockCode: String = "",
    val name: String = "",
    val nameBn: String = "",
    val nameHi: String = "",
    val pinCode: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val updatedAt: Timestamp? = null
) {
    fun getLocalizedName(language: AppLanguage): String = when (language) {
        AppLanguage.BENGALI -> nameBn.ifBlank { name }
        AppLanguage.HINDI -> nameHi.ifBlank { name }
        AppLanguage.ENGLISH -> name
    }
}

@Keep
@IgnoreExtraProperties
data class FavouriteFarm(
    @DocumentId val id: String = "",
    val farmName: String = "",
    val state: String = "",
    val district: String = "",
    val block: String = "",
    val village: String = "",
    val stateCode: String = "",
    val districtCode: String = "",
    val blockCode: String = "",
    val villageCode: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun hierarchySummary(): String {
        return listOf(village, block, district, state)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
    }

    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "farmName" to farmName.trim().take(100),
            "state" to state.trim().take(80).takeIf { it.isNotEmpty() },
            "district" to district.trim().take(80).takeIf { it.isNotEmpty() },
            "block" to block.trim().take(80).takeIf { it.isNotEmpty() },
            "village" to village.trim().take(100).takeIf { it.isNotEmpty() },
            "stateCode" to stateCode.trim().take(40).takeIf { it.isNotEmpty() },
            "districtCode" to districtCode.trim().take(40).takeIf { it.isNotEmpty() },
            "blockCode" to blockCode.trim().take(40).takeIf { it.isNotEmpty() },
            "villageCode" to villageCode.trim().take(40).takeIf { it.isNotEmpty() },
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return raw.filterValues { it != null }.mapValues { it.value!! }
    }

    fun toUpdateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "farmName" to farmName.trim().take(100),
            "state" to state.trim().take(80).takeIf { it.isNotEmpty() },
            "district" to district.trim().take(80).takeIf { it.isNotEmpty() },
            "block" to block.trim().take(80).takeIf { it.isNotEmpty() },
            "village" to village.trim().take(100).takeIf { it.isNotEmpty() },
            "stateCode" to stateCode.trim().take(40).takeIf { it.isNotEmpty() },
            "districtCode" to districtCode.trim().take(40).takeIf { it.isNotEmpty() },
            "blockCode" to blockCode.trim().take(40).takeIf { it.isNotEmpty() },
            "villageCode" to villageCode.trim().take(40).takeIf { it.isNotEmpty() },
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return raw.filterValues { it != null }.mapValues { it.value!! }
    }

    fun toFarmLocation(userId: String): FarmLocation {
        val resolvedId = if (id.isNotBlank()) "fav_${id.take(36)}" else {
            "fav_${stateCode.ifBlank { "loc" }}_${districtCode.ifBlank { "d" }}_${blockCode.ifBlank { "b" }}"
        }
        return FarmLocation(
            id = resolvedId,
            userId = userId,
            label = farmName.ifBlank { village.ifBlank { block.ifBlank { district } } },
            state = state.ifBlank { "India" },
            district = district.ifBlank { block.ifBlank { farmName } },
            locality = village.ifBlank { block.ifBlank { district } },
            pinCode = "",
            latitude = latitude,
            longitude = longitude,
            isDefault = false,
            sourceType = if (villageCode.isNotBlank() || blockCode.isNotBlank() || districtCode.isNotBlank()) {
                LocationSourceType.MANUAL_CATALOG
            } else {
                LocationSourceType.GPS
            }
        )
    }
}
