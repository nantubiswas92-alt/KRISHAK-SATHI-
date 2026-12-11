package com.example.ui.events

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoLibrary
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.model.AgriEventItem
import com.example.data.model.AppLanguage
import com.example.data.model.DownloadFileFormat
import com.example.data.model.EventDateStatus
import com.example.data.model.EventMediaStatus
import com.example.data.model.EventPhotoAsset
import com.example.data.model.EventVideoAsset
import com.example.ui.theme.LivingEarthChampagneGold
import com.example.ui.theme.LivingEarthEmerald
import com.example.ui.theme.LivingEarthForestGreen
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenPrimaryBg
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalInfoBg
import com.example.ui.theme.RoyalInfoText
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalSuccessBg
import com.example.ui.theme.RoyalSuccessText
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.RoyalWarningBg
import com.example.ui.theme.RoyalWarningText

@Composable
fun EventDateStatusBadge(
    event: AgriEventItem,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val confirmed = event.hasConfirmedDate()
    Surface(
        color = if (confirmed) RoyalSuccessBg else RoyalWarningBg,
        border = BorderStroke(1.dp, if (confirmed) LivingEarthEmerald else RoyalGold),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (confirmed) Icons.Default.EventAvailable else Icons.Default.Schedule,
                contentDescription = null,
                tint = if (confirmed) RoyalSuccessText else RoyalWarningText,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = if (confirmed) event.getDateDisplay(language) else event.dateStatus().getBadgeLabel(language),
                color = if (confirmed) RoyalSuccessText else RoyalWarningText,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgriEventCard(
    event: AgriEventItem,
    language: AppLanguage,
    onClick: () -> Unit,
    onQuickPoster: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("event_card_${event.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
        border = BorderStroke(
            width = if (event.isFeatured) 1.5.dp else 1.dp,
            color = if (event.isFeatured) LivingEarthChampagneGold else RoyalBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                if (event.customPhotoUrl.startsWith("https://", ignoreCase = true)) {
                    AsyncImage(
                        model = event.customPhotoUrl,
                        contentDescription = event.getTitle(language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = event.resolveDrawableResId()),
                        contentDescription = event.getTitle(language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = LivingEarthForestGreen.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, LivingEarthChampagneGold.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "${event.category().emoji} ${event.category().getTitle(language)}",
                            color = LivingEarthChampagneGold,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = RoyalGreenSecondaryBg.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, RoyalBorder),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = event.regionFocus().getTitle(language),
                            color = RoyalTextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = event.getTitle(language),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = event.getSubtitle(language),
                    color = RoyalSoftGold,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EventDateStatusBadge(event = event, language = language)
                    Surface(
                        color = RoyalGreenSecondaryBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = RoyalSoftGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = event.getVenue(language),
                                color = RoyalTextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Text(
                    text = event.getDescription(language),
                    color = RoyalTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onClick,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = when (language) {
                                AppLanguage.BENGALI -> "বিস্তারিত দেখুন"
                                AppLanguage.HINDI -> "विवरण देखें"
                                AppLanguage.ENGLISH -> "View Details"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                    OutlinedButton(
                        onClick = onQuickPoster,
                        border = BorderStroke(1.dp, LivingEarthChampagneGold.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = RoyalSoftGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.BENGALI -> "পোস্টার"
                                AppLanguage.HINDI -> "पोस्टर"
                                AppLanguage.ENGLISH -> "Poster"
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventDetailsDialog(
    event: AgriEventItem,
    language: AppLanguage,
    isExporting: Boolean,
    onOpenPosterStudio: () -> Unit,
    onDownloadDetailsPdf: () -> Unit,
    onDownloadIcs: () -> Unit,
    onAddToDeviceCalendar: () -> Unit,
    onShareEvent: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 18.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalGreenPrimaryBg),
            border = BorderStroke(1.5.dp, LivingEarthChampagneGold)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${event.category().emoji} ${event.category().getTitle(language)}",
                        color = RoyalSoftGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("event_detail_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    if (event.customPhotoUrl.startsWith("https://", ignoreCase = true)) {
                        AsyncImage(
                            model = event.customPhotoUrl,
                            contentDescription = event.getTitle(language),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = event.resolveDrawableResId()),
                            contentDescription = event.getTitle(language),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Text(
                    text = event.getTitle(language),
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )
                Text(
                    text = event.getSubtitle(language),
                    color = RoyalSoftGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )

                EventDateStatusBadge(event = event, language = language)

                Surface(
                    color = RoyalGreenCardBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoyalBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${
                                when (language) {
                                    AppLanguage.BENGALI -> "স্থান ও অঞ্চল:"
                                    AppLanguage.HINDI -> "स्थान व क्षेत्र:"
                                    AppLanguage.ENGLISH -> "Venue & Region:"
                                }
                            } ${event.getVenue(language)} (${event.stateName})",
                            color = RoyalTextPrimary,
                            fontSize = 12.5.sp
                        )
                        Text(
                            text = "${
                                when (language) {
                                    AppLanguage.BENGALI -> "আয়োজক:"
                                    AppLanguage.HINDI -> "आयोजक:"
                                    AppLanguage.ENGLISH -> "Organizer:"
                                }
                            } ${event.getOrganizer(language)}",
                            color = RoyalTextSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "${
                                when (language) {
                                    AppLanguage.BENGALI -> "অংশগ্রহণ ও নিবন্ধন:"
                                    AppLanguage.HINDI -> "पंजीकरण व भागीदारी:"
                                    AppLanguage.ENGLISH -> "Registration:"
                                }
                            } ${event.getRegistrationInfo(language)}",
                            color = RoyalSuccessText,
                            fontSize = 12.sp
                        )
                    }
                }

                Text(
                    text = event.getDescription(language),
                    color = RoyalTextPrimary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )

                if (event.officialSourceUrl.startsWith("https://")) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(event.officialSourceUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        },
                        border = BorderStroke(1.dp, RoyalGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("event_detail_source_link_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = event.officialSourceName.ifBlank { "Official Portal" },
                            color = RoyalSoftGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                }

                if (!event.hasConfirmedDate()) {
                    Surface(
                        color = RoyalWarningBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = RoyalWarningText, modifier = Modifier.size(18.dp))
                            Text(
                                text = when (language) {
                                    AppLanguage.BENGALI -> "আয়োজক কর্তৃপক্ষের আনুষ্ঠানিক তারিখ ঘোষণা না হওয়া পর্যন্ত ক্যালেন্ডার রপ্তানি (.ics) বন্ধ রাখা হয়েছে।"
                                    AppLanguage.HINDI -> "आधिकारिक तिथि की पुष्टि होने तक कैलेंडर निर्यात (.ics) निष्क्रिय रहेगा।"
                                    AppLanguage.ENGLISH -> "Calendar add/export (.ics) activates only once an official date is confirmed."
                                },
                                color = RoyalWarningText,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onDownloadDetailsPdf,
                        enabled = !isExporting && event.downloadAllowed,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("event_detail_pdf_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.BENGALI -> "বিস্তারিত PDF"
                                AppLanguage.HINDI -> "विवरण PDF"
                                AppLanguage.ENGLISH -> "Details PDF"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = onOpenPosterStudio,
                        colors = ButtonDefaults.buttonColors(containerColor = LivingEarthForestGreen),
                        border = BorderStroke(1.dp, LivingEarthChampagneGold),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("event_detail_poster_btn")
                    ) {
                        Text(
                            text = when (language) {
                                AppLanguage.BENGALI -> "পোস্টার তৈরি ও ডাউনলোড"
                                AppLanguage.HINDI -> "पोस्टर बनाएं व डाउनलोड करें"
                                AppLanguage.ENGLISH -> "Create & Download Poster"
                            },
                            color = LivingEarthChampagneGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onDownloadIcs,
                        enabled = !isExporting && event.downloadAllowed && event.hasConfirmedDate(),
                        border = BorderStroke(1.dp, RoyalBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("event_detail_ics_btn")
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(".ICS", color = RoyalTextPrimary, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = onAddToDeviceCalendar,
                        enabled = event.hasConfirmedDate(),
                        border = BorderStroke(1.dp, RoyalBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("event_detail_calendar_intent_btn")
                    ) {
                        Icon(Icons.Default.EventAvailable, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.BENGALI -> "ক্যালেন্ডারে যোগ"
                                AppLanguage.HINDI -> "कैलेंडर में जोड़ें"
                                AppLanguage.ENGLISH -> "Add to Calendar"
                            },
                            color = RoyalTextPrimary,
                            fontSize = 12.sp
                        )
                    }

                    OutlinedButton(
                        onClick = onShareEvent,
                        border = BorderStroke(1.dp, RoyalBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("event_detail_share_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.BENGALI -> "শেয়ার"
                                AppLanguage.HINDI -> "शेयर"
                                AppLanguage.ENGLISH -> "Share"
                            },
                            color = RoyalTextPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GalleryPhotoCard(
    photo: EventPhotoAsset,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("gallery_photo_${photo.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
        border = BorderStroke(1.dp, RoyalBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            ) {
                if (photo.remoteImageUrl.startsWith("https://", ignoreCase = true)) {
                    AsyncImage(
                        model = photo.remoteImageUrl,
                        contentDescription = photo.getTitle(language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = photo.resolveDrawableResId()),
                        contentDescription = photo.getTitle(language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Surface(
                    color = LivingEarthForestGreen.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = photo.category().getTitle(language),
                        color = RoyalSoftGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = photo.getTitle(language),
                    color = RoyalTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = photo.photographerSource,
                    color = RoyalTextSecondary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullscreenPhotoPreviewDialog(
    photo: EventPhotoAsset,
    language: AppLanguage,
    isExporting: Boolean,
    onDownloadFormat: (DownloadFileFormat) -> Unit,
    onSharePhoto: () -> Unit,
    onDismiss: () -> Unit
) {
    var scale by remember(photo.id) { mutableFloatStateOf(1f) }
    var selectedFormat by remember(photo.id) { mutableStateOf(DownloadFileFormat.JPG) }
    val transformState = rememberTransformableState { zoomChange, _, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 3.5f)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF071B13))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = photo.getTitle(language),
                        color = RoyalSoftGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${photo.category().getTitle(language)} • ${photo.uploadDateIso}",
                        color = RoyalTextSecondary,
                        fontSize = 11.5.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { scale = (scale - 0.5f).coerceAtLeast(1f) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = Color.White)
                    }
                    IconButton(
                        onClick = { scale = 1f },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset zoom", tint = RoyalSoftGold)
                    }
                    IconButton(
                        onClick = { scale = (scale + 0.5f).coerceAtMost(3.5f) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = Color.White)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("photo_preview_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close preview", tint = Color.White)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                val imgModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = scale, scaleY = scale)
                    .transformable(state = transformState)
                if (photo.remoteImageUrl.startsWith("https://", ignoreCase = true)) {
                    AsyncImage(
                        model = photo.remoteImageUrl,
                        contentDescription = photo.getTitle(language),
                        contentScale = ContentScale.Fit,
                        modifier = imgModifier
                    )
                } else {
                    Image(
                        painter = painterResource(id = photo.resolveDrawableResId()),
                        contentDescription = photo.getTitle(language),
                        contentScale = ContentScale.Fit,
                        modifier = imgModifier
                    )
                }
            }

            Surface(
                color = RoyalGreenCardBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RoyalBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = photo.getDescription(language),
                        color = RoyalTextPrimary,
                        fontSize = 12.5.sp
                    )
                    Text(
                        text = "${photo.photographerSource} • ${photo.licenseNotice}",
                        color = RoyalSuccessText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (!photo.canDownload() || photo.mediaStatus() != EventMediaStatus.APPROVED) {
                        Text(
                            text = when (language) {
                                AppLanguage.BENGALI -> "এই ছবির ডাউনলোড বর্তমানে অ্যাডমিন দ্বারা সীমিত করা হয়েছে।"
                                AppLanguage.HINDI -> "इस फ़ोटो का डाउनलोड वर्तमान में एडमिन द्वारा सीमित है।"
                                AppLanguage.ENGLISH -> "Download is currently restricted for this media asset."
                            },
                            color = RoyalWarningText,
                            fontSize = 11.5.sp
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                DownloadFileFormat.JPG,
                                DownloadFileFormat.PNG,
                                DownloadFileFormat.WEBP,
                                DownloadFileFormat.PDF
                            ).forEach { fmt ->
                                FilterChip(
                                    selected = selectedFormat == fmt,
                                    onClick = { selectedFormat = fmt },
                                    label = { Text(fmt.label, fontSize = 11.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalGreenEmerald,
                                        selectedLabelColor = RoyalSoftGold,
                                        containerColor = RoyalGreenSecondaryBg,
                                        labelColor = RoyalTextSecondary
                                    ),
                                    modifier = Modifier.heightIn(min = 38.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onDownloadFormat(selectedFormat) },
                                enabled = !isExporting,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("photo_preview_download_btn")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${
                                        when (language) {
                                            AppLanguage.BENGALI -> "ডাউনলোড"
                                            AppLanguage.HINDI -> "डाउनलोड"
                                            AppLanguage.ENGLISH -> "Download"
                                        }
                                    } (${selectedFormat.label})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            }

                            OutlinedButton(
                                onClick = onSharePhoto,
                                enabled = !isExporting,
                                border = BorderStroke(1.dp, RoyalGold),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("photo_preview_share_btn")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when (language) {
                                        AppLanguage.BENGALI -> "শেয়ার"
                                        AppLanguage.HINDI -> "शेयर"
                                        AppLanguage.ENGLISH -> "Share"
                                    },
                                    color = RoyalSoftGold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun EventVideoCard(
    video: EventVideoAsset,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val playable = video.isPlayableMp4()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("event_video_card_${video.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
        border = BorderStroke(1.dp, RoyalBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(18.dp))
                    Text(
                        text = video.getTitle(language),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = if (playable) RoyalSuccessBg else RoyalInfoBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = video.durationLabel,
                        color = if (playable) RoyalSuccessText else RoyalInfoText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            if (playable) {
                var isPlaying by remember(video.id) { mutableStateOf(false) }
                val exoPlayer = remember(video.id, video.mp4Url) {
                    ExoPlayer.Builder(context).build().apply {
                        setMediaItem(MediaItem.fromUri(video.mp4Url))
                        prepare()
                        playWhenReady = false
                    }
                }
                DisposableEffect(exoPlayer) {
                    val listener = object : Player.Listener {
                        override fun onIsPlayingChanged(playing: Boolean) {
                            isPlaying = playing
                        }
                    }
                    exoPlayer.addListener(listener)
                    onDispose {
                        exoPlayer.removeListener(listener)
                        exoPlayer.release()
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = true
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        update = { view -> view.player = exoPlayer },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isPlaying) "Pause" else "Play MP4", fontWeight = FontWeight.Bold)
                    }
                    if (video.canDownloadMp4()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(video.mp4Url)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }
                            },
                            border = BorderStroke(1.dp, RoyalGold),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = RoyalSoftGold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("MP4", color = RoyalSoftGold, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Image(
                        painter = painterResource(id = video.resolveThumbnailResId()),
                        contentDescription = video.getTitle(language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.56f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = RoyalWarningBg,
                            border = BorderStroke(1.dp, RoyalGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = when (language) {
                                    AppLanguage.BENGALI -> "MP4 ভিডিও ফাইল এখনও অ্যাডমিন আপলোড করেননি"
                                    AppLanguage.HINDI -> "एडमिन द्वारा MP4 वीडियो फ़ाइल अपलोड लंबित है"
                                    AppLanguage.ENGLISH -> "Authorized MP4 file not uploaded yet (Admin upload required)"
                                },
                                color = RoyalWarningText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = video.getDescription(language),
                color = RoyalTextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Default.Verified, contentDescription = null, tint = RoyalSuccessText, modifier = Modifier.size(14.dp))
                Text(
                    text = video.sourceOrLicense,
                    color = RoyalSuccessText,
                    fontSize = 11.sp
                )
            }
        }
    }
}
