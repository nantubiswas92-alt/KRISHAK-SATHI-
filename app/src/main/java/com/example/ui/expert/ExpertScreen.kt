package com.example.ui.expert

import androidx.compose.runtime.Composable
import com.example.data.model.AiExpertReferralDraft
import com.example.data.model.AppLanguage

@Composable
fun ExpertScreen(
    currentLanguage: AppLanguage,
    userId: String,
    farmerName: String,
    onBack: () -> Unit,
    onOpenAdminConfig: () -> Unit = {},
    onOpenPartnerRegistration: () -> Unit = {},
    initialReferralDraft: AiExpertReferralDraft? = null,
    onConsumeReferralDraft: () -> Unit = {}
) {
    AgricultureExpertsScreen(
        currentLanguage = currentLanguage,
        userId = userId,
        farmerName = farmerName,
        onBack = onBack,
        onOpenAdminConfig = onOpenAdminConfig,
        onOpenPartnerRegistration = onOpenPartnerRegistration,
        initialReferralDraft = initialReferralDraft,
        onConsumeReferralDraft = onConsumeReferralDraft
    )
}
