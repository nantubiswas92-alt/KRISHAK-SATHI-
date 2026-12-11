package com.example.ui.nursery

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.session.UserSessionManager
import com.example.data.model.*
import com.example.data.remote.NurseryDeliveryRepository
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenEmerald
import com.example.util.L10n
import com.example.util.safeStartActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NurseryDeliveryPartnerTab(
    userId: String,
    defaultName: String,
    currentLanguage: AppLanguage,
    deliveryRepo: NurseryDeliveryRepository,
    onChatWithUser: (otherUserId: String, otherName: String, roleLabel: String, contextType: String, contextId: String, contextTitle: String) -> Unit = { _, _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val partnerProfile by remember(userId) { deliveryRepo.observePartnerProfile(userId) }.collectAsState(initial = null)
    val assignedOrders by remember(userId) { deliveryRepo.observeAssignedOrders(userId) }.collectAsState(initial = emptyList())
    val activeTrackedOrderId by deliveryRepo.activeTrackedOrderId.collectAsState(initial = null)

    LaunchedEffect(userId) {
        deliveryRepo.pullDeliveryPartnersFromFirestore()
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!granted) {
            Toast.makeText(context, L10n.t("weather_location_denied_msg", currentLanguage), Toast.LENGTH_LONG).show()
        }
    }

    var otpDialogOrder by remember { mutableStateOf<NurseryOrder?>(null) }
    var otpInput by remember { mutableStateOf("") }
    var failDialogOrder by remember { mutableStateOf<NurseryOrder?>(null) }
    var failReasonInput by remember { mutableStateOf("") }

    when (partnerProfile?.normalizedStatus) {
        null, DeliveryPartnerStatus.NOT_APPLIED, DeliveryPartnerStatus.REJECTED -> {
            DeliveryPartnerRegistrationForm(
                userId = userId,
                defaultName = defaultName,
                existingRejection = partnerProfile?.rejectionReason.orEmpty(),
                currentLanguage = currentLanguage,
                deliveryRepo = deliveryRepo
            )
        }
        DeliveryPartnerStatus.PENDING -> {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Card(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RoyalGold)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.HourglassTop, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(44.dp))
                        Text(L10n.t("nursery_delivery_partner_title", currentLanguage), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(L10n.t("nursery_delivery_pending", currentLanguage), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        DeliveryPartnerStatus.SUSPENDED -> {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = "Delivery Partner account is suspended. ${partnerProfile?.rejectionReason.orEmpty()}",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
        DeliveryPartnerStatus.APPROVED -> {
            val profile = partnerProfile!!
            val activeJobs = remember(assignedOrders) { assignedOrders.filter { !it.normalizedStatus.isTerminal } }
            val pastJobs = remember(assignedOrders) { assignedOrders.filter { it.normalizedStatus.isTerminal } }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("🛵 ${profile.fullName} (${profile.vehicleType})", fontWeight = FontWeight.Bold)
                            Text("${profile.district} • ${profile.serviceArea}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(L10n.t("nursery_delivery_duty_toggle", currentLanguage), fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = profile.isAvailable,
                                    onCheckedChange = { nextAvail ->
                                        scope.launch {
                                            deliveryRepo.updateAvailabilityAndConsent(userId, nextAvail, profile.locationSharingConsent)
                                        }
                                    },
                                    modifier = Modifier.testTag("delivery_duty_switch")
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(L10n.t("nursery_delivery_gps_consent", currentLanguage), fontSize = 12.sp, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = profile.locationSharingConsent,
                                    onCheckedChange = { nextConsent ->
                                        if (nextConsent && !deliveryRepo.hasLocationPermission()) {
                                            permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                        }
                                        scope.launch {
                                            deliveryRepo.updateAvailabilityAndConsent(userId, profile.isAvailable, nextConsent)
                                        }
                                    },
                                    modifier = Modifier.testTag("delivery_gps_consent_switch")
                                )
                            }
                        }
                    }
                }

                item {
                    Text("Assigned Deliveries (${activeJobs.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                }

                if (activeJobs.isEmpty()) {
                    item {
                        Text("No active assigned orders right now.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                } else {
                    items(activeJobs, key = { it.id }) { order ->
                        DeliveryJobCard(
                            order = order,
                            isTrackingThis = activeTrackedOrderId == order.id,
                            currentLanguage = currentLanguage,
                            onRespond = { accept ->
                                scope.launch {
                                    val r = deliveryRepo.respondToAssignment(order, userId, accept, currentLanguage)
                                    if (r.isFailure) Toast.makeText(context, r.exceptionOrNull()?.message ?: "Error", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onPickedUp = {
                                scope.launch {
                                    val r = deliveryRepo.markOrderPickedUp(order, userId, currentLanguage)
                                    if (r.isFailure) Toast.makeText(context, r.exceptionOrNull()?.message ?: "Error", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onStartTransit = {
                                scope.launch {
                                    val r = deliveryRepo.markOutForDelivery(order, userId, currentLanguage)
                                    if (r.isSuccess && profile.locationSharingConsent) {
                                        if (!deliveryRepo.hasLocationPermission()) {
                                            permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                        } else {
                                            val transitOrder = order.copy(status = NurseryOrderStatus.OUT_FOR_DELIVERY.code)
                                            deliveryRepo.startActiveDeliveryGpsTracking(transitOrder, userId)
                                        }
                                    } else if (r.isFailure) {
                                        Toast.makeText(context, r.exceptionOrNull()?.message ?: "Error", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onToggleLiveGps = {
                                scope.launch {
                                    if (activeTrackedOrderId == order.id) {
                                        deliveryRepo.stopGpsTracking(order.id, userId)
                                    } else if (!deliveryRepo.hasLocationPermission()) {
                                        permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                    } else {
                                        val res = deliveryRepo.startActiveDeliveryGpsTracking(order, userId)
                                        if (res.isFailure) Toast.makeText(context, res.exceptionOrNull()?.message ?: "GPS failed", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            onOpenMaps = {
                                val dest = if (order.customerLatitude != null && order.customerLongitude != null) {
                                    "${order.customerLatitude},${order.customerLongitude}"
                                } else {
                                    Uri.encode(order.deliveryAddress)
                                }
                                val navUri = Uri.parse("google.navigation:q=$dest")
                                val webUri = Uri.parse("https://maps.google.com/?q=$dest")
                                val mapIntent = Intent(Intent.ACTION_VIEW, navUri)
                                if (mapIntent.resolveActivity(context.packageManager) != null) {
                                    safeStartActivity(context, mapIntent, "Map app unavailable")
                                } else {
                                    safeStartActivity(context, Intent(Intent.ACTION_VIEW, webUri), "Browser unavailable")
                                }
                            },
                            onDeliverOtp = {
                                otpInput = ""
                                otpDialogOrder = order
                            },
                            onMarkFailed = {
                                failReasonInput = ""
                                failDialogOrder = order
                            },
                            onChatCustomer = if (order.customerId.isNotBlank() && order.customerId != userId && !order.customerId.startsWith("cust_direct_")) {
                                {
                                    onChatWithUser(
                                        order.customerId,
                                        order.customerName.ifBlank { "Customer" },
                                        AppUserRole.FARMER_CUSTOMER.enLabel,
                                        ConnectContextType.NURSERY_ORDER,
                                        order.id,
                                        "Order #${order.orderNumber}"
                                    )
                                }
                            } else null,
                            onChatSeller = if (order.sellerUserId.isNotBlank() && order.sellerUserId != userId) {
                                {
                                    onChatWithUser(
                                        order.sellerUserId,
                                        order.nurseryName,
                                        AppUserRole.NURSERY_SELLER.enLabel,
                                        ConnectContextType.NURSERY_ORDER,
                                        order.id,
                                        "Order #${order.orderNumber}"
                                    )
                                }
                            } else null
                        )
                    }
                }

                if (pastJobs.isNotEmpty()) {
                    item {
                        Text("Past Deliveries (${pastJobs.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    }
                    items(pastJobs, key = { "past_${it.id}" }) { ord ->
                        Card(shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${ord.orderNumber} • ${ord.customerName}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(ord.normalizedStatus.getDisplayName(currentLanguage), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("₹${ord.totalAmount.toInt()}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    otpDialogOrder?.let { target ->
        AlertDialog(
            onDismissRequest = { otpDialogOrder = null },
            title = { Text(L10n.t("nursery_delivery_enter_otp", currentLanguage)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Collect ₹${target.totalAmount.toInt()} COD (if pending) and enter the customer's 6-digit OTP:", fontSize = 12.sp)
                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = { if (it.length <= 6) otpInput = it.filter { c -> c.isDigit() } },
                        label = { Text("6-Digit OTP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("driver_otp_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val r = deliveryRepo.verifyOtpAndCompleteDelivery(target, userId, otpInput, currentLanguage)
                            if (r.isSuccess) {
                                Toast.makeText(context, "Delivery Completed!", Toast.LENGTH_LONG).show()
                                otpDialogOrder = null
                            } else {
                                Toast.makeText(context, r.exceptionOrNull()?.message ?: "Invalid OTP", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Verify & Deliver") }
            },
            dismissButton = {
                TextButton(onClick = { otpDialogOrder = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(L10n.t("btn_cancel", currentLanguage))
                }
            }
        )
    }

    failDialogOrder?.let { target ->
        AlertDialog(
            onDismissRequest = { failDialogOrder = null },
            title = { Text("Mark Failed Delivery") },
            text = {
                OutlinedTextField(
                    value = failReasonInput,
                    onValueChange = { failReasonInput = it },
                    label = { Text("Reason (Customer unreachable / wrong address)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val r = deliveryRepo.markDeliveryFailed(target, userId, failReasonInput, currentLanguage)
                            if (r.isSuccess) failDialogOrder = null
                            else Toast.makeText(context, r.exceptionOrNull()?.message ?: "Error", Toast.LENGTH_LONG).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Confirm Failed") }
            },
            dismissButton = {
                TextButton(onClick = { failDialogOrder = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(L10n.t("btn_cancel", currentLanguage))
                }
            }
        )
    }
}

@Composable
private fun DeliveryPartnerRegistrationForm(
    userId: String,
    defaultName: String,
    existingRejection: String,
    currentLanguage: AppLanguage,
    deliveryRepo: NurseryDeliveryRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session = remember { UserSessionManager.getSession(context) }

    var fullName by remember { mutableStateOf(defaultName.ifBlank { session?.userName.orEmpty() }) }
    var phone by remember { mutableStateOf(session?.phone.orEmpty()) }
    var vehicleType by remember { mutableStateOf("Motorbike") }
    var vehicleNumber by remember { mutableStateOf("") }
    var licenseDoc by remember { mutableStateOf("") }
    var serviceArea by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("Darjeeling") }
    var isSubmitting by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(L10n.t("nursery_delivery_register_cta", currentLanguage), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (existingRejection.isNotBlank()) {
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp)) {
                Text("Previous Review Note: $existingRejection", color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
            }
        }
        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone Number *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(value = vehicleType, onValueChange = { vehicleType = it }, label = { Text("Vehicle Type (Bike / Auto / Van)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = vehicleNumber, onValueChange = { vehicleNumber = it }, label = { Text("Vehicle Registration Number") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = licenseDoc, onValueChange = { licenseDoc = it }, label = { Text("Driving License / ID Reference") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = serviceArea, onValueChange = { serviceArea = it }, label = { Text("Service Towns / PIN Codes *") }, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                if (isSubmitting) return@Button
                isSubmitting = true
                scope.launch {
                    try {
                        val profile = DeliveryPartnerProfile(
                            userId = userId,
                            fullName = fullName.trim(),
                            phone = phone.trim(),
                            vehicleType = vehicleType.trim().ifBlank { "Motorbike" },
                            vehicleNumber = vehicleNumber.trim(),
                            licenseDocumentName = licenseDoc.trim(),
                            serviceArea = serviceArea.trim(),
                            district = district.trim().ifBlank { "Darjeeling" }
                        )
                        val res = deliveryRepo.submitDeliveryPartnerApplication(profile)
                        Toast.makeText(
                            context,
                            if (res.isSuccess) "Submitted! Pending Admin Approval." else (res.exceptionOrNull()?.message ?: "Submit failed"),
                            Toast.LENGTH_LONG
                        ).show()
                    } catch (e: CancellationException) {
                        throw e
                    } finally {
                        isSubmitting = false
                    }
                }
            },
            enabled = !isSubmitting,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("submit_delivery_partner_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(L10n.t("nursery_delivery_register_cta", currentLanguage), fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeliveryJobCard(
    order: NurseryOrder,
    isTrackingThis: Boolean,
    currentLanguage: AppLanguage,
    onRespond: (Boolean) -> Unit,
    onPickedUp: () -> Unit,
    onStartTransit: () -> Unit,
    onToggleLiveGps: () -> Unit,
    onOpenMaps: () -> Unit,
    onDeliverOtp: () -> Unit,
    onMarkFailed: () -> Unit,
    onChatCustomer: (() -> Unit)? = null,
    onChatSeller: (() -> Unit)? = null
) {
    val st = order.normalizedStatus
    val assign = order.normalizedAssignmentStatus

    Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(order.orderNumber, fontWeight = FontWeight.Bold)
                Text("₹${order.totalAmount.toInt()} COD", fontWeight = FontWeight.Bold, color = RoyalGreenEmerald)
            }
            Text("From: ${order.nurseryName}", fontSize = 12.sp)
            Text("To: ${order.customerName} (${order.customerPhone})", fontSize = 12.sp)
            Text("📍 ${order.deliveryAddress}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Status: ${st.getDisplayName(currentLanguage)}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (assign == DeliveryAssignmentStatus.ASSIGNED) {
                    Button(onClick = { onRespond(true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Accept Delivery")
                    }
                    OutlinedButton(onClick = { onRespond(false) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Reject")
                    }
                }
                if (assign == DeliveryAssignmentStatus.ACCEPTED && st == NurseryOrderStatus.READY_FOR_DISPATCH) {
                    Button(onClick = onPickedUp, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Mark Picked Up")
                    }
                }
                if (st == NurseryOrderStatus.PICKED_UP) {
                    Button(onClick = onStartTransit, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Start Out for Delivery")
                    }
                }
                if (st.allowsLiveGpsTracking) {
                    OutlinedButton(onClick = onToggleLiveGps, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(if (isTrackingThis) Icons.Default.GpsFixed else Icons.Default.GpsNotFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isTrackingThis) "Stop Live GPS" else "Share Live GPS", fontSize = 12.sp)
                    }
                }
                OutlinedButton(onClick = onOpenMaps, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Navigate", fontSize = 12.sp)
                }
                if (st == NurseryOrderStatus.OUT_FOR_DELIVERY) {
                    Button(
                        onClick = onDeliverOtp,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Complete (OTP)", fontSize = 12.sp)
                    }
                }
                if (st in setOf(NurseryOrderStatus.PICKED_UP, NurseryOrderStatus.OUT_FOR_DELIVERY)) {
                    OutlinedButton(
                        onClick = onMarkFailed,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Mark Failed", fontSize = 12.sp)
                    }
                }
                if (onChatCustomer != null) {
                    OutlinedButton(
                        onClick = onChatCustomer,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("delivery_chat_customer_btn_${order.id}")
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoyalGreenEmerald)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chat Customer", fontSize = 12.sp, color = RoyalGreenEmerald)
                    }
                }
                if (onChatSeller != null) {
                    OutlinedButton(
                        onClick = onChatSeller,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("delivery_chat_seller_btn_${order.id}")
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chat Nursery", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
