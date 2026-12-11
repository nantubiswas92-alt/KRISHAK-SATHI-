package com.example.ui.weather

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datasource.CropMasterDatabase
import com.example.data.location.AdminLocationBlock
import com.example.data.location.AdminLocationDistrict
import com.example.data.location.AdminLocationState
import com.example.data.location.AdminLocationVillage
import com.example.data.location.AdministrativeLocationCatalog
import com.example.data.location.FavouriteFarm
import com.example.data.location.FavouriteFarmRepository
import com.example.data.model.AppLanguage
import com.example.data.weather.AdvisoryDeepLinkTarget
import com.example.data.weather.AdvisoryStatusLevel
import com.example.data.weather.AlertSeverity
import com.example.data.weather.CropStageOption
import com.example.data.weather.FarmLocation
import com.example.data.weather.FarmWeatherAdvisoryItem
import com.example.data.weather.ImdAuthorizationStatus
import com.example.data.weather.IndiaLocationCatalog
import com.example.data.weather.IrrigationMethodOption
import com.example.data.weather.LocationSourceType
import com.example.data.weather.SoilTypeOption
import com.example.data.weather.WeatherSnapshot
import com.example.ui.theme.RoyalAlertBg
import com.example.ui.theme.RoyalAlertText
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalChampagneGold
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
import com.example.ui.theme.royalOutlinedTextFieldColors
import com.example.util.L10n
import com.example.util.safeStartActivity
import kotlinx.coroutines.launch

