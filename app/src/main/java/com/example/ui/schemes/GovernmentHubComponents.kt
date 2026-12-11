package com.example.ui.schemes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.SchemeCategory
import com.example.data.model.SchemeFallbackText
import com.example.data.model.SchemeGovLevel
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalChampagneGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenHighlight
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalProfileBg
import com.example.ui.theme.RoyalProfileSurface
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.RoyalWarmWhite
import com.example.util.L10n

data class UnifiedGovtHubTile(
    val id: String,
    val titleBn: String,
    val titleHi: String,
    val titleEn: String,
    val icon: ImageVector,
    val govLevel: SchemeGovLevel? = null,
    val category: SchemeCategory? = null,
    val isPortalsToggle: Boolean = false
) {
    fun getTitle(language: AppLanguage): String = when (language) {
        AppLanguage.BENGALI -> titleBn
        AppLanguage.HINDI -> titleHi
        AppLanguage.ENGLISH -> titleEn
    }
}

object UnifiedGovtHubCatalog {
    val hubTiles: List<UnifiedGovtHubTile> = listOf(
        UnifiedGovtHubTile(
            id = "central_schemes",
            titleBn = "কেন্দ্রীয় সরকারি প্রকল্প",
            titleHi = "केंद्रीय सरकारी योजनाएँ",
            titleEn = "Central Govt Schemes",
            icon = Icons.Default.AccountBalance,
            govLevel = SchemeGovLevel.CENTRAL
        ),
        UnifiedGovtHubTile(
            id = "wb_schemes",
            titleBn = "পশ্চিমবঙ্গ সরকারি প্রকল্প",
            titleHi = "पश्चिम बंगाल योजनाएँ",
            titleEn = "West Bengal Schemes",
            icon = Icons.Default.AccountBalance,
            govLevel = SchemeGovLevel.WEST_BENGAL
        ),
        UnifiedGovtHubTile(
            id = "financial_assist",
            titleBn = "কৃষক আর্থিক সহায়তা",
            titleHi = "किसान वित्तीय सहायता",
            titleEn = "Financial Assistance",
            icon = Icons.Default.MonetizationOn,
            category = SchemeCategory.FINANCIAL_ASSISTANCE
        ),
        UnifiedGovtHubTile(
            id = "kcc_loans",
            titleBn = "কৃষি ঋণ ও KCC",
            titleHi = "कृषि ऋण व KCC",
            titleEn = "Agri Loans & KCC",
            icon = Icons.Default.MonetizationOn,
            category = SchemeCategory.KCC_LOANS
        ),
        UnifiedGovtHubTile(
            id = "crop_insurance",
            titleBn = "শস্য বীমা",
            titleHi = "फसल बीमा",
            titleEn = "Crop Insurance",
            icon = Icons.Default.Security,
            category = SchemeCategory.CROP_INSURANCE
        ),
        UnifiedGovtHubTile(
            id = "machinery_subsidy",
            titleBn = "কৃষি যন্ত্রপাতি ভর্তুকি",
            titleHi = "कृषि मशीनरी सब्सिडी",
            titleEn = "Machinery Subsidies",
            icon = Icons.Default.Agriculture,
            category = SchemeCategory.MACHINERY_EQUIPMENT
        ),
        UnifiedGovtHubTile(
            id = "irrigation_schemes",
            titleBn = "সেচ ও জল প্রকল্প",
            titleHi = "सिंचाई व जल योजनाएँ",
            titleEn = "Irrigation & Water",
            icon = Icons.Default.WaterDrop,
            category = SchemeCategory.IRRIGATION_WATER
        ),
        UnifiedGovtHubTile(
            id = "soil_testing",
            titleBn = "মাটি স্বাস্থ্য ও পরীক্ষা",
            titleHi = "मृदा स्वास्थ्य व परीक्षण",
            titleEn = "Soil Health & Testing",
            icon = Icons.Default.Grass,
            category = SchemeCategory.SEEDS_SOIL
        ),
        UnifiedGovtHubTile(
            id = "training_support",
            titleBn = "কৃষি প্রশিক্ষণ ও সহায়তা",
            titleHi = "कृषि प्रशिक्षण व सहायता",
            titleEn = "Training & Support",
            icon = Icons.Default.School,
            category = SchemeCategory.FPO_AGRIBUSINESS
        ),
        UnifiedGovtHubTile(
            id = "official_portals",
            titleBn = "অফিশিয়াল সরকারি পোর্টাল",
            titleHi = "आधिकारिक सरकारी पोर्टल",
            titleEn = "Official Govt Portals",
            icon = Icons.Default.Public,
            isPortalsToggle = true
        )
    )
}

