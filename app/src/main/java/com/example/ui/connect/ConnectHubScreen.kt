package com.example.ui.connect

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AppLanguage
import com.example.data.model.AppUserRole
import com.example.data.model.ConnectContextType
import com.example.data.model.Conversation
import com.example.data.model.PublicPartnerProfile
import com.example.data.remote.ConnectRepository
import com.example.data.remote.PartnerRoleRepository
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenPrimaryBg
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.royalOutlinedTextFieldColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectHubScreen(
    currentUserId: String,
    currentUserName: String,
    currentLanguage: AppLanguage,
    initialTab: Int = 0,
    initialPartnerId: String? = null,
    initialConversationId: String? = null,
    partnerRepo: PartnerRoleRepository? = null,
    connectRepoOverride: ConnectRepository? = null,
    onOpenPartnerRegistration: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val partnerRepository = remember(partnerRepo) { partnerRepo ?: PartnerRoleRepository(context) }
    val connectRepository = remember(connectRepoOverride) { connectRepoOverride ?: ConnectRepository(context) }

    val allPartners by partnerRepository.observePublicPartners().collectAsState(initial = emptyList())
    val conversations by connectRepository.observeUserConversations(currentUserId).collectAsState(initial = emptyList())

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var activePartnerProfile by remember { mutableStateOf<PublicPartnerProfile?>(null) }
    var activeConversationId by remember(initialConversationId) { mutableStateOf(initialConversationId) }

    var searchQuery by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf<AppUserRole?>(null) }
    var northBengalOnly by remember { mutableStateOf(false) }
    var verifiedOnly by remember { mutableStateOf(true) }
    var minFourStars by remember { mutableStateOf(false) }

    LaunchedEffect(initialPartnerId, allPartners) {
        if (!initialPartnerId.isNullOrBlank() && activePartnerProfile == null) {
            allPartners.firstOrNull { it.userId == initialPartnerId }?.let { activePartnerProfile = it }
        }
    }

    if (activeConversationId != null) {
        ChatThreadScreen(
            conversationId = activeConversationId!!,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            currentLanguage = currentLanguage,
            repository = connectRepository,
            onBack = { activeConversationId = null }
        )
        return
    }

    if (activePartnerProfile != null) {
        PartnerPublicProfileScreen(
            partner = activePartnerProfile!!,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            currentLanguage = currentLanguage,
            connectRepo = connectRepository,
            onOpenChatThread = { convId ->
                activePartnerProfile = null
                activeConversationId = convId
                selectedTab = 1
            },
            onBack = { activePartnerProfile = null }
        )
        return
    }

    BackHandler { onBack() }

    val totalUnread = remember(conversations, currentUserId) {
        conversations.sumOf { it.unreadFor(currentUserId) }
    }
    val verifiedExperts = remember(allPartners) {
        allPartners.filter { it.isPubliclyAvailable() && AppUserRole.AGRICULTURAL_EXPERT in it.resolvedPartnerRoles() }
    }

    val filteredPartners = remember(
        allPartners,
        searchQuery,
        roleFilter,
        northBengalOnly,
        verifiedOnly,
        minFourStars
    ) {
        val q = searchQuery.trim().lowercase()
        allPartners.filter { partner ->
            if (partner.suspended || !partner.active) return@filter false
            if (verifiedOnly && !partner.isVerifiedPartnerBadgeVisible()) return@filter false
            if (northBengalOnly && !partner.isNorthBengalPriority()) return@filter false
            if (minFourStars && partner.ratingAverage < 4.0) return@filter false
            if (roleFilter != null && roleFilter !in partner.resolvedPartnerRoles()) return@filter false
            if (q.isNotBlank()) {
                val hay = "${partner.businessName} ${partner.district} ${partner.cityOrTown} ${partner.pinCode} ${partner.serviceArea} ${partner.expertiseSummary}".lowercase()
                if (!hay.contains(q)) return@filter false
            }
            true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = RoyalGreenPrimaryBg,
        topBar = {
            Surface(color = RoyalGreenSecondaryBg, border = BorderStroke(1.dp, RoyalBorder)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(48.dp).testTag("connect_hub_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                            Text(
                                text = when (currentLanguage) {
                                    AppLanguage.BENGALI -> "কৃষক সংযোগ (Connect)"
                                    AppLanguage.HINDI -> "कृषक कनेक्ट (Connect)"
                                    AppLanguage.ENGLISH -> "KRISHAK Connect"
                                },
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                            Text(
                                text = when (currentLanguage) {
                                    AppLanguage.BENGALI -> "এক অ্যাপ • প্রতিটি কৃষক ও কৃষি সেবা"
                                    AppLanguage.HINDI -> "एक ऐप • हर किसान और हर कृषि सेवा"
                                    AppLanguage.ENGLISH -> "One App. Every Farmer. Every Service."
                                },
                                color = RoyalSoftGold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = RoyalGreenSecondaryBg,
                        contentColor = RoyalGold
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            modifier = Modifier.testTag("connect_tab_directory"),
                            text = {
                                Text(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "ডিরেক্টরি"
                                        AppLanguage.HINDI -> "डायरेक्टरी"
                                        AppLanguage.ENGLISH -> "Directory"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            modifier = Modifier.testTag("connect_tab_messages"),
                            text = {
                                val badge = if (totalUnread > 0) " ($totalUnread)" else ""
                                Text(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "বার্তা$badge"
                                        AppLanguage.HINDI -> "संदेश$badge"
                                        AppLanguage.ENGLISH -> "Messages$badge"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            modifier = Modifier.testTag("connect_tab_experts"),
                            text = {
                                Text(
                                    when (currentLanguage) {
                                        AppLanguage.BENGALI -> "কৃষি বিশেষজ্ঞ"
                                        AppLanguage.HINDI -> "कृषि विशेषज्ञ"
                                        AppLanguage.ENGLISH -> "Agri Experts"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (selectedTab) {
                0 -> ConnectDirectoryTab(
                    partners = filteredPartners,
                    currentUserId = currentUserId,
                    currentUserName = currentUserName,
                    currentLanguage = currentLanguage,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    roleFilter = roleFilter,
                    onRoleFilterChange = { roleFilter = it },
                    northBengalOnly = northBengalOnly,
                    onToggleNorthBengal = { northBengalOnly = !northBengalOnly },
                    verifiedOnly = verifiedOnly,
                    onToggleVerified = { verifiedOnly = !verifiedOnly },
                    minFourStars = minFourStars,
                    onToggleMinStars = { minFourStars = !minFourStars },
                    onOpenProfile = { activePartnerProfile = it },
                    onStartChat = { partner ->
                        scope.launch {
                            val session = UserSessionManager.getSession(context)
                            connectRepository.startOrGetConversation(
                                otherUserId = partner.userId,
                                otherUserName = partner.businessName,
                                otherUserRoleLabel = partner.resolvedPartnerRoles().firstOrNull()?.getLabel(currentLanguage) ?: "Partner",
                                myName = currentUserName,
                                myRoleLabel = session?.role ?: "Farmer",
                                contextType = ConnectContextType.DIRECTORY,
                                contextId = partner.userId,
                                contextTitle = partner.businessName
                            ).onSuccess { convId ->
                                activeConversationId = convId
                            }.onFailure {
                                Toast.makeText(context, it.message ?: "Sign in required", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onOpenPartnerRegistration = onOpenPartnerRegistration
                )
                1 -> ConnectMessagesTab(
                    conversations = conversations,
                    currentUserId = currentUserId,
                    currentLanguage = currentLanguage,
                    onOpenConversation = { activeConversationId = it }
                )
                else -> ConnectExpertDeskTab(
                    currentUserId = currentUserId,
                    currentUserName = currentUserName,
                    currentLanguage = currentLanguage,
                    verifiedExperts = verifiedExperts,
                    connectRepo = connectRepository,
                    onOpenPartnerProfile = { activePartnerProfile = it },
                    onOpenChatThread = { convId -> activeConversationId = convId },
                    onOpenPartnerRegistration = onOpenPartnerRegistration
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConnectDirectoryTab(
    partners: List<PublicPartnerProfile>,
    currentUserId: String,
    currentUserName: String,
    currentLanguage: AppLanguage,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    roleFilter: AppUserRole?,
    onRoleFilterChange: (AppUserRole?) -> Unit,
    northBengalOnly: Boolean,
    onToggleNorthBengal: () -> Unit,
    verifiedOnly: Boolean,
    onToggleVerified: () -> Unit,
    minFourStars: Boolean,
    onToggleMinStars: () -> Unit,
    onOpenProfile: (PublicPartnerProfile) -> Unit,
    onStartChat: (PublicPartnerProfile) -> Unit,
    onOpenPartnerRegistration: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RoyalSoftGold) },
                placeholder = {
                    Text(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "শিলিগুড়ি, জেলা, পিন বা ব্যবসার নাম খুঁজুন..."
                            AppLanguage.HINDI -> "सिलीगुड़ी, जिला, पिन या व्यवसाय खोजें..."
                            AppLanguage.ENGLISH -> "Search Siliguri, district, PIN or business..."
                        },
                        color = RoyalTextSecondary,
                        fontSize = 13.sp
                    )
                },
                singleLine = true,
                colors = royalOutlinedTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("connect_directory_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = northBengalOnly,
                    onClick = onToggleNorthBengal,
                    label = {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "শিলিগুড়ি ও উত্তরবঙ্গ"
                                AppLanguage.HINDI -> "सिलीगुड़ी व उत्तर बंगाल"
                                AppLanguage.ENGLISH -> "Siliguri & North Bengal"
                            },
                            fontSize = 11.5.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGreenEmerald,
                        selectedLabelColor = RoyalSoftGold
                    ),
                    modifier = Modifier.testTag("connect_filter_north_bengal")
                )
                FilterChip(
                    selected = verifiedOnly,
                    onClick = onToggleVerified,
                    label = { Text("Verified", fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGreenEmerald,
                        selectedLabelColor = RoyalSoftGold
                    )
                )
                FilterChip(
                    selected = minFourStars,
                    onClick = onToggleMinStars,
                    label = { Text("4★+", fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGreenEmerald,
                        selectedLabelColor = RoyalSoftGold
                    )
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = roleFilter == null,
                    onClick = { onRoleFilterChange(null) },
                    label = { Text("All Roles", fontSize = 11.sp) }
                )
                AppUserRole.partnerRegistrationChoices.forEach { role ->
                    FilterChip(
                        selected = roleFilter == role,
                        onClick = { onRoleFilterChange(if (roleFilter == role) null else role) },
                        label = { Text(role.getLabel(currentLanguage), fontSize = 11.sp) },
                        modifier = Modifier.testTag("connect_role_chip_${role.code}")
                    )
                }
            }
        }

        if (partners.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                    border = BorderStroke(1.dp, RoyalBorder),
                    modifier = Modifier.fillMaxWidth().testTag("connect_directory_empty_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "এই ফিল্টারে এখনও কোনো অনুমোদিত পার্টনার পাওয়া যায়নি।"
                                AppLanguage.HINDI -> "इस फ़िल्टर में अभी कोई स्वीकृत पार्टनर नहीं मिला।"
                                AppLanguage.ENGLISH -> "No verified partners match these filters yet."
                            },
                            color = RoyalTextPrimary,
                            fontSize = 13.5.sp
                        )
                        OutlinedButton(
                            onClick = onOpenPartnerRegistration,
                            border = BorderStroke(1.dp, RoyalGold),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Become a Partner", color = RoyalSoftGold, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(partners, key = { it.userId }) { partner ->
                PartnerDirectoryCard(
                    partner = partner,
                    currentUserId = currentUserId,
                    currentLanguage = currentLanguage,
                    onOpenProfile = { onOpenProfile(partner) },
                    onStartChat = { onStartChat(partner) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartnerDirectoryCard(
    partner: PublicPartnerProfile,
    currentUserId: String,
    currentLanguage: AppLanguage,
    onOpenProfile: () -> Unit,
    onStartChat: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
        border = BorderStroke(1.dp, if (partner.isNorthBengalPriority()) RoyalGold.copy(alpha = 0.6f) else RoyalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenProfile() }
            .testTag("connect_partner_card_${partner.userId}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = partner.businessName,
                    color = RoyalTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (partner.isVerifiedPartnerBadgeVisible()) {
                    Icon(Icons.Default.Verified, contentDescription = "Verified Partner", tint = RoyalGold, modifier = Modifier.size(18.dp))
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (partner.isNorthBengalPriority()) {
                    Surface(color = RoyalGreenEmerald, shape = RoundedCornerShape(6.dp)) {
                        Text("North Bengal Priority", color = RoyalSoftGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                partner.resolvedPartnerRoles().forEach { role ->
                    Surface(color = RoyalGreenSecondaryBg, border = BorderStroke(1.dp, RoyalBorder), shape = RoundedCornerShape(6.dp)) {
                        Text(role.getLabel(currentLanguage), color = RoyalTextPrimary, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = RoyalSoftGold, modifier = Modifier.size(14.dp))
                val loc = listOf(partner.cityOrTown, partner.district, partner.pinCode).filter { it.isNotBlank() }.joinToString(", ")
                Text(text = loc.ifBlank { partner.serviceArea }, color = RoyalTextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (partner.ratingCount > 0) "★ ${"%.1f".format(partner.ratingAverage)} (${partner.ratingCount})" else "0 reviews",
                    color = RoyalSoftGold,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenProfile, border = BorderStroke(1.dp, RoyalBorder), modifier = Modifier.heightIn(min = 44.dp)) {
                        Text("Details", color = RoyalSoftGold, fontSize = 12.sp)
                    }
                    if (partner.userId != currentUserId) {
                        Button(
                            onClick = onStartChat,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Chat", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectMessagesTab(
    conversations: List<Conversation>,
    currentUserId: String,
    currentLanguage: AppLanguage,
    onOpenConversation: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (conversations.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                    border = BorderStroke(1.dp, RoyalBorder),
                    modifier = Modifier.fillMaxWidth().testTag("connect_messages_empty_card")
                ) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "এখনও কোনো চ্যাট বার্তা নেই। ডিরেক্টরি বা মার্কেটপ্লেস থেকে যেকোনো পার্টনারের সাথে চ্যাট শুরু করুন।"
                            AppLanguage.HINDI -> "अभी कोई संदेश नहीं है। डायरेक्टरी या मार्केटप्लेस से किसी भी पार्टनर के साथ चैट शुरू करें।"
                            AppLanguage.ENGLISH -> "No conversations yet. Start a chat from Partner Directory, Nursery, Crop Market, or Machinery."
                        },
                        color = RoyalTextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(conversations, key = { it.id }) { conv ->
                val unread = conv.unreadFor(currentUserId)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                    border = BorderStroke(1.dp, if (unread > 0) RoyalGold else RoyalBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenConversation(conv.id) }
                        .testTag("connect_conversation_card_${conv.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = conv.counterpartyName(currentUserId),
                                color = RoyalTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(color = RoyalGreenSecondaryBg, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = ConnectContextType.label(conv.contextType, currentLanguage),
                                    color = RoyalSoftGold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (conv.contextTitle.isNotBlank()) {
                            Text(conv.contextTitle, color = RoyalSoftGold, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = conv.lastMessageText.ifBlank { "Tap to open conversation" },
                                color = RoyalTextSecondary,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (unread > 0) {
                                Surface(color = RoyalGold, shape = RoundedCornerShape(10.dp)) {
                                    Text("$unread", color = RoyalGreenSecondaryBg, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
