package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.NurseryCartItem

@Entity(
    tableName = "nursery_cart_items",
    indices = [
        Index(value = ["userId", "nurseryId"])
    ]
)
data class NurseryCartEntity(
    @PrimaryKey val productId: String,
    val userId: String,
    val nurseryId: String,
    val sellerUserId: String,
    val nurseryName: String,
    val productName: String,
    val category: String,
    val imageUrl: String,
    val unitPrice: Double,
    val quantity: Int,
    val deliveryCharge: Double,
    val deliveryAvailable: Boolean,
    val serviceAreasCsv: String,
    val maxAvailableStock: Int,
    val addedAtMillis: Long
) {
    fun toDomain(): NurseryCartItem = NurseryCartItem(
        userId = userId,
        productId = productId,
        nurseryId = nurseryId,
        sellerUserId = sellerUserId,
        nurseryName = nurseryName,
        productName = productName,
        category = category,
        imageUrl = imageUrl,
        unitPrice = unitPrice,
        quantity = quantity,
        deliveryCharge = deliveryCharge,
        deliveryAvailable = deliveryAvailable,
        serviceAreasCsv = serviceAreasCsv,
        maxAvailableStock = maxAvailableStock,
        addedAtMillis = addedAtMillis
    )

    companion object {
        fun fromDomain(item: NurseryCartItem): NurseryCartEntity = NurseryCartEntity(
            productId = item.productId,
            userId = item.userId,
            nurseryId = item.nurseryId,
            sellerUserId = item.sellerUserId,
            nurseryName = item.nurseryName,
            productName = item.productName,
            category = item.category,
            imageUrl = item.imageUrl,
            unitPrice = item.unitPrice,
            quantity = item.quantity,
            deliveryCharge = item.deliveryCharge,
            deliveryAvailable = item.deliveryAvailable,
            serviceAreasCsv = item.serviceAreasCsv,
            maxAvailableStock = item.maxAvailableStock,
            addedAtMillis = item.addedAtMillis
        )
    }
}
