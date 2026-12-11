package com.example.ui.profile

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.AppLanguage
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalChampagneGold
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalProfileSurface
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalSuccessBg
import com.example.ui.theme.RoyalSuccessText
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.RoyalThinDivider
import com.example.ui.theme.RoyalWarmWhite
import com.example.ui.theme.RoyalWarningBg

@Composable
fun PermissionsControlCard(
    currentLanguage: AppLanguage,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var refreshNonce by remember { mutableIntStateOf(0) }

    val cameraGranted = remember(refreshNonce) {
        hasPerm(context, Manifest.permission.CAMERA)
    }
    val locationGranted = remember(refreshNonce) {
        hasPerm(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
            hasPerm(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    val micGranted = remember(refreshNonce) {
        hasPerm(context, Manifest.permission.RECORD_AUDIO)
    }
    val notifGranted = remember(refreshNonce) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPerm(context, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }
    }

    val singlePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        refreshNonce++
    }

    val multiPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        refreshNonce++
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalProfileSurface),
        border = BorderStroke(1.dp, RoyalBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_permissions_control_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = RoyalChampagneGold)
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "অ্যাপ অনুমতি ও ডিভাইস নিয়ন্ত্রণ"
                        AppLanguage.HINDI -> "ऐप अनुमतियाँ और डिवाइस नियंत्रण"
                        AppLanguage.ENGLISH -> "App Permissions & Transparency"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = RoyalWarmWhite
                )
            }
            Text(
                text = when (currentLanguage) {
                    AppLanguage.BENGALI -> "KRISHAK SATHI কোনো ব্যাকগ্রাউন্ড লোকেশন বা অপ্রয়োজনীয় ফাইল অ্যাক্সেস ব্যবহার করে না। প্রতিটি অনুমতি কেবলমাত্র সংশ্লিষ্ট ফিচার চালানোর সময় চাওয়া হয়।"
                    AppLanguage.HINDI -> "KRISHAK SATHI कोई बैकग्राउंड लोकेशन या अनावश्यक फ़ाइल एक्सेस नहीं लेता। हर अनुमति केवल संबंधित फ़ीचर उपयोग करते समय माँगी जाती है।"
                    AppLanguage.ENGLISH -> "KRISHAK SATHI never uses background location or broad gallery storage access. Every permission is optional and only requested when you use that feature."
                },
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = RoyalTextSecondary
            )

            PermissionStatusRow(
                icon = Icons.Default.CameraAlt,
                title = when (currentLanguage) {
                    AppLanguage.BENGALI -> "ক্যামেরা (ফসল ও চারা ছবি)"
                    AppLanguage.HINDI -> "कैमरा (फसल व पौधा फ़ोटो)"
                    AppLanguage.ENGLISH -> "Camera (Crop Doctor & Nursery Photos)"
                },
                description = when (currentLanguage) {
                    AppLanguage.BENGALI -> "ফসলের পাতার রোগ যাচাই বা নার্সারির গাছের ছবি তুলতে।"
                    AppLanguage.HINDI -> "फसल रोग जांच या नर्सरी पौधों की फ़ोटो खींचने के लिए।"
                    AppLanguage.ENGLISH -> "Take live crop leaf or nursery sapling photos. Gallery uses privacy-safe Android Photo Picker."
                },
                granted = cameraGranted,
                language = currentLanguage,
                buttonTag = "perm_grant_camera_btn",
                onGrant = { singlePermLauncher.launch(Manifest.permission.CAMERA) }
            )

            HorizontalDivider(color = RoyalThinDivider)

            PermissionStatusRow(
                icon = Icons.Default.LocationOn,
                title = when (currentLanguage) {
                    AppLanguage.BENGALI -> "লোকেশন (আবহাওয়া ও ডেলিভারি)"
                    AppLanguage.HINDI -> "लोकेशन (मौसम और डिलीवरी)"
                    AppLanguage.ENGLISH -> "Location (Weather & Active Delivery)"
                },
                description = when (currentLanguage) {
                    AppLanguage.BENGALI -> "শুধুমাত্র ফোরকাস্ট বা সক্রিয় ডেলিভারি ট্র্যাকিংয়ের সময়।"
                    AppLanguage.HINDI -> "केवल मौसम पूर्वानुमान या सक्रिय डिलीवरी ट्रैकिंग के समय।"
                    AppLanguage.ENGLISH -> "Foreground-only for local weather forecasts and approved active order delivery."
                },
                granted = locationGranted,
                language = currentLanguage,
                buttonTag = "perm_grant_location_btn",
                onGrant = {
                    multiPermLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            )

            HorizontalDivider(color = RoyalThinDivider)

            PermissionStatusRow(
                icon = Icons.Default.Mic,
                title = when (currentLanguage) {
                    AppLanguage.BENGALI -> "মাইক্রোফোন (ভয়েস সহায়তা)"
                    AppLanguage.HINDI -> "माइक्रोफ़ोन (वॉइस सहायता)"
                    AppLanguage.ENGLISH -> "Microphone (Voice Assistant)"
                },
                description = when (currentLanguage) {
                    AppLanguage.BENGALI -> "বাংলা, হিন্দি বা ইংরেজিতে মুখে প্রশ্ন বলার জন্য।"
                    AppLanguage.HINDI -> "बांग्ला, हिंदी या अंग्रेजी में बोलकर सवाल पूछने के लिए।"
                    AppLanguage.ENGLISH -> "Used on-demand when you tap the mic for voice questions."
                },
                granted = micGranted,
                language = currentLanguage,
                buttonTag = "perm_grant_mic_btn",
                onGrant = { singlePermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            )

            HorizontalDivider(color = RoyalThinDivider)

            PermissionStatusRow(
                icon = Icons.Default.NotificationsActive,
                title = when (currentLanguage) {
                    AppLanguage.BENGALI -> "নোটিফিকেশন (অর্ডার ও সতর্কতা)"
                    AppLanguage.HINDI -> "नोटिफिकेशन (ऑर्डर और अलर्ट)"
                    AppLanguage.ENGLISH -> "Notifications (Orders & Alerts)"
                },
                description = when (currentLanguage) {
                    AppLanguage.BENGALI -> "আবহাওয়ার সতর্কতা, অর্ডার স্ট্যাটাস এবং চ্যাটের উত্তর।"
                    AppLanguage.HINDI -> "मौसम अलर्ट, ऑर्डर अपडेट और चैट संदेशों के लिए।"
                    AppLanguage.ENGLISH -> "Weather alerts, nursery order updates, and expert/chat replies."
                },
                granted = notifGranted,
                language = currentLanguage,
                buttonTag = "perm_grant_notif_btn",
                onGrant = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        singlePermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        refreshNonce++
                    }
                }
            )

            OutlinedButton(
                onClick = {
                    runCatching {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        context.startActivity(intent)
                    }.onFailure {
                        Toast.makeText(
                            context,
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "ডিভাইস সেটিংস খোলা যায়নি।"
                                AppLanguage.HINDI -> "डिवाइस सेटिंग्स नहीं खुल सकीं।"
                                AppLanguage.ENGLISH -> "Unable to open Android App Settings."
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSoftGold),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("perm_open_android_settings_btn")
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "অ্যান্ড্রয়েড অ্যাপ সেটিংস খুলুন"
                        AppLanguage.HINDI -> "एंड्रॉयड ऐप सेटिंग्स खोलें"
                        AppLanguage.ENGLISH -> "Open Android App Settings"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    language: AppLanguage,
    buttonTag: String,
    onGrant: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = RoyalChampagneGold, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, color = RoyalWarmWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(text = description, color = RoyalTextSecondary, fontSize = 11.5.sp, lineHeight = 16.sp)
        }
        if (granted) {
            Surface(
                color = RoyalSuccessBg,
                border = BorderStroke(1.dp, RoyalSuccessText.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = when (language) {
                        AppLanguage.BENGALI -> "চালু"
                        AppLanguage.HINDI -> "चालू"
                        AppLanguage.ENGLISH -> "Allowed"
                    },
                    color = RoyalSuccessText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        } else {
            Surface(
                color = RoyalWarningBg,
                border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                TextButton(
                    onClick = onGrant,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(buttonTag)
                ) {
                    Text(
                        text = when (language) {
                            AppLanguage.BENGALI -> "অনুমতি দিন"
                            AppLanguage.HINDI -> "अनुमति दें"
                            AppLanguage.ENGLISH -> "Allow"
                        },
                        color = RoyalSoftGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

private fun hasPerm(context: Context, permission: String): Boolean {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
