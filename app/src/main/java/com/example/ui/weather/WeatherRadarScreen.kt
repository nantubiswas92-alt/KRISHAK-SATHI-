package com.example.ui.weather

import android.annotation.SuppressLint
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.AppLanguage
import com.example.data.weather.FarmLocation
import com.example.data.weather.RadarFreshnessState
import com.example.data.weather.RadarMetadataSnapshot
import com.example.data.weather.RainViewerTileConfig
import com.example.data.weather.WeatherRepository
import com.example.data.weather.WeatherSnapshot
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
import kotlinx.coroutines.delay
import org.json.JSONArray
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherRadarSection(
    currentLanguage: AppLanguage,
    activeLocation: FarmLocation?,
    weatherSnapshot: WeatherSnapshot?,
    radarSnapshot: RadarMetadataSnapshot?,
    isLoadingRadar: Boolean,
    onRefreshRadar: () -> Unit,
    onOpenLocationPicker: () -> Unit,
    onRequestGps: () -> Unit,
    onAskAiWithWeather: () -> Unit
) {
    val frames = radarSnapshot?.frames.orEmpty()
    var activeFrameIndex by remember(frames) {
        mutableIntStateOf((frames.size - 1).coerceAtLeast(0))
    }
    var isPlaying by remember { mutableStateOf(false) }
    var currentZoom by remember { mutableIntStateOf(RainViewerTileConfig.DEFAULT_DISPLAY_ZOOM) }
    var webMapError by remember { mutableStateOf<String?>(null) }
    var mapRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }
    var renderAttempt by remember { mutableIntStateOf(0) }
    var autoRecoveryCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(frames) {
        if (frames.isEmpty()) {
            isPlaying = false
            activeFrameIndex = 0
        } else if (activeFrameIndex >= frames.size) {
            activeFrameIndex = frames.size - 1
        }
    }

    LaunchedEffect(isPlaying, frames) {
        if (isPlaying && frames.size > 1) {
            while (true) {
                delay(750L)
                activeFrameIndex = (activeFrameIndex + 1) % frames.size
            }
        }
    }

    LaunchedEffect(pageLoaded, activeLocation, frames, activeFrameIndex) {
        val webView = mapRef ?: return@LaunchedEffect
        if (!pageLoaded) return@LaunchedEffect
        if (activeLocation != null) {
            val safeLabel = activeLocation.displayTitle().replace("'", "\\'")
            runCatching {
                webView.evaluateJavascript(
                    "window.setFarmLocation(${activeLocation.latitude}, ${activeLocation.longitude}, '$safeLabel');",
                    null
                )
            }
        }
        if (frames.isNotEmpty()) {
            val templatesJson = JSONArray(frames.map { it.tileUrlTemplate }).toString()
            val escaped = templatesJson.replace("\\", "\\\\").replace("'", "\\'")
            runCatching {
                webView.evaluateJavascript(
                    "window.setRadarFrames('$escaped', $activeFrameIndex);",
                    null
                )
            }
        }
    }

    val currentFrame = frames.getOrNull(activeFrameIndex)
    val freshness = radarSnapshot?.freshness ?: RadarFreshnessState.UNAVAILABLE
    val (freshBg, freshFg, freshLabel) = when (freshness) {
        RadarFreshnessState.LIVE -> Triple(RoyalSuccessBg, RoyalSuccessText, L10n.t("radar_badge_live", currentLanguage))
        RadarFreshnessState.CACHED_FRESH -> Triple(RoyalInfoBg, RoyalInfoText, L10n.t("weather_badge_cached_fresh", currentLanguage))
        RadarFreshnessState.CACHED_STALE -> Triple(RoyalWarningBg, RoyalWarningText, L10n.t("weather_badge_cached_stale", currentLanguage))
        RadarFreshnessState.UNAVAILABLE -> Triple(RoyalAlertBg, RoyalAlertText, L10n.t("weather_badge_unavailable", currentLanguage))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weather_radar_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Metadata & Observed vs Forecast Header Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .testTag("radar_metadata_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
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
                    Text(
                        text = RadarMetadataSnapshot.SOURCE_NAME,
                        color = RoyalSoftGold,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = L10n.t("radar_observed_history_note", currentLanguage),
                    color = RoyalWarmWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 17.sp
                )
                Text(
                    text = "${L10n.t("weather_last_updated_label", currentLanguage)}: ${
                        WeatherRepository.formatTimestamp(radarSnapshot?.fetchedAtMillis ?: 0L)
                    } • ${
                        activeLocation?.let {
                            "${it.displayTitle()} (${String.format(Locale.US, "%.2f°, %.2f°", it.latitude, it.longitude)})"
                        } ?: L10n.t("weather_no_location_short", currentLanguage)
                    }",
                    color = RoyalTextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }

        // Interactive Radar Map Box
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalDeepGreen),
            border = BorderStroke(1.2.dp, RoyalChampagneGold.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("radar_map_container")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                when {
                    activeLocation == null -> {
                        RadarEmptyStateOverlay(
                            title = L10n.t("weather_setup_prompt_title", currentLanguage),
                            message = L10n.t("radar_select_location_msg", currentLanguage),
                            primaryLabel = L10n.t("weather_choose_state_district_btn", currentLanguage),
                            secondaryLabel = L10n.t("weather_use_gps_btn", currentLanguage),
                            onPrimaryClick = onOpenLocationPicker,
                            onSecondaryClick = onRequestGps,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    isLoadingRadar && frames.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = RoyalChampagneGold)
                                Text(
                                    text = L10n.t("radar_loading_msg", currentLanguage),
                                    color = RoyalSoftGold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                    frames.isEmpty() -> {
                        RadarEmptyStateOverlay(
                            title = L10n.t("radar_unavailable_title", currentLanguage),
                            message = radarSnapshot?.errorMessage
                                ?: L10n.t("radar_unavailable_desc", currentLanguage),
                            primaryLabel = L10n.t("weather_retry_btn", currentLanguage),
                            secondaryLabel = null,
                            onPrimaryClick = onRefreshRadar,
                            onSecondaryClick = {},
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        val isInspection = LocalInspectionMode.current
                        if (!isInspection) {
                            key(renderAttempt) {
                                LeafletRadarWebView(
                                    onWebViewCreated = { webView -> mapRef = webView },
                                    onWebViewReleased = { webView ->
                                        if (mapRef === webView) {
                                            mapRef = null
                                            pageLoaded = false
                                        }
                                    },
                                    onPageFinished = { pageLoaded = true },
                                    onZoomChanged = { z -> currentZoom = z },
                                    onMapError = { err -> webMapError = err },
                                    onTilesLoaded = { webMapError = null },
                                    onRenderProcessGone = {
                                        mapRef = null
                                        pageLoaded = false
                                        if (autoRecoveryCount < 1) {
                                            autoRecoveryCount++
                                            webMapError = null
                                            renderAttempt++
                                        } else {
                                            webMapError = L10n.t("radar_unavailable_desc", currentLanguage)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(RoyalDeepGreen),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Radar, contentDescription = null, tint = RoyalChampagneGold, modifier = Modifier.size(48.dp))
                            }
                        }

                        // Map Zoom & Recenter Controls
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RoyalProfileBg.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "Z$currentZoom • Native ≤${RainViewerTileConfig.MAX_NATIVE_ZOOM}",
                                    color = RoyalSoftGold,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("radar_zoom_badge")
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = RoyalProfileBg.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.6f))
                            ) {
                                IconButton(
                                    onClick = {
                                        currentZoom = (currentZoom + 1).coerceAtMost(RainViewerTileConfig.MAX_DISPLAY_ZOOM)
                                        runCatching { mapRef?.evaluateJavascript("window.zoomInMap();", null) }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("radar_zoom_in_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = L10n.t("radar_zoom_in_cd", currentLanguage), tint = RoyalChampagneGold)
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = RoyalProfileBg.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.6f))
                            ) {
                                IconButton(
                                    onClick = {
                                        currentZoom = (currentZoom - 1).coerceAtLeast(3)
                                        runCatching { mapRef?.evaluateJavascript("window.zoomOutMap();", null) }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("radar_zoom_out_btn")
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = L10n.t("radar_zoom_out_cd", currentLanguage), tint = RoyalChampagneGold)
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = RoyalProfileBg.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.6f))
                            ) {
                                IconButton(
                                    onClick = {
                                        currentZoom = RainViewerTileConfig.DEFAULT_DISPLAY_ZOOM
                                        runCatching { mapRef?.evaluateJavascript("window.centerOnFarm();", null) }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("radar_center_farm_btn")
                                ) {
                                    Icon(Icons.Default.MyLocation, contentDescription = L10n.t("radar_center_farm_cd", currentLanguage), tint = RoyalChampagneGold)
                                }
                            }
                        }

                        // Farm Pin Tag Overlay (Top-Left)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RoyalProfileBg.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, RoyalBorder),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "📍 ${activeLocation.label}",
                                color = RoyalWarmWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        // Non-blocking Tile Error Banner if WebView hits tile/CDN failure
                        if (!webMapError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RoyalAlertBg.copy(alpha = 0.95f),
                                border = BorderStroke(1.dp, RoyalAlertText.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(10.dp)
                                    .fillMaxWidth()
                                    .testTag("radar_tile_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = webMapError.orEmpty(),
                                        color = RoyalAlertText,
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            webMapError = null
                                            autoRecoveryCount = 0
                                            pageLoaded = false
                                            mapRef = null
                                            renderAttempt++
                                            onRefreshRadar()
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(L10n.t("weather_retry_btn", currentLanguage), color = RoyalWarmWhite, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Radar Timeline, Timestamp & Play/Pause Controls
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("radar_timeline_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L10n.t("radar_timeline_title", currentLanguage),
                            color = RoyalSoftGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                        Text(
                            text = currentFrame?.formatLocalTime() ?: L10n.t("radar_no_frame_selected", currentLanguage),
                            color = RoyalWarmWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.testTag("radar_frame_timestamp")
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RoyalGreenSecondaryBg,
                        border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (frames.isNotEmpty()) "${activeFrameIndex + 1} / ${frames.size}" else "0 / 0",
                            color = RoyalChampagneGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("radar_frame_counter")
                        )
                    }
                }

                if (frames.size > 1) {
                    Slider(
                        value = activeFrameIndex.toFloat(),
                        onValueChange = { raw ->
                            isPlaying = false
                            activeFrameIndex = raw.roundToInt().coerceIn(0, frames.lastIndex)
                        },
                        valueRange = 0f..frames.lastIndex.toFloat(),
                        steps = (frames.size - 2).coerceAtLeast(0),
                        colors = SliderDefaults.colors(
                            thumbColor = RoyalChampagneGold,
                            activeTrackColor = RoyalChampagneGold,
                            inactiveTrackColor = RoyalGreenSecondaryBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("radar_timeline_slider")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            if (frames.isNotEmpty()) {
                                isPlaying = false
                                activeFrameIndex = if (activeFrameIndex <= 0) frames.lastIndex else activeFrameIndex - 1
                            }
                        },
                        enabled = frames.size > 1,
                        border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalWarmWhite),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("radar_prev_frame_btn")
                    ) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = L10n.t("radar_prev_frame_cd", currentLanguage))
                    }

                    Button(
                        onClick = {
                            if (frames.size > 1) {
                                isPlaying = !isPlaying
                            }
                        },
                        enabled = frames.size > 1,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPlaying) RoyalChampagneGold else RoyalGreenEmerald,
                            contentColor = if (isPlaying) RoyalProfileBg else RoyalWarmWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("radar_play_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPlaying) L10n.t("radar_pause_btn", currentLanguage) else L10n.t("radar_play_btn", currentLanguage),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (frames.isNotEmpty()) {
                                isPlaying = false
                                activeFrameIndex = (activeFrameIndex + 1) % frames.size
                            }
                        },
                        enabled = frames.size > 1,
                        border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalWarmWhite),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("radar_next_frame_btn")
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = L10n.t("radar_next_frame_cd", currentLanguage))
                    }

                    OutlinedButton(
                        onClick = onRefreshRadar,
                        border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalChampagneGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("radar_refresh_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = L10n.t("radar_refresh_cd", currentLanguage))
                    }
                }
            }
        }

        // Precipitation Color Legend (Universal Blue)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .testTag("radar_precipitation_legend")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = L10n.t("radar_legend_title", currentLanguage),
                    color = RoyalSoftGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RainViewerTileConfig.universalBlueLegend.forEach { step ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(step.colorHex))
                            )
                            Text(
                                text = step.getLabel(currentLanguage),
                                color = RoyalWarmWhite,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // Model Forecast Quick Snapshot + AI Assistant Bridge
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = RoyalGreenCardBg,
            border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val cur = weatherSnapshot?.current
                if (cur != null) {
                    val unavailable = L10n.t("weather_value_unavailable", currentLanguage)
                    val rainText = when {
                        cur.rainProbabilityPct != null && cur.precipitationMm != null ->
                            "💧 ${cur.rainProbabilityPct}% (${String.format(Locale.US, "%.1f", cur.precipitationMm)} mm)"
                        cur.precipitationMm != null ->
                            "💧 ${String.format(Locale.US, "%.1f", cur.precipitationMm)} mm"
                        else -> "💧 $unavailable"
                    }
                    val windText = cur.windSpeedKmh?.let { "💨 ${it.toInt()} km/h" } ?: "💨 $unavailable"
                    Text(
                        text = "${L10n.t("radar_model_summary_prefix", currentLanguage)}: ${cur.tempC.toInt()}°C • $rainText • $windText",
                        color = RoyalWarmWhite,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = onAskAiWithWeather,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = RoyalWarmWhite),
                    border = BorderStroke(1.dp, RoyalChampagneGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("radar_ask_ai_btn")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RoyalChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = L10n.t("weather_ask_ai_btn", currentLanguage),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Coverage Limitations, Licensing & Attribution Notice
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = RoyalGreenSecondaryBg,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("radar_coverage_limitations_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = RoyalChampagneGold, modifier = Modifier.size(16.dp))
                    Text(
                        text = L10n.t("radar_limitations_title", currentLanguage),
                        color = RoyalSoftGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = L10n.t("radar_limitations_body", currentLanguage),
                    color = RoyalTextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                Text(
                    text = RadarMetadataSnapshot.ATTRIBUTION_TEXT,
                    color = RoyalSoftGold.copy(alpha = 0.9f),
                    fontSize = 10.5.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun RadarEmptyStateOverlay(
    title: String,
    message: String,
    primaryLabel: String,
    secondaryLabel: String?,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(RoyalDeepGreen)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.CloudOff, contentDescription = null, tint = RoyalChampagneGold, modifier = Modifier.size(40.dp))
            Text(
                text = title,
                color = RoyalWarmWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                color = RoyalTextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPrimaryClick,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("radar_retry_btn")
                ) {
                    Text(primaryLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (!secondaryLabel.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onSecondaryClick,
                        border = BorderStroke(1.dp, RoyalChampagneGold),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(secondaryLabel, color = RoyalSoftGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LeafletRadarWebView(
    onWebViewCreated: (WebView) -> Unit,
    onWebViewReleased: (WebView) -> Unit,
    onPageFinished: () -> Unit,
    onZoomChanged: (Int) -> Unit,
    onMapError: (String) -> Unit,
    onTilesLoaded: () -> Unit,
    onRenderProcessGone: () -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                settings.allowFileAccess = true
                settings.setSupportZoom(false)
                settings.builtInZoomControls = false
                settings.displayZoomControls = false
                settings.userAgentString = "KrishakSathiAndroid/1.0 (WeatherRadar)"
                setBackgroundColor(android.graphics.Color.parseColor("#0B2118"))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_BOUND, true)
                }

                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onZoomChanged(zoom: Int) {
                            post { onZoomChanged(zoom) }
                        }

                        @JavascriptInterface
                        fun onMapError(message: String) {
                            post { onMapError(message) }
                        }

                        @JavascriptInterface
                        fun onRadarTilesLoaded() {
                            post { onTilesLoaded() }
                        }
                    },
                    "AndroidBridge"
                )

                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        onPageFinished()
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)
                        if (request?.isForMainFrame == true) {
                            onMapError(error?.description?.toString() ?: "Unable to load radar view.")
                        }
                    }

                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?
                    ): Boolean {
                        view?.let { wv ->
                            runCatching {
                                wv.stopLoading()
                                wv.removeJavascriptInterface("AndroidBridge")
                                (wv.parent as? ViewGroup)?.removeView(wv)
                                wv.destroy()
                            }
                        }
                        Handler(Looper.getMainLooper()).post { onRenderProcessGone() }
                        return true
                    }
                }
                loadUrl("file:///android_asset/weather_radar_map.html")
                post { onWebViewCreated(this) }
            }
        },
        onRelease = { webView ->
            onWebViewReleased(webView)
            runCatching {
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.removeJavascriptInterface("AndroidBridge")
                webView.clearHistory()
                (webView.parent as? ViewGroup)?.removeView(webView)
                webView.destroy()
            }
        },
        modifier = modifier
    )
}
