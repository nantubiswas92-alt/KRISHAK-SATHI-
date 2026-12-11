package com.example.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.GovernmentSchemesRepository
import com.example.data.remote.NurseryProductRepository
import com.example.data.remote.VideoLearningRepository
import com.example.data.repository.MachineryRepository
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalChampagneGold
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalProfileBg
import com.example.ui.theme.RoyalProfileSurface
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.RoyalWarmWhite
import com.example.util.L10n
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MyOrdersSubScreen(
    currentLanguage: AppLanguage,
    userId: String,
    onOpenMarketplace: () -> Unit,
    onOpenNurseryMarket: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val firestoreRepo = remember { FirestoreRepository(context) }
    val nurseryRepo = remember { NurseryProductRepository(context) }
    val cropOrders by remember(firestoreRepo, userId) { firestoreRepo.observeOrders(userId) }.collectAsState(initial = emptyList())
    val allNurseryOrders by nurseryRepo.allOrdersFlow.collectAsState(initial = emptyList())
    val myNurseryOrders = remember(allNurseryOrders, userId) {
        allNurseryOrders.filter { it.customerId == userId }
    }

    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_my_orders", currentLanguage),
        subtitle = L10n.t("prof_menu_my_orders_sub", currentLanguage),
        onBack = onBack
    ) {
        if (cropOrders.isEmpty() && myNurseryOrders.isEmpty()) {
            ActivityEmptyCard(
                icon = Icons.Default.ShoppingBag,
                title = when (currentLanguage) {
                    AppLanguage.BENGALI -> "কোনো অর্ডার পাওয়া যায়নি"
                    AppLanguage.HINDI -> "अभी तक कोई ऑर्डर नहीं मिला"
                    AppLanguage.ENGLISH -> "No orders placed yet"
                },
                description = when (currentLanguage) {
                    AppLanguage.BENGALI -> "কৃষি বাজার বা নার্সারি মার্কেটে অর্ডার করলে এখানে ট্র্যাক করতে পারবেন।"
                    AppLanguage.HINDI -> "बाज़ार या नर्सरी से ऑर्डर करने के बाद यहाँ स्थिति देख सकेंगे।"
                    AppLanguage.ENGLISH -> "Your confirmed produce and nursery orders will appear here."
                },
                ctaLabel = when (currentLanguage) {
                    AppLanguage.BENGALI -> "কৃষি বাজার দেখুন"
                    AppLanguage.HINDI -> "कृषि बाज़ार देखें"
                    AppLanguage.ENGLISH -> "Browse Marketplace"
                },
                onCtaClick = onOpenMarketplace,
                tag = "my_orders_empty_cta"
            )
        } else {
            myNurseryOrders.forEach { order ->
                ActivityRecordCard(
                    title = "${order.nurseryName.ifBlank { "Nursery Order" }} • ${order.orderNumber}",
                    subtitle = "${order.items.sumOf { it.quantity }} items • ₹${order.totalAmount.toInt()}",
                    statusBadge = order.status,
                    dateLabel = formatDate(order.orderDateMillis)
                )
            }
            cropOrders.forEach { order ->
                ActivityRecordCard(
                    title = order.product.ifBlank { "Crop Order" },
                    subtitle = "${order.quantity} ${order.unit} • ₹${order.totalAmount.toInt()}",
                    statusBadge = order.status,
                    dateLabel = formatDate(order.createdAt?.toDate()?.time ?: 0L)
                )
            }
            Button(
                onClick = onOpenNurseryMarket,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                border = BorderStroke(1.dp, RoyalChampagneGold),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(L10n.t("nav_market", currentLanguage), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun MyCropListingsSubScreen(
    currentLanguage: AppLanguage,
    userId: String,
    onSellCrop: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val firestoreRepo = remember { FirestoreRepository(context) }
    val allListings by remember(firestoreRepo) { firestoreRepo.observeProduceListings() }.collectAsState(initial = emptyList())
    val offers by remember(firestoreRepo, userId) { firestoreRepo.observeBuyerOffers(userId) }.collectAsState(initial = emptyList())
    val myListings = remember(allListings, userId) {
        allListings.filter { it.farmerId == userId }
    }

    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_crop_listings", currentLanguage),
        subtitle = L10n.t("prof_menu_crop_listings_sub", currentLanguage),
        onBack = onBack
    ) {
        Button(
            onClick = onSellCrop,
            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
            border = BorderStroke(1.dp, RoyalChampagneGold),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("my_crops_add_listing_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = RoyalChampagneGold)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                when (currentLanguage) {
                    AppLanguage.BENGALI -> "বিক্রির জন্য নতুন ফসল যোগ করুন"
                    AppLanguage.HINDI -> "बिक्री के लिए नई फसल जोड़ें"
                    AppLanguage.ENGLISH -> "List New Crop for Sale"
                },
                fontWeight = FontWeight.Bold
            )
        }

        if (myListings.isEmpty()) {
            ActivityEmptyCard(
                icon = Icons.Default.Agriculture,
                title = when (currentLanguage) {
                    AppLanguage.BENGALI -> "কোনো সক্রিয় ফসল তালিকা নেই"
                    AppLanguage.HINDI -> "कोई सक्रिय फसल सूची नहीं है"
                    AppLanguage.ENGLISH -> "No crop listings yet"
                },
                description = when (currentLanguage) {
                    AppLanguage.BENGALI -> "সরাসরি ক্রেতাদের কাছ থেকে মূল্য প্রস্তাব পেতে আপনার ফসল তালিকাভুক্ত করুন।"
                    AppLanguage.HINDI -> "सीधे खरीदारों से प्रस्ताव प्राप्त करने के लिए अपनी फसल सूचीबद्ध करें।"
                    AppLanguage.ENGLISH -> "List your harvest above to receive direct offers from registered crop buyers."
                },
                ctaLabel = when (currentLanguage) {
                    AppLanguage.BENGALI -> "বাজার দেখুন"
                    AppLanguage.HINDI -> "बाज़ार देखें"
                    AppLanguage.ENGLISH -> "Open Marketplace"
                },
                onCtaClick = onOpenMarketplace,
                tag = "my_crop_listings_empty_cta"
            )
        } else {
            myListings.forEach { listing ->
                val listingOffers = offers.count { it.listingId == listing.id }
                ActivityRecordCard(
                    title = "${listing.product} (${listing.quantity} ${listing.unit})",
                    subtitle = "₹${listing.expectedPricePerUnit.toInt()}/${listing.unit} • ${listing.location} • $listingOffers offers",
                    statusBadge = listing.status,
                    dateLabel = listing.harvestDate
                )
            }
        }
    }
}

@Composable
fun MachineryBookingsSubScreen(
    currentLanguage: AppLanguage,
    userId: String,
    onOpenMachineryHub: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { MachineryRepository(context) }
    val rentals by remember(repo, userId) { repo.observeRentalsForUser(userId) }.collectAsState(initial = emptyList())

    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_machinery_bookings", currentLanguage),
        subtitle = L10n.t("prof_menu_machinery_bookings_sub", currentLanguage),
        onBack = onBack
    ) {
        if (rentals.isEmpty()) {
            ActivityEmptyCard(
                icon = Icons.Default.Build,
                title = when (currentLanguage) {
                    AppLanguage.BENGALI -> "কোনো যন্ত্রপাতি ভাড়ার বুকিং নেই"
                    AppLanguage.HINDI -> "कोई मशीनरी किराया बुकिंग नहीं"
                    AppLanguage.ENGLISH -> "No machinery rental bookings yet"
                },
                description = when (currentLanguage) {
                    AppLanguage.BENGALI -> "ট্রাক্টর, রোটাভেটর বা স্প্রেয়ার ভাড়া নিতে যন্ত্রপাতি হাবে যান।"
                    AppLanguage.HINDI -> "ट्रैक्टर, रोटावेटर या स्प्रेयर किराए पर लेने के लिए मशीनरी हब पर जाएँ।"
                    AppLanguage.ENGLISH -> "Browse verified rental owners to request tractors, rotavators, or sprayers."
                },
                ctaLabel = when (currentLanguage) {
                    AppLanguage.BENGALI -> "যন্ত্রপাতি হাব খুলুন"
                    AppLanguage.HINDI -> "मशीनरी हब खोलें"
                    AppLanguage.ENGLISH -> "Open Machinery Hub"
                },
                onCtaClick = onOpenMachineryHub,
                tag = "machinery_bookings_empty_cta"
            )
        } else {
            rentals.forEach { r ->
                ActivityRecordCard(
                    title = r.machineName.ifBlank { "Machinery Rental" },
                    subtitle = "${r.durationUnits} ${r.rentalUnit} • ${r.locality}",
                    statusBadge = r.status,
                    dateLabel = formatDate(r.createdAtMillis)
                )
            }
        }
    }
}

@Composable
fun NurseryPurchasesSubScreen(
    currentLanguage: AppLanguage,
    userId: String,
    onOpenNurseryMarket: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val nurseryRepo = remember { NurseryProductRepository(context) }
    val allOrders by nurseryRepo.allOrdersFlow.collectAsState(initial = emptyList())
    val myOrders = remember(allOrders, userId) { allOrders.filter { it.customerId == userId } }

    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_nursery_purchases", currentLanguage),
        subtitle = L10n.t("prof_menu_nursery_purchases_sub", currentLanguage),
        onBack = onBack
    ) {
        if (myOrders.isEmpty()) {
            ActivityEmptyCard(
                icon = Icons.Default.LocalFlorist,
                title = when (currentLanguage) {
                    AppLanguage.BENGALI -> "কোনো নার্সারি কেনাকাটা নেই"
                    AppLanguage.HINDI -> "कोई नर्सरी खरीदारी नहीं"
                    AppLanguage.ENGLISH -> "No nursery purchases yet"
                },
                description = when (currentLanguage) {
                    AppLanguage.BENGALI -> "যাচাইকৃত নার্সারি থেকে চারা ও বীজ অর্ডার করলে এখানে দেখতে পাবেন।"
                    AppLanguage.HINDI -> "सत्यापित नर्सरी से पौधे व बीज ऑर्डर करने के बाद यहाँ दिखाई देंगे।"
                    AppLanguage.ENGLISH -> "Browse verified nurseries for fruit saplings and certified seeds."
                },
                ctaLabel = when (currentLanguage) {
                    AppLanguage.BENGALI -> "নার্সারি বাজার খুলুন"
                    AppLanguage.HINDI -> "नर्सरी बाज़ार खोलें"
                    AppLanguage.ENGLISH -> "Explore Nursery Market"
                },
                onCtaClick = onOpenNurseryMarket,
                tag = "nursery_purchases_empty_cta"
            )
        } else {
            myOrders.forEach { order ->
                ActivityRecordCard(
                    title = "${order.nurseryName} (${order.orderNumber})",
                    subtitle = "${order.items.joinToString { "${it.productName} x${it.quantity}" }} • ₹${order.totalAmount.toInt()}",
                    statusBadge = order.normalizedStatus.getDisplayName(currentLanguage),
                    dateLabel = formatDate(order.orderDateMillis)
                )
            }
            Button(
                onClick = onOpenNurseryMarket,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                border = BorderStroke(1.dp, RoyalChampagneGold),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("nursery_purchases_open_hub_btn")
            ) {
                Icon(Icons.Default.LocalFlorist, contentDescription = null, tint = RoyalChampagneGold)
                Spacer(modifier = Modifier.width(6.dp))
                Text(L10n.t("nursery_tab_my_orders", currentLanguage), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FarmServiceBookingsSubScreen(
    currentLanguage: AppLanguage,
    userId: String,
    onOpenMachineryHub: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { MachineryRepository(context) }
    val services by remember(repo, userId) { repo.observeServicesForUser(userId) }.collectAsState(initial = emptyList())

    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_farm_services", currentLanguage),
        subtitle = L10n.t("prof_menu_farm_services_sub", currentLanguage),
        onBack = onBack
    ) {
        if (services.isEmpty()) {
            ActivityEmptyCard(
                icon = Icons.Default.Build,
                title = when (currentLanguage) {
                    AppLanguage.BENGALI -> "কোনো খামার পরিষেবা বুকিং নেই"
                    AppLanguage.HINDI -> "कोई कृषि सेवा बुकिंग नहीं"
                    AppLanguage.ENGLISH -> "No farm service bookings yet"
                },
                description = when (currentLanguage) {
                    AppLanguage.BENGALI -> "চাষ, স্প্রে বা ফসল কাটার পরিষেবা বুক করতে যন্ত্রপাতি হাবে যান।"
                    AppLanguage.HINDI -> "जुताई, छिड़काव या कटाई सेवा बुक करने के लिए मशीनरी हब पर जाएँ।"
                    AppLanguage.ENGLISH -> "Request ploughing, spraying, irrigation, or harvesting services directly."
                },
                ctaLabel = when (currentLanguage) {
                    AppLanguage.BENGALI -> "পরিষেবা বুক করুন"
                    AppLanguage.HINDI -> "सेवा बुक करें"
                    AppLanguage.ENGLISH -> "Book Farm Services"
                },
                onCtaClick = onOpenMachineryHub,
                tag = "farm_services_empty_cta"
            )
        } else {
            services.forEach { srv ->
                ActivityRecordCard(
                    title = srv.serviceTypeCode.replace("_", " "),
                    subtitle = "${srv.cropName} • ${srv.landSizeText} • ${srv.locality}",
                    statusBadge = srv.status,
                    dateLabel = srv.preferredDate.ifBlank { formatDate(srv.createdAtMillis) }
                )
            }
        }
    }
}

@Composable
fun SavedItemsSubScreen(
    currentLanguage: AppLanguage,
    userId: String,
    onOpenGovernmentServices: () -> Unit,
    onOpenMachineryHub: () -> Unit,
    onOpenVideoLearning: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val schemeRepo = remember { GovernmentSchemesRepository(context) }
    val machineryRepo = remember { MachineryRepository(context) }
    val videoRepo = remember { VideoLearningRepository(context) }

    val savedSchemes by remember(schemeRepo, userId) { schemeRepo.observeBookmarkedSchemes(userId) }.collectAsState(initial = emptyList())
    val favMachineIds by remember(machineryRepo, userId) { machineryRepo.observeFavouriteIds(userId) }.collectAsState(initial = emptySet())
    val allMachines by remember(machineryRepo) { machineryRepo.observePublicProducts() }.collectAsState(initial = emptyList())
    val videoProgress by remember(videoRepo, userId) { videoRepo.observeUserProgress(userId) }.collectAsState(initial = emptyMap())

    val savedMachines = remember(allMachines, favMachineIds) {
        allMachines.filter { it.id in favMachineIds }
    }
    val favoriteVideoIds = remember(videoProgress) {
        videoProgress.values.filter { it.isFavorite }.map { it.lessonId }
    }

    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_saved_items", currentLanguage),
        subtitle = L10n.t("prof_menu_saved_items_sub", currentLanguage),
        onBack = onBack
    ) {
        if (savedSchemes.isEmpty() && savedMachines.isEmpty() && favoriteVideoIds.isEmpty()) {
            ActivityEmptyCard(
                icon = Icons.Default.Bookmark,
                title = when (currentLanguage) {
                    AppLanguage.BENGALI -> "এখনো কোনো আইটেম সংরক্ষিত নেই"
                    AppLanguage.HINDI -> "अभी तक कोई आइटम सहेजा नहीं गया"
                    AppLanguage.ENGLISH -> "No saved items yet"
                },
                description = when (currentLanguage) {
                    AppLanguage.BENGALI -> "সরকারি প্রকল্প, যন্ত্রপাতি বা কৃষি শিক্ষা ভিডিও বুকমার্ক করলে এখানে দেখা যাবে।"
                    AppLanguage.HINDI -> "सरकारी योजनाएँ, मशीनरी या कृषि शिक्षा वीडियो बुकमार्क करने पर यहाँ दिखेंगे।"
                    AppLanguage.ENGLISH -> "Bookmark government schemes, machinery, or Krishi Shiksha lessons to access them here."
                },
                ctaLabel = L10n.t("govt_hub_title", currentLanguage),
                onCtaClick = onOpenGovernmentServices,
                tag = "saved_items_empty_cta"
            )
        } else {
            if (savedSchemes.isNotEmpty()) {
                Text(
                    text = L10n.t("govt_hub_title", currentLanguage),
                    color = RoyalChampagneGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                savedSchemes.forEach { scheme ->
                    ActivityRecordCard(
                        title = scheme.getName(currentLanguage),
                        subtitle = scheme.getDepartment(currentLanguage),
                        statusBadge = "SAVED",
                        dateLabel = scheme.lastVerifiedDate
                    )
                }
                Button(
                    onClick = onOpenGovernmentServices,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(L10n.t("govt_hub_title", currentLanguage), fontWeight = FontWeight.Bold)
                }
            }
            if (savedMachines.isNotEmpty()) {
                Text(
                    text = L10n.t("prof_menu_machinery_bookings", currentLanguage),
                    color = RoyalChampagneGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                savedMachines.forEach { m ->
                    val localizedTitle = when (currentLanguage) {
                        AppLanguage.BENGALI -> m.nameBn.ifBlank { m.nameEn }
                        AppLanguage.HINDI -> m.nameHi.ifBlank { m.nameEn }
                        AppLanguage.ENGLISH -> m.nameEn
                    }
                    ActivityRecordCard(
                        title = localizedTitle,
                        subtitle = m.brand,
                        statusBadge = "FAVOURITE",
                        dateLabel = ""
                    )
                }
                Button(
                    onClick = onOpenMachineryHub,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(L10n.t("prof_menu_machinery_bookings", currentLanguage), fontWeight = FontWeight.Bold)
                }
            }
            if (favoriteVideoIds.isNotEmpty()) {
                ActivityRecordCard(
                    title = "${favoriteVideoIds.size} ${L10n.t("card_video_learning_title", currentLanguage)}",
                    subtitle = favoriteVideoIds.joinToString(),
                    statusBadge = "VIDEO",
                    dateLabel = ""
                )
                Button(
                    onClick = onOpenVideoLearning,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = RoyalChampagneGold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(L10n.t("card_video_learning_title", currentLanguage), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ActivityRecordCard(
    title: String,
    subtitle: String,
    statusBadge: String,
    dateLabel: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = RoyalProfileSurface,
        border = BorderStroke(1.dp, RoyalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = RoyalWarmWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Surface(
                    color = RoyalProfileBg,
                    border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = statusBadge,
                        color = RoyalSoftGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = RoyalTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            if (dateLabel.isNotBlank()) {
                Text(
                    text = dateLabel,
                    color = RoyalChampagneGold.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun ActivityEmptyCard(
    icon: ImageVector,
    title: String,
    description: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = RoyalProfileSurface,
        border = BorderStroke(1.dp, RoyalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(56.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = RoyalChampagneGold,
                    modifier = Modifier.size(36.dp)
                )
            }
            Text(text = title, color = RoyalWarmWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(text = description, color = RoyalTextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = onCtaClick,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                border = BorderStroke(1.dp, RoyalChampagneGold),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag)
            ) {
                Text(ctaLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatDate(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
}
