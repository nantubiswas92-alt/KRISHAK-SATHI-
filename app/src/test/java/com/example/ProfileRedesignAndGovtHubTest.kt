package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.session.UserSession
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AppLanguage
import com.example.data.model.AppUserRole
import com.example.data.remote.GovernmentSchemesRepository
import com.example.data.repository.TrustAndSafetyRepository
import com.example.ui.profile.ProfileScreen
import com.example.ui.schemes.GovernmentSchemesScreen
import com.example.ui.theme.KrishakSathiTheme
import com.example.util.L10n
import com.example.util.NetworkConnectivityMonitor
import com.example.util.NetworkStatusSnapshot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ProfileRedesignAndGovtHubTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        UserSessionManager.clearSession(context)
        NetworkConnectivityMonitor.setSnapshotForTesting(
            NetworkStatusSnapshot(isOnline = true, transportType = "WIFI", isValidatedInternet = true)
        )
    }

    @After
    fun tearDown() {
        UserSessionManager.clearSession(context)
    }

    @Test
    fun `luxury ProfileScreen renders real header, all 5 sections, and navigates Edit Profile & Sign Out dialog`() {
        val uid = "farmer_lux_1"
        UserSessionManager.saveSession(
            context,
            UserSession(
                userId = uid,
                userName = "Ratan Mondal",
                phone = "9876543210",
                role = UserSession.ROLE_FARMER,
                authProvider = UserSession.PROVIDER_FARMER_DIRECT
            )
        )

        var govtServicesOpened = false
        composeRule.setContent {
            KrishakSathiTheme(darkTheme = true) {
                ProfileScreen(
                    currentLanguage = AppLanguage.ENGLISH,
                    userId = uid,
                    isDarkTheme = true,
                    onLanguageChange = {},
                    onBack = {},
                    onSignOut = {},
                    onOpenGovernmentServices = { govtServicesOpened = true }
                )
            }
        }
        composeRule.waitForIdle()

        // Luxury header with real user info (no fabricated data)
        composeRule.onNodeWithTag("profile_luxury_header").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_header_name").assertTextContains("Ratan Mondal")
        composeRule.onNodeWithTag("profile_header_account_type").assertTextContains(AppUserRole.FARMER_CUSTOMER.getLabel(AppLanguage.ENGLISH))
        composeRule.onNodeWithTag("profile_header_settings_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_header_edit_btn").assertIsDisplayed()

        // All 5 organized sections visible when scrolled
        composeRule.onNodeWithTag("profile_section_my_account").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_section_my_activities").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_section_partner_services").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_section_govt_services").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_section_support").performScrollTo().assertIsDisplayed()

        // Tapping consolidated Government Services entry invokes callback
        composeRule.onNodeWithTag("profile_govt_services_row").performScrollTo().performClick()
        assertTrue("Profile Govt Services Hub row must trigger navigation", govtServicesOpened)

        // Open Edit Profile sub-screen via header CTA, attempt save without Google cloud session -> displays explicit cloud sync prompt
        composeRule.onNodeWithTag("profile_header_edit_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_profile_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_save_error_text").assertIsDisplayed()

        // Navigate back to main hub and test Sign Out confirmation dialog
        composeRule.onNodeWithTag("profile_sub_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sign_out_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_sign_out_btn").assertIsDisplayed()
    }

    @Test
    fun `ProfileScreen Report a Problem persists grievance ticket and Saved Items displays empty CTA`() {
        val uid = "farmer_report_u2"
        UserSessionManager.saveSession(
            context,
            UserSession(
                userId = uid,
                userName = "Ananya Das",
                role = UserSession.ROLE_FARMER,
                authProvider = UserSession.PROVIDER_GOOGLE
            )
        )

        composeRule.setContent {
            KrishakSathiTheme {
                ProfileScreen(
                    currentLanguage = AppLanguage.ENGLISH,
                    userId = uid,
                    onLanguageChange = {},
                    onBack = {},
                    onSignOut = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Visit Saved Items -> empty CTA visible
        composeRule.onNodeWithTag("profile_menu_saved_items").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("saved_items_empty_cta").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_sub_back_btn").performClick()
        composeRule.waitForIdle()

        // Open Report a Problem -> submit real grievance ticket
        composeRule.onNodeWithTag("profile_menu_report_problem").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_problem_subject_input").performTextInput("Mandi price sync issue")
        composeRule.onNodeWithTag("report_problem_details_input").performTextInput("District mandi list takes long to refresh on slow 3G.")
        composeRule.onNodeWithTag("report_problem_submit_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("report_problem_success_text").assertIsDisplayed()

        val tickets = runBlocking {
            TrustAndSafetyRepository(context).observeGrievancesForUser(uid).first()
        }
        assertTrue(
            "Grievance ticket must persist in Room",
            tickets.any { it.subject == "Mandi price sync issue" && it.userId == uid }
        )
    }

    @Test
    fun `Unified Government Services Hub shows Ashoka visual, independence disclaimer, 10 categories, portals, and detail honesty notice`() {
        val repo = GovernmentSchemesRepository(context, AppDatabase.getInstance(context).governmentSchemeDao())
        composeRule.setContent {
            KrishakSathiTheme {
                GovernmentSchemesScreen(
                    currentLanguage = AppLanguage.ENGLISH,
                    userId = "farmer_gov_1",
                    onBack = {},
                    repositoryOverride = repo
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("govt_hub_ashoka_visual").assertIsDisplayed()
        composeRule.onNodeWithTag("scheme_disclaimer_banner").assertIsDisplayed()
        composeRule.onNodeWithText(L10n.t("govt_hub_independent_disclaimer", AppLanguage.ENGLISH), substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("govt_hub_10_categories").assertIsDisplayed()

        // Expand Official Portals Directory and launch PM-KISAN portal Intent
        composeRule.onNodeWithTag("govt_hub_portals_section").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("govt_portal_pmkisan").performScrollTo().performClick()
        composeRule.waitForIdle()

        val portalIntent = shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity
        assertNotNull("Expected browser Intent for PM-KISAN official portal", portalIntent)
        assertEquals(Intent.ACTION_VIEW, portalIntent.action)
        assertEquals("https://pmkisan.gov.in/", portalIntent.dataString)

        // Open Krishak Bandhu detail page -> verify banner + non-submission honesty notice
        composeRule.onNodeWithTag("scheme_detail_btn_wb_krishak_bandhu").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scheme_detail_visual_banner").assertIsDisplayed()
        composeRule.onNodeWithText(L10n.t("govt_hub_cannot_apply_notice", AppLanguage.ENGLISH), substring = true)
            .assertIsDisplayed()
    }
}
