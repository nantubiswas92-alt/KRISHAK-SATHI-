package com.example.ui.expert

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datasource.ExpertTranslations
import com.example.data.local.entity.ExpertArticleEntity
import com.example.data.local.entity.ExpertCategories
import com.example.data.local.entity.ExpertEntity
import com.example.data.local.entity.ExpertReviewEntity
import com.example.data.local.entity.ExpertVerificationTier
import com.example.data.model.AppLanguage
import com.example.data.model.ExpertAdviceSafetyHelper
import com.example.ui.theme.EarthCardBorder
import com.example.ui.theme.EarthInkPrimary
import com.example.ui.theme.EarthInkSecondary
import com.example.ui.theme.EarthSurfaceWhite
import com.example.ui.theme.EarthTrustBadgeBg
import com.example.ui.theme.EarthTrustBadgeText
import com.example.ui.theme.EarthWarnInk
import com.example.ui.theme.EarthWarnSurface
import com.example.ui.theme.LivingEarthChampagneGold
import com.example.ui.theme.RoyalGreenEmerald

/**
 * Complete Expert Profile Bottom Sheet (Phases 4 & 5):
 * Renders ONLY populated real fields. Public institutional profiles display their source
 * reference, verification date, official portal URL (if available), and honest notice
 * rather than fabricated photos, fees, personal phones, or fake schedules.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpertProfileSheet(
    expert: ExpertEntity,
    reviews: List<ExpertReviewEntity>,
    relatedArticles: List<ExpertArticleEntity>,
    currentLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onAskQuestion: () -> Unit,
    onBookConsultation: () -> Unit,
    onStartChat: () -> Unit,
    onRequestCallback: () -> Unit,
    onViewArticles: () -> Unit,
    onSubmitReview: (rating: Int, crop: String, comment: String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isPlatformVerified = expert.verificationTier == ExpertVerificationTier.VERIFIED_PLATFORM_EXPERT && expert.isVerified
    val isInstitutional = expert.verificationTier == ExpertVerificationTier.INSTITUTIONAL_DIRECTORY
    val canInAppConsult = isPlatformVerified && expert.inAppConsultationEnabled

    var showReviewForm by remember { mutableStateOf(false) }
    var reviewStars by remember { mutableIntStateOf(5) }
    var reviewCrop by remember { mutableStateOf("") }
    var reviewComment by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EarthSurfaceWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .testTag("expert_profile_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isPlatformVerified) EarthTrustBadgeBg else EarthWarnSurface,
                        border = BorderStroke(1.dp, if (isPlatformVerified) RoyalGreenEmerald else LivingEarthChampagneGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlatformVerified) Icons.Default.Verified else Icons.Default.AccountBalance,
                                contentDescription = null,
                                tint = if (isPlatformVerified) EarthTrustBadgeText else EarthWarnInk,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = ExpertVerificationTier.getLabel(expert.verificationTier, currentLanguage),
                                color = if (isPlatformVerified) EarthTrustBadgeText else EarthWarnInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${expert.photoAvatar} ${ExpertTranslations.getDisplayName(expert, currentLanguage)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = EarthInkPrimary
                    )
                    if (expert.designation.isNotBlank()) {
                        Text(
                            text = ExpertTranslations.getDisplayDesignation(expert, currentLanguage),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = RoyalGreenEmerald
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = EarthInkSecondary)
                }
            }

            if (isInstitutional) {
                Surface(
                    color = EarthWarnSurface,
                    border = BorderStroke(1.dp, LivingEarthChampagneGold),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ExpertAdviceSafetyHelper.getInstitutionalDirectoryNotice(currentLanguage),
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = EarthWarnInk,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            val notAvailable = ExpertTranslations.getNotAvailableLabel(currentLanguage)
            ProfileDetailLine(
                label = when (currentLanguage) {
                    AppLanguage.BENGALI -> "বিশেষজ্ঞ বিভাগ"
                    AppLanguage.HINDI -> "विशेषज्ञ श्रेणी"
                    AppLanguage.ENGLISH -> "Specialization"
                },
                value = ExpertCategories.findDisplayName(expert.category, currentLanguage)
            )
            ProfileDetailLine(
                label = when (currentLanguage) {
                    AppLanguage.BENGALI -> "শিক্ষাগত যোগ্যতা"
                    AppLanguage.HINDI -> "योग्यता"
                    AppLanguage.ENGLISH -> "Qualifications"
                },
                value = expert.qualification.ifBlank { notAvailable }
            )
            ProfileDetailLine(
                label = when (currentLanguage) {
                    AppLanguage.BENGALI -> "প্রতিষ্ঠান"
                    AppLanguage.HINDI -> "संस्थान"
                    AppLanguage.ENGLISH -> "Institution"
                },
                value = if (expert.institution.isNotBlank()) {
                    ExpertTranslations.getDisplayInstitution(expert, currentLanguage)
                } else {
                    notAvailable
                }
            )
            ProfileDetailLine(
                label = when (currentLanguage) {
                    AppLanguage.BENGALI -> "অভিজ্ঞতা"
                    AppLanguage.HINDI -> "अनुभव"
                    AppLanguage.ENGLISH -> "Experience"
                },
                value = if (expert.yearsExperience > 0) "${expert.yearsExperience}+ years" else notAvailable
            )
            if (expert.supportedCrops.isNotBlank()) {
                ProfileDetailLine(
                    label = when (currentLanguage) {
                        AppLanguage.BENGALI -> "ফসলসমূহ"
                        AppLanguage.HINDI -> "फसलें"
                        AppLanguage.ENGLISH -> "Crops Covered"
                    },
                    value = ExpertTranslations.getDisplayCrops(expert, currentLanguage)
                )
            }
            if (expert.specializedProblems.isNotBlank()) {
                ProfileDetailLine(
                    label = when (currentLanguage) {
                        AppLanguage.BENGALI -> "সমাধানযোগ্য সমস্যা"
                        AppLanguage.HINDI -> "समस्या क्षेत्र"
                        AppLanguage.ENGLISH -> "Problems Handled"
                    },
                    value = ExpertTranslations.getDisplayProblems(expert, currentLanguage)
                )
            }
            if (expert.languages.isNotBlank()) {
                ProfileDetailLine(
                    label = when (currentLanguage) {
                        AppLanguage.BENGALI -> "ভাষা"
                        AppLanguage.HINDI -> "भाषाएं"
                        AppLanguage.ENGLISH -> "Languages"
                    },
                    value = ExpertTranslations.getDisplayLanguages(expert, currentLanguage)
                )
            }
            if (expert.districtsServed.isNotBlank()) {
                ProfileDetailLine(
                    label = when (currentLanguage) {
                        AppLanguage.BENGALI -> "জেলা ও অঞ্চল"
                        AppLanguage.HINDI -> "जिले व क्षेत्र"
                        AppLanguage.ENGLISH -> "Districts / Region"
                    },
                    value = "${ExpertTranslations.getDisplayDistricts(expert, currentLanguage)} (${expert.regionState})"
                )
            }
            ProfileDetailLine(
                label = when (currentLanguage) {
                    AppLanguage.BENGALI -> "পরামর্শ ফি"
                    AppLanguage.HINDI -> "परामर्श शुल्क"
                    AppLanguage.ENGLISH -> "Consultation Fee"
                },
                value = ExpertTranslations.getDisplayFee(expert.consultationFee, currentLanguage)
            )
            ProfileDetailLine(
                label = when (currentLanguage) {
                    AppLanguage.BENGALI -> "উপলব্ধ সময়সূচী"
                    AppLanguage.HINDI -> "उपलब्ध समय"
                    AppLanguage.ENGLISH -> "Consultation Schedule"
                },
                value = expert.consultationHours.ifBlank { notAvailable }
            )
            ProfileDetailLine(
                label = when (currentLanguage) {
                    AppLanguage.BENGALI -> "অফিসিয়াল যোগাযোগ ফোন"
                    AppLanguage.HINDI -> "आधिकारिक संपर्क फोन"
                    AppLanguage.ENGLISH -> "Official Contact Phone"
                },
                value = expert.phone.ifBlank { notAvailable }
            )
            ProfileDetailLine(
                label = when (currentLanguage) {
                    AppLanguage.BENGALI -> "অফিসিয়াল ইমেইল"
                    AppLanguage.HINDI -> "आधिकारिक ईमेल"
                    AppLanguage.ENGLISH -> "Official Email"
                },
                value = expert.email.ifBlank { notAvailable }
            )
            ProfileDetailLine(
                label = when (currentLanguage) {
                    AppLanguage.BENGALI -> "প্রোফাইল ছবি যাচাই অবস্থা"
                    AppLanguage.HINDI -> "प्रोफ़ाइल फ़ोटो स्थिति"
                    AppLanguage.ENGLISH -> "Verified Profile Photo"
                },
                value = if (expert.photoAvatar.startsWith("http", ignoreCase = true) || expert.photoAvatar.startsWith("content:", ignoreCase = true)) {
                    expert.photoAvatar
                } else {
                    notAvailable
                }
            )
            if (expert.bio.isNotBlank()) {
                Text(
                    text = expert.bio,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = EarthInkSecondary
                )
            }
            ProfileDetailLine(
                label = when (currentLanguage) {
                    AppLanguage.BENGALI -> "যাচাইকরণ উৎস ও তারিখ"
                    AppLanguage.HINDI -> "सत्यापन स्रोत व तिथि"
                    AppLanguage.ENGLISH -> "Verification Source & Date"
                },
                value = if (expert.verificationSource.isNotBlank()) {
                    "${expert.verificationSource}${if (expert.lastVerifiedDate.isNotBlank()) " (${expert.lastVerifiedDate})" else ""}"
                } else {
                    notAvailable
                }
            )

            // Action Buttons
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canInAppConsult) {
                    Button(
                        onClick = onBookConsultation,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "বুক করুন"
                                AppLanguage.HINDI -> "बुक करें"
                                AppLanguage.ENGLISH -> "Book Consultation"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(
                        onClick = onStartChat,
                        border = BorderStroke(1.dp, LivingEarthChampagneGold),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = EarthInkPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "চ্যাট"
                                AppLanguage.HINDI -> "चैट"
                                AppLanguage.ENGLISH -> "Text Chat"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = EarthInkPrimary
                        )
                    }
                    OutlinedButton(
                        onClick = onRequestCallback,
                        border = BorderStroke(1.dp, EarthCardBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PhoneCallback, contentDescription = null, tint = RoyalGreenEmerald, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "কলব্যাক"
                                AppLanguage.HINDI -> "कॉलबैक"
                                AppLanguage.ENGLISH -> "Request Callback"
                            },
                            fontSize = 12.sp,
                            color = EarthInkPrimary
                        )
                    }
                } else {
                    if (expert.officialPortalUrl.isNotBlank()) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(expert.officialPortalUrl)))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "অফিসিয়াল পোর্টাল দেখুন"
                                    AppLanguage.HINDI -> "आधिकारिक पोर्टल खोलें"
                                    AppLanguage.ENGLISH -> "Visit Official Portal"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    if (expert.phone.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${expert.phone.filter { it.isDigit() || it == '+' }}")))
                                }
                            },
                            border = BorderStroke(1.dp, RoyalGreenEmerald),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = RoyalGreenEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(expert.phone, color = RoyalGreenEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                OutlinedButton(
                    onClick = onAskQuestion,
                    border = BorderStroke(1.dp, RoyalGreenEmerald),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.QuestionAnswer, contentDescription = null, tint = RoyalGreenEmerald, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "প্রশ্ন পাঠান"
                            AppLanguage.HINDI -> "प्रश्न पूछें"
                            AppLanguage.ENGLISH -> "Ask Question"
                        },
                        color = RoyalGreenEmerald,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                if (relatedArticles.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onViewArticles,
                        border = BorderStroke(1.dp, EarthCardBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Article, contentDescription = null, tint = EarthInkSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "নির্দেশিকা (${relatedArticles.size})"
                                AppLanguage.HINDI -> "लेख (${relatedArticles.size})"
                                AppLanguage.ENGLISH -> "Guides (${relatedArticles.size})"
                            },
                            color = EarthInkPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            HorizontalDivider(color = EarthCardBorder)

            // Real Farmer Reviews & Feedback
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "কৃষক মতামত (${reviews.size})"
                        AppLanguage.HINDI -> "किसान समीक्षाएं (${reviews.size})"
                        AppLanguage.ENGLISH -> "Farmer Feedback (${reviews.size})"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = EarthInkPrimary
                )
                OutlinedButton(
                    onClick = { showReviewForm = !showReviewForm },
                    border = BorderStroke(1.dp, EarthCardBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("profile_add_review_toggle_btn")
                ) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "মতামত লিখুন"
                            AppLanguage.HINDI -> "समीक्षा लिखें"
                            AppLanguage.ENGLISH -> "Write Review"
                        },
                        fontSize = 11.5.sp,
                        color = RoyalGreenEmerald,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (showReviewForm) {
                Surface(
                    color = Color(0xFFF6FAF7),
                    border = BorderStroke(1.dp, EarthCardBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            (1..5).forEach { s ->
                                IconButton(
                                    onClick = { reviewStars = s },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "$s stars",
                                        tint = if (s <= reviewStars) Color(0xFFD97706) else EarthCardBorder
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = reviewCrop,
                            onValueChange = { reviewCrop = it },
                            label = {
                                Text(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "ফসল (ঐচ্ছিক)"
                                        AppLanguage.HINDI -> "फसल (वैकल्पिक)"
                                        AppLanguage.ENGLISH -> "Crop (Optional)"
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = reviewComment,
                            onValueChange = { reviewComment = it },
                            label = {
                                Text(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "আপনার অভিজ্ঞতা লিখুন"
                                        AppLanguage.HINDI -> "अपना अनुभव लिखें"
                                        AppLanguage.ENGLISH -> "Share your experience"
                                    }
                                )
                            },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("profile_review_input")
                        )
                        Button(
                            onClick = {
                                if (reviewComment.trim().length >= 3) {
                                    onSubmitReview(reviewStars, reviewCrop.trim(), reviewComment.trim())
                                    reviewComment = ""
                                    reviewCrop = ""
                                    showReviewForm = false
                                }
                            },
                            enabled = reviewComment.trim().length >= 3,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_submit_review_btn")
                        ) {
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "মতামত জমা দিন"
                                    AppLanguage.HINDI -> "समीक्षा जमा करें"
                                    AppLanguage.ENGLISH -> "Submit Review"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (reviews.isEmpty()) {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "এখনো কোনো কৃষক মতামত জমা হয়নি।"
                        AppLanguage.HINDI -> "अभी तक कोई किसान समीक्षा दर्ज नहीं की गई है।"
                        AppLanguage.ENGLISH -> "No farmer reviews submitted yet."
                    },
                    fontSize = 12.sp,
                    color = EarthInkSecondary
                )
            } else {
                reviews.take(5).forEach { rev ->
                    Surface(
                        color = Color(0xFFF9FBF9),
                        border = BorderStroke(1.dp, EarthCardBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(rev.farmerName, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = EarthInkPrimary)
                                Text("★".repeat(rev.rating.coerceIn(1, 5)), fontSize = 11.sp, color = Color(0xFFB45309))
                            }
                            if (rev.crop.isNotBlank()) {
                                Text(rev.crop, fontSize = 11.sp, color = RoyalGreenEmerald, fontWeight = FontWeight.SemiBold)
                            }
                            Text(rev.reviewText, fontSize = 12.sp, color = EarthInkSecondary, lineHeight = 17.sp)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProfileDetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = RoyalGreenEmerald
        )
        Text(
            text = value,
            fontSize = 12.5.sp,
            color = EarthInkPrimary,
            lineHeight = 18.sp
        )
    }
}
