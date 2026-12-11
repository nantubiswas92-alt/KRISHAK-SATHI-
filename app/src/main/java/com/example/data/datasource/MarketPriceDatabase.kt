package com.example.data.datasource

import com.example.data.model.MarketPriceItem

/**
 * Deprecated hardcoded sample mandi rows have been removed.
 * Live market rates are sourced strictly from official Agmarknet / Firestore feeds via MandiPriceRepository.
 */
object MarketPriceDatabase {
    val prices: List<MarketPriceItem> = emptyList()
}
