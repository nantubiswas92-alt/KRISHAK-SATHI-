package com.example.ui.profile

import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AppLanguage
import com.example.data.repository.TrustAndSafetyRepository
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutFarmer
import com.example.ui.theme.AgriAlertRed
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalChampagneGold
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalProfileBg
import com.example.ui.theme.RoyalProfileSurface
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalSuccessBg
import com.example.ui.theme.RoyalSuccessText
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.RoyalThinDivider
import com.example.ui.theme.RoyalWarmWhite
import com.example.util.L10n
import com.example.util.NetworkConnectivityMonitor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class ProfileSubDestination {
    MAIN_HUB,
    PERSONAL_INFO,
    EDIT_PROFILE,
    ADDRESS_LOCATION,
    LANGUAGE_SETTINGS,
    PRIVACY_SECURITY,
    APP_SETTINGS,
    MY_ORDERS,
    MY_CROP_LISTINGS,
    MACHINERY_BOOKINGS,
    NURSERY_PURCHASES,
    FARM_SERVICE_BOOKINGS,
    SAVED_ITEMS,
    NOTIFICATIONS,
    HELP_CENTRE,
    REPORT_PROBLEM,
    ABOUT_APP
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileLuxuryHeaderCard(
    displayName: String,
    accountTypeLabel: String,
    photoUri: Uri?,
    isVerifiedPartner: Boolean,
    secondarySubline: String,
    currentLanguage: AppLanguage,
    onEditProfileClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RoyalProfileSurface,
        border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_luxury_header")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1B4837),
                            RoyalProfileSurface,
                            RoyalProfileBg
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Circular photo with subtle Champagne Gold outline (or luxury sculpted avatar fallback)
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(2.dp, RoyalChampagneGold, CircleShape)
                            .background(RoyalProfileBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoUri != null) {
                            SubcomposeAsyncImage(
                                model = photoUri,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                error = {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_luxury_profile),
                                        contentDescription = displayName,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.ic_luxury_profile),
                                contentDescription = displayName,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = displayName,
                            color = RoyalWarmWhite,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("profile_header_name")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = RoyalProfileBg,
                                border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    text = accountTypeLabel,
                                    color = RoyalSoftGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("profile_header_account_type")
                                )
                            }

                            if (isVerifiedPartner) {
                                Surface(
                                    color = RoyalSuccessBg,
                                    border = BorderStroke(1.dp, RoyalChampagneGold),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.testTag("profile_verified_partner_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = null,
                                            tint = RoyalSuccessText,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = when (currentLanguage) {
                                                AppLanguage.BENGALI -> "যাচাইকৃত"
                                                AppLanguage.HINDI -> "सत्यापित"
                                                AppLanguage.ENGLISH -> "Verified"
                                            },
                                            color = RoyalSuccessText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (secondarySubline.isNotBlank()) {
                            Text(
                                text = secondarySubline,
                                color = RoyalTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(RoyalProfileBg.copy(alpha = 0.85f))
                            .border(1.dp, RoyalChampagneGold.copy(alpha = 0.45f), CircleShape)
                            .testTag("profile_header_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = L10n.t("prof_header_settings", currentLanguage),
                            tint = RoyalChampagneGold,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                // Edit Profile Quick Action Bar
                OutlinedButton(
                    onClick = onEditProfileClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = RoyalProfileBg.copy(alpha = 0.65f),
                        contentColor = RoyalSoftGold
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("profile_header_edit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = RoyalChampagneGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = L10n.t("prof_header_edit", currentLanguage),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileLuxurySection(
    sectionTitle: String,
    testTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = sectionTitle.uppercase(),
            color = RoyalChampagneGold,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
    }
}

@Composable
fun ProfileLuxuryMenuRow(
    title: String,
    subtitle: String? = null,
    @DrawableRes iconResId: Int,
    tag: String,
    badgeText: String? = null,
    isDestructive: Boolean = false,
    showDividerAfter: Boolean = true,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag(tag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = iconResId),
                contentDescription = title,
                modifier = Modifier.size(30.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    color = if (isDestructive) Color(0xFFFCA5A5) else RoyalWarmWhite,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = RoyalTextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!badgeText.isNullOrBlank()) {
                Surface(
                    color = RoyalProfileBg,
                    border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = RoyalSoftGold,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (isDestructive) Color(0xFFFCA5A5) else RoyalChampagneGold.copy(alpha = 0.8f),
                modifier = Modifier.size(20.dp)
            )
        }

        if (showDividerAfter) {
            HorizontalDivider(
                thickness = 0.8.dp,
                color = RoyalThinDivider,
                modifier = Modifier.padding(start = 56.dp, end = 14.dp)
            )
        }
    }
}

@Composable
fun ProfileLuxurySubScaffold(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = RoyalProfileBg,
        topBar = {
            Surface(
                color = RoyalProfileSurface,
                border = BorderStroke(1.dp, RoyalThinDivider),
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
                            .testTag("profile_sub_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = RoyalChampagneGold
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = RoyalWarmWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                color = RoyalTextSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(RoyalProfileBg)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val baseMod = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .let { if (scrollable) it.verticalScroll(rememberScrollState()) else it }
                .padding(16.dp)
            Column(
                modifier = baseMod,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content
            )
        }
    }
}

@Composable
fun ProfileSignOutDialog(
    currentLanguage: AppLanguage,
    credentialManager: CredentialManager,
    coroutineScope: CoroutineScope,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalProfileSurface,
        titleContentColor = RoyalWarmWhite,
        textContentColor = RoyalTextSecondary,
        title = {
            Text(
                when (currentLanguage) {
                    AppLanguage.BENGALI -> "লগআউট নিশ্চিত করুন"
                    AppLanguage.HINDI -> "लॉग आउट की पुष्टि करें"
                    AppLanguage.ENGLISH -> "Confirm Sign Out"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                when (currentLanguage) {
                    AppLanguage.BENGALI -> "আপনি কি নিশ্চিত যে আপনি আপনার KRISHAK SATHI সেশন থেকে সাইন আউট করতে চান?"
                    AppLanguage.HINDI -> "क्या आप वाकई अपने KRISHAK SATHI सत्र से साइन आउट करना चाहते हैं?"
                    AppLanguage.ENGLISH -> "Are you sure you want to sign out of your KRISHAK SATHI session?"
                }
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    signOutFarmer(context, credentialManager, onSignOut, coroutineScope)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AgriAlertRed, contentColor = Color.White),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_sign_out_btn")
            ) {
                Text(
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "লগআউট করুন"
                        AppLanguage.HINDI -> "साइन आउट करें"
                        AppLanguage.ENGLISH -> "Sign Out"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    L10n.t("btn_close", currentLanguage),
                    color = RoyalChampagneGold
                )
            }
        }
    )
}

@Composable
fun ProfileDeleteAccountDialog(
    currentLanguage: AppLanguage,
    userId: String,
    farmerDisplayName: String,
    credentialManager: CredentialManager,
    coroutineScope: CoroutineScope,
    trustRepo: TrustAndSafetyRepository,
    isDeletingAccount: Boolean,
    deleteAccountError: String?,
    requiresRecentLoginForDelete: Boolean,
    onUpdateDeleting: (Boolean) -> Unit,
    onUpdateError: (String?) -> Unit,
    onUpdateRequiresReauth: (Boolean) -> Unit,
    onCloudSessionUpdated: () -> Unit,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = {
            if (!isDeletingAccount) {
                onDismiss()
                onUpdateError(null)
                onUpdateRequiresReauth(false)
            }
        },
        containerColor = RoyalProfileSurface,
        titleContentColor = Color(0xFFFCA5A5),
        textContentColor = RoyalTextSecondary,
        title = {
            Text(
                when (currentLanguage) {
                    AppLanguage.BENGALI -> "অ্যাকাউন্ট ও ডেটা মুছে ফেলা"
                    AppLanguage.HINDI -> "खाता व डेटा विलोपन अनुरोध"
                    AppLanguage.ENGLISH -> "Account Deletion & Data Erasure"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "এটি আপনার গোপনীয়তা (PRIVACY_DATA) মুছে ফেলার অনুরোধ লগ করবে, ক্লাউড অ্যাকাউন্ট মুছতে সাম্প্রতিক Google যাচাইকরণ নিশ্চিত করবে এবং তারপর এই ডিভাইসের সেশন ক্যাশ সাফ করবে।"
                        AppLanguage.HINDI -> "यह आपका गोपनीयता (PRIVACY_DATA) विलोपन अनुरोध दर्ज करेगा, क्लाउड खाता हटाने के लिए हालिया Google सत्यापन जाँचेगा और फिर डिवाइस का स्थानीय सत्र साफ़ करेगा।"
                        AppLanguage.ENGLISH -> "This logs a formal DPDP deletion ticket, verifies recent Google authentication before deleting your cloud Firebase account, and clears your local session cache."
                    },
                    fontSize = 13.sp
                )
                if (!deleteAccountError.isNullOrBlank()) {
                    Text(
                        text = deleteAccountError,
                        color = Color(0xFFFCA5A5),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("delete_account_error_text")
                    )
                }
                if (requiresRecentLoginForDelete) {
                    OutlinedButton(
                        enabled = !isDeletingAccount,
                        onClick = {
                            onUpdateDeleting(true)
                            onUpdateError(null)
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    onUpdateDeleting(false)
                                    onUpdateRequiresReauth(false)
                                    onCloudSessionUpdated()
                                    Toast.makeText(
                                        context,
                                        when (currentLanguage) {
                                            AppLanguage.BENGALI -> "Google পুনরায় যাচাই সম্পন্ন। এখন মুছুন নিশ্চিত করুন।"
                                            AppLanguage.HINDI -> "Google पुनः सत्यापन पूर्ण। अब विलोपन की पुष्टि करें।"
                                            AppLanguage.ENGLISH -> "Google reauthentication succeeded. Tap Confirm Delete to proceed."
                                        },
                                        Toast.LENGTH_LONG
                                    ).show()
                                },
                                onAuthError = { err ->
                                    onUpdateDeleting(false)
                                    onUpdateError(err)
                                },
                                onAuthCancelled = { onUpdateDeleting(false) },
                                scope = coroutineScope,
                                currentLanguage = currentLanguage
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reauth_google_delete_btn")
                    ) {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "Google দিয়ে পুনরায় যাচাই করুন"
                                AppLanguage.HINDI -> "Google से पुनः सत्यापित करें"
                                AppLanguage.ENGLISH -> "Reauthenticate with Google"
                            },
                            color = RoyalSoftGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isDeletingAccount,
                onClick = {
                    onUpdateDeleting(true)
                    onUpdateError(null)
                    coroutineScope.launch {
                        val hasCloudSession = UserSessionManager.hasCloudFirebaseSession(context)
                        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                        if (hasCloudSession) {
                            if (!NetworkConnectivityMonitor.isCurrentlyOnline()) {
                                onUpdateDeleting(false)
                                onUpdateError(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "ক্লাউড অ্যাকাউন্ট মুছতে ইন্টারনেট সংযোগ প্রয়োজন।"
                                        AppLanguage.HINDI -> "क्लाउड खाता हटाने के लिए इंटरनेट कनेक्शन आवश्यक है।"
                                        AppLanguage.ENGLISH -> "Internet connection is required to delete your cloud account."
                                    }
                                )
                                return@launch
                            }
                            if (fbUser == null) {
                                onUpdateDeleting(false)
                                onUpdateRequiresReauth(true)
                                onUpdateError(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "অ্যাকাউন্ট মুছতে Google দিয়ে পুনরায় সাইন ইন করুন।"
                                        AppLanguage.HINDI -> "खाता हटाने के लिए Google से पुनः साइन इन करें।"
                                        AppLanguage.ENGLISH -> "Reauthentication required before deleting your cloud account."
                                    }
                                )
                                return@launch
                            }
                        }

                        runCatching {
                            trustRepo.submitGrievanceTicket(
                                userId = userId,
                                userName = farmerDisplayName.ifBlank { "Farmer" },
                                category = "PRIVACY_DATA",
                                subject = "Account Deletion Request ($userId)",
                                description = "User requested full account erasure & local cache purge via Profile DPDP controls.",
                                relatedEntityId = userId
                            )
                        }

                        if (fbUser != null) {
                            try {
                                fbUser.delete().await()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: FirebaseAuthRecentLoginRequiredException) {
                                onUpdateDeleting(false)
                                onUpdateRequiresReauth(true)
                                onUpdateError(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "নিরাপত্তার জন্য আপনার Google অ্যাকাউন্ট পুনরায় যাচাই করা প্রয়োজন।"
                                        AppLanguage.HINDI -> "सुरक्षा के लिए Google खाते का पुनः सत्यापन आवश्यक है।"
                                        AppLanguage.ENGLISH -> "Recent Google sign-in verification is required before account deletion."
                                    }
                                )
                                return@launch
                            } catch (e: Exception) {
                                onUpdateDeleting(false)
                                onUpdateError(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "ক্লাউড অ্যাকাউন্ট মুছে ফেলা যায়নি: ${e.localizedMessage ?: "আবার চেষ্টা করুন"}"
                                        AppLanguage.HINDI -> "क्लाउड खाता हटाया नहीं जा सका: ${e.localizedMessage ?: "पुनः प्रयास करें"}"
                                        AppLanguage.ENGLISH -> "Failed to delete cloud account: ${e.localizedMessage ?: "Please retry"}"
                                    }
                                )
                                return@launch
                            }
                        }

                        onUpdateDeleting(false)
                        onDismiss()
                        Toast.makeText(
                            context,
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "ডেটা মুছে ফেলার অনুরোধ সম্পন্ন ও সেশন সাফ করা হয়েছে।"
                                AppLanguage.HINDI -> "खाता विलोपन अनुरोध दर्ज व सत्र साफ़ किया गया।"
                                AppLanguage.ENGLISH -> "Account deletion completed and local session cleared."
                            },
                            Toast.LENGTH_LONG
                        ).show()
                        signOutFarmer(context, credentialManager, onSignOut, coroutineScope)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AgriAlertRed, contentColor = Color.White),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_delete_account_btn")
            ) {
                Text(
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "নিশ্চিত মুছুন"
                        AppLanguage.HINDI -> "हटाने की पुष्टि करें"
                        AppLanguage.ENGLISH -> "Confirm Delete"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isDeletingAccount,
                onClick = {
                    onDismiss()
                    onUpdateError(null)
                    onUpdateRequiresReauth(false)
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(L10n.t("btn_close", currentLanguage), color = RoyalChampagneGold)
            }
        }
    )
}
