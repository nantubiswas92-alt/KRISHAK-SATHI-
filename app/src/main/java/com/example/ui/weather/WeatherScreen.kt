package com.example.ui.weather

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.session.UserSessionManager
import com.example.data.location.FavouriteFarmRepository
import com.example.data.model.AppLanguage
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Radar
import com.example.data.weather.AdvisoryDeepLinkTarget
import com.example.data.weather.CropStageOption
import com.example.data.weather.FarmLocation
import com.example.data.weather.IrrigationMethodOption
import com.example.data.weather.RadarMetadataSnapshot
import com.example.data.weather.SmartFarmingWeatherAdvisor
import com.example.data.weather.SoilTypeOption
import com.example.data.weather.WeatherFreshnessState
import com.example.data.weather.WeatherLocationProvider
import com.example.data.weather.WeatherRadarRepository
import com.example.data.weather.WeatherRepository
import com.example.data.weather.WeatherSnapshot
import com.example.data.weather.WmoWeatherMapper
import com.example.ui.theme.RoyalAlertBg
import com.example.ui.theme.RoyalAlertText
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalChampagneGold
import com.example.ui.theme.RoyalDeepGreen
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalInfoBg
import com.example.ui.theme.RoyalInfoText
import com.example.ui.theme.RoyalProfileBg
import com.example.ui.theme.RoyalProfileSurface
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalSuccessBg
import com.example.ui.theme.RoyalSuccessText
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.RoyalWarmWhite
import com.example.ui.theme.RoyalWarningBg
import com.example.ui.theme.RoyalWarningText
import com.example.util.L10n
import com.example.util.safeStartActivity
import kotlinx.coroutines.launch
import java.util.Locale

