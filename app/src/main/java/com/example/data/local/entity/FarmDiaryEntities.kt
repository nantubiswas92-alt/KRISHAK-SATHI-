package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "farm_plots",
    indices = [
        Index(value = ["userId", "updatedAtMillis"]),
        Index(value = ["district"])
    ]
)
data class FarmPlotEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val state: String = "West Bengal",
    val district: String = "",
    val locality: String = "",
    val areaValue: Double = 1.0,
    val areaUnit: String = "bigha",
    val soilType: String = "LOAM",
    val irrigationType: String = "RAINFED",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val notes: String = "",
    val syncPending: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "farm_activity_logs",
    indices = [
        Index(value = ["userId", "activityDateMillis"]),
        Index(value = ["farmId", "cropId"]),
        Index(value = ["activityType"])
    ]
)
data class FarmActivityLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val farmId: String = "",
    val cropId: String = "",
    val cropName: String = "",
    val activityType: String = "PLANTING", // PLANTING, FERTILIZER, IRRIGATION, PESTICIDE, LABOR, HARVEST, OTHER
    val title: String,
    val notes: String = "",
    val costAmount: Double = 0.0,
    val quantityText: String = "",
    val activityDateMillis: Long = System.currentTimeMillis(),
    val syncPending: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "farm_income_logs",
    indices = [
        Index(value = ["userId", "incomeDateMillis"]),
        Index(value = ["farmId", "cropId"]),
        Index(value = ["relatedOrderId"])
    ]
)
data class FarmIncomeEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val farmId: String = "",
    val cropId: String = "",
    val cropName: String = "",
    val sourceType: String = "HARVEST_SALE", // HARVEST_SALE, PRODUCE_ORDER, OTHER
    val relatedOrderId: String = "",
    val buyerName: String = "",
    val quantityText: String = "",
    val amount: Double = 0.0,
    val incomeDateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val syncPending: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "farming_calendar_tasks",
    indices = [
        Index(value = ["userId", "scheduledDateMillis"]),
        Index(value = ["farmId", "cropId"]),
        Index(value = ["status"])
    ]
)
data class FarmingCalendarTaskEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val farmId: String = "",
    val cropId: String = "",
    val cropName: String = "",
    val title: String,
    val description: String = "",
    val taskCategory: String = "CARE", // LAND_PREP, SOWING, IRRIGATION, NUTRITION, MONITORING, HARVEST, CUSTOM
    val growthStage: String = "",
    val scheduledDateMillis: Long,
    val originalDateMillis: Long,
    val status: String = "PENDING", // PENDING, COMPLETED, POSTPONED, SKIPPED
    val weatherAdjusted: Boolean = false,
    val weatherReason: String = "",
    val isCustom: Boolean = false,
    val linkedActivityLogId: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)
