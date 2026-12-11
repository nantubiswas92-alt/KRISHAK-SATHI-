package com.example.data.ai

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.MasterCrop
import com.example.data.remote.NurseryProductRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

data class MarketplaceMatchResult(
    val hasMatches: Boolean,
    val promptBlock: String
)

/**
 * Grounds AI answers in genuine in-app nursery marketplace listings, plant catalog,
 * seed listings, and machinery catalog without inventing prices or out-of-stock availability.
 */
class MarketplaceAiSearchHelper(
    private val context: Context,
    private val db: AppDatabase = AppDatabase.getInstance(context.applicationContext)
) {

    fun isMarketplaceIntent(query: String): Boolean {
        val q = query.lowercase()
        val keywords = listOf(
            "buy", "price", "cost", "rate", "order", "cart", "shop", "marketplace",
            "nursery", "sapling", "seed", "seedling", "grafted", "plant", "tool", "tools",
            "fertilizer", "pot", "tractor", "tiller", "rotavator", "pump", "sprayer",
            "harvester", "machinery", "rent", "hire", "dealer",
            "কিনব", "কিনতে", "দাম", "মূল্য", "অর্ডার", "নার্সারি", "চারা", "বীজ", "কলম",
            "সার", "যন্ত্র", "ট্রাক্টর", "পাম্প", "স্প্রে", "ভাড়া",
            "खरीद", "कीमत", "दाम", "भाव", "ऑर्डर", "नर्सरी", "पौधा", "बीज", "कलम",
            "खाद", "उपकरण", "मशीन", "ट्रैक्टर", "पंप", "किराया"
        )
        return keywords.any { q.contains(it) }
    }

    suspend fun searchLiveInventoryForPrompt(
        query: String,
        resolvedCrop: MasterCrop?,
        language: AppLanguage
    ): MarketplaceMatchResult {
        if (!isMarketplaceIntent(query)) {
            return MarketplaceMatchResult(hasMatches = false, promptBlock = "")
        }

        val tokens = buildSet {
            query.lowercase()
                .split(Regex("[\\s,?!.;:()\\-/]+"))
                .map { it.trim() }
                .filter { it.length >= 2 }
                .forEach { add(it) }
            resolvedCrop?.let { c ->
                add(c.cropId.lowercase())
                add(c.nameEn.lowercase())
                add(c.nameBn.substringBefore("(").trim().lowercase())
                add(c.nameHi.substringBefore("(").trim().lowercase())
            }
        }

        val sb = StringBuilder()
        var matchCount = 0

        // 1. Live approved Nursery Marketplace products (if repository accessible)
        val nurseryProducts = withTimeoutOrNull(1_500L) {
            runCatching {
                NurseryProductRepository(context.applicationContext)
                    .observeApprovedMarketplaceProducts()
                    .first()
            }.getOrDefault(emptyList())
        }.orEmpty()

        val matchedProducts = nurseryProducts.filter { p ->
            val blob = "${p.productName} ${p.variety} ${p.category} ${p.description} ${p.nurseryName} ${p.getDisplayName(language)}".lowercase()
            tokens.any { t -> blob.contains(t) }
        }.take(4)

        // 2. Room Plant Catalog
        val catalogPlants = runCatching {
            db.plantCatalogDao().getAllPlants().first()
        }.getOrDefault(emptyList())
        val matchedPlants = catalogPlants.filter { pl ->
            val blob = "${pl.plantNameEn} ${pl.plantNameBn} ${pl.varietyBn} ${pl.category} ${pl.sellerName} ${pl.sellerCity}".lowercase()
            tokens.any { t -> blob.contains(t) }
        }.take(4)

        // 3. Room Seed Listings
        val seeds = runCatching {
            db.seedListingDao().getAllSeeds().first()
        }.getOrDefault(emptyList())
        val matchedSeeds = seeds.filter { s ->
            val blob = "${s.cropNameEn} ${s.cropNameBn} ${s.varietyBn} ${s.seedCategory} ${s.companyOrBrand} ${s.nurseryName}".lowercase()
            tokens.any { t -> blob.contains(t) }
        }.take(4)

        // 4. Room Machinery Products
        val machinery = runCatching {
            db.machineryDao().getAllProductsOnce()
        }.getOrDefault(emptyList())
        val matchedMachinery = machinery.filter { m ->
            val model = m.toModel()
            val blob = "${model.getDisplayName(language)} ${m.nameEn} ${m.nameBn} ${m.nameHi} ${m.brand} ${m.modelNumber} ${m.categoryCode} ${m.suitableCrops}".lowercase()
            tokens.any { t -> blob.contains(t) }
        }.take(4)

        if (matchedProducts.isNotEmpty() || matchedPlants.isNotEmpty() || matchedSeeds.isNotEmpty() || matchedMachinery.isNotEmpty()) {
            sb.append("\n[GENUINE KRISHAK SATHI MARKETPLACE INVENTORY — QUOTE ONLY LISTED PRICES/STOCK]:\n")
            matchedProducts.forEach { p ->
                val effectivePrice = p.discountPrice ?: p.regularPrice
                val stockNote = if (p.isActuallyInStock) "In stock (${p.freeStock} units)" else "Out of stock (${p.status})"
                sb.append("- Nursery Product: ${p.getDisplayName(language)} (${p.variety.ifBlank { p.category }}) | Price: Rs.$effectivePrice | $stockNote | Seller: ${p.getDisplayNurseryName(language)} (${p.productLocation})\n")
                matchCount++
            }
            matchedPlants.forEach { pl ->
                val seller = pl.sellerName.ifBlank { pl.sellerCity }
                sb.append("- Plant Catalog: ${pl.plantNameEn} / ${pl.plantNameBn} (${pl.varietyBn}) | Retail: Rs.${pl.retailPrice}/${pl.unit} | Stock: ${pl.stockStatus} (${pl.availableQuantity}) | Seller: $seller\n")
                matchCount++
            }
            matchedSeeds.forEach { s ->
                sb.append("- Certified Seed: ${s.cropNameEn} / ${s.cropNameBn} (${s.varietyBn}, ${s.companyOrBrand}) | Packet ${s.packetSize}: Rs.${s.retailPrice} | Germ ${s.germinationRatePercent}% | Seller: ${s.nurseryName}\n")
                matchCount++
            }
            matchedMachinery.forEach { m ->
                val dispName = m.toModel().getDisplayName(language)
                val saleStr = m.salePriceInr?.let { "Sale: Rs.$it" } ?: "Sale: Confirm with seller"
                val rentStr = m.rentalRateDailyInr?.let { "Rent/day: Rs.$it" } ?: ""
                sb.append("- Machinery: $dispName (${m.brand} ${m.modelNumber}, ${m.horsepowerOrCapacity}) | $saleStr ${if (rentStr.isNotBlank()) "| $rentStr" else ""} | Seller: ${m.sellerBusinessName} (${m.sellerLocation})\n")
                matchCount++
            }
            sb.append("- STRICT MARKETPLACE RULE: Only state prices, stock, and seller names shown above. Direct the farmer to the Nursery Marketplace or Machinery section to confirm live checkout.\n")
        } else {
            sb.append("\n[MARKETPLACE SEARCH STATUS]: No exact matching in-stock product was found in the local catalog for this query. Tell the farmer honestly to check the live Nursery Marketplace / Machinery section in the app — NEVER invent product prices or seller stock.\n")
        }

        return MarketplaceMatchResult(
            hasMatches = matchCount > 0,
            promptBlock = sb.toString()
        )
    }
}