@Composable
fun ImdAlertsAndNotificationCard(
    snapshot: WeatherSnapshot?,
    alertsOptIn: Boolean,
    hasNotificationPermission: Boolean,
    currentLanguage: AppLanguage,
    onToggleAlerts: (Boolean) -> Unit
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalProfileSurface),
        border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weather_imd_alerts_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = RoyalChampagneGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = L10n.t("weather_imd_alerts_title", currentLanguage),
                        color = RoyalWarmWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                Switch(
                    checked = alertsOptIn,
                    onCheckedChange = onToggleAlerts,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = RoyalProfileBg,
                        checkedTrackColor = RoyalChampagneGold
                    ),
                    modifier = Modifier.testTag("weather_alerts_opt_in_switch")
                )
            }

            Text(
                text = if (!hasNotificationPermission && alertsOptIn) {
                    L10n.t("weather_notif_perm_hint", currentLanguage)
                } else {
                    L10n.t("weather_alerts_opt_in_sub", currentLanguage)
                },
                color = RoyalTextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            val alerts = snapshot?.officialAlerts.orEmpty()
            if (alerts.isNotEmpty()) {
                alerts.forEach { alert ->
                    val (bg, fg) = when (alert.severity) {
                        AlertSeverity.RED -> RoyalAlertBg to RoyalAlertText
                        AlertSeverity.ORANGE, AlertSeverity.YELLOW -> RoyalWarningBg to RoyalWarningText
                        AlertSeverity.WATCH -> RoyalInfoBg to RoyalInfoText
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                                Text("${alert.severity.name} • ${alert.category}", color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            if (alert.title.isNotBlank() && !alert.title.equals(alert.category, ignoreCase = true)) {
                                Text(alert.title, color = RoyalSoftGold, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                            Text(alert.details, color = RoyalWarmWhite, fontSize = 12.5.sp)
                            Text(
                                text = "${alert.area} • ${alert.issuedAt} → ${alert.validUntil} (${alert.sourceName})",
                                color = RoyalTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            } else if (snapshot != null) {
                val isAuthPending = snapshot.imdStatus == ImdAuthorizationStatus.UNAUTHORIZED_OR_WHITELIST_REQUIRED ||
                    snapshot.imdStatus == ImdAuthorizationStatus.NOT_CONFIGURED
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isAuthPending) RoyalWarningBg else RoyalGreenSecondaryBg,
                    border = BorderStroke(1.dp, if (isAuthPending) RoyalChampagneGold.copy(alpha = 0.45f) else RoyalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isAuthPending) {
                                L10n.t("weather_imd_auth_notice_title", currentLanguage)
                            } else {
                                L10n.t("weather_imd_no_active", currentLanguage)
                            },
                            color = RoyalSoftGold,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        )
                        if (snapshot.imdStatusDetail.isNotBlank()) {
                            Text(
                                text = snapshot.imdStatusDetail,
                                color = RoyalTextSecondary,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://mausam.imd.gov.in/"))
                    safeStartActivity(context, intent, "https://mausam.imd.gov.in/")
                },
                border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSoftGold),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("weather_open_imd_portal_btn")
            ) {
                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(L10n.t("weather_open_imd_btn", currentLanguage), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartFarmingAdvisorSection(
    advisories: List<FarmWeatherAdvisoryItem>,
    selectedCropId: String,
    selectedStage: CropStageOption,
    selectedSoil: SoilTypeOption,
    selectedIrrigation: IrrigationMethodOption,
    currentLanguage: AppLanguage,
    onSelectCrop: (String) -> Unit,
    onSelectStage: (CropStageOption) -> Unit,
    onSelectSoil: (SoilTypeOption) -> Unit,
    onSelectIrrigation: (IrrigationMethodOption) -> Unit,
    onActionClick: (AdvisoryDeepLinkTarget, String) -> Unit
) {
    val commonCrops = remember {
        listOf("rice_paddy", "potato", "tomato", "tea", "mustard", "wheat", "maize", "brinjal")
            .mapNotNull { CropMasterDatabase.getCropById(it) }
    }
    val activeCropName = commonCrops.firstOrNull { it.cropId == selectedCropId }?.getName(currentLanguage)
        ?: selectedCropId

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = L10n.t("weather_smart_advisor_title", currentLanguage),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = RoyalChampagneGold,
            modifier = Modifier.testTag("weather_smart_advisor_header")
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(L10n.t("weather_advisor_crop_label", currentLanguage), color = RoyalSoftGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    commonCrops.forEach { crop ->
                        val selected = crop.cropId == selectedCropId
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCrop(crop.cropId) },
                            label = { Text(crop.getName(currentLanguage), fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGreenEmerald,
                                selectedLabelColor = RoyalWarmWhite,
                                containerColor = RoyalGreenSecondaryBg,
                                labelColor = RoyalTextSecondary
                            ),
                            modifier = Modifier.testTag("advisor_crop_${crop.cropId}")
                        )
                    }
                }

                Text(L10n.t("weather_advisor_stage_label", currentLanguage), color = RoyalSoftGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CropStageOption.entries.forEach { stage ->
                        FilterChip(
                            selected = stage == selectedStage,
                            onClick = { onSelectStage(stage) },
                            label = { Text(stage.getLabel(currentLanguage), fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalChampagneGold,
                                selectedLabelColor = RoyalProfileBg,
                                containerColor = RoyalGreenSecondaryBg,
                                labelColor = RoyalTextSecondary
                            ),
                            modifier = Modifier.testTag("advisor_stage_${stage.code}")
                        )
                    }
                }

                Text(L10n.t("weather_advisor_soil_label", currentLanguage), color = RoyalSoftGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SoilTypeOption.entries.forEach { soil ->
                        FilterChip(
                            selected = soil == selectedSoil,
                            onClick = { onSelectSoil(soil) },
                            label = { Text(soil.getLabel(currentLanguage), fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGreenEmerald,
                                selectedLabelColor = RoyalWarmWhite,
                                containerColor = RoyalGreenSecondaryBg,
                                labelColor = RoyalTextSecondary
                            )
                        )
                    }
                }

                Text(L10n.t("weather_advisor_irrig_label", currentLanguage), color = RoyalSoftGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    IrrigationMethodOption.entries.forEach { method ->
                        FilterChip(
                            selected = method == selectedIrrigation,
                            onClick = { onSelectIrrigation(method) },
                            label = { Text(method.getLabel(currentLanguage), fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGreenEmerald,
                                selectedLabelColor = RoyalWarmWhite,
                                containerColor = RoyalGreenSecondaryBg,
                                labelColor = RoyalTextSecondary
                            )
                        )
                    }
                }
            }
        }

        advisories.forEach { item ->
            val (badgeBg, badgeFg, badgeLabel) = when (item.status) {
                AdvisoryStatusLevel.FAVORABLE -> Triple(RoyalSuccessBg, RoyalSuccessText, L10n.t("weather_status_favorable", currentLanguage))
                AdvisoryStatusLevel.CAUTION -> Triple(RoyalWarningBg, RoyalWarningText, L10n.t("weather_status_caution", currentLanguage))
                AdvisoryStatusLevel.AVOID -> Triple(RoyalAlertBg, RoyalAlertText, L10n.t("weather_status_avoid", currentLanguage))
            }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weather_advisory_card_${item.domain.name.lowercase()}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.title,
                            color = RoyalWarmWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                            Text(
                                text = badgeLabel,
                                color = badgeFg,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(item.headline, color = RoyalSoftGold, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(item.recommendation, color = RoyalWarmWhite, fontSize = 12.5.sp, lineHeight = 18.sp)
                    Text(item.uncertaintyNote, color = RoyalTextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
                    if (item.deepLinkTarget != AdvisoryDeepLinkTarget.NONE && !item.deepLinkLabel.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { onActionClick(item.deepLinkTarget, activeCropName) },
                            border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSoftGold),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(item.deepLinkLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LocationPickerDialog(
    userId: String,
    currentLanguage: AppLanguage,
    onSearchRemote: suspend (String) -> List<FarmLocation>,
    onLocationSelected: (FarmLocation) -> Unit,
    onDismiss: () -> Unit,
    favouriteFarms: List<FavouriteFarm> = emptyList(),
    favouriteFarmRepo: FavouriteFarmRepository? = null,
    onSaveFavouriteFarm: ((FavouriteFarm) -> Unit)? = null,
    onDeleteFavouriteFarm: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val farmRepo = remember(context, favouriteFarmRepo) { favouriteFarmRepo ?: FavouriteFarmRepository(context) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedState by remember { mutableStateOf("West Bengal") }
    var customLabel by remember { mutableStateOf("") }
    var saveToFavourites by remember { mutableStateOf(true) }
    var searchResults by remember { mutableStateOf<List<FarmLocation>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    // Hierarchical State -> District -> Block -> Village state
    var stateNodes by remember { mutableStateOf(AdministrativeLocationCatalog.states) }
    var selectedStateNode by remember { mutableStateOf<AdminLocationState?>(AdministrativeLocationCatalog.states.firstOrNull()) }
    var districtNodes by remember { mutableStateOf<List<AdminLocationDistrict>>(emptyList()) }
    var selectedDistrictNode by remember { mutableStateOf<AdminLocationDistrict?>(null) }
    var blockNodes by remember { mutableStateOf<List<AdminLocationBlock>>(emptyList()) }
    var selectedBlockNode by remember { mutableStateOf<AdminLocationBlock?>(null) }
    var villageNodes by remember { mutableStateOf<List<AdminLocationVillage>>(emptyList()) }
    var selectedVillageNode by remember { mutableStateOf<AdminLocationVillage?>(null) }

    LaunchedEffect(Unit) {
        stateNodes = farmRepo.getStates()
        if (selectedStateNode == null) {
            selectedStateNode = stateNodes.firstOrNull()
        }
    }

    LaunchedEffect(selectedStateNode?.code) {
        val stCode = selectedStateNode?.code.orEmpty()
        districtNodes = if (stCode.isNotBlank()) farmRepo.getDistricts(stCode) else emptyList()
        selectedDistrictNode = districtNodes.firstOrNull()
    }

    LaunchedEffect(selectedDistrictNode?.code) {
        val distCode = selectedDistrictNode?.code.orEmpty()
        blockNodes = if (distCode.isNotBlank()) farmRepo.getBlocks(distCode) else emptyList()
        selectedBlockNode = blockNodes.firstOrNull()
    }

    LaunchedEffect(selectedBlockNode?.code) {
        val blkCode = selectedBlockNode?.code.orEmpty()
        villageNodes = if (blkCode.isNotBlank()) farmRepo.getVillages(blkCode) else emptyList()
        selectedVillageNode = villageNodes.firstOrNull()
    }

    val catalogEntries = remember(selectedState) {
        IndiaLocationCatalog.districtsForState(selectedState)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalProfileBg,
        titleContentColor = RoyalChampagneGold,
        textContentColor = RoyalWarmWhite,
        title = {
            Text(L10n.t("weather_add_location_title", currentLanguage), fontWeight = FontWeight.Bold, fontSize = 17.sp)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text(L10n.t("weather_custom_plot_label", currentLanguage), fontSize = 12.sp) },
                    placeholder = { Text("e.g. North Plot / Tea Block", fontSize = 12.sp) },
                    singleLine = true,
                    colors = royalOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weather_custom_plot_input")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { saveToFavourites = !saveToFavourites }
                ) {
                    Checkbox(
                        checked = saveToFavourites,
                        onCheckedChange = { saveToFavourites = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = RoyalChampagneGold,
                            checkmarkColor = RoyalProfileBg,
                            uncheckedColor = RoyalTextSecondary
                        )
                    )
                    Text(
                        text = L10n.t("fav_farm_save_toggle", currentLanguage),
                        color = RoyalSoftGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Saved Favourite Farms from Firestore (users/{uid}/favouriteFarms)
                Text(
                    text = L10n.t("fav_farms_section_title", currentLanguage),
                    color = RoyalChampagneGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                if (favouriteFarms.isEmpty()) {
                    Text(
                        text = L10n.t("fav_farms_empty_hint", currentLanguage),
                        color = RoyalTextSecondary,
                        fontSize = 11.sp
                    )
                } else {
                    favouriteFarms.forEach { fav ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RoyalProfileSurface,
                            border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLocationSelected(fav.toFarmLocation(userId))
                                }
                                .testTag("fav_farm_item_${fav.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = RoyalChampagneGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fav.farmName, color = RoyalWarmWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    val sub = fav.hierarchySummary()
                                    if (sub.isNotBlank()) {
                                        Text(sub, color = RoyalTextSecondary, fontSize = 11.sp)
                                    }
                                }
                                if (onDeleteFavouriteFarm != null && fav.id.isNotBlank()) {
                                    IconButton(
                                        onClick = { onDeleteFavouriteFarm(fav.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete Favourite Farm",
                                            tint = RoyalTextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Hierarchical State -> District -> Block -> Village Cascade
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoyalGreenSecondaryBg,
                    border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hierarchy_location_card")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = L10n.t("loc_hierarchy_title", currentLanguage),
                            color = RoyalChampagneGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )

                        // State chips
                        Text(L10n.t("loc_state_label", currentLanguage), color = RoyalSoftGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            stateNodes.forEach { st ->
                                FilterChip(
                                    selected = st.code == selectedStateNode?.code,
                                    onClick = {
                                        selectedStateNode = st
                                        selectedState = st.name
                                    },
                                    label = { Text(st.getLocalizedName(currentLanguage), fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalChampagneGold,
                                        selectedLabelColor = RoyalProfileBg,
                                        containerColor = RoyalProfileSurface,
                                        labelColor = RoyalTextSecondary
                                    ),
                                    modifier = Modifier.testTag("hierarchy_state_${st.code}")
                                )
                            }
                        }

                        // District chips
                        if (districtNodes.isNotEmpty()) {
                            Text(L10n.t("loc_district_label", currentLanguage), color = RoyalSoftGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                districtNodes.forEach { dist ->
                                    FilterChip(
                                        selected = dist.code == selectedDistrictNode?.code,
                                        onClick = { selectedDistrictNode = dist },
                                        label = { Text(dist.getLocalizedName(currentLanguage), fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RoyalChampagneGold,
                                            selectedLabelColor = RoyalProfileBg,
                                            containerColor = RoyalProfileSurface,
                                            labelColor = RoyalTextSecondary
                                        ),
                                        modifier = Modifier.testTag("hierarchy_district_${dist.code}")
                                    )
                                }
                            }
                        }

                        // Block chips
                        if (blockNodes.isNotEmpty()) {
                            Text(L10n.t("loc_block_label", currentLanguage), color = RoyalSoftGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                blockNodes.forEach { blk ->
                                    FilterChip(
                                        selected = blk.code == selectedBlockNode?.code,
                                        onClick = { selectedBlockNode = blk },
                                        label = { Text(blk.getLocalizedName(currentLanguage), fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RoyalChampagneGold,
                                            selectedLabelColor = RoyalProfileBg,
                                            containerColor = RoyalProfileSurface,
                                            labelColor = RoyalTextSecondary
                                        ),
                                        modifier = Modifier.testTag("hierarchy_block_${blk.code}")
                                    )
                                }
                            }
                        }

                        // Village chips
                        if (villageNodes.isNotEmpty()) {
                            Text(L10n.t("loc_village_label", currentLanguage), color = RoyalSoftGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                villageNodes.forEach { vil ->
                                    FilterChip(
                                        selected = vil.code == selectedVillageNode?.code,
                                        onClick = { selectedVillageNode = vil },
                                        label = { Text(vil.getLocalizedName(currentLanguage), fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RoyalChampagneGold,
                                            selectedLabelColor = RoyalProfileBg,
                                            containerColor = RoyalProfileSurface,
                                            labelColor = RoyalTextSecondary
                                        ),
                                        modifier = Modifier.testTag("hierarchy_village_${vil.code}")
                                    )
                                }
                            }
                        }

                        val resolvedLat = selectedVillageNode?.latitude
                            ?: selectedBlockNode?.latitude
                            ?: selectedDistrictNode?.latitude
                        val resolvedLon = selectedVillageNode?.longitude
                            ?: selectedBlockNode?.longitude
                            ?: selectedDistrictNode?.longitude

                        if (resolvedLat != null && resolvedLon != null && selectedDistrictNode != null) {
                            val defaultPlotName = customLabel.trim().ifBlank {
                                selectedVillageNode?.name
                                    ?: selectedBlockNode?.name
                                    ?: selectedDistrictNode?.name
                                    ?: "My Farm"
                            }
                            Button(
                                onClick = {
                                    val fav = FavouriteFarm(
                                        farmName = defaultPlotName,
                                        state = selectedStateNode?.name.orEmpty(),
                                        district = selectedDistrictNode?.name.orEmpty(),
                                        block = selectedBlockNode?.name.orEmpty(),
                                        village = selectedVillageNode?.name.orEmpty(),
                                        stateCode = selectedStateNode?.code.orEmpty(),
                                        districtCode = selectedDistrictNode?.code.orEmpty(),
                                        blockCode = selectedBlockNode?.code.orEmpty(),
                                        villageCode = selectedVillageNode?.code.orEmpty(),
                                        latitude = resolvedLat,
                                        longitude = resolvedLon
                                    )
                                    if (saveToFavourites) {
                                        onSaveFavouriteFarm?.invoke(fav)
                                    }
                                    onLocationSelected(
                                        fav.toFarmLocation(userId).copy(
                                            pinCode = selectedVillageNode?.pinCode.orEmpty()
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalGreenEmerald,
                                    contentColor = RoyalWarmWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("hierarchy_save_select_btn")
                            ) {
                                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(L10n.t("fav_farm_use_save_btn", currentLanguage), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text(L10n.t("weather_search_city_pin_hint", currentLanguage), fontSize = 12.sp) },
                        singleLine = true,
                        colors = royalOutlinedTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("weather_location_search_input")
                    )
                    Button(
                        onClick = {
                            isSearching = true
                            scope.launch {
                                searchResults = onSearchRemote(searchQuery)
                                isSearching = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("weather_location_search_btn")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search")
                    }
                }

                if (isSearching) {
                    Text(L10n.t("weather_searching_places", currentLanguage), color = RoyalSoftGold, fontSize = 12.sp)
                }

                if (searchResults.isNotEmpty()) {
                    Text(L10n.t("weather_search_results_header", currentLanguage), color = RoyalSoftGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    searchResults.take(5).forEachIndexed { idx, loc ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RoyalProfileSurface,
                            border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val labeled = loc.copy(
                                        id = "loc_${System.currentTimeMillis()}_$idx",
                                        userId = userId,
                                        label = customLabel.ifBlank { loc.label }
                                    )
                                    if (saveToFavourites) {
                                        onSaveFavouriteFarm?.invoke(
                                            FavouriteFarm(
                                                farmName = labeled.label,
                                                state = labeled.state,
                                                district = labeled.district,
                                                village = labeled.locality,
                                                latitude = labeled.latitude,
                                                longitude = labeled.longitude
                                            )
                                        )
                                    }
                                    onLocationSelected(labeled)
                                }
                                .testTag("weather_search_result_$idx")
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(loc.displayTitle(), color = RoyalWarmWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    text = "${loc.sourceType.wireValue} • ${String.format("%.2f, %.2f", loc.latitude, loc.longitude)}",
                                    color = RoyalTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                Text(L10n.t("weather_select_state_label", currentLanguage), color = RoyalSoftGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(
                    text = L10n.t("weather_coverage_india_label", currentLanguage),
                    color = RoyalTextSecondary,
                    fontSize = 11.sp
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IndiaLocationCatalog.states.forEach { state ->
                        FilterChip(
                            selected = state == selectedState,
                            onClick = { selectedState = state },
                            label = { Text(state, fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalChampagneGold,
                                selectedLabelColor = RoyalProfileBg,
                                containerColor = RoyalGreenSecondaryBg,
                                labelColor = RoyalTextSecondary
                            )
                        )
                    }
                }

                catalogEntries.forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RoyalProfileSurface,
                        border = BorderStroke(1.dp, RoyalBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val loc = IndiaLocationCatalog.toFarmLocation(entry, userId, customLabel.ifBlank { entry.locality })
                                    .copy(sourceType = LocationSourceType.MANUAL_CATALOG)
                                if (saveToFavourites) {
                                    onSaveFavouriteFarm?.invoke(
                                        FavouriteFarm(
                                            farmName = loc.label,
                                            state = loc.state,
                                            district = loc.district,
                                            village = loc.locality,
                                            latitude = loc.latitude,
                                            longitude = loc.longitude
                                        )
                                    )
                                }
                                onLocationSelected(loc)
                            }
                            .testTag("weather_catalog_entry_${entry.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${entry.locality} (${entry.district})", color = RoyalWarmWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("PIN ${entry.samplePinPrefix}xxx • ${entry.state}", color = RoyalTextSecondary, fontSize = 11.sp)
                            }
                            Text("Select", color = RoyalChampagneGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.t("btn_close", currentLanguage), color = RoyalSoftGold)
            }
        }
    )
}
