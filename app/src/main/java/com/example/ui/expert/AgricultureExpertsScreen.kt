package com.example.ui.expert

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datasource.ExpertTranslations
import com.example.data.local.entity.ConsultationAppointmentEntity
import com.example.data.local.entity.ExpertCallbackRequestEntity
import com.example.data.local.entity.ExpertCategories
import com.example.data.local.entity.ExpertEntity
import com.example.data.local.entity.ExpertQuestionEntity
import com.example.data.local.entity.ExpertReviewEntity
import com.example.data.local.entity.ExpertVerificationTier
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AiExpertReferralDraft
import com.example.data.model.AppLanguage
import com.example.data.model.AppUserRole
import com.example.data.repository.ExpertRepository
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
import com.example.ui.theme.RoyalGreenPrimaryBg
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary
import com.example.util.isCompactNarrowScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

enum class CanonicalExpertTab {
    DIRECTORY,
    MY_ACTIVITY,
    GOVT_SUPPORT,
    EDUCATION,
    EXPERT_DESK,
    ADMIN_VERIFY
}

private data class AskQuestionTarget(
    val expert: ExpertEntity? = null,
    val focusPhoto: Boolean = false,
    val referralDraft: AiExpertReferralDraft? = null
)

@Composable
fun AgricultureExpertsScreen(
    currentLanguage: AppLanguage,
    userId: String,
    farmerName: String,
    onBack: () -> Unit,
    onOpenAdminConfig: () -> Unit = {},
    onOpenPartnerRegistration: () -> Unit = {},
    initialReferralDraft: AiExpertReferralDraft? = null,
    onConsumeReferralDraft: () -> Unit = {},
    initialTab: CanonicalExpertTab = CanonicalExpertTab.DIRECTORY
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(initialTab) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = RoyalGreenPrimaryBg,
        topBar = {
            Surface(color = RoyalGreenSecondaryBg, border = BorderStroke(1.dp, RoyalBorder), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("expert_nav_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RoyalTextPrimary)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "KRISHAK SATHI — কৃষি বিশেষজ্ঞ"
                                AppLanguage.HINDI -> "KRISHAK SATHI — कृषि विशेषज्ञ"
                                AppLanguage.ENGLISH -> "KRISHAK SATHI — Agri Experts"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "ICAR • KVK • UBKV ও যাচাইকৃত কৃষি পরামর্শ কেন্দ্র"
                                AppLanguage.HINDI -> "ICAR • KVK • UBKV व सत्यापित कृषि परामर्श केंद्र"
                                AppLanguage.ENGLISH -> "ICAR • KVK • UBKV & Verified Advisory System"
                            },
                            fontSize = 11.sp,
                            color = LivingEarthChampagneGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RoyalGreenEmerald,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:18001801551")))
                                }
                            }
                            .testTag("expert_top_kcc_dial_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Call, contentDescription = "Kisan Call Centre", tint = Color.White, modifier = Modifier.size(16.dp))
                            if (!isCompactNarrowScreen()) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("1800-180-1551", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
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
            CanonicalAgriExpertsBody(
                currentLanguage = currentLanguage,
                userId = userId,
                farmerName = farmerName,
                selectedTab = activeTab,
                onSelectTab = { activeTab = it },
                initialReferralDraft = initialReferralDraft,
                onConsumeReferralDraft = onConsumeReferralDraft,
                onOpenPartnerRegistration = onOpenPartnerRegistration
            )
        }
    }
}

