package com.example.ui.expert

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datasource.InstitutionalAgriDirectory
import com.example.data.local.entity.ExpertArticleEntity
import com.example.data.local.entity.ExpertCategories
import com.example.data.model.AppLanguage
import com.example.ui.theme.EarthCardBorder
import com.example.ui.theme.EarthInkPrimary
import com.example.ui.theme.EarthInkSecondary
import com.example.ui.theme.EarthSurfaceWhite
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

/**
 * Phase 11: Official Government Agricultural Expert Support Tab ("সরকারি কৃষি বিশেষজ্ঞ সহায়তা")
 * Uses ACTION_DIAL for toll-free 1800-180-1551 and ACTION_VIEW for verified official gov/ICAR portals,
 * with explicit non-affiliation independence disclosure.
 */
@Composable
fun GovtExpertSupportTab(
    currentLanguage: AppLanguage
) {
    val context = LocalContext.current
    val resources = remember { InstitutionalAgriDirectory.govtSupportResources }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("govt_expert_support_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                border = BorderStroke(1.dp, LivingEarthChampagneGold)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "সরকারি কৃষি বিশেষজ্ঞ সহায়তা"
                            AppLanguage.HINDI -> "सरकारी कृषि विशेषज्ञ सहायता"
                            AppLanguage.ENGLISH -> "Government Agricultural Expert Support"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = LivingEarthChampagneGold
                    )
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "KRISHAK SATHI একটি স্বাধীন ডিজিটাল কৃষি প্ল্যাটফর্ম এবং কোনো সরকারি দপ্তরের প্রতিনিধিত্ব করে না। নিচের বোতামগুলো সরাসরি অফিসিয়াল সরকারি হেল্পলাইন ও ICAR/KVK পোর্টালে সংযুক্ত করে।"
                            AppLanguage.HINDI -> "KRISHAK SATHI एक स्वतंत्र डिजिटल कृषि मंच है और किसी सरकारी विभाग का प्रतिनिधित्व नहीं करता। नीचे दिए गए बटन सीधे आधिकारिक हेल्पलाइन और ICAR/KVK पोर्टल खोलते हैं।"
                            AppLanguage.ENGLISH -> "Independence Notice: KRISHAK SATHI is an independent digital agriculture app and does not impersonate or act on behalf of any government agency. Buttons below open official public helplines and ICAR/KVK portals."
                        },
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = RoyalTextSecondary
                    )
                }
            }
        }

        items(resources, key = { it.id }) { res ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                border = BorderStroke(1.dp, EarthCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth().testTag("govt_resource_${res.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = res.getName(currentLanguage),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        color = EarthInkPrimary
                    )
                    Text(
                        text = res.getSubtitle(currentLanguage),
                        fontSize = 12.5.sp,
                        color = EarthInkSecondary,
                        lineHeight = 18.sp
                    )
                    Surface(
                        color = EarthWarnSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, LivingEarthChampagneGold.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = EarthWarnInk, modifier = Modifier.size(14.dp))
                            Text(
                                text = res.getAvailability(currentLanguage),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EarthWarnInk
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (res.helplineNumber.isNotBlank()) {
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${res.helplineNumber}")))
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("govt_dial_${res.id}")
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("1800-180-1551", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(res.officialUrl)))
                                }
                            },
                            border = BorderStroke(1.dp, RoyalGreenEmerald),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("govt_portal_${res.id}")
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = RoyalGreenEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (currentLanguage) {
                                    AppLanguage.BENGALI -> "অফিসিয়াল পোর্টাল"
                                    AppLanguage.HINDI -> "आधिकारिक पोर्टल"
                                    AppLanguage.ENGLISH -> "Open Portal"
                                },
                                color = RoyalGreenEmerald,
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

/**
 * Phase 12: Farmer Education Center Tab
 * Evidence-based agricultural guides with Read, Save/Bookmark, Share, and real offline file Download.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FarmerEducationCenterTab(
    articles: List<ExpertArticleEntity>,
    savedArticleIds: Set<String>,
    currentLanguage: AppLanguage,
    initialCategoryFilter: String? = null,
    onToggleBookmark: (ExpertArticleEntity, Boolean) -> Unit,
    onDownloadArticle: (ExpertArticleEntity) -> Result<java.io.File>
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var categoryFilter by remember(initialCategoryFilter) { mutableStateOf(initialCategoryFilter) }
    var readingArticle by remember { mutableStateOf<ExpertArticleEntity?>(null) }

    val filtered = remember(articles, search, categoryFilter, currentLanguage) {
        val q = search.trim()
        articles.filter { art ->
            val catOk = categoryFilter == null || ExpertCategories.matchesCategory(art.categoryKey, categoryFilter!!)
            val qOk = q.isBlank() ||
                art.getTitle(currentLanguage).contains(q, true) ||
                art.getSummary(currentLanguage).contains(q, true) ||
                art.authorName.contains(q, true)
            catOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("farmer_education_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RoyalSoftGold) },
                placeholder = {
                    Text(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "রোগ, সার, মাটি পরীক্ষা, সেচ বা ফুল চাষ খুঁজুন..."
                            AppLanguage.HINDI -> "रोग, खाद, मिट्टी जांच, सिंचाई या पुष्प लेख खोजें..."
                            AppLanguage.ENGLISH -> "Search guides: disease, soil test, IPM, irrigation..."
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
                modifier = Modifier.fillMaxWidth().testTag("education_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { categoryFilter = null },
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "সব গাইড"
                                AppLanguage.HINDI -> "सभी लेख"
                                AppLanguage.ENGLISH -> "All Guides"
                            },
                            fontSize = 11.5.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGreenEmerald,
                        selectedLabelColor = LivingEarthChampagneGold,
                        containerColor = RoyalGreenSecondaryBg,
                        labelColor = RoyalTextSecondary
                    )
                )
                listOf(
                    ExpertCategories.PLANT_DISEASE,
                    ExpertCategories.ENTOMOLOGY,
                    ExpertCategories.SOIL_SCIENCE,
                    ExpertCategories.IRRIGATION_WATER,
                    ExpertCategories.FLOWER_CULTIVATION,
                    ExpertCategories.ORGANIC_FARMING
                ).forEach { catKey ->
                    val sel = categoryFilter == catKey
                    FilterChip(
                        selected = sel,
                        onClick = { categoryFilter = if (sel) null else catKey },
                        label = { Text(ExpertCategories.findDisplayName(catKey, currentLanguage), fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGreenEmerald,
                            selectedLabelColor = LivingEarthChampagneGold,
                            containerColor = RoyalGreenSecondaryBg,
                            labelColor = RoyalTextSecondary
                        )
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { art ->
            val isSaved = art.id in savedArticleIds
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                border = BorderStroke(1.dp, EarthCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { readingArticle = art }
                    .testTag("education_card_${art.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = RoyalGreenEmerald.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = ExpertCategories.findDisplayName(art.categoryKey, currentLanguage),
                                color = RoyalGreenEmerald,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        IconButton(
                            onClick = { onToggleBookmark(art, isSaved) },
                            modifier = Modifier.size(48.dp).testTag("education_bookmark_btn_${art.id}")
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = if (isSaved) "Saved" else "Save",
                                tint = if (isSaved) RoyalGreenEmerald else EarthInkSecondary
                            )
                        }
                    }

                    Text(
                        text = art.getTitle(currentLanguage),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = EarthInkPrimary
                    )
                    Text(
                        text = art.getSummary(currentLanguage),
                        fontSize = 12.5.sp,
                        color = EarthInkSecondary,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = "📚 ${art.sourceCitation}",
                        fontSize = 11.sp,
                        color = RoyalGreenEmerald,
                        fontWeight = FontWeight.SemiBold
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { readingArticle = art },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("education_read_btn_${art.id}")
                        ) {
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "পড়ুন"
                                    AppLanguage.HINDI -> "पढ़ें"
                                    AppLanguage.ENGLISH -> "Read Guide"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, art.getTitle(currentLanguage))
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${art.getTitle(currentLanguage)}\n\n${art.getBody(currentLanguage)}\n\nSource: ${art.sourceCitation}"
                                    )
                                }
                                runCatching { context.startActivity(Intent.createChooser(sendIntent, "Share Guide")) }
                            },
                            border = BorderStroke(1.dp, EarthCardBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("education_share_btn_${art.id}")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = EarthInkPrimary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "শেয়ার"
                                    AppLanguage.HINDI -> "शेयर"
                                    AppLanguage.ENGLISH -> "Share"
                                },
                                fontSize = 12.sp,
                                color = EarthInkPrimary
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                onDownloadArticle(art).onSuccess { file ->
                                    Toast.makeText(
                                        context,
                                        when (currentLanguage) {
                                            AppLanguage.BENGALI -> "গাইড সংরক্ষিত হয়েছে: ${file.name}"
                                            AppLanguage.HINDI -> "गाइड डाउनलोड हुई: ${file.name}"
                                            AppLanguage.ENGLISH -> "Saved guide: ${file.name}"
                                        },
                                        Toast.LENGTH_LONG
                                    ).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Download failed", Toast.LENGTH_SHORT).show()
                                }
                            },
                            border = BorderStroke(1.dp, RoyalGreenEmerald),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("education_download_btn_${art.id}")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = RoyalGreenEmerald, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "ডাউনলোড"
                                    AppLanguage.HINDI -> "डाउनलोड"
                                    AppLanguage.ENGLISH -> "Download"
                                },
                                fontSize = 12.sp,
                                color = RoyalGreenEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    readingArticle?.let { art ->
        AlertDialog(
            onDismissRequest = { readingArticle = null },
            containerColor = EarthSurfaceWhite,
            title = {
                Text(art.getTitle(currentLanguage), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = RoyalGreenEmerald)
            },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("📚 ${art.authorName} • ${art.sourceCitation}", fontSize = 11.5.sp, color = EarthInkSecondary, fontWeight = FontWeight.SemiBold)
                    HorizontalDivider(color = EarthCardBorder)
                    Text(art.getBody(currentLanguage), fontSize = 13.sp, lineHeight = 20.sp, color = EarthInkPrimary)
                    Surface(
                        color = EarthWarnSurface,
                        border = BorderStroke(1.dp, LivingEarthChampagneGold),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = art.safetyDisclaimer,
                            fontSize = 11.sp,
                            color = EarthWarnInk,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { readingArticle = null },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "বন্ধ করুন"
                            AppLanguage.HINDI -> "बंद करें"
                            AppLanguage.ENGLISH -> "Close"
                        }
                    )
                }
            }
        )
    }
}
