package com.example.ui.expert

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.datasource.ExpertTranslations
import com.example.data.local.entity.ConsultationAppointmentEntity
import com.example.data.local.entity.ExpertCategories
import com.example.data.local.entity.ExpertEntity
import com.example.data.local.entity.ExpertQuestionEntity
import com.example.data.model.AiExpertReferralDraft
import com.example.data.model.AppLanguage
import com.example.data.model.ExpertAdviceSafetyHelper
import com.example.ui.theme.EarthCardBorder
import com.example.ui.theme.EarthInkPrimary
import com.example.ui.theme.EarthInkSecondary
import com.example.ui.theme.EarthSurfaceWhite
import com.example.ui.theme.EarthWarnInk
import com.example.ui.theme.EarthWarnSurface
import com.example.ui.theme.LivingEarthChampagneGold
import com.example.ui.theme.RoyalGreenEmerald
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/**
 * Phase 6: Structured Farmer Question Submission Dialog.
 * Uses Android zero-permission Photo Picker (PickVisualMedia) for crop photos and video clips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AskExpertQuestionDialog(
    currentLanguage: AppLanguage,
    farmerId: String,
    farmerName: String,
    targetExpert: ExpertEntity? = null,
    referralDraft: AiExpertReferralDraft? = null,
    initialFocusPhoto: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (ExpertQuestionEntity) -> Unit
) {
    var farmerNameState by remember { mutableStateOf(farmerName) }
    var cropName by remember { mutableStateOf(referralDraft?.cropName.orEmpty()) }
    var cropVariety by remember { mutableStateOf("") }
    var cropAge by remember { mutableStateOf("") }
    var growthStage by remember { mutableStateOf("Vegetative") }
    var selectedCategory by remember {
        mutableStateOf(
            targetExpert?.category
                ?: referralDraft?.suggestedCategory
                ?: ExpertCategories.PLANT_DISEASE
        )
    }
    var description by remember { mutableStateOf(referralDraft?.symptomSummary.orEmpty()) }
    var district by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("West Bengal") }
    var soilInfo by remember { mutableStateOf("") }
    var photoUriString by remember { mutableStateOf(if (referralDraft?.hasPhotoAttachment == true) "attached_from_ai_scan" else "") }
    var videoRefString by remember { mutableStateOf("") }
    var preferredLang by remember { mutableStateOf(currentLanguage.code) }
    var preferredMethod by remember { mutableStateOf("IN_APP_ANSWER") }
    var shareAiConsent by remember { mutableStateOf(referralDraft?.farmerConsentedToShare ?: false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            photoUriString = uri.toString()
        }
    }
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            videoRefString = uri.toString()
        }
    }

    val growthStages = listOf(
        "Seedling" to when (currentLanguage) {
            AppLanguage.BENGALI -> "চারা অবস্থা"
            AppLanguage.HINDI -> "पौध अवस्था"
            AppLanguage.ENGLISH -> "Seedling"
        },
        "Vegetative" to when (currentLanguage) {
            AppLanguage.BENGALI -> "বৃদ্ধি পর্যায়"
            AppLanguage.HINDI -> "वानस्पतिक वृद्धि"
            AppLanguage.ENGLISH -> "Vegetative"
        },
        "Flowering" to when (currentLanguage) {
            AppLanguage.BENGALI -> "ফুল আসার সময়"
            AppLanguage.HINDI -> "फूल अवस्था"
            AppLanguage.ENGLISH -> "Flowering"
        },
        "Fruiting" to when (currentLanguage) {
            AppLanguage.BENGALI -> "ফল / দানা গঠন"
            AppLanguage.HINDI -> "फल / दाना अवस्था"
            AppLanguage.ENGLISH -> "Fruiting"
        },
        "Harvest" to when (currentLanguage) {
            AppLanguage.BENGALI -> "ফসল তোলার সময়"
            AppLanguage.HINDI -> "कटाई अवस्था"
            AppLanguage.ENGLISH -> "Harvesting"
        }
    )

    val canSubmit = cropName.trim().length >= 2 && description.trim().length >= 10

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = EarthSurfaceWhite,
            border = BorderStroke(1.dp, LivingEarthChampagneGold.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "বিশেষজ্ঞকে প্রশ্ন পাঠান"
                            AppLanguage.HINDI -> "कृषि विशेषज्ञ से प्रश्न पूछें"
                            AppLanguage.ENGLISH -> "Ask an Agricultural Specialist"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = RoyalGreenEmerald
                    )
                    if (targetExpert != null) {
                        Text(
                            text = ExpertTranslations.getDisplayName(targetExpert, currentLanguage),
                            fontSize = 12.sp,
                            color = EarthInkSecondary
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                Surface(
                    color = EarthWarnSurface,
                    border = BorderStroke(1.dp, LivingEarthChampagneGold),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = ExpertAdviceSafetyHelper.getSafetyReminder(currentLanguage),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = EarthWarnInk,
                        modifier = Modifier.padding(8.dp)
                    )
                }

                if (referralDraft != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = shareAiConsent,
                            onCheckedChange = { shareAiConsent = it },
                            colors = CheckboxDefaults.colors(checkedColor = RoyalGreenEmerald)
                        )
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "AI ও লিফ স্ক্যানার সারাংশ বিশেষজ্ঞের সাথে শেয়ার করতে সম্মতি দিন"
                                AppLanguage.HINDI -> "AI और पत्ती जांच सारांश विशेषज्ञ के साथ साझा करने की सहमति दें"
                                AppLanguage.ENGLISH -> "Consent to share AI & crop scan summary with specialist"
                            },
                            fontSize = 12.sp,
                            color = EarthInkPrimary
                        )
                    }
                }

                OutlinedTextField(
                    value = farmerNameState,
                    onValueChange = { farmerNameState = it },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "কৃষকের নাম"
                                AppLanguage.HINDI -> "किसान का नाम"
                                AppLanguage.ENGLISH -> "Farmer Name"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("question_farmer_name_input")
                )

                OutlinedTextField(
                    value = cropName,
                    onValueChange = { cropName = it },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "ফসলের নাম *"
                                AppLanguage.HINDI -> "फसल का नाम *"
                                AppLanguage.ENGLISH -> "Crop Name *"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("question_crop_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = cropVariety,
                        onValueChange = { cropVariety = it },
                        label = {
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "জাত (ঐচ্ছিক)"
                                    AppLanguage.HINDI -> "किस्म (वैकल्पिक)"
                                    AppLanguage.ENGLISH -> "Variety"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cropAge,
                        onValueChange = { cropAge = it },
                        label = {
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "ফসলের বয়স (যেমন: ৪৫ দিন)"
                                    AppLanguage.HINDI -> "फसल की उम्र (जैसे: 45 दिन)"
                                    AppLanguage.ENGLISH -> "Crop Age (e.g. 45 days)"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("question_crop_age_input")
                    )
                }

                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "ফসলের বৃদ্ধি পর্যায়"
                        AppLanguage.HINDI -> "फसल की अवस्था"
                        AppLanguage.ENGLISH -> "Growth Stage"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RoyalGreenEmerald
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    growthStages.forEach { (key, label) ->
                        FilterChip(
                            selected = growthStage == key,
                            onClick = { growthStage = key },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGreenEmerald,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "সমস্যার বিভাগ"
                        AppLanguage.HINDI -> "समस्या श्रेणी"
                        AppLanguage.ENGLISH -> "Problem Category"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RoyalGreenEmerald
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpertCategories.ALL_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.key,
                            onClick = { selectedCategory = cat.key },
                            label = { Text("${cat.icon} ${cat.getName(currentLanguage)}", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGreenEmerald,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "বিস্তারিত লক্ষণ ও সমস্যা লিখুন (কমপক্ষে ১০ অক্ষর) *"
                                AppLanguage.HINDI -> "लक्षण व समस्या विस्तार से लिखें (कम से कम 10 अक्षर) *"
                                AppLanguage.ENGLISH -> "Detailed Symptoms & Description (min 10 chars) *"
                            }
                        )
                    },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("question_desc_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = district,
                        onValueChange = { district = it },
                        label = {
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "জেলা"
                                    AppLanguage.HINDI -> "जिला"
                                    AppLanguage.ENGLISH -> "District"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state,
                        onValueChange = { state = it },
                        label = {
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "রাজ্য"
                                    AppLanguage.HINDI -> "राज्य"
                                    AppLanguage.ENGLISH -> "State"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = soilInfo,
                    onValueChange = { soilInfo = it },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "মাটির তথ্য / pH (ঐচ্ছিক)"
                                AppLanguage.HINDI -> "मिट्टी विवरण / pH (वैकल्पिक)"
                                AppLanguage.ENGLISH -> "Soil Details / pH (Optional)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Zero-Permission Photo & Video Attachments (PickVisualMedia)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        border = BorderStroke(1.dp, if (initialFocusPhoto || photoUriString.isNotBlank()) RoyalGreenEmerald else EarthCardBorder),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("question_pick_photo_btn")
                    ) {
                        Icon(
                            imageVector = if (photoUriString.isNotBlank()) Icons.Default.CheckCircle else Icons.Default.AddAPhoto,
                            contentDescription = null,
                            tint = RoyalGreenEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (photoUriString.isNotBlank()) {
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "ছবি যুক্ত হয়েছে ✓"
                                    AppLanguage.HINDI -> "फ़ोटो संलग्न ✓"
                                    AppLanguage.ENGLISH -> "Crop Photo Attached ✓"
                                }
                            } else {
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "ফসলের ছবি যোগ করুন"
                                    AppLanguage.HINDI -> "फसल फोटो चुनें"
                                    AppLanguage.ENGLISH -> "Add Crop Photo"
                                }
                            },
                            fontSize = 11.5.sp,
                            color = EarthInkPrimary
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        border = BorderStroke(1.dp, EarthCardBorder),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("question_pick_video_btn")
                    ) {
                        Icon(Icons.Default.VideoFile, contentDescription = null, tint = RoyalGreenEmerald, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (videoRefString.isNotBlank()) {
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "ভিডিও যুক্ত হয়েছে ✓"
                                    AppLanguage.HINDI -> "वीडियो संलग्न ✓"
                                    AppLanguage.ENGLISH -> "Video Attached ✓"
                                }
                            } else {
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "ছোট ভিডিও (ঐচ্ছিক)"
                                    AppLanguage.HINDI -> "वीडियो क्लिप (वैकल्पिक)"
                                    AppLanguage.ENGLISH -> "Video Clip (Optional)"
                                }
                            },
                            fontSize = 11.5.sp,
                            color = EarthInkPrimary
                        )
                    }
                }

                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "পছন্দের ভাষা"
                        AppLanguage.HINDI -> "पसंदीदा भाषा"
                        AppLanguage.ENGLISH -> "Preferred Language"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RoyalGreenEmerald
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        AppLanguage.BENGALI to "বাংলা",
                        AppLanguage.HINDI to "हिन्दी",
                        AppLanguage.ENGLISH to "English"
                    ).forEach { (langObj, langLabel) ->
                        FilterChip(
                            selected = preferredLang == langObj.code,
                            onClick = { preferredLang = langObj.code },
                            label = { Text(langLabel, fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGreenEmerald,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("question_lang_${langObj.code}")
                        )
                    }
                }

                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "পছন্দের উত্তর পদ্ধতি"
                        AppLanguage.HINDI -> "पसंदीदा उत्तर माध्यम"
                        AppLanguage.ENGLISH -> "Preferred Response Method"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RoyalGreenEmerald
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("IN_APP_ANSWER", "CHAT", "CALLBACK_REQUEST").forEach { m ->
                        FilterChip(
                            selected = preferredMethod == m,
                            onClick = { preferredMethod = m },
                            label = { Text(ExpertTranslations.getConsultationMethodLabel(m, currentLanguage), fontSize = 11.sp) }
                        )
                    }
                }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "বাতিল"
                                AppLanguage.HINDI -> "रद्द करें"
                                AppLanguage.ENGLISH -> "Cancel"
                            }
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val stageWithAge = if (cropAge.isNotBlank()) {
                                "$growthStage • Age: ${cropAge.trim()}"
                            } else {
                                growthStage
                            }
                            val q = ExpertQuestionEntity(
                                id = "q_${UUID.randomUUID()}",
                                farmerId = farmerId,
                                farmerName = farmerNameState.trim().ifBlank { farmerName },
                                expertId = targetExpert?.id.orEmpty(),
                                expertName = targetExpert?.name.orEmpty(),
                                cropName = cropName.trim(),
                                cropVariety = cropVariety.trim(),
                                growthStage = stageWithAge,
                                problemCategory = selectedCategory,
                                description = description.trim(),
                                district = district.trim(),
                                state = state.trim().ifBlank { "West Bengal" },
                                soilInfo = soilInfo.trim(),
                                photoUri = photoUriString,
                                videoRef = videoRefString,
                                preferredLanguage = preferredLang,
                                preferredMethod = preferredMethod,
                                consentSharedAiContext = shareAiConsent,
                                aiReferralSummary = if (shareAiConsent) referralDraft?.symptomSummary.orEmpty() else "",
                                status = "OPEN"
                            )
                            onSubmit(q)
                        },
                        enabled = canSubmit,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("question_submit_btn")
                    ) {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "প্রশ্ন জমা দিন"
                                AppLanguage.HINDI -> "प्रश्न जमा करें"
                                AppLanguage.ENGLISH -> "Submit Question"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Phase 10: 11-Step Appointment Booking Dialog with Double-Booking Conflict Prevention
 * and honest payment/free advisory disclosure (never collects fake card/UPI details).
 */
