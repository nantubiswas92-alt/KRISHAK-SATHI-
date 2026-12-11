package com.example.ui.events

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AgriEventCategory
import com.example.data.model.AgriEventItem
import com.example.data.model.AppLanguage
import com.example.data.model.DownloadFileFormat
import com.example.data.model.EventRegionFocus
import com.example.data.model.PosterFormat
import com.example.data.model.PosterTheme
import com.example.ui.theme.LivingEarthChampagneGold
import com.example.ui.theme.LivingEarthEmerald
import com.example.ui.theme.LivingEarthForestGreen
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalSuccessBg
import com.example.ui.theme.RoyalSuccessText
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.RoyalWarningBg
import com.example.ui.theme.RoyalWarningText
import com.example.util.AgriEventPosterRenderer
import com.example.util.L10n
import java.util.Calendar

private enum class CalendarDisplayMode {
    MONTHLY,
    WEEKLY,
    LIST
}

private enum class CalendarScheduleFilter {
    ALL,
    CONFIRMED_ONLY,
    UNCONFIRMED_ONLY
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventsCalendarTabContent(
    events: List<AgriEventItem>,
    language: AppLanguage,
    isExporting: Boolean,
    onSelectEvent: (AgriEventItem) -> Unit,
    onExportCsv: (List<AgriEventItem>) -> Unit,
    onExportIcs: (AgriEventItem) -> Unit
) {
    val todayCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH) + 1) } // 1..12
    var selectedDay by remember { mutableIntStateOf(0) } // 0 = show whole month
    var displayMode by remember { mutableStateOf(CalendarDisplayMode.MONTHLY) }
    var scheduleFilter by remember { mutableStateOf(CalendarScheduleFilter.ALL) }
    var selectedCategory by remember { mutableStateOf<AgriEventCategory?>(null) }
    var selectedRegion by remember { mutableStateOf<EventRegionFocus?>(null) }

    val baseFiltered = remember(events, scheduleFilter, selectedCategory, selectedRegion) {
        events.filter { ev ->
            val matchSchedule = when (scheduleFilter) {
                CalendarScheduleFilter.ALL -> true
                CalendarScheduleFilter.CONFIRMED_ONLY -> ev.hasConfirmedDate()
                CalendarScheduleFilter.UNCONFIRMED_ONLY -> !ev.hasConfirmedDate()
            }
            val matchCat = selectedCategory == null || ev.category() == selectedCategory
            val matchRegion = selectedRegion == null || ev.regionFocus() == selectedRegion
            matchSchedule && matchCat && matchRegion
        }
    }

    val confirmedThisMonth = remember(baseFiltered, displayMonth) {
        baseFiltered.filter { ev ->
            ev.hasConfirmedDate() && ev.resolvedMonthOrZero() == displayMonth
        }
    }
    val confirmedDaysMap = remember(confirmedThisMonth) {
        confirmedThisMonth.groupBy { it.resolvedDayOrZero() }
    }
    val unconfirmedEvents = remember(baseFiltered) {
        baseFiltered.filter { !it.hasConfirmedDate() }
    }

    val displayedMonthEvents = remember(baseFiltered, confirmedThisMonth, selectedDay, displayMode, scheduleFilter) {
        when (displayMode) {
            CalendarDisplayMode.LIST -> baseFiltered
            CalendarDisplayMode.MONTHLY, CalendarDisplayMode.WEEKLY -> {
                if (selectedDay > 0) {
                    confirmedDaysMap[selectedDay].orEmpty()
                } else {
                    confirmedThisMonth
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // View Mode Switcher (Monthly / Weekly / List) + Schedule Status
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
            border = BorderStroke(1.dp, RoyalBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple(CalendarDisplayMode.MONTHLY, Icons.Default.CalendarMonth, L10n.t("le_events_cal_month", language)),
                        Triple(CalendarDisplayMode.WEEKLY, Icons.Default.ViewWeek, L10n.t("le_events_cal_week", language)),
                        Triple(CalendarDisplayMode.LIST, Icons.Default.ViewList, L10n.t("le_events_cal_list", language))
                    ).forEach { (mode, icon, label) ->
                        val active = displayMode == mode
                        Surface(
                            color = if (active) LivingEarthEmerald else RoyalGreenSecondaryBg,
                            border = BorderStroke(1.dp, if (active) LivingEarthChampagneGold else RoyalBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { displayMode = mode }
                                .testTag("events_cal_mode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(icon, contentDescription = label, tint = if (active) Color.White else RoyalSoftGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    color = if (active) Color.White else RoyalTextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Month Navigator (for Monthly & Weekly modes)
                if (displayMode != CalendarDisplayMode.LIST) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                selectedDay = 0
                                if (displayMonth == 1) {
                                    displayMonth = 12
                                    displayYear -= 1
                                } else {
                                    displayMonth -= 1
                                }
                            },
                            modifier = Modifier.size(48.dp).testTag("events_cal_prev_month")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month", tint = RoyalSoftGold)
                        }
                        Text(
                            text = "${AgriEventItem.monthLabel(displayMonth, language)} $displayYear",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            modifier = Modifier.testTag("events_cal_month_label")
                        )
                        IconButton(
                            onClick = {
                                selectedDay = 0
                                if (displayMonth == 12) {
                                    displayMonth = 1
                                    displayYear += 1
                                } else {
                                    displayMonth += 1
                                }
                            },
                            modifier = Modifier.size(48.dp).testTag("events_cal_next_month")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month", tint = RoyalSoftGold)
                        }
                    }
                }

                // Monthly Grid
                if (displayMode == CalendarDisplayMode.MONTHLY) {
                    MonthGridView(
                        year = displayYear,
                        month1Based = displayMonth,
                        selectedDay = selectedDay,
                        confirmedDays = confirmedDaysMap.keys,
                        onSelectDay = { day -> selectedDay = if (selectedDay == day) 0 else day }
                    )
                }

                // Weekly Strip
                if (displayMode == CalendarDisplayMode.WEEKLY) {
                    val cal = remember(displayYear, displayMonth) {
                        Calendar.getInstance().apply { set(displayYear, displayMonth - 1, 1) }
                    }
                    val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    val anchorDay = if (selectedDay > 0) selectedDay else if (confirmedDaysMap.isNotEmpty()) confirmedDaysMap.keys.min() else 1
                    val startDay = ((anchorDay - 1) / 7) * 7 + 1
                    val weekDays = (startDay..minOf(startDay + 6, maxDays)).toList()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        weekDays.forEach { d ->
                            val hasEv = d in confirmedDaysMap
                            val isSel = selectedDay == d
                            Surface(
                                color = when {
                                    isSel -> LivingEarthEmerald
                                    hasEv -> RoyalSuccessBg
                                    else -> RoyalGreenSecondaryBg
                                },
                                border = BorderStroke(
                                    width = if (isSel || hasEv) 1.5.dp else 1.dp,
                                    color = if (isSel) LivingEarthChampagneGold else if (hasEv) LivingEarthEmerald else RoyalBorder
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 54.dp)
                                    .clickable { selectedDay = if (isSel) 0 else d }
                            ) {
                                Column(
                                    modifier = Modifier.padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "$d",
                                        color = if (isSel) Color.White else RoyalTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    if (hasEv) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(LivingEarthChampagneGold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Schedule, Category, Region filters
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        CalendarScheduleFilter.ALL to L10n.t("le_events_filter_all", language),
                        CalendarScheduleFilter.CONFIRMED_ONLY to L10n.t("le_events_filter_confirmed", language),
                        CalendarScheduleFilter.UNCONFIRMED_ONLY to L10n.t("le_events_filter_unconfirmed", language)
                    ).forEach { (flt, lbl) ->
                        FilterChip(
                            selected = scheduleFilter == flt,
                            onClick = { scheduleFilter = flt },
                            label = { Text(lbl, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGreenEmerald,
                                selectedLabelColor = RoyalSoftGold,
                                containerColor = RoyalGreenSecondaryBg,
                                labelColor = RoyalTextSecondary
                            )
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedRegion == null,
                        onClick = { selectedRegion = null },
                        label = { Text(L10n.t("le_events_all_regions", language), fontSize = 11.sp) }
                    )
                    EventRegionFocus.entries.forEach { reg ->
                        FilterChip(
                            selected = selectedRegion == reg,
                            onClick = { selectedRegion = if (selectedRegion == reg) null else reg },
                            label = { Text(reg.getTitle(language), fontSize = 11.sp) }
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text(L10n.t("le_events_all_categories", language), fontSize = 11.sp) }
                    )
                    AgriEventCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text("${cat.emoji} ${cat.getTitle(language)}", fontSize = 11.sp) }
                        )
                    }
                }

                // Quick CSV Export for filtered events
                OutlinedButton(
                    onClick = { onExportCsv(baseFiltered) },
                    enabled = !isExporting && baseFiltered.isNotEmpty(),
                    border = BorderStroke(1.dp, LivingEarthChampagneGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("events_cal_export_csv_btn")
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = L10n.t("le_events_export_csv", language),
                        color = RoyalSoftGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Displayed events for selected day/month or list
        if (displayedMonthEvents.isEmpty()) {
            Surface(
                color = RoyalGreenSecondaryBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RoyalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when (language) {
                        AppLanguage.BENGALI -> "এই মাস বা ফিল্টারে কোনো নিশ্চিত-তারিখের অনুষ্ঠান নেই।"
                        AppLanguage.HINDI -> "इस माह या फ़िल्टर में कोई निश्चित-तिथि कार्यक्रम नहीं है।"
                        AppLanguage.ENGLISH -> "No confirmed-date events match this month or filter selection."
                    },
                    color = RoyalTextSecondary,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            displayedMonthEvents.forEach { ev ->
                CalendarEventCompactRow(
                    event = ev,
                    language = language,
                    isExporting = isExporting,
                    onClick = { onSelectEvent(ev) },
                    onExportIcs = { onExportIcs(ev) }
                )
            }
        }

        // Clearly separated section for Regional/Variable-Schedule Events whose official date is not yet confirmed
        if (displayMode != CalendarDisplayMode.LIST &&
            scheduleFilter != CalendarScheduleFilter.CONFIRMED_ONLY &&
            unconfirmedEvents.isNotEmpty()
        ) {
            Surface(
                color = RoyalWarningBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RoyalGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (language) {
                            AppLanguage.BENGALI -> "ঘোষণা-অপেক্ষমাণ / পরিবর্তনশীল পঞ্জিকা অনুষ্ঠান (তারিখ এখনও নির্ধারিত হয়নি)"
                            AppLanguage.HINDI -> "आगामी / पंचांग-आधारित कार्यक्रम (तिथि अभी निश्चित नहीं है)"
                            AppLanguage.ENGLISH -> "Variable / Pending Official Announcement (Date Not Confirmed)"
                        },
                        color = RoyalWarningText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    unconfirmedEvents.forEach { ev ->
                        CalendarEventCompactRow(
                            event = ev,
                            language = language,
                            isExporting = isExporting,
                            onClick = { onSelectEvent(ev) },
                            onExportIcs = { onExportIcs(ev) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthGridView(
    year: Int,
    month1Based: Int,
    selectedDay: Int,
    confirmedDays: Set<Int>,
    onSelectDay: (Int) -> Unit
) {
    val firstDayCal = remember(year, month1Based) {
        Calendar.getInstance().apply {
            set(year, month1Based - 1, 1)
        }
    }
    val daysInMonth = firstDayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val startOffset = (firstDayCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
    val cells = remember(year, month1Based, daysInMonth, startOffset) {
        buildList {
            repeat(startOffset) { add(0) }
            for (d in 1..daysInMonth) add(d)
            while (size % 7 != 0) add(0)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dow ->
                Text(
                    text = dow,
                    color = RoyalSoftGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        cells.chunked(7).forEach { weekRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weekRow.forEach { dayNum ->
                    if (dayNum == 0) {
                        Spacer(modifier = Modifier.weight(1f).height(40.dp))
                    } else {
                        val hasEv = dayNum in confirmedDays
                        val isSel = dayNum == selectedDay
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isSel -> LivingEarthEmerald
                                        hasEv -> RoyalSuccessBg
                                        else -> RoyalGreenSecondaryBg
                                    }
                                )
                                .border(
                                    width = if (isSel || hasEv) 1.3.dp else 0.7.dp,
                                    color = if (isSel) LivingEarthChampagneGold else if (hasEv) LivingEarthEmerald else RoyalBorder,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectDay(dayNum) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$dayNum",
                                    color = if (isSel) Color.White else RoyalTextPrimary,
                                    fontWeight = if (hasEv || isSel) FontWeight.ExtraBold else FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                                if (hasEv) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(LivingEarthChampagneGold)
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

@Composable
private fun CalendarEventCompactRow(
    event: AgriEventItem,
    language: AppLanguage,
    isExporting: Boolean,
    onClick: () -> Unit,
    onExportIcs: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
        border = BorderStroke(1.dp, RoyalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = event.getTitle(language),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
                EventDateStatusBadge(event = event, language = language)
                Text(
                    text = "${event.getVenue(language)} • ${event.regionFocus().getTitle(language)}",
                    color = RoyalTextSecondary,
                    fontSize = 11.sp
                )
            }
            if (event.hasConfirmedDate() && event.downloadAllowed) {
                OutlinedButton(
                    onClick = onExportIcs,
                    enabled = !isExporting,
                    border = BorderStroke(1.dp, LivingEarthChampagneGold),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = "Export ICS", tint = RoyalSoftGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(".ICS", color = RoyalSoftGold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventPosterStudioTabContent(
    events: List<AgriEventItem>,
    selectedEventId: String?,
    onSelectEventId: (String) -> Unit,
    language: AppLanguage,
    isExporting: Boolean,
    onDownloadPoster: (AgriEventItem, PosterTheme, PosterFormat, DownloadFileFormat) -> Unit,
    onSharePoster: (AgriEventItem, PosterTheme, PosterFormat) -> Unit
) {
    val context = LocalContext.current
    val activeEvent = remember(events, selectedEventId) {
        events.firstOrNull { it.id == selectedEventId } ?: events.firstOrNull()
    }
    var selectedTheme by remember(activeEvent?.id) {
        mutableStateOf(activeEvent?.posterTheme() ?: PosterTheme.ROYAL_GREEN_GOLD)
    }
    var selectedFormat by remember { mutableStateOf(PosterFormat.SQUARE_1080X1080) }
    var selectedFileType by remember { mutableStateOf(DownloadFileFormat.PNG) }

    if (activeEvent == null) {
        Text(
            text = "No events available for poster generation.",
            color = RoyalTextSecondary,
            modifier = Modifier.padding(16.dp)
        )
        return
    }

    val previewBitmap: Bitmap? = remember(activeEvent.id, language, selectedTheme, selectedFormat) {
        runCatching {
            AgriEventPosterRenderer.renderPosterBitmap(
                context = context,
                event = activeEvent,
                language = language,
                theme = selectedTheme,
                format = selectedFormat
            )
        }.getOrNull()
    }

    DisposableEffect(previewBitmap) {
        onDispose {
            // Let Compose/GC handle reuse safely; bitmap lifecycle managed cleanly per selection
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
            border = BorderStroke(1.dp, LivingEarthChampagneGold.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = L10n.t("le_events_poster_studio_title", language),
                    color = LivingEarthChampagneGold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp
                )
                Text(
                    text = L10n.t("le_events_poster_studio_sub", language),
                    color = RoyalTextSecondary,
                    fontSize = 12.sp
                )

                // 1. Event Selector
                Text(
                    text = when (language) {
                        AppLanguage.BENGALI -> "১. অনুষ্ঠান নির্বাচন করুন:"
                        AppLanguage.HINDI -> "१. कार्यक्रम चुनें:"
                        AppLanguage.ENGLISH -> "1. Select Event:"
                    },
                    color = RoyalSoftGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    events.take(10).forEach { ev ->
                        FilterChip(
                            selected = ev.id == activeEvent.id,
                            onClick = { onSelectEventId(ev.id) },
                            label = { Text(ev.getTitle(language).take(28), fontSize = 11.sp) }
                        )
                    }
                }

                // 2. 6 Themes
                Text(
                    text = when (language) {
                        AppLanguage.BENGALI -> "২. পোস্টার থিম (৬টি ডিজাইন):"
                        AppLanguage.HINDI -> "२. पोस्टर थीम (६ डिज़ाइन):"
                        AppLanguage.ENGLISH -> "2. Poster Theme (6 Styles):"
                    },
                    color = RoyalSoftGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PosterTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = selectedTheme == theme,
                            onClick = { selectedTheme = theme },
                            label = { Text(theme.getTitle(language), fontSize = 11.sp) },
                            modifier = Modifier.testTag("poster_theme_${theme.code.lowercase()}")
                        )
                    }
                }

                // 3. 5 Formats
                Text(
                    text = when (language) {
                        AppLanguage.BENGALI -> "৩. মাপ ও ফরম্যাট (৫টি সাইজ):"
                        AppLanguage.HINDI -> "३. आकार व प्रारूप (५ साइज):"
                        AppLanguage.ENGLISH -> "3. Canvas Size & Resolution (5 Formats):"
                    },
                    color = RoyalSoftGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PosterFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = selectedFormat == fmt,
                            onClick = { selectedFormat = fmt },
                            label = { Text("${fmt.getTitle(language)} (${fmt.specLabel})", fontSize = 11.sp) },
                            modifier = Modifier.testTag("poster_format_${fmt.code.lowercase()}")
                        )
                    }
                }

                // 4. Live Rendered Preview
                if (previewBitmap != null) {
                    val ratio = selectedFormat.widthPx.toFloat() / selectedFormat.heightPx.toFloat()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF071D14), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Generated poster preview for ${activeEvent.getTitle(language)}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth(if (ratio < 0.8f) 0.72f else 1f)
                                .aspectRatio(ratio)
                                .clip(RoundedCornerShape(10.dp))
                                .testTag("poster_live_preview_img")
                        )
                    }
                }

                // 5. File Output Format (PNG / JPG / WebP / PDF)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        DownloadFileFormat.PNG,
                        DownloadFileFormat.JPG,
                        DownloadFileFormat.WEBP,
                        DownloadFileFormat.PDF
                    ).forEach { fileFmt ->
                        FilterChip(
                            selected = selectedFileType == fileFmt,
                            onClick = { selectedFileType = fileFmt },
                            label = { Text(fileFmt.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onDownloadPoster(activeEvent, selectedTheme, selectedFormat, selectedFileType)
                        },
                        enabled = !isExporting && activeEvent.downloadAllowed,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("poster_studio_download_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${L10n.t("le_events_download_btn", language)} (${selectedFileType.label})",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                    OutlinedButton(
                        onClick = { onSharePoster(activeEvent, selectedTheme, selectedFormat) },
                        enabled = !isExporting && activeEvent.downloadAllowed,
                        border = BorderStroke(1.dp, LivingEarthChampagneGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("poster_studio_share_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = L10n.t("le_events_share_btn", language),
                            color = RoyalSoftGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }
    }
}
