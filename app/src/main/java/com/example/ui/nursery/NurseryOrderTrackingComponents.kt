package com.example.ui.nursery

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.*
import com.example.data.remote.NurseryDeliveryRepository
import com.example.data.remote.NurseryProductRepository
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalSoftGold
import com.example.util.L10n
import com.example.util.safeStartActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NurseryMyOrdersTab(
    userId: String,
    currentLanguage: AppLanguage,
    productRepo: NurseryProductRepository,
    deliveryRepo: NurseryDeliveryRepository,
    initialSelectedOrderId: String? = null,
    onChatWithUser: (otherUserId: String, otherName: String, roleLabel: String, contextType: String, contextId: String, contextTitle: String) -> Unit = { _, _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val orders by productRepo.observeOrdersForCustomer(userId).collectAsState(initial = emptyList())
    var filterGroup by remember { mutableStateOf("ALL") }
    var activeOrderDetail by remember(initialSelectedOrderId, orders) {
        mutableStateOf(
            initialSelectedOrderId?.let { id -> orders.firstOrNull { it.id == id } }
        )
    }
    var cancelTarget by remember { mutableStateOf<NurseryOrder?>(null) }
    var disputeTarget by remember { mutableStateOf<NurseryOrder?>(null) }
    var reasonInput by remember { mutableStateOf("") }

    val filtered = remember(orders, filterGroup) {
        when (filterGroup) {
            "ACTIVE" -> orders.filter {
                it.normalizedStatus in setOf(
                    NurseryOrderStatus.ORDER_PLACED,
                    NurseryOrderStatus.SELLER_ACCEPTED,
                    NurseryOrderStatus.PACKING,
                    NurseryOrderStatus.READY_FOR_DISPATCH
                )
            }
            "TRANSIT" -> orders.filter { it.normalizedStatus.allowsLiveGpsTracking }
            "DELIVERED" -> orders.filter { it.normalizedStatus == NurseryOrderStatus.DELIVERED }
            "ISSUES" -> orders.filter {
                it.normalizedStatus in setOf(
                    NurseryOrderStatus.REJECTED_BY_SELLER,
                    NurseryOrderStatus.CANCELLED_BY_CUSTOMER,
                    NurseryOrderStatus.FAILED_DELIVERY,
                    NurseryOrderStatus.DISPUTED
                )
            }
            else -> orders
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val chips = listOf(
                    "ALL" to "All (${orders.size})",
                    "ACTIVE" to "Placed / Packing",
                    "TRANSIT" to "Out for Delivery",
                    "DELIVERED" to "Delivered",
                    "ISSUES" to "Cancelled / Issues"
                )
                items(chips) { (code, label) ->
                    FilterChip(
                        selected = filterGroup == code,
                        onClick = { filterGroup = code },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(40.dp))
                        Text(L10n.t("empty_no_orders", currentLanguage), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                CustomerOrderTrackingCard(
                    order = order,
                    currentLanguage = currentLanguage,
                    onTrackDetails = { activeOrderDetail = order },
                    onCancelClick = {
                        reasonInput = ""
                        cancelTarget = order
                    },
                    onDisputeClick = {
                        reasonInput = ""
                        disputeTarget = order
                    }
                )
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    activeOrderDetail?.let { ord ->
        val freshOrder = orders.firstOrNull { it.id == ord.id } ?: ord
        NurseryOrderDetailTrackingDialog(
            order = freshOrder,
            customerId = userId,
            currentLanguage = currentLanguage,
            productRepo = productRepo,
            deliveryRepo = deliveryRepo,
            onChatDeliveryPartner = if (freshOrder.deliveryPartnerId.isNotBlank() && freshOrder.deliveryPartnerId != userId) {
                {
                    onChatWithUser(
                        freshOrder.deliveryPartnerId,
                        freshOrder.deliveryPartnerName.ifBlank { "Delivery Partner" },
                        AppUserRole.DELIVERY_PARTNER.enLabel,
                        ConnectContextType.NURSERY_ORDER,
                        freshOrder.id,
                        "Order #${freshOrder.orderNumber}"
                    )
                }
            } else null,
            onChatSeller = if (freshOrder.sellerUserId.isNotBlank() && freshOrder.sellerUserId != userId) {
                {
                    onChatWithUser(
                        freshOrder.sellerUserId,
                        freshOrder.nurseryName,
                        AppUserRole.NURSERY_SELLER.enLabel,
                        ConnectContextType.NURSERY_ORDER,
                        freshOrder.id,
                        "Order #${freshOrder.orderNumber}"
                    )
                }
            } else null,
            onDismiss = { activeOrderDetail = null }
        )
    }

    cancelTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text(L10n.t("nursery_cancel_order_btn", currentLanguage)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Order ${target.orderNumber} will be cancelled and stock restored atomically.", fontSize = 12.sp)
                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it },
                        label = { Text("Cancellation reason (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                val res = productRepo.cancelOrderAndRestoreStock(
                                    orderId = target.id,
                                    reason = reasonInput.ifBlank { "Cancelled by customer" },
                                    lang = currentLanguage,
                                    actorUserId = userId
                                )
                                Toast.makeText(
                                    context,
                                    if (res.isSuccess) "Order cancelled & stock restored" else (res.exceptionOrNull()?.message ?: "Cancel failed"),
                                    Toast.LENGTH_LONG
                                ).show()
                                cancelTarget = null
                            } catch (e: CancellationException) {
                                throw e
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(L10n.t("nursery_cancel_order_btn", currentLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(L10n.t("btn_cancel", currentLanguage))
                }
            }
        )
    }

    disputeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { disputeTarget = null },
            title = { Text(L10n.t("nursery_dispute_order_btn", currentLanguage)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Describe damaged saplings, wrong count, or delivery issue for ${target.orderNumber}:", fontSize = 12.sp)
                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it },
                        label = { Text("Issue details (required)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val res = productRepo.fileOrderDispute(
                                orderId = target.id,
                                customerId = userId,
                                reason = reasonInput,
                                lang = currentLanguage
                            )
                            Toast.makeText(
                                context,
                                if (res.isSuccess) "Dispute submitted for Admin & Seller review" else (res.exceptionOrNull()?.message ?: "Unable to file dispute"),
                                Toast.LENGTH_LONG
                            ).show()
                            if (res.isSuccess) disputeTarget = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Submit Dispute")
                }
            },
            dismissButton = {
                TextButton(onClick = { disputeTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(L10n.t("btn_cancel", currentLanguage))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerOrderTrackingCard(
    order: NurseryOrder,
    currentLanguage: AppLanguage,
    onTrackDetails: () -> Unit,
    onCancelClick: () -> Unit,
    onDisputeClick: () -> Unit
) {
    val st = order.normalizedStatus
    val statusColor = when {
        st == NurseryOrderStatus.DELIVERED -> RoyalGreenEmerald
        st.isTerminal -> MaterialTheme.colorScheme.error
        st.allowsLiveGpsTracking -> Color(0xFF0284C7)
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_order_card_${order.id}"),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.orderNumber, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text("🏪 ${order.nurseryName}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(color = statusColor.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = st.getDisplayName(currentLanguage),
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = order.items.joinToString { "${it.productName} × ${it.quantity}" },
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(order.normalizedFulfillment.getDisplayName(currentLanguage), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("₹${order.totalAmount.toInt()}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
            }
            Text(order.normalizedPaymentStatus.getDisplayName(currentLanguage), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onTrackDetails,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("track_order_btn_${order.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Track & OTP", fontSize = 12.sp)
                }

                if (st.canCustomerCancel) {
                    OutlinedButton(
                        onClick = onCancelClick,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("cancel_order_btn_${order.id}"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(L10n.t("nursery_cancel_order_btn", currentLanguage), fontSize = 12.sp)
                    }
                }
                if (st in setOf(NurseryOrderStatus.DELIVERED, NurseryOrderStatus.FAILED_DELIVERY)) {
                    OutlinedButton(
                        onClick = onDisputeClick,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(L10n.t("nursery_dispute_order_btn", currentLanguage), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NurseryOrderDetailTrackingDialog(
    order: NurseryOrder,
    customerId: String,
    currentLanguage: AppLanguage,
    productRepo: NurseryProductRepository,
    deliveryRepo: NurseryDeliveryRepository,
    onChatDeliveryPartner: (() -> Unit)? = null,
    onChatSeller: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tracking by remember(order.id) { deliveryRepo.observeTrackingForOrder(order.id) }.collectAsState(initial = null)
    var privateOtp by remember(order.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(order.id, customerId) {
        val res = productRepo.fetchCustomerOtp(order.id, customerId)
        privateOtp = res.getOrNull()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .widthIn(max = 720.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = RoyalGreenSecondaryBg) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(order.orderNumber, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(order.normalizedStatus.getDisplayName(currentLanguage), color = RoyalSoftGold, fontSize = 12.sp)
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
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Private Customer 6-Digit Handover OTP Card
                    val st = order.normalizedStatus
                    if (!st.isTerminal || st == NurseryOrderStatus.DELIVERED) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, RoyalGold)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("🔐 ${L10n.t("nursery_otp_private_title", currentLanguage)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    text = privateOtp ?: "Pending / stored on ordering device",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 3.sp,
                                    modifier = Modifier.testTag("customer_private_otp_value")
                                )
                                Text(L10n.t("nursery_otp_private_hint", currentLanguage), fontSize = 11.sp)
                            }
                        }
                    }

                    // Order Timeline Steps
                    OrderMilestoneTimeline(order = order, currentLanguage = currentLanguage)

                    // Live Delivery GPS Map (strictly truthful)
                    NurseryLiveDeliveryMapCard(
                        order = order,
                        tracking = tracking,
                        currentLanguage = currentLanguage
                    )

                    // Delivery Partner & Seller Communication Cards
                    if (order.deliveryPartnerName.isNotBlank() || onChatDeliveryPartner != null || onChatSeller != null) {
                        Card(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (order.deliveryPartnerName.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("🛵 Delivery Partner", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(order.deliveryPartnerName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            if (order.deliveryPartnerPhone.isNotBlank()) {
                                                Text(order.deliveryPartnerPhone, fontSize = 12.sp)
                                            }
                                        }
                                        if (order.deliveryPartnerPhone.isNotBlank()) {
                                            FilledTonalButton(
                                                onClick = {
                                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.deliveryPartnerPhone}"))
                                                    safeStartActivity(context, intent, "Phone dialer unavailable")
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Call")
                                            }
                                        }
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (onChatDeliveryPartner != null) {
                                        Button(
                                            onClick = {
                                                onDismiss()
                                                onChatDeliveryPartner()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("order_chat_delivery_partner_btn")
                                        ) {
                                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                when (currentLanguage) {
                                                    AppLanguage.BENGALI -> "ডেলিভারি পার্টনারের সাথে চ্যাট"
                                                    AppLanguage.HINDI -> "डिलीवरी पार्टनर से चैट"
                                                    AppLanguage.ENGLISH -> "Chat Delivery Partner"
                                                },
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    if (onChatSeller != null) {
                                        OutlinedButton(
                                            onClick = {
                                                onDismiss()
                                                onChatSeller()
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("order_chat_seller_btn")
                                        ) {
                                            Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                when (currentLanguage) {
                                                    AppLanguage.BENGALI -> "নার্সারির সাথে চ্যাট"
                                                    AppLanguage.HINDI -> "नर्सरी से चैट"
                                                    AppLanguage.ENGLISH -> "Chat Nursery"
                                                },
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Reasons if cancelled/rejected/failed/disputed
                    if (order.cancellationReason.isNotBlank()) {
                        Text("Cancellation / Rejection Reason: ${order.cancellationReason}", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                    if (order.failureReason.isNotBlank()) {
                        Text("Delivery Failure Reason: ${order.failureReason}", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                    if (order.disputeReason.isNotBlank()) {
                        Text("Dispute Note: ${order.disputeReason}", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderMilestoneTimeline(order: NurseryOrder, currentLanguage: AppLanguage) {
    val steps = if (order.normalizedFulfillment == FulfillmentMode.SELF_PICKUP) {
        listOf(
            NurseryOrderStatus.ORDER_PLACED,
            NurseryOrderStatus.SELLER_ACCEPTED,
            NurseryOrderStatus.PACKING,
            NurseryOrderStatus.READY_FOR_DISPATCH,
            NurseryOrderStatus.DELIVERED
        )
    } else {
        listOf(
            NurseryOrderStatus.ORDER_PLACED,
            NurseryOrderStatus.SELLER_ACCEPTED,
            NurseryOrderStatus.PACKING,
            NurseryOrderStatus.READY_FOR_DISPATCH,
            NurseryOrderStatus.PICKED_UP,
            NurseryOrderStatus.OUT_FOR_DELIVERY,
            NurseryOrderStatus.DELIVERED
        )
    }
    val currentIdx = steps.indexOf(order.normalizedStatus)
    Card(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Order Timeline", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            steps.forEachIndexed { idx, step ->
                val done = currentIdx >= idx
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (done) RoyalGreenEmerald else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = step.getDisplayName(currentLanguage),
                        fontSize = 12.sp,
                        fontWeight = if (currentIdx == idx) FontWeight.Bold else FontWeight.Normal,
                        color = if (done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NurseryLiveDeliveryMapCard(
    order: NurseryOrder,
    tracking: NurseryDeliveryTracking?,
    currentLanguage: AppLanguage
) {
    val canShowLiveMap = order.normalizedFulfillment == FulfillmentMode.HOME_DELIVERY &&
        order.normalizedStatus.allowsLiveGpsTracking &&
        tracking?.hasValidCoordinates == true

    Card(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🗺️ Live Delivery Map", fontWeight = FontWeight.Bold, fontSize = 13.sp)

            if (!canShowLiveMap) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("delivery_location_unavailable_card")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.LocationOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = L10n.t("nursery_location_unavailable", currentLanguage),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                var webViewRef by remember { mutableStateOf<WebView?>(null) }
                var pageReady by remember { mutableStateOf(false) }
                var mapError by remember { mutableStateOf<String?>(null) }
                var renderAttempt by remember { mutableIntStateOf(0) }
                var autoRecoveryCount by remember { mutableIntStateOf(0) }

                val markerPayload = remember(order, tracking) {
                    JSONObject().apply {
                        if (order.nurseryLatitude != null) put("nurseryLat", order.nurseryLatitude)
                        if (order.nurseryLongitude != null) put("nurseryLon", order.nurseryLongitude)
                        put("nurseryName", order.nurseryName)
                        if (order.customerLatitude != null) put("customerLat", order.customerLatitude)
                        if (order.customerLongitude != null) put("customerLon", order.customerLongitude)
                        put("customerLabel", order.deliveryAddress)
                        put("driverLat", tracking?.latitude)
                        put("driverLon", tracking?.longitude)
                        put("driverLabel", order.deliveryPartnerName.ifBlank { "Delivery Partner" })
                    }.toString()
                }

                LaunchedEffect(pageReady, markerPayload) {
                    if (pageReady) {
                        val escaped = JSONObject.quote(markerPayload)
                        runCatching {
                            webViewRef?.evaluateJavascript("window.updateDeliveryMarkers($escaped);", null)
                        }
                    }
                }

                val timeStr = remember(tracking?.lastLocationTimestampMillis) {
                    val ts = tracking?.lastLocationTimestampMillis ?: 0L
                    if (ts > 0L) SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date(ts)) else ""
                }
                Text("Live GPS updated at $timeStr", fontSize = 11.sp, color = RoyalGreenEmerald, fontWeight = FontWeight.SemiBold)

                if (mapError != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Map unavailable: $mapError",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                mapError = null
                                autoRecoveryCount = 0
                                pageReady = false
                                webViewRef = null
                                renderAttempt++
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Retry", fontSize = 12.sp)
                        }
                    }
                } else {
                    key(renderAttempt) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                                    settings.allowFileAccess = true
                                    settings.setSupportZoom(false)
                                    settings.builtInZoomControls = false
                                    settings.displayZoomControls = false
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_BOUND, true)
                                    }
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            pageReady = true
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            error: WebResourceError?
                                        ) {
                                            if (request?.isForMainFrame == true) {
                                                mapError = error?.description?.toString()
                                            }
                                        }

                                        override fun onRenderProcessGone(
                                            view: WebView?,
                                            detail: RenderProcessGoneDetail?
                                        ): Boolean {
                                            view?.let { wv ->
                                                runCatching {
                                                    wv.stopLoading()
                                                    (wv.parent as? ViewGroup)?.removeView(wv)
                                                    wv.destroy()
                                                }
                                            }
                                            Handler(Looper.getMainLooper()).post {
                                                webViewRef = null
                                                pageReady = false
                                                if (autoRecoveryCount < 1) {
                                                    autoRecoveryCount++
                                                    renderAttempt++
                                                } else {
                                                    mapError = "Map renderer stopped."
                                                }
                                            }
                                            return true
                                        }
                                    }
                                    loadUrl("file:///android_asset/nursery_delivery_map.html")
                                    post { webViewRef = this }
                                }
                            },
                            onRelease = { wv ->
                                if (webViewRef === wv) {
                                    webViewRef = null
                                    pageReady = false
                                }
                                runCatching {
                                    wv.stopLoading()
                                    wv.loadUrl("about:blank")
                                    wv.clearHistory()
                                    (wv.parent as? ViewGroup)?.removeView(wv)
                                    wv.destroy()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .testTag("nursery_live_gps_webview")
                        )
                    }
                }
            }
        }
    }
}