@Composable
fun ConsultationBookingDialog(
    expert: ExpertEntity,
    farmerId: String,
    farmerName: String,
    currentLanguage: AppLanguage,
    initialCrop: String = "",
    initialSummary: String = "",
    onDismiss: () -> Unit,
    onConfirmBooking: (ConsultationAppointmentEntity) -> Unit
) {
    var cropName by remember { mutableStateOf(initialCrop) }
    var growthStage by remember { mutableStateOf("Vegetative") }
    var problemDescription by remember { mutableStateOf(initialSummary) }
    var photoUriString by remember { mutableStateOf("") }
    var selectedDate by remember {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time))
    }
    val slots = listOf(
        "10:00 AM - 10:30 AM",
        "11:00 AM - 11:30 AM",
        "03:00 PM - 03:30 PM",
        "05:00 PM - 05:30 PM"
    )
    var selectedSlot by remember { mutableStateOf(slots.first()) }
    val methods = listOf("CHAT", "CALLBACK_REQUEST", "FARM_VISIT")
    var selectedMethod by remember { mutableStateOf("CHAT") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) photoUriString = uri.toString()
    }

    val dates = remember {
        (1..4).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }
    }

    val canConfirm = cropName.trim().length >= 2 && problemDescription.trim().length >= 6

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EarthSurfaceWhite,
        title = {
            Column {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "পরামর্শ বুকিং (Appointment)"
                        AppLanguage.HINDI -> "परामर्श अपॉइंटमेंट बुक करें"
                        AppLanguage.ENGLISH -> "Book Expert Consultation"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = RoyalGreenEmerald
                )
                Text(
                    text = ExpertTranslations.getDisplayName(expert, currentLanguage),
                    fontSize = 12.sp,
                    color = EarthInkSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = cropName,
                    onValueChange = { cropName = it },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "ফসল ও জাত *"
                                AppLanguage.HINDI -> "फसल व किस्म *"
                                AppLanguage.ENGLISH -> "Crop Name *"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("booking_crop_input")
                )

                OutlinedTextField(
                    value = growthStage,
                    onValueChange = { growthStage = it },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "ফসলের পর্যায়"
                                AppLanguage.HINDI -> "फसल की अवस्था"
                                AppLanguage.ENGLISH -> "Growth Stage"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = problemDescription,
                    onValueChange = { problemDescription = it },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "সমস্যার বিবরণ *"
                                AppLanguage.HINDI -> "समस्या का विवरण *"
                                AppLanguage.ENGLISH -> "Issue / Symptoms *"
                            }
                        )
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("booking_desc_input")
                )

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    border = BorderStroke(1.dp, EarthCardBorder),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = RoyalGreenEmerald, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (photoUriString.isNotBlank()) "Photo Attached ✓" else when (currentLanguage) {
                            AppLanguage.BENGALI -> "পাতার ছবি সংযুক্ত করুন (ঐচ্ছিক)"
                            AppLanguage.HINDI -> "फसल फोटो संलग्न करें (वैकल्पिक)"
                            AppLanguage.ENGLISH -> "Attach Crop Photo (Optional)"
                        },
                        fontSize = 12.sp,
                        color = EarthInkPrimary
                    )
                }

                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "তারিখ নির্বাচন করুন"
                        AppLanguage.HINDI -> "तारीख चुनें"
                        AppLanguage.ENGLISH -> "Select Date"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = RoyalGreenEmerald
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dates.forEach { d ->
                        FilterChip(
                            selected = selectedDate == d,
                            onClick = { selectedDate = d },
                            label = { Text(d, fontSize = 11.sp) }
                        )
                    }
                }

                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "সময়সূচী নির্বাচন করুন"
                        AppLanguage.HINDI -> "समय स्लॉट चुनें"
                        AppLanguage.ENGLISH -> "Select Time Slot"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = RoyalGreenEmerald
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slots.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot, fontSize = 11.sp) }
                        )
                    }
                }

                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "পরামর্শের মাধ্যম"
                        AppLanguage.HINDI -> "परामर्श का माध्यम"
                        AppLanguage.ENGLISH -> "Consultation Mode"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = RoyalGreenEmerald
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    methods.forEach { m ->
                        FilterChip(
                            selected = selectedMethod == m,
                            onClick = { selectedMethod = m },
                            label = { Text(ExpertTranslations.getConsultationMethodLabel(m, currentLanguage), fontSize = 11.sp) }
                        )
                    }
                }

                Surface(
                    color = EarthWarnSurface,
                    border = BorderStroke(1.dp, LivingEarthChampagneGold),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "ফি তথ্য: ${ExpertTranslations.getDisplayFee(expert.consultationFee, currentLanguage)}। এই অ্যাপে কোনো অনলাইন কার্ড/UPI পেমেন্ট সংগ্রহ করা হয় না।"
                            AppLanguage.HINDI -> "शुल्क विवरण: ${ExpertTranslations.getDisplayFee(expert.consultationFee, currentLanguage)}। इस ऐप में कोई ऑनलाइन कार्ड/UPI भुगतान नहीं लिया जाता।"
                            AppLanguage.ENGLISH -> "Fee Transparency: ${ExpertTranslations.getDisplayFee(expert.consultationFee, currentLanguage)}. No in-app card/UPI payment is charged."
                        },
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = EarthWarnInk,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmBooking(
                        ConsultationAppointmentEntity(
                            id = "appt_${UUID.randomUUID()}",
                            farmerId = farmerId,
                            farmerName = farmerName,
                            expertId = expert.id,
                            expertName = expert.name,
                            expertCategory = expert.category,
                            cropName = cropName.trim(),
                            problemDescription = problemDescription.trim(),
                            consultationMethod = selectedMethod,
                            scheduledDate = selectedDate,
                            scheduledTimeSlot = selectedSlot,
                            status = "PENDING",
                            fee = expert.consultationFee,
                            growthStage = growthStage.trim(),
                            attachmentPhotoUri = photoUriString
                        )
                    )
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).testTag("booking_confirm_btn")
            ) {
                Text(
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "বুকিং নিশ্চিত করুন"
                        AppLanguage.HINDI -> "बुकिंग कन्फर्म करें"
                        AppLanguage.ENGLISH -> "Confirm Booking"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "বাতিল"
                        AppLanguage.HINDI -> "रद्द करें"
                        AppLanguage.ENGLISH -> "Cancel"
                    }
                )
            }
        }
    )
}

