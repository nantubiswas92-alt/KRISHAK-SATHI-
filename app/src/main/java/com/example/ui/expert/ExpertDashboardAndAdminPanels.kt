package com.example.ui.expert

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datasource.ExpertTranslations
import com.example.data.local.entity.ConsultationAppointmentEntity
import com.example.data.local.entity.ExpertArticleEntity
import com.example.data.local.entity.ExpertAuditLogEntity
import com.example.data.local.entity.ExpertCallbackRequestEntity
import com.example.data.local.entity.ExpertCategories
import com.example.data.local.entity.ExpertEntity
import com.example.data.local.entity.ExpertQuestionEntity
import com.example.data.local.entity.ExpertVerificationTier
import com.example.data.model.AppLanguage
import com.example.data.model.ExpertAdviceSafetyHelper
import com.example.ui.theme.EarthCardBorder
import com.example.ui.theme.EarthInkPrimary
import com.example.ui.theme.EarthInkSecondary
import com.example.ui.theme.EarthSurfaceWhite
import com.example.ui.theme.EarthTrustBadgeBg
import com.example.ui.theme.EarthTrustBadgeText
import com.example.ui.theme.EarthWarnInk
import com.example.ui.theme.EarthWarnSurface
import com.example.ui.theme.LivingEarthChampagneGold
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary
import java.util.UUID

