package com.example.ui.connect

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.AppLanguage
import com.example.data.model.AppUserRole
import com.example.data.model.ConnectContextType
import com.example.data.model.PublicPartnerProfile
import com.example.data.remote.ConnectRepository
import com.example.ui.expert.CanonicalAgriExpertsBody
import kotlinx.coroutines.launch

/**
 * Canonical Connect → Agri Experts Tab.
 * Delegates directly to CanonicalAgriExpertsBody so Home → Agricultural Experts
 * and Connect → Agricultural Experts always present the exact same unified system
 * without duplicated directories, dashboards, or stale forms.
 */
@Composable
fun ConnectExpertDeskTab(
    currentUserId: String,
    currentUserName: String,
    currentLanguage: AppLanguage,
    verifiedExperts: List<PublicPartnerProfile>,
    connectRepo: ConnectRepository,
    onOpenPartnerProfile: (PublicPartnerProfile) -> Unit,
    onOpenChatThread: (String) -> Unit,
    onOpenPartnerRegistration: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    CanonicalAgriExpertsBody(
        currentLanguage = currentLanguage,
        userId = currentUserId,
        farmerName = currentUserName,
        onOpenPartnerRegistration = onOpenPartnerRegistration,
        onOpenConnectPartnerChat = { expertEntity ->
            val partnerUid = expertEntity.id.removePrefix("partner_")
            val matchedPartner = verifiedExperts.firstOrNull { it.userId == partnerUid }
            if (partnerUid.isNotBlank() && partnerUid != currentUserId) {
                scope.launch {
                    connectRepo.startOrGetConversation(
                        otherUserId = partnerUid,
                        otherUserName = matchedPartner?.businessName ?: expertEntity.name,
                        otherUserRoleLabel = AppUserRole.AGRICULTURAL_EXPERT.getLabel(currentLanguage),
                        myName = currentUserName,
                        myRoleLabel = "Farmer",
                        contextType = ConnectContextType.EXPERT_CONSULTATION,
                        contextId = partnerUid,
                        contextTitle = expertEntity.specializedProblems.ifBlank { "Crop Advisory" }
                    ).onSuccess(onOpenChatThread).onFailure {
                        Toast.makeText(context, it.message ?: "Sign in required", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    )
}