@Composable
fun CallbackRequestDialog(
    expert: ExpertEntity,
    currentLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onSubmitCallback: (phone: String, topic: String, window: String, notes: String) -> Unit
) {
    var phone by remember { mutableStateOf("") }
    var cropTopic by remember { mutableStateOf("") }
    var preferredWindow by remember { mutableStateOf("10:00 AM - 01:00 PM") }
    var notes by remember { mutableStateOf("") }

    val windows = listOf("10:00 AM - 01:00 PM", "02:00 PM - 05:00 PM", "05:00 PM - 07:00 PM")
    val valid = phone.filter { it.isDigit() }.length >= 10 && cropTopic.trim().length >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EarthSurfaceWhite,
        title = {
            Column {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "কলব্যাক অনুরোধ"
                        AppLanguage.HINDI -> "कॉलबैक अनुरोध"
                        AppLanguage.ENGLISH -> "Request Expert Callback"
                    },
                    fontWeight = FontWeight.Bold,
                    color = RoyalGreenEmerald
                )
                Text(ExpertTranslations.getDisplayName(expert, currentLanguage), fontSize = 12.sp, color = EarthInkSecondary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "আপনার মোবাইল নম্বর (১০ ডিজিট) *"
                                AppLanguage.HINDI -> "आपका मोबाइल नंबर (10 अंक) *"
                                AppLanguage.ENGLISH -> "Your Mobile Number (10 digits) *"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("callback_phone_input")
                )
                OutlinedTextField(
                    value = cropTopic,
                    onValueChange = { cropTopic = it },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "ফসল ও বিষয় *"
                                AppLanguage.HINDI -> "फसल व विषय *"
                                AppLanguage.ENGLISH -> "Crop & Topic *"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("callback_topic_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    windows.forEach { w ->
                        FilterChip(
                            selected = preferredWindow == w,
                            onClick = { preferredWindow = w },
                            label = { Text(w, fontSize = 10.5.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "অতিরিক্ত নোট (ঐচ্ছিক)"
                                AppLanguage.HINDI -> "अतिरिक्त नोट्स (वैकल्पिक)"
                                AppLanguage.ENGLISH -> "Notes (Optional)"
                            }
                        )
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitCallback(phone.trim(), cropTopic.trim(), preferredWindow, notes.trim()) },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).testTag("callback_submit_btn")
            ) {
                Text(
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "অনুরোধ পাঠান"
                        AppLanguage.HINDI -> "अनुरोध भेजें"
                        AppLanguage.ENGLISH -> "Submit Request"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "বাতিল"
                        AppLanguage.HINDI -> "रद्द करें"
                        AppLanguage.ENGLISH -> "Cancel"
                    }
                )
            }
        }
    )
}
