package com.example.ui.profile

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.config.AppConfigManager
import com.example.data.model.AppLanguage
import com.example.data.notification.OrderNotificationManager
import com.example.data.notification.UserNotificationPreferences
import com.example.data.repository.TrustAndSafetyRepository
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalChampagneGold
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalProfileBg
import com.example.ui.theme.RoyalProfileSurface
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.RoyalWarmWhite
import com.example.ui.theme.royalOutlinedTextFieldColors
import com.example.util.L10n
import com.example.util.safeStartActivity
import kotlinx.coroutines.launch

@Composable
fun NotificationsSubScreen(
    currentLanguage: AppLanguage,
    userId: String,
    onOpenGovernmentServices: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val trustRepo = remember { TrustAndSafetyRepository(context) }
    val notifManager = remember { OrderNotificationManager(context) }
    val preferences by notifManager.observePreferences().collectAsState(initial = notifManager.getPreferences())
    var permissionGranted by remember { mutableStateOf(notifManager.hasNotificationPermission()) }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        scope.launch { notifManager.syncFcmTokenForCurrentUser() }
    }
    val grievances by remember(trustRepo, userId) { trustRepo.observeGrievancesForUser(userId) }.collectAsState(initial = emptyList())
    val fraudReports by remember(trustRepo, userId) { trustRepo.observeFraudReportsForUser(userId) }.collectAsState(initial = emptyList())

    fun savePref(next: UserNotificationPreferences) {
        scope.launch { notifManager.updatePreferences(next) }
    }

    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_notifications", currentLanguage),
        subtitle = L10n.t("prof_menu_notifications_sub", currentLanguage),
        onBack = onBack
    ) {
        if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RoyalProfileSurface,
                border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = RoyalChampagneGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "রিয়েল-টাইম নোটিফিকেশন চালু করুন"
                                AppLanguage.HINDI -> "रियल-टाइम नोटिफिकेशन चालू करें"
                                AppLanguage.ENGLISH -> "Enable Real-Time Push Alerts"
                            },
                            color = RoyalSoftGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "নতুন চ্যাট মেসেজ, ফসলের দর, যন্ত্রের কোটেশন, নার্সারি অর্ডার এবং বিশেষজ্ঞ উত্তর পেতে অনুমতি দিন।"
                            AppLanguage.HINDI -> "नए चैट संदेश, फसल ऑफर, मशीनरी कोटेशन, नर्सरी ऑर्डर और विशेषज्ञ उत्तर पाने के लिए अनुमति दें।"
                            AppLanguage.ENGLISH -> "Allow notifications for direct messages, crop offers, machinery quotes, nursery orders, and expert replies."
                        },
                        color = RoyalTextSecondary,
                        fontSize = 12.5.sp
                    )
                    Button(
                        onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                        border = BorderStroke(1.dp, RoyalChampagneGold),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("notif_enable_permission_btn")
                    ) {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "নোটিফিকেশন অনুমতি দিন"
                                AppLanguage.HINDI -> "नोटिफिकेशन अनुमति दें"
                                AppLanguage.ENGLISH -> "Allow Notifications"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "নোটিফিকেশন পছন্দসমূহ (Connect ও অর্ডার)"
                        AppLanguage.HINDI -> "नोटिफिकेशन प्राथमिकताएं (Connect और ऑर्डर)"
                        AppLanguage.ENGLISH -> "Connect & Order Alert Preferences"
                    },
                    color = RoyalSoftGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                NotificationToggleRow(
                    label = when (currentLanguage) {
                        AppLanguage.BENGALI -> "সরাসরি চ্যাট ও বার্তা"
                        AppLanguage.HINDI -> "सीधी चैट और संदेश"
                        AppLanguage.ENGLISH -> "Direct Chat & Messages"
                    },
                    checked = preferences.chatMessages,
                    tag = "notif_pref_chat",
                    onToggle = { savePref(preferences.copy(chatMessages = it)) }
                )
                HorizontalDivider(color = RoyalBorder.copy(alpha = 0.5f))
                NotificationToggleRow(
                    label = when (currentLanguage) {
                        AppLanguage.BENGALI -> "ফসল ক্রেতা ও দর প্রস্তাব"
                        AppLanguage.HINDI -> "फसल खरीदार और ऑफर"
                        AppLanguage.ENGLISH -> "Crop Buyer & Farmer Offers"
                    },
                    checked = preferences.cropOffers,
                    tag = "notif_pref_crop_offers",
                    onToggle = { savePref(preferences.copy(cropOffers = it)) }
                )
                HorizontalDivider(color = RoyalBorder.copy(alpha = 0.5f))
                NotificationToggleRow(
                    label = when (currentLanguage) {
                        AppLanguage.BENGALI -> "কৃষি যন্ত্র ও ডিলার কোটেশন"
                        AppLanguage.HINDI -> "कृषि मशीनरी और डीलर कोटेशन"
                        AppLanguage.ENGLISH -> "Machinery & Dealer Quotes"
                    },
                    checked = preferences.machineryInquiries,
                    tag = "notif_pref_machinery",
                    onToggle = { savePref(preferences.copy(machineryInquiries = it)) }
                )
                HorizontalDivider(color = RoyalBorder.copy(alpha = 0.5f))
                NotificationToggleRow(
                    label = when (currentLanguage) {
                        AppLanguage.BENGALI -> "নার্সারি অর্ডার ও ডেলিভারি"
                        AppLanguage.HINDI -> "नर्सरी ऑर्डर और डिलीवरी"
                        AppLanguage.ENGLISH -> "Nursery Orders & Live Delivery"
                    },
                    checked = preferences.nurseryOrders,
                    tag = "notif_pref_nursery",
                    onToggle = { savePref(preferences.copy(nurseryOrders = it)) }
                )
                HorizontalDivider(color = RoyalBorder.copy(alpha = 0.5f))
                NotificationToggleRow(
                    label = when (currentLanguage) {
                        AppLanguage.BENGALI -> "কৃষি বিশেষজ্ঞের উত্তর"
                        AppLanguage.HINDI -> "कृषि विशेषज्ञ का उत्तर"
                        AppLanguage.ENGLISH -> "Agricultural Expert Replies"
                    },
                    checked = preferences.expertReplies,
                    tag = "notif_pref_expert",
                    onToggle = { savePref(preferences.copy(expertReplies = it)) }
                )
                HorizontalDivider(color = RoyalBorder.copy(alpha = 0.5f))
                NotificationToggleRow(
                    label = when (currentLanguage) {
                        AppLanguage.BENGALI -> "পার্টনার অনুমোদন ও স্ট্যাটাস"
                        AppLanguage.HINDI -> "पार्टनर स्वीकृति और स्थिति"
                        AppLanguage.ENGLISH -> "Partner Verification Updates"
                    },
                    checked = preferences.partnerUpdates,
                    tag = "notif_pref_partner",
                    onToggle = { savePref(preferences.copy(partnerUpdates = it)) }
                )
            }
        }

        val alerts = listOf(
            Triple("notif_weather_title", "notif_weather_desc", false),
            Triple("notif_mandi_title", "notif_mandi_desc", false),
            Triple("notif_scheme_title", "notif_scheme_desc", true)
        )
        alerts.forEach { (titleKey, descKey, isGovt) ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RoyalProfileSurface,
                border = BorderStroke(1.dp, RoyalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = RoyalChampagneGold, modifier = Modifier.size(18.dp))
                        Text(L10n.t(titleKey, currentLanguage), color = RoyalSoftGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Text(L10n.t(descKey, currentLanguage), color = RoyalTextSecondary, fontSize = 12.5.sp, lineHeight = 18.sp)
                    if (isGovt) {
                        OutlinedButton(
                            onClick = onOpenGovernmentServices,
                            border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSoftGold),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(L10n.t("govt_hub_title", currentLanguage), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        grievances.forEach { ticket ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RoyalProfileSurface,
                border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${ticket.subject} • ${ticket.status}", color = RoyalWarmWhite, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    Text(ticket.description, color = RoyalTextSecondary, fontSize = 12.sp)
                }
            }
        }

        fraudReports.forEach { report ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RoyalProfileSurface,
                border = BorderStroke(1.dp, RoyalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${report.reasonCode} • ${report.status}", color = RoyalWarmWhite, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    Text(report.description, color = RoyalTextSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun NotificationToggleRow(
    label: String,
    checked: Boolean,
    tag: String,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = RoyalWarmWhite,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f).padding(end = 10.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = RoyalProfileBg,
                checkedTrackColor = RoyalChampagneGold,
                uncheckedThumbColor = RoyalTextSecondary,
                uncheckedTrackColor = RoyalProfileBg
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
fun HelpCentreSubScreen(
    currentLanguage: AppLanguage,
    onOpenExperts: () -> Unit,
    onOpenGrievanceRedressal: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val config by AppConfigManager.configState.collectAsState()

    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_help_centre", currentLanguage),
        subtitle = L10n.t("prof_menu_help_centre_sub", currentLanguage),
        onBack = onBack
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.SupportAgent, contentDescription = null, tint = RoyalChampagneGold)
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "সরাসরি কৃষক সহায়তা"
                            AppLanguage.HINDI -> "प्रत्यक्ष किसान सहायता"
                            AppLanguage.ENGLISH -> "Direct Farmer Support"
                        },
                        color = RoyalWarmWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                Text(
                    text = config.getSupportHours(currentLanguage),
                    color = RoyalTextSecondary,
                    fontSize = 12.5.sp
                )
                Button(
                    onClick = {
                        val num = config.supportPhone.ifBlank { "18001801551" }.filter { it.isDigit() || it == '+' }
                        safeStartActivity(
                            context,
                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")),
                            "Unable to open phone dialer"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    border = BorderStroke(1.dp, RoyalChampagneGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, tint = RoyalChampagneGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${config.getSupportPhone(currentLanguage)}", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenExperts,
                    border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSoftGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(L10n.t("card_expert_title", currentLanguage), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenGrievanceRedressal,
                    border = BorderStroke(1.dp, RoyalBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalWarmWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "অভিযোগ ও লিগ্যাল সেন্টার (FAQ / SLA)"
                            AppLanguage.HINDI -> "शिकायत एवं कानूनी केंद्र"
                            AppLanguage.ENGLISH -> "Grievance & Legal Centre"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun ReportProblemSubScreen(
    currentLanguage: AppLanguage,
    userId: String,
    farmerName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val trustRepo = remember { TrustAndSafetyRepository(context) }
    val scope = rememberCoroutineScope()
    var subject by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_report_problem", currentLanguage),
        subtitle = L10n.t("prof_menu_report_problem_sub", currentLanguage),
        onBack = onBack
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.ReportProblem, contentDescription = null, tint = RoyalChampagneGold)
                    Text(
                        text = L10n.t("prof_menu_report_problem", currentLanguage),
                        color = RoyalWarmWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; errorMessage = null },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "সমস্যার বিষয়"
                                AppLanguage.HINDI -> "समस्या का विषय"
                                AppLanguage.ENGLISH -> "Issue Subject"
                            }
                        )
                    },
                    colors = royalOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("report_problem_subject_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it; errorMessage = null },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "বিস্তারিত বিবরণ লিখুন"
                                AppLanguage.HINDI -> "विस्तृत विवरण लिखें"
                                AppLanguage.ENGLISH -> "Describe the issue"
                            }
                        )
                    },
                    colors = royalOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("report_problem_details_input"),
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp)
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage ?: "",
                        color = Color(0xFFFCA5A5),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("report_problem_error_text")
                    )
                }
                if (submitted) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "✓ আপনার অভিযোগ সফলভাবে নথিভুক্ত হয়েছে।"
                            AppLanguage.HINDI -> "✓ आपकी शिकायत सफलतापूर्वक दर्ज हो गई है।"
                            AppLanguage.ENGLISH -> "✓ Your report has been submitted and logged."
                        },
                        color = Color(0xFFA7F3D0),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("report_problem_success_text")
                    )
                }
                Button(
                    onClick = {
                        errorMessage = null
                        submitted = false
                        if (subject.trim().length < 4 || details.trim().length < 8) {
                            val msg = when (currentLanguage) {
                                AppLanguage.BENGALI -> "অনুগ্রহ করে বিষয় (কমপক্ষে ৪ অক্ষর) ও বিস্তারিত (কমপক্ষে ৮ অক্ষর) লিখুন।"
                                AppLanguage.HINDI -> "कृपया विषय (कम से कम 4 अक्षर) और विवरण (कम से कम 8 अक्षर) लिखें।"
                                AppLanguage.ENGLISH -> "Please enter a subject (min 4 chars) and details (min 8 chars)."
                            }
                            errorMessage = msg
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        scope.launch {
                            val result = trustRepo.submitGrievanceTicket(
                                userId = userId,
                                userName = farmerName.ifBlank { "Farmer" },
                                category = "APP_ISSUE_OR_DISPUTE",
                                subject = subject.trim(),
                                description = details.trim(),
                                relatedEntityId = userId
                            )
                            if (result.isSuccess) {
                                submitted = true
                                subject = ""
                                details = ""
                            } else {
                                errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Failed to submit report"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    border = BorderStroke(1.dp, RoyalChampagneGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("report_problem_submit_btn")
                ) {
                    Text(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "রিপোর্ট জমা দিন"
                            AppLanguage.HINDI -> "रिपोर्ट जमा करें"
                            AppLanguage.ENGLISH -> "Submit Report"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun AboutAppSubScreen(
    currentLanguage: AppLanguage,
    onOpenFullAboutScreen: () -> Unit,
    onBack: () -> Unit
) {
    val config by AppConfigManager.configState.collectAsState()
    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_about", currentLanguage),
        subtitle = config.currentVersion,
        onBack = onBack
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_krishak_sathi_logo),
                        contentDescription = config.appName,
                        modifier = Modifier.size(50.dp).clip(CircleShape)
                    )
                    Column {
                        Text(config.appName, color = RoyalWarmWhite, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text(config.getSubtitle(currentLanguage), color = RoyalSoftGold, fontSize = 12.sp)
                    }
                }
                Text(config.getDescription(currentLanguage), color = RoyalTextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                Text(
                    text = L10n.t("govt_hub_independent_disclaimer", currentLanguage),
                    color = RoyalSoftGold,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Button(
                    onClick = onOpenFullAboutScreen,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    border = BorderStroke(1.dp, RoyalChampagneGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(L10n.t("prof_menu_about", currentLanguage), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
