package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.FarmingAlertInboxEntity
import com.example.data.local.entity.MarketRateCacheEntity
import com.example.data.local.entity.PlantCarePassportEntity
import com.example.data.local.entity.PriceAlertWatchEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase3FeatureDao {
    // Plant Care Passports
    @Query("SELECT * FROM plant_care_passports WHERE ownerUserId = :userId ORDER BY purchaseDateMillis DESC")
    fun observePassports(userId: String): Flow<List<PlantCarePassportEntity>>

    @Query("SELECT * FROM plant_care_passports WHERE ownerUserId = :userId ORDER BY purchaseDateMillis DESC")
    suspend fun getPassportsOnce(userId: String): List<PlantCarePassportEntity>

    @Query("SELECT * FROM plant_care_passports WHERE publicToken = :token LIMIT 1")
    suspend fun getPassportByToken(token: String): PlantCarePassportEntity?

    @Query("SELECT * FROM plant_care_passports WHERE orderId = :orderId AND ownerUserId = :userId")
    suspend fun getPassportsForOrder(orderId: String, userId: String): List<PlantCarePassportEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPassport(passport: PlantCarePassportEntity)

    @Query("DELETE FROM plant_care_passports WHERE id = :id AND ownerUserId = :userId")
    suspend fun deletePassport(id: String, userId: String)

    // Market Rate Cache
    @Query("SELECT * FROM market_rate_cache ORDER BY publishedTimestampMillis DESC, fetchedAtMillis DESC")
    fun observeMarketRates(): Flow<List<MarketRateCacheEntity>>

    @Query("SELECT * FROM market_rate_cache ORDER BY publishedTimestampMillis DESC")
    suspend fun getMarketRatesOnce(): List<MarketRateCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMarketRates(rates: List<MarketRateCacheEntity>)

    @Query("DELETE FROM market_rate_cache")
    suspend fun clearMarketRates()

    // Price Alert Watchlist
    @Query("SELECT * FROM price_alert_watches WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    fun observePriceWatches(userId: String): Flow<List<PriceAlertWatchEntity>>

    @Query("SELECT * FROM price_alert_watches WHERE userId = :userId AND isActive = 1")
    suspend fun getActivePriceWatchesOnce(userId: String): List<PriceAlertWatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPriceWatch(watch: PriceAlertWatchEntity)

    @Query("DELETE FROM price_alert_watches WHERE id = :id AND userId = :userId")
    suspend fun deletePriceWatch(id: String, userId: String)

    // Unified Farming Alert Inbox
    @Query("SELECT * FROM farming_alerts_inbox WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeInboxAlerts(userId: String): Flow<List<FarmingAlertInboxEntity>>

    @Query("SELECT COUNT(*) FROM farming_alerts_inbox WHERE userId = :userId AND isRead = 0")
    fun observeUnreadAlertCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlertIgnoreDuplicate(alert: FarmingAlertInboxEntity): Long

    @Query("UPDATE farming_alerts_inbox SET isRead = 1 WHERE id = :id AND userId = :userId")
    suspend fun markAlertRead(id: String, userId: String)

    @Query("UPDATE farming_alerts_inbox SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllAlertsRead(userId: String)

    @Query("DELETE FROM farming_alerts_inbox WHERE id = :id AND userId = :userId")
    suspend fun deleteAlert(id: String, userId: String)
}