enum class WeatherSectionTab {
    FORECAST,
    RADAR
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherScreen(
    currentLanguage: AppLanguage,
    onBack: () -> Unit,
    userId: String = LocalContext.current.let { UserSessionManager.getSession(it)?.userId ?: "guest" },
    weatherRepository: WeatherRepository? = null,
    radarRepository: WeatherRadarRepository? = null,
    initialSectionTab: WeatherSectionTab = WeatherSectionTab.FORECAST,
    onNavigateTarget: (AdvisoryDeepLinkTarget, String?) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val effectiveUserId = userId.ifBlank { "guest" }
    val repo = remember(context, weatherRepository) { weatherRepository ?: WeatherRepository(context) }
    val radarRepo = remember(context, radarRepository) { radarRepository ?: WeatherRadarRepository(context) }
    val farmRepo = remember(context) { FavouriteFarmRepository(context) }
    val locationProvider = remember(context) { WeatherLocationProvider(context) }
    val scope = rememberCoroutineScope()

    val savedLocations by remember(repo, effectiveUserId) {
        repo.observeSavedLocations(effectiveUserId)
    }.collectAsState(initial = emptyList())
    val favouriteFarms by remember(farmRepo, effectiveUserId) {
        farmRepo.observeFavouriteFarms(effectiveUserId)
    }.collectAsState(initial = emptyList())

    var activeSection by remember { mutableStateOf(initialSectionTab) }
    var activeLocation by remember { mutableStateOf<FarmLocation?>(null) }
    var snapshot by remember { mutableStateOf<WeatherSnapshot?>(null) }
    var radarSnapshot by remember { mutableStateOf<RadarMetadataSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var isLoadingRadar by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var locationDeniedMessage by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }

    var selectedCropId by remember { mutableStateOf("rice_paddy") }
    var selectedStage by remember { mutableStateOf(CropStageOption.VEGETATIVE) }
    var selectedSoil by remember { mutableStateOf(SoilTypeOption.LOAM) }
    var selectedIrrigation by remember { mutableStateOf(IrrigationMethodOption.RAINFED) }
    var hasNotifPerm by remember { mutableStateOf(locationProvider.hasNotificationPermission()) }

    BackHandler(enabled = activeSection == WeatherSectionTab.RADAR) {
        activeSection = WeatherSectionTab.FORECAST
    }

    fun loadRadar(forceRefresh: Boolean) {
        scope.launch {
            isLoadingRadar = true
            radarSnapshot = radarRepo.getRadarMetadata(forceRefresh = forceRefresh)
            isLoadingRadar = false
        }
    }

    fun loadForLocation(loc: FarmLocation, forceRefresh: Boolean) {
        activeLocation = loc
        selectedSoil = loc.soilType
        selectedIrrigation = loc.irrigationMethod
        scope.launch {
            isLoading = true
            statusBanner = null
            val result = repo.getWeatherForLocation(loc, currentLanguage, forceRefresh = forceRefresh)
            snapshot = result
            isLoading = false
        }
        if (activeSection == WeatherSectionTab.RADAR || forceRefresh) {
            loadRadar(forceRefresh = forceRefresh)
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            locationDeniedMessage = false
            scope.launch {
                isLoading = true
                val gpsRes = repo.detectAndSaveCurrentGpsLocation(effectiveUserId)
                if (gpsRes.isSuccess) {
                    val loc = gpsRes.getOrThrow()
                    loadForLocation(loc, forceRefresh = true)
                } else {
                    isLoading = false
                    statusBanner = gpsRes.exceptionOrNull()?.localizedMessage
                        ?: L10n.t("weather_gps_unavailable_msg", currentLanguage)
                }
            }
        } else {
            locationDeniedMessage = true
            showLocationDialog = true
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    // Seed initial location from saved plots without silently guessing
    LaunchedEffect(effectiveUserId, savedLocations) {
        if (activeLocation == null) {
            val initialLoc = savedLocations.firstOrNull { it.isDefault }
                ?: savedLocations.firstOrNull()
                ?: repo.ensureDefaultLocation(
                    userId = effectiveUserId,
                    profileDistrictHint = null
                )
            if (initialLoc != null) {
                loadForLocation(initialLoc, forceRefresh = false)
            } else if (locationProvider.hasLocationPermission()) {
                val gpsRes = repo.detectAndSaveCurrentGpsLocation(effectiveUserId)
                gpsRes.getOrNull()?.let { loadForLocation(it, forceRefresh = false) }
            }
        } else {
            val updated = savedLocations.firstOrNull { it.id == activeLocation?.id }
            if (updated != null && updated != activeLocation) {
                activeLocation = updated
            }
        }
    }

    LaunchedEffect(activeSection) {
        if (activeSection == WeatherSectionTab.RADAR && radarSnapshot == null && !isLoadingRadar) {
            loadRadar(forceRefresh = false)
        }
    }

    val advisories = remember(snapshot, selectedCropId, selectedStage, selectedSoil, selectedIrrigation, currentLanguage) {
        snapshot?.let {
            SmartFarmingWeatherAdvisor.generateAdvisories(
                snapshot = it,
                cropName = selectedCropId,
                cropStage = selectedStage,
                soilType = selectedSoil,
                irrigationMethod = selectedIrrigation,
                language = currentLanguage
            )
        }.orEmpty()
    }

    Scaffold(
        containerColor = RoyalProfileBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = RoyalDeepGreen, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (activeSection == WeatherSectionTab.RADAR) {
                                activeSection = WeatherSectionTab.FORECAST
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("weather_back_btn")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RoyalWarmWhite)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeSection == WeatherSectionTab.RADAR) {
                                L10n.t("weather_tab_radar", currentLanguage)
                            } else {
                                L10n.t("weather_title", currentLanguage)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = RoyalWarmWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeLocation?.displayTitle() ?: L10n.t("weather_no_location_short", currentLanguage),
                            color = RoyalSoftGold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            if (activeSection == WeatherSectionTab.RADAR) {
                                loadRadar(forceRefresh = true)
                            }
                            activeLocation?.let { loadForLocation(it, forceRefresh = true) }
                                ?: run { showLocationDialog = true }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("weather_refresh_btn")
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh Weather", tint = RoyalChampagneGold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(RoyalProfileBg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Multi-Location & GPS Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weather_location_controls_bar")
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            gpsPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSoftGold),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("weather_use_gps_btn")
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L10n.t("weather_use_gps_btn", currentLanguage), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { showLocationDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = RoyalWarmWhite),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("weather_add_location_btn")
                    ) {
                        Icon(Icons.Default.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L10n.t("weather_add_location_btn", currentLanguage), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    savedLocations.forEach { loc ->
                        val isSelected = loc.id == activeLocation?.id
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                scope.launch { repo.setDefaultLocation(effectiveUserId, loc.id) }
                                loadForLocation(loc, forceRefresh = false)
                            },
                            leadingIcon = {
                                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            trailingIcon = if (savedLocations.size > 1) {
                                {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                repo.deleteFarmLocation(effectiveUserId, loc.id)
                                                if (activeLocation?.id == loc.id) {
                                                    activeLocation = null
                                                    snapshot = null
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                                    }
                                }
                            } else null,
                            label = { Text(loc.label, fontSize = 12.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalChampagneGold,
                                selectedLabelColor = RoyalProfileBg,
                                selectedLeadingIconColor = RoyalProfileBg,
                                containerColor = RoyalProfileSurface,
                                labelColor = RoyalWarmWhite
                            ),
                            modifier = Modifier.testTag("weather_saved_loc_${loc.id}")
                        )
                    }
                }

                // Forecast vs Live Weather Radar Section Switcher
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RoyalProfileSurface,
                    border = BorderStroke(1.dp, RoyalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val isForecast = activeSection == WeatherSectionTab.FORECAST
                        Button(
                            onClick = { activeSection = WeatherSectionTab.FORECAST },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isForecast) RoyalGreenEmerald else Color.Transparent,
                                contentColor = if (isForecast) RoyalWarmWhite else RoyalTextSecondary
                            ),
                            border = if (isForecast) BorderStroke(1.dp, RoyalChampagneGold) else null,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("weather_tab_forecast")
                        ) {
                            Text(
                                text = L10n.t("weather_tab_forecast", currentLanguage),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { activeSection = WeatherSectionTab.RADAR },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isForecast) RoyalGreenEmerald else Color.Transparent,
                                contentColor = if (!isForecast) RoyalWarmWhite else RoyalTextSecondary
                            ),
                            border = if (!isForecast) BorderStroke(1.dp, RoyalChampagneGold) else null,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("weather_tab_radar")
                        ) {
                            Icon(Icons.Default.Radar, contentDescription = null, tint = RoyalChampagneGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = L10n.t("weather_tab_radar", currentLanguage),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (activeSection == WeatherSectionTab.RADAR) {
                    WeatherRadarSection(
                        currentLanguage = currentLanguage,
                        activeLocation = activeLocation,
                        weatherSnapshot = snapshot,
                        radarSnapshot = radarSnapshot,
                        isLoadingRadar = isLoadingRadar,
                        onRefreshRadar = { loadRadar(forceRefresh = true) },
                        onOpenLocationPicker = { showLocationDialog = true },
                        onRequestGps = {
                            gpsPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        onAskAiWithWeather = {
                            onNavigateTarget(AdvisoryDeepLinkTarget.FARMER_AI, selectedCropId)
                        }
                    )
                } else {
                // Location Permission Denied or No Location Setup Card
                if (activeLocation == null || locationDeniedMessage) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalProfileSurface),
                        border = BorderStroke(1.dp, RoyalChampagneGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("weather_location_setup_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = L10n.t("weather_setup_prompt_title", currentLanguage),
                                color = RoyalChampagneGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = if (locationDeniedMessage) {
                                    L10n.t("weather_location_denied_msg", currentLanguage)
                                } else {
                                    L10n.t("weather_setup_prompt_body", currentLanguage)
                                },
                                color = RoyalWarmWhite,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                            Button(
                                onClick = { showLocationDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("weather_manual_pick_cta")
                            ) {
                                Text(L10n.t("weather_choose_state_district_btn", currentLanguage), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (!statusBanner.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RoyalWarningBg,
                        border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(statusBanner.orEmpty(), color = RoyalWarningText, fontSize = 12.5.sp, modifier = Modifier.padding(12.dp))
                    }
                }

                // Loading Spinner
                if (isLoading && snapshot == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = RoyalChampagneGold)
                            Text(L10n.t("weather_loading_live", currentLanguage), color = RoyalSoftGold, fontSize = 13.sp)
                        }
                    }
                }

                val snap = snapshot
                if (snap != null) {
                    // Freshness, Source, Observation vs Model Badge & Error Bar
                    val (freshBg, freshFg, freshLabel) = when (snap.freshness) {
                        WeatherFreshnessState.LIVE -> Triple(RoyalSuccessBg, RoyalSuccessText, L10n.t("weather_badge_live", currentLanguage))
                        WeatherFreshnessState.CACHED_FRESH -> Triple(RoyalInfoBg, RoyalInfoText, L10n.t("weather_badge_cached_fresh", currentLanguage))
                        WeatherFreshnessState.CACHED_STALE -> Triple(RoyalWarningBg, RoyalWarningText, L10n.t("weather_badge_cached_stale", currentLanguage))
                        WeatherFreshnessState.UNAVAILABLE -> Triple(RoyalAlertBg, RoyalAlertText, L10n.t("weather_badge_unavailable", currentLanguage))
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RoyalProfileSurface,
                        border = BorderStroke(1.dp, freshFg.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("weather_source_metadata_bar")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = RoundedCornerShape(50), color = freshBg) {
                                        Text(
                                            text = freshLabel,
                                            color = freshFg,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (snap.isModelForecast) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = RoyalGreenSecondaryBg,
                                            border = BorderStroke(1.dp, RoyalSoftGold.copy(alpha = 0.5f)),
                                            modifier = Modifier.testTag("weather_model_forecast_badge")
                                        ) {
                                            Text(
                                                text = L10n.t("weather_model_forecast_badge", currentLanguage),
                                                color = RoyalSoftGold,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.5.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = snap.sourceName,
                                    color = RoyalSoftGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${L10n.t("weather_last_updated_label", currentLanguage)}: ${WeatherRepository.formatTimestamp(snap.fetchedAtMillis)} • ${L10n.t("weather_valid_until_label", currentLanguage)}: ${snap.forecastValidUntilIso.take(10).ifBlank { "7 days" }}",
                                color = RoyalTextSecondary,
                                fontSize = 11.5.sp
                            )
                            Text(
                                text = L10n.t("weather_model_vs_observed_note", currentLanguage),
                                color = RoyalTextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    if (!snap.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RoyalAlertBg,
                            border = BorderStroke(1.dp, RoyalAlertText.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weather_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${L10n.t("weather_error_prefix", currentLanguage)}: ${snap.errorMessage}",
                                    color = RoyalAlertText,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = { activeLocation?.let { loadForLocation(it, forceRefresh = true) } },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(L10n.t("weather_retry_btn", currentLanguage), color = RoyalWarmWhite, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    val cur = snap.current
                    if (cur != null) {
                        val visualType = WmoWeatherMapper.toVisualType(cur.weatherCode, cur.isDay)
                        val conditionText = WmoWeatherMapper.getConditionLabel(cur.weatherCode, currentLanguage)
                        val windCompass = cur.windDirectionDeg?.let { WmoWeatherMapper.getWindCompassLabel(it, currentLanguage) }.orEmpty()

                        // Hero Live Weather Card
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                            border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weather_hero_card")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.verticalGradient(listOf(RoyalDeepGreen, RoyalGreenCardBg)))
                                    .padding(18.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = snap.location.displayTitle(),
                                                color = RoyalSoftGold,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.5.sp
                                            )
                                            Text(
                                                text = "${cur.tempC.toInt()}°C",
                                                color = RoyalWarmWhite,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 44.sp
                                            )
                                            Text(
                                                text = "$conditionText • ${L10n.t("weather_feels_like", currentLanguage)} ${cur.feelsLikeC.toInt()}°C",
                                                color = RoyalWarmWhite,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        AnimatedWeatherArtwork(
                                            visualType = visualType,
                                            modifier = Modifier.size(92.dp)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (cur.sunriseIso.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(Icons.Default.WbTwilight, contentDescription = null, tint = RoyalChampagneGold, modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = "${L10n.t("weather_sunrise", currentLanguage)} ${cur.sunriseIso.takeLast(5)}  •  ${L10n.t("weather_sunset", currentLanguage)} ${cur.sunsetIso.takeLast(5)}",
                                                    color = RoyalTextSecondary,
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Live Weather Radar Quick Launch Card inside Forecast view
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = RoyalProfileSurface),
                            border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weather_open_radar_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Radar,
                                    contentDescription = null,
                                    tint = RoyalChampagneGold,
                                    modifier = Modifier.size(34.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = L10n.t("weather_open_radar_card_title", currentLanguage),
                                        color = RoyalWarmWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = L10n.t("weather_open_radar_card_sub", currentLanguage),
                                        color = RoyalTextSecondary,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                                Button(
                                    onClick = { activeSection = WeatherSectionTab.RADAR },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = RoyalWarmWhite),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("weather_open_radar_btn")
                                ) {
                                    Text(L10n.t("weather_open_radar_btn", currentLanguage), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Detailed Metrics Grid
                        val unavailableLabel = L10n.t("weather_value_unavailable", currentLanguage)
                        val rainMainValue = cur.rainProbabilityPct?.let { "$it%" }
                            ?: cur.precipitationMm?.let { "${String.format(Locale.US, "%.1f", it)} mm" }
                            ?: unavailableLabel
                        val rainSubValue = cur.precipitationMm?.let { mm ->
                            val periodLabel = cur.precipPeriodHours?.let {
                                " (${L10n.format("weather_precip_next_hours", currentLanguage, it)})"
                            }.orEmpty()
                            "${String.format(Locale.US, "%.1f", mm)} mm$periodLabel"
                        } ?: unavailableLabel
                        val humidityValue = cur.humidityPct?.let { "$it%" } ?: unavailableLabel
                        val windValue = cur.windSpeedKmh?.let { "${it.toInt()} km/h" } ?: unavailableLabel
                        val windSub = buildList {
                            if (windCompass.isNotBlank()) add(windCompass)
                            cur.windGustsKmh?.let { add("${L10n.t("weather_gusts_short", currentLanguage)} ${it.toInt()}") }
                        }.joinToString(" • ")
                        val cloudValue = cur.cloudCoverPct?.let { "$it%" } ?: unavailableLabel

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = 3
                        ) {
                            WeatherMetricTile(
                                icon = Icons.Default.WaterDrop,
                                label = L10n.t("weather_rain_chance", currentLanguage),
                                value = rainMainValue,
                                subValue = rainSubValue,
                                modifier = Modifier.weight(1f)
                            )
                            WeatherMetricTile(
                                icon = Icons.Default.Thermostat,
                                label = L10n.t("weather_humidity", currentLanguage),
                                value = humidityValue,
                                modifier = Modifier.weight(1f)
                            )
                            WeatherMetricTile(
                                icon = Icons.Default.Air,
                                label = L10n.t("weather_wind_speed", currentLanguage),
                                value = windValue,
                                subValue = windSub,
                                modifier = Modifier.weight(1f)
                            )
                            WeatherMetricTile(
                                icon = Icons.Default.Cloud,
                                label = L10n.t("weather_cloud_cover", currentLanguage),
                                value = cloudValue,
                                modifier = Modifier.weight(1f)
                            )
                            WeatherMetricTile(
                                icon = Icons.Default.Grass,
                                label = L10n.t("weather_soil_moisture_est", currentLanguage),
                                value = cur.modelSoilMoistureM3PerM3?.let { String.format(Locale.US, "%.2f m³/m³", it) } ?: unavailableLabel,
                                subValue = L10n.t("weather_model_estimate_tag", currentLanguage),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Next 24h Field-Work Outlook (IST rain + wind)
                    snap.fieldWork24h?.let { fieldWork ->
                        FieldWork24hSection(
                            summary = fieldWork,
                            currentLanguage = currentLanguage
                        )
                    }

                    // Hourly Forecast + Chart
                    HourlyForecastSection(
                        hourly = snap.hourly,
                        currentLanguage = currentLanguage
                    )

                    // 7-Day Forecast
                    if (snap.daily.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = L10n.t("weather_7day_forecast", currentLanguage),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = RoyalWarmWhite,
                                modifier = Modifier.testTag("weather_7day_header")
                            )
                            snap.daily.forEachIndexed { idx, dayPoint ->
                                DailyForecastCard(dayIndex = idx, point = dayPoint, currentLanguage = currentLanguage)
                            }
                        }
                    }

                    // Official IMD Warnings & Opt-In Alerts
                    ImdAlertsAndNotificationCard(
                        snapshot = snap,
                        alertsOptIn = activeLocation?.alertsOptIn == true,
                        hasNotificationPermission = hasNotifPerm,
                        currentLanguage = currentLanguage,
                        onToggleAlerts = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !locationProvider.hasNotificationPermission()) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            activeLocation?.let { loc ->
                                val updated = loc.copy(alertsOptIn = enable)
                                scope.launch {
                                    repo.saveFarmLocation(updated, setAsDefault = loc.isDefault)
                                    activeLocation = updated
                                }
                            }
                        }
                    )

                    // Smart Farming Weather Advisor (8 Domain Modules A-H)
                    if (advisories.isNotEmpty()) {
                        SmartFarmingAdvisorSection(
                            advisories = advisories,
                            selectedCropId = selectedCropId,
                            selectedStage = selectedStage,
                            selectedSoil = selectedSoil,
                            selectedIrrigation = selectedIrrigation,
                            currentLanguage = currentLanguage,
                            onSelectCrop = { selectedCropId = it },
                            onSelectStage = { selectedStage = it },
                            onSelectSoil = { soil ->
                                selectedSoil = soil
                                activeLocation?.let { loc ->
                                    scope.launch { repo.saveFarmLocation(loc.copy(soilType = soil), setAsDefault = loc.isDefault) }
                                }
                            },
                            onSelectIrrigation = { method ->
                                selectedIrrigation = method
                                activeLocation?.let { loc ->
                                    scope.launch { repo.saveFarmLocation(loc.copy(irrigationMethod = method), setAsDefault = loc.isDefault) }
                                }
                            },
                            onActionClick = onNavigateTarget
                        )
                    }

                    Button(
                        onClick = { onNavigateTarget(AdvisoryDeepLinkTarget.FARMER_AI, selectedCropId) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = RoyalWarmWhite),
                        border = BorderStroke(1.dp, RoyalChampagneGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("weather_ask_ai_btn")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RoyalChampagneGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.t("weather_ask_ai_btn", currentLanguage), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    // Provider Attribution & Licensing Footer (Clickable links)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RoyalGreenSecondaryBg,
                        border = BorderStroke(1.dp, RoyalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = L10n.t("weather_attribution_metno", currentLanguage),
                                color = RoyalChampagneGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clickable {
                                        safeStartActivity(
                                            context,
                                            Intent(Intent.ACTION_VIEW, Uri.parse(snap.providerHomeUrl)),
                                            snap.providerHomeUrl
                                        )
                                    }
                                    .padding(vertical = 4.dp)
                                    .testTag("weather_metno_attribution_btn")
                            )
                            Text(
                                text = snap.attributionText,
                                color = RoyalTextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        safeStartActivity(
                                            context,
                                            Intent(Intent.ACTION_VIEW, Uri.parse(snap.providerLicenseUrl)),
                                            snap.providerLicenseUrl
                                        )
                                    },
                                    border = BorderStroke(1.dp, RoyalSoftGold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("weather_ccby_license_btn")
                                ) {
                                    Text(
                                        text = L10n.t("weather_license_ccby_btn", currentLanguage),
                                        color = RoyalSoftGold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        safeStartActivity(
                                            context,
                                            Intent(Intent.ACTION_VIEW, Uri.parse(snap.officialImdPortalUrl)),
                                            snap.officialImdPortalUrl
                                        )
                                    },
                                    border = BorderStroke(1.dp, RoyalChampagneGold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("weather_footer_imd_btn")
                                ) {
                                    Text(
                                        text = L10n.t("weather_open_imd_btn", currentLanguage),
                                        color = RoyalChampagneGold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }

    if (showLocationDialog) {
        LocationPickerDialog(
            userId = effectiveUserId,
            currentLanguage = currentLanguage,
            onSearchRemote = { query -> repo.searchPlaces(query) },
            onLocationSelected = { picked ->
                showLocationDialog = false
                locationDeniedMessage = false
                scope.launch {
                    val saved = repo.saveFarmLocation(picked, setAsDefault = true)
                    loadForLocation(saved, forceRefresh = true)
                }
            },
            onDismiss = { showLocationDialog = false },
            favouriteFarms = favouriteFarms,
            favouriteFarmRepo = farmRepo,
            onSaveFavouriteFarm = { fav ->
                scope.launch {
                    val res = farmRepo.saveFavouriteFarm(fav)
                    if (res.isSuccess) {
                        statusBanner = L10n.t("fav_farm_saved_msg", currentLanguage)
                    } else if (!UserSessionManager.hasCloudFirebaseSession(context)) {
                        statusBanner = L10n.t("fav_farm_signin_note", currentLanguage)
                    } else {
                        statusBanner = res.exceptionOrNull()?.localizedMessage
                    }
                }
            },
            onDeleteFavouriteFarm = { farmId ->
                scope.launch {
                    val res = farmRepo.deleteFavouriteFarm(farmId)
                    if (res.isFailure) {
                        statusBanner = res.exceptionOrNull()?.localizedMessage
                    }
                }
            }
        )
    }
}
