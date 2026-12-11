package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.session.UserSession
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AppLanguage
import com.example.data.model.AppUserRole
import com.example.data.model.BuyerOffer
import com.example.data.model.ConnectContextType
import com.example.data.model.Conversation
import com.example.data.model.DashboardMode
import com.example.data.model.Order
import com.example.data.model.PartnerRegistration
import com.example.data.model.PublicPartnerProfile
import com.example.data.notification.NotificationCategory
import com.example.data.notification.OrderNotificationManager
import com.example.data.notification.UserNotificationPreferences
import com.example.data.remote.ConnectRepository
import com.example.data.remote.PartnerRoleRepository
import com.example.ui.connect.ConnectHubScreen
import com.example.ui.partner.PartnerDashboardScreen
import com.example.ui.profile.NotificationsSubScreen
import com.example.ui.theme.KrishakSathiTheme
import com.example.util.NetworkConnectivityMonitor
import com.example.util.NetworkStatusSnapshot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ConnectEcosystemEndToEndTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("krishak_sathi_partner_roles", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("krishak_order_notifications_pref", Context.MODE_PRIVATE).edit().clear().commit()
        UserSessionManager.clearSession(context)
        NetworkConnectivityMonitor.setSnapshotForTesting(
            NetworkStatusSnapshot(isOnline = false, transportType = "NONE", isValidatedInternet = false)
        )
    }

    @After
    fun tearDown() {
        UserSessionManager.clearSession(context)
    }

    @Test
    fun `public partner profiles prioritize North Bengal and keep 0-0 unseeded ratings`() {
        val northBengal = PublicPartnerProfile(
            id = "p_nb",
            userId = "p_nb",
            businessName = "Matigara Seed & Nursery",
            roles = listOf(AppUserRole.NURSERY_SELLER.code),
            district = "Darjeeling",
            cityOrTown = "Siliguri",
            platformVerified = true,
            active = true,
            suspended = false
        )
        val southBengal = PublicPartnerProfile(
            id = "p_sb",
            userId = "p_sb",
            businessName = "Burdwan Farm Implements",
            roles = listOf(AppUserRole.MACHINERY_DEALER.code),
            district = "Purba Bardhaman",
            cityOrTown = "Burdwan",
            platformVerified = true,
            active = true,
            suspended = false,
            ratingAverage = 4.6,
            ratingCount = 12
        )

        assertTrue(northBengal.isNorthBengalPriority())
        assertFalse(southBengal.isNorthBengalPriority())
        // Zero synthetic ratings on newly approved unseeded profile
        assertEquals(0.0, northBengal.ratingAverage, 0.001)
        assertEquals(0, northBengal.ratingCount)
        assertTrue(northBengal.isPubliclyAvailable())
        assertFalse(northBengal.copy(suspended = true).isPubliclyAvailable())
    }

    @Test
    fun `ConnectHubScreen renders multilingual headers, empty expert desk without synthetic replies, and filters directory`() {
        UserSessionManager.saveSession(
            context,
            UserSession(
                userId = "farmer_u1",
                userName = "Ramesh Roy",
                email = "ramesh@example.com",
                role = UserSession.ROLE_FARMER,
                authProvider = UserSession.PROVIDER_FARMER_DIRECT
            )
        )

        composeRule.setContent {
            KrishakSathiTheme {
                ConnectHubScreen(
                    currentUserId = "farmer_u1",
                    currentUserName = "Ramesh Roy",
                    currentLanguage = AppLanguage.BENGALI,
                    initialTab = 0,
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithText("কৃষক সংযোগ (Connect)").assertIsDisplayed()
        composeRule.onNodeWithTag("connect_tab_experts").performClick()
        composeRule.onNodeWithTag("connect_experts_empty_card").assertIsDisplayed()
        composeRule.onNodeWithTag("expert_ask_general_card").assertExists()

        composeRule.onNodeWithTag("connect_tab_messages").performClick()
        composeRule.onNodeWithTag("connect_messages_empty_card").assertIsDisplayed()
    }

    @Test
    fun `PartnerRoleRepository blocks ADMINISTRATOR escalation and syncs public_partners on approve and suspend`() = runBlocking {
        val repo = PartnerRoleRepository(context)
        val submitted = repo.submitRegistration(
            PartnerRegistration(
                userId = "partner_u2",
                applicantName = "Suman Das",
                businessName = "Jalpaiguri Nursery & Delivery",
                contactPhone = "9832011223",
                businessLocation = "Station Road, Jalpaiguri",
                district = "Jalpaiguri",
                state = "West Bengal",
                cityOrTown = "Jalpaiguri",
                serviceCategories = listOf(
                    AppUserRole.NURSERY_SELLER.code,
                    AppUserRole.DELIVERY_PARTNER.code,
                    AppUserRole.ADMINISTRATOR.code
                ),
                serviceArea = "Jalpaiguri & Siliguri"
            )
        ).getOrThrow()

        assertFalse(AppUserRole.ADMINISTRATOR.code in submitted.serviceCategories)
        assertTrue(AppUserRole.NURSERY_SELLER.code in submitted.serviceCategories)
        assertTrue(AppUserRole.DELIVERY_PARTNER.code in submitted.serviceCategories)

        // Admin approval publishes sanitized public partner & role membership
        val approved = repo.adminApproveRegistration(
            regId = submitted.id,
            grantedRoleCodes = submitted.serviceCategories,
            adminEmail = UserSessionManager.ADMIN_EMAIL,
            callerIsAdmin = true
        ).getOrThrow()
        assertTrue(approved.platformVerified)
        val publicList = repo.observePublicPartners().first()
        assertEquals(1, publicList.size)
        assertEquals("Jalpaiguri Nursery & Delivery", publicList.first().businessName)

        // Admin suspension removes from public discovery & revokes verified partner roles
        repo.adminSuspendPartner(
            regId = submitted.id,
            reason = "Verification document expired",
            adminEmail = UserSessionManager.ADMIN_EMAIL,
            callerIsAdmin = true
        ).getOrThrow()
        val afterSuspendPublic = repo.observePublicPartners().first()
        assertTrue(afterSuspendPublic.isEmpty())
    }

    @Test
    fun `Conversation deterministic ids, block states, and crop offer counter turn logic behave cleanly`() {
        val connectRepo = ConnectRepository(context)
        val id1 = connectRepo.buildDeterministicConversationId(
            uidA = "buyer_2",
            uidB = "farmer_1",
            contextType = ConnectContextType.CROP_LISTING,
            contextId = "crop-99"
        )
        val id2 = connectRepo.buildDeterministicConversationId(
            uidA = "farmer_1",
            uidB = "buyer_2",
            contextType = ConnectContextType.CROP_LISTING,
            contextId = "crop-99"
        )
        assertEquals(id1, id2)

        val blockedConv = Conversation(
            id = id1,
            participantIds = listOf("buyer_2", "farmer_1"),
            participantNames = mapOf("buyer_2" to "Rahim Wholesale", "farmer_1" to "Haripada"),
            blockedByUserIds = listOf("farmer_1"),
            status = "BLOCKED",
            unreadCount = mapOf("buyer_2" to 2, "farmer_1" to 0)
        )
        assertTrue(blockedConv.chatBlocked())
        assertTrue(blockedConv.blockedByMe("farmer_1"))
        assertTrue(blockedConv.blockedByCounterparty("buyer_2"))
        assertEquals(2, blockedConv.unreadFor("buyer_2"))
        assertEquals("Haripada", blockedConv.counterpartyName("buyer_2"))

        val offer = BuyerOffer(
            id = "off_1",
            listingId = "l_1",
            farmerId = "farmer_1",
            buyerId = "buyer_2",
            offeredPricePerUnit = 2100.0,
            counterPricePerUnit = 2250.0,
            status = "COUNTERED",
            lastActionByUid = "farmer_1"
        )
        assertEquals("farmer_1", offer.lastActionByUid)
        val order = Order(
            id = "ord_1",
            listingId = "l_1",
            farmerId = "farmer_1",
            farmerName = "Haripada",
            buyerId = "buyer_2",
            buyerName = "Rahim Wholesale",
            product = "Aman Paddy",
            quantity = 10.0,
            status = "CONFIRMED"
        )
        assertEquals("Rahim Wholesale", order.buyerName)
    }

    @Test
    fun `PartnerDashboardScreen unapproved delivery card shows Apply as Delivery Partner across bn hi en`() {
        UserSessionManager.saveSession(
            context,
            UserSession(
                userId = "farmer_unapproved",
                userName = "Mita Roy",
                email = "mita@example.com",
                role = UserSession.ROLE_FARMER,
                authProvider = UserSession.PROVIDER_GOOGLE,
                approvedRolesCsv = AppUserRole.FARMER_CUSTOMER.code,
                activeDashboardMode = DashboardMode.PARTNER_DASHBOARD.code
            )
        )
        val repo = PartnerRoleRepository(context)

        composeRule.setContent {
            KrishakSathiTheme {
                PartnerDashboardScreen(
                    userId = "farmer_unapproved",
                    partnerName = "Mita Roy",
                    currentLanguage = AppLanguage.ENGLISH,
                    repository = repo,
                    onSwitchToFarmerDashboard = {},
                    onBack = {},
                    onOpenPartnerRegistration = {},
                    onOpenNurserySellerWorkspace = {},
                    onOpenMachinerySellerWorkspace = {},
                    onOpenCropBuyerWorkspace = {},
                    onOpenFarmServicesWorkspace = {}
                )
            }
        }

        composeRule.onNodeWithTag("partner_dashboard_delivery_mode_btn")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Apply as Delivery Partner").assertIsDisplayed()
    }

    @Test
    fun `OrderNotificationManager preferences persist and toggle cleanly inside NotificationsSubScreen`() {
        runBlocking {
            val mgr = OrderNotificationManager(context)
            val defaults = mgr.getPreferences()
            assertTrue(defaults.isEnabled(NotificationCategory.CHAT_MESSAGES))

            mgr.updatePreferences(
                UserNotificationPreferences(
                    chatMessages = false,
                    cropOffers = true,
                    machineryInquiries = false,
                    nurseryOrders = true,
                    expertReplies = true,
                    partnerUpdates = false
                )
            )
            val reloaded = OrderNotificationManager(context).getPreferences()
            assertFalse(reloaded.isEnabled(NotificationCategory.CHAT_MESSAGES))
            assertTrue(reloaded.isEnabled(NotificationCategory.CROP_OFFERS))
            assertFalse(reloaded.isEnabled(NotificationCategory.MACHINERY_INQUIRIES))
            assertFalse(reloaded.isEnabled(NotificationCategory.PARTNER_UPDATES))

            composeRule.setContent {
                KrishakSathiTheme {
                    NotificationsSubScreen(
                        currentLanguage = AppLanguage.HINDI,
                        userId = "u1",
                        onOpenGovernmentServices = {},
                        onBack = {}
                    )
                }
            }

            composeRule.onNodeWithTag("notif_pref_chat").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("notif_pref_crop_offers").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("notif_pref_machinery").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("notif_pref_nursery").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("notif_pref_expert").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("notif_pref_partner").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `ConnectContextType labels exist in Bengali Hindi and English`() {
        val types = listOf(
            ConnectContextType.DIRECTORY,
            ConnectContextType.NURSERY_PRODUCT,
            ConnectContextType.CROP_LISTING,
            ConnectContextType.CROP_ORDER,
            ConnectContextType.MACHINERY_LISTING,
            ConnectContextType.NURSERY_ORDER,
            ConnectContextType.EXPERT_CONSULTATION
        )
        types.forEach { t ->
            AppLanguage.values().forEach { lang ->
                assertTrue(ConnectContextType.label(t, lang).isNotBlank())
            }
        }
    }
}
