package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.NurseryCartEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NurseryMarketplaceDao {
    @Query("SELECT * FROM nursery_cart_items WHERE userId = :userId ORDER BY addedAtMillis DESC")
    fun observeCartForUser(userId: String): Flow<List<NurseryCartEntity>>

    @Query("SELECT * FROM nursery_cart_items WHERE userId = :userId")
    suspend fun getCartForUser(userId: String): List<NurseryCartEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItem(item: NurseryCartEntity)

    @Query("DELETE FROM nursery_cart_items WHERE userId = :userId AND productId = :productId")
    suspend fun removeCartItem(userId: String, productId: String)

    @Query("DELETE FROM nursery_cart_items WHERE userId = :userId AND nurseryId = :nurseryId")
    suspend fun clearNurseryFromCart(userId: String, nurseryId: String)

    @Query("DELETE FROM nursery_cart_items WHERE userId = :userId")
    suspend fun clearAllForUser(userId: String)
}
