package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.datasource.CropMasterDatabase
import com.example.data.local.AppDatabase
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AppLanguage
import com.example.data.model.AppUserRole
import com.example.data.model.MasterCrop
import com.example.data.model.WeatherContextSnapshot
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.PartnerRoleRepository
import com.example.data.weather.WeatherRepository
import com.example.ui.components.NetworkDetailsDialog
import com.example.ui.components.NetworkStatusPill
import com.example.ui.components.OfflineModeBanner
import com.example.ui.crops.CropThumbnailVisual
import com.example.ui.footer.AppFooter
import com.example.ui.info.LegalTab
import com.example.ui.theme.EarthCardBorder
import com.example.ui.theme.EarthInkPrimary
import com.example.ui.theme.EarthSurfaceWhite
import com.example.ui.theme.LivingEarthChampagneGold
import com.example.ui.theme.LivingEarthEmerald
import com.example.ui.theme.LivingEarthForestGreen
import com.example.ui.theme.LivingEarthLeafGreen
import com.example.ui.theme.LivingEarthPureWhite
import com.example.ui.theme.LivingEarthSectionHeader
import com.example.ui.theme.LivingEarthSoftMint
import com.example.ui.theme.LivingEarthWarmIvory
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenPrimaryBg
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalMidnightBg
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalSuccessBg
import com.example.ui.theme.RoyalSuccessText
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.royalOutlinedTextFieldColors
import com.example.util.L10n
import com.example.util.NetworkConnectivityMonitor
import com.example.util.NetworkStatusSnapshot
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimpleHomeScreen(
    farmerName: String,
    language: AppLanguage,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    onCardClick: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onProfileClick: () -> Unit,
    onOpenCropDetail: (MasterCrop) -> Unit = { _ -> onCardClick("crops") },
    onNavigateAbout: () -> Unit = {},
    onNavigateContact: () -> Unit = {},
    onNavigateLegal: (LegalTab) -> Unit = {},
    onNavigateGovtInfo: () -> Unit = {},
    onNavigateExperts: () -> Unit = {},
    onNavigateFaq: () -> Unit = {},
    onNavigateLeadingFarmers: () -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit = {},
    userId: String = "",
    networkStatus: NetworkStatusSnapshot = NetworkConnectivityMonitor.status.collectAsState().value,
    isCloudConnected: Boolean = true,
    onConnectGoogleSync: () -> Unit = {},
    onAddCropClick: () -> Unit = { onCardClick("crops") },
    onOpenPlantKingdom: () -> Unit = { onCardClick("nursery") },
    onOpenPartnerDashboard: () -> Unit = {},
    onOpenConnect: () -> Unit = {},
    onOpenAgriEvents: () -> Unit = {},
    onOpenSathiWithPrompt: (String) -> Unit = { _ -> onCardClick("ai") }
) {
    val context = LocalContext.current
    val partnerRoleRepo = remember { PartnerRoleRepository(context) }
    val firestoreRepo = remember { FirestoreRepository(context) }
    val localDb = remember(context) { AppDatabase.getInstance(context) }
    val farmDiaryDao = remember(localDb) { localDb.farmDiaryDao() }
    val phase3Dao = remember(localDb) { localDb.phase3FeatureDao() }
    val effectiveUserId = remember(userId, context) {
        userId.ifBlank { UserSessionManager.getSession(context)?.userId ?: "guest" }
    }
    val realVerifiedExperts by remember(partnerRoleRepo) {
        partnerRoleRepo.observePublicPartners(AppUserRole.AGRICULTURAL_EXPERT)
    }.collectAsState(initial = emptyList())
    val farmerCrops by remember(firestoreRepo, effectiveUserId) {
        firestoreRepo.observeFarmerCrops(effectiveUserId)
    }.collectAsState(initial = emptyList())
    val farmPlots by remember(farmDiaryDao, effectiveUserId) {
        farmDiaryDao.observeFarmPlots(effectiveUserId)
    }.collectAsState(initial = emptyList())
    val calendarTasks by remember(farmDiaryDao, effectiveUserId) {
        farmDiaryDao.observeCalendarTasks(effectiveUserId)
    }.collectAsState(initial = emptyList())
    val inboxAlerts by remember(phase3Dao, effectiveUserId) {
        phase3Dao.observeInboxAlerts(effectiveUserId)
    }.collectAsState(initial = emptyList())
    val unreadAlertCount by remember(phase3Dao, effectiveUserId) {
        phase3Dao.observeUnreadAlertCount(effectiveUserId)
    }.collectAsState(initial = 0)

    val popularCrops = remember {
        listOf("tomato", "potato", "rice_paddy", "tea", "rose", "mango")
            .mapNotNull { CropMasterDatabase.getCropById(it) }
    }

    var searchQuery by remember { mutableStateOf("") }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showNetworkDialog by remember { mutableStateOf(false) }
    val weatherRepo = remember(context) { WeatherRepository(context) }
    var homeWeatherSnapshot by remember { mutableStateOf<WeatherContextSnapshot?>(null) }
    val homeScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(effectiveUserId, language) {
        homeWeatherSnapshot = try {
            weatherRepo.getQuickContextSnapshot(effectiveUserId, language, refreshIfMissing = true)
        } catch (_: Exception) {
            null
        }
    }
    DisposableEffect(lifecycleOwner, effectiveUserId, language) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                homeScope.launch {
                    homeWeatherSnapshot = try {
                        weatherRepo.getQuickContextSnapshot(effectiveUserId, language, refreshIfMissing = false)
                    } catch (_: Exception) {
                        homeWeatherSnapshot
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val normalizedQuery = searchQuery.trim()
    val filteredSections = remember(normalizedQuery, language) {
        if (normalizedQuery.isBlank()) {
            DashboardCatalog.coreSections
        } else {
            DashboardCatalog.coreSections.mapNotNull { sec ->
                val matching = sec.tiles.filter { tile ->
                    L10n.t(tile.titleKey, language).contains(normalizedQuery, ignoreCase = true) ||
                        L10n.t(tile.subKey, language).contains(normalizedQuery, ignoreCase = true) ||
                        L10n.t(sec.titleKey, language).contains(normalizedQuery, ignoreCase = true)
                }
                if (matching.isNotEmpty()) sec.copy(tiles = matching) else null
            }
        }
    }

    val filteredExtraTools = remember(normalizedQuery, language) {
        if (normalizedQuery.isBlank()) {
            DashboardCatalog.additionalToolCards
        } else {
            DashboardCatalog.additionalToolCards.filter { tile ->
                L10n.t(tile.titleKey, language).contains(normalizedQuery, ignoreCase = true) ||
                    L10n.t(tile.subKey, language).contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    val dashboardBackgroundColor = if (isDarkTheme) RoyalMidnightBg else LivingEarthForestGreen
    val timeGreetingKey = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "le_greeting_morning"
            hour < 17 -> "le_greeting_afternoon"
            else -> "le_greeting_evening"
        }
    }
    val cleanFarmerName = remember(farmerName) {
        val trimmed = farmerName.trim()
        if (trimmed.isBlank() || trimmed.equals("Farmer", ignoreCase = true) || trimmed.equals("Guest", ignoreCase = true)) {
            ""
        } else {
            trimmed
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = dashboardBackgroundColor
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.bg_sunrise_golden_paddy),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_sunrise_background")
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDarkTheme) {
                                listOf(
                                    Color(0xD4031A12),
                                    Color(0xE0031B13),
                                    Color(0xF002130D)
                                )
                            } else {
                                listOf(
                                    Color(0xB80E3827),
                                    Color(0xD1103D2B),
                                    Color(0xEB0B2D1F)
                                )
                            }
                        )
                    )
            )
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                val availableWidth = maxWidth.coerceAtMost(940.dp)
                val isNarrow = availableWidth < 360.dp
                val columns = when {
                    availableWidth >= 600.dp -> 4
                    availableWidth >= 310.dp -> 3
                    else -> 2
                }
                val horizontalPad = if (isNarrow) 12.dp else 16.dp
                val gridIconSize = when {
                    availableWidth >= 600.dp -> 80.dp
                    availableWidth < 340.dp -> 68.dp
                    else -> 74.dp
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 940.dp)
                        .testTag("home_lazy_column"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Living Earth Header (Brand Identity, Emotional Message, Warm Time Greeting, Language & Search)
                    item {
                        Surface(
                            color = LivingEarthForestGreen.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, LivingEarthChampagneGold.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_royal_header")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                LivingEarthForestGreen.copy(alpha = 0.96f),
                                                Color(0xFF0C3122).copy(alpha = 0.96f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = horizontalPad, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .border(1.8.dp, LivingEarthChampagneGold, CircleShape)
                                                .background(LivingEarthForestGreen),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_krishak_sathi_logo),
                                                contentDescription = "KRISHAK SATHI Logo",
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = L10n.t("app_title", language).uppercase(),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 1.sp,
                                                color = LivingEarthChampagneGold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = L10n.t("le_emotional_brand_msg", language),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = LivingEarthWarmIvory,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(modifier = Modifier.size(48.dp)) {
                                            IconButton(
                                                onClick = { showNotificationsDialog = true },
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(RoyalGreenCardBg, CircleShape)
                                                    .border(1.dp, LivingEarthChampagneGold.copy(alpha = 0.4f), CircleShape)
                                                    .testTag("home_notifications_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Notifications,
                                                    contentDescription = L10n.t("home_notifications_title", language),
                                                    tint = LivingEarthChampagneGold
                                                )
                                            }
                                            if (unreadAlertCount > 0 || homeWeatherSnapshot?.imdAlertSummary?.isNotBlank() == true) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(8.dp)
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(LivingEarthChampagneGold)
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = onToggleTheme,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .background(RoyalGreenCardBg, CircleShape)
                                                .border(1.dp, RoyalBorder, CircleShape)
                                                .testTag("home_theme_toggle_btn")
                                        ) {
                                            Icon(
                                                imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                                contentDescription = if (isDarkTheme) L10n.t("theme_toggle_white", language) else L10n.t("theme_toggle_black", language),
                                                tint = LivingEarthSoftMint
                                            )
                                        }

                                        IconButton(
                                            onClick = onProfileClick,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .background(LivingEarthEmerald, CircleShape)
                                                .border(1.5.dp, LivingEarthChampagneGold.copy(alpha = 0.75f), CircleShape)
                                                .testTag("home_profile_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = L10n.t("profile", language),
                                                tint = LivingEarthPureWhite
                                            )
                                        }
                                    }
                                }

                                // Personalized Warm Time-of-Day Greeting
                                Text(
                                    text = buildString {
                                        if (cleanFarmerName.isNotEmpty()) {
                                            append(cleanFarmerName)
                                            append(" — ")
                                        }
                                        append(L10n.t(timeGreetingKey, language))
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = LivingEarthPureWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("home_greeting_text")
                                )

                                // Connectivity Status & Cloud Sync Pill
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    NetworkStatusPill(
                                        snapshot = networkStatus,
                                        language = language,
                                        onClick = { showNetworkDialog = true }
                                    )
                                    Surface(
                                        color = if (isCloudConnected) RoyalSuccessBg else RoyalGreenCardBg,
                                        border = BorderStroke(1.dp, RoyalBorder),
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier.clickable { showNetworkDialog = true }
                                    ) {
                                        Text(
                                            text = if (isCloudConnected) {
                                                "☁ " + L10n.t("cloud_sync_connected_desc", language)
                                            } else {
                                                "📱 Quick Login"
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isCloudConnected) RoyalSuccessText else LivingEarthChampagneGold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                if (UserSessionManager.hasApprovedPartnerRole(context)) {
                                    Surface(
                                        color = LivingEarthEmerald,
                                        border = BorderStroke(1.dp, LivingEarthChampagneGold),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable { onOpenPartnerDashboard() }
                                            .testTag("home_switch_partner_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = when (language) {
                                                    AppLanguage.BENGALI -> "পার্টনার ড্যাশবোর্ডে যান (Verified Partner)"
                                                    AppLanguage.HINDI -> "पार्टनर डैशबोर्ड पर जाएँ (Verified Partner)"
                                                    AppLanguage.ENGLISH -> "Switch to Partner Dashboard (Verified)"
                                                },
                                                color = LivingEarthPureWhite,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                tint = LivingEarthChampagneGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // Language Switcher Quick Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppLanguage.values().forEach { lang ->
                                        val selected = language == lang
                                        val shortLabel = when (lang) {
                                            AppLanguage.BENGALI -> "বাংলা"
                                            AppLanguage.HINDI -> "हिन्दी"
                                            AppLanguage.ENGLISH -> "English"
                                        }
                                        Surface(
                                            color = if (selected) LivingEarthEmerald else RoyalGreenCardBg,
                                            border = BorderStroke(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) LivingEarthChampagneGold else RoyalBorder
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 44.dp)
                                                .clickable { onLanguageChange(lang) }
                                                .testTag("home_lang_${lang.code}")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = shortLabel,
                                                    color = if (selected) LivingEarthChampagneGold else LivingEarthSoftMint,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                // Search Bar across Services & Crops
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = {
                                        Text(
                                            text = L10n.t("dash_search_hint", language),
                                            color = RoyalTextSecondary,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = L10n.t("dash_search_hint", language),
                                            tint = LivingEarthChampagneGold
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = { searchQuery = "" },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Clear,
                                                    contentDescription = "Clear search",
                                                    tint = RoyalTextSecondary
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = royalOutlinedTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_search_input")
                                )
                            }
                        }
                    }

                    // Offline Mode Banner when connectivity drops
                    if (!networkStatus.isOnline) {
                        item {
                            OfflineModeBanner(
                                language = language,
                                onRetryCheck = { NetworkConnectivityMonitor.refreshNow(context) },
                                modifier = Modifier.padding(horizontal = horizontalPad)
                            )
                        }
                    }

                    // 2. Photographic Living Earth Hero, Farmer's Daily Companion, Sathi AI & 12 Core Services
                    if (normalizedQuery.isBlank()) {
                        item {
                            LivingEarthHeroBanner(
                                language = language,
                                horizontalPad = horizontalPad,
                                onAskSathiClick = { onCardClick("ai") },
                                onViewMyFarmClick = { onCardClick("crops") },
                                onBannerClick = { onOpenPlantKingdom() }
                            )
                        }

                        item {
                            FarmerDailyCompanionPanel(
                                language = language,
                                horizontalPad = horizontalPad,
                                isDarkTheme = isDarkTheme,
                                weatherSnapshot = homeWeatherSnapshot,
                                farmPlots = farmPlots,
                                farmerCrops = farmerCrops,
                                calendarTasks = calendarTasks,
                                inboxAlerts = inboxAlerts,
                                onWeatherClick = { onCardClick("weather") },
                                onOpenMyFarmClick = { onCardClick("crops") },
                                onAddCropClick = onAddCropClick
                            )
                        }

                        item {
                            SathiAiCompanionPanel(
                                language = language,
                                horizontalPad = horizontalPad,
                                isDarkTheme = isDarkTheme,
                                onVoiceAskClick = onVoiceClick,
                                onPhotoCheckClick = { onCardClick("problem") },
                                onQuickActionClick = { routeId -> onCardClick(routeId) },
                                onAskWithPrompt = onOpenSathiWithPrompt
                            )
                        }

                        item {
                            PromoBannerCarousel(
                                currentLanguage = language,
                                onCardClick = onCardClick,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }

                // 4. Empty search notice if query yields nothing
                if (normalizedQuery.isNotBlank() && filteredSections.isEmpty() && filteredExtraTools.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isDarkTheme) RoyalGreenCardBg else EarthSurfaceWhite),
                            border = BorderStroke(1.dp, if (isDarkTheme) RoyalBorder else EarthCardBorder)
                        ) {
                            Text(
                                text = L10n.t("dash_search_empty", language),
                                color = if (isDarkTheme) RoyalTextPrimary else EarthInkPrimary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                }

                // 5. Four Categorized Dashboard Sections (Crop Help, Land/Legal, Schemes/Subsidy, Machinery/Marketplace)
                filteredSections.forEach { section ->
                    item(key = "header_${section.sectionId}") {
                        SectionHeadingRow(
                            title = L10n.t(section.titleKey, language),
                            subtitle = L10n.t(section.subKey, language),
                            badgeText = "${section.tiles.size}",
                            modifier = Modifier.padding(horizontal = horizontalPad, vertical = 2.dp)
                        )
                    }

                    items(
                        items = section.tiles.chunked(columns),
                        key = { chunk -> "sec_${section.sectionId}_${chunk.first().id}" }
                    ) { rowCards ->
                        EarthyDashboardTileRow(
                            rowCards = rowCards,
                            columns = columns,
                            language = language,
                            horizontalPad = horizontalPad,
                            isWarmSurface = section.isWarmSurface,
                            isDarkTheme = isDarkTheme,
                            onCardClick = onCardClick,
                            iconSize = gridIconSize
                        )
                    }
                }

                // 6. More Smart Farming Tools (Preserving all legacy quick shortcuts & testTags)
                if (filteredExtraTools.isNotEmpty()) {
                    item {
                        SectionHeadingRow(
                            title = L10n.t("dash_other_tools_title", language),
                            subtitle = L10n.t("home_more_services_title", language),
                            badgeText = "${filteredExtraTools.size}",
                            modifier = Modifier.padding(horizontal = horizontalPad, vertical = 2.dp)
                        )
                    }

                    items(
                        items = filteredExtraTools.chunked(columns),
                        key = { chunk -> "extra_${chunk.first().id}" }
                    ) { rowCards ->
                        EarthyDashboardTileRow(
                            rowCards = rowCards,
                            columns = columns,
                            language = language,
                            horizontalPad = horizontalPad,
                            isWarmSurface = false,
                            isDarkTheme = isDarkTheme,
                            onCardClick = onCardClick,
                            iconSize = gridIconSize
                        )
                    }
                }

                // 7. Popular Crops Horizontal Showcase
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = L10n.t("home_popular_crops_title", language),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = RoyalTextPrimary
                            )
                            TextButton(
                                onClick = { onCardClick("crops") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = L10n.t("home_popular_crops_view_all", language),
                                    color = RoyalSoftGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = RoyalSoftGold,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(popularCrops, key = { it.cropId }) { crop ->
                                Card(
                                    modifier = Modifier
                                        .width(154.dp)
                                        .clickable { onOpenCropDetail(crop) }
                                        .testTag("home_popular_crop_${crop.cropId}"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isDarkTheme) RoyalGreenCardBg else EarthSurfaceWhite
                                    ),
                                    border = BorderStroke(1.dp, if (isDarkTheme) RoyalBorder else EarthCardBorder),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        CropThumbnailVisual(
                                            crop = crop,
                                            lang = language,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(92.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = crop.getName(language),
                                            color = if (isDarkTheme) RoyalTextPrimary else EarthInkPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Surface(
                                            color = RoyalGreenSecondaryBg,
                                            border = BorderStroke(1.dp, RoyalBorder),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = crop.getBestSeason(language),
                                                color = RoyalSoftGold,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. Seasonal Farming Guide Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad, vertical = 4.dp)
                            .testTag("home_seasonal_guide_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.WbSunny,
                                        contentDescription = null,
                                        tint = RoyalGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = L10n.t("home_seasonal_guide_title", language),
                                        color = RoyalGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                                Surface(
                                    color = RoyalGreenEmerald,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = L10n.t("home_seasonal_guide_badge", language),
                                        color = RoyalTextPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = L10n.t("home_seasonal_guide_headline", language),
                                color = RoyalTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                lineHeight = 22.sp
                            )
                            Text(
                                text = L10n.t("home_seasonal_guide_desc", language),
                                color = RoyalTextSecondary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                            Button(
                                onClick = { onCardClick("resource_library") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalGreenEmerald,
                                    contentColor = RoyalTextPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = L10n.t("home_seasonal_guide_cta", language),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = RoyalSoftGold,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // 9. Latest Agricultural Updates
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad, vertical = 4.dp)
                            .testTag("home_updates_section"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeadingRow(
                            title = L10n.t("home_updates_title", language),
                            subtitle = null,
                            badgeText = "LIVE",
                            isGold = true
                        )
                        val updates = listOf(
                            Triple("home_update_1_tag", "home_update_1_title", "home_update_1_desc") to "market",
                            Triple("home_update_2_tag", "home_update_2_title", "home_update_2_desc") to "govt_schemes",
                            Triple("home_update_3_tag", "home_update_3_title", "home_update_3_desc") to "medicine"
                        )
                        updates.forEach { (keys, targetCardId) ->
                            val (tagKey, titleKey, descKey) = keys
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCardClick(targetCardId) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                                border = BorderStroke(1.dp, RoyalBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(RoyalGreenSecondaryBg, CircleShape)
                                            .border(1.dp, RoyalBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Campaign,
                                            contentDescription = null,
                                            tint = RoyalSoftGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            color = RoyalGreenEmerald.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = L10n.t(tagKey, language),
                                                color = RoyalSoftGold,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = L10n.t(titleKey, language),
                                            color = RoyalTextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = L10n.t(descKey, language),
                                            color = RoyalTextSecondary,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = RoyalGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 10. Daily Farming Tips
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad, vertical = 4.dp)
                            .testTag("home_tips_section"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalGreenSecondaryBg),
                        border = BorderStroke(1.dp, RoyalBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = RoyalGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = L10n.t("home_tips_title", language),
                                    color = RoyalGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            listOf("home_tip_1", "home_tip_2", "home_tip_3").forEachIndexed { idx, tipKey ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = RoyalGreenEmerald,
                                        shape = CircleShape,
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${idx + 1}",
                                                color = RoyalSoftGold,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = L10n.t(tipKey, language),
                                        color = RoyalTextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Fair Price & Anti-Fraud Protection Strip
                item {
                    Surface(
                        color = RoyalGreenSecondaryBg,
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad)
                            .clickable { onNavigateLegal(LegalTab.GRIEVANCE_REDRESSAL) }
                            .testTag("home_fair_price_strip")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "🛡 " + L10n.t("home_fair_price_strip", language),
                                color = RoyalSoftGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = RoyalGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 11. Corporate Footer
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    AppFooter(
                        currentLanguage = language,
                        onNavigateAbout = onNavigateAbout,
                        onNavigateContact = onNavigateContact,
                        onNavigateLegal = onNavigateLegal,
                        onNavigateGovtInfo = onNavigateGovtInfo,
                        onNavigateExperts = onNavigateExperts,
                        onNavigateFaq = onNavigateFaq,
                        onNavigateLeadingFarmers = onNavigateLeadingFarmers,
                        onNavigateAgriEvents = onOpenAgriEvents
                    )
                }
            }
            }
        }
    }

    if (showNetworkDialog) {
        NetworkDetailsDialog(
            snapshot = networkStatus,
            isCloudSignedIn = isCloudConnected,
            language = language,
            onConnectGoogle = onConnectGoogleSync,
            onRefreshNetwork = { NetworkConnectivityMonitor.refreshNow(context) },
            onDismiss = { showNetworkDialog = false }
        )
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            containerColor = RoyalGreenCardBg,
            titleContentColor = RoyalGold,
            textContentColor = RoyalTextPrimary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = RoyalGold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = L10n.t("home_notifications_title", language),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val weatherTitle = homeWeatherSnapshot?.let { ws ->
                        "${L10n.t("home_weather", language)}: ${ws.regionLabel}"
                    } ?: L10n.t("home_weather", language)
                    val weatherDesc = homeWeatherSnapshot?.advisorySummary?.takeIf { it.isNotBlank() }
                        ?: L10n.t("home_weather_tap_prompt", language)
                    val roomItems = inboxAlerts.take(2).map { alert ->
                        Triple(alert.title, alert.body, "crops")
                    }
                    val notifs = roomItems + listOf(
                        Triple(weatherTitle, weatherDesc, "weather"),
                        Triple(L10n.t("notif_mandi_title", language), L10n.t("notif_mandi_desc", language), "market"),
                        Triple(L10n.t("notif_scheme_title", language), L10n.t("notif_scheme_desc", language), "govt_schemes")
                    )
                    notifs.forEach { (titleText, descText, routeId) ->
                        Surface(
                            color = RoyalGreenSecondaryBg,
                            border = BorderStroke(1.dp, RoyalBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showNotificationsDialog = false
                                    onCardClick(routeId)
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = titleText,
                                    color = RoyalSoftGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = descText,
                                    color = RoyalTextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showNotificationsDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGreenEmerald,
                        contentColor = RoyalTextPrimary
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(L10n.t("btn_close", language), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun SectionHeadingRow(
    title: String,
    subtitle: String?,
    badgeText: String,
    modifier: Modifier = Modifier,
    isGold: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
                lineHeight = 21.sp,
                color = Color.White
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = Color(0xFFC5D8C4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Surface(
            color = if (isGold) Color(0xFFD4AF37).copy(alpha = 0.2f) else Color(0xFF064E3B),
            border = BorderStroke(1.dp, if (isGold) Color(0xFFD4AF37) else Color(0xFF15803D).copy(alpha = 0.7f)),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = badgeText,
                color = if (isGold) RoyalSoftGold else Color(0xFFC5D8C4),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
