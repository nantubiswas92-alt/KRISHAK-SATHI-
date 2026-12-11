package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "plant_care_passports",
    indices = [
        Index(value = ["ownerUserId", "updatedAtMillis"]),
        Index(value = ["publicToken"], unique = true),
        Index(value = ["orderId"])
    ]
)
data class PlantCarePassportEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val publicToken: String,
    val plantCatalogId: String = "",
    val speciesName: String,
    val varietyName: String = "",
    val nurseryId: String = "",
    val nurseryName: String = "",
    val orderId: String = "",
    val purchaseDateMillis: Long = System.currentTimeMillis(),
    val sunlightGuide: String = "",
    val wateringIntervalDays: Int = 3,
    val soilMixGuide: String = "",
    val seasonalCareSummary: String = "",
    val lastWateredMillis: Long = 0L,
    val nextCareDueMillis: Long = 0L,
    val verifiedOrigin: Boolean = false,
    val notes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "market_rate_cache",
    indices = [
        Index(value = ["commodity", "district"]),
        Index(value = ["publishedTimestampMillis"])
    ]
)
data class MarketRateCacheEntity(
    @PrimaryKey val id: String,
    val commodity: String,
    val variety: String = "",
    val marketName: String,
    val district: String,
    val state: String = "West Bengal",
    val minPrice: Double,
    val maxPrice: Double,
    val modalPrice: Double,
    val unit: String = "Quintal",
    val publishedDateIso: String,
    val publishedTimestampMillis: Long,
    val sourceName: String,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "price_alert_watches",
    indices = [
        Index(value = ["userId", "isActive"]),
        Index(value = ["commodity"])
    ]
)
data class PriceAlertWatchEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val commodity: String,
    val preferredMarket: String = "",
    val district: String = "",
    val targetModalPrice: Double,
    val unit: String = "Quintal",
    val isActive: Boolean = true,
    val lastTriggeredRateId: String = "",
    val lastTriggeredAtMillis: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "farming_alerts_inbox",
    indices = [
        Index(value = ["userId", "createdAtMillis"]),
        Index(value = ["userId", "isRead"]),
        Index(value = ["userId", "sourceEventId"], unique = true)
    ]
)
data class FarmingAlertInboxEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val category: String, // WEATHER_WARNING, FARM_CALENDAR, MARKET_PRICE, ORDER_DELIVERY, COMMUNITY_EXPERT, PARTNER_CONNECT
    val sourceEventId: String,
    val title: String,
    val body: String,
    val deepLinkRoute: String = "#home",
    val isRead: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
