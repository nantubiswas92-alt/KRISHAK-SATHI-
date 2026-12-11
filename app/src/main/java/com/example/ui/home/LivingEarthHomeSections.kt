package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.entity.FarmPlotEntity
import com.example.data.local.entity.FarmingAlertInboxEntity
import com.example.data.local.entity.FarmingCalendarTaskEntity
import com.example.data.model.AppLanguage
import com.example.data.model.FarmerCrop
import com.example.data.model.WeatherContextSnapshot
import com.example.ui.theme.LivingEarthAlertBg
import com.example.ui.theme.LivingEarthAlertInk
import com.example.ui.theme.LivingEarthAmberBg
import com.example.ui.theme.LivingEarthAmberInk
import com.example.ui.theme.LivingEarthChampagneGold
import com.example.ui.theme.LivingEarthDarkText
import com.example.ui.theme.LivingEarthEmerald
import com.example.ui.theme.LivingEarthForestGreen
import com.example.ui.theme.LivingEarthLeafGreen
import com.example.ui.theme.LivingEarthMutedInk
import com.example.ui.theme.LivingEarthPureWhite
import com.example.ui.theme.LivingEarthSoftMint
import com.example.ui.theme.LivingEarthWarmBorder
import com.example.ui.theme.LivingEarthWarmIvory
import com.example.ui.theme.LivingEarthWarmSurfaceTint
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.applyPressScale
import com.example.ui.theme.rememberLivingEarthPressScale
import com.example.util.L10n
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LivingEarthPrimaryService(
    val id: String,
    val titleKey: String,
    val subKey: String,
    val icon: ImageVector,
    val useMintSurface: Boolean = false
)

object LivingEarthHomeCatalog {
    val primaryServices: List<LivingEarthPrimaryService> = listOf(
        LivingEarthPrimaryService("ai", "le_srv_ai_doctor", "le_srv_ai_doctor_sub", Icons.Default.AutoAwesome, useMintSurface = true),
        LivingEarthPrimaryService("nursery", "le_srv_nursery", "le_srv_nursery_sub", Icons.Default.LocalFlorist, useMintSurface = false),
        LivingEarthPrimaryService("medicine", "le_srv_medicine", "le_srv_medicine_sub", Icons.Default.Science, useMintSurface = false),
        LivingEarthPrimaryService("machinery", "le_srv_machinery", "le_srv_machinery_sub", Icons.Default.PrecisionManufacturing, useMintSurface = true),
        LivingEarthPrimaryService("sell", "le_srv_sell", "le_srv_sell_sub", Icons.Default.Storefront, useMintSurface = true),
        LivingEarthPrimaryService("market", "le_srv_market", "le_srv_market_sub", Icons.AutoMirrored.Filled.TrendingUp, useMintSurface = false),
        LivingEarthPrimaryService("weather", "le_srv_weather", "le_srv_weather_sub", Icons.Default.WbSunny, useMintSurface = false),
        LivingEarthPrimaryService("govt_schemes", "le_srv_schemes", "le_srv_schemes_sub", Icons.Default.AccountBalance, useMintSurface = true),
        LivingEarthPrimaryService("crops", "le_srv_my_farm", "le_srv_my_farm_sub", Icons.Default.Eco, useMintSurface = true),
        LivingEarthPrimaryService("expert", "le_srv_experts", "le_srv_experts_sub", Icons.Default.SupportAgent, useMintSurface = false),
        LivingEarthPrimaryService("connect", "le_srv_connect", "le_srv_connect_sub", Icons.Default.Groups, useMintSurface = true),
        LivingEarthPrimaryService("agri_events", "le_srv_agri_events", "le_srv_agri_events_sub", Icons.Default.Event, useMintSurface = false)
    )

    val primaryServiceIds: Set<String> = primaryServices.map { it.id }.toSet()
}

