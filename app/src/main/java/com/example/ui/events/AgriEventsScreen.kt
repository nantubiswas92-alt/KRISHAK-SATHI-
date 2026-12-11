package com.example.ui.events

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AgriEventCategory
import com.example.data.model.AgriEventItem
import com.example.data.model.AppLanguage
import com.example.data.model.DownloadFileFormat
import com.example.data.model.EventGalleryCategory
import com.example.data.model.EventPhotoAsset
import com.example.data.model.EventRegionFocus
import com.example.data.model.PosterTheme
import com.example.data.remote.AgriEventsRepository
import com.example.ui.theme.LivingEarthChampagneGold
import com.example.ui.theme.LivingEarthEmerald
import com.example.ui.theme.LivingEarthForestGreen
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
import com.example.util.AgriEventDownloadManager
import com.example.util.ExportedFileResult
import com.example.util.L10n
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AgriEventsScreen(
    language: AppLanguage,
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { AgriEventsRepository(context) }
    val isAdmin = remember { UserSessionManager.isAdmin(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val publicEvents by remember(repository) { repository.observeEvents(includeUnpublished = false) }.collectAsState(initial = repository.getCurrentEvents())
    val adminEvents by remember(repository) { repository.observeEvents(includeUnpublished = true) }.collectAsState(initial = repository.getCurrentEvents(includeUnpublished = true))
    val publicPhotos by remember(repository) { repository.observeGalleryPhotos(includeRestricted = false) }.collectAsState(initial = repository.getCurrentPhotos())
    val adminPhotos by remember(repository) { repository.observeGalleryPhotos(includeRestricted = true) }.collectAsState(initial = repository.getCurrentPhotos(includeRestricted = true))
    val videos by remember(repository) { repository.observeVideos(includeUnpublished = false) }.collectAsState(initial = repository.getCurrentVideos())
    val topicSubs by remember(repository) { repository.observeTopicSubscriptions() }.collectAsState(initial = repository.getTopicSubscriptions())

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, if (isAdmin) 7 else 6)) }
    val tabRowState = rememberLazyListState()
    val bodyListState = rememberLazyListState()
    LaunchedEffect(activeTab) {
        tabRowState.scrollToItem(activeTab)
        bodyListState.scrollToItem(0)
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AgriEventCategory?>(null) }
    var selectedRegion by remember { mutableStateOf<EventRegionFocus?>(null) }
    var selectedGalleryCategory by remember { mutableStateOf<EventGalleryCategory?>(null) }

    var selectedEventForDetail by remember { mutableStateOf<AgriEventItem?>(null) }
    var selectedPhotoForPreview by remember { mutableStateOf<EventPhotoAsset?>(null) }
    var posterStudioEventId by remember { mutableStateOf<String?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var lastExported by remember { mutableStateOf<ExportedFileResult?>(null) }

    fun showFeedback(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun handleExportResult(res: Result<ExportedFileResult>, customSuccessMsg: String? = null) {
        res.onSuccess { exported ->
            lastExported = exported
            showFeedback(customSuccessMsg ?: "${L10n.t("le_events_export_ready", language)} ${exported.fileName}")
        }.onFailure { err ->
            showFeedback(err.message ?: "Export failed.")
        }
    }

    val filteredEvents = remember(publicEvents, searchQuery, selectedCategory, selectedRegion, language) {
        val q = searchQuery.trim()
        publicEvents.filter { ev ->
            val matchCat = selectedCategory == null || ev.category() == selectedCategory
            val matchReg = selectedRegion == null || ev.regionFocus() == selectedRegion
            val matchQ = q.isBlank() ||
                ev.getTitle(language).contains(q, ignoreCase = true) ||
                ev.getSubtitle(language).contains(q, ignoreCase = true) ||
                ev.getVenue(language).contains(q, ignoreCase = true) ||
                ev.stateName.contains(q, ignoreCase = true) ||
                ev.districtName.contains(q, ignoreCase = true) ||
                ev.getOrganizer(language).contains(q, ignoreCase = true)
            matchCat && matchReg && matchQ
        }
    }

    val filteredPhotos = remember(publicPhotos, selectedGalleryCategory, searchQuery, language) {
        val q = searchQuery.trim()
        publicPhotos.filter { ph ->
            val matchCat = selectedGalleryCategory == null || ph.category() == selectedGalleryCategory
            val matchQ = q.isBlank() ||
                ph.getTitle(language).contains(q, ignoreCase = true) ||
                ph.getDescription(language).contains(q, ignoreCase = true) ||
                ph.category().getTitle(language).contains(q, ignoreCase = true)
            matchCat && matchQ
        }
    }

    val tabs: List<Triple<Int, ImageVector, String>> = buildList {
        add(Triple(0, Icons.Default.Event, L10n.t("le_events_tab_overview", language)))
        add(Triple(1, Icons.Default.CalendarMonth, L10n.t("le_events_tab_calendar", language)))
        add(Triple(2, Icons.Default.PhotoLibrary, L10n.t("le_events_tab_gallery", language)))
        add(Triple(3, Icons.Default.Palette, L10n.t("le_events_tab_posters", language)))
        add(Triple(4, Icons.Default.Download, L10n.t("le_events_tab_downloads", language)))
        add(Triple(5, Icons.Default.VideoLibrary, L10n.t("le_events_tab_videos", language)))
        add(Triple(6, Icons.Default.Notifications, L10n.t("le_events_tab_alerts", language)))
        if (isAdmin) {
            add(Triple(7, Icons.Default.AdminPanelSettings, L10n.t("le_events_tab_admin", language)))
        }
    }

    Scaffold(
        containerColor = RoyalGreenPrimaryBg,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = LivingEarthForestGreen),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("events_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = LivingEarthChampagneGold
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = L10n.t("le_events_home_title", language),
                            color = LivingEarthChampagneGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("events_screen_title")
                        )
                        Text(
                            text = L10n.t("le_events_home_sub", language),
                            color = RoyalTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp)
            ) {
                // Pinned Horizontal Navigation Tab Strip
                LazyRow(
                    state = tabRowState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LivingEarthForestGreen.copy(alpha = 0.72f))
                        .testTag("events_tab_row")
                ) {
                    items(tabs) { (idx, icon, label) ->
                        val selected = activeTab == idx
                        Surface(
                            color = if (selected) LivingEarthEmerald else RoyalGreenCardBg,
                            border = BorderStroke(1.dp, if (selected) LivingEarthChampagneGold else RoyalBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { activeTab = idx }
                                .testTag("events_tab_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (selected) Color.White else LivingEarthChampagneGold,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = label,
                                    color = if (selected) Color.White else RoyalTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    state = bodyListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("agri_events_lazy_column"),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                // Search Bar on Overview & Gallery
                if (activeTab == 0 || activeTab == 2) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(L10n.t("le_events_search_hint", language), fontSize = 12.5.sp, color = RoyalTextSecondary)
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = LivingEarthChampagneGold) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = RoyalTextSecondary)
                                    }
                                }
                            },
                            singleLine = true,
                            colors = royalOutlinedTextFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("events_search_input")
                        )
                    }
                }

                when (activeTab) {
                    // TAB 0: OVERVIEW DIRECTORY & FEATURED
                    0 -> {
                        item {
                            // Summary Welcome & Quick Section Shortcuts Banner
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                                border = BorderStroke(1.2.dp, LivingEarthChampagneGold.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(LivingEarthForestGreen, Color(0xFF146B45))
                                            )
                                        )
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = L10n.t("le_events_home_title", language),
                                        color = LivingEarthChampagneGold,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp
                                    )
                                    Text(
                                        text = when (language) {
                                            AppLanguage.BENGALI -> "শিলিগুড়ি, উত্তরবঙ্গ, পশ্চিমবঙ্গ, সিকিম ও ভারতের গুরুত্বপূর্ণ কৃষি দিবস, ফসল উৎসব, মেলা, প্রিমিয়াম ফটো গ্যালারি এবং অফিসিয়াল পোস্টার ডাউনলোড কেন্দ্র।"
                                            AppLanguage.HINDI -> "सिलीगुड़ी, उत्तर बंगाल, पश्चिम बंगाल, सिक्किम और भारत के महत्वपूर्ण कृषि दिवस, फसल उत्सव, मेले, फोटो गैलरी व आधिकारिक पोस्टर डाउनलोड केंद्र।"
                                            AppLanguage.ENGLISH -> "Siliguri, North Bengal, West Bengal, Sikkim & National agricultural awareness days, harvest festivals, exhibitions, verified photo gallery & downloadable posters."
                                        },
                                        color = RoyalTextPrimary,
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        QuickActionPill(L10n.t("le_events_tab_calendar", language)) { activeTab = 1 }
                                        QuickActionPill("${L10n.t("le_events_tab_gallery", language)} (${publicPhotos.size})") { activeTab = 2 }
                                        QuickActionPill(L10n.t("le_events_tab_posters", language)) { activeTab = 3 }
                                        QuickActionPill(L10n.t("le_events_tab_downloads", language)) { activeTab = 4 }
                                    }
                                }
                            }
                        }

                        // Region Focus Chips (North Bengal & Siliguri prioritized first)
                        item {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedRegion == null,
                                    onClick = { selectedRegion = null },
                                    label = { Text(L10n.t("le_events_all_regions", language), fontSize = 11.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalGreenEmerald,
                                        selectedLabelColor = RoyalSoftGold,
                                        containerColor = RoyalGreenSecondaryBg,
                                        labelColor = RoyalTextSecondary
                                    )
                                )
                                EventRegionFocus.entries.forEach { reg ->
                                    FilterChip(
                                        selected = selectedRegion == reg,
                                        onClick = { selectedRegion = if (selectedRegion == reg) null else reg },
                                        label = { Text(reg.getTitle(language), fontSize = 11.5.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RoyalGreenEmerald,
                                            selectedLabelColor = RoyalSoftGold,
                                            containerColor = RoyalGreenSecondaryBg,
                                            labelColor = RoyalTextSecondary
                                        ),
                                        modifier = Modifier.testTag("events_region_chip_${reg.code.lowercase()}")
                                    )
                                }
                            }
                        }

                        // Category Chips
                        item {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text(L10n.t("le_events_all_categories", language), fontSize = 11.5.sp) }
                                )
                                AgriEventCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                        label = { Text("${cat.emoji} ${cat.getTitle(language)}", fontSize = 11.5.sp) },
                                        modifier = Modifier.testTag("events_cat_chip_${cat.code.lowercase()}")
                                    )
                                }
                            }
                        }

                        // Featured Horizontal Spotlight (if no active query)
                        if (searchQuery.isBlank() && selectedCategory == null && selectedRegion == null) {
                            val featuredList = publicEvents.filter { it.isFeatured }
                            if (featuredList.isNotEmpty()) {
                                item {
                                    Text(
                                        text = L10n.t("le_events_featured_title", language),
                                        color = LivingEarthChampagneGold,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }

                        items(items = filteredEvents, key = { it.id }) { event ->
                            AgriEventCard(
                                event = event,
                                language = language,
                                onClick = { selectedEventForDetail = event },
                                onQuickPoster = {
                                    posterStudioEventId = event.id
                                    activeTab = 3
                                }
                            )
                        }
                    }

                    // TAB 1: INTERACTIVE EVENTS CALENDAR
                    1 -> {
                        item {
                            EventsCalendarTabContent(
                                events = publicEvents,
                                language = language,
                                isExporting = isExporting,
                                onSelectEvent = { selectedEventForDetail = it },
                                onExportCsv = { list ->
                                    scope.launch {
                                        isExporting = true
                                        val res = AgriEventDownloadManager.exportEventsCsv(context, list, language)
                                        isExporting = false
                                        handleExportResult(res)
                                    }
                                },
                                onExportIcs = { ev ->
                                    scope.launch {
                                        isExporting = true
                                        val res = AgriEventDownloadManager.exportEventIcs(context, ev, language)
                                        isExporting = false
                                        handleExportResult(res)
                                    }
                                }
                            )
                        }
                    }

                    // TAB 2: PREMIUM PHOTO GALLERY (All 11 Categories)
                    2 -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = L10n.t("le_events_gallery_title", language),
                                    color = LivingEarthChampagneGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.5.sp
                                )
                                Text(
                                    text = L10n.t("le_events_gallery_sub", language),
                                    color = RoyalTextSecondary,
                                    fontSize = 12.sp
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedGalleryCategory == null,
                                        onClick = { selectedGalleryCategory = null },
                                        label = { Text("${L10n.t("le_events_all_categories", language)} (${publicPhotos.size})", fontSize = 11.sp) }
                                    )
                                    EventGalleryCategory.entries.forEach { cat ->
                                        FilterChip(
                                            selected = selectedGalleryCategory == cat,
                                            onClick = { selectedGalleryCategory = if (selectedGalleryCategory == cat) null else cat },
                                            label = { Text(cat.getTitle(language), fontSize = 11.sp) },
                                            modifier = Modifier.testTag("gallery_cat_${cat.code.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }

                        items(items = filteredPhotos.chunked(2), key = { it.first().id }) { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { photo ->
                                    GalleryPhotoCard(
                                        photo = photo,
                                        language = language,
                                        onClick = { selectedPhotoForPreview = photo },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // TAB 3: EVENT POSTER STUDIO (6 Themes x 5 Formats)
                    3 -> {
                        item {
                            EventPosterStudioTabContent(
                                events = publicEvents,
                                selectedEventId = posterStudioEventId,
                                onSelectEventId = { posterStudioEventId = it },
                                language = language,
                                isExporting = isExporting,
                                onDownloadPoster = { ev, theme, pFmt, fileFmt ->
                                    scope.launch {
                                        isExporting = true
                                        val res = AgriEventDownloadManager.exportPoster(context, ev, language, theme, pFmt, fileFmt)
                                        isExporting = false
                                        handleExportResult(res)
                                    }
                                },
                                onSharePoster = { ev, theme, pFmt ->
                                    scope.launch {
                                        isExporting = true
                                        val res = AgriEventDownloadManager.exportPoster(context, ev, language, theme, pFmt, DownloadFileFormat.PNG)
                                        isExporting = false
                                        res.onSuccess { exported ->
                                            lastExported = exported
                                            AgriEventDownloadManager.shareExportedFile(context, exported, ev.getTitle(language))
                                        }.onFailure { err ->
                                            showFeedback(err.message ?: "Unable to share poster.")
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // TAB 4: FUNCTIONAL DOWNLOAD CENTER (ZIP, CSV, PDF, ICS, Posters)
                    4 -> {
                        item {
                            EventsDownloadCenterTabContent(
                                events = publicEvents,
                                photos = publicPhotos,
                                language = language,
                                isExporting = isExporting,
                                lastExported = lastExported,
                                onDownloadZipPack = {
                                    scope.launch {
                                        isExporting = true
                                        val res = AgriEventDownloadManager.exportBulkZipCollection(
                                            context = context,
                                            events = publicEvents,
                                            photos = publicPhotos,
                                            language = language,
                                            posterTheme = PosterTheme.ROYAL_GREEN_GOLD
                                        )
                                        isExporting = false
                                        handleExportResult(res)
                                    }
                                },
                                onDownloadCsvDirectory = {
                                    scope.launch {
                                        isExporting = true
                                        val res = AgriEventDownloadManager.exportEventsCsv(context, publicEvents, language)
                                        isExporting = false
                                        handleExportResult(res)
                                    }
                                },
                                onDownloadEventPdf = { ev ->
                                    scope.launch {
                                        isExporting = true
                                        val res = AgriEventDownloadManager.exportEventDetailsPdf(context, ev, language)
                                        isExporting = false
                                        handleExportResult(res)
                                    }
                                },
                                onDownloadEventIcs = { ev ->
                                    scope.launch {
                                        isExporting = true
                                        val res = AgriEventDownloadManager.exportEventIcs(context, ev, language)
                                        isExporting = false
                                        handleExportResult(res)
                                    }
                                },
                                onOpenPosterStudioForEvent = { ev ->
                                    posterStudioEventId = ev.id
                                    activeTab = 3
                                },
                                onShareExported = { exported ->
                                    AgriEventDownloadManager.shareExportedFile(context, exported, exported.fileName)
                                }
                            )
                        }
                    }

                    // TAB 5: SHORT EVENT VIDEOS
                    5 -> {
                        item {
                            EventsVideoGalleryTabContent(
                                videos = videos,
                                language = language
                            )
                        }
                    }

                    // TAB 6: EVENT NOTIFICATION SUBSCRIPTIONS
                    6 -> {
                        item {
                            EventsNotificationTopicsTabContent(
                                subscriptions = topicSubs,
                                language = language,
                                onToggleTopic = { topic, checked ->
                                    scope.launch {
                                        repository.setTopicSubscription(topic, checked)
                                        showFeedback("${topic.getTitle(language)}: ${if (checked) "ON" else "OFF"}")
                                    }
                                }
                            )
                        }
                    }

                    // TAB 7: ADMIN CONTENT MANAGEMENT PANEL
                    7 -> {
                        item {
                            AdminEventManagementTabContent(
                                repository = repository,
                                allEvents = adminEvents,
                                allPhotos = adminPhotos,
                                language = language,
                                onFeedbackMessage = { showFeedback(it) }
                            )
                        }
                    }
                }
            }
            }
        }
    }

    selectedEventForDetail?.let { detailEvent ->
        EventDetailsDialog(
            event = detailEvent,
            language = language,
            isExporting = isExporting,
            onOpenPosterStudio = {
                posterStudioEventId = detailEvent.id
                selectedEventForDetail = null
                activeTab = 3
            },
            onDownloadDetailsPdf = {
                scope.launch {
                    isExporting = true
                    val res = AgriEventDownloadManager.exportEventDetailsPdf(context, detailEvent, language)
                    isExporting = false
                    handleExportResult(res)
                }
            },
            onDownloadIcs = {
                scope.launch {
                    isExporting = true
                    val res = AgriEventDownloadManager.exportEventIcs(context, detailEvent, language)
                    isExporting = false
                    handleExportResult(res)
                }
            },
            onAddToDeviceCalendar = {
                val ok = AgriEventDownloadManager.openSystemCalendarInsert(context, detailEvent, language)
                if (!ok) {
                    showFeedback("Unable to open device calendar app.")
                }
            },
            onShareEvent = {
                val shareBody = buildString {
                    appendLine(detailEvent.getTitle(language))
                    appendLine(detailEvent.getDateDisplay(language))
                    appendLine(detailEvent.getVenue(language))
                    if (detailEvent.officialSourceUrl.isNotBlank()) appendLine(detailEvent.officialSourceUrl)
                }
                AgriEventDownloadManager.shareText(context, detailEvent.getTitle(language), shareBody, detailEvent.getTitle(language))
            },
            onDismiss = { selectedEventForDetail = null }
        )
    }

    selectedPhotoForPreview?.let { photo ->
        FullscreenPhotoPreviewDialog(
            photo = photo,
            language = language,
            isExporting = isExporting,
            onDownloadFormat = { fmt ->
                scope.launch {
                    isExporting = true
                    val res = AgriEventDownloadManager.exportGalleryPhoto(context, photo, fmt)
                    isExporting = false
                    handleExportResult(res)
                }
            },
            onSharePhoto = {
                scope.launch {
                    isExporting = true
                    val res = AgriEventDownloadManager.exportGalleryPhoto(context, photo, DownloadFileFormat.JPG)
                    isExporting = false
                    res.onSuccess { exported ->
                        AgriEventDownloadManager.shareExportedFile(context, exported, photo.getTitle(language))
                    }.onFailure { err ->
                        showFeedback(err.message ?: "Share failed.")
                    }
                }
            },
            onDismiss = { selectedPhotoForPreview = null }
        )
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        color = Color(0x33D6B56D),
        border = BorderStroke(1.dp, LivingEarthChampagneGold.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                color = LivingEarthChampagneGold,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp
            )
        }
    }
}
