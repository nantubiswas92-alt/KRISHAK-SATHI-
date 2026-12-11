package com.example.ui.nursery

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.session.UserSessionManager
import com.example.data.model.*
import com.example.data.remote.NurseryDeliveryRepository
import com.example.data.remote.NurseryProductRepository
import com.example.ui.theme.AgriAlertRed
import com.example.ui.theme.AgriGreenPrimary
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenEmerald
import com.example.util.L10n
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun AdminDeliveryPartnersPanel(
    currentLanguage: AppLanguage,
    adminEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val deliveryRepo = remember { NurseryDeliveryRepository(context) }
    val partners by deliveryRepo.allPartnersFlow.collectAsState(initial = emptyList())
    var statusFilter by remember { mutableStateOf("ALL") }
    var rejectingPartner by remember { mutableStateOf<DeliveryPartnerProfile?>(null) }
    var reasonInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (UserSessionManager.hasCloudFirebaseSession(context)) {
            deliveryRepo.pullDeliveryPartnersFromFirestore()
        }
    }

    val filtered = remember(partners, statusFilter) {
        if (statusFilter == "ALL") partners
        else partners.filter { it.status.equals(statusFilter, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val filters = listOf(
                    "ALL" to "All (${partners.size})",
                    DeliveryPartnerStatus.PENDING.code to "Pending (${partners.count { it.status == DeliveryPartnerStatus.PENDING.code }})",
                    DeliveryPartnerStatus.APPROVED.code to "Approved (${partners.count { it.isApproved }})",
                    DeliveryPartnerStatus.REJECTED.code to "Rejected (${partners.count { it.status == DeliveryPartnerStatus.REJECTED.code }})"
                )
                items(filters) { (code, label) ->
                    FilterChip(
                        selected = statusFilter == code,
                        onClick = { statusFilter = code },
                        label = { Text(label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("admin_delivery_filter_$code")
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.LocalShipping,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "কোনো ডেলিভারি পার্টনার আবেদন নেই"
                                AppLanguage.HINDI -> "कोई डिलीवरी पार्टनर आवेदन नहीं"
                                AppLanguage.ENGLISH -> "No delivery partner applications in this category"
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.userId }) { partner ->
                val isApproved = partner.isApproved && partner.status == DeliveryPartnerStatus.APPROVED.code
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_delivery_card_${partner.userId}"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isApproved) RoyalGreenEmerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                    )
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(partner.fullName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    text = "${partner.phone} • ${partner.vehicleType} (${partner.vehicleNumber.ifBlank { "No Plate" }})",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = when {
                                    isApproved -> MaterialTheme.colorScheme.primaryContainer
                                    partner.status == DeliveryPartnerStatus.REJECTED.code -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = partner.status,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Area: ${partner.serviceArea} (${partner.district})",
                            fontSize = 12.sp
                        )
                        if (partner.licenseDocumentName.isNotBlank()) {
                            Text(
                                text = "License / ID: ${partner.licenseDocumentName}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (partner.rejectionReason.isNotBlank()) {
                            Text(
                                text = "Reason: ${partner.rejectionReason}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!isApproved) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            try {
                                                val res = deliveryRepo.adminReviewDeliveryPartner(
                                                    partnerUserId = partner.userId,
                                                    approved = true,
                                                    adminEmail = adminEmail,
                                                    noteOrReason = "Verified by Admin"
                                                )
                                                Toast.makeText(
                                                    context,
                                                    if (res.isSuccess) "Delivery Partner Approved" else (res.exceptionOrNull()?.message ?: "Failed"),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (e: Exception) {
                                                Toast.makeText(context, e.localizedMessage ?: "Error", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AgriGreenPrimary, contentColor = Color.White),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text("Approve", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            if (partner.status != DeliveryPartnerStatus.REJECTED.code) {
                                OutlinedButton(
                                    onClick = {
                                        rejectingPartner = partner
                                        reasonInput = ""
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = if (isApproved) "Revoke / Reject" else "Reject",
                                        color = AgriAlertRed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    rejectingPartner?.let { target ->
        AlertDialog(
            onDismissRequest = { rejectingPartner = null },
            title = { Text("Reject Delivery Partner") },
            text = {
                OutlinedTextField(
                    value = reasonInput,
                    onValueChange = { reasonInput = it },
                    label = { Text("Reason for rejection / revocation") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val res = deliveryRepo.adminReviewDeliveryPartner(
                                partnerUserId = target.userId,
                                approved = false,
                                adminEmail = adminEmail,
                                noteOrReason = reasonInput.ifBlank { "Verification incomplete" }
                            )
                            Toast.makeText(
                                context,
                                if (res.isSuccess) "Partner rejected" else (res.exceptionOrNull()?.message ?: "Failed"),
                                Toast.LENGTH_SHORT
                            ).show()
                            rejectingPartner = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AgriAlertRed, contentColor = Color.White)
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { rejectingPartner = null }) { Text(L10n.t("btn_cancel", currentLanguage)) }
            }
        )
    }
}

@Composable
fun AdminNurseryOrdersPanel(
    currentLanguage: AppLanguage
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val productRepo = remember { NurseryProductRepository(context) }
    val allOrders by productRepo.allOrdersFlow.collectAsState(initial = emptyList())
    var filterMode by remember { mutableStateOf("ALL") }
    var resolvingOrder by remember { mutableStateOf<NurseryOrder?>(null) }
    var resolutionNote by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (UserSessionManager.hasCloudFirebaseSession(context)) {
            productRepo.pullFromFirestore(sellerUserId = "", isAdmin = true)
            productRepo.observeLiveOrdersRealtime(userId = "", isAdmin = true).collect {}
        }
    }

    val filtered = remember(allOrders, filterMode) {
        when (filterMode) {
            "DISPUTES" -> allOrders.filter {
                it.normalizedStatus == NurseryOrderStatus.DISPUTED ||
                    it.normalizedStatus == NurseryOrderStatus.FAILED_DELIVERY
            }
            "ACTIVE" -> allOrders.filter { !it.normalizedStatus.isTerminal }
            "DELIVERED" -> allOrders.filter { it.normalizedStatus == NurseryOrderStatus.DELIVERED }
            else -> allOrders
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val filters = listOf(
                    "ALL" to "All (${allOrders.size})",
                    "ACTIVE" to "Active (${allOrders.count { !it.normalizedStatus.isTerminal }})",
                    "DISPUTES" to "Disputes / Failed (${allOrders.count { it.normalizedStatus == NurseryOrderStatus.DISPUTED || it.normalizedStatus == NurseryOrderStatus.FAILED_DELIVERY }})",
                    "DELIVERED" to "Delivered (${allOrders.count { it.normalizedStatus == NurseryOrderStatus.DELIVERED }})"
                )
                items(filters) { (code, label) ->
                    FilterChip(
                        selected = filterMode == code,
                        onClick = { filterMode = code },
                        label = { Text(label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("admin_orders_filter_$code")
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(40.dp))
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "কোনো নার্সারি অর্ডার পাওয়া যায়নি"
                                AppLanguage.HINDI -> "कोई नर्सरी ऑर्डर नहीं मिला"
                                AppLanguage.ENGLISH -> "No nursery orders matching this filter"
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                val isIssue = order.normalizedStatus == NurseryOrderStatus.DISPUTED ||
                    order.normalizedStatus == NurseryOrderStatus.FAILED_DELIVERY
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = if (isIssue) BorderStroke(1.2.dp, AgriAlertRed) else BorderStroke(1.dp, RoyalGold.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${order.orderNumber} • ₹${order.totalAmount.toInt()}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Surface(
                                color = if (isIssue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = order.normalizedStatus.code,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "${order.nurseryName} -> ${order.customerName} (${order.customerPhone})",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Items: ${order.items.joinToString { "${it.productName} x${it.quantity}" }}",
                            fontSize = 12.sp
                        )
                        if (order.deliveryPartnerName.isNotBlank()) {
                            Text(
                                text = "Driver: ${order.deliveryPartnerName} (${order.deliveryAssignmentStatus})",
                                fontSize = 11.sp,
                                color = RoyalGreenEmerald
                            )
                        }
                        if (order.disputeReason.isNotBlank()) {
                            Text("Dispute: ${order.disputeReason}", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                        }
                        if (order.failureReason.isNotBlank()) {
                            Text("Failure: ${order.failureReason}", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                        }
                        if (order.cancellationReason.isNotBlank()) {
                            Text("Cancellation: ${order.cancellationReason}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isIssue) {
                            Button(
                                onClick = {
                                    resolvingOrder = order
                                    resolutionNote = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("Review & Resolve Issue", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    resolvingOrder?.let { target ->
        AlertDialog(
            onDismissRequest = { resolvingOrder = null },
            title = { Text("Resolve Order ${target.orderNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = resolutionNote,
                        onValueChange = { resolutionNote = it },
                        label = { Text("Admin Resolution Note") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val res = productRepo.adminResolveDispute(
                                orderId = target.id,
                                resolvedAsDelivered = false,
                                resolutionNote = resolutionNote.ifBlank { "Closed & Stock Restored" },
                                lang = currentLanguage
                            )
                            Toast.makeText(
                                context,
                                if (res.isSuccess) "Order closed & stock restored" else (res.exceptionOrNull()?.message ?: "Failed"),
                                Toast.LENGTH_SHORT
                            ).show()
                            resolvingOrder = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AgriAlertRed, contentColor = Color.White)
                ) { Text("Cancel & Restore Stock") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                val res = productRepo.adminResolveDispute(
                                    orderId = target.id,
                                    resolvedAsDelivered = true,
                                    resolutionNote = resolutionNote.ifBlank { "Verified Completed" },
                                    lang = currentLanguage
                                )
                                Toast.makeText(
                                    context,
                                    if (res.isSuccess) "Marked Delivered" else (res.exceptionOrNull()?.message ?: "Failed"),
                                    Toast.LENGTH_SHORT
                                ).show()
                                resolvingOrder = null
                            }
                        }
                    ) { Text("Mark Delivered") }
                    TextButton(onClick = { resolvingOrder = null }) { Text(L10n.t("btn_cancel", currentLanguage)) }
                }
            }
        )
    }
}
