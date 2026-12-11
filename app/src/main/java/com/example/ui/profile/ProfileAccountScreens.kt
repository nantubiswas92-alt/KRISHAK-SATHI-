package com.example.ui.profile

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AppLanguage
import com.example.data.model.FarmerProfile
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.theme.AgriAlertRed
import com.example.ui.theme.AgriGreenPrimary
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalChampagneGold
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalProfileBg
import com.example.ui.theme.RoyalProfileSurface
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.RoyalThinDivider
import com.example.ui.theme.RoyalWarmWhite
import com.example.ui.theme.royalOutlinedTextFieldColors
import com.example.util.L10n
import com.example.util.isCompactNarrowScreen
import kotlinx.coroutines.CoroutineScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PersonalInformationSubScreen(
    currentLanguage: AppLanguage,
    displayName: String,
    email: String?,
    mobile: String,
    accountTypeLabel: String,
    village: String,
    district: String,
    state: String,
    farmSize: String,
    onEditClick: () -> Unit,
    onBack: () -> Unit
) {
    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_personal_info", currentLanguage),
        subtitle = accountTypeLabel,
        onBack = onBack
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_personal_info_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfoFieldRow(
                    label = L10n.t("profile_name_label", currentLanguage),
                    value = displayName.ifBlank { "—" }
                )
                HorizontalDivider(color = RoyalThinDivider, thickness = 0.8.dp)
                InfoFieldRow(
                    label = when (currentLanguage) {
                        AppLanguage.BENGALI -> "অ্যাকাউন্টের ধরন"
                        AppLanguage.HINDI -> "खाता प्रकार"
                        AppLanguage.ENGLISH -> "Account Type"
                    },
                    value = accountTypeLabel
                )
                HorizontalDivider(color = RoyalThinDivider, thickness = 0.8.dp)
                if (!email.isNullOrBlank()) {
                    InfoFieldRow(label = "Email", value = email)
                    HorizontalDivider(color = RoyalThinDivider, thickness = 0.8.dp)
                }
                InfoFieldRow(
                    label = L10n.t("profile_phone_label", currentLanguage),
                    value = mobile.ifBlank { "—" }
                )
                HorizontalDivider(color = RoyalThinDivider, thickness = 0.8.dp)
                InfoFieldRow(
                    label = L10n.t("prof_menu_address", currentLanguage),
                    value = listOf(village, district, state).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "—" }
                )
                HorizontalDivider(color = RoyalThinDivider, thickness = 0.8.dp)
                InfoFieldRow(
                    label = L10n.t("profile_farm_size_label", currentLanguage),
                    value = if (farmSize.isNotBlank()) "$farmSize Bigha" else "—"
                )
            }
        }

        Button(
            onClick = onEditClick,
            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
            border = BorderStroke(1.dp, RoyalChampagneGold),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("personal_info_edit_btn")
        ) {
            Icon(Icons.Default.Edit, contentDescription = null, tint = RoyalChampagneGold)
            Spacer(modifier = Modifier.width(8.dp))
            Text(L10n.t("prof_header_edit", currentLanguage), fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileSubScreen(
    currentLanguage: AppLanguage,
    name: String,
    onNameChange: (String) -> Unit,
    mobile: String,
    onMobileChange: (String) -> Unit,
    village: String,
    onVillageChange: (String) -> Unit,
    district: String,
    onDistrictChange: (String) -> Unit,
    state: String,
    onStateChange: (String) -> Unit,
    farmSize: String,
    onFarmSizeChange: (String) -> Unit,
    isSaving: Boolean,
    savedFeedback: Boolean,
    saveErrorMessage: String?,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val isNarrow = isCompactNarrowScreen()
    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_edit_profile", currentLanguage),
        subtitle = L10n.t("prof_menu_edit_profile_sub", currentLanguage),
        onBack = onBack
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text(L10n.t("profile_name_label", currentLanguage)) },
                    colors = royalOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = mobile,
                    onValueChange = onMobileChange,
                    label = { Text(L10n.t("profile_phone_label", currentLanguage)) },
                    colors = royalOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_phone_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = village,
                    onValueChange = onVillageChange,
                    label = { Text(L10n.t("profile_village_label", currentLanguage)) },
                    colors = royalOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_village_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = if (isNarrow) 1 else 2
                ) {
                    OutlinedTextField(
                        value = district,
                        onValueChange = onDistrictChange,
                        label = { Text(L10n.t("profile_district_label", currentLanguage)) },
                        colors = royalOutlinedTextFieldColors(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = farmSize,
                        onValueChange = onFarmSizeChange,
                        label = { Text(L10n.t("profile_farm_size_label", currentLanguage)) },
                        colors = royalOutlinedTextFieldColors(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                OutlinedTextField(
                    value = state,
                    onValueChange = onStateChange,
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "রাজ্য"
                                AppLanguage.HINDI -> "राज्य"
                                AppLanguage.ENGLISH -> "State"
                            }
                        )
                    },
                    colors = royalOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (savedFeedback) {
                    Text(
                        text = "✓ ${L10n.t("profile_saved_success", currentLanguage)}",
                        color = Color(0xFFA7F3D0),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("profile_saved_feedback_text")
                    )
                }
                if (!saveErrorMessage.isNullOrBlank()) {
                    Text(
                        text = saveErrorMessage,
                        color = Color(0xFFFCA5A5),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("profile_save_error_text")
                    )
                }

                Button(
                    onClick = onSave,
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("save_profile_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGreenEmerald,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.dp, RoyalChampagneGold),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = RoyalChampagneGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(L10n.t("profile_btn_save", currentLanguage), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AddressLocationSubScreen(
    currentLanguage: AppLanguage,
    village: String,
    onVillageChange: (String) -> Unit,
    district: String,
    onDistrictChange: (String) -> Unit,
    state: String,
    onStateChange: (String) -> Unit,
    isSaving: Boolean,
    savedFeedback: Boolean,
    saveErrorMessage: String?,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_address", currentLanguage),
        subtitle = L10n.t("prof_menu_address_sub", currentLanguage),
        onBack = onBack
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = RoyalChampagneGold)
                    Text(
                        text = L10n.t("prof_menu_address", currentLanguage),
                        color = RoyalSoftGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                OutlinedTextField(
                    value = village,
                    onValueChange = onVillageChange,
                    label = { Text(L10n.t("profile_village_label", currentLanguage)) },
                    colors = royalOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = district,
                    onValueChange = onDistrictChange,
                    label = { Text(L10n.t("profile_district_label", currentLanguage)) },
                    colors = royalOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = state,
                    onValueChange = onStateChange,
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "রাজ্য"
                                AppLanguage.HINDI -> "राज्य"
                                AppLanguage.ENGLISH -> "State"
                            }
                        )
                    },
                    colors = royalOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                if (savedFeedback) {
                    Text(
                        text = "✓ ${L10n.t("profile_saved_success", currentLanguage)}",
                        color = Color(0xFFA7F3D0),
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!saveErrorMessage.isNullOrBlank()) {
                    Text(
                        text = saveErrorMessage,
                        color = Color(0xFFFCA5A5),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Button(
                    onClick = onSave,
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    border = BorderStroke(1.dp, RoyalChampagneGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("save_address_btn")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = RoyalChampagneGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(L10n.t("profile_btn_save", currentLanguage), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LanguageSettingsSubScreen(
    currentLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_language", currentLanguage),
        subtitle = L10n.t("prof_menu_language_sub", currentLanguage),
        onBack = onBack
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = RoyalChampagneGold)
                    Text(
                        text = L10n.t("profile_lang_card", currentLanguage),
                        color = RoyalWarmWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                AppLanguage.entries.forEach { lang ->
                    val selected = currentLanguage == lang
                    Button(
                        onClick = { onLanguageChange(lang) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) RoyalGreenEmerald else RoyalProfileBg,
                            contentColor = if (selected) RoyalSoftGold else RoyalWarmWhite
                        ),
                        border = BorderStroke(1.dp, if (selected) RoyalChampagneGold else RoyalBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("profile_lang_option_${lang.code}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = lang.nativeName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            if (selected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = RoyalChampagneGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacySecuritySubScreen(
    currentLanguage: AppLanguage,
    userId: String,
    name: String,
    mobile: String,
    village: String,
    district: String,
    state: String,
    farmSize: String,
    credentialManager: CredentialManager,
    coroutineScope: CoroutineScope,
    onCloudSessionUpdated: () -> Unit,
    onOpenGrievanceRedressal: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isQuickLogin = UserSessionManager.isLocalQuickLogin(context)
    val hasCloudSync = UserSessionManager.hasCloudFirebaseSession(context)
    val consentTs = remember { UserSessionManager.getPrivacyConsentTimestamp(context) }
    val consentFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_privacy", currentLanguage),
        subtitle = L10n.t("prof_menu_privacy_sub", currentLanguage),
        onBack = onBack
    ) {
        // Cloud Sync Status Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalProfileSurface),
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_account_sync_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (hasCloudSync) Icons.Default.CloudDone else Icons.Default.CloudSync,
                        contentDescription = null,
                        tint = RoyalChampagneGold
                    )
                    Text(
                        text = L10n.t("net_dialog_title", currentLanguage),
                        fontWeight = FontWeight.Bold,
                        color = RoyalWarmWhite
                    )
                }
                Text(
                    text = if (hasCloudSync) {
                        L10n.t("cloud_sync_connected_desc", currentLanguage)
                    } else {
                        L10n.t("cloud_sync_quick_login_desc", currentLanguage)
                    },
                    fontSize = 13.sp,
                    color = RoyalTextSecondary
                )
                if (isQuickLogin || !hasCloudSync) {
                    Button(
                        onClick = {
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    onCloudSessionUpdated()
                                    Toast.makeText(
                                        context,
                                        L10n.t("cloud_sync_connected_desc", currentLanguage),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onAuthError = { err ->
                                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                },
                                scope = coroutineScope,
                                currentLanguage = currentLanguage
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("profile_connect_google_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGreenEmerald,
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.dp, RoyalChampagneGold),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CloudSync, contentDescription = null, tint = RoyalChampagneGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.t("cloud_connect_google_btn", currentLanguage), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Device Permissions & Android Settings Transparency Card
        PermissionsControlCard(currentLanguage = currentLanguage)

        // DPDP Privacy, Export, Grievance & Deletion Controls
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalProfileSurface),
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_privacy_controls_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = RoyalChampagneGold)
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "গোপনীয়তা, ডেটা ও অভিযোগ সহায়তা"
                            AppLanguage.HINDI -> "गोपनीयता, डेटा व शिकायत सहायता"
                            AppLanguage.ENGLISH -> "Privacy, Data Export & Grievance Controls"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = RoyalWarmWhite
                    )
                }
                Text(
                    text = if (consentTs > 0L) {
                        "DPDP Privacy Consent Recorded: ${consentFmt.format(Date(consentTs))}"
                    } else {
                        "DPDP Data Rights: Export your profile & farm records or request account deletion anytime."
                    },
                    fontSize = 12.sp,
                    color = RoyalTextSecondary
                )

                OutlinedButton(
                    onClick = onOpenGrievanceRedressal,
                    border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSoftGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("profile_open_grievance_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "অভিযোগ ও লিগ্যাল সেন্টার খুলুন (৪৮ ঘণ্টা SLA)"
                            AppLanguage.HINDI -> "शिकायत एवं कानूनी केंद्र खोलें (48 घंटे SLA)"
                            AppLanguage.ENGLISH -> "Open Grievance & Legal Centre"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = {
                        val exportPayload = buildString {
                            append("{\n")
                            append("  \"app\": \"KRISHAK SATHI\",\n")
                            append("  \"userId\": \"${userId.replace("\"", "")}\",\n")
                            append("  \"name\": \"${name.replace("\"", "")}\",\n")
                            append("  \"mobile\": \"${mobile.replace("\"", "")}\",\n")
                            append("  \"village\": \"${village.replace("\"", "")}\",\n")
                            append("  \"district\": \"${district.replace("\"", "")}\",\n")
                            append("  \"state\": \"${state.replace("\"", "")}\",\n")
                            append("  \"farmSizeBigha\": \"$farmSize\",\n")
                            append("  \"language\": \"${currentLanguage.code}\",\n")
                            append("  \"exportedAt\": \"${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())}\"\n")
                            append("}")
                        }
                        runCatching {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Krishak Sathi Farmer Data Backup")
                                putExtra(Intent.EXTRA_TEXT, exportPayload)
                            }
                            context.startActivity(Intent.createChooser(intent, "Export Profile Backup"))
                        }.onFailure {
                            Toast.makeText(context, "Unable to open share sheet", Toast.LENGTH_SHORT).show()
                        }
                    },
                    border = BorderStroke(1.dp, RoyalBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalWarmWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("profile_export_data_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "ব্যক্তিগত ডেটা ব্যাকআপ / এক্সপোর্ট করুন"
                            AppLanguage.HINDI -> "व्यक्तिगत डेटा बैकअप / एक्सपोर्ट करें"
                            AppLanguage.ENGLISH -> "Export Profile & Data Backup (JSON)"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = onRequestDeleteAccount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("profile_delete_account_btn"),
                    border = BorderStroke(1.dp, AgriAlertRed.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "অ্যাকাউন্ট মুছে ফেলার অনুরোধ ও ডেটা সাফ করুন"
                            AppLanguage.HINDI -> "खाता हटाने का अनुरोध व डेटा साफ़ करें"
                            AppLanguage.ENGLISH -> "Request Account Deletion & Clear Data"
                        },
                        color = Color(0xFFFCA5A5),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppSettingsSubScreen(
    currentLanguage: AppLanguage,
    isDarkTheme: Boolean,
    onThemeChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    val isNarrow = isCompactNarrowScreen()
    ProfileLuxurySubScaffold(
        title = L10n.t("prof_menu_settings", currentLanguage),
        subtitle = L10n.t("prof_menu_settings_sub", currentLanguage),
        onBack = onBack
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_theme_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                        contentDescription = null,
                        tint = RoyalChampagneGold
                    )
                    Text(
                        text = L10n.t("profile_theme_card", currentLanguage),
                        fontWeight = FontWeight.Bold,
                        color = RoyalWarmWhite
                    )
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = if (isNarrow) 1 else 2
                ) {
                    Button(
                        onClick = { onThemeChange(false) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("theme_white_mode_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isDarkTheme) AgriGreenPrimary else RoyalProfileBg,
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.dp, if (!isDarkTheme) RoyalChampagneGold else RoyalBorder),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(L10n.t("profile_theme_white", currentLanguage), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onThemeChange(true) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("theme_black_mode_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDarkTheme) AgriGreenPrimary else RoyalProfileBg,
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.dp, if (isDarkTheme) RoyalChampagneGold else RoyalBorder),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(L10n.t("profile_theme_black", currentLanguage), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RoyalProfileSurface,
            border = BorderStroke(1.dp, RoyalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = L10n.t("profile_lang_card", currentLanguage),
                    fontWeight = FontWeight.Bold,
                    color = RoyalWarmWhite
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = if (isNarrow) 2 else 3
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val isSel = currentLanguage == lang
                        Button(
                            onClick = { onLanguageChange(lang) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSel) RoyalGreenEmerald else RoyalProfileBg,
                                contentColor = if (isSel) RoyalSoftGold else RoyalWarmWhite
                            ),
                            border = BorderStroke(1.dp, if (isSel) RoyalChampagneGold else RoyalBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(lang.nativeName, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoFieldRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = RoyalTextSecondary,
            fontSize = 12.5.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            color = RoyalWarmWhite,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1.3f)
        )
    }
}
