package com.example.ui.weather

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.weather.DailyForecastPoint
import com.example.data.weather.FieldWork24hSummary
import com.example.data.weather.FieldWorkDisabledReason
import com.example.data.weather.HourlyForecastPoint
import com.example.data.weather.WeatherVisualType
import com.example.data.weather.WmoWeatherMapper
import com.example.ui.theme.RoyalAlertBg
import com.example.ui.theme.RoyalAlertText
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalChampagneGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalProfileSurface
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalSuccessBg
import com.example.ui.theme.RoyalSuccessText
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.RoyalWarmWhite
import com.example.ui.theme.RoyalWarningBg
import com.example.ui.theme.RoyalWarningText
import com.example.util.L10n
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale > 0f
        } catch (_: Exception) {
            true
        }
    }
}

@Composable
fun AnimatedWeatherArtwork(
    visualType: WeatherVisualType,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val phase = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "weather_anim")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "weather_phase"
        )
        p
    } else {
        0.25f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.45f

        when (visualType) {
            WeatherVisualType.CLEAR_DAY -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x66FACC15), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = w * 0.48f
                    ),
                    radius = w * 0.48f,
                    center = Offset(cx, cy)
                )
                rotate(degrees = phase * 360f, pivot = Offset(cx, cy)) {
                    for (i in 0 until 8) {
                        val angle = Math.toRadians(i * 45.0)
                        val startR = w * 0.24f
                        val endR = w * 0.36f
                        drawLine(
                            color = RoyalChampagneGold,
                            start = Offset(cx + (cos(angle) * startR).toFloat(), cy + (sin(angle) * startR).toFloat()),
                            end = Offset(cx + (cos(angle) * endR).toFloat(), cy + (sin(angle) * endR).toFloat()),
                            strokeWidth = 3.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                drawCircle(
                    brush = Brush.linearGradient(listOf(Color(0xFFFDE047), RoyalChampagneGold)),
                    radius = w * 0.19f,
                    center = Offset(cx, cy)
                )
            }
            WeatherVisualType.CLEAR_NIGHT -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x44F0D98B), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = w * 0.45f
                    ),
                    radius = w * 0.45f,
                    center = Offset(cx, cy)
                )
                drawCircle(color = RoyalSoftGold, radius = w * 0.20f, center = Offset(cx, cy))
                drawCircle(color = Color(0xFF102D23), radius = w * 0.16f, center = Offset(cx + w * 0.08f, cy - h * 0.05f))
            }
            WeatherVisualType.PARTLY_CLOUDY, WeatherVisualType.CLOUDY, WeatherVisualType.FOG -> {
                if (visualType == WeatherVisualType.PARTLY_CLOUDY) {
                    drawCircle(
                        color = RoyalChampagneGold,
                        radius = w * 0.14f,
                        center = Offset(w * 0.34f, h * 0.32f)
                    )
                }
                val drift = sin(phase * Math.PI * 2).toFloat() * (w * 0.04f)
                drawCloudShape(
                    center = Offset(cx + drift, cy + h * 0.06f),
                    width = w * 0.62f,
                    color = if (visualType == WeatherVisualType.CLOUDY) Color(0xFFD5E3DA) else Color(0xFFF3F8F5)
                )
            }
            WeatherVisualType.DRIZZLE, WeatherVisualType.RAIN, WeatherVisualType.HEAVY_RAIN -> {
                drawCloudShape(
                    center = Offset(cx, h * 0.36f),
                    width = w * 0.64f,
                    color = Color(0xFFCBD5E1)
                )
                val dropCount = if (visualType == WeatherVisualType.HEAVY_RAIN) 5 else 3
                for (i in 0 until dropCount) {
                    val x = w * (0.28f + i * (0.44f / (dropCount - 1).coerceAtLeast(1)))
                    val fallOffset = ((phase + i * 0.23f) % 1f) * (h * 0.24f)
                    drawLine(
                        color = Color(0xFF60A5FA),
                        start = Offset(x, h * 0.56f + fallOffset),
                        end = Offset(x - 3f, h * 0.67f + fallOffset),
                        strokeWidth = if (visualType == WeatherVisualType.HEAVY_RAIN) 4f else 3f,
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherVisualType.THUNDERSTORM -> {
                drawCloudShape(
                    center = Offset(cx, h * 0.34f),
                    width = w * 0.64f,
                    color = Color(0xFF94A3B8)
                )
                val boltAlpha = if ((phase * 4f).toInt() % 2 == 0) 1f else 0.65f
                val bolt = Path().apply {
                    moveTo(cx + w * 0.02f, h * 0.48f)
                    lineTo(cx - w * 0.08f, h * 0.66f)
                    lineTo(cx + w * 0.02f, h * 0.66f)
                    lineTo(cx - w * 0.05f, h * 0.84f)
                }
                drawPath(
                    path = bolt,
                    color = RoyalChampagneGold.copy(alpha = boltAlpha),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCloudShape(
    center: Offset,
    width: Float,
    color: Color
) {
    val rMain = width * 0.24f
    drawCircle(color = color, radius = rMain, center = Offset(center.x - width * 0.16f, center.y + rMain * 0.15f))
    drawCircle(color = color, radius = rMain * 1.2f, center = Offset(center.x, center.y - rMain * 0.12f))
    drawCircle(color = color, radius = rMain * 0.92f, center = Offset(center.x + width * 0.20f, center.y + rMain * 0.22f))
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - width * 0.36f, center.y + rMain * 0.05f),
        size = Size(width * 0.76f, rMain * 1.05f),
        cornerRadius = CornerRadius(rMain, rMain)
    )
}

@Composable
fun WeatherMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    subValue: String = "",
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = RoyalProfileSurface,
        border = BorderStroke(1.dp, RoyalBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = RoyalChampagneGold, modifier = Modifier.size(20.dp))
            Text(
                text = value,
                color = RoyalWarmWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = label,
                color = RoyalTextSecondary,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subValue.isNotBlank()) {
                Text(
                    text = subValue,
                    color = RoyalSoftGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun HourlyForecastSection(
    hourly: List<HourlyForecastPoint>,
    currentLanguage: AppLanguage
) {
    if (hourly.isEmpty()) return
    val displayHours = hourly.take(16)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = L10n.t("weather_hourly_forecast", currentLanguage),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = RoyalWarmWhite,
            modifier = Modifier.testTag("weather_hourly_header")
        )

        // Compact Rain Probability & Temp Bar Chart
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = RoyalGreenSecondaryBg,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = L10n.t("weather_hourly_rain_chart", currentLanguage),
                    color = RoyalSoftGold,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val barPoints = displayHours.take(12)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    val slotW = size.width / barPoints.size.coerceAtLeast(1)
                    barPoints.forEachIndexed { idx, pt ->
                        val prob = pt.rainProbabilityPct
                        if (prob != null) {
                            val frac = (prob.coerceIn(0, 100) / 100f)
                            val barH = (size.height * 0.78f * frac).coerceAtLeast(4f)
                            val x = idx * slotW + slotW * 0.25f
                            drawRoundRect(
                                color = if (prob >= 50) Color(0xFF38BDF8) else RoyalChampagneGold.copy(alpha = 0.7f),
                                topLeft = Offset(x, size.height - barH),
                                size = Size(slotW * 0.5f, barH),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                    }
                }
            }
        }

        val unavailableLabel = L10n.t("weather_value_unavailable", currentLanguage)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("weather_hourly_list")
        ) {
            itemsIndexed(displayHours) { idx, pt ->
                val tempText = pt.tempC?.let { "${it.toInt()}°C" } ?: unavailableLabel
                val precipText = when {
                    pt.rainProbabilityPct != null -> "💧 ${pt.rainProbabilityPct}%"
                    pt.precipitationMm != null -> {
                        val periodSuffix = pt.precipPeriodHours?.let {
                            " (${L10n.format("weather_precip_next_hours", currentLanguage, it)})"
                        }.orEmpty()
                        "💧 ${String.format(Locale.US, "%.1f", pt.precipitationMm)} mm$periodSuffix"
                    }
                    else -> "💧 $unavailableLabel"
                }
                val windText = pt.windSpeedKmh?.let { "${it.toInt()} km/h" } ?: unavailableLabel

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RoyalGreenCardBg,
                    border = BorderStroke(1.dp, if (idx == 0) RoyalChampagneGold else RoyalBorder),
                    modifier = Modifier.width(102.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (idx == 0) L10n.t("weather_now_label", currentLanguage) else pt.hourLabel,
                            color = RoyalSoftGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tempText,
                            color = RoyalWarmWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = precipText,
                            color = Color(0xFF7DD3FC),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = windText,
                            color = RoyalTextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyForecastCard(
    dayIndex: Int,
    point: DailyForecastPoint,
    currentLanguage: AppLanguage
) {
    val unavailableLabel = L10n.t("weather_value_unavailable", currentLanguage)
    val label = when (dayIndex) {
        0 -> L10n.t("weather_today", currentLanguage)
        1 -> L10n.t("weather_tomorrow", currentLanguage)
        else -> point.dayLabelIst.ifBlank { point.dateIso.takeLast(5) }
    }
    val condition = WmoWeatherMapper.getConditionLabel(point.weatherCode, currentLanguage)
    val tempRangeText = if (point.tempMaxC != null && point.tempMinC != null) {
        "${point.tempMaxC.toInt()}° / ${point.tempMinC.toInt()}°C"
    } else {
        unavailableLabel
    }
    val rainText = when {
        point.rainProbabilityMaxPct != null && point.precipitationSumMm != null ->
            "🌧 ${point.rainProbabilityMaxPct}% (${String.format(Locale.US, "%.1f", point.precipitationSumMm)} mm)"
        point.precipitationSumMm != null ->
            "🌧 ${String.format(Locale.US, "%.1f", point.precipitationSumMm)} mm"
        else -> "🌧 $unavailableLabel"
    }
    val windText = point.windSpeedMaxKmh?.let { "💨 ${it.toInt()} km/h" } ?: "💨 $unavailableLabel"

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalProfileSurface),
        border = BorderStroke(1.dp, RoyalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weather_daily_row_$dayIndex")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedWeatherArtwork(
                visualType = WmoWeatherMapper.toVisualType(point.weatherCode, true),
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$label • $condition",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = RoyalWarmWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tempRangeText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = RoyalChampagneGold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = rainText,
                        color = Color(0xFF93C5FD),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = windText,
                        color = RoyalTextSecondary,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun FieldWork24hSection(
    summary: FieldWork24hSummary,
    currentLanguage: AppLanguage
) {
    val unavailableLabel = L10n.t("weather_value_unavailable", currentLanguage)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalProfileSurface),
        border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weather_fieldwork_24h_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = L10n.t("weather_fieldwork_24h_title", currentLanguage),
                color = RoyalWarmWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(
                text = L10n.t("weather_fieldwork_24h_sub", currentLanguage),
                color = RoyalTextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )

            if (!summary.indicatorsEnabled) {
                val reasonKey = when (summary.disabledReason) {
                    FieldWorkDisabledReason.STALE_CACHE -> "weather_fieldwork_disabled_stale"
                    FieldWorkDisabledReason.TOO_COARSE -> "weather_fieldwork_disabled_coarse"
                    FieldWorkDisabledReason.MISSING_DATA, null -> "weather_fieldwork_disabled_missing"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RoyalWarningBg,
                    border = BorderStroke(1.dp, RoyalWarningText.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weather_fieldwork_disabled_banner")
                ) {
                    Text(
                        text = L10n.t(reasonKey, currentLanguage),
                        color = RoyalWarningText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (summary.periods.isNotEmpty()) {
                val displayPeriods = summary.periods.take(8)
                displayPeriods.forEachIndexed { idx, p ->
                    val rainVal = p.precipitationMm?.let { mm ->
                        val periodTxt = p.periodHours?.let {
                            " (${L10n.format("weather_precip_next_hours", currentLanguage, it)})"
                        }.orEmpty()
                        "${String.format(Locale.US, "%.1f", mm)} mm$periodTxt"
                    } ?: unavailableLabel
                    val windVal = p.windSpeedKmh?.let { "${it.toInt()} km/h" } ?: unavailableLabel
                    val tempVal = p.tempC?.let { "${it.toInt()}°C" } ?: unavailableLabel

                    val rowBorder = if (!summary.indicatorsEnabled) {
                        RoyalBorder.copy(alpha = 0.5f)
                    } else if ((p.precipitationMm ?: 0.0) >= 2.0 || (p.windSpeedKmh ?: 0.0) >= 20.0) {
                        RoyalWarningText.copy(alpha = 0.45f)
                    } else {
                        RoyalSuccessText.copy(alpha = 0.4f)
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RoyalGreenSecondaryBg,
                        border = BorderStroke(1.dp, rowBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("weather_fieldwork_period_$idx")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (p.istRangeLabel.endsWith("IST")) p.istRangeLabel else "${p.istRangeLabel} IST",
                                    color = if (summary.indicatorsEnabled) RoyalSoftGold else RoyalTextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                                Text(
                                    text = "$tempVal • 💨 $windVal",
                                    color = RoyalTextPrimary,
                                    fontSize = 11.5.sp
                                )
                            }
                            Text(
                                text = "🌧 $rainVal",
                                color = if (p.precipitationMm == null) RoyalAlertText else Color(0xFF93C5FD),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }
    }
}
