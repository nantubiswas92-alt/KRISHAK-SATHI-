package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saved_farm_locations",
    indices = [
        Index(value = ["userId", "isDefault"])
    ]
)
data class SavedFarmLocationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val label: String,
    val state: String,
    val district: String,
    val locality: String,
    val pinCode: String,
    val latitude: Double,
    val longitude: Double,
    val isDefault: Boolean,
    val soilTypeCode: String,
    val irrigationMethodCode: String,
    val alertsOptIn: Boolean,
    val sourceType: String,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "weather_cache",
    indices = [
        Index(value = ["fetchedAtMillis"]),
        Index(value = ["provider", "coordinateKey"])
    ]
)
data class WeatherCacheEntity(
    @PrimaryKey val cacheKey: String,
    val provider: String = "MET_NORWAY",
    val coordinateKey: String = "",
    val latitude: Double,
    val longitude: Double,
    val forecastJson: String,
    val imdAlertsJson: String,
    val imdStatusName: String,
    val imdStatusDetail: String,
    val sourceName: String,
    val providerTimestampIso: String,
    val forecastValidUntilIso: String,
    val fetchedAtMillis: Long,
    val expiresAtMillis: Long = 0L,
    val lastModifiedHeader: String = "",
    val etagHeader: String = "",
    val retryAfterUntilMillis: Long = 0L
)