/**
 * Phase 13: Role-Gated Expert Dashboard for verified Agricultural Experts & Admins.
 * Displays farmer questions, appointments (accept/decline/notes), callback queue, and article publishing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpertDashboardTab(
    currentLanguage: AppLanguage,
    expertUserId: String,
    expertDisplayName: String,
    questions: List<ExpertQuestionEntity>,
    appointments: List<ConsultationAppointmentEntity>,
    callbacks: List<ExpertCallbackRequestEntity>,
    onAnswerQuestion: (questionId: String, reply: String, notes: String, followUpDate: String) -> Unit,
    onUpdateAppointment: (apptId: String, status: String, notes: String, followUpDate: String) -> Unit,
    onUpdateCallbackStatus: (callbackId: String, status: String) -> Unit,
    onPublishArticle: (ExpertArticleEntity) -> Unit
) {
    var activeQuestionTarget by remember { mutableStateOf<ExpertQuestionEntity?>(null) }
    var showPublishArticleDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("expert_dashboard_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                border = BorderStroke(1.dp, LivingEarthChampagneGold)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "কৃষি বিশেষজ্ঞ ড্যাশবোর্ড"
                            AppLanguage.HINDI -> "कृषि विशेषज्ञ डैशबोर्ड"
                            AppLanguage.ENGLISH -> "Agricultural Expert Dashboard"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = LivingEarthChampagneGold
                    )
                    Text(
                        text = ExpertAdviceSafetyHelper.getSafetyReminder(currentLanguage),
                        fontSize = 11.5.sp,
                        color = RoyalTextSecondary,
                        lineHeight = 17.sp
                    )
                    Button(
                        onClick = { showPublishArticleDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("expert_dash_publish_article_btn")
                    ) {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "+ কৃষক শিক্ষা গাইড প্রকাশ করুন"
                                AppLanguage.HINDI -> "+ किसान शिक्षा गाइड प्रकाशित करें"
                                AppLanguage.ENGLISH -> "+ Publish Farmer Education Guide"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Open & Recent Farmer Questions
        item {
            Text(
                text = when (currentLanguage) {
                    AppLanguage.BENGALI -> "কৃষকদের প্রশ্ন (${questions.size})"
                    AppLanguage.HINDI -> "किसानों के प्रश्न (${questions.size})"
                    AppLanguage.ENGLISH -> "Farmer Questions (${questions.size})"
                },
                fontWeight = FontWeight.Bold,
                color = RoyalSoftGold,
                fontSize = 14.sp
            )
        }
        if (questions.isEmpty()) {
            item {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "এখনো কোনো প্রশ্ন জমা হয়নি।"
                        AppLanguage.HINDI -> "अभी कोई प्रश्न प्राप्त नहीं हुआ है।"
                        AppLanguage.ENGLISH -> "No farmer questions queued yet."
                    },
                    color = RoyalTextSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            items(questions, key = { "q_${it.id}" }) { q ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                    border = BorderStroke(1.dp, EarthCardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("expert_dash_q_${q.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${q.cropName} (${ExpertCategories.findDisplayName(q.problemCategory, currentLanguage)})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = EarthInkPrimary
                            )
                            Surface(
                                color = if (q.status == "ANSWERED") EarthTrustBadgeBg else EarthWarnSurface,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    ExpertTranslations.getQuestionStatusLabel(q.status, currentLanguage),
                                    color = if (q.status == "ANSWERED") EarthTrustBadgeText else EarthWarnInk,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${q.farmerName} • ${q.district.ifBlank { q.state }} • Stage: ${q.growthStage}",
                            fontSize = 11.5.sp,
                            color = EarthInkSecondary
                        )
                        Text(q.description, fontSize = 12.5.sp, color = EarthInkPrimary)
                        if (q.photoUri.isNotBlank()) {
                            Text("📷 Photo attached: ${q.photoUri.take(40)}", fontSize = 11.sp, color = RoyalGreenEmerald)
                        }
                        if (q.expertReply.isNotBlank()) {
                            Surface(color = EarthTrustBadgeBg, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "Reply: ${q.expertReply}",
                                    fontSize = 12.sp,
                                    color = EarthTrustBadgeText,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        Button(
                            onClick = { activeQuestionTarget = q },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("expert_dash_reply_btn_${q.id}")
                        ) {
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "উত্তর / পরামর্শ লিখুন"
                                    AppLanguage.HINDI -> "उत्तर / सलाह लिखें"
                                    AppLanguage.ENGLISH -> "Reply & Add Consultation Notes"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Appointments Queue
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when (currentLanguage) {
                    AppLanguage.BENGALI -> "বুকিং অনুরোধ ও ফলো-আপ (${appointments.size})"
                    AppLanguage.HINDI -> "अपॉइंटमेंट अनुरोध (${appointments.size})"
                    AppLanguage.ENGLISH -> "Consultation Appointments (${appointments.size})"
                },
                fontWeight = FontWeight.Bold,
                color = RoyalSoftGold,
                fontSize = 14.sp
            )
        }
        items(appointments, key = { "appt_${it.id}" }) { appt ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                border = BorderStroke(1.dp, EarthCardBorder),
                modifier = Modifier.fillMaxWidth().testTag("expert_dash_appt_${appt.id}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${appt.farmerName} • ${appt.cropName}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = EarthInkPrimary)
                    Text("${appt.scheduledDate} | ${appt.scheduledTimeSlot} | ${appt.status}", fontSize = 11.5.sp, color = RoyalGreenEmerald)
                    Text(appt.problemDescription, fontSize = 12.sp, color = EarthInkSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (appt.status == "PENDING") {
                            Button(
                                onClick = { onUpdateAppointment(appt.id, "CONFIRMED", "Accepted by expert", "") },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Accept", fontSize = 11.5.sp) }
                            OutlinedButton(
                                onClick = { onUpdateAppointment(appt.id, "REJECTED", "Declined due to schedule", "") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Decline", fontSize = 11.5.sp, color = Color(0xFFB91C1C)) }
                        } else if (appt.status == "CONFIRMED") {
                            Button(
                                onClick = { onUpdateAppointment(appt.id, "COMPLETED", "Consultation completed with IPM & label guidance.", "7 days") },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Mark Completed", fontSize = 11.5.sp) }
                        }
                    }
                }
            }
        }

        // Callbacks Queue
        if (callbacks.isNotEmpty()) {
            item {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "কলব্যাক অনুরোধ (${callbacks.size})"
                        AppLanguage.HINDI -> "कॉलबैक अनुरोध (${callbacks.size})"
                        AppLanguage.ENGLISH -> "Callback Requests (${callbacks.size})"
                    },
                    fontWeight = FontWeight.Bold,
                    color = RoyalSoftGold,
                    fontSize = 14.sp
                )
            }
            items(callbacks, key = { "cb_${it.id}" }) { cb ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                    border = BorderStroke(1.dp, EarthCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("${cb.farmerName} (${cb.farmerPhone})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EarthInkPrimary)
                        Text("${cb.cropTopic} • ${cb.preferredTimeWindow} • ${cb.status}", fontSize = 11.5.sp, color = EarthInkSecondary)
                        if (cb.status == "REQUESTED") {
                            OutlinedButton(
                                onClick = { onUpdateCallbackStatus(cb.id, "SCHEDULED") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Mark Scheduled", fontSize = 11.5.sp) }
                        }
                    }
                }
            }
        }
    }

    activeQuestionTarget?.let { target ->
        var replyText by remember { mutableStateOf(target.expertReply) }
        var notesText by remember { mutableStateOf(target.expertNotes) }
        var followUpDate by remember { mutableStateOf(target.followUpDate) }
        val auditWarning = remember(replyText, currentLanguage) { ExpertAdviceSafetyHelper.auditReplyText(replyText, currentLanguage) }

        AlertDialog(
            onDismissRequest = { activeQuestionTarget = null },
            containerColor = EarthSurfaceWhite,
            title = { Text("Respond to ${target.farmerName}", fontWeight = FontWeight.Bold, color = RoyalGreenEmerald) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (auditWarning != null) {
                        Surface(color = Color(0xFFFEE2E2), shape = RoundedCornerShape(8.dp)) {
                            Text(auditWarning, fontSize = 11.sp, color = Color(0xFF991B1B), modifier = Modifier.padding(8.dp))
                        }
                    }
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        label = { Text("Scientific Recommendation (Label-compliant)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("expert_reply_input")
                    )
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("PPE & Safety Notes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = followUpDate,
                        onValueChange = { followUpDate = it },
                        label = { Text("Follow-up Reminder (e.g. 2026-10-15)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAnswerQuestion(target.id, replyText.trim(), notesText.trim(), followUpDate.trim())
                        activeQuestionTarget = null
                    },
                    enabled = replyText.trim().length >= 8 && auditWarning == null,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("expert_submit_reply_btn")
                ) { Text("Send Advice") }
            },
            dismissButton = {
                TextButton(onClick = { activeQuestionTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            }
        )
    }

    if (showPublishArticleDialog) {
        var title by remember { mutableStateOf("") }
        var summary by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(ExpertCategories.CROP_PRODUCTION) }
        var citation by remember { mutableStateOf("ICAR / State Agricultural Advisory Reference") }

        AlertDialog(
            onDismissRequest = { showPublishArticleDialog = false },
            containerColor = EarthSurfaceWhite,
            title = { Text("Publish Farmer Education Guide", fontWeight = FontWeight.Bold, color = RoyalGreenEmerald) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Summary *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Guide Content *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = citation, onValueChange = { citation = it }, label = { Text("Authoritative Source") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            ExpertCategories.CROP_PRODUCTION,
                            ExpertCategories.PLANT_DISEASE,
                            ExpertCategories.ENTOMOLOGY,
                            ExpertCategories.SOIL_SCIENCE,
                            ExpertCategories.ORGANIC_FARMING
                        ).forEach { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(ExpertCategories.findDisplayName(c, currentLanguage), fontSize = 10.5.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPublishArticle(
                            ExpertArticleEntity(
                                id = "art_${UUID.randomUUID()}",
                                authorExpertId = expertUserId,
                                authorName = expertDisplayName,
                                categoryKey = category,
                                titleBn = title.trim(),
                                titleHi = title.trim(),
                                titleEn = title.trim(),
                                summaryBn = summary.trim(),
                                summaryHi = summary.trim(),
                                summaryEn = summary.trim(),
                                bodyBn = body.trim(),
                                bodyHi = body.trim(),
                                bodyEn = body.trim(),
                                sourceCitation = citation.trim(),
                                safetyDisclaimer = ExpertAdviceSafetyHelper.getSafetyReminder(currentLanguage),
                                status = "PUBLISHED"
                            )
                        )
                        showPublishArticleDialog = false
                    },
                    enabled = title.trim().length >= 5 && body.trim().length >= 15,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Publish") }
            },
            dismissButton = {
                TextButton(onClick = { showPublishArticleDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            }
        )
    }
}

/**
 * Phase 14: Admin-Only Verification & Audit Log Panel.
 * Enforces credential verification before granting VERIFIED_PLATFORM_EXPERT badge and records audit logs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminExpertVerificationTab(
    currentLanguage: AppLanguage,
    experts: List<ExpertEntity>,
    auditLogs: List<ExpertAuditLogEntity>,
    questions: List<ExpertQuestionEntity> = emptyList(),
    appointments: List<ConsultationAppointmentEntity> = emptyList(),
    onApproveExpert: (ExpertEntity, String) -> Unit,
    onRejectOrSuspendExpert: (ExpertEntity, String) -> Unit,
    onUpsertExpert: (ExpertEntity, isNew: Boolean) -> Unit = { _, _ -> },
    onAnswerQuestion: (questionId: String, reply: String, notes: String, followUpDate: String) -> Unit = { _, _, _, _ -> },
    onUpdateAppointment: (apptId: String, status: String, notes: String, followUpDate: String) -> Unit = { _, _, _, _ -> }
) {
    var editingExpert by remember { mutableStateOf<ExpertEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var activeAdminQuestion by remember { mutableStateOf<ExpertQuestionEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("admin_expert_verification_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                border = BorderStroke(1.dp, RoyalGold)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "অ্যাডমিন বিশেষজ্ঞ ব্যবস্থাপনা ও যাচাইকরণ"
                            AppLanguage.HINDI -> "एडमिन विशेषज्ञ प्रबंधन व सत्यापन"
                            AppLanguage.ENGLISH -> "Admin Expert Management & Verification"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = RoyalSoftGold
                    )
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "পাবলিক ডিরেক্টরি বা যাচাইকৃত বিশেষজ্ঞ যোগ ও সম্পাদনা করুন এবং অনুরোধ পরিচালনা করুন।"
                            AppLanguage.HINDI -> "सार्वजनिक निर्देशिका या सत्यापित विशेषज्ञ जोड़ें/संपादित करें तथा परामर्श अनुरोध प्रबंधित करें।"
                            AppLanguage.ENGLISH -> "Add verified public directory records, edit specialist profiles, verify tiers, and manage support requests."
                        },
                        fontSize = 11.5.sp,
                        color = RoyalTextSecondary
                    )
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_add_expert_btn")
                    ) {
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "+ নতুন বিশেষজ্ঞ / ডিরেক্টরি তথ্য যোগ করুন"
                                AppLanguage.HINDI -> "+ नया विशेषज्ञ / निर्देशिका रिकॉर्ड जोड़ें"
                                AppLanguage.ENGLISH -> "+ Add Public / Expert Record"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        items(experts, key = { "adm_${it.id}" }) { ex ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                border = BorderStroke(1.dp, EarthCardBorder),
                modifier = Modifier.fillMaxWidth().testTag("admin_expert_row_${ex.id}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(ExpertTranslations.getDisplayName(ex, currentLanguage), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EarthInkPrimary)
                    Text(
                        text = "${ExpertVerificationTier.getLabel(ex.verificationTier, currentLanguage)} • ${ex.registrationId}",
                        fontSize = 11.5.sp,
                        color = RoyalGreenEmerald,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${ExpertCategories.findDisplayName(ex.category, currentLanguage)} • ${ExpertTranslations.getDisplayInstitution(ex, currentLanguage)}",
                        fontSize = 11.5.sp,
                        color = EarthInkSecondary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!ex.isVerified) {
                            Button(
                                onClick = { onApproveExpert(ex, "Verified academic/institutional credentials & consultation consent") },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_verify_btn_${ex.id}")
                            ) { Text("Verify Platform Expert", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                        }
                        OutlinedButton(
                            onClick = { editingExpert = ex },
                            border = BorderStroke(1.dp, RoyalGreenEmerald),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("admin_edit_expert_btn_${ex.id}")
                        ) {
                            Text(
                                text = when (currentLanguage) {
                                    AppLanguage.BENGALI -> "সম্পাদনা"
                                    AppLanguage.HINDI -> "संपादित करें"
                                    AppLanguage.ENGLISH -> "Edit"
                                },
                                fontSize = 11.5.sp,
                                color = RoyalGreenEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = { onRejectOrSuspendExpert(ex, "Suspended or verification revoked by Admin") },
                            border = BorderStroke(1.dp, Color(0xFFB91C1C)),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("admin_suspend_btn_${ex.id}")
                        ) { Text("Suspend / Unverify", fontSize = 11.5.sp, color = Color(0xFFB91C1C)) }
                    }
                }
            }
        }

        if (questions.isNotEmpty() || appointments.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "কৃষক প্রশ্ন ও বুকিং অনুরোধ (${questions.size + appointments.size})"
                        AppLanguage.HINDI -> "किसान प्रश्न व बुकिंग अनुरोध (${questions.size + appointments.size})"
                        AppLanguage.ENGLISH -> "Consultation Requests & Appointments (${questions.size + appointments.size})"
                    },
                    fontWeight = FontWeight.Bold,
                    color = RoyalSoftGold,
                    fontSize = 14.sp
                )
            }
            items(questions, key = { "admq_${it.id}" }) { q ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                    border = BorderStroke(1.dp, EarthCardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("admin_question_row_${q.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${q.farmerName} • ${q.cropName} (${q.status})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EarthInkPrimary)
                        Text(q.description, fontSize = 12.sp, color = EarthInkSecondary)
                        Button(
                            onClick = { activeAdminQuestion = q },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("admin_reply_q_btn_${q.id}")
                        ) {
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "উত্তর / স্ট্যাটাস আপডেট"
                                    AppLanguage.HINDI -> "उत्तर / स्थिति अपडेट करें"
                                    AppLanguage.ENGLISH -> "Respond / Update Request"
                                },
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }
            items(appointments, key = { "adma_${it.id}" }) { appt ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = EarthSurfaceWhite),
                    border = BorderStroke(1.dp, EarthCardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("admin_appt_row_${appt.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${appt.farmerName} -> ${appt.expertName}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EarthInkPrimary)
                        Text("${appt.cropName} • ${appt.scheduledDate} | ${appt.scheduledTimeSlot} (${appt.status})", fontSize = 11.5.sp, color = RoyalGreenEmerald)
                        if (appt.status == "PENDING") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onUpdateAppointment(appt.id, "CONFIRMED", "Confirmed by Admin", "") },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Confirm", fontSize = 11.5.sp) }
                                OutlinedButton(
                                    onClick = { onUpdateAppointment(appt.id, "REJECTED", "Cancelled by Admin", "") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Reject", fontSize = 11.5.sp, color = Color(0xFFB91C1C)) }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Audit Log (${auditLogs.size})",
                fontWeight = FontWeight.Bold,
                color = RoyalSoftGold,
                fontSize = 14.sp
            )
        }
        items(auditLogs, key = { "log_${it.id}" }) { log ->
            Surface(
                color = RoyalGreenCardBg,
                border = BorderStroke(1.dp, RoyalBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${log.adminAction} — ${log.expertName}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = RoyalTextPrimary)
                    Text(log.reason, fontSize = 11.5.sp, color = RoyalTextSecondary)
                    Text("Admin: ${log.adminName}", fontSize = 10.5.sp, color = RoyalSoftGold)
                }
            }
        }
    }

    if (showAddDialog) {
        AdminAddOrEditExpertDialog(
            currentLanguage = currentLanguage,
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { created ->
                onUpsertExpert(created, true)
                showAddDialog = false
            }
        )
    }

    editingExpert?.let { target ->
        AdminAddOrEditExpertDialog(
            currentLanguage = currentLanguage,
            initial = target,
            onDismiss = { editingExpert = null },
            onSave = { updated ->
                onUpsertExpert(updated, false)
                editingExpert = null
            }
        )
    }

    activeAdminQuestion?.let { qTarget ->
        var replyText by remember { mutableStateOf(qTarget.expertReply) }
        var notesText by remember { mutableStateOf(qTarget.expertNotes) }
        var followUpDate by remember { mutableStateOf(qTarget.followUpDate) }
        val auditWarning = remember(replyText, currentLanguage) { ExpertAdviceSafetyHelper.auditReplyText(replyText, currentLanguage) }

        AlertDialog(
            onDismissRequest = { activeAdminQuestion = null },
            containerColor = EarthSurfaceWhite,
            title = { Text("Manage Query (${qTarget.farmerName})", fontWeight = FontWeight.Bold, color = RoyalGreenEmerald) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (auditWarning != null) {
                        Surface(color = Color(0xFFFEE2E2), shape = RoundedCornerShape(8.dp)) {
                            Text(auditWarning, fontSize = 11.sp, color = Color(0xFF991B1B), modifier = Modifier.padding(8.dp))
                        }
                    }
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        label = { Text("Verified Advisory Reply *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("admin_q_reply_input")
                    )
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("PPE / Follow-Up Notes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = followUpDate,
                        onValueChange = { followUpDate = it },
                        label = { Text("Follow-up Date (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAnswerQuestion(qTarget.id, replyText.trim(), notesText.trim(), followUpDate.trim())
                        activeAdminQuestion = null
                    },
                    enabled = replyText.trim().length >= 8 && auditWarning == null,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_q_submit_btn")
                ) { Text("Save Reply") }
            },
            dismissButton = {
                TextButton(onClick = { activeAdminQuestion = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminAddOrEditExpertDialog(
    currentLanguage: AppLanguage,
    initial: ExpertEntity?,
    onDismiss: () -> Unit,
    onSave: (ExpertEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var designation by remember { mutableStateOf(initial?.designation.orEmpty()) }
    var qualification by remember { mutableStateOf(initial?.qualification.orEmpty()) }
    var institution by remember { mutableStateOf(initial?.institution.orEmpty()) }
    var registrationId by remember { mutableStateOf(initial?.registrationId ?: "DIR-${UUID.randomUUID().toString().take(8).uppercase()}") }
    var category by remember { mutableStateOf(initial?.category ?: ExpertCategories.CROP_PRODUCTION) }
    var districts by remember { mutableStateOf(initial?.districtsServed ?: "Cooch Behar, Jalpaiguri, Darjeeling") }
    var languages by remember { mutableStateOf(initial?.languages ?: "বাংলা, English, हिन्दी") }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var sourceUrl by remember { mutableStateOf(initial?.officialPortalUrl.orEmpty()) }
    var sourceRef by remember { mutableStateOf(initial?.verificationSource ?: "Admin Verified Official Record") }
    var tier by remember { mutableStateOf(initial?.verificationTier ?: ExpertVerificationTier.INSTITUTIONAL_DIRECTORY) }

    val canSave = name.trim().length >= 3 && designation.trim().length >= 3 && institution.trim().length >= 3

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EarthSurfaceWhite,
        title = {
            Text(
                text = if (initial == null) {
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "নতুন বিশেষজ্ঞ যোগ করুন"
                        AppLanguage.HINDI -> "नया विशेषज्ञ जोड़ें"
                        AppLanguage.ENGLISH -> "Add Expert / Directory Record"
                    }
                } else {
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "বিশেষজ্ঞ তথ্য সম্পাদনা"
                        AppLanguage.HINDI -> "विशेषज्ञ प्रोफ़ाइल संपादित करें"
                        AppLanguage.ENGLISH -> "Edit Expert Profile"
                    }
                },
                fontWeight = FontWeight.Bold,
                color = RoyalGreenEmerald
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Expert / Centre Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_expert_name_input"))
                OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text("Role / Designation *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_expert_role_input"))
                OutlinedTextField(value = institution, onValueChange = { institution = it }, label = { Text("Institution / Department *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_expert_inst_input"))
                OutlinedTextField(value = qualification, onValueChange = { qualification = it }, label = { Text("Verified Qualification (blank = Not available)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = registrationId, onValueChange = { registrationId = it }, label = { Text("Registration / Directory ID *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_expert_regid_input"))
                Text("Specialization Category", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = RoyalGreenEmerald)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExpertCategories.ALL_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat.key,
                            onClick = { category = cat.key },
                            label = { Text("${cat.icon} ${cat.getName(currentLanguage)}", fontSize = 10.5.sp) }
                        )
                    }
                }
                Text("Verification Tier", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = RoyalGreenEmerald)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ExpertVerificationTier.INSTITUTIONAL_DIRECTORY,
                        ExpertVerificationTier.REGISTERED_EXPERT,
                        ExpertVerificationTier.VERIFIED_PLATFORM_EXPERT
                    ).forEach { t ->
                        FilterChip(
                            selected = tier == t,
                            onClick = { tier = t },
                            label = { Text(ExpertVerificationTier.getLabel(t, currentLanguage), fontSize = 10.5.sp) }
                        )
                    }
                }
                OutlinedTextField(value = districts, onValueChange = { districts = it }, label = { Text("Districts Served") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = languages, onValueChange = { languages = it }, label = { Text("Languages") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Official Contact Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sourceUrl, onValueChange = { sourceUrl = it }, label = { Text("Official Source URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sourceRef, onValueChange = { sourceRef = it }, label = { Text("Verification Source Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val isVerifiedTier = tier == ExpertVerificationTier.VERIFIED_PLATFORM_EXPERT
                    val record = (initial ?: ExpertEntity(
                        id = "exp_adm_${UUID.randomUUID().toString().take(8)}",
                        name = name.trim(),
                        designation = designation.trim(),
                        qualification = qualification.trim(),
                        category = category,
                        yearsExperience = 0,
                        registrationId = registrationId.trim(),
                        institution = institution.trim(),
                        languages = languages.trim(),
                        districtsServed = districts.trim(),
                        availabilityStatus = if (isVerifiedTier) "CONSULTATION_ACTIVE" else "INSTITUTION_DIRECTORY",
                        consultationFee = ""
                    )).copy(
                        name = name.trim(),
                        designation = designation.trim(),
                        qualification = qualification.trim(),
                        institution = institution.trim(),
                        registrationId = registrationId.trim(),
                        category = category,
                        districtsServed = districts.trim(),
                        languages = languages.trim(),
                        phone = phone.trim(),
                        officialPortalUrl = sourceUrl.trim(),
                        verificationSource = sourceRef.trim(),
                        verificationTier = tier,
                        isVerified = isVerifiedTier,
                        inAppConsultationEnabled = isVerifiedTier,
                        availabilityStatus = if (isVerifiedTier) "CONSULTATION_ACTIVE" else "INSTITUTION_DIRECTORY"
                    )
                    onSave(record)
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_expert_save_btn")
            ) {
                Text("Save Record", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}
