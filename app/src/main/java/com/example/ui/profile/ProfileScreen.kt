package com.example.ui.profile

import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AppLanguage
import com.example.data.model.AppUserRole
import com.example.data.model.DashboardMode
import com.example.data.model.FarmerProfile
import com.example.data.model.NurseryApplicationStatus
import com.example.data.model.PartnerRegistrationStatus
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.NurseryApplicationRepository
import com.example.data.remote.PartnerRoleRepository
import com.example.data.repository.TrustAndSafetyRepository
import com.example.ui.theme.AgriGreenPrimary
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalChampagneGold
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalProfileBg
import com.example.ui.theme.RoyalProfileSurface
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalThinDivider
import com.example.ui.theme.RoyalWarmWhite
import com.example.util.L10n
import com.example.util.NetworkConnectivityMonitor
import com.example.util.isCompactNarrowScreen
import com.example.util.toLocalizedDoubleOrNull
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    currentLanguage: AppLanguage,
    userId: String,
    isDarkTheme: Boolean = false,
    onThemeChange: (Boolean) -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    onOpenNurseryRegistration: () -> Unit = {},
    onOpenSellerDashboard: () -> Unit = {},
    onOpenAdminNurseryManagement: () -> Unit = {},
    onOpenAdminTrustModeration: () -> Unit = {},
    onOpenGrievanceRedressal: () -> Unit = {},
    onCloudSessionUpdated: () -> Unit = {},
    onOpenPartnerRegistration: () -> Unit = {},
    onSwitchDashboardMode: (DashboardMode) -> Unit = {},
    onOpenGovernmentServices: () -> Unit = {},
    onOpenGovtInfo: () -> Unit = {},
    onOpenMarketplace: () -> Unit = {},
    onOpenSellProduce: () -> Unit = {},
    onOpenMachineryHub: () -> Unit = {},
    onOpenNurseryMarket: () -> Unit = {},
    onOpenVideoLearning: () -> Unit = {},
    onOpenExperts: () -> Unit = {},
    onOpenAboutUs: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onOpenConnect: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onOpenAgriEvents: () -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { FirestoreRepository(context) }
    val partnerRepo = remember { PartnerRoleRepository(context) }
    val nurseryRepo = remember { NurseryApplicationRepository(context) }
    val trustRepo = remember { TrustAndSafetyRepository(context) }
    val credentialManager = remember { CredentialManager.create(context) }
    val coroutineScope = rememberCoroutineScope()

    val profile by repository.observeProfile(userId).collectAsState(initial = null)
    val partnerReg by partnerRepo.observeUserRegistration(userId).collectAsState(initial = null)
    val partnerMembership by partnerRepo.observeUserRoleMembership(userId).collectAsState(initial = null)
    val allApps by nurseryRepo.allApplicationsFlow.collectAsState(initial = emptyList())
    val currentSession = remember(userId) { UserSessionManager.getSession(context) }
    val firebaseUser = remember(userId) { runCatching { Firebase.auth.currentUser }.getOrNull() }

    var name by remember(profile, userId) {
        mutableStateOf(
            profile?.name?.takeIf { it.isNotBlank() }
                ?: currentSession?.userName?.takeIf { it.isNotBlank() }
                ?: firebaseUser?.displayName?.takeIf { it.isNotBlank() }
                ?: ""
        )
    }
    var mobile by remember(profile, userId) {
        mutableStateOf(profile?.mobileNumber?.takeIf { it.isNotBlank() } ?: currentSession?.phone.orEmpty())
    }
    var village by remember(profile, userId) { mutableStateOf(profile?.village.orEmpty()) }
    var district by remember(profile, userId) { mutableStateOf(profile?.district.orEmpty()) }
    var state by remember(profile, userId) { mutableStateOf(profile?.state.orEmpty()) }
    var farmSize by remember(profile, userId) {
        mutableStateOf(profile?.farmSize?.takeIf { it > 0.0 }?.toString().orEmpty())
    }

    var subDestination by remember { mutableStateOf(ProfileSubDestination.MAIN_HUB) }
    var savedFeedback by remember { mutableStateOf(false) }
    var saveErrorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var deleteAccountError by remember { mutableStateOf<String?>(null) }
    var requiresRecentLoginForDelete by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }

    val approvedPartnerRoles = remember(currentSession, partnerMembership, partnerReg) {
        val fromSession = UserSessionManager.getApprovedRoles(context)
        val fromRepo = partnerMembership?.resolvedRoles(includeAdmin = false).orEmpty()
        val fromReg = partnerReg?.resolvedApprovedPartnerRoles().orEmpty()
        (fromSession + fromRepo + fromReg).filter { it.isPartnerRole }.distinct()
    }
    val hasPartnerDashboardAccess = approvedPartnerRoles.isNotEmpty() || UserSessionManager.hasApprovedPartnerRole(context)
    val isVerifiedPartner = (partnerReg?.isVerifiedPartner() == true) ||
        (partnerMembership?.platformVerified == true && approvedPartnerRoles.isNotEmpty()) ||
        UserSessionManager.isNurseryOwner(context)
    var activeDashboardMode by remember(currentSession?.activeDashboardMode) {
        mutableStateOf(UserSessionManager.getActiveDashboardMode(context))
    }
    val userApp = remember(allApps, userId) { allApps.find { it.userId == userId } }

    val realDisplayName = name.takeIf { it.isNotBlank() }
        ?: firebaseUser?.displayName?.takeIf { it.isNotBlank() }
        ?: currentSession?.userName?.takeIf { it.isNotBlank() }
        ?: when (currentLanguage) {
            AppLanguage.BENGALI -> "কৃষক সদস্য"
            AppLanguage.HINDI -> "किसान सदस्य"
            AppLanguage.ENGLISH -> "Farmer Member"
        }

    val accountTypeLabel = when {
        UserSessionManager.isAdmin(context) -> when (currentLanguage) {
            AppLanguage.BENGALI -> "সিস্টেম অ্যাডমিনিস্ট্রেটর"
            AppLanguage.HINDI -> "सिस्टम एडमिनिस्ट्रेटर"
            AppLanguage.ENGLISH -> "Administrator"
        }
        approvedPartnerRoles.isNotEmpty() -> approvedPartnerRoles.first().getLabel(currentLanguage)
        UserSessionManager.isNurseryOwner(context) -> AppUserRole.NURSERY_SELLER.getLabel(currentLanguage)
        else -> AppUserRole.FARMER_CUSTOMER.getLabel(currentLanguage)
    }

    val secondarySubline = listOf(
        listOf(village, district).filter { it.isNotBlank() }.joinToString(", "),
        firebaseUser?.email?.takeIf { it.isNotBlank() }
            ?: currentSession?.email?.takeIf { it.isNotBlank() }
            ?: mobile.takeIf { it.isNotBlank() }
            ?: ""
    ).filter { it.isNotBlank() }.joinToString(" • ")

    val saveProfileAction: () -> Unit = saveAction@{
        if (isSaving) return@saveAction
        savedFeedback = false
        saveErrorMessage = null
        if (!UserSessionManager.hasCloudFirebaseSession(context) || Firebase.auth.currentUser == null) {
            val msg = when (currentLanguage) {
                AppLanguage.BENGALI -> "ক্লাউড সিঙ্ক করতে Google লগইন প্রয়োজন"
                AppLanguage.HINDI -> "क्लाउड सिंक के लिए Google लॉगिन आवश्यक है"
                AppLanguage.ENGLISH -> "Sign in with Google to save & sync your profile to cloud."
            }
            saveErrorMessage = msg
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return@saveAction
        }
        if (!NetworkConnectivityMonitor.isCurrentlyOnline()) {
            val msg = L10n.t("net_offline_banner_desc", currentLanguage)
            saveErrorMessage = msg
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return@saveAction
        }
        isSaving = true
        coroutineScope.launch {
            try {
                repository.saveProfile(
                    FarmerProfile(
                        userId = userId,
                        name = name.trim(),
                        mobileNumber = mobile.trim(),
                        village = village.trim(),
                        district = district.trim(),
                        state = state.trim(),
                        farmSize = farmSize.toLocalizedDoubleOrNull() ?: 0.0,
                        farmSizeUnit = "bigha",
                        preferredLanguage = currentLanguage.code
                    )
                )
                savedFeedback = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = when (currentLanguage) {
                    AppLanguage.BENGALI -> "প্রোফাইল সংরক্ষণ ব্যর্থ হয়েছে: ${e.localizedMessage ?: "পুনরায় চেষ্টা করুন"}"
                    AppLanguage.HINDI -> "प्रोफ़ाइल सहेजना विफल रहा: ${e.localizedMessage ?: "पुनः प्रयास करें"}"
                    AppLanguage.ENGLISH -> "Failed to save profile: ${e.localizedMessage ?: "Please retry"}"
                }
                saveErrorMessage = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            } finally {
                isSaving = false
            }
        }
    }

    val motionEnabled = remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }.getOrDefault(true)
    }

    BackHandler(enabled = subDestination != ProfileSubDestination.MAIN_HUB) {
        subDestination = ProfileSubDestination.MAIN_HUB
    }

    AnimatedContent(
        targetState = subDestination,
        transitionSpec = {
            if (!motionEnabled) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (fadeIn(tween(170)) + slideInHorizontally(tween(170)) { it / 18 }) togetherWith
                    fadeOut(tween(130))
            }
        },
        label = "profile_subdestination_transition"
    ) { target ->
        when (target) {
            ProfileSubDestination.MAIN_HUB -> ProfileMainHubContent(
                currentLanguage = currentLanguage,
                isNarrow = isCompactNarrowScreen(),
                realDisplayName = realDisplayName,
                accountTypeLabel = accountTypeLabel,
                photoUri = firebaseUser?.photoUrl,
                isVerifiedPartner = isVerifiedPartner,
                secondarySubline = secondarySubline,
                hasPartnerDashboardAccess = hasPartnerDashboardAccess,
                activeDashboardMode = activeDashboardMode,
                partnerStatusBadge = PartnerRegistrationStatus.fromCode(partnerReg?.status)?.getLabel(currentLanguage),
                isAdmin = UserSessionManager.isAdmin(context),
                isNurseryOwner = UserSessionManager.isNurseryOwner(context) || userApp?.status == NurseryApplicationStatus.APPROVED.code,
                nurseryStatusText = userApp?.let { NurseryApplicationStatus.fromCode(it.status).getLabel(currentLanguage) },
                onBack = onBack,
                onNavigateSub = { dest ->
                    savedFeedback = false
                    saveErrorMessage = null
                    subDestination = dest
                },
                onSwitchDashboardMode = { mode ->
                    activeDashboardMode = mode
                    onSwitchDashboardMode(mode)
                },
                onOpenPartnerRegistration = onOpenPartnerRegistration,
                onOpenSellerDashboard = onOpenSellerDashboard,
                onOpenNurseryRegistration = onOpenNurseryRegistration,
                onOpenAdminNurseryManagement = onOpenAdminNurseryManagement,
                onOpenAdminTrustModeration = onOpenAdminTrustModeration,
                onOpenGovernmentServices = onOpenGovernmentServices,
                onOpenSignOutDialog = { showSignOutDialog = true }
            )
            ProfileSubDestination.PERSONAL_INFO -> PersonalInformationSubScreen(
                currentLanguage = currentLanguage,
                displayName = realDisplayName,
                email = firebaseUser?.email ?: currentSession?.email,
                mobile = mobile,
                accountTypeLabel = accountTypeLabel,
                village = village,
                district = district,
                state = state,
                farmSize = farmSize,
                onEditClick = { subDestination = ProfileSubDestination.EDIT_PROFILE },
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.EDIT_PROFILE -> EditProfileSubScreen(
                currentLanguage = currentLanguage,
                name = name,
                onNameChange = { name = it },
                mobile = mobile,
                onMobileChange = { mobile = it },
                village = village,
                onVillageChange = { village = it },
                district = district,
                onDistrictChange = { district = it },
                state = state,
                onStateChange = { state = it },
                farmSize = farmSize,
                onFarmSizeChange = { farmSize = it },
                isSaving = isSaving,
                savedFeedback = savedFeedback,
                saveErrorMessage = saveErrorMessage,
                onSave = saveProfileAction,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.ADDRESS_LOCATION -> AddressLocationSubScreen(
                currentLanguage = currentLanguage,
                village = village,
                onVillageChange = { village = it },
                district = district,
                onDistrictChange = { district = it },
                state = state,
                onStateChange = { state = it },
                isSaving = isSaving,
                savedFeedback = savedFeedback,
                saveErrorMessage = saveErrorMessage,
                onSave = saveProfileAction,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.LANGUAGE_SETTINGS -> LanguageSettingsSubScreen(
                currentLanguage = currentLanguage,
                onLanguageChange = onLanguageChange,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.PRIVACY_SECURITY -> PrivacySecuritySubScreen(
                currentLanguage = currentLanguage,
                userId = userId,
                name = name,
                mobile = mobile,
                village = village,
                district = district,
                state = state,
                farmSize = farmSize,
                credentialManager = credentialManager,
                coroutineScope = coroutineScope,
                onCloudSessionUpdated = onCloudSessionUpdated,
                onOpenGrievanceRedressal = onOpenGrievanceRedressal,
                onRequestDeleteAccount = {
                    deleteAccountError = null
                    requiresRecentLoginForDelete = false
                    showDeleteAccountDialog = true
                },
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.APP_SETTINGS -> AppSettingsSubScreen(
                currentLanguage = currentLanguage,
                isDarkTheme = isDarkTheme,
                onThemeChange = onThemeChange,
                onLanguageChange = onLanguageChange,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.MY_ORDERS -> MyOrdersSubScreen(
                currentLanguage = currentLanguage,
                userId = userId,
                onOpenMarketplace = onOpenMarketplace,
                onOpenNurseryMarket = onOpenNurseryMarket,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.MY_CROP_LISTINGS -> MyCropListingsSubScreen(
                currentLanguage = currentLanguage,
                userId = userId,
                onSellCrop = onOpenSellProduce,
                onOpenMarketplace = onOpenMarketplace,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.MACHINERY_BOOKINGS -> MachineryBookingsSubScreen(
                currentLanguage = currentLanguage,
                userId = userId,
                onOpenMachineryHub = onOpenMachineryHub,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.NURSERY_PURCHASES -> NurseryPurchasesSubScreen(
                currentLanguage = currentLanguage,
                userId = userId,
                onOpenNurseryMarket = onOpenNurseryMarket,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.FARM_SERVICE_BOOKINGS -> FarmServiceBookingsSubScreen(
                currentLanguage = currentLanguage,
                userId = userId,
                onOpenMachineryHub = onOpenMachineryHub,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.SAVED_ITEMS -> SavedItemsSubScreen(
                currentLanguage = currentLanguage,
                userId = userId,
                onOpenGovernmentServices = onOpenGovernmentServices,
                onOpenMachineryHub = onOpenMachineryHub,
                onOpenVideoLearning = onOpenVideoLearning,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.NOTIFICATIONS -> NotificationsSubScreen(
                currentLanguage = currentLanguage,
                userId = userId,
                onOpenGovernmentServices = {
                    if (onOpenGovernmentServices != {}) onOpenGovernmentServices() else onOpenGovtInfo()
                },
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.HELP_CENTRE -> HelpCentreSubScreen(
                currentLanguage = currentLanguage,
                onOpenExperts = onOpenExperts,
                onOpenGrievanceRedressal = onOpenGrievanceRedressal,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.REPORT_PROBLEM -> ReportProblemSubScreen(
                currentLanguage = currentLanguage,
                userId = userId,
                farmerName = realDisplayName,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
            ProfileSubDestination.ABOUT_APP -> AboutAppSubScreen(
                currentLanguage = currentLanguage,
                onOpenFullAboutScreen = onOpenAboutUs,
                onBack = { subDestination = ProfileSubDestination.MAIN_HUB }
            )
        }
    }

    if (showSignOutDialog) {
        ProfileSignOutDialog(
            currentLanguage = currentLanguage,
            credentialManager = credentialManager,
            coroutineScope = coroutineScope,
            onDismiss = { showSignOutDialog = false },
            onSignOut = onSignOut
        )
    }

    if (showDeleteAccountDialog) {
        ProfileDeleteAccountDialog(
            currentLanguage = currentLanguage,
            userId = userId,
            farmerDisplayName = realDisplayName,
            credentialManager = credentialManager,
            coroutineScope = coroutineScope,
            trustRepo = trustRepo,
            isDeletingAccount = isDeletingAccount,
            deleteAccountError = deleteAccountError,
            requiresRecentLoginForDelete = requiresRecentLoginForDelete,
            onUpdateDeleting = { isDeletingAccount = it },
            onUpdateError = { deleteAccountError = it },
            onUpdateRequiresReauth = { requiresRecentLoginForDelete = it },
            onCloudSessionUpdated = onCloudSessionUpdated,
            onDismiss = { showDeleteAccountDialog = false },
            onSignOut = onSignOut
        )
    }
}

@Composable
private fun ProfileMainHubContent(
    currentLanguage: AppLanguage,
    isNarrow: Boolean,
    realDisplayName: String,
    accountTypeLabel: String,
    photoUri: android.net.Uri?,
    isVerifiedPartner: Boolean,
    secondarySubline: String,
    hasPartnerDashboardAccess: Boolean,
    activeDashboardMode: DashboardMode,
    partnerStatusBadge: String?,
    isAdmin: Boolean,
    isNurseryOwner: Boolean,
    nurseryStatusText: String?,
    onBack: () -> Unit,
    onNavigateSub: (ProfileSubDestination) -> Unit,
    onSwitchDashboardMode: (DashboardMode) -> Unit,
    onOpenPartnerRegistration: () -> Unit,
    onOpenSellerDashboard: () -> Unit,
    onOpenNurseryRegistration: () -> Unit,
    onOpenAdminNurseryManagement: () -> Unit,
    onOpenAdminTrustModeration: () -> Unit,
    onOpenGovernmentServices: () -> Unit,
    onOpenSignOutDialog: () -> Unit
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
                        modifier = Modifier.size(48.dp).testTag("profile_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = RoyalChampagneGold
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = L10n.t("profile_title", currentLanguage),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = RoyalWarmWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 28.sp,
                        modifier = Modifier.weight(1f)
                    )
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isNarrow) 12.dp else 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                ProfileLuxuryHeaderCard(
                    displayName = realDisplayName,
                    accountTypeLabel = accountTypeLabel,
                    photoUri = photoUri,
                    isVerifiedPartner = isVerifiedPartner,
                    secondarySubline = secondarySubline,
                    currentLanguage = currentLanguage,
                    onEditProfileClick = { onNavigateSub(ProfileSubDestination.EDIT_PROFILE) },
                    onSettingsClick = { onNavigateSub(ProfileSubDestination.APP_SETTINGS) }
                )

                // SECTION 1: MY ACCOUNT
                ProfileLuxurySection(
                    sectionTitle = L10n.t("prof_sec_my_account", currentLanguage),
                    testTag = "profile_section_my_account"
                ) {
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_personal_info", currentLanguage),
                        subtitle = L10n.t("prof_menu_personal_info_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_profile,
                        tag = "profile_menu_personal_info",
                        onClick = { onNavigateSub(ProfileSubDestination.PERSONAL_INFO) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_edit_profile", currentLanguage),
                        subtitle = L10n.t("prof_menu_edit_profile_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_edit,
                        tag = "profile_menu_edit_profile",
                        onClick = { onNavigateSub(ProfileSubDestination.EDIT_PROFILE) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_address", currentLanguage),
                        subtitle = L10n.t("prof_menu_address_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_location,
                        tag = "profile_menu_address",
                        onClick = { onNavigateSub(ProfileSubDestination.ADDRESS_LOCATION) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_language", currentLanguage),
                        subtitle = currentLanguage.nativeName,
                        iconResId = R.drawable.ic_luxury_language,
                        tag = "profile_menu_language",
                        onClick = { onNavigateSub(ProfileSubDestination.LANGUAGE_SETTINGS) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_privacy", currentLanguage),
                        subtitle = L10n.t("prof_menu_privacy_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_security,
                        tag = "profile_menu_privacy",
                        onClick = { onNavigateSub(ProfileSubDestination.PRIVACY_SECURITY) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_settings", currentLanguage),
                        subtitle = L10n.t("prof_menu_settings_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_settings,
                        tag = "profile_menu_settings",
                        showDividerAfter = false,
                        onClick = { onNavigateSub(ProfileSubDestination.APP_SETTINGS) }
                    )
                }

                // SECTION 2: MY ACTIVITIES
                ProfileLuxurySection(
                    sectionTitle = L10n.t("prof_sec_my_activities", currentLanguage),
                    testTag = "profile_section_my_activities"
                ) {
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_my_orders", currentLanguage),
                        subtitle = L10n.t("prof_menu_my_orders_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_orders,
                        tag = "profile_menu_my_orders",
                        onClick = { onNavigateSub(ProfileSubDestination.MY_ORDERS) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_crop_listings", currentLanguage),
                        subtitle = L10n.t("prof_menu_crop_listings_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_crop_sales,
                        tag = "profile_menu_crop_listings",
                        onClick = { onNavigateSub(ProfileSubDestination.MY_CROP_LISTINGS) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_machinery_bookings", currentLanguage),
                        subtitle = L10n.t("prof_menu_machinery_bookings_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_machinery,
                        tag = "profile_menu_machinery_bookings",
                        onClick = { onNavigateSub(ProfileSubDestination.MACHINERY_BOOKINGS) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_nursery_purchases", currentLanguage),
                        subtitle = L10n.t("prof_menu_nursery_purchases_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_nursery,
                        tag = "profile_menu_nursery_purchases",
                        onClick = { onNavigateSub(ProfileSubDestination.NURSERY_PURCHASES) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_farm_services", currentLanguage),
                        subtitle = L10n.t("prof_menu_farm_services_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_farm_service,
                        tag = "profile_menu_farm_services",
                        onClick = { onNavigateSub(ProfileSubDestination.FARM_SERVICE_BOOKINGS) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_saved_items", currentLanguage),
                        subtitle = L10n.t("prof_menu_saved_items_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_saved,
                        tag = "profile_menu_saved_items",
                        showDividerAfter = false,
                        onClick = { onNavigateSub(ProfileSubDestination.SAVED_ITEMS) }
                    )
                }

                // SECTION 3: PARTNER SERVICES
                ProfileLuxurySection(
                    sectionTitle = L10n.t("prof_sec_partner_services", currentLanguage),
                    testTag = "profile_section_partner_services"
                ) {
                    if (hasPartnerDashboardAccess) {
                        val farmerActive = activeDashboardMode == DashboardMode.FARMER_DASHBOARD
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSwitchDashboardMode(DashboardMode.FARMER_DASHBOARD) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (farmerActive) RoyalGreenEmerald else RoyalProfileBg,
                                    contentColor = if (farmerActive) RoyalSoftGold else RoyalWarmWhite
                                ),
                                border = BorderStroke(1.dp, if (farmerActive) RoyalChampagneGold else RoyalBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_switch_farmer_btn")
                            ) {
                                Text(
                                    text = DashboardMode.FARMER_DASHBOARD.getLabel(currentLanguage),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onSwitchDashboardMode(DashboardMode.PARTNER_DASHBOARD) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (!farmerActive) RoyalGreenEmerald else RoyalProfileBg,
                                    contentColor = if (!farmerActive) RoyalSoftGold else RoyalWarmWhite
                                ),
                                border = BorderStroke(1.dp, if (!farmerActive) RoyalChampagneGold else RoyalBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_switch_partner_btn")
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = DashboardMode.PARTNER_DASHBOARD.getLabel(currentLanguage),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    ProfileLuxuryMenuRow(
                        title = if (hasPartnerDashboardAccess) {
                            L10n.t("prof_menu_partner_dashboard", currentLanguage)
                        } else {
                            L10n.t("prof_menu_become_partner", currentLanguage)
                        },
                        subtitle = L10n.t("prof_menu_become_partner_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_partner,
                        tag = "profile_become_partner_btn",
                        badgeText = partnerStatusBadge,
                        onClick = onOpenPartnerRegistration
                    )

                    ProfileLuxuryMenuRow(
                        title = if (isNurseryOwner) {
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "বিক্রেতা ড্যাশবোর্ড খুলুন"
                                AppLanguage.HINDI -> "विक्रेता डैशबोर्ड खोलें"
                                AppLanguage.ENGLISH -> "Open Seller Dashboard"
                            }
                        } else {
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "নার্সারি মালিক হিসেবে যুক্ত হন"
                                AppLanguage.HINDI -> "नर्सरी मालिक के रूप में जुड़ें"
                                AppLanguage.ENGLISH -> "Nursery Seller Registration"
                            }
                        },
                        subtitle = L10n.t("prof_menu_nursery_purchases_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_nursery,
                        tag = if (isNurseryOwner) "open_seller_dashboard_btn" else "profile_join_nursery_btn",
                        badgeText = if (!isNurseryOwner) nurseryStatusText else null,
                        showDividerAfter = isAdmin,
                        onClick = if (isNurseryOwner) onOpenSellerDashboard else onOpenNurseryRegistration
                    )

                    if (isAdmin) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenAdminNurseryManagement,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_admin_nursery_mgmt_btn")
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = RoyalChampagneGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "নার্সারি আবেদন অনুমোদন প্যানেল"
                                        AppLanguage.HINDI -> "नर्सरी आवेदन अनुमोदन पैनल"
                                        AppLanguage.ENGLISH -> "Nursery Application Approval Panel"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = onOpenAdminTrustModeration,
                                colors = ButtonDefaults.buttonColors(containerColor = AgriGreenPrimary, contentColor = Color.White),
                                border = BorderStroke(1.dp, RoyalChampagneGold.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_admin_trust_moderation_btn")
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = RoyalChampagneGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "অ্যাডমিন ট্রাস্ট, প্রতারণা ও অভিযোগ প্যানেল"
                                        AppLanguage.HINDI -> "एडमिन ट्रस्ट, धोखाधड़ी व शिकायत पैनल"
                                        AppLanguage.ENGLISH -> "Admin Trust & Fraud Moderation Panel"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // SECTION 4: GOVERNMENT SERVICES (Consolidated entry)
                ProfileLuxurySection(
                    sectionTitle = L10n.t("prof_sec_govt_services", currentLanguage),
                    testTag = "profile_section_govt_services"
                ) {
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_govt_hub", currentLanguage),
                        subtitle = L10n.t("prof_menu_govt_hub_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_govt_services,
                        tag = "profile_govt_services_row",
                        showDividerAfter = false,
                        onClick = onOpenGovernmentServices
                    )
                }

                // SECTION 5: SUPPORT
                ProfileLuxurySection(
                    sectionTitle = L10n.t("prof_sec_support", currentLanguage),
                    testTag = "profile_section_support"
                ) {
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_notifications", currentLanguage),
                        subtitle = L10n.t("prof_menu_notifications_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_notifications,
                        tag = "profile_menu_notifications",
                        onClick = { onNavigateSub(ProfileSubDestination.NOTIFICATIONS) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_help_centre", currentLanguage),
                        subtitle = L10n.t("prof_menu_help_centre_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_help,
                        tag = "profile_menu_help_centre",
                        onClick = { onNavigateSub(ProfileSubDestination.HELP_CENTRE) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_report_problem", currentLanguage),
                        subtitle = L10n.t("prof_menu_report_problem_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_report,
                        tag = "profile_menu_report_problem",
                        onClick = { onNavigateSub(ProfileSubDestination.REPORT_PROBLEM) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_about", currentLanguage),
                        subtitle = L10n.t("prof_menu_about_sub", currentLanguage),
                        iconResId = R.drawable.ic_luxury_about,
                        tag = "profile_menu_about",
                        onClick = { onNavigateSub(ProfileSubDestination.ABOUT_APP) }
                    )
                    ProfileLuxuryMenuRow(
                        title = L10n.t("prof_menu_logout", currentLanguage),
                        subtitle = null,
                        iconResId = R.drawable.ic_luxury_logout,
                        tag = "sign_out_btn",
                        isDestructive = true,
                        showDividerAfter = false,
                        onClick = onOpenSignOutDialog
                    )
                }
            }
        }
    }
}