@Composable
fun LivingEarthHeroBanner(
    language: AppLanguage,
    horizontalPad: Dp,
    onAskSathiClick: () -> Unit,
    onViewMyFarmClick: () -> Unit,
    onBannerClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, LivingEarthChampagneGold.copy(alpha = 0.78f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad, vertical = 2.dp)
            .clickable { onBannerClick() }
            .testTag("home_luxury_hero_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 158.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_royal_agri_hero_1795520197823),
                contentDescription = "KRISHAK SATHI Hero",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xBA0D3222),
                                Color(0xC9103D2B),
                                Color(0xEA0A2A1D)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = LivingEarthChampagneGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, LivingEarthChampagneGold),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "KRISHAK SATHI",
                            color = LivingEarthChampagneGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = L10n.t("le_tagline", language),
                        color = LivingEarthSoftMint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = L10n.t("le_hero_message", language),
                    style = MaterialTheme.typography.titleMedium,
                    color = LivingEarthPureWhite,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAskSathiClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LivingEarthChampagneGold,
                            contentColor = LivingEarthForestGreen
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .heightIn(min = 48.dp)
                            .testTag("home_hero_sathi_btn")
                    ) {
                        Text(
                            text = L10n.t("le_hero_cta_sathi", language),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onViewMyFarmClick,
                        border = BorderStroke(1.2.dp, LivingEarthChampagneGold.copy(alpha = 0.85f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = LivingEarthForestGreen.copy(alpha = 0.72f),
                            contentColor = LivingEarthWarmIvory
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .heightIn(min = 48.dp)
                            .testTag("home_hero_my_farm_btn")
                    ) {
                        Text(
                            text = L10n.t("le_hero_cta_farm", language),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FarmerDailyCompanionPanel(
    language: AppLanguage,
    horizontalPad: Dp,
    isDarkTheme: Boolean,
    weatherSnapshot: WeatherContextSnapshot?,
    farmPlots: List<FarmPlotEntity>,
    farmerCrops: List<FarmerCrop>,
    calendarTasks: List<FarmingCalendarTaskEntity>,
    inboxAlerts: List<FarmingAlertInboxEntity>,
    onWeatherClick: () -> Unit,
    onOpenMyFarmClick: () -> Unit,
    onAddCropClick: () -> Unit
) {
    val cardBg = if (isDarkTheme) RoyalGreenCardBg else LivingEarthWarmIvory
    val subSurfaceBg = if (isDarkTheme) RoyalGreenSecondaryBg else LivingEarthSoftMint
    val warmTintBg = if (isDarkTheme) RoyalGreenSecondaryBg else LivingEarthWarmSurfaceTint
    val titleInk = if (isDarkTheme) RoyalTextPrimary else LivingEarthDarkText
    val bodyInk = if (isDarkTheme) RoyalTextSecondary else LivingEarthMutedInk
    val borderColor = if (isDarkTheme) RoyalBorder else LivingEarthWarmBorder

    val pendingTasks = remember(calendarTasks) {
        calendarTasks.filter { it.status == "PENDING" }.take(2)
    }
    val unreadAlerts = remember(inboxAlerts) {
        inboxAlerts.filter { !it.isRead }.take(2)
    }
    val dateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, if (isDarkTheme) RoyalBorder else LivingEarthChampagneGold.copy(alpha = 0.75f)),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad)
            .testTag("home_daily_companion_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(if (isDarkTheme) RoyalGreenEmerald else LivingEarthEmerald, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WbSunny,
                            contentDescription = null,
                            tint = LivingEarthChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = L10n.t("le_daily_companion_title", language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (unreadAlerts.isNotEmpty()) {
                    Surface(
                        color = LivingEarthAlertBg,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = LivingEarthAlertInk,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${unreadAlerts.size}",
                                color = LivingEarthAlertInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }

            // 1. Real Active Farm Plots & Cultivated Crops Tracker
            Surface(
                color = warmTintBg,
                border = BorderStroke(1.dp, borderColor),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_my_crops_summary_card")
            ) {
                Column(
                    modifier = Modifier.padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Agriculture,
                                contentDescription = null,
                                tint = if (isDarkTheme) RoyalSoftGold else LivingEarthEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = L10n.t("home_my_crops_summary_title", language),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = titleInk
                            )
                        }
                        Surface(
                            color = if (isDarkTheme) RoyalGreenCardBg else LivingEarthPureWhite,
                            border = BorderStroke(1.dp, borderColor),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${farmPlots.size} • ${farmerCrops.size}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (isDarkTheme) RoyalGold else LivingEarthEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (farmerCrops.isEmpty() && farmPlots.isEmpty()) {
                        Text(
                            text = L10n.t("le_daily_add_farm_invite", language),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = bodyInk
                        )
                    } else {
                        if (farmerCrops.isNotEmpty()) {
                            Text(
                                text = L10n.format("home_my_crops_count", language, farmerCrops.size),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = titleInk
                            )
                            val previewNames = farmerCrops.take(3).joinToString(" • ") { fc ->
                                if (fc.variety.isNotBlank()) "${fc.cropName} (${fc.variety})" else fc.cropName
                            }
                            if (previewNames.isNotBlank()) {
                                Text(
                                    text = previewNames,
                                    fontSize = 11.5.sp,
                                    color = if (isDarkTheme) RoyalSoftGold else LivingEarthEmerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (farmPlots.isNotEmpty()) {
                            val plotSummary = farmPlots.take(2).joinToString(" • ") { plot ->
                                "${plot.name} (${plot.areaValue} ${plot.areaUnit})"
                            }
                            Text(
                                text = plotSummary,
                                fontSize = 11.5.sp,
                                color = bodyInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenMyFarmClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDarkTheme) RoyalGreenEmerald else LivingEarthEmerald,
                                contentColor = LivingEarthPureWhite
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_my_crops_open_btn")
                        ) {
                            Text(
                                text = L10n.t("home_my_crops_open_btn", language),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onAddCropClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LivingEarthChampagneGold,
                                contentColor = LivingEarthForestGreen
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_my_crops_add_btn")
                        ) {
                            Text(
                                text = L10n.t("home_my_crops_add_btn", language),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Live or Cached Weather + Rain + Alerts Block
            Surface(
                color = subSurfaceBg,
                border = BorderStroke(1.dp, borderColor),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { onWeatherClick() }
                    .testTag("home_weather_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.dash_ico_weather_strip),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(40.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = weatherSnapshot?.regionLabel?.takeIf { it.isNotBlank() }
                                    ?: L10n.t("le_daily_weather_label", language),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = titleInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (weatherSnapshot != null && weatherSnapshot.rainProbability.isNotBlank()) {
                                Surface(
                                    color = if (isDarkTheme) RoyalGreenCardBg else LivingEarthWarmIvory,
                                    border = BorderStroke(1.dp, borderColor),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WaterDrop,
                                            contentDescription = null,
                                            tint = if (isDarkTheme) RoyalSoftGold else LivingEarthEmerald,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "${L10n.t("le_daily_rain_label", language)}: ${weatherSnapshot.rainProbability}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = titleInk,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        if (weatherSnapshot != null) {
                            val stalePrefix = if (weatherSnapshot.isStaleCache) {
                                "${L10n.t("weather_cached_short", language)}: "
                            } else {
                                ""
                            }
                            Text(
                                text = "$stalePrefix${weatherSnapshot.tempSummary} • ${weatherSnapshot.observedCondition}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDarkTheme) RoyalSoftGold else LivingEarthEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val alertOrAdvisory = weatherSnapshot.imdAlertSummary.takeIf { it.isNotBlank() }
                                ?: weatherSnapshot.advisorySummary
                            if (alertOrAdvisory.isNotBlank()) {
                                Text(
                                    text = alertOrAdvisory,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    color = bodyInk,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = L10n.t("le_daily_weather_unavailable", language),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = bodyInk
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = if (isDarkTheme) RoyalGold else LivingEarthEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 3. Real Farm Tasks / Reminders
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = if (isDarkTheme) RoyalSoftGold else LivingEarthEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = L10n.t("le_daily_tasks_label", language),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleInk
                    )
                }

                if (pendingTasks.isEmpty() && unreadAlerts.isEmpty()) {
                    Text(
                        text = L10n.t("le_daily_tasks_none", language),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = bodyInk
                    )
                } else {
                    pendingTasks.forEach { task ->
                        Surface(
                            color = if (isDarkTheme) RoyalGreenSecondaryBg else LivingEarthPureWhite,
                            border = BorderStroke(1.dp, borderColor),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenMyFarmClick() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = task.title,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = titleInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (task.cropName.isNotBlank()) {
                                        Text(
                                            text = task.cropName,
                                            fontSize = 11.sp,
                                            color = bodyInk,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    color = if (task.weatherAdjusted) LivingEarthAmberBg else subSurfaceBg,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = dateFormat.format(Date(task.scheduledDateMillis)),
                                        color = if (task.weatherAdjusted) LivingEarthAmberInk else titleInk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    unreadAlerts.take(1).forEach { alert ->
                        Surface(
                            color = LivingEarthAlertBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = alert.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LivingEarthAlertInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = alert.body,
                                    fontSize = 11.sp,
                                    color = LivingEarthAlertInk,
                                    maxLines = 2,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SathiAiCompanionPanel(
    language: AppLanguage,
    horizontalPad: Dp,
    isDarkTheme: Boolean,
    onVoiceAskClick: () -> Unit,
    onPhotoCheckClick: () -> Unit,
    onQuickActionClick: (String) -> Unit,
    onAskWithPrompt: (String) -> Unit
) {
    val cardBg = if (isDarkTheme) RoyalGreenCardBg else LivingEarthSoftMint
    val titleInk = if (isDarkTheme) RoyalTextPrimary else LivingEarthDarkText
    val bodyInk = if (isDarkTheme) RoyalTextSecondary else LivingEarthMutedInk
    val borderColor = if (isDarkTheme) RoyalBorder else LivingEarthLeafGreen.copy(alpha = 0.45f)

    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad)
            .testTag("home_sathi_companion_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = LivingEarthForestGreen,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(LivingEarthEmerald, CircleShape)
                            .border(1.2.dp, LivingEarthChampagneGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = LivingEarthChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L10n.t("le_sathi_title", language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LivingEarthChampagneGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = L10n.t("le_sathi_prompt", language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = LivingEarthPureWhite,
                            maxLines = 2
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = L10n.t("le_sathi_sub", language),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = bodyInk
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onVoiceAskClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LivingEarthEmerald,
                            contentColor = LivingEarthPureWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .heightIn(min = 48.dp)
                            .testTag("home_voice_action_card")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = LivingEarthChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = L10n.t("le_sathi_btn_talk", language),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onPhotoCheckClick,
                        border = BorderStroke(1.2.dp, if (isDarkTheme) RoyalGold else LivingEarthEmerald),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDarkTheme) RoyalGreenSecondaryBg else LivingEarthWarmIvory,
                            contentColor = titleInk
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .heightIn(min = 48.dp)
                            .testTag("home_sathi_photo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddAPhoto,
                            contentDescription = null,
                            tint = if (isDarkTheme) RoyalSoftGold else LivingEarthEmerald,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = L10n.t("le_sathi_btn_photo", language),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = borderColor.copy(alpha = 0.4f))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chipBg = if (isDarkTheme) RoyalGreenSecondaryBg else LivingEarthWarmIvory
                    val chipBorder = if (isDarkTheme) RoyalBorder else LivingEarthWarmBorder

                    SathiQuickActionChip(
                        label = L10n.t("le_sathi_qa_problem", language),
                        containerColor = chipBg,
                        borderColor = chipBorder,
                        textColor = titleInk,
                        tag = "home_sathi_qa_problem",
                        onClick = { onQuickActionClick("problem") }
                    )
                    SathiQuickActionChip(
                        label = L10n.t("le_sathi_qa_care", language),
                        containerColor = chipBg,
                        borderColor = chipBorder,
                        textColor = titleInk,
                        tag = "home_sathi_qa_care",
                        onClick = {
                            onAskWithPrompt(
                                when (language) {
                                    AppLanguage.BENGALI -> "আমার ফসলের দৈনন্দিন যত্ন, সেচ ও সার ব্যবস্থাপনা সম্পর্কে পরামর্শ দিন।"
                                    AppLanguage.HINDI -> "मेरी फसल की देखभाल, सिंचाई और उर्वरक प्रबंधन की सलाह दें।"
                                    AppLanguage.ENGLISH -> "Give me step-by-step daily crop care, irrigation, and nutrition guidance."
                                }
                            )
                        }
                    )
                    SathiQuickActionChip(
                        label = L10n.t("le_sathi_qa_weather", language),
                        containerColor = chipBg,
                        borderColor = chipBorder,
                        textColor = titleInk,
                        tag = "home_sathi_qa_weather",
                        onClick = { onQuickActionClick("weather") }
                    )
                    SathiQuickActionChip(
                        label = L10n.t("le_sathi_qa_medicine", language),
                        containerColor = chipBg,
                        borderColor = chipBorder,
                        textColor = titleInk,
                        tag = "home_sathi_qa_medicine",
                        onClick = {
                            onAskWithPrompt(
                                when (language) {
                                    AppLanguage.BENGALI -> "কৃষি ওষুধ ব্যবহারের নিয়ম, নিরাপদ মাত্রা ও সতর্কতা সম্পর্কে জানান।"
                                    AppLanguage.HINDI -> "कृषि दवाओं के सुरक्षित उपयोग, सही मात्रा और सावधानियों के बारे में बताएं।"
                                    AppLanguage.ENGLISH -> "Explain safe agricultural medicine usage guidelines, precautions, and waiting periods."
                                }
                            )
                        }
                    )
                    SathiQuickActionChip(
                        label = L10n.t("le_sathi_qa_machinery", language),
                        containerColor = chipBg,
                        borderColor = chipBorder,
                        textColor = titleInk,
                        tag = "home_sathi_qa_machinery",
                        onClick = { onQuickActionClick("machinery") }
                    )
                    SathiQuickActionChip(
                        label = L10n.t("le_sathi_qa_prices", language),
                        containerColor = chipBg,
                        borderColor = chipBorder,
                        textColor = titleInk,
                        tag = "home_sathi_qa_prices",
                        onClick = { onQuickActionClick("market") }
                    )
                }
            }
        }
    }
}

@Composable
private fun SathiQuickActionChip(
    label: String,
    containerColor: Color,
    borderColor: Color,
    textColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                color = textColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LivingEarthPrimaryServiceRow(
    rowItems: List<LivingEarthPrimaryService>,
    columns: Int,
    language: AppLanguage,
    horizontalPad: Dp,
    isDarkTheme: Boolean,
    onServiceClick: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rowItems.forEach { service ->
            LivingEarthServiceCard(
                service = service,
                language = language,
                isDarkTheme = isDarkTheme,
                onClick = { onServiceClick(service.id) },
                modifier = Modifier.weight(1f)
            )
        }
        repeat((columns - rowItems.size).coerceAtLeast(0)) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun LivingEarthServiceCard(
    service: LivingEarthPrimaryService,
    language: AppLanguage,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberLivingEarthPressScale(interactionSource, pressedScale = 0.96f)
    val cardBg = when {
        isDarkTheme -> RoyalGreenCardBg
        service.useMintSurface -> LivingEarthSoftMint
        else -> LivingEarthWarmIvory
    }
    val borderColor = if (isDarkTheme) RoyalBorder else LivingEarthWarmBorder
    val titleColor = if (isDarkTheme) RoyalTextPrimary else LivingEarthDarkText
    val subColor = if (isDarkTheme) RoyalTextSecondary else LivingEarthMutedInk
    val badgeBg = when {
        isDarkTheme -> RoyalGreenEmerald
        service.useMintSurface -> LivingEarthEmerald
        else -> LivingEarthForestGreen
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .applyPressScale(scale)
            .heightIn(min = 112.dp)
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = LivingEarthEmerald.copy(alpha = 0.16f)),
                role = Role.Button,
                onClick = onClick
            )
            .testTag("home_primary_service_${service.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = service.icon,
                    contentDescription = null,
                    tint = LivingEarthChampagneGold,
                    modifier = Modifier.size(22.dp)
                )
            }

            Text(
                text = L10n.t(service.titleKey, language),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = L10n.t(service.subKey, language),
                fontSize = 11.sp,
                lineHeight = 14.5.sp,
                color = subColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
