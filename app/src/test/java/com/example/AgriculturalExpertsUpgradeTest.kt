package com.example

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.FarmerContextProvider
import com.example.data.datasource.ExpertTranslations
import com.example.data.datasource.InstitutionalAgriDirectory
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ConsultationAppointmentEntity
import com.example.data.local.entity.ExpertCategories
import com.example.data.local.entity.ExpertEntity
import com.example.data.local.entity.ExpertVerificationTier
import com.example.data.local.session.UserSession
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AppLanguage
import com.example.data.model.AppUserRole
import com.example.data.repository.ExpertRepository
import com.example.ui.ai.MatchedExpertsSuggestionCard
import com.example.ui.expert.AskExpertQuestionDialog
import com.example.ui.expert.CanonicalAgriExpertsBody
import com.example.ui.expert.ExpertProfileSheet
import com.example.ui.theme.KrishakSathiTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class AgriculturalExpertsUpgradeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var repository: ExpertRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        repository = ExpertRepository(context)
        UserSessionManager.clearSession(context)
    }

    @After
    fun tearDown() {
        UserSessionManager.clearSession(context)
    }

    @Test
    fun `all 8 UBKV HOD records are accurately categorized without unverified qualifications or fees`() = runBlocking {
        repository.seedInitialExpertsIfEmpty()
        val seeded = InstitutionalAgriDirectory.starterDirectoryEntries
        val ubkvHods = seeded.filter { it.id.startsWith("ubkv_") }
        assertEquals(8, ubkvHods.size)

        val paul = ubkvHods.firstOrNull { it.id == "ubkv_prodyut_paul" }
        assertNotNull(paul)
        assertEquals("Prof. Prodyut Kumar Paul", paul?.name)
        assertEquals(ExpertCategories.FRUIT_SPECIALIST, paul?.category)

        val roy = ubkvHods.firstOrNull { it.id == "ubkv_tuhin_roy" }
        assertNotNull(roy)
        assertEquals("Prof. Tuhin Narayan Roy", roy?.name)
        assertEquals(ExpertCategories.AGRI_ECONOMICS, roy?.category)

        ubkvHods.forEach { hod ->
            assertEquals("", hod.qualification)
            assertEquals(0, hod.yearsExperience)
            assertEquals("", hod.consultationFee)
            assertEquals("", hod.phone)
            assertEquals("", hod.email)
            assertEquals("https://www.ubkv.ac.in/head-of-departments/", hod.officialPortalUrl)
            assertEquals(ExpertVerificationTier.INSTITUTIONAL_DIRECTORY, hod.verificationTier)
            assertFalse(hod.inAppConsultationEnabled)
        }
    }

    @Test
    fun `ExpertProfileSheet displays localized Not available for unverified fields`() {
        val paul = InstitutionalAgriDirectory.starterDirectoryEntries.first { it.id == "ubkv_prodyut_paul" }
        composeRule.setContent {
            KrishakSathiTheme(language = AppLanguage.ENGLISH) {
                ExpertProfileSheet(
                    expert = paul,
                    reviews = emptyList(),
                    relatedArticles = emptyList(),
                    currentLanguage = AppLanguage.ENGLISH,
                    onDismiss = {},
                    onAskQuestion = {},
                    onBookConsultation = {},
                    onStartChat = {},
                    onRequestCallback = {},
                    onViewArticles = {},
                    onSubmitReview = { _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Prof. Prodyut Kumar Paul", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Qualifications").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Official Contact Phone").performScrollTo().assertIsDisplayed()
        assertTrue(ExpertTranslations.getDisplayFee(paul.consultationFee, AppLanguage.ENGLISH) == "Not available")
    }

    @Test
    fun `directory View Full Profile opens profile sheet and search filters Pomology HOD`() {
        composeRule.setContent {
            KrishakSathiTheme(language = AppLanguage.ENGLISH) {
                CanonicalAgriExpertsBody(
                    currentLanguage = AppLanguage.ENGLISH,
                    userId = "farmer_test_u1",
                    farmerName = "Ratan"
                )
            }
        }
        composeRule.waitForIdle()
        // Non-admin user must never see Admin Verify tab
        composeRule.onAllNodesWithTag("expert_tab_admin").assertCountEquals(0)

        composeRule.onNodeWithTag("expert_search_input").performTextInput("Prodyut")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expert_card_ubkv_prodyut_paul").assertIsDisplayed()
        composeRule.onNodeWithTag("expert_view_profile_btn_ubkv_prodyut_paul").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expert_profile_sheet").assertIsDisplayed()
    }

    @Test
    fun `AskExpertQuestionDialog captures crop age and preferred language and persists to Room`() {
        var submitted = false
        composeRule.setContent {
            KrishakSathiTheme(language = AppLanguage.ENGLISH) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AskExpertQuestionDialog(
                        currentLanguage = AppLanguage.ENGLISH,
                        farmerId = "farmer_q_u1",
                        farmerName = "Ratan Das",
                        onDismiss = {},
                        onSubmit = { q ->
                            runBlocking {
                                repository.submitQuestion(q)
                                submitted = true
                            }
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("question_crop_input").performScrollTo().performTextInput("Mango")
        composeRule.onNodeWithTag("question_crop_age_input").performScrollTo().performTextInput("4 years")
        composeRule.onNodeWithTag("question_desc_input").performScrollTo().performTextInput("Flowers dropping after light rain and black spots on young fruits.")
        composeRule.onNodeWithTag("question_lang_bn").performScrollTo().performClick()
        composeRule.onNodeWithTag("question_submit_btn").performClick()
        composeRule.waitForIdle()

        assertTrue(submitted)
        val savedList = runBlocking { repository.getQuestionsForFarmer("farmer_q_u1").first() }
        assertEquals(1, savedList.size)
        assertEquals("Mango", savedList.first().cropName)
        assertTrue(savedList.first().growthStage.contains("4 years"))
        assertEquals("bn", savedList.first().preferredLanguage)
    }

    @Test
    fun `Admin duplicate prevention, record upsert, audit logs, and double-booking conflict protection work cleanly`() = runBlocking {
        try {
            val db = AppDatabase.getInstance(context)
            val dao = db.expertConsultationDao()

            val uniqueReg = "ADM-TEST-${System.currentTimeMillis()}"
            val verifiedExpert = ExpertEntity(
                id = "exp_verified_test_${System.currentTimeMillis()}",
                name = "Dr. Verified Consultant",
                designation = "Agronomy Specialist",
                qualification = "Ph.D. Agronomy",
                category = ExpertCategories.CROP_PRODUCTION,
                yearsExperience = 8,
                registrationId = uniqueReg,
                institution = "State Agri Advisory",
                supportedCrops = "Paddy, Wheat, Potato",
                specializedProblems = "Nutrient management and leaf chlorosis",
                languages = "বাংলা, English",
                districtsServed = "Cooch Behar",
                availabilityStatus = "CONSULTATION_ACTIVE",
                consultationFee = "Free Advisory",
                isVerified = true,
                verificationTier = ExpertVerificationTier.VERIFIED_PLATFORM_EXPERT,
                inAppConsultationEnabled = true
            )

            val insertRes = repository.adminUpsertExpertRecord(verifiedExpert, adminName = "SuperAdmin", isNew = true)
            assertTrue(insertRes.isSuccess)

            // Attempt inserting duplicate registrationId with new ID -> rejected
            val dupAttempt = verifiedExpert.copy(id = "exp_dup_${System.currentTimeMillis()}")
            val dupRes = repository.adminUpsertExpertRecord(dupAttempt, adminName = "SuperAdmin", isNew = true)
            assertTrue(dupRes.isFailure)

            // Book consultation slot and verify second booking in exact same slot is blocked
            val appt1 = ConsultationAppointmentEntity(
                id = "appt_conflict_1_${System.currentTimeMillis()}",
                farmerId = "f_slot_1",
                farmerName = "Farmer One",
                expertId = verifiedExpert.id,
                expertName = verifiedExpert.name,
                expertCategory = verifiedExpert.category,
                cropName = "Aman Paddy",
                problemDescription = "Leaf yellowing check",
                consultationMethod = "CHAT",
                scheduledDate = "2026-11-20",
                scheduledTimeSlot = "10:00 AM - 10:30 AM",
                status = "PENDING"
            )
            assertTrue(repository.bookAppointment(appt1, AppLanguage.ENGLISH).isSuccess)

            val appt2SameSlot = appt1.copy(
                id = "appt_conflict_2_${System.currentTimeMillis()}",
                farmerId = "f_slot_2",
                farmerName = "Farmer Two"
            )
            assertTrue(repository.bookAppointment(appt2SameSlot, AppLanguage.ENGLISH).isFailure)

            val appt3NextSlot = appt2SameSlot.copy(scheduledTimeSlot = "11:00 AM - 11:30 AM")
            assertTrue(repository.bookAppointment(appt3NextSlot, AppLanguage.ENGLISH).isSuccess)

            val logs = dao.getAuditLogs().first()
            assertTrue(logs.any { it.expertId == verifiedExpert.id && it.adminAction == "ADDED" })
        } finally {
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                AppDatabase.getInstance(context).clearAllTables()
            }
        }
    }

    @Test
    fun `Admin user sees Admin Verify tab and Admin Add Expert button while Farmer role does not`() {
        UserSessionManager.saveSession(
            context = context,
            session = UserSession(
                userId = "admin_test_u",
                userName = "Admin Tester",
                email = UserSessionManager.ADMIN_EMAIL,
                phone = "9999999999",
                role = UserSession.ROLE_ADMIN,
                authProvider = UserSession.PROVIDER_GOOGLE,
                approvedRolesCsv = "${AppUserRole.FARMER_CUSTOMER.code},${AppUserRole.ADMINISTRATOR.code}"
            )
        )
        composeRule.setContent {
            KrishakSathiTheme(language = AppLanguage.ENGLISH) {
                CanonicalAgriExpertsBody(
                    currentLanguage = AppLanguage.ENGLISH,
                    userId = "admin_test_u",
                    farmerName = "Admin Tester"
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expert_tab_admin").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_add_expert_btn").assertIsDisplayed()
    }

    @Test
    fun `Smart expert matching matches Pomology and Economics queries and shows AI uncertainty disclaimer`() {
        val seed = InstitutionalAgriDirectory.starterDirectoryEntries
        val contextProvider = FarmerContextProvider(context)
        val fruitMatches = contextProvider.matchExperts(
            experts = seed,
            resolvedCrop = null,
            query = "Mango orchard post harvest fruit drop"
        )
        assertTrue(fruitMatches.any { it.id == "ubkv_prodyut_paul" || it.category == ExpertCategories.FRUIT_SPECIALIST })

        val econMatches = contextProvider.matchExperts(
            experts = seed,
            resolvedCrop = null,
            query = "Crop profit cost market economics"
        )
        assertTrue(econMatches.any { it.id == "ubkv_tuhin_roy" || it.category == ExpertCategories.AGRI_ECONOMICS })

        composeRule.setContent {
            KrishakSathiTheme(language = AppLanguage.ENGLISH) {
                MatchedExpertsSuggestionCard(
                    experts = fruitMatches.take(2),
                    currentLanguage = AppLanguage.ENGLISH,
                    onOpenExperts = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("does not replace professional field diagnosis", substring = true).assertIsDisplayed()
    }
}
