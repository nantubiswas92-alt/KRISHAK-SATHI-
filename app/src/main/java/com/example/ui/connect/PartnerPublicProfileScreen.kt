package com.example.ui.connect

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.example.data.model.AppLanguage
import com.example.data.model.ConnectContextType
import com.example.data.model.PartnerReview
import com.example.data.model.PublicPartnerProfile
import com.example.data.remote.ConnectRepository
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenPrimaryBg
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.royalOutlinedTextFieldColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartnerPublicProfileScreen(
    partner: PublicPartnerProfile,
    currentUserId: String,
    currentUserName: String,
    currentLanguage: AppLanguage,
    connectRepo: ConnectRepository,
    onOpenChatThread: (conversationId: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reviews by connectRepo.observePartnerReviews(partner.userId).collectAsState(initial = emptyList())

    var showQuoteDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var quoteItem by remember { mutableStateOf("") }
    var quoteQty by remember { mutableStateOf("") }
    var quotePrice by remember { mutableStateOf("") }
    var quoteLocation by remember { mutableStateOf(partner.district) }
    var quoteNotes by remember { mutableStateOf("") }
    var reviewTxnId by remember { mutableStateOf("") }
    var reviewRating by remember { mutableIntStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }
    var reportDescription by remember { mutableStateOf("") }

    val isSelf = partner.userId == currentUserId

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = RoyalGreenPrimaryBg,
        topBar = {
            Surface(color = RoyalGreenSecondaryBg, border = BorderStroke(1.dp, RoyalBorder)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("partner_profile_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = partner.businessName.ifBlank { "Partner Storefront" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isSelf) {
                        IconButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier.size(48.dp).testTag("partner_profile_report_btn")
                        ) {
                            Icon(Icons.Default.Flag, contentDescription = "Report partner", tint = RoyalSoftGold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                        border = BorderStroke(1.dp, if (partner.isVerifiedPartnerBadgeVisible()) RoyalGold else RoyalBorder),
                        modifier = Modifier.fillMaxWidth().testTag("partner_public_profile_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = partner.businessName,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = RoyalTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (partner.isVerifiedPartnerBadgeVisible()) {
                                    Surface(
                                        color = RoyalGreenEmerald,
                                        border = BorderStroke(1.dp, RoyalGold),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.Verified, contentDescription = "Verified", tint = RoyalSoftGold, modifier = Modifier.size(14.dp))
                                            Text("Verified Partner", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                partner.resolvedPartnerRoles().forEach { role ->
                                    Surface(
                                        color = RoyalGreenSecondaryBg,
                                        border = BorderStroke(1.dp, RoyalBorder),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = role.getLabel(currentLanguage),
                                            color = RoyalSoftGold,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                                val place = listOf(partner.cityOrTown, partner.district, partner.state, partner.pinCode)
                                    .filter { it.isNotBlank() }
                                    .joinToString(", ")
                                Text(
                                    text = place.ifBlank { partner.serviceArea },
                                    color = RoyalTextPrimary,
                                    fontSize = 13.sp
                                )
                            }

                            if (partner.serviceArea.isNotBlank()) {
                                Text(
                                    text = "Service Area: ${partner.serviceArea} (${partner.serviceRadiusKm} km)",
                                    color = RoyalTextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            if (partner.expertiseSummary.isNotBlank()) {
                                Text(text = partner.expertiseSummary, color = RoyalTextPrimary, fontSize = 13.sp)
                            }
                            if (partner.qualifications.isNotBlank()) {
                                Text(text = "Qualifications: ${partner.qualifications}", color = RoyalSoftGold, fontSize = 12.sp)
                            }
                            if (partner.businessPhone.isNotBlank()) {
                                Text(text = "Contact: ${partner.businessPhone}", color = RoyalTextSecondary, fontSize = 12.sp)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (partner.ratingCount > 0) {
                                        "${"%.1f".format(partner.ratingAverage)} (${partner.ratingCount} verified reviews)"
                                    } else {
                                        when (currentLanguage) {
                                            AppLanguage.BENGALI -> "এখনও কোনো রিভিউ নেই (0 টি যাচাইকৃত রিভিউ)"
                                            AppLanguage.HINDI -> "अभी कोई समीक्षा नहीं (0 सत्यापित समीक्षाएँ)"
                                            AppLanguage.ENGLISH -> "No reviews yet (0 verified reviews)"
                                        }
                                    },
                                    color = RoyalSoftGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (!isSelf && partner.isPubliclyAvailable()) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val session = UserSessionManager.getSession(context)
                                                connectRepo.startOrGetConversation(
                                                    otherUserId = partner.userId,
                                                    otherUserName = partner.businessName,
                                                    otherUserRoleLabel = partner.resolvedPartnerRoles().firstOrNull()?.getLabel(currentLanguage) ?: "Partner",
                                                    myName = currentUserName,
                                                    myRoleLabel = session?.role ?: "Farmer",
                                                    contextType = ConnectContextType.DIRECTORY,
                                                    contextId = partner.userId,
                                                    contextTitle = partner.businessName
                                                ).onSuccess(onOpenChatThread).onFailure {
                                                    Toast.makeText(context, it.message ?: "Sign in required", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("partner_profile_chat_btn")
                                    ) {
                                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            when (currentLanguage) {
                                                AppLanguage.BENGALI -> "এখনই চ্যাট করুন"
                                                AppLanguage.HINDI -> "अभी चैट करें"
                                                AppLanguage.ENGLISH -> "Chat Now"
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showQuoteDialog = true },
                                        border = BorderStroke(1.dp, RoyalGold),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("partner_profile_quote_btn")
                                    ) {
                                        Icon(Icons.Default.RequestQuote, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            when (currentLanguage) {
                                                AppLanguage.BENGALI -> "দাম/কোটেশন চান"
                                                AppLanguage.HINDI -> "कोटेशन मांगें"
                                                AppLanguage.ENGLISH -> "Request Quote"
                                            },
                                            color = RoyalSoftGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "যাচাইকৃত রিভিউ (${reviews.size})"
                                AppLanguage.HINDI -> "सत्यापित समीक्षाएँ (${reviews.size})"
                                AppLanguage.ENGLISH -> "Verified Reviews (${reviews.size})"
                            },
                            color = RoyalGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        if (!isSelf) {
                            OutlinedButton(
                                onClick = { showReviewDialog = true },
                                border = BorderStroke(1.dp, RoyalBorder),
                                modifier = Modifier.heightIn(min = 44.dp).testTag("partner_profile_add_review_btn")
                            ) {
                                Text(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "রিভিউ লিখুন"
                                        AppLanguage.HINDI -> "समीक्षा लिखें"
                                        AppLanguage.ENGLISH -> "Write Review"
                                    },
                                    color = RoyalSoftGold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                if (reviews.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                            border = BorderStroke(1.dp, RoyalBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (currentLanguage) {
                                    AppLanguage.BENGALI -> "এই পার্টনারের জন্য এখনও কোনো লেনদেন-যাচাইকৃত রিভিউ জমা হয়নি।"
                                    AppLanguage.HINDI -> "इस पार्टनर के लिए अभी तक कोई सत्यापित समीक्षा दर्ज नहीं हुई है।"
                                    AppLanguage.ENGLISH -> "No transaction-verified reviews yet for this partner."
                                },
                                color = RoyalTextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(reviews, key = { it.id }) { rev ->
                        PartnerReviewCard(rev)
                    }
                }
            }
        }
    }

    if (showQuoteDialog) {
        AlertDialog(
            onDismissRequest = { showQuoteDialog = false },
            containerColor = RoyalGreenCardBg,
            titleContentColor = RoyalGold,
            textContentColor = RoyalTextPrimary,
            title = { Text("Request Quotation", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quoteItem,
                        onValueChange = { quoteItem = it },
                        label = { Text("Product or service needed *") },
                        colors = royalOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = quoteQty,
                        onValueChange = { quoteQty = it },
                        label = { Text("Quantity / duration *") },
                        colors = royalOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = quotePrice,
                        onValueChange = { quotePrice = it },
                        label = { Text("Target budget ₹ (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = royalOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = quoteLocation,
                        onValueChange = { quoteLocation = it },
                        label = { Text("Delivery / Farm location") },
                        colors = royalOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = quoteNotes,
                        onValueChange = { quoteNotes = it },
                        label = { Text("Notes") },
                        colors = royalOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val sess = UserSessionManager.getSession(context)
                            connectRepo.submitQuotationRequest(
                                partnerId = partner.userId,
                                partnerName = partner.businessName,
                                requesterName = currentUserName,
                                requesterPhone = sess?.phone.orEmpty(),
                                contextType = ConnectContextType.DIRECTORY,
                                contextId = partner.userId,
                                itemTitle = quoteItem,
                                requestedQty = quoteQty,
                                unit = "unit",
                                targetPrice = quotePrice.toDoubleOrNull() ?: 0.0,
                                location = quoteLocation,
                                notes = quoteNotes
                            ).onSuccess {
                                Toast.makeText(context, "Quotation request sent!", Toast.LENGTH_SHORT).show()
                                showQuoteDialog = false
                            }.onFailure {
                                Toast.makeText(context, it.message ?: "Failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Send Request", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showQuoteDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel", color = RoyalTextSecondary)
                }
            }
        )
    }

    if (showReviewDialog) {
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            containerColor = RoyalGreenCardBg,
            titleContentColor = RoyalGold,
            textContentColor = RoyalTextPrimary,
            title = { Text("Verified Transaction Review", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Rating: $reviewRating / 5", color = RoyalSoftGold, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { star ->
                            OutlinedButton(
                                onClick = { reviewRating = star },
                                border = BorderStroke(1.dp, if (reviewRating >= star) RoyalGold else RoyalBorder),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Text("$star★", color = if (reviewRating >= star) RoyalGold else RoyalTextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reviewTxnId,
                        onValueChange = { reviewTxnId = it },
                        label = { Text("Order / Booking / Consultation ID *") },
                        colors = royalOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reviewComment,
                        onValueChange = { reviewComment = it },
                        label = { Text("Your experience *") },
                        colors = royalOutlinedTextFieldColors(),
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            connectRepo.submitVerifiedPartnerReview(
                                partnerId = partner.userId,
                                reviewerName = currentUserName,
                                transactionType = ConnectContextType.NURSERY_ORDER,
                                transactionId = reviewTxnId,
                                rating = reviewRating,
                                comment = reviewComment
                            ).onSuccess {
                                Toast.makeText(context, "Verified review published!", Toast.LENGTH_SHORT).show()
                                showReviewDialog = false
                                reviewTxnId = ""
                                reviewComment = ""
                            }.onFailure {
                                Toast.makeText(context, it.message ?: "Review error", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Publish Review", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showReviewDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel", color = RoyalTextSecondary)
                }
            }
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = RoyalGreenCardBg,
            titleContentColor = RoyalGold,
            textContentColor = RoyalTextPrimary,
            title = { Text("Report Partner", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = reportDescription,
                    onValueChange = { reportDescription = it },
                    label = { Text("Describe issue (min 8 chars)") },
                    colors = royalOutlinedTextFieldColors(),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            connectRepo.reportPartnerOrChat(
                                targetType = "PARTNER_PROFILE",
                                targetId = partner.userId,
                                targetName = partner.businessName,
                                targetOwnerUserId = partner.userId,
                                reasonCode = "PARTNER_MISCONDUCT",
                                description = reportDescription,
                                reporterName = currentUserName
                            ).onSuccess {
                                Toast.makeText(context, "Submitted to Trust & Safety Admin", Toast.LENGTH_SHORT).show()
                                reportDescription = ""
                                showReportDialog = false
                            }.onFailure {
                                Toast.makeText(context, it.message ?: "Failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Submit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showReportDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel", color = RoyalTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PartnerReviewCard(review: PartnerReview) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
        border = BorderStroke(1.dp, RoyalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(review.reviewerName, color = RoyalTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("${review.rating}★ • Verified ${review.transactionType}", color = RoyalSoftGold, fontSize = 11.sp)
            }
            Text(review.comment, color = RoyalTextSecondary, fontSize = 12.sp)
        }
    }
}
