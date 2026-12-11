package com.example.ui.expert

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datasource.ExpertTranslations
import com.example.data.local.entity.ExpertCategories
import com.example.data.local.entity.ExpertEntity
import com.example.data.local.entity.ExpertVerificationTier
import com.example.data.model.AppLanguage
import com.example.ui.theme.EarthCardBorder
import com.example.ui.theme.EarthInkPrimary
import com.example.ui.theme.EarthInkSecondary
import com.example.ui.theme.EarthSurfaceWhite
import com.example.ui.theme.EarthTrustBadgeBg
import com.example.ui.theme.EarthTrustBadgeText
import com.example.ui.theme.EarthWarnInk
import com.example.ui.theme.EarthWarnSurface
import com.example.ui.theme.LivingEarthChampagneGold
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.royalOutlinedTextFieldColors

enum class ExpertTierFilter {
    ALL,
    VERIFIED_CONSULTATION,
    INSTITUTIONAL_DIRECTORY,
    AVAILABLE_FOR_BOOKING
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpertSearchAndFilterSection(
    currentLanguage: AppLanguage,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: String?,
    onSelectCategory: (String?) -> Unit,
    selectedDistrict: String,
    onSelectDistrict: (String) -> Unit,
    selectedLanguageFilter: String,
    onSelectLanguageFilter: (String) -> Unit,
    tierFilter: ExpertTierFilter,
    onSelectTierFilter: (ExpertTierFilter) -> Unit,
    onOpenGeneralAskQuestion: () -> Unit
) {
    val districtOptions = listOf(
        "",
        "Cooch Behar",
        "Darjeeling",
        "Jalpaiguri",
        "Kalimpong",
        "Alipurduar",
        "Uttar Dinajpur",
        "Dakshin Dinajpur",
        "Malda"
    )
    val languageFilterOptions = listOf(
        "" to when (currentLanguage) {
            AppLanguage.BENGALI -> "সব ভাষা"
            AppLanguage.HINDI -> "सभी भाषाएं"
            AppLanguage.ENGLISH -> "All Languages"
        },
        "বাংলা" to "বাংলা",
        "हिन्दी" to "हिन्दी",
        "English" to "English"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick Primary Ask-a-Question CTA Banner
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
            border = BorderStroke(1.dp, LivingEarthChampagneGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expert_ask_general_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "ফসলের সমস্যা নিয়ে প্রশ্ন পাঠান"
                            AppLanguage.HINDI -> "फसल समस्या के लिए प्रश्न पूछें"
                            AppLanguage.ENGLISH -> "Submit a Crop Advisory Question"
                        },
                        color = LivingEarthChampagneGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "ছবি ও ফসলের বিবরণসহ প্রশ্ন সংরক্ষণ করুন বা যাচাইকৃত বিশেষজ্ঞের কাছে পাঠান"
                            AppLanguage.HINDI -> "फोटो व फसल विवरण के साथ प्रश्न सहेजें या सत्यापित विशेषज्ञ को भेजें"
                            AppLanguage.ENGLISH -> "Attach crop photos & field stage to ask verified specialists or save your record"
                        },
                        color = RoyalTextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
                Button(
                    onClick = onOpenGeneralAskQuestion,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGreenEmerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("expert_ask_general_btn")
                ) {
                    Icon(Icons.Default.QuestionAnswer, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "প্রশ্ন করুন"
                            AppLanguage.HINDI -> "पूछें"
                            AppLanguage.ENGLISH -> "Ask"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RoyalSoftGold) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = RoyalTextSecondary)
                    }
                }
            },
            placeholder = {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "বিশেষজ্ঞ, KVK, UBKV, জেলা বা ফসল খুঁজুন..."
                        AppLanguage.HINDI -> "विशेषज्ञ, KVK, UBKV, जिला या फसल खोजें..."
                        AppLanguage.ENGLISH -> "Search experts, KVK, UBKV, crop or district..."
                    },
                    color = RoyalTextSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            colors = royalOutlinedTextFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expert_search_input")
        )

        // Verification & Availability Tier Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tierLabels = listOf(
                ExpertTierFilter.ALL to when (currentLanguage) {
                    AppLanguage.BENGALI -> "সকল তালিকা"
                    AppLanguage.HINDI -> "सभी सूची"
                    AppLanguage.ENGLISH -> "All Sources"
                },
                ExpertTierFilter.INSTITUTIONAL_DIRECTORY to when (currentLanguage) {
                    AppLanguage.BENGALI -> "ICAR / KVK / UBKV ডিরেক্টরি"
                    AppLanguage.HINDI -> "ICAR / KVK / UBKV निर्देशिका"
                    AppLanguage.ENGLISH -> "ICAR / KVK / UBKV Directory"
                },
                ExpertTierFilter.VERIFIED_CONSULTATION to when (currentLanguage) {
                    AppLanguage.BENGALI -> "যাচাইকৃত ইন-অ্যাপ"
                    AppLanguage.HINDI -> "सत्यापित इन-ऐप"
                    AppLanguage.ENGLISH -> "Verified In-App"
                },
                ExpertTierFilter.AVAILABLE_FOR_BOOKING to when (currentLanguage) {
                    AppLanguage.BENGALI -> "বুকিং সক্রিয়"
                    AppLanguage.HINDI -> "बुकिंग उपलब्ध"
                    AppLanguage.ENGLISH -> "Consultation Active"
                }
            )
            tierLabels.forEach { (filter, label) ->
                val selected = tierFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onSelectTierFilter(filter) },
                    label = { Text(label, fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGreenEmerald,
                        selectedLabelColor = LivingEarthChampagneGold,
                        containerColor = RoyalGreenSecondaryBg,
                        labelColor = RoyalTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = RoyalBorder,
                        selectedBorderColor = RoyalGold
                    ),
                    modifier = Modifier.testTag("expert_tier_filter_${filter.name.lowercase()}")
                )
            }
        }

        // District & Language Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            districtOptions.forEach { dist ->
                val selected = selectedDistrict == dist
                val label = if (dist.isBlank()) {
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "সব জেলা"
                        AppLanguage.HINDI -> "सभी जिले"
                        AppLanguage.ENGLISH -> "All Districts"
                    }
                } else dist
                FilterChip(
                    selected = selected,
                    onClick = { onSelectDistrict(dist) },
                    leadingIcon = if (dist.isNotBlank()) {
                        { Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    } else null,
                    label = { Text(label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGreenCardBg,
                        selectedLabelColor = RoyalSoftGold,
                        containerColor = RoyalGreenSecondaryBg,
                        labelColor = RoyalTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = RoyalBorder,
                        selectedBorderColor = RoyalGold
                    ),
                    modifier = Modifier.testTag("expert_district_chip_${if (dist.isBlank()) "all" else dist.lowercase().replace(" ", "_")}")
                )
            }
            languageFilterOptions.forEach { (langVal, langLabel) ->
                val selected = selectedLanguageFilter == langVal
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLanguageFilter(langVal) },
                    leadingIcon = { Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text(langLabel, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGreenCardBg,
                        selectedLabelColor = RoyalSoftGold,
                        containerColor = RoyalGreenSecondaryBg,
                        labelColor = RoyalTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = RoyalBorder,
                        selectedBorderColor = RoyalGold
                    ),
                    modifier = Modifier.testTag("expert_lang_filter_${langVal.ifBlank { "all" }}")
                )
            }
        }

        // 20 Specialization Category Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val allSelected = selectedCategory == null
            FilterChip(
                selected = allSelected,
                onClick = { onSelectCategory(null) },
                label = {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "সব ২০টি বিভাগ"
                            AppLanguage.HINDI -> "सभी 20 विशेषज्ञताएं"
                            AppLanguage.ENGLISH -> "All 20 Specializations"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RoyalGreenEmerald,
                    selectedLabelColor = LivingEarthChampagneGold,
                    containerColor = RoyalGreenSecondaryBg,
                    labelColor = RoyalTextSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = allSelected,
                    borderColor = RoyalBorder,
                    selectedBorderColor = RoyalGold
                ),
                modifier = Modifier.testTag("expert_category_all")
            )
            ExpertCategories.ALL_CATEGORIES.forEach { cat ->
                val sel = selectedCategory == cat.key
                FilterChip(
                    selected = sel,
                    onClick = { onSelectCategory(if (sel) null else cat.key) },
                    label = {
                        Text(
                            text = "${cat.icon} ${cat.getName(currentLanguage)}",
                            fontSize = 11.5.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGreenEmerald,
                        selectedLabelColor = LivingEarthChampagneGold,
                        containerColor = RoyalGreenSecondaryBg,
                        labelColor = RoyalTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = sel,
                        borderColor = RoyalBorder,
                        selectedBorderColor = RoyalGold
                    ),
                    modifier = Modifier.testTag("expert_category_${cat.key.lowercase()}")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpertDirectoryCard(
    expert: ExpertEntity,
    currentLanguage: AppLanguage,
    onViewProfile: () -> Unit,
    onAskQuestion: () -> Unit,
    onBookConsultation: () -> Unit,
    onSendPhoto: () -> Unit,
    onRequestCallback: () -> Unit,
    onViewArticles: () -> Unit,
    onStartDirectChat: () -> Unit
) {
    val context = LocalContext.current
    val isPlatformVerified = expert.verificationTier == ExpertVerificationTier.VERIFIED_PLATFORM_EXPERT && expert.isVerified
    val isInstitutional = expert.verificationTier == ExpertVerificationTier.INSTITUTIONAL_DIRECTORY
    val canInAppConsult = isPlatformVerified && expert.inAppConsultationEnabled
    val categoryLabel = ExpertCategories.findDisplayName(expert.category, currentLanguage)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
        border = BorderStroke(
            width = if (isPlatformVerified) 1.5.dp else 1.dp,
            color = if (isPlatformVerified) LivingEarthChampagneGold else EarthCardBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onViewProfile() }
            .testTag("expert_card_${expert.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Tier Badge + Verification Source Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when {
                        isPlatformVerified -> EarthTrustBadgeBg
                        isInstitutional -> EarthWarnSurface
                        else -> Color(0xFFF3F4F6)
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isPlatformVerified -> RoyalGreenEmerald.copy(alpha = 0.45f)
                            isInstitutional -> LivingEarthChampagneGold
                            else -> EarthCardBorder
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isPlatformVerified -> Icons.Default.Verified
                                isInstitutional -> Icons.Default.AccountBalance
                                else -> Icons.Default.Person
                            },
                            contentDescription = null,
                            tint = when {
                                isPlatformVerified -> EarthTrustBadgeText
                                isInstitutional -> EarthWarnInk
                                else -> EarthInkSecondary
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = ExpertVerificationTier.getLabel(expert.verificationTier, currentLanguage),
                            color = when {
                                isPlatformVerified -> EarthTrustBadgeText
                                isInstitutional -> EarthWarnInk
                                else -> EarthInkSecondary
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (expert.reviewCount > 0 && expert.rating > 0.0) {
                    Surface(
                        color = EarthWarnSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, LivingEarthChampagneGold.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${"%.1f".format(expert.rating)} (${expert.reviewCount})",
                                color = EarthWarnInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // Header: Avatar + Name + Designation + Institution
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = CircleShape,
                    color = RoyalGreenEmerald.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, LivingEarthChampagneGold.copy(alpha = 0.65f)),
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = expert.photoAvatar.ifBlank { "👨‍🔬" }, fontSize = 24.sp)
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = ExpertTranslations.getDisplayName(expert, currentLanguage),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = EarthInkPrimary
                    )
                    if (expert.designation.isNotBlank()) {
                        Text(
                            text = ExpertTranslations.getDisplayDesignation(expert, currentLanguage),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = RoyalGreenEmerald
                        )
                    }
                    if (expert.qualification.isNotBlank()) {
                        Text(
                            text = expert.qualification,
                            fontSize = 11.5.sp,
                            color = EarthInkSecondary
                        )
                    }
                    if (expert.institution.isNotBlank()) {
                        Text(
                            text = "🏛️ ${ExpertTranslations.getDisplayInstitution(expert, currentLanguage)}",
                            fontSize = 11.5.sp,
                            color = EarthInkPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Category & Metadata Chips (only non-empty fields shown!)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = RoyalGreenEmerald.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = categoryLabel,
                        color = RoyalGreenEmerald,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (expert.yearsExperience > 0) {
                    Surface(color = Color(0xFFF3F4F6), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "${expert.yearsExperience} বছরের অভিজ্ঞতা"
                                AppLanguage.HINDI -> "${expert.yearsExperience} वर्ष का अनुभव"
                                AppLanguage.ENGLISH -> "${expert.yearsExperience} yrs exp"
                            },
                            color = EarthInkSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (expert.languages.isNotBlank()) {
                    Surface(color = Color(0xFFF3F4F6), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "🌐 ${ExpertTranslations.getDisplayLanguages(expert, currentLanguage)}",
                            color = EarthInkSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (expert.districtsServed.isNotBlank()) {
                Text(
                    text = "📍 ${ExpertTranslations.getDisplayDistricts(expert, currentLanguage)}",
                    fontSize = 11.5.sp,
                    color = EarthInkSecondary
                )
            }
            if (expert.supportedCrops.isNotBlank()) {
                Text(
                    text = "🌾 ${ExpertTranslations.getDisplayCrops(expert, currentLanguage)}",
                    fontSize = 11.5.sp,
                    color = EarthInkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (expert.verificationSource.isNotBlank()) {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "উৎস: ${expert.verificationSource}${if (expert.lastVerifiedDate.isNotBlank()) " • যাচাই: ${expert.lastVerifiedDate}" else ""}"
                        AppLanguage.HINDI -> "स्रोत: ${expert.verificationSource}${if (expert.lastVerifiedDate.isNotBlank()) " • सत्यापित: ${expert.lastVerifiedDate}" else ""}"
                        AppLanguage.ENGLISH -> "Source: ${expert.verificationSource}${if (expert.lastVerifiedDate.isNotBlank()) " • Verified ${expert.lastVerifiedDate}" else ""}"
                    },
                    fontSize = 10.5.sp,
                    color = EarthInkSecondary
                )
            }

            HorizontalDivider(color = EarthCardBorder)

            // Primary Working Action Row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewProfile,
                    border = BorderStroke(1.dp, RoyalGreenEmerald),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("expert_view_profile_btn_${expert.id}")
                ) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "সম্পূর্ণ প্রোফাইল দেখুন"
                            AppLanguage.HINDI -> "पूरी प्रोफ़ाइल देखें"
                            AppLanguage.ENGLISH -> "View Full Profile"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = RoyalGreenEmerald
                    )
                }

                if (canInAppConsult) {
                    Button(
                        onClick = onBookConsultation,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("expert_book_btn_${expert.id}")
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "বুক করুন"
                                AppLanguage.HINDI -> "बुक करें"
                                AppLanguage.ENGLISH -> "Book"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    OutlinedButton(
                        onClick = onStartDirectChat,
                        border = BorderStroke(1.dp, LivingEarthChampagneGold),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("expert_chat_btn_${expert.id}")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = EarthInkPrimary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "চ্যাট"
                                AppLanguage.HINDI -> "चैट"
                                AppLanguage.ENGLISH -> "Chat"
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
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("expert_callback_btn_${expert.id}")
                    ) {
                        Icon(Icons.Default.PhoneCallback, contentDescription = null, tint = EarthInkSecondary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "কলব্যাক"
                                AppLanguage.HINDI -> "कॉलबैक"
                                AppLanguage.ENGLISH -> "Callback"
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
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
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("expert_portal_btn_${expert.id}")
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = when (currentLanguage) {
                                    AppLanguage.BENGALI -> "অফিসিয়াল পোর্টাল"
                                    AppLanguage.HINDI -> "आधिकारिक पोर्टल"
                                    AppLanguage.ENGLISH -> "Official Directory"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onAskQuestion,
                    border = BorderStroke(1.dp, EarthCardBorder),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("expert_ask_btn_${expert.id}")
                ) {
                    Icon(Icons.Default.QuestionAnswer, contentDescription = null, tint = RoyalGreenEmerald, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "প্রশ্ন লিখুন"
                            AppLanguage.HINDI -> "प्रश्न पूछें"
                            AppLanguage.ENGLISH -> "Ask Question"
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        color = EarthInkPrimary
                    )
                }

                OutlinedButton(
                    onClick = onSendPhoto,
                    border = BorderStroke(1.dp, EarthCardBorder),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("expert_send_photo_btn_${expert.id}")
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = RoyalGreenEmerald, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "ছবি পাঠান"
                            AppLanguage.HINDI -> "फोटो भेजें"
                            AppLanguage.ENGLISH -> "Send Photo"
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        color = EarthInkPrimary
                    )
                }

                OutlinedButton(
                    onClick = onViewArticles,
                    border = BorderStroke(1.dp, EarthCardBorder),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("expert_articles_btn_${expert.id}")
                ) {
                    Icon(Icons.Default.Article, contentDescription = null, tint = EarthInkSecondary, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "নির্দেশিকা"
                            AppLanguage.HINDI -> "लेख"
                            AppLanguage.ENGLISH -> "Articles"
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        color = EarthInkPrimary
                    )
                }
            }
        }
    }
}
