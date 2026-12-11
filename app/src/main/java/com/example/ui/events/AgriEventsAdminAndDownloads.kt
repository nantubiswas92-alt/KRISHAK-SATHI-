package com.example.ui.events

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AgriEventCategory
import com.example.data.model.AgriEventItem
import com.example.data.model.AppLanguage
import com.example.data.model.EventDateStatus
import com.example.data.model.EventGalleryCategory
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.EventMediaStatus
import com.example.data.model.EventNotificationTopic
import com.example.data.model.EventPhotoAsset
import com.example.data.model.EventRegionFocus
import com.example.data.model.EventVideoAsset
import com.example.data.model.PosterTheme
import com.example.data.remote.AgriEventsRepository
import com.example.ui.theme.LivingEarthChampagneGold
import com.example.ui.theme.LivingEarthEmerald
import com.example.ui.theme.LivingEarthForestGreen
import com.example.ui.theme.RoyalAlertText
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
import com.example.ui.theme.royalOutlinedTextFieldColors
import com.example.util.ExportedFileResult
import com.example.util.L10n
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EventsDownloadCenterTabContent(
    events: List<AgriEventItem>,
    photos: List<EventPhotoAsset>,
    language: AppLanguage,
    isExporting: Boolean,
    lastExported: ExportedFileResult?,
    onDownloadZipPack: () -> Unit,
    onDownloadCsvDirectory: () -> Unit,
    onDownloadEventPdf: (AgriEventItem) -> Unit,
    onDownloadEventIcs: (AgriEventItem) -> Unit,
    onOpenPosterStudioForEvent: (AgriEventItem) -> Unit,
    onShareExported: (ExportedFileResult) -> Unit
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (lastExported != null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = RoyalSuccessBg),
                border = BorderStroke(1.5.dp, LivingEarthEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("events_last_export_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = RoyalSuccessText)
                        Text(
                            text = L10n.t("le_events_export_ready", language),
                            color = RoyalSuccessText,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                    Text(
                        text = "${lastExported.fileName} (${lastExported.byteCount / 1024} KB • Downloads/KrishakSathi)",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onShareExported(lastExported) },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(L10n.t("le_events_share_btn", language), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(lastExported.shareUri, lastExported.mimeType)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(openIntent)
                                }
                            },
                            border = BorderStroke(1.dp, LivingEarthChampagneGold),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = when (language) {
                                    AppLanguage.BENGALI -> "খুলুন"
                                    AppLanguage.HINDI -> "खोलें"
                                    AppLanguage.ENGLISH -> "Open File"
                                },
                                color = LivingEarthChampagneGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Bulk Downloads Card (ZIP Collection Pack & CSV Directory)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
            border = BorderStroke(1.dp, LivingEarthChampagneGold.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = L10n.t("le_events_download_center_title", language),
                    color = LivingEarthChampagneGold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp
                )
                Text(
                    text = L10n.t("le_events_download_center_sub", language),
                    color = RoyalTextSecondary,
                    fontSize = 12.sp
                )
                Button(
                    onClick = onDownloadZipPack,
                    enabled = !isExporting && (photos.any { it.canDownload() } || events.any { it.downloadAllowed }),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("events_download_zip_btn")
                ) {
                    Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = L10n.t("le_events_download_zip", language),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
                OutlinedButton(
                    onClick = onDownloadCsvDirectory,
                    enabled = !isExporting && events.any { it.downloadAllowed },
                    border = BorderStroke(1.dp, LivingEarthChampagneGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("events_download_csv_btn")
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = L10n.t("le_events_export_csv", language),
                        color = RoyalSoftGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }

        // Per-Event Download Cards (PDF sheet, Poster studio, .ICS if date confirmed)
        events.forEach { ev ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                border = BorderStroke(1.dp, RoyalBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = ev.getTitle(language),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    EventDateStatusBadge(event = ev, language = language)

                    if (!ev.downloadAllowed) {
                        Text(
                            text = when (language) {
                                AppLanguage.BENGALI -> "অ্যাডমিন দ্বারা ডাউনলোড বন্ধ রাখা হয়েছে।"
                                AppLanguage.HINDI -> "एडमिन द्वारा डाउनलोड निष्क्रिय है।"
                                AppLanguage.ENGLISH -> "Download disabled by Administrator."
                            },
                            color = RoyalWarningText,
                            fontSize = 11.5.sp
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onDownloadEventPdf(ev) },
                                enabled = !isExporting,
                                border = BorderStroke(1.dp, RoyalBorder),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("PDF", color = RoyalTextPrimary, fontSize = 11.5.sp)
                            }
                            OutlinedButton(
                                onClick = { onOpenPosterStudioForEvent(ev) },
                                border = BorderStroke(1.dp, LivingEarthChampagneGold),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = when (language) {
                                        AppLanguage.BENGALI -> "পোস্টার"
                                        AppLanguage.HINDI -> "पोस्टर"
                                        AppLanguage.ENGLISH -> "Poster"
                                    },
                                    color = LivingEarthChampagneGold,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (ev.hasConfirmedDate()) {
                                OutlinedButton(
                                    onClick = { onDownloadEventIcs(ev) },
                                    enabled = !isExporting,
                                    border = BorderStroke(1.dp, RoyalBorder),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(".ICS", color = RoyalTextPrimary, fontSize = 11.5.sp)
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
fun EventsVideoGalleryTabContent(
    videos: List<EventVideoAsset>,
    language: AppLanguage
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = RoyalGreenCardBg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = L10n.t("le_events_videos_title", language),
                    color = LivingEarthChampagneGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
                Text(
                    text = L10n.t("le_events_videos_sub", language),
                    color = RoyalTextSecondary,
                    fontSize = 12.sp
                )
            }
        }
        videos.forEach { vid ->
            EventVideoCard(video = vid, language = language)
        }
    }
}

@Composable
fun EventsNotificationTopicsTabContent(
    subscriptions: Map<String, Boolean>,
    language: AppLanguage,
    onToggleTopic: (EventNotificationTopic, Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
        border = BorderStroke(1.dp, RoyalBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = LivingEarthChampagneGold)
                Text(
                    text = L10n.t("le_events_alerts_title", language),
                    color = LivingEarthChampagneGold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
            Text(
                text = L10n.t("le_events_alerts_sub", language),
                color = RoyalTextSecondary,
                fontSize = 12.sp
            )

            EventNotificationTopic.entries.forEachIndexed { idx, topic ->
                val enabled = subscriptions[topic.code] ?: true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = topic.getTitle(language),
                        color = RoyalTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(
                        checked = enabled,
                        onCheckedChange = { onToggleTopic(topic, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = LivingEarthEmerald
                        ),
                        modifier = Modifier.testTag("event_topic_toggle_${topic.code}")
                    )
                }
                if (idx < EventNotificationTopic.entries.lastIndex) {
                    HorizontalDivider(color = RoyalBorder.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminEventManagementTabContent(
    repository: AgriEventsRepository,
    allEvents: List<AgriEventItem>,
    allPhotos: List<EventPhotoAsset>,
    language: AppLanguage,
    onFeedbackMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAdmin = remember { UserSessionManager.isAdmin(context) }

    if (!isAdmin) {
        Surface(
            color = RoyalWarningBg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, RoyalGold)
        ) {
            Text(
                text = "Administrator verification required to manage agriculture events or media.",
                color = RoyalWarningText,
                modifier = Modifier.padding(14.dp)
            )
        }
        return
    }

    var titleEn by remember { mutableStateOf("") }
    var titleBn by remember { mutableStateOf("") }
    var titleHi by remember { mutableStateOf("") }
    var subtitleEn by remember { mutableStateOf("") }
    var descriptionEn by remember { mutableStateOf("") }
    var venueEn by remember { mutableStateOf("Siliguri, West Bengal") }
    var organizerEn by remember { mutableStateOf("") }
    var officialUrl by remember { mutableStateOf("https://") }
    var districtName by remember { mutableStateOf("Darjeeling / Siliguri") }
    var stateName by remember { mutableStateOf("West Bengal") }
    var selectedCategory by remember { mutableStateOf(AgriEventCategory.EXHIBITION_MELA) }
    var selectedRegion by remember { mutableStateOf(EventRegionFocus.NORTH_BENGAL) }
    var selectedDateStatus by remember { mutableStateOf(EventDateStatus.DATE_NOT_CONFIRMED) }
    var confirmedDateIso by remember { mutableStateOf("") }
    var downloadAllowed by remember { mutableStateOf(true) }
    var uploadedPhotoUrl by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }

    var mediaTitleEn by remember { mutableStateOf("") }
    var selectedGalleryCategory by remember { mutableStateOf(EventGalleryCategory.FARMERS) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isBusy = true
            scope.launch {
                val res = repository.adminUploadMediaToStorage("photos", uri, "jpg", "image/jpeg")
                isBusy = false
                res.onSuccess { uploaded ->
                    uploadedPhotoUrl = uploaded.downloadUrl
                    onFeedbackMessage("Uploaded image securely to Firebase Storage.")
                }.onFailure { err ->
                    onFeedbackMessage(err.message ?: "Storage upload failed.")
                }
            }
        }
    }

    val photoGalleryUploader = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isBusy = true
            scope.launch {
                val res = repository.adminUploadMediaToStorage("gallery", uri, "jpg", "image/jpeg")
                res.onSuccess { uploaded ->
                    val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    val cleanTitle = mediaTitleEn.ifBlank { "${selectedGalleryCategory.titleEn} Showcase Photo" }
                    val saveRes = repository.adminSavePhotoAsset(
                        EventPhotoAsset(
                            id = "",
                            categoryCode = selectedGalleryCategory.code,
                            titleBn = cleanTitle,
                            titleHi = cleanTitle,
                            titleEn = cleanTitle,
                            descriptionBn = cleanTitle,
                            descriptionHi = cleanTitle,
                            descriptionEn = cleanTitle,
                            photographerSource = "KRISHAK SATHI Admin Upload",
                            licenseNotice = "Authorized Platform Media",
                            uploadDateIso = todayIso,
                            drawableResName = "img_event_kisan_mela_1796296525523",
                            remoteImageUrl = uploaded.downloadUrl,
                            mediaStatusWire = EventMediaStatus.APPROVED.wireValue,
                            downloadAllowed = true
                        )
                    )
                    isBusy = false
                    saveRes.onSuccess {
                        mediaTitleEn = ""
                        onFeedbackMessage("Approved gallery photo saved & published.")
                    }.onFailure { err ->
                        onFeedbackMessage(err.message ?: "Failed saving photo metadata.")
                    }
                }.onFailure { err ->
                    isBusy = false
                    onFeedbackMessage(err.message ?: "Photo upload failed.")
                }
            }
        }
    }

    val videoMp4Uploader = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isBusy = true
            scope.launch {
                val res = repository.adminUploadMediaToStorage("videos", uri, "mp4", "video/mp4")
                res.onSuccess { uploaded ->
                    val vidTitle = mediaTitleEn.ifBlank { "Agricultural Event Highlight Video" }
                    val saveRes = repository.adminSaveVideoAsset(
                        EventVideoAsset(
                            id = "",
                            titleBn = vidTitle,
                            titleHi = vidTitle,
                            titleEn = vidTitle,
                            descriptionBn = vidTitle,
                            descriptionHi = vidTitle,
                            descriptionEn = vidTitle,
                            categoryCode = selectedCategory.code,
                            regionFocusCode = selectedRegion.code,
                            durationLabel = "Uploaded MP4",
                            sourceOrLicense = "Authorized KRISHAK SATHI Admin Upload",
                            thumbnailResName = "img_event_kisan_mela_1796296525523",
                            mp4Url = uploaded.downloadUrl,
                            mediaStatusWire = EventMediaStatus.APPROVED.wireValue,
                            downloadAllowed = true
                        )
                    )
                    isBusy = false
                    saveRes.onSuccess {
                        onFeedbackMessage("Authorized MP4 video uploaded & published.")
                    }.onFailure { err ->
                        onFeedbackMessage(err.message ?: "Failed saving video entry.")
                    }
                }.onFailure { err ->
                    isBusy = false
                    onFeedbackMessage(err.message ?: "MP4 upload failed.")
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Create / Publish New Event Form
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
            border = BorderStroke(1.dp, LivingEarthChampagneGold)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = LivingEarthChampagneGold)
                    Text(
                        text = L10n.t("le_events_admin_create_title", language),
                        color = LivingEarthChampagneGold,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }

                OutlinedTextField(
                    value = titleEn,
                    onValueChange = { titleEn = it },
                    label = { Text("Event Title (English)*") },
                    colors = royalOutlinedTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_event_title_en_input")
                )
                OutlinedTextField(
                    value = titleBn,
                    onValueChange = { titleBn = it },
                    label = { Text("অনুষ্ঠানের শিরোনাম (বাংলা)") },
                    colors = royalOutlinedTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = titleHi,
                    onValueChange = { titleHi = it },
                    label = { Text("कार्यक्रम का शीर्षक (हिन्दी)") },
                    colors = royalOutlinedTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitleEn,
                    onValueChange = { subtitleEn = it },
                    label = { Text("Subtitle / Theme") },
                    colors = royalOutlinedTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = descriptionEn,
                    onValueChange = { descriptionEn = it },
                    label = { Text("Event Overview Description") },
                    colors = royalOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = districtName,
                        onValueChange = { districtName = it },
                        label = { Text("District / City") },
                        colors = royalOutlinedTextFieldColors(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stateName,
                        onValueChange = { stateName = it },
                        label = { Text("State") },
                        colors = royalOutlinedTextFieldColors(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = venueEn,
                    onValueChange = { venueEn = it },
                    label = { Text("Venue") },
                    colors = royalOutlinedTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = organizerEn,
                    onValueChange = { organizerEn = it },
                    label = { Text("Organizer / Department") },
                    colors = royalOutlinedTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = officialUrl,
                    onValueChange = { officialUrl = it },
                    label = { Text("Official Verification Source URL (HTTPS)") },
                    colors = royalOutlinedTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category & Region Focus", color = RoyalSoftGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AgriEventCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text("${cat.emoji} ${cat.getTitle(language)}", fontSize = 10.5.sp) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EventRegionFocus.entries.forEach { reg ->
                        FilterChip(
                            selected = selectedRegion == reg,
                            onClick = { selectedRegion = reg },
                            label = { Text(reg.getTitle(language), fontSize = 10.5.sp) }
                        )
                    }
                }

                Text("Official Date Status (Never fabricate unverified dates)", color = RoyalSoftGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedDateStatus == EventDateStatus.DATE_NOT_CONFIRMED,
                        onClick = { selectedDateStatus = EventDateStatus.DATE_NOT_CONFIRMED },
                        label = { Text("Date Not Confirmed", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = selectedDateStatus == EventDateStatus.CONFIRMED,
                        onClick = { selectedDateStatus = EventDateStatus.CONFIRMED },
                        label = { Text("Confirmed YYYY-MM-DD", fontSize = 11.sp) }
                    )
                }
                if (selectedDateStatus == EventDateStatus.CONFIRMED) {
                    OutlinedTextField(
                        value = confirmedDateIso,
                        onValueChange = { confirmedDateIso = it },
                        label = { Text("Confirmed Date (YYYY-MM-DD)") },
                        placeholder = { Text("2026-12-23") },
                        colors = royalOutlinedTextFieldColors(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Allow Downloads (Posters/PDF/ICS)", color = RoyalTextPrimary, fontSize = 12.5.sp)
                    Switch(checked = downloadAllowed, onCheckedChange = { downloadAllowed = it })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, RoyalGold),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (uploadedPhotoUrl.isNotBlank()) "Photo Ready" else "Upload Photo", color = RoyalSoftGold, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            if (titleEn.isBlank()) {
                                onFeedbackMessage("Please enter Event Title (English).")
                                return@Button
                            }
                            isBusy = true
                            scope.launch {
                                val res = repository.adminSaveEvent(
                                    AgriEventItem(
                                        id = "",
                                        titleBn = titleBn.ifBlank { titleEn },
                                        titleHi = titleHi.ifBlank { titleEn },
                                        titleEn = titleEn.trim(),
                                        subtitleBn = subtitleEn.ifBlank { titleEn },
                                        subtitleHi = subtitleEn.ifBlank { titleEn },
                                        subtitleEn = subtitleEn.ifBlank { titleEn },
                                        descriptionBn = descriptionEn.ifBlank { titleEn },
                                        descriptionHi = descriptionEn.ifBlank { titleEn },
                                        descriptionEn = descriptionEn.ifBlank { titleEn },
                                        categoryCode = selectedCategory.code,
                                        regionFocusCode = selectedRegion.code,
                                        stateName = stateName.trim(),
                                        districtName = districtName.trim(),
                                        venueBn = venueEn.trim(),
                                        venueHi = venueEn.trim(),
                                        venueEn = venueEn.trim(),
                                        organizerBn = organizerEn.ifBlank { "KRISHAK SATHI Partner Event" },
                                        organizerHi = organizerEn.ifBlank { "KRISHAK SATHI Partner Event" },
                                        organizerEn = organizerEn.ifBlank { "KRISHAK SATHI Partner Event" },
                                        registrationInfoBn = "Check official organizer portal.",
                                        registrationInfoHi = "आधिकारिक आयोजक पोर्टल देखें।",
                                        registrationInfoEn = "Check official organizer notice.",
                                        dateStatusWire = selectedDateStatus.wireValue,
                                        confirmedDateIso = if (selectedDateStatus == EventDateStatus.CONFIRMED) confirmedDateIso.trim() else "",
                                        lifecycleStatusWire = EventLifecycleStatus.PUBLISHED.wireValue,
                                        isFeatured = true,
                                        downloadAllowed = downloadAllowed,
                                        officialSourceName = organizerEn.ifBlank { "Admin Verified" },
                                        officialSourceUrl = officialUrl.takeIf { it.startsWith("https://") && it.length > 10 }.orEmpty(),
                                        customPhotoUrl = uploadedPhotoUrl
                                    )
                                )
                                isBusy = false
                                res.onSuccess {
                                    titleEn = ""; titleBn = ""; titleHi = ""; subtitleEn = ""; descriptionEn = ""; uploadedPhotoUrl = ""
                                    onFeedbackMessage("Event published cleanly.")
                                }.onFailure { err ->
                                    onFeedbackMessage(err.message ?: "Failed saving event.")
                                }
                            }
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_publish_event_btn")
                    ) {
                        Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Publish Event", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // 2. Upload Gallery Photo or MP4 Video Asset
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
            border = BorderStroke(1.dp, RoyalBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Upload Gallery Photo or Event Video (.MP4)", color = RoyalSoftGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                OutlinedTextField(
                    value = mediaTitleEn,
                    onValueChange = { mediaTitleEn = it },
                    label = { Text("Media Caption / Title") },
                    colors = royalOutlinedTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EventGalleryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedGalleryCategory == cat,
                            onClick = { selectedGalleryCategory = cat },
                            label = { Text(cat.getTitle(language), fontSize = 10.5.sp) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            photoGalleryUploader.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = LivingEarthForestGreen),
                        border = BorderStroke(1.dp, LivingEarthChampagneGold),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = LivingEarthChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Photo", color = LivingEarthChampagneGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { videoMp4Uploader.launch(arrayOf("video/mp4")) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.VideoFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Upload MP4", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Moderate Existing Events & Media
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
            border = BorderStroke(1.dp, RoyalBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Moderate Events (${allEvents.size}) & Media (${allPhotos.size})", color = RoyalSoftGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                allEvents.take(8).forEach { ev ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                            Text(ev.getTitle(language), color = RoyalTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("${ev.lifecycleStatus().getLabel(language)} • Downloads=${ev.downloadAllowed}", color = RoyalTextSecondary, fontSize = 10.5.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val nextState = if (ev.lifecycleStatus() == EventLifecycleStatus.ARCHIVED) EventLifecycleStatus.PUBLISHED else EventLifecycleStatus.ARCHIVED
                                scope.launch {
                                    repository.adminSetEventLifecycle(ev, nextState)
                                        .onSuccess { onFeedbackMessage("Updated ${ev.id} -> ${nextState.wireValue}") }
                                }
                            },
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Icon(Icons.Default.Archive, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                if (ev.lifecycleStatus() == EventLifecycleStatus.ARCHIVED) "Publish" else "Archive",
                                color = RoyalSoftGold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                HorizontalDivider(color = RoyalBorder.copy(alpha = 0.6f))
                allPhotos.take(6).forEach { ph ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                            Text(ph.getTitle(language), color = RoyalTextPrimary, fontSize = 12.sp)
                            Text("${ph.mediaStatusWire} • dl=${ph.downloadAllowed}", color = RoyalTextSecondary, fontSize = 10.5.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    if (ph.mediaStatus() == EventMediaStatus.RESTRICTED) {
                                        repository.adminSavePhotoAsset(ph.copy(mediaStatusWire = EventMediaStatus.APPROVED.wireValue, downloadAllowed = true))
                                    } else {
                                        repository.adminRemoveMediaAsset(ph.id)
                                    }
                                    onFeedbackMessage("Updated media status for ${ph.id}")
                                }
                            },
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Text(
                                if (ph.mediaStatus() == EventMediaStatus.RESTRICTED) "Approve" else "Restrict",
                                color = if (ph.mediaStatus() == EventMediaStatus.RESTRICTED) RoyalSuccessText else RoyalAlertText,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
