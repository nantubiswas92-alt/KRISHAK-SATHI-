package com.example.ui.expert

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import com.example.data.datasource.ExpertTranslations
import com.example.data.local.entity.ExpertCategories
import com.example.data.local.entity.ExpertEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ExpertAdviceSafetyHelper
import com.example.ui.theme.EarthInkPrimary
import com.example.ui.theme.EarthInkSecondary
import com.example.ui.theme.EarthSurfaceWhite
import com.example.ui.theme.LivingEarthChampagneGold
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenPrimaryBg
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary

/**
 * Honest Call Service Notice Screen.
 * Real-time VoIP/WebRTC calling SDK is not configured in this build, so this screen
 * never fabricates "Connecting / Ringing / Connected" states or fake camera feeds.
 * Instead it clearly communicates unavailability and provides real working alternatives:
 * Text Chat, Callback Request, or Official Kisan Call Centre Dialing (1800-180-1551).
 */
@Composable
fun ConsultationCallScreen(
    expert: ExpertEntity,
    isVideoCall: Boolean,
    cropContext: String,
    currentLanguage: AppLanguage,
    onBack: () -> Unit,
    onOpenTextChat: () -> Unit = onBack,
    onRequestCallback: () -> Unit = onBack
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val categoryName = ExpertCategories.findDisplayName(expert.category, currentLanguage)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalGreenPrimaryBg)
    ) {
        Surface(
            color = RoyalGreenSecondaryBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("expert_call_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = RoyalTextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> if (isVideoCall) "ভিডিও কল স্ট্যাটাস" else "ভয়েস কল স্ট্যাটাস"
                        AppLanguage.HINDI -> if (isVideoCall) "वीडियो कॉल स्थिति" else "वॉइस कॉल स्थिति"
                        AppLanguage.ENGLISH -> if (isVideoCall) "Video Call Status" else "Voice Call Status"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = LivingEarthChampagneGold
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("call_unavailable_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                border = BorderStroke(1.5.dp, LivingEarthChampagneGold),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = RoyalGreenEmerald.copy(alpha = 0.12f),
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.VideocamOff,
                                contentDescription = null,
                                tint = RoyalGreenEmerald,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "লাইভ অডিও/ভিডিও কল কনফিগার করা হয়নি"
                            AppLanguage.HINDI -> "लाइव ऑडियो/वीडियो कॉल कॉन्फ़िगर नहीं है"
                            AppLanguage.ENGLISH -> "Voice / Video Calling Not Configured"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = EarthInkPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = ExpertTranslations.getDisplayName(expert, currentLanguage),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = RoyalGreenEmerald,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "$categoryName • ${ExpertTranslations.getDisplayInstitution(expert, currentLanguage)}",
                        fontSize = 12.sp,
                        color = EarthInkSecondary,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        color = Color(0xFFFFF8E6),
                        border = BorderStroke(1.dp, LivingEarthChampagneGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ExpertAdviceSafetyHelper.getCallUnavailableNotice(currentLanguage),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = Color(0xFF6B4400),
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }

                    if (cropContext.isNotBlank()) {
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "ফসল প্রসঙ্গ: $cropContext"
                                AppLanguage.HINDI -> "फसल संदर्भ: $cropContext"
                                AppLanguage.ENGLISH -> "Crop Context: $cropContext"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EarthInkSecondary
                        )
                    }

                    if (expert.inAppConsultationEnabled) {
                        Button(
                            onClick = onOpenTextChat,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGreenEmerald,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("call_fallback_chat_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (currentLanguage) {
                                    AppLanguage.BENGALI -> "ইন-অ্যাপ টেক্সট চ্যাট খুলুন"
                                    AppLanguage.HINDI -> "इन-ऐप टेक्स्ट चैट खोलें"
                                    AppLanguage.ENGLISH -> "Open In-App Text Chat"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onRequestCallback,
                        border = BorderStroke(1.dp, RoyalGreenEmerald),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("call_fallback_callback_btn")
                    ) {
                        Icon(Icons.Default.PhoneCallback, contentDescription = null, tint = RoyalGreenEmerald, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "কলব্যাক অনুরোধ পাঠান"
                                AppLanguage.HINDI -> "कॉलबैक अनुरोध भेजें"
                                AppLanguage.ENGLISH -> "Request Callback"
                            },
                            color = RoyalGreenEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:18001801551")))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGreenCardBg,
                            contentColor = LivingEarthChampagneGold
                        ),
                        border = BorderStroke(1.dp, RoyalBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("call_fallback_kcc_btn")
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "কিসান কল সেন্টার ডায়াল করুন (1800-180-1551)"
                                AppLanguage.HINDI -> "किसान कॉल सेंटर डायल करें (1800-180-1551)"
                                AppLanguage.ENGLISH -> "Dial Kisan Call Centre (1800-180-1551)"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}
