package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.SavedFarmLocationEntity
import com.example.data.local.entity.WeatherCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {

    @Query("SELECT * FROM saved_farm_locations WHERE userId = :userId ORDER BY isDefault DESC, updatedAtMillis DESC")
    fun observeLocationsForUser(userId: String): Flow<List<SavedFarmLocationEntity>>

    @Query("SELECT * FROM saved_farm_locations WHERE userId = :userId ORDER BY isDefault DESC, updatedAtMillis DESC")
    suspend fun getLocationsForUserSync(userId: String): List<SavedFarmLocationEntity>

    @Query("SELECT * FROM saved_farm_locations WHERE userId = :userId AND isDefault = 1 LIMIT 1")
    suspend fun getDefaultLocationSync(userId: String): SavedFarmLocationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocation(location: SavedFarmLocationEntity)

    @Query("UPDATE saved_farm_locations SET isDefault = 0 WHERE userId = :userId")
    suspend fun clearDefaultFlagForUser(userId: String)

    @Query("UPDATE saved_farm_locations SET isDefault = 1 WHERE userId = :userId AND id = :locationId")
    suspend fun setDefaultLocationById(userId: String, locationId: String)

    @Query("DELETE FROM saved_farm_locations WHERE userId = :userId AND id = :locationId")
    suspend fun deleteLocation(userId: String, locationId: String)

    @Query("SELECT * FROM weather_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getCachedWeather(cacheKey: String): WeatherCacheEntity?

    @Query("SELECT * FROM weather_cache WHERE provider = :provider AND coordinateKey = :coordinateKey ORDER BY fetchedAtMillis DESC LIMIT 1")
    suspend fun getCachedWeatherByProviderCoord(provider: String, coordinateKey: String): WeatherCacheEntity?

    @Query("SELECT * FROM weather_cache ORDER BY fetchedAtMillis DESC LIMIT 1")
    suspend fun getMostRecentCachedWeather(): WeatherCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedWeather(entry: WeatherCacheEntity)

    @Query(
        "UPDATE weather_cache SET fetchedAtMillis = :fetchedAtMillis, expiresAtMillis = :expiresAtMillis, " +
            "lastModifiedHeader = :lastModifiedHeader, etagHeader = :etagHeader, retryAfterUntilMillis = :retryAfterUntilMillis " +
            "WHERE cacheKey = :cacheKey"
    )
    suspend fun updateCacheMetadataOn304(
        cacheKey: String,
        fetchedAtMillis: Long,
        expiresAtMillis: Long,
        lastModifiedHeader: String,
        etagHeader: String,
        retryAfterUntilMillis: Long
    )

    @Query("UPDATE weather_cache SET retryAfterUntilMillis = :retryAfterUntilMillis WHERE cacheKey = :cacheKey")
    suspend fun updateRetryAfter(cacheKey: String, retryAfterUntilMillis: Long)

    @Query("DELETE FROM weather_cache WHERE fetchedAtMillis < :cutoffMillis")
    suspend fun pruneExpiredCache(cutoffMillis: Long)
}