@Composable
fun CanonicalAgriExpertsBody(
    currentLanguage: AppLanguage,
    userId: String,
    farmerName: String,
    selectedTab: CanonicalExpertTab? = null,
    onSelectTab: ((CanonicalExpertTab) -> Unit)? = null,
    initialReferralDraft: AiExpertReferralDraft? = null,
    onConsumeReferralDraft: () -> Unit = {},
    onOpenPartnerRegistration: (() -> Unit)? = null,
    onOpenConnectPartnerChat: ((ExpertEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    val repository = remember { ExpertRepository(context) }
    val scope = rememberCoroutineScope()
    val isAdmin = remember(userId) { UserSessionManager.isAdmin(context) }
    val isExpertUser = remember(userId) {
        isAdmin || AppUserRole.AGRICULTURAL_EXPERT in UserSessionManager.getApprovedRoles(context)
    }

    LaunchedEffect(Unit) {
        repository.seedInitialExpertsIfEmpty()
    }

    val experts by repository.observeUnifiedExperts().collectAsState(initial = emptyList())
    val myQuestions by repository.getQuestionsForFarmer(userId).collectAsState(initial = emptyList())
    val myAppointments by repository.getAppointmentsForFarmer(userId).collectAsState(initial = emptyList())
    val myCallbacks by repository.getCallbacksForFarmer(userId).collectAsState(initial = emptyList())
    val articles by repository.getPublishedArticles().collectAsState(initial = emptyList())
    val savedArticleIdsList by repository.getSavedArticleIds(userId).collectAsState(initial = emptyList())
    val savedArticleIds = remember(savedArticleIdsList) { savedArticleIdsList.toSet() }

    val allQuestions by repository.getAllQuestions().collectAsState(initial = emptyList())
    val allAppointments by repository.getAllAppointments().collectAsState(initial = emptyList())
    val allCallbacks by repository.getAllCallbacks().collectAsState(initial = emptyList())
    val auditLogs by repository.getAuditLogs().collectAsState(initial = emptyList())

    var internalTab by remember { mutableStateOf(CanonicalExpertTab.DIRECTORY) }
    val currentTab = selectedTab ?: internalTab
    val setTab: (CanonicalExpertTab) -> Unit = onSelectTab ?: { internalTab = it }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedDistrict by remember { mutableStateOf("") }
    var selectedLanguageFilter by remember { mutableStateOf("") }
    var tierFilter by remember { mutableStateOf(ExpertTierFilter.ALL) }
    var educationCategorySeed by remember { mutableStateOf<String?>(null) }

    var selectedProfileExpert by remember { mutableStateOf<ExpertEntity?>(null) }
    var askQuestionTarget by remember { mutableStateOf<AskQuestionTarget?>(null) }
    var bookingExpert by remember { mutableStateOf<ExpertEntity?>(null) }
    var callbackExpert by remember { mutableStateOf<ExpertEntity?>(null) }
    var activeChatExpert by remember { mutableStateOf<ExpertEntity?>(null) }
    var activeCallPair by remember { mutableStateOf<Pair<ExpertEntity, Boolean>?>(null) }

    LaunchedEffect(initialReferralDraft) {
        if (initialReferralDraft != null) {
            selectedCategory = initialReferralDraft.suggestedCategory
            if (initialReferralDraft.farmerConsentedToShare) {
                askQuestionTarget = AskQuestionTarget(
                    expert = null,
                    focusPhoto = initialReferralDraft.hasPhotoAttachment,
                    referralDraft = initialReferralDraft
                )
            }
            setTab(CanonicalExpertTab.DIRECTORY)
            onConsumeReferralDraft()
        }
    }

    BackHandler(enabled = activeCallPair != null || activeChatExpert != null) {
        if (activeCallPair != null) activeCallPair = null else activeChatExpert = null
    }

    if (activeCallPair != null) {
        val (expert, isVideo) = activeCallPair!!
        ConsultationCallScreen(
            expert = expert,
            isVideoCall = isVideo,
            cropContext = searchQuery,
            currentLanguage = currentLanguage,
            onBack = { activeCallPair = null },
            onOpenTextChat = {
                activeCallPair = null
                activeChatExpert = expert
            },
            onRequestCallback = {
                activeCallPair = null
                callbackExpert = expert
            }
        )
        return
    }

    if (activeChatExpert != null) {
        val chatExpert = activeChatExpert!!
        ExpertChatScreen(
            expert = chatExpert,
            farmerId = userId,
            farmerName = farmerName,
            currentLanguage = currentLanguage,
            onBack = { activeChatExpert = null },
            onStartAudioCall = { activeCallPair = chatExpert to false },
            onStartVideoCall = { activeCallPair = chatExpert to true }
        )
        return
    }

    val visibleTabs = remember(isExpertUser, isAdmin) {
        buildList {
            add(CanonicalExpertTab.DIRECTORY)
            add(CanonicalExpertTab.MY_ACTIVITY)
            add(CanonicalExpertTab.GOVT_SUPPORT)
            add(CanonicalExpertTab.EDUCATION)
            if (isExpertUser) add(CanonicalExpertTab.EXPERT_DESK)
            if (isAdmin) add(CanonicalExpertTab.ADMIN_VERIFY)
        }
    }

    val platformVerifiedCount = remember(experts) {
        experts.count { it.verificationTier == ExpertVerificationTier.VERIFIED_PLATFORM_EXPERT && it.isVerified }
    }

    val filteredExperts = remember(
        experts,
        searchQuery,
        selectedCategory,
        selectedDistrict,
        selectedLanguageFilter,
        tierFilter,
        currentLanguage
    ) {
        val q = searchQuery.trim().lowercase()
        experts.filter { exp ->
            val catOk = selectedCategory == null || ExpertCategories.matchesCategory(exp.category, selectedCategory!!)
            val distOk = selectedDistrict.isBlank() ||
                exp.districtsServed.contains(selectedDistrict, true) ||
                exp.districtsServed.contains("All Districts", true) ||
                exp.districtsServed.contains("North Bengal", true) ||
                ExpertTranslations.getDisplayDistricts(exp, currentLanguage).contains(selectedDistrict, true)
            val langOk = selectedLanguageFilter.isBlank() ||
                exp.languages.contains(selectedLanguageFilter, true) ||
                ExpertTranslations.getDisplayLanguages(exp, currentLanguage).contains(selectedLanguageFilter, true)
            val tierOk = when (tierFilter) {
                ExpertTierFilter.ALL -> true
                ExpertTierFilter.VERIFIED_CONSULTATION ->
                    exp.verificationTier == ExpertVerificationTier.VERIFIED_PLATFORM_EXPERT && exp.isVerified
                ExpertTierFilter.INSTITUTIONAL_DIRECTORY ->
                    exp.verificationTier == ExpertVerificationTier.INSTITUTIONAL_DIRECTORY
                ExpertTierFilter.AVAILABLE_FOR_BOOKING ->
                    exp.verificationTier == ExpertVerificationTier.VERIFIED_PLATFORM_EXPERT &&
                        exp.isVerified && exp.inAppConsultationEnabled
            }
            val queryOk = q.isEmpty() || listOf(
                exp.name,
                ExpertTranslations.getDisplayName(exp, currentLanguage),
                exp.designation,
                ExpertTranslations.getDisplayDesignation(exp, currentLanguage),
                exp.institution,
                ExpertTranslations.getDisplayInstitution(exp, currentLanguage),
                exp.supportedCrops,
                ExpertTranslations.getDisplayCrops(exp, currentLanguage),
                exp.specializedProblems,
                ExpertTranslations.getDisplayProblems(exp, currentLanguage),
                exp.districtsServed,
                ExpertTranslations.getDisplayDistricts(exp, currentLanguage)
            ).any { it.lowercase().contains(q) }
            catOk && distOk && langOk && tierOk && queryOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .background(RoyalGreenPrimaryBg)
            .imePadding()
    ) {
        ScrollableTabRow(
            selectedTabIndex = visibleTabs.indexOf(currentTab).coerceAtLeast(0),
            containerColor = RoyalGreenSecondaryBg,
            contentColor = LivingEarthChampagneGold,
            edgePadding = 8.dp
        ) {
            visibleTabs.forEach { tab ->
                val (label, icon, tag) = when (tab) {
                    CanonicalExpertTab.DIRECTORY -> Triple(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "ডিরেক্টরি (${experts.size})"
                            AppLanguage.HINDI -> "निर्देशिका (${experts.size})"
                            AppLanguage.ENGLISH -> "Directory (${experts.size})"
                        },
                        Icons.Default.Search,
                        "expert_tab_directory"
                    )
                    CanonicalExpertTab.MY_ACTIVITY -> Triple(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "আমার প্রশ্ন (${myQuestions.size + myAppointments.size})"
                            AppLanguage.HINDI -> "मेरे प्रश्न (${myQuestions.size + myAppointments.size})"
                            AppLanguage.ENGLISH -> "My Queries (${myQuestions.size + myAppointments.size})"
                        },
                        Icons.Default.History,
                        "expert_tab_activity"
                    )
                    CanonicalExpertTab.GOVT_SUPPORT -> Triple(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "সরকারি সহায়তা"
                            AppLanguage.HINDI -> "सरकारी सहायता"
                            AppLanguage.ENGLISH -> "Govt Support"
                        },
                        Icons.Default.SupportAgent,
                        "expert_tab_govt"
                    )
                    CanonicalExpertTab.EDUCATION -> Triple(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "শিক্ষা ও গাইড (${articles.size})"
                            AppLanguage.HINDI -> "शिक्षा केंद्र (${articles.size})"
                            AppLanguage.ENGLISH -> "Education (${articles.size})"
                        },
                        Icons.Default.MenuBook,
                        "expert_tab_education"
                    )
                    CanonicalExpertTab.EXPERT_DESK -> Triple(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "বিশেষজ্ঞ ডেস্ক"
                            AppLanguage.HINDI -> "विशेषज्ञ डेस्क"
                            AppLanguage.ENGLISH -> "Expert Desk"
                        },
                        Icons.Default.Workspaces,
                        "expert_tab_desk"
                    )
                    CanonicalExpertTab.ADMIN_VERIFY -> Triple(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "অ্যাডমিন যাচাই"
                            AppLanguage.HINDI -> "एडमिन सत्यापन"
                            AppLanguage.ENGLISH -> "Admin Verify"
                        },
                        Icons.Default.AdminPanelSettings,
                        "expert_tab_admin"
                    )
                }
                Tab(
                    selected = currentTab == tab,
                    onClick = { setTab(tab) },
                    modifier = Modifier.testTag(tag),
                    icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    text = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }

        when (currentTab) {
            CanonicalExpertTab.DIRECTORY -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("expert_directory_list"),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ExpertSearchAndFilterSection(
                            currentLanguage = currentLanguage,
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            selectedCategory = selectedCategory,
                            onSelectCategory = { selectedCategory = it },
                            selectedDistrict = selectedDistrict,
                            onSelectDistrict = { selectedDistrict = it },
                            selectedLanguageFilter = selectedLanguageFilter,
                            onSelectLanguageFilter = { selectedLanguageFilter = it },
                            tierFilter = tierFilter,
                            onSelectTierFilter = { tierFilter = it },
                            onOpenGeneralAskQuestion = {
                                askQuestionTarget = AskQuestionTarget(expert = null, focusPhoto = false)
                            }
                        )
                    }

                    if (platformVerifiedCount == 0 && onOpenPartnerRegistration != null) {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                                border = BorderStroke(1.dp, RoyalBorder),
                                modifier = Modifier.fillMaxWidth().testTag("connect_experts_empty_card")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = when (currentLanguage) {
                                            AppLanguage.BENGALI -> "নিচের তালিকাটি সরকারি ICAR/KVK/UBKV প্রাতিষ্ঠানিক ডিরেক্টরি। সরাসরি ইন-অ্যাপ পরামর্শের জন্য নিবন্ধিত কৃষি বিশেষজ্ঞ এখনো অনুমোদিত হননি।"
                                            AppLanguage.HINDI -> "नीचे सरकारी ICAR/KVK/UBKV संस्थागत निर्देशिका है। अभी कोई इन-ऐप पंजीकृत विशेषज्ञ लाइव नहीं है।"
                                            AppLanguage.ENGLISH -> "Showing public ICAR/KVK/UBKV directory records below. No platform-verified live consultants have registered yet."
                                        },
                                        color = RoyalTextSecondary,
                                        fontSize = 12.sp
                                    )
                                    OutlinedButton(
                                        onClick = onOpenPartnerRegistration,
                                        border = BorderStroke(1.dp, RoyalGold),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = when (currentLanguage) {
                                                AppLanguage.BENGALI -> "কৃষি বিশেষজ্ঞ হিসেবে নিবন্ধন করুন"
                                                AppLanguage.HINDI -> "कृषि विशेषज्ञ के रूप में पंजीकरण करें"
                                                AppLanguage.ENGLISH -> "Apply as Agricultural Expert"
                                            },
                                            color = RoyalSoftGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filteredExperts.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                                border = BorderStroke(1.dp, EarthCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = when (currentLanguage) {
                                            AppLanguage.BENGALI -> "এই ফিল্টারে কোনো বিশেষজ্ঞ বা কেন্দ্র পাওয়া যায়নি।"
                                            AppLanguage.HINDI -> "इस फ़िल्टर में कोई विशेषज्ञ या केंद्र नहीं मिला।"
                                            AppLanguage.ENGLISH -> "No specialists or institutional centers match these filters."
                                        },
                                        color = EarthInkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Button(
                                        onClick = {
                                            searchQuery = ""
                                            selectedCategory = null
                                            selectedDistrict = ""
                                            selectedLanguageFilter = ""
                                            tierFilter = ExpertTierFilter.ALL
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            when (currentLanguage) {
                                                AppLanguage.BENGALI -> "ফিল্টার রিসেট করুন"
                                                AppLanguage.HINDI -> "फ़िल्टर रीसेट करें"
                                                AppLanguage.ENGLISH -> "Reset Filters"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredExperts, key = { it.id }) { exp ->
                            ExpertDirectoryCard(
                                expert = exp,
                                currentLanguage = currentLanguage,
                                onViewProfile = { selectedProfileExpert = exp },
                                onAskQuestion = { askQuestionTarget = AskQuestionTarget(expert = exp) },
                                onBookConsultation = { bookingExpert = exp },
                                onSendPhoto = { askQuestionTarget = AskQuestionTarget(expert = exp, focusPhoto = true) },
                                onRequestCallback = { callbackExpert = exp },
                                onViewArticles = {
                                    educationCategorySeed = exp.category
                                    setTab(CanonicalExpertTab.EDUCATION)
                                },
                                onStartDirectChat = {
                                    if (exp.id.startsWith("partner_") && onOpenConnectPartnerChat != null) {
                                        onOpenConnectPartnerChat(exp)
                                    } else {
                                        activeChatExpert = exp
                                    }
                                }
                            )
                        }
                    }
                }
            }

            CanonicalExpertTab.MY_ACTIVITY -> {
                FarmerActivityList(
                    currentLanguage = currentLanguage,
                    questions = myQuestions,
                    appointments = myAppointments,
                    callbacks = myCallbacks,
                    onOpenAskQuestion = { askQuestionTarget = AskQuestionTarget(expert = null) },
                    onCancelAppointment = { apptId ->
                        scope.launch {
                            runCatching {
                                repository.updateAppointmentStatus(apptId, "CANCELLED", "Cancelled by farmer")
                                Toast.makeText(context, "Cancelled", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }

            CanonicalExpertTab.GOVT_SUPPORT -> GovtExpertSupportTab(currentLanguage = currentLanguage)

            CanonicalExpertTab.EDUCATION -> FarmerEducationCenterTab(
                articles = articles,
                savedArticleIds = savedArticleIds,
                currentLanguage = currentLanguage,
                initialCategoryFilter = educationCategorySeed,
                onToggleBookmark = { art, currentlySaved ->
                    scope.launch { repository.toggleSaveArticle(userId, art.id, currentlySaved) }
                },
                onDownloadArticle = { art -> repository.exportArticleToLocalDownload(art, currentLanguage) }
            )

            CanonicalExpertTab.EXPERT_DESK -> if (isExpertUser) {
                ExpertDashboardTab(
                    currentLanguage = currentLanguage,
                    expertUserId = userId,
                    expertDisplayName = farmerName,
                    questions = allQuestions,
                    appointments = allAppointments,
                    callbacks = allCallbacks,
                    onAnswerQuestion = { qId, reply, notes, followUp ->
                        scope.launch {
                            repository.answerQuestion(qId, "ANSWERED", reply, notes, farmerName, followUp)
                            Toast.makeText(context, "Reply saved!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onUpdateAppointment = { apptId, status, notes, followUp ->
                        scope.launch {
                            repository.updateAppointmentFollowUp(apptId, status, notes, followUp, notes)
                            Toast.makeText(context, "Appointment updated ($status)", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onUpdateCallbackStatus = { cbId, status ->
                        scope.launch { repository.updateCallbackStatus(cbId, status) }
                    },
                    onPublishArticle = { article ->
                        scope.launch {
                            repository.publishArticle(article)
                            Toast.makeText(context, "Guide published to Education Center!", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            CanonicalExpertTab.ADMIN_VERIFY -> if (isAdmin) {
                AdminExpertVerificationTab(
                    currentLanguage = currentLanguage,
                    experts = experts,
                    auditLogs = auditLogs,
                    questions = allQuestions,
                    appointments = allAppointments,
                    onApproveExpert = { exp, reason ->
                        scope.launch {
                            repository.verifyOrRejectExpert(
                                expertId = exp.id,
                                expertName = ExpertTranslations.getDisplayName(exp, currentLanguage),
                                approve = true,
                                reason = reason,
                                adminName = farmerName
                            )
                            Toast.makeText(context, "Expert verified!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onRejectOrSuspendExpert = { exp, reason ->
                        scope.launch {
                            repository.suspendOrRemoveExpert(
                                expertId = exp.id,
                                expertName = ExpertTranslations.getDisplayName(exp, currentLanguage),
                                reason = reason,
                                adminName = farmerName
                            )
                            Toast.makeText(context, "Expert suspended / unverified.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onUpsertExpert = { record, isNew ->
                        scope.launch {
                            repository.adminUpsertExpertRecord(
                                expert = record,
                                adminName = farmerName,
                                isNew = isNew
                            ).onSuccess {
                                Toast.makeText(context, if (isNew) "Expert record added!" else "Expert record updated!", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Save failed", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    onAnswerQuestion = { qId, reply, notes, followUp ->
                        scope.launch {
                            repository.answerQuestion(qId, "ANSWERED", reply, notes, farmerName, followUp)
                            Toast.makeText(context, "Advisory reply saved!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onUpdateAppointment = { apptId, status, notes, followUp ->
                        scope.launch {
                            repository.updateAppointmentFollowUp(apptId, status, notes, followUp, notes)
                            Toast.makeText(context, "Appointment updated ($status)", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }
    }

    selectedProfileExpert?.let { exp ->
        val reviews by repository.getReviews(exp.id).collectAsState(initial = emptyList())
        val relatedArticles = remember(articles, exp.category) {
            articles.filter { ExpertCategories.matchesCategory(it.categoryKey, exp.category) }
        }
        ExpertProfileSheet(
            expert = exp,
            reviews = reviews,
            relatedArticles = relatedArticles,
            currentLanguage = currentLanguage,
            onDismiss = { selectedProfileExpert = null },
            onAskQuestion = {
                selectedProfileExpert = null
                askQuestionTarget = AskQuestionTarget(expert = exp)
            },
            onBookConsultation = {
                selectedProfileExpert = null
                bookingExpert = exp
            },
            onStartChat = {
                selectedProfileExpert = null
                if (exp.id.startsWith("partner_") && onOpenConnectPartnerChat != null) {
                    onOpenConnectPartnerChat(exp)
                } else {
                    activeChatExpert = exp
                }
            },
            onRequestCallback = {
                selectedProfileExpert = null
                callbackExpert = exp
            },
            onViewArticles = {
                selectedProfileExpert = null
                educationCategorySeed = exp.category
                setTab(CanonicalExpertTab.EDUCATION)
            },
            onSubmitReview = { rating, crop, comment ->
                scope.launch {
                    repository.submitReview(
                        ExpertReviewEntity(
                            id = "rev_${UUID.randomUUID()}",
                            expertId = exp.id,
                            farmerId = userId,
                            farmerName = farmerName,
                            rating = rating,
                            reviewText = comment,
                            crop = crop
                        )
                    )
                    Toast.makeText(context, "Thank you for your feedback!", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    askQuestionTarget?.let { target ->
        AskExpertQuestionDialog(
            currentLanguage = currentLanguage,
            farmerId = userId,
            farmerName = farmerName,
            targetExpert = target.expert,
            referralDraft = target.referralDraft,
            initialFocusPhoto = target.focusPhoto,
            onDismiss = { askQuestionTarget = null },
            onSubmit = { q ->
                scope.launch {
                    repository.submitQuestion(q).onSuccess {
                        askQuestionTarget = null
                        setTab(CanonicalExpertTab.MY_ACTIVITY)
                        Toast.makeText(context, "Question submitted & saved!", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Failed", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    bookingExpert?.let { exp ->
        ConsultationBookingDialog(
            expert = exp,
            farmerId = userId,
            farmerName = farmerName,
            currentLanguage = currentLanguage,
            onDismiss = { bookingExpert = null },
            onConfirmBooking = { appt ->
                scope.launch {
                    try {
                        repository.bookAppointment(appt, currentLanguage).onSuccess {
                            bookingExpert = null
                            setTab(CanonicalExpertTab.MY_ACTIVITY)
                            Toast.makeText(context, "Consultation booked!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(context, err.message ?: "Booking conflict", Toast.LENGTH_LONG).show()
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    }
                }
            }
        )
    }

    callbackExpert?.let { exp ->
        CallbackRequestDialog(
            expert = exp,
            currentLanguage = currentLanguage,
            onDismiss = { callbackExpert = null },
            onSubmitCallback = { phone, topic, window, notes ->
                scope.launch {
                    repository.requestCallback(
                        ExpertCallbackRequestEntity(
                            id = "cb_${UUID.randomUUID()}",
                            farmerId = userId,
                            farmerName = farmerName,
                            farmerPhone = phone,
                            expertId = exp.id,
                            expertName = exp.name,
                            cropTopic = topic,
                            preferredTimeWindow = window,
                            notes = notes
                        )
                    ).onSuccess {
                        callbackExpert = null
                        setTab(CanonicalExpertTab.MY_ACTIVITY)
                        Toast.makeText(context, "Callback request recorded!", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}

@Composable
private fun FarmerActivityList(
    currentLanguage: AppLanguage,
    questions: List<ExpertQuestionEntity>,
    appointments: List<ConsultationAppointmentEntity>,
    callbacks: List<ExpertCallbackRequestEntity>,
    onOpenAskQuestion: () -> Unit,
    onCancelAppointment: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("farmer_expert_activity_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (questions.isEmpty() && appointments.isEmpty() && callbacks.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                    border = BorderStroke(1.dp, EarthCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "এখনো কোনো প্রশ্ন বা পরামর্শ বুকিং নেই।"
                                AppLanguage.HINDI -> "अभी कोई प्रश्न या अपॉइंटमेंट नहीं है।"
                                AppLanguage.ENGLISH -> "You haven't submitted any questions or bookings yet."
                            },
                            color = EarthInkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = onOpenAskQuestion,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "প্রথম প্রশ্ন পাঠান"
                                    AppLanguage.HINDI -> "पहला प्रश्न पूछें"
                                    AppLanguage.ENGLISH -> "Submit First Question"
                                }
                            )
                        }
                    }
                }
            }
        }
        if (questions.isNotEmpty()) {
            item {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "জমা দেওয়া ফসলের প্রশ্ন (${questions.size})"
                        AppLanguage.HINDI -> "जमा किए गए प्रश्न (${questions.size})"
                        AppLanguage.ENGLISH -> "Submitted Crop Questions (${questions.size})"
                    },
                    fontWeight = FontWeight.Bold,
                    color = RoyalSoftGold,
                    fontSize = 14.sp
                )
            }
            items(questions, key = { "myq_${it.id}" }) { q ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                    border = BorderStroke(1.dp, EarthCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(q.cropName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EarthInkPrimary)
                            Surface(color = if (q.status == "ANSWERED") EarthTrustBadgeBg else EarthWarnSurface, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    ExpertTranslations.getQuestionStatusLabel(q.status, currentLanguage),
                                    color = if (q.status == "ANSWERED") EarthTrustBadgeText else EarthWarnInk,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(q.description, fontSize = 12.5.sp, color = EarthInkSecondary)
                        if (q.expertReply.isNotBlank()) {
                            Surface(color = EarthTrustBadgeBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Text("${q.respondedByName}: ${q.expertReply}", color = EarthTrustBadgeText, fontSize = 12.sp, modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                }
            }
        }
        if (appointments.isNotEmpty()) {
            item {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "পরামর্শ বুকিং (${appointments.size})"
                        AppLanguage.HINDI -> "अपॉइंटमेंट बुकिंग (${appointments.size})"
                        AppLanguage.ENGLISH -> "Consultation Appointments (${appointments.size})"
                    },
                    fontWeight = FontWeight.Bold,
                    color = RoyalSoftGold,
                    fontSize = 14.sp
                )
            }
            items(appointments, key = { "mya_${it.id}" }) { appt ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                    border = BorderStroke(1.dp, EarthCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("${appt.expertName} • ${appt.cropName}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = EarthInkPrimary)
                        Text("${appt.scheduledDate} | ${appt.scheduledTimeSlot} • ${appt.status}", fontSize = 12.sp, color = RoyalGreenEmerald)
                        if (appt.status in listOf("PENDING", "CONFIRMED")) {
                            OutlinedButton(
                                onClick = { onCancelAppointment(appt.id) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Cancel Appointment", fontSize = 11.5.sp, color = Color(0xFFB91C1C))
                            }
                        }
                    }
                }
            }
        }
        if (callbacks.isNotEmpty()) {
            item {
                Text("Callback Requests (${callbacks.size})", fontWeight = FontWeight.Bold, color = RoyalSoftGold, fontSize = 14.sp)
            }
            items(callbacks, key = { "mycb_${it.id}" }) { cb ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                    border = BorderStroke(1.dp, EarthCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${cb.expertName} • ${cb.cropTopic}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EarthInkPrimary)
                        Text("${cb.preferredTimeWindow} • ${cb.status}", fontSize = 11.5.sp, color = EarthInkSecondary)
                    }
                }
            }
        }
    }
}