@Composable
fun UnifiedGovtHubHeroBanner(
    currentLanguage: AppLanguage,
    onOpenRegistrationStatus: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalProfileSurface),
            border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(RoyalProfileSurface, RoyalProfileBg)
                        )
                    )
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ashoka_pillar_unofficial),
                        contentDescription = L10n.t("govt_hub_title", currentLanguage),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, RoyalChampagneGold, CircleShape)
                            .testTag("govt_hub_ashoka_visual")
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = L10n.t("govt_hub_title", currentLanguage),
                            color = RoyalWarmWhite,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = L10n.t("govt_hub_subtitle", currentLanguage),
                            color = RoyalTextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        OutlinedButton(
                            onClick = onOpenRegistrationStatus,
                            border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSoftGold),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("govt_hub_status_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = RoyalChampagneGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = L10n.t("govt_hub_status_btn", currentLanguage),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Mandatory Independence & Official Source Transparency Disclaimer
        Surface(
            color = RoyalGreenSecondaryBg,
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("scheme_disclaimer_banner")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = RoyalGold,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = L10n.t("schemes_disclaimer_title", currentLanguage),
                        color = RoyalSoftGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = L10n.t("govt_hub_independent_disclaimer", currentLanguage),
                        color = RoyalWarmWhite,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp
                    )
                    Text(
                        text = SchemeFallbackText.disclaimer(currentLanguage),
                        color = RoyalTextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedGovtCategoriesAndPortalsSection(
    currentLanguage: AppLanguage,
    activeGovLevel: SchemeGovLevel?,
    activeCategory: SchemeCategory?,
    onSelectHubTile: (UnifiedGovtHubTile) -> Unit,
    onOpenOfficialPortal: (String) -> Unit,
    onDialHelpline: () -> Unit
) {
    var portalsExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("govt_hub_10_categories"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = L10n.t("govt_hub_10_cat_title", currentLanguage),
            color = RoyalSoftGold,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(UnifiedGovtHubCatalog.hubTiles, key = { it.id }) { tile ->
                val isSelected = when {
                    tile.isPortalsToggle -> portalsExpanded
                    tile.govLevel != null -> activeGovLevel == tile.govLevel && activeCategory == null
                    tile.category != null -> activeCategory == tile.category
                    else -> false
                }
                Surface(
                    color = if (isSelected) RoyalGreenEmerald else RoyalProfileSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) RoyalChampagneGold else RoyalBorder
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(134.dp)
                        .heightIn(min = 56.dp)
                        .clickable {
                            if (tile.isPortalsToggle) {
                                portalsExpanded = !portalsExpanded
                            } else {
                                onSelectHubTile(tile)
                            }
                        }
                        .testTag("govt_hub_cat_${tile.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = null,
                            tint = if (isSelected) RoyalSoftGold else RoyalChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tile.getTitle(currentLanguage),
                            color = if (isSelected) RoyalWarmWhite else RoyalTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            lineHeight = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Verified Official Government Portals Directory (10th Hub Category)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("govt_hub_portals_section")
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { portalsExpanded = !portalsExpanded },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = RoyalChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.t("govt_hub_portals_title", currentLanguage),
                                color = RoyalSoftGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                            Text(
                                text = "banglarkrishi.wb.gov.in • pmkisan.gov.in • agricoop.nic.in",
                                color = RoyalTextSecondary,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = if (portalsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = RoyalChampagneGold
                    )
                }

                AnimatedVisibility(visible = portalsExpanded) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OfficialPortalPill(
                            label = "banglarkrishi.wb.gov.in",
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            tag = "govt_portal_banglar_krishi",
                            onClick = { onOpenOfficialPortal("https://banglarkrishi.wb.gov.in/") }
                        )
                        OfficialPortalPill(
                            label = "pmkisan.gov.in",
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            tag = "govt_portal_pmkisan",
                            onClick = { onOpenOfficialPortal("https://pmkisan.gov.in/") }
                        )
                        OfficialPortalPill(
                            label = "agricoop.nic.in",
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            tag = "govt_portal_agricoop",
                            onClick = { onOpenOfficialPortal("https://agricoop.nic.in/") }
                        )
                        OfficialPortalPill(
                            label = "Kisan Call: 1800-180-1551",
                            icon = Icons.Default.Call,
                            tag = "govt_portal_kisan_call",
                            onClick = onDialHelpline
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficialPortalPill(
    label: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = RoyalProfileSurface,
        border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable { onClick() }
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = RoyalChampagneGold,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = RoyalWarmWhite,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
