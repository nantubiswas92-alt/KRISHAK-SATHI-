package com.example.ui.nursery

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.SubcomposeAsyncImage
import com.example.data.datasource.PlantKingdomCatalog
import com.example.data.local.session.UserSessionManager
import com.example.data.model.*
import com.example.data.remote.ConnectRepository
import com.example.data.remote.NurseryProductRepository
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalSoftGold
import com.example.util.L10n
import com.example.util.isCompactNarrowScreen
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NurseryLiveProductCard(
    product: NurseryProduct,
    currentLanguage: AppLanguage,
    isVerifiedSeller: Boolean,
    onAddToCart: (Int) -> Unit,
    onViewNurseryProfile: () -> Unit,
    onReport: () -> Unit,
    onClickCard: (() -> Unit)? = null,
    onContactSeller: (() -> Unit)? = null
) {
    val categoryEnum = NurseryProductCategory.fromCode(product.category)
    val inStock = product.isActuallyInStock && product.freeStock > 0
    var selectedQty by remember(product.id, product.freeStock) { mutableIntStateOf(1) }
    val clampedQty = selectedQty.coerceIn(1, product.freeStock.coerceAtLeast(1))
    val primaryImageUrl = product.images.firstOrNull { it.startsWith("https://") || it.startsWith("content://") }
    val linkedPlant = remember(product.linkedPlantId) {
        product.linkedPlantId.takeIf { it.isNotBlank() }?.let { PlantKingdomCatalog.getById(it) }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClickCard != null) Modifier.clickable { onClickCard() } else Modifier)
            .testTag("nursery_product_card_${product.id}"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        !primaryImageUrl.isNullOrBlank() -> {
                            SubcomposeAsyncImage(
                                model = primaryImageUrl,
                                contentDescription = product.getDisplayName(currentLanguage),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                error = { Text(categoryEnum.emoji, fontSize = 36.sp) }
                            )
                        }
                        linkedPlant != null -> {
                            PlantSpeciesArtwork(
                                plant = linkedPlant,
                                lang = currentLanguage,
                                modifier = Modifier.fillMaxSize(),
                                showAccuracyBadge = false
                            )
                        }
                        else -> Text(categoryEnum.emoji, fontSize = 36.sp)
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = product.getDisplayName(currentLanguage),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = if (inStock) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (inStock) "${product.freeStock} left" else L10n.t("status_out_of_stock", currentLanguage),
                                color = if (inStock) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = "${categoryEnum.getDisplayName(currentLanguage)} • ${product.getDisplayType(currentLanguage)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (product.variety.isNotBlank()) {
                            AssistBadge("🌱 ${product.variety}")
                        }
                        if (product.plantAge.isNotBlank()) {
                            AssistBadge("⏳ ${product.plantAge}")
                        }
                        AssistBadge("📏 ${product.getDisplaySize(currentLanguage)}")
                    }
                }
            }

            // Nursery & Delivery Info
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    onClick = onViewNurseryProfile,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    if (isVerifiedSeller) {
                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(15.dp), tint = RoyalGreenEmerald)
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(product.getDisplayNurseryName(currentLanguage), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                val deliveryText = if (product.deliveryAvailable) {
                    val feeTxt = if (product.deliveryCharge > 0.0) "₹${product.deliveryCharge.toInt()}" else "Free"
                    "🚚 $feeTxt (${product.deliveryRadiusKm}km)"
                } else {
                    "🏪 ${L10n.t("nursery_fulfillment_pickup", currentLanguage)}"
                }
                Text(deliveryText, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterVertically))
            }

            if (product.serviceAreasCsv.isNotBlank()) {
                Text(
                    text = "📍 ${product.serviceAreasCsv}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Price, Qty Stepper & Add to Cart CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "₹${product.effectivePrice.toInt()}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (product.discountPrice != null && product.discountPrice < product.regularPrice) {
                            Text(
                                text = "₹${product.regularPrice.toInt()}",
                                style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { if (clampedQty > 1) selectedQty = clampedQty - 1 },
                        enabled = inStock && clampedQty > 1,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Decrease quantity")
                    }
                    Text(
                        text = clampedQty.toString(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    IconButton(
                        onClick = { if (clampedQty < product.freeStock) selectedQty = clampedQty + 1 },
                        enabled = inStock && clampedQty < product.freeStock,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = "Increase quantity")
                    }

                    Button(
                        onClick = { onAddToCart(clampedQty) },
                        enabled = inStock,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("nursery_add_cart_${product.id}")
                    ) {
                        Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L10n.t("nursery_cart_btn", currentLanguage), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (onClickCard != null) {
                        OutlinedButton(
                            onClick = onClickCard,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("nursery_product_details_btn_${product.id}"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "বিস্তারিত"
                                    AppLanguage.HINDI -> "विवरण"
                                    AppLanguage.ENGLISH -> "Details"
                                },
                                fontSize = 11.sp
                            )
                        }
                    }
                    if (onContactSeller != null) {
                        OutlinedButton(
                            onClick = onContactSeller,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("nursery_product_chat_btn_${product.id}"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(15.dp), tint = RoyalGreenEmerald)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "চ্যাট"
                                    AppLanguage.HINDI -> "चैट"
                                    AppLanguage.ENGLISH -> "Contact Seller"
                                },
                                fontSize = 11.sp,
                                color = RoyalGreenEmerald
                            )
                        }
                    }
                }
                TextButton(
                    onClick = onReport,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(L10n.t("plant_action_report", currentLanguage), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun AssistBadge(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(label, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
    }
}

@SuppressLint("MissingPermission")
@Composable
fun NurseryCartAndCheckoutDialog(
    userId: String,
    defaultName: String,
    currentLanguage: AppLanguage,
    productRepo: NurseryProductRepository,
    cartItems: List<NurseryCartItem>,
    onDismiss: () -> Unit,
    onOrderPlacedShowTracking: (NurseryOrder, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isNarrow = isCompactNarrowScreen()
    val session = remember { UserSessionManager.getSession(context) }

    var customerName by remember { mutableStateOf(defaultName.ifBlank { session?.userName.orEmpty() }) }
    var customerPhone by remember { mutableStateOf(session?.phone.orEmpty()) }
    var deliveryAddress by remember { mutableStateOf("") }
    var customerLat by remember { mutableStateOf<Double?>(null) }
    var customerLon by remember { mutableStateOf<Double?>(null) }
    var orderNotes by remember { mutableStateOf("") }
    var isPlacingOrder by remember { mutableStateOf(false) }

    val groupedByNursery = remember(cartItems) { cartItems.groupBy { it.nurseryId } }
    val selectedModePerNursery = remember { mutableStateMapOf<String, FulfillmentMode>() }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            runCatching {
                LocationServices.getFusedLocationProviderClient(context)
                    .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            customerLat = loc.latitude
                            customerLon = loc.longitude
                            Toast.makeText(context, "GPS location captured", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, L10n.t("weather_gps_unavailable_msg", currentLanguage), Toast.LENGTH_SHORT).show()
                        }
                    }
            }
        } else {
            Toast.makeText(context, L10n.t("weather_location_denied_msg", currentLanguage), Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .widthIn(max = 680.dp)
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = RoyalGreenSecondaryBg) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.t("nursery_checkout_title", currentLanguage),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${cartItems.sumOf { it.quantity }} item(s) • ${groupedByNursery.size} nursery",
                                fontSize = 12.sp,
                                color = RoyalSoftGold
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                if (cartItems.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outline)
                            Text(L10n.t("nursery_cart_empty", currentLanguage), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Customer Contact & Address
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(L10n.t("order_buyer_label", currentLanguage), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    if (isNarrow) {
                                        OutlinedTextField(
                                            value = customerName,
                                            onValueChange = { customerName = it },
                                            label = { Text("Full Name") },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true
                                        )
                                        OutlinedTextField(
                                            value = customerPhone,
                                            onValueChange = { customerPhone = it },
                                            label = { Text("Phone Number") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true
                                        )
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = customerName,
                                                onValueChange = { customerName = it },
                                                label = { Text("Full Name") },
                                                modifier = Modifier.weight(1f),
                                                singleLine = true
                                            )
                                            OutlinedTextField(
                                                value = customerPhone,
                                                onValueChange = { customerPhone = it },
                                                label = { Text("Phone Number") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                                modifier = Modifier.weight(1f),
                                                singleLine = true
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = deliveryAddress,
                                        onValueChange = { deliveryAddress = it },
                                        label = { Text(L10n.t("order_address_label", currentLanguage)) },
                                        placeholder = { Text("Village/Street, Landmark, District, PIN") },
                                        modifier = Modifier.fillMaxWidth().testTag("checkout_address_input"),
                                        minLines = 2
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (customerLat != null && customerLon != null) {
                                                "📌 GPS: ${"%.4f".format(customerLat)}, ${"%.4f".format(customerLon)}"
                                            } else "Optional: Drop delivery pin",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                                if (fine) {
                                                    LocationServices.getFusedLocationProviderClient(context)
                                                        .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                                                        .addOnSuccessListener { loc ->
                                                            if (loc != null) {
                                                                customerLat = loc.latitude
                                                                customerLon = loc.longitude
                                                            }
                                                        }
                                                } else {
                                                    locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 44.dp)
                                        ) {
                                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(L10n.t("weather_use_gps_btn", currentLanguage), fontSize = 11.sp)
                                        }
                                    }
                                    OutlinedTextField(
                                        value = orderNotes,
                                        onValueChange = { orderNotes = it },
                                        label = { Text("Delivery Instructions (Optional)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                }
                            }
                        }

                        // Payment Disclosure (Honest COD + Disabled Online)
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("💵 " + L10n.t("nursery_cod_notice", currentLanguage), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    HorizontalDivider()
                                    Text("🔒 " + L10n.t("nursery_online_pay_disabled", currentLanguage), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        // Per-Nursery Checkout Sections
                        items(groupedByNursery.entries.toList(), key = { it.key }) { (nurseryId, groupItems) ->
                            val supportsHome = groupItems.all { it.deliveryAvailable }
                            val mode = selectedModePerNursery[nurseryId]
                                ?: if (supportsHome) FulfillmentMode.HOME_DELIVERY else FulfillmentMode.SELF_PICKUP
                            val fee = if (mode == FulfillmentMode.HOME_DELIVERY) groupItems.maxOfOrNull { it.deliveryCharge } ?: 0.0 else 0.0
                            val subtotal = groupItems.sumOf { it.lineSubtotal }
                            val grandTotal = subtotal + fee

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "🏪 ${groupItems.first().nurseryName}",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    groupItems.forEach { ci ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ci.productName, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                                Text("₹${ci.unitPrice.toInt()} each", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = {
                                                        scope.launch { productRepo.updateCartQuantity(userId, ci.productId, ci.quantity - 1) }
                                                    },
                                                    modifier = Modifier.size(44.dp)
                                                ) { Icon(Icons.Default.Remove, contentDescription = "Remove one", modifier = Modifier.size(16.dp)) }
                                                Text("${ci.quantity}", fontWeight = FontWeight.Bold)
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            val r = productRepo.updateCartQuantity(userId, ci.productId, ci.quantity + 1)
                                                            if (r.isFailure) Toast.makeText(context, r.exceptionOrNull()?.message ?: "Stock limit", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    modifier = Modifier.size(44.dp)
                                                ) { Icon(Icons.Default.Add, contentDescription = "Add one", modifier = Modifier.size(16.dp)) }
                                                IconButton(
                                                    onClick = { scope.launch { productRepo.removeCartItem(userId, ci.productId) } },
                                                    modifier = Modifier.size(44.dp)
                                                ) { Icon(Icons.Default.DeleteOutline, contentDescription = "Remove item", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) }
                                            }
                                        }
                                    }

                                    HorizontalDivider()

                                    // Fulfillment Mode Toggle
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = mode == FulfillmentMode.HOME_DELIVERY,
                                            enabled = supportsHome,
                                            onClick = { selectedModePerNursery[nurseryId] = FulfillmentMode.HOME_DELIVERY },
                                            label = { Text(L10n.t("nursery_fulfillment_home", currentLanguage), fontSize = 11.sp) }
                                        )
                                        FilterChip(
                                            selected = mode == FulfillmentMode.SELF_PICKUP,
                                            onClick = { selectedModePerNursery[nurseryId] = FulfillmentMode.SELF_PICKUP },
                                            label = { Text(L10n.t("nursery_fulfillment_pickup", currentLanguage), fontSize = 11.sp) }
                                        )
                                    }
                                    if (!supportsHome) {
                                        Text(
                                            text = "Self-pickup only for one or more items in this nursery.",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Subtotal: ₹${subtotal.toInt()} • Delivery: ₹${fee.toInt()}", fontSize = 12.sp)
                                        Text("₹${grandTotal.toInt()}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                                    }

                                    Button(
                                        onClick = {
                                            if (isPlacingOrder) return@Button
                                            isPlacingOrder = true
                                            scope.launch {
                                                try {
                                                    val res = productRepo.placeCustomerOrderFromCart(
                                                        customerId = userId,
                                                        customerName = customerName,
                                                        customerPhone = customerPhone,
                                                        deliveryAddress = deliveryAddress,
                                                        fulfillmentMode = mode,
                                                        cartItemsForNursery = groupItems,
                                                        deliveryCharge = fee,
                                                        notes = orderNotes,
                                                        lang = currentLanguage,
                                                        customerLat = customerLat,
                                                        customerLon = customerLon
                                                    )
                                                    if (res.isSuccess) {
                                                        val (placedOrder, otp) = res.getOrThrow()
                                                        onOrderPlacedShowTracking(placedOrder, otp)
                                                    } else {
                                                        Toast.makeText(context, res.exceptionOrNull()?.message ?: "Checkout failed", Toast.LENGTH_LONG).show()
                                                    }
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, e.message ?: "Error", Toast.LENGTH_LONG).show()
                                                } finally {
                                                    isPlacingOrder = false
                                                }
                                            }
                                        },
                                        enabled = !isPlacingOrder,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("checkout_confirm_btn_$nurseryId"),
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("${L10n.t("nursery_place_order_btn", currentLanguage)} • ₹${grandTotal.toInt()}", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderPlacedOtpConfirmationDialog(
    order: NurseryOrder,
    otpCode: String,
    currentLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onOpenTracking: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "✅ ${order.orderNumber}",
                fontWeight = FontWeight.Bold,
                color = RoyalGreenEmerald
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(order.normalizedStatus.getDisplayName(currentLanguage), fontWeight = FontWeight.SemiBold)
                Text(order.normalizedPaymentStatus.getDisplayName(currentLanguage), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, RoyalGold)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(L10n.t("nursery_otp_private_title", currentLanguage), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(otpCode, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(L10n.t("nursery_otp_private_hint", currentLanguage), fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenTracking,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(L10n.t("nursery_tab_orders", currentLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(L10n.t("btn_cancel", currentLanguage))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NurseryProductDetailDialog(
    product: NurseryProduct,
    currentUserId: String,
    currentUserName: String,
    currentLanguage: AppLanguage,
    isVerifiedSeller: Boolean,
    isSellerSuspended: Boolean,
    onDismiss: () -> Unit,
    onAddToCart: (Int) -> Unit,
    onViewNurseryProfile: () -> Unit,
    onContactSeller: () -> Unit,
    onReport: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val connectRepo = remember { ConnectRepository(context) }
    val session = remember { UserSessionManager.getSession(context) }
    val categoryEnum = NurseryProductCategory.fromCode(product.category)
    val inStock = product.isActuallyInStock && product.freeStock > 0
    val validImages = remember(product.images) {
        product.images.filter { it.startsWith("https://") || it.startsWith("content://") }
    }
    val linkedPlant = remember(product.linkedPlantId) {
        product.linkedPlantId.takeIf { it.isNotBlank() }?.let { PlantKingdomCatalog.getById(it) }
    }

    var selectedImgIndex by remember(product.id) { mutableIntStateOf(0) }
    var qty by remember(product.id, product.freeStock) { mutableIntStateOf(1) }
    val clampedQty = qty.coerceIn(1, product.freeStock.coerceAtLeast(1))
    var showQuoteSheet by remember { mutableStateOf(false) }
    var quoteQty by remember { mutableStateOf("50") }
    var quoteTargetPrice by remember { mutableStateOf(product.effectivePrice.toInt().toString()) }
    var quoteLocation by remember { mutableStateOf(product.productLocation) }
    var quoteNotes by remember { mutableStateOf("") }
    var isSendingQuote by remember { mutableStateOf(false) }

    val canContactRealSeller = !isSellerSuspended &&
        product.sellerUserId.isNotBlank() &&
        product.sellerUserId != currentUserId

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .widthIn(max = 680.dp)
                .testTag("nursery_product_detail_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = RoyalGreenSecondaryBg) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.getDisplayName(currentLanguage),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${categoryEnum.emoji} ${categoryEnum.getDisplayName(currentLanguage)} • ${product.getDisplayNurseryName(currentLanguage)}",
                                color = RoyalSoftGold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Product Photo Showcase
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        val activeUrl = validImages.getOrNull(selectedImgIndex)
                        when {
                            !activeUrl.isNullOrBlank() -> {
                                SubcomposeAsyncImage(
                                    model = activeUrl,
                                    contentDescription = product.getDisplayName(currentLanguage),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    error = { Text(categoryEnum.emoji, fontSize = 48.sp) }
                                )
                            }
                            linkedPlant != null -> {
                                PlantSpeciesArtwork(
                                    plant = linkedPlant,
                                    lang = currentLanguage,
                                    modifier = Modifier.fillMaxSize(),
                                    showAccuracyBadge = true
                                )
                            }
                            else -> Text(categoryEnum.emoji, fontSize = 52.sp)
                        }
                    }

                    if (validImages.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(validImages) { idx, imgUrl ->
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = if (idx == selectedImgIndex) 2.dp else 1.dp,
                                        color = if (idx == selectedImgIndex) RoyalGold else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clickable { selectedImgIndex = idx }
                                ) {
                                    SubcomposeAsyncImage(
                                        model = imgUrl,
                                        contentDescription = "Photo ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    // Price + Stock Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "₹${product.effectivePrice.toInt()}",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (product.discountPrice != null && product.discountPrice < product.regularPrice) {
                                Text(
                                    text = "₹${product.regularPrice.toInt()}",
                                    style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        Surface(
                            color = if (inStock) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (inStock) "${product.freeStock} available" else L10n.t("status_out_of_stock", currentLanguage),
                                color = if (inStock) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Nursery Attribution & Verification
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    if (isVerifiedSeller && !isSellerSuspended) {
                                        Icon(Icons.Default.Verified, contentDescription = "Verified Nursery", tint = RoyalGreenEmerald, modifier = Modifier.size(18.dp))
                                    }
                                    Text(product.getDisplayNurseryName(currentLanguage), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                TextButton(onClick = onViewNurseryProfile, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("View Store", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (isSellerSuspended) {
                                Text(
                                    text = "Seller is currently under Trust & Safety suspension.",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (product.serviceAreasCsv.isNotBlank()) {
                                Text("📍 Service Area: ${product.serviceAreasCsv}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            val deliveryInfo = if (product.deliveryAvailable) {
                                val fee = if (product.deliveryCharge > 0.0) "₹${product.deliveryCharge.toInt()}" else "Free"
                                "🚚 Home delivery ($fee within ${product.deliveryRadiusKm} km) & Self-Pickup available"
                            } else {
                                "🏪 ${L10n.t("nursery_fulfillment_pickup", currentLanguage)} only"
                            }
                            Text(deliveryInfo, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (product.variety.isNotBlank()) AssistBadge("🌱 Variety: ${product.variety}")
                        if (product.plantAge.isNotBlank()) AssistBadge("⏳ Age: ${product.plantAge}")
                        AssistBadge("📏 Size: ${product.getDisplaySize(currentLanguage)}")
                        AssistBadge("🏷️ ${product.getDisplayType(currentLanguage)}")
                    }

                    if (product.plantCareInstructions.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("💡 Planting & Care Guide", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(product.getDisplayCare(currentLanguage), fontSize = 12.5.sp, lineHeight = 18.sp)
                            }
                        }
                    }

                    // Contact Seller & Wholesale Quote CTAs
                    if (canContactRealSeller) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onContactSeller()
                                },
                                border = BorderStroke(1.dp, RoyalGreenEmerald),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("nursery_product_detail_chat_btn")
                            ) {
                                Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoyalGreenEmerald)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "বিক্রেতাকে মেসেজ"
                                        AppLanguage.HINDI -> "विक्रेता से चैट"
                                        AppLanguage.ENGLISH -> "Contact Seller"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalGreenEmerald
                                )
                            }
                            OutlinedButton(
                                onClick = { showQuoteSheet = !showQuoteSheet },
                                border = BorderStroke(1.dp, RoyalGold),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("nursery_product_detail_quote_btn")
                            ) {
                                Icon(Icons.Default.RequestQuote, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "বাল্ক কোটেশন"
                                        AppLanguage.HINDI -> "थोक कोटेशन"
                                        AppLanguage.ENGLISH -> "Bulk Quote"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (showQuoteSheet && canContactRealSeller) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Request Bulk / Nursery Quotation", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = quoteQty,
                                        onValueChange = { quoteQty = it },
                                        label = { Text("Quantity") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = quoteTargetPrice,
                                        onValueChange = { quoteTargetPrice = it },
                                        label = { Text("Target ₹/plant") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = quoteLocation,
                                    onValueChange = { quoteLocation = it },
                                    label = { Text("Delivery District / Town") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = quoteNotes,
                                    onValueChange = { quoteNotes = it },
                                    label = { Text("Notes (e.g. sapling height, timing)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (isSendingQuote) return@Button
                                        isSendingQuote = true
                                        scope.launch {
                                            val res = connectRepo.submitQuotationRequest(
                                                partnerId = product.sellerUserId,
                                                partnerName = product.getDisplayNurseryName(currentLanguage),
                                                requesterName = currentUserName.ifBlank { session?.userName.orEmpty() },
                                                requesterPhone = session?.phone.orEmpty(),
                                                contextType = ConnectContextType.NURSERY_PRODUCT,
                                                contextId = product.id,
                                                itemTitle = product.getDisplayName(currentLanguage),
                                                requestedQty = quoteQty.ifBlank { "1" },
                                                unit = "plants",
                                                targetPrice = quoteTargetPrice.toDoubleOrNull() ?: product.effectivePrice,
                                                location = quoteLocation,
                                                notes = quoteNotes
                                            )
                                            isSendingQuote = false
                                            if (res.isSuccess) {
                                                Toast.makeText(context, "Quotation request sent & chat thread opened!", Toast.LENGTH_LONG).show()
                                                showQuoteSheet = false
                                            } else {
                                                Toast.makeText(context, res.exceptionOrNull()?.localizedMessage ?: "Failed", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    enabled = !isSendingQuote,
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Send Quotation Request", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = onReport,
                        modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L10n.t("plant_action_report", currentLanguage), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }

                // Bottom Bar: Quantity + Add to Cart
                Surface(shadowElevation = 6.dp, tonalElevation = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (clampedQty > 1) qty = clampedQty - 1 },
                                enabled = inStock && clampedQty > 1,
                                modifier = Modifier.size(48.dp)
                            ) { Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Decrease quantity") }
                            Text("$clampedQty", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            IconButton(
                                onClick = { if (clampedQty < product.freeStock) qty = clampedQty + 1 },
                                enabled = inStock && clampedQty < product.freeStock,
                                modifier = Modifier.size(48.dp)
                            ) { Icon(Icons.Default.AddCircleOutline, contentDescription = "Increase quantity") }
                        }
                        Button(
                            onClick = {
                                onAddToCart(clampedQty)
                                onDismiss()
                            },
                            enabled = inStock && !isSellerSuspended,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("nursery_product_detail_add_cart_btn")
                        ) {
                            Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${L10n.t("nursery_cart_btn", currentLanguage)} • ₹${(product.effectivePrice * clampedQty).toInt()}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

