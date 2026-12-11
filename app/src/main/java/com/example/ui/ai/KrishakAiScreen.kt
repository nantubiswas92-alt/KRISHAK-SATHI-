package com.example.ui.ai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.ai.CropContextResolver
import com.example.data.ai.SoilHealthInput
import com.example.data.ai.SoilHealthInterpretation
import com.example.data.ai.SoilHealthInterpreter
import com.example.data.datasource.CropMasterDatabase
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ExpertCategories
import com.example.data.local.entity.ExpertEntity
import com.example.data.local.entity.GeneralAiMessageEntity
import com.example.data.local.entity.GeneralAiSessionEntity
import com.example.data.local.entity.SoilHealthReportEntity
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AiExpertReferralDraft
import com.example.data.model.AppLanguage
import com.example.data.model.CropMismatchSuggestion
import com.example.data.model.MasterCrop
import com.example.data.remote.AiAdminRepository
import com.example.data.remote.KrishakAiService
import com.example.ui.theme.AgriGreenPrimary
import com.example.ui.theme.AgriTextPrimary
import com.example.ui.theme.AgriTextSecondary
import com.example.ui.theme.RoyalBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGreenCardBg
import com.example.ui.theme.RoyalGreenEmerald
import com.example.ui.theme.RoyalGreenSecondaryBg
import com.example.ui.theme.RoyalInputBg
import com.example.ui.theme.RoyalSoftGold
import com.example.ui.theme.RoyalTextPrimary
import com.example.ui.theme.RoyalTextSecondary
import com.example.ui.theme.RoyalWarningBg
import com.example.ui.theme.RoyalWarningText
import com.example.util.loadSafeBitmapFromUri
import com.example.util.scaleBitmapBounded
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private const val FARMER_AI_TYPE = "FARMER_AI"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KrishakAiScreen(
    currentLanguage: AppLanguage,
    selectedCropContext: String?,
    onBack: () -> Unit,
    userId: String = LocalContext.current.let { UserSessionManager.getSession(it)?.userId ?: "guest" },
    aiService: KrishakAiService? = null,
    onOpenExperts: () -> Unit = {},
    onReferToExperts: ((AiExpertReferralDraft) -> Unit)? = null,
    initialExtraContext: String? = null,
    initialPromptSeed: String? = null
) {
    var showExpertConsentDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val resolvedService = remember(context, aiService) { aiService ?: KrishakAiService(context) }
    val adminRepo = remember(context) { AiAdminRepository(context) }
    val db = remember(context) { AppDatabase.getInstance(context) }
    val dao = db.generalAiDao()
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val effectiveUserId = userId.ifBlank { "guest" }

    // Canonical crop resolution (prevents stale or cross-crop leaks)
    var activeCrop by remember(selectedCropContext) {
        mutableStateOf(CropContextResolver.resolveByCropIdOrName(selectedCropContext))
    }
    val activeCropId = activeCrop?.cropId.orEmpty()

    val sessions by dao.getSessionsForUserByType(effectiveUserId, FARMER_AI_TYPE)
        .collectAsState(initial = emptyList())

    var currentSessionId by remember(effectiveUserId, activeCropId) { mutableStateOf<String?>(null) }

    // Switch to most recent session scoped ONLY to (userId, FARMER_AI, activeCropId)
    LaunchedEffect(effectiveUserId, activeCropId, sessions.size) {
        val matching = dao.getLatestSessionForCrop(effectiveUserId, FARMER_AI_TYPE, activeCropId)
        currentSessionId = matching?.id
    }

    val activeSessionId = currentSessionId
    val messagesFlow = remember(activeSessionId, effectiveUserId) {
        if (activeSessionId != null) dao.getMessagesForSession(activeSessionId, effectiveUserId)
        else flowOf(emptyList())
    }
    val persistedMessages by messagesFlow.collectAsState(initial = emptyList())

    var inputText by remember(initialPromptSeed) { mutableStateOf(initialPromptSeed.orEmpty()) }
    var isGenerating by remember { mutableStateOf(false) }
    var streamingText by remember { mutableStateOf("") }
    var activeGenerationJob by remember { mutableStateOf<Job?>(null) }

    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCropMismatch by remember { mutableStateOf<CropMismatchSuggestion?>(null) }
    var pendingMismatchQuery by remember { mutableStateOf<String?>(null) }
    var pendingMismatchBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var lastFailedRetryQuery by remember { mutableStateOf<String?>(null) }
    var lastFailedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var matchedExperts by remember { mutableStateOf<List<ExpertEntity>>(emptyList()) }

    var showHistorySheet by remember { mutableStateOf(false) }
    var showCropPickerSheet by remember { mutableStateOf(false) }
    var cropSearchQuery by remember { mutableStateOf("") }

    var farmerMemoryEnabled by remember(effectiveUserId) {
        mutableStateOf(adminRepo.isFarmerMemoryEnabled(effectiveUserId))
    }
    val bookmarkedMessages by dao.getBookmarkedMessages(effectiveUserId)
        .collectAsState(initial = emptyList())
    val savedSoilReports by adminRepo.observeSoilReports(effectiveUserId)
        .collectAsState(initial = emptyList())
    var showSoilDialog by remember { mutableStateOf(false) }
    var showSavedSheet by remember { mutableStateOf(false) }
    var showClearChatDialog by remember { mutableStateOf(false) }
    var slowTtsEnabled by remember { mutableStateOf(false) }
    var lastQuotaExhaustedMsg by remember { mutableStateOf<String?>(null) }
    var lastMessageFromCacheId by remember { mutableStateOf<String?>(null) }

    // TTS Setup & Lifecycle cleanup
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var speakingMessageId by remember { mutableStateOf<String?>(null) }

    fun localeFor(lang: AppLanguage): Locale = when (lang) {
        AppLanguage.BENGALI -> Locale("bn", "IN")
        AppLanguage.HINDI -> Locale("hi", "IN")
        AppLanguage.ENGLISH -> Locale("en", "IN")
    }

    DisposableEffect(context) {
        val ttsEngine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        ttsEngine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                if (speakingMessageId == utteranceId) speakingMessageId = null
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (speakingMessageId == utteranceId) speakingMessageId = null
            }
        })
        tts = ttsEngine
        onDispose {
            ttsEngine.stop()
            ttsEngine.shutdown()
        }
    }

    LaunchedEffect(currentLanguage, slowTtsEnabled, ttsReady, tts) {
        if (ttsReady) {
            tts?.language = localeFor(currentLanguage)
            tts?.setSpeechRate(if (slowTtsEnabled) 0.8f else 1.0f)
        }
    }

    // Voice Input
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim()
            if (!spoken.isNullOrBlank()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }

    fun startSpeechRecognizerIntent() {
        val langTag = when (currentLanguage) {
            AppLanguage.BENGALI -> "bn-IN"
            AppLanguage.HINDI -> "hi-IN"
            AppLanguage.ENGLISH -> "en-IN"
        }
        val prompt = when (currentLanguage) {
            AppLanguage.BENGALI -> "আপনার কৃষি প্রশ্ন বলুন..."
            AppLanguage.HINDI -> "अपना कृषि प्रश्न बोलें..."
            AppLanguage.ENGLISH -> "Speak your farming question..."
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        }
        val unavailableMsg = when (currentLanguage) {
            AppLanguage.BENGALI -> "এই ডিভাইসে ভয়েস ইনপুট সমর্থিত নয়। দয়া করে টাইপ করুন।"
            AppLanguage.HINDI -> "इस डिवाइस पर वॉइस इनपुट उपलब्ध नहीं है। कृपया टाइप करें।"
            AppLanguage.ENGLISH -> "Voice dictation is unavailable on this device. Please type your query."
        }
        try {
            if (intent.resolveActivity(context.packageManager) != null) {
                voiceLauncher.launch(intent)
            } else {
                Toast.makeText(context, unavailableMsg, Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            Toast.makeText(context, unavailableMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startSpeechRecognizerIntent()
        } else {
            val msg = when (currentLanguage) {
                AppLanguage.BENGALI -> "মাইক্রোফোন অনুমতি না দিলে টাইপ করেও প্রশ্ন করতে পারবেন।"
                AppLanguage.HINDI -> "माइक्रोफ़ोन अनुमति न मिलने पर आप टाइप करके भी पूछ सकते हैं।"
                AppLanguage.ENGLISH -> "Microphone permission declined. You can still type your farming question."
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun launchVoiceInput() {
        val hasAudioPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasAudioPerm) {
            startSpeechRecognizerIntent()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Photo Picker & Camera (ZERO storage permission, CAMERA permission checked cleanly)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = loadSafeBitmapFromUri(context, uri, maxDim = 1280)
            if (bmp != null) {
                attachedBitmap = bmp
            } else {
                val msg = when (currentLanguage) {
                    AppLanguage.BENGALI -> "ছবি লোড করা যায়নি, অন্য ছবি বেছে নিন।"
                    AppLanguage.HINDI -> "फ़ोटो लोड नहीं हो सकी, दूसरी फ़ोटो चुनें।"
                    AppLanguage.ENGLISH -> "Failed to load image. Please select another photo."
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            attachedBitmap = scaleBitmapBounded(bmp, maxDim = 1280)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                cameraLauncher.launch(null)
            } catch (_: Exception) {
                val msg = when (currentLanguage) {
                    AppLanguage.BENGALI -> "ক্যামেরা চালু করা যায়নি, গ্যালারি থেকে ছবি দিন।"
                    AppLanguage.HINDI -> "कैमरा नहीं खुल सका, कृपया गैलरी से चुनें।"
                    AppLanguage.ENGLISH -> "Camera unavailable, please pick from gallery."
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        } else {
            val msg = when (currentLanguage) {
                AppLanguage.BENGALI -> "ক্যামেরার অনুমতি প্রয়োজন। গ্যালারি থেকেও ছবি দিতে পারেন।"
                AppLanguage.HINDI -> "कैमरा अनुमति आवश्यक है। आप गैलरी से भी चुन सकते हैं।"
                AppLanguage.ENGLISH -> "Camera permission is required. You can also pick from Gallery."
            }
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    fun launchCameraSafely() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            try {
                cameraLauncher.launch(null)
            } catch (_: Exception) {
                Toast.makeText(context, "Camera unavailable", Toast.LENGTH_SHORT).show()
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun toggleSpeak(id: String, text: String) {
        if (speakingMessageId == id) {
            tts?.stop()
            speakingMessageId = null
        } else {
            tts?.stop()
            tts?.setSpeechRate(if (slowTtsEnabled) 0.8f else 1.0f)
            speakingMessageId = id
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        }
    }

    suspend fun ensureSessionForActiveCrop(initialPrompt: String, cropOverride: MasterCrop? = activeCrop): String {
        val targetCropId = cropOverride?.cropId.orEmpty()
        val existingId = currentSessionId
        if (existingId != null) {
            val existing = dao.getSessionById(existingId, effectiveUserId)
            if (existing != null && existing.cropId == targetCropId) {
                return existingId
            }
        }
        val cropLabel = cropOverride?.getName(currentLanguage) ?: when (currentLanguage) {
            AppLanguage.BENGALI -> "সাধারণ কৃষি"
            AppLanguage.HINDI -> "सामान्य कृषि"
            AppLanguage.ENGLISH -> "General Farming"
        }
        val title = "$cropLabel: ${initialPrompt.take(22)}".trim()
        val newId = UUID.randomUUID().toString()
        dao.insertSession(
            GeneralAiSessionEntity(
                id = newId,
                userId = effectiveUserId,
                title = title,
                assistantType = FARMER_AI_TYPE,
                cropId = targetCropId
            )
        )
        currentSessionId = newId
        return newId
    }

    fun startNewSessionForCrop(crop: MasterCrop?) {
        activeCrop = crop
        pendingCropMismatch = null
        pendingMismatchQuery = null
        pendingMismatchBitmap = null
        matchedExperts = emptyList()
        coroutineScope.launch {
            val cId = crop?.cropId.orEmpty()
            val cropTitle = crop?.getName(currentLanguage) ?: when (currentLanguage) {
                AppLanguage.BENGALI -> "নতুন কৃষি চ্যাট"
                AppLanguage.HINDI -> "नई कृषि बातचीत"
                AppLanguage.ENGLISH -> "New Farming Chat"
            }
            val newId = UUID.randomUUID().toString()
            dao.insertSession(
                GeneralAiSessionEntity(
                    id = newId,
                    userId = effectiveUserId,
                    title = cropTitle,
                    assistantType = FARMER_AI_TYPE,
                    cropId = cId
                )
            )
            currentSessionId = newId
            showHistorySheet = false
        }
    }

    fun executeQuery(
        queryText: String,
        bitmapToSend: Bitmap?,
        isRetryWithoutDuplicateUserMessage: Boolean = false,
        allowMismatchCheck: Boolean = true,
        targetCrop: MasterCrop? = activeCrop,
        extraGroundOverride: String? = null
    ) {
        val trimmed = queryText.trim()
        if ((trimmed.isBlank() && bitmapToSend == null) || isGenerating) return

        val effectiveQuery = trimmed.ifBlank {
            when (currentLanguage) {
                AppLanguage.BENGALI -> "এই পাতার/ফসলের ছবিটি বিশ্লেষণ করে রোগ, কারণ ও নিরাপদ প্রতিকার বলুন।"
                AppLanguage.HINDI -> "इस फसल/पत्ती की फोटो का विश्लेषण कर रोग, कारण और सुरक्षित उपाय बताएं।"
                AppLanguage.ENGLISH -> "Analyze this crop/leaf photo and explain visible symptoms, likely problem, and safe actions."
            }
        }

        if (!isRetryWithoutDuplicateUserMessage) {
            inputText = ""
            attachedBitmap = null
        }
        pendingCropMismatch = null
        lastQuotaExhaustedMsg = null
        isGenerating = true
        streamingText = ""

        activeGenerationJob = coroutineScope.launch {
            try {
                // Pre-check mismatch before inserting into active crop session
                val sessionCropId = targetCrop?.cropId.orEmpty()
                val preliminaryHistory = currentSessionId?.let { sId ->
                    dao.getMessagesList(sId, effectiveUserId).filter { !it.isError }.map { it.sender to it.text }
                } ?: emptyList()

                if (!isRetryWithoutDuplicateUserMessage) {
                    // Only save user message once mismatch is checked OR directly run detailed call
                    // We run mismatch check first using CropContextResolver so wrong-crop prompts don't pollute current crop history!
                    if (allowMismatchCheck && targetCrop != null) {
                        val mismatch = CropContextResolver.detectCropMismatch(targetCrop, effectiveQuery, currentLanguage)
                        if (mismatch != null) {
                            pendingCropMismatch = mismatch
                            pendingMismatchQuery = effectiveQuery
                            pendingMismatchBitmap = bitmapToSend
                            isGenerating = false
                            return@launch
                        }
                    }
                }

                val sessionId = ensureSessionForActiveCrop(effectiveQuery, targetCrop)
                if (!isRetryWithoutDuplicateUserMessage) {
                    dao.insertMessage(
                        GeneralAiMessageEntity(
                            id = UUID.randomUUID().toString(),
                            sessionId = sessionId,
                            userId = effectiveUserId,
                            sender = "user",
                            text = effectiveQuery,
                            searchQuery = effectiveQuery,
                            cropId = sessionCropId
                        )
                    )
                }

                val historyForModel = if (preliminaryHistory.isNotEmpty()) {
                    preliminaryHistory
                } else {
                    dao.getMessagesList(sessionId, effectiveUserId)
                        .filter { !it.isError }
                        .dropLast(if (isRetryWithoutDuplicateUserMessage) 0 else 1)
                        .map { it.sender to it.text }
                }

                val combinedExtraContext = listOfNotNull(
                    initialExtraContext?.takeIf { it.isNotBlank() },
                    extraGroundOverride?.takeIf { it.isNotBlank() }
                ).joinToString("\n").takeIf { it.isNotBlank() }

                val bundle = resolvedService.askFarmingQuestionDetailed(
                    userId = effectiveUserId,
                    query = effectiveQuery,
                    selectedCropIdOrName = targetCrop?.cropId,
                    history = historyForModel,
                    attachedBitmap = bitmapToSend,
                    language = currentLanguage,
                    allowCropMismatchPrompt = false,
                    extraGroundingContext = combinedExtraContext,
                    useFarmerMemory = farmerMemoryEnabled,
                    onStreamChunk = { partial -> streamingText = partial }
                )

                val res = bundle.result
                matchedExperts = bundle.farmerContext?.matchedExperts.orEmpty()

                if (res.success && res.text.isNotBlank()) {
                    lastFailedRetryQuery = null
                    lastFailedBitmap = null
                    lastQuotaExhaustedMsg = null
                    val msgId = UUID.randomUUID().toString()
                    if (res.fromCache) {
                        lastMessageFromCacheId = msgId
                    }
                    dao.insertMessage(
                        GeneralAiMessageEntity(
                            id = msgId,
                            sessionId = sessionId,
                            userId = effectiveUserId,
                            sender = "ai",
                            text = res.text,
                            searchQuery = effectiveQuery,
                            sourcesJson = AiCitationsCodec.encode(res.citations),
                            providerUsed = res.providerUsed.wireValue,
                            modelUsed = res.modelUsed,
                            fallbackUsed = res.fallbackUsed,
                            isError = false,
                            cropId = sessionCropId
                        )
                    )
                } else if (res.quotaExhaustedOfflineFallback) {
                    lastQuotaExhaustedMsg = res.failure?.userMessage ?: when (currentLanguage) {
                        AppLanguage.BENGALI -> "দৈনিক বিনামূল্যের AI সীমা পূর্ণ হয়েছে। আপনি এখনো অফলাইনে মাটি পরীক্ষা বিশ্লেষণ ও বিশেষজ্ঞ ডিরেক্টরি ব্যবহার করতে পারেন।"
                        AppLanguage.HINDI -> "दैनिक मुफ़्त AI सीमा पूरी हो गई है। आप अभी भी ऑफ़लाइन मृदा जांच और विशेषज्ञ सहायता उपयोग कर सकते हैं।"
                        AppLanguage.ENGLISH -> "Daily free AI quota reached. You can still use the Soil Health Interpreter and verified Expert Directory offline."
                    }
                } else {
                    lastFailedRetryQuery = effectiveQuery
                    lastFailedBitmap = bitmapToSend
                    val errText = res.failure?.userMessage ?: when (currentLanguage) {
                        AppLanguage.BENGALI -> "AI পরিষেবা থেকে উত্তর পাওয়া যায়নি। নিচের 'পুনরায় চেষ্টা' বোতামে ট্যাপ করুন।"
                        AppLanguage.HINDI -> "AI सेवा से उत्तर नहीं मिल सका। कृपया नीचे 'पुनः प्रयास' पर टैप करें।"
                        AppLanguage.ENGLISH -> "Unable to reach AI service. Tap Retry below."
                    }
                    dao.insertMessage(
                        GeneralAiMessageEntity(
                            id = UUID.randomUUID().toString(),
                            sessionId = sessionId,
                            userId = effectiveUserId,
                            sender = "ai",
                            text = errText,
                            searchQuery = effectiveQuery,
                            providerUsed = res.providerUsed.wireValue,
                            modelUsed = res.modelUsed,
                            fallbackUsed = res.fallbackUsed,
                            isError = true,
                            cropId = sessionCropId
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastFailedRetryQuery = effectiveQuery
                lastFailedBitmap = bitmapToSend
                val sessionId = currentSessionId
                if (sessionId != null) {
                    dao.insertMessage(
                        GeneralAiMessageEntity(
                            id = UUID.randomUUID().toString(),
                            sessionId = sessionId,
                            userId = effectiveUserId,
                            sender = "ai",
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "সংযোগ ত্রুটি: আবার চেষ্টা করুন।"
                                AppLanguage.HINDI -> "कनेक्शन त्रुटि: कृपया पुनः प्रयास करें।"
                                AppLanguage.ENGLISH -> "Connection error. Please tap Retry."
                            },
                            searchQuery = effectiveQuery,
                            isError = true,
                            cropId = targetCrop?.cropId.orEmpty()
                        )
                    )
                }
            } finally {
                isGenerating = false
                streamingText = ""
            }
        }
    }

    LaunchedEffect(persistedMessages.size, streamingText) {
        if (persistedMessages.isNotEmpty() || streamingText.isNotBlank()) {
            val targetIndex = if (streamingText.isNotBlank()) {
                persistedMessages.size
            } else {
                (persistedMessages.size - 1).coerceAtLeast(0)
            }
            listState.animateScrollToItem(targetIndex)
        }
    }

    val initialGreeting = when (currentLanguage) {
        AppLanguage.BENGALI -> "নমস্কার! আমি 'সাথী AI' (SATHI AI), আপনার কৃষক সাথী কৃষি বুদ্ধিমত্তা সহকারী। ফসল বেছে নিন বা প্রশ্ন, ভয়েস, পাতার ছবি ও মাটির রিপোর্ট দিয়ে পরামর্শ পান।"
        AppLanguage.HINDI -> "नमस्ते! मैं 'साथी AI' (SATHI AI) हूँ, आपका कृषक साथी कृषि सहायक। फसल चुनें या प्रश्न, वॉइस, पत्ती की फोटो और मृदा रिपोर्ट से सलाह पाएं।"
        AppLanguage.ENGLISH -> "Hello! I am SATHI AI, your KRISHAK SATHI farming assistant. Select a crop or ask with text, voice, leaf photos, or a Soil Health Card."
    }

    val quickQuestions = when (currentLanguage) {
        AppLanguage.BENGALI -> listOf(
            "ধানের মাজরা পোকা ও ব্লাস্ট রোগের সমাধান কী?",
            "আলু চাষে নাবি ধসা (Late Blight) প্রতিরোধ কীভাবে করব?",
            "গম চাষে প্রথম সেচ (CRI) কখন দিতে হয়?",
            "সর্ষের জমিতে জাবপোকা দমন কীভাবে করব?",
            "এক বিঘা বাঁধাকপিতে আনুমানিক কত খরচ হয়?",
            "২ একরের কম জমির জন্য পাওয়ার টিলার না ট্রাক্টর কোনটি ভালো?"
        )
        AppLanguage.HINDI -> listOf(
            "धान में तना छेदक व झुलसा रोग का समाधान?",
            "आलू में लेट ब्लाइट से बचाव कैसे करें?",
            "गेहूं में पहली सिंचाई (CRI) कब दें?",
            "सरसों में माहू कीट नियंत्रण?",
            "2 एकड़ से कम भूमि के लिए पावर टिलर या ट्रैक्टर कौन उपयुक्त है?"
        )
        AppLanguage.ENGLISH -> listOf(
            "How to control stem borer & blast in rice?",
            "How to prevent late blight in potatoes?",
            "When to give first irrigation (CRI) in wheat?",
            "How to control aphids in mustard?",
            "Power tiller vs tractor or pump for small farms?"
        )
    }

    val featuredCropIds = remember {
        listOf("rice_paddy", "potato", "tomato", "tea", "cabbage", "cauliflower", "chilli", "mango")
    }
    val featuredCrops = remember(featuredCropIds) {
        featuredCropIds.mapNotNull { CropMasterDatabase.getCropById(it) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = AgriGreenPrimary, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "🤖 SATHI AI (সাথী AI)"
                                AppLanguage.HINDI -> "🤖 साथी AI (SATHI AI)"
                                AppLanguage.ENGLISH -> "🤖 SATHI AI"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 26.sp
                        )
                        val cropLabel = activeCrop?.let { "${it.iconEmoji} ${it.getName(currentLanguage)}" } ?: when (currentLanguage) {
                            AppLanguage.BENGALI -> "সব ফসল • Growing Together, Digitally"
                            AppLanguage.HINDI -> "सभी फसलें • Growing Together, Digitally"
                            AppLanguage.ENGLISH -> "All Crops • Growing Together, Digitally"
                        }
                        Text(
                            text = cropLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = RoyalSoftGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { showHistorySheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("krishak_ai_history_btn")
                    ) {
                        Icon(Icons.Default.History, contentDescription = "History", tint = Color.White)
                    }
                    IconButton(
                        onClick = { startNewSessionForCrop(activeCrop) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("krishak_ai_new_chat_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "New Chat", tint = Color.White)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
            ) {
                // Canonical Crop Isolation Selector Bar
                Surface(
                    color = RoyalGreenSecondaryBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            val selected = activeCrop == null
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    activeCrop = null
                                    pendingCropMismatch = null
                                },
                                label = {
                                    Text(
                                        when (currentLanguage) {
                                            AppLanguage.BENGALI -> "🌱 সব ফসল"
                                            AppLanguage.HINDI -> "🌱 सभी फसलें"
                                            AppLanguage.ENGLISH -> "🌱 All Crops"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGreenEmerald,
                                    selectedLabelColor = RoyalSoftGold,
                                    containerColor = RoyalGreenCardBg,
                                    labelColor = RoyalTextSecondary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("crop_chip_all")
                            )
                        }
                        items(featuredCrops, key = { it.cropId }) { crop ->
                            val selected = activeCrop?.cropId == crop.cropId
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    activeCrop = crop
                                    pendingCropMismatch = null
                                },
                                label = {
                                    Text(
                                        "${crop.iconEmoji} ${crop.getName(currentLanguage)}",
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGreenEmerald,
                                    selectedLabelColor = RoyalSoftGold,
                                    containerColor = RoyalGreenCardBg,
                                    labelColor = RoyalTextSecondary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("crop_chip_${crop.cropId}")
                            )
                        }
                        item {
                            FilterChip(
                                selected = activeCrop != null && featuredCrops.none { it.cropId == activeCrop?.cropId },
                                onClick = { showCropPickerSheet = true },
                                label = {
                                    Text(
                                        when (currentLanguage) {
                                            AppLanguage.BENGALI -> "+ আরও ফসল"
                                            AppLanguage.HINDI -> "+ और फसलें"
                                            AppLanguage.ENGLISH -> "+ More Crops"
                                        },
                                        fontSize = 12.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGreenEmerald,
                                    selectedLabelColor = RoyalSoftGold,
                                    containerColor = RoyalGreenCardBg,
                                    labelColor = RoyalTextSecondary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("crop_chip_more")
                            )
                        }
                    }
                }
                HorizontalDivider(color = RoyalBorder)

                // SATHI AI Utility Strip: Soil Health Tool, Opt-in Memory, Saved Answers, Voice Speed, Clear Chat
                Surface(
                    color = RoyalGreenCardBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            FilterChip(
                                selected = farmerMemoryEnabled,
                                onClick = {
                                    val next = !farmerMemoryEnabled
                                    farmerMemoryEnabled = next
                                    adminRepo.setFarmerMemoryEnabled(effectiveUserId, next)
                                    val msg = if (next) {
                                        when (currentLanguage) {
                                            AppLanguage.BENGALI -> "খামার স্মৃতি চালু: আপনার জমি ও মাটির রিপোর্ট পরামর্শে যুক্ত হবে।"
                                            AppLanguage.HINDI -> "फार्म मेमोरी चालू: सलाह में आपके खेत व मिट्टी की रिपोर्ट शामिल होगी।"
                                            AppLanguage.ENGLISH -> "Farm Memory ON: SATHI AI uses your saved farm & soil context."
                                        }
                                    } else {
                                        when (currentLanguage) {
                                            AppLanguage.BENGALI -> "খামার স্মৃতি বন্ধ: ব্যক্তিগত খামার তথ্য পাঠানো হবে না।"
                                            AppLanguage.HINDI -> "फार्म मेमोरी बंद: निजी खेत डेटा साझा नहीं किया जाएगा।"
                                            AppLanguage.ENGLISH -> "Farm Memory OFF: Private farm records stay off prompt."
                                        }
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text(
                                        text = when (currentLanguage) {
                                            AppLanguage.BENGALI -> if (farmerMemoryEnabled) "স্মৃতি: চালু" else "স্মৃতি: বন্ধ"
                                            AppLanguage.HINDI -> if (farmerMemoryEnabled) "मेमोरी: चालू" else "मेमोरी: बंद"
                                            AppLanguage.ENGLISH -> if (farmerMemoryEnabled) "Memory: ON" else "Memory: OFF"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGreenEmerald,
                                    selectedLabelColor = RoyalSoftGold,
                                    containerColor = RoyalGreenSecondaryBg,
                                    labelColor = RoyalTextSecondary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sathi_memory_toggle")
                            )
                        }
                        item {
                            FilterChip(
                                selected = showSoilDialog || savedSoilReports.isNotEmpty(),
                                onClick = { showSoilDialog = true },
                                leadingIcon = {
                                    Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text(
                                        text = when (currentLanguage) {
                                            AppLanguage.BENGALI -> "মাটি রিপোর্ট (${savedSoilReports.size})"
                                            AppLanguage.HINDI -> "मृदा रिपोर्ट (${savedSoilReports.size})"
                                            AppLanguage.ENGLISH -> "Soil Report (${savedSoilReports.size})"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGreenEmerald,
                                    selectedLabelColor = RoyalSoftGold,
                                    containerColor = RoyalGreenSecondaryBg,
                                    labelColor = RoyalTextSecondary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sathi_soil_btn")
                            )
                        }
                        item {
                            FilterChip(
                                selected = bookmarkedMessages.isNotEmpty(),
                                onClick = { showSavedSheet = true },
                                leadingIcon = {
                                    Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text(
                                        text = when (currentLanguage) {
                                            AppLanguage.BENGALI -> "সংরক্ষিত (${bookmarkedMessages.size})"
                                            AppLanguage.HINDI -> "सहेजे गए (${bookmarkedMessages.size})"
                                            AppLanguage.ENGLISH -> "Saved (${bookmarkedMessages.size})"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGreenEmerald,
                                    selectedLabelColor = RoyalSoftGold,
                                    containerColor = RoyalGreenSecondaryBg,
                                    labelColor = RoyalTextSecondary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sathi_saved_btn")
                            )
                        }
                        item {
                            FilterChip(
                                selected = slowTtsEnabled,
                                onClick = { slowTtsEnabled = !slowTtsEnabled },
                                leadingIcon = {
                                    Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text(
                                        text = if (slowTtsEnabled) "0.8x" else "1.0x",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGreenEmerald,
                                    selectedLabelColor = RoyalSoftGold,
                                    containerColor = RoyalGreenSecondaryBg,
                                    labelColor = RoyalTextSecondary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sathi_tts_slow_btn")
                            )
                        }
                        if (persistedMessages.isNotEmpty()) {
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = { showClearChatDialog = true },
                                    leadingIcon = {
                                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = {
                                        Text(
                                            text = when (currentLanguage) {
                                                AppLanguage.BENGALI -> "মুছুন"
                                                AppLanguage.HINDI -> "साफ़ करें"
                                                AppLanguage.ENGLISH -> "Clear"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = RoyalGreenSecondaryBg,
                                        labelColor = RoyalTextSecondary
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sathi_clear_chat_btn")
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = RoyalBorder)

                // Crop Mismatch Confirmation Banner
                AnimatedVisibility(visible = pendingCropMismatch != null) {
                    pendingCropMismatch?.let { mismatch ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = RoyalWarningBg),
                            border = BorderStroke(1.dp, RoyalGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("crop_mismatch_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = mismatch.confirmationMessage,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = RoyalWarningText,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val switched = CropContextResolver.resolveByCropIdOrName(mismatch.detectedCropId)
                                            val q = pendingMismatchQuery
                                            val bmp = pendingMismatchBitmap
                                            pendingCropMismatch = null
                                            pendingMismatchQuery = null
                                            pendingMismatchBitmap = null
                                            if (switched != null) {
                                                activeCrop = switched
                                                currentSessionId = null
                                                if (!q.isNullOrBlank()) {
                                                    executeQuery(
                                                        queryText = q,
                                                        bitmapToSend = bmp,
                                                        allowMismatchCheck = false,
                                                        targetCrop = switched
                                                    )
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("mismatch_switch_crop_btn")
                                    ) {
                                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = mismatch.detectedCropName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val q = pendingMismatchQuery
                                            val bmp = pendingMismatchBitmap
                                            pendingCropMismatch = null
                                            pendingMismatchQuery = null
                                            pendingMismatchBitmap = null
                                            if (!q.isNullOrBlank()) {
                                                executeQuery(
                                                    queryText = q,
                                                    bitmapToSend = bmp,
                                                    allowMismatchCheck = false,
                                                    targetCrop = activeCrop
                                                )
                                            }
                                        },
                                        border = BorderStroke(1.dp, RoyalGold),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("mismatch_keep_crop_btn")
                                    ) {
                                        Text(
                                            text = mismatch.selectedCropName,
                                            fontSize = 12.sp,
                                            color = RoyalSoftGold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Messages List
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("krishak_ai_messages_list"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (persistedMessages.isEmpty()) {
                        item(key = "greeting") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth(0.95f)
                                    .testTag("chat_bubble_greeting"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "🤖 SATHI AI",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = initialGreeting,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = AgriTextPrimary,
                                        lineHeight = 23.sp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { toggleSpeak("greeting", initialGreeting) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (speakingMessageId == "greeting") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = if (speakingMessageId == "greeting") MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("tts_btn_greeting")
                                    ) {
                                        Icon(
                                            imageVector = if (speakingMessageId == "greeting") Icons.Default.Stop else Icons.Default.VolumeUp,
                                            contentDescription = "Read Aloud",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (speakingMessageId == "greeting") {
                                                when (currentLanguage) {
                                                    AppLanguage.BENGALI -> "থামান"
                                                    AppLanguage.HINDI -> "रोकें"
                                                    AppLanguage.ENGLISH -> "Stop"
                                                }
                                            } else {
                                                when (currentLanguage) {
                                                    AppLanguage.BENGALI -> "🔊 শুনুন"
                                                    AppLanguage.HINDI -> "🔊 सुनें"
                                                    AppLanguage.ENGLISH -> "🔊 Listen"
                                                }
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Quick Questions Chips
                        item {
                            Text(
                                text = when (currentLanguage) {
                                    AppLanguage.BENGALI -> "সাধারণ প্রশ্ন (ট্যাপ করে জিজ্ঞাসা করুন):"
                                    AppLanguage.HINDI -> "सामान्य प्रश्न (टैप करके पूछें):"
                                    AppLanguage.ENGLISH -> "Common Questions (tap to ask):"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = AgriTextSecondary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                quickQuestions.forEach { q ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("quick_question_${q.take(10)}"),
                                        onClick = { executeQuery(q, null) },
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "💬 $q",
                                            modifier = Modifier.padding(12.dp),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AgriTextPrimary,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(persistedMessages, key = { it.id }) { msg ->
                        val isAi = msg.sender != "user"
                        val citations = remember(msg.sourcesJson) { AiCitationsCodec.decode(msg.sourcesJson) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isAi) Arrangement.Start else Arrangement.End
                        ) {
                            if (isAi && msg.isError) {
                                Box(modifier = Modifier.fillMaxWidth(0.95f)) {
                                    AiErrorRecoveryCard(
                                        userMessage = msg.text,
                                        currentLanguage = currentLanguage,
                                        retryAllowed = true,
                                        onRetry = {
                                            val retryPrompt = msg.searchQuery.ifBlank { lastFailedRetryQuery ?: "" }
                                            if (retryPrompt.isNotBlank() || lastFailedBitmap != null) {
                                                executeQuery(
                                                    queryText = retryPrompt,
                                                    bitmapToSend = lastFailedBitmap,
                                                    isRetryWithoutDuplicateUserMessage = true,
                                                    allowMismatchCheck = false
                                                )
                                            }
                                        },
                                        onOpenExperts = onOpenExperts
                                    )
                                }
                            } else {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth(if (isAi) 0.94f else 0.85f)
                                        .testTag("chat_bubble_${msg.id}"),
                                    shape = RoundedCornerShape(
                                        topStart = 16.dp,
                                        topEnd = 16.dp,
                                        bottomStart = if (isAi) 4.dp else 16.dp,
                                        bottomEnd = if (isAi) 16.dp else 4.dp
                                    ),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isAi) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    border = if (isAi) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isAi) "🤖 SATHI AI" else when (currentLanguage) {
                                                    AppLanguage.BENGALI -> "কৃষক (আপনি)"
                                                    AppLanguage.HINDI -> "किसान (आप)"
                                                    AppLanguage.ENGLISH -> "Farmer (You)"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isAi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            if (isAi) {
                                                AiProviderBadge(
                                                    providerUsed = msg.providerUsed,
                                                    fallbackUsed = msg.fallbackUsed,
                                                    modelUsed = msg.modelUsed,
                                                    fromCache = msg.id == lastMessageFromCacheId
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isAi) AgriTextPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                            lineHeight = 23.sp
                                        )

                                        if (isAi && citations.isNotEmpty()) {
                                            AiCitationsSection(
                                                citations = citations,
                                                currentLanguage = currentLanguage,
                                                onOpenUrl = { url -> openCitationUrl(context, url, currentLanguage) }
                                            )
                                        }

                                        if (isAi && msg.text.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Button(
                                                onClick = { toggleSpeak(msg.id, msg.text) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (speakingMessageId == msg.id) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = if (speakingMessageId == msg.id) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("tts_btn_${msg.id}")
                                            ) {
                                                Icon(
                                                    imageVector = if (speakingMessageId == msg.id) Icons.Default.Stop else Icons.Default.VolumeUp,
                                                    contentDescription = "Read Aloud",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (speakingMessageId == msg.id) {
                                                        when (currentLanguage) {
                                                            AppLanguage.BENGALI -> "থামান"
                                                            AppLanguage.HINDI -> "रोकें"
                                                            AppLanguage.ENGLISH -> "Stop"
                                                        }
                                                    } else {
                                                        when (currentLanguage) {
                                                            AppLanguage.BENGALI -> "🔊 শুনুন"
                                                            AppLanguage.HINDI -> "🔊 सुनें"
                                                            AppLanguage.ENGLISH -> "🔊 Listen"
                                                        }
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            AiMessageUtilityBar(
                                                messageId = msg.id,
                                                feedbackVote = msg.feedbackVote,
                                                currentLanguage = currentLanguage,
                                                onCopy = { copyTextToClipboard(context, "Krishak AI", msg.text, currentLanguage) },
                                                onShare = { shareAiText(context, "Krishak AI Advice", msg.text, currentLanguage) },
                                                onRetry = if (msg.searchQuery.isNotBlank()) {
                                                    {
                                                        executeQuery(
                                                            queryText = msg.searchQuery,
                                                            bitmapToSend = null,
                                                            isRetryWithoutDuplicateUserMessage = true,
                                                            allowMismatchCheck = false
                                                        )
                                                    }
                                                } else null,
                                                onFeedback = { helpful ->
                                                    val vote = if (helpful) 1 else -1
                                                    coroutineScope.launch {
                                                        dao.updateMessageFeedback(msg.id, effectiveUserId, vote)
                                                        adminRepo.submitFeedback(
                                                            userId = effectiveUserId,
                                                            assistantMode = FARMER_AI_TYPE,
                                                            cropId = msg.cropId.ifBlank { activeCropId },
                                                            providerUsed = msg.providerUsed,
                                                            helpful = helpful,
                                                            messagePreview = msg.text
                                                        )
                                                    }
                                                    val toastMsg = if (helpful) {
                                                        when (currentLanguage) {
                                                            AppLanguage.BENGALI -> "ধন্যবাদ! আপনার মূল্যায়ন সংরক্ষিত হয়েছে।"
                                                            AppLanguage.HINDI -> "धन्यवाद! आपकी प्रतिक्रिया सुरक्षित कर ली गई है।"
                                                            AppLanguage.ENGLISH -> "Thank you! Your feedback has been saved."
                                                        }
                                                    } else {
                                                        when (currentLanguage) {
                                                            AppLanguage.BENGALI -> "মূল্যায়ন সংরক্ষিত হয়েছে। প্রয়োজনে বিশেষজ্ঞের পরামর্শ নিন।"
                                                            AppLanguage.HINDI -> "प्रतिक्रिया सहेजी गई। आवश्यकता हो तो कृषि विशेषज्ञ से सलाह लें।"
                                                            AppLanguage.ENGLISH -> "Feedback recorded. Consider consulting a verified expert below."
                                                        }
                                                    }
                                                    Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                                                },
                                                isSpeaking = speakingMessageId == msg.id,
                                                onToggleSpeak = { toggleSpeak(msg.id, msg.text) },
                                                isBookmarked = msg.isBookmarked,
                                                onToggleBookmark = {
                                                    val next = !msg.isBookmarked
                                                    coroutineScope.launch {
                                                        dao.setMessageBookmarked(msg.id, effectiveUserId, next)
                                                    }
                                                    val savedToast = if (next) {
                                                        when (currentLanguage) {
                                                            AppLanguage.BENGALI -> "উত্তরটি সংরক্ষিত হয়েছে"
                                                            AppLanguage.HINDI -> "उत्तर सहेजा गया"
                                                            AppLanguage.ENGLISH -> "Answer saved"
                                                        }
                                                    } else {
                                                        when (currentLanguage) {
                                                            AppLanguage.BENGALI -> "সংরক্ষিত তালিকা থেকে সরানো হয়েছে"
                                                            AppLanguage.HINDI -> "सहेजी गई सूची से हटाया गया"
                                                            AppLanguage.ENGLISH -> "Removed from Saved"
                                                        }
                                                    }
                                                    Toast.makeText(context, savedToast, Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    lastQuotaExhaustedMsg?.let { quotaMsg ->
                        item(key = "quota_offline_card") {
                            QuotaExhaustedOfflineCard(
                                userMessage = quotaMsg,
                                currentLanguage = currentLanguage,
                                onOpenSoilInterpreter = { showSoilDialog = true },
                                onOpenExperts = onOpenExperts,
                                onDismiss = { lastQuotaExhaustedMsg = null }
                            )
                        }
                    }

                    if (isGenerating) {
                        item(key = "streaming_bubble") {
                            Card(
                                modifier = Modifier.fillMaxWidth(0.92f),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, RoyalBorder)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = RoyalSoftGold)
                                        Text(
                                            text = when (currentLanguage) {
                                                AppLanguage.BENGALI -> "Krishak AI বিশ্লেষণ করছে..."
                                                AppLanguage.HINDI -> "Krishak AI विश्लेषण कर रहा है..."
                                                AppLanguage.ENGLISH -> "Krishak AI is analyzing..."
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = RoyalSoftGold
                                        )
                                    }
                                    if (streamingText.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = streamingText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AgriTextPrimary,
                                            lineHeight = 21.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isGenerating && matchedExperts.isNotEmpty() && persistedMessages.isNotEmpty()) {
                        item(key = "matched_experts") {
                            MatchedExpertsSuggestionCard(
                                experts = matchedExperts,
                                currentLanguage = currentLanguage,
                                onOpenExperts = {
                                    if (onReferToExperts != null) {
                                        showExpertConsentDialog = true
                                    } else {
                                        onOpenExperts()
                                    }
                                }
                            )
                        }
                    }
                }

                if (showExpertConsentDialog) {
                    val lastUserQ = persistedMessages.lastOrNull { it.sender == "user" }?.text.orEmpty()
                    val lastAiAns = persistedMessages.lastOrNull { it.sender != "user" && !it.isError }?.text.orEmpty()
                    val summaryText = buildString {
                        if (lastUserQ.isNotBlank()) append("Farmer Question: $lastUserQ\n")
                        if (lastAiAns.isNotBlank()) append("AI Summary: ${lastAiAns.take(350)}")
                    }
                    ExpertReferralConsentDialog(
                        currentLanguage = currentLanguage,
                        cropName = activeCrop?.getName(currentLanguage).orEmpty(),
                        summaryPreview = summaryText,
                        hasPhotoAttachment = false,
                        suggestedCategory = matchedExperts.firstOrNull()?.category ?: ExpertCategories.PLANT_DISEASE,
                        sourceScreen = "KRISHAK_AI",
                        onDismiss = { showExpertConsentDialog = false },
                        onConfirmReferral = { draft ->
                            showExpertConsentDialog = false
                            onReferToExperts?.invoke(draft) ?: onOpenExperts()
                        }
                    )
                }

                // Stop Generation Control
                if (isGenerating) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        OutlinedButton(
                            onClick = {
                                activeGenerationJob?.cancel()
                                isGenerating = false
                                streamingText = ""
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("krishak_ai_stop_btn")
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.BENGALI -> "থামুন"
                                    AppLanguage.HINDI -> "रोकें"
                                    AppLanguage.ENGLISH -> "Stop"
                                },
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Image Attachment Preview
                if (attachedBitmap != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, RoyalGold, RoundedCornerShape(8.dp))
                        ) {
                            Image(
                                bitmap = attachedBitmap!!.asImageBitmap(),
                                contentDescription = "Attached leaf photo",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "ছবি সংযুক্ত করা হয়েছে"
                                AppLanguage.HINDI -> "फ़ोटो संलग्न की गई"
                                AppLanguage.ENGLISH -> "Crop photo attached"
                            },
                            fontSize = 12.sp,
                            color = RoyalSoftGold,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { attachedBitmap = null },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove image", tint = RoyalTextSecondary)
                        }
                    }
                }

                // Input Bar (Camera + Gallery + Text + Voice + Send)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { launchCameraSafely() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("krishak_ai_camera_btn")
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = "Capture Photo", tint = RoyalSoftGold)
                        }
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("krishak_ai_gallery_btn")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = "Pick Gallery Photo", tint = RoyalSoftGold)
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_input_text_field"),
                            placeholder = {
                                Text(
                                    text = when (currentLanguage) {
                                        AppLanguage.BENGALI -> "বাংলায় কৃষি প্রশ্ন লিখুন..."
                                        AppLanguage.HINDI -> "हिंदी में कृषि प्रश्न लिखें..."
                                        AppLanguage.ENGLISH -> "Ask farming question..."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AgriTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Medium,
                                color = AgriTextPrimary
                            ),
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { executeQuery(inputText, attachedBitmap) })
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        IconButton(
                            onClick = { launchVoiceInput() },
                            modifier = Modifier
                                .size(48.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                                .testTag("ai_mic_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice Dictation",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        val canSend = (inputText.isNotBlank() || attachedBitmap != null) && !isGenerating
                        IconButton(
                            onClick = { executeQuery(inputText, attachedBitmap) },
                            enabled = canSend,
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    if (canSend) AgriGreenPrimary else MaterialTheme.colorScheme.surfaceVariant,
                                    CircleShape
                                )
                                .testTag("ai_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Crop-Isolated History Sheet
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = RoyalGreenSecondaryBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "💬 পূর্ববর্তী কৃষি আলোচনা"
                            AppLanguage.HINDI -> "💬 पिछली कृषि बातचीत"
                            AppLanguage.ENGLISH -> "💬 Saved Crop Consultations"
                        },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = RoyalTextPrimary
                    )
                    Button(
                        onClick = { startNewSessionForCrop(activeCrop) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "নতুন"
                                AppLanguage.HINDI -> "नया"
                                AppLanguage.ENGLISH -> "New"
                            },
                            fontSize = 12.sp
                        )
                    }
                }
                HorizontalDivider(color = RoyalBorder)
                if (sessions.isEmpty()) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "কোনো সংরক্ষিত আলোচনা নেই"
                            AppLanguage.HINDI -> "कोई सहेजी गई बातचीत नहीं है"
                            AppLanguage.ENGLISH -> "No saved consultations yet"
                        },
                        color = RoyalTextSecondary,
                        modifier = Modifier.padding(24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp, max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(sessions, key = { it.id }) { sess ->
                            val isSelected = sess.id == currentSessionId
                            val sessCrop = CropContextResolver.resolveByCropIdOrName(sess.cropId)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        activeCrop = sessCrop
                                        currentSessionId = sess.id
                                        showHistorySheet = false
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) RoyalGreenEmerald else RoyalGreenCardBg
                                ),
                                border = BorderStroke(1.dp, if (isSelected) RoyalGold else RoyalBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sess.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = RoyalTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = sessCrop?.getName(currentLanguage) ?: when (currentLanguage) {
                                                AppLanguage.BENGALI -> "সাধারণ কৃষি"
                                                AppLanguage.HINDI -> "सामान्य कृषि"
                                                AppLanguage.ENGLISH -> "General Farming"
                                            },
                                            fontSize = 11.sp,
                                            color = RoyalSoftGold
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                dao.deleteSession(sess.id, effectiveUserId)
                                                dao.deleteMessagesForSession(sess.id, effectiveUserId)
                                                if (sess.id == currentSessionId) currentSessionId = null
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = RoyalTextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // All Master Crops Picker Sheet
    if (showCropPickerSheet) {
        val filteredCrops = remember(cropSearchQuery) {
            val q = cropSearchQuery.trim().lowercase()
            if (q.isBlank()) CropMasterDatabase.crops.take(60)
            else CropMasterDatabase.crops.filter {
                it.nameEn.contains(q, true) || it.nameBn.contains(q, true) ||
                    it.nameHi.contains(q, true) || it.cropId.contains(q, true)
            }.take(60)
        }
        ModalBottomSheet(
            onDismissRequest = { showCropPickerSheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = RoyalGreenSecondaryBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "🌾 ফসল নির্বাচন করুন"
                        AppLanguage.HINDI -> "🌾 फसल चुनें"
                        AppLanguage.ENGLISH -> "🌾 Select Crop Context"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = RoyalTextPrimary
                )
                OutlinedTextField(
                    value = cropSearchQuery,
                    onValueChange = { cropSearchQuery = it },
                    placeholder = { Text("Search Potato, Rice, Tomato, Tea...", color = RoyalTextSecondary) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RoyalInputBg, RoundedCornerShape(12.dp))
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredCrops, key = { it.cropId }) { crop ->
                        Card(
                            onClick = {
                                activeCrop = crop
                                pendingCropMismatch = null
                                showCropPickerSheet = false
                            },
                            colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                            border = BorderStroke(1.dp, RoyalBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "${crop.iconEmoji} ${crop.getName(currentLanguage)} (${crop.cropId})",
                                color = RoyalTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showSoilDialog) {
        SathiSoilInterpreterDialog(
            currentLanguage = currentLanguage,
            activeCrop = activeCrop,
            savedReports = savedSoilReports,
            onDismiss = { showSoilDialog = false },
            onSaveOffline = { input ->
                coroutineScope.launch {
                    adminRepo.saveSoilReport(effectiveUserId, input, currentLanguage)
                }
            },
            onAskSathiAi = { input, interp ->
                showSoilDialog = false
                val cropLabel = activeCrop?.getName(currentLanguage) ?: input.plotName.ifBlank { "My Farm" }
                val prompt = when (currentLanguage) {
                    AppLanguage.BENGALI -> "আমার মাটি পরীক্ষার রিপোর্ট (${cropLabel}) বিশ্লেষণ করে নিরাপদ জৈব ও সার ব্যবস্থাপনা পরামর্শ দিন।"
                    AppLanguage.HINDI -> "मेरी मृदा परीक्षण रिपोर्ट (${cropLabel}) का विश्लेषण करके सुरक्षित जैविक व पोषण सलाह दें।"
                    AppLanguage.ENGLISH -> "Please explain my Soil Health Report for $cropLabel and suggest safe organic and nutrient management steps."
                }
                executeQuery(
                    queryText = prompt,
                    bitmapToSend = null,
                    allowMismatchCheck = false,
                    targetCrop = activeCrop,
                    extraGroundOverride = interp.summaryPromptBlock
                )
            }
        )
    }

    if (showSavedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSavedSheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = RoyalGreenSecondaryBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .testTag("sathi_saved_sheet"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "🔖 সংরক্ষিত কৃষি পরামর্শ (${bookmarkedMessages.size})"
                        AppLanguage.HINDI -> "🔖 सहेजी गई कृषि सलाह (${bookmarkedMessages.size})"
                        AppLanguage.ENGLISH -> "🔖 Saved SATHI AI Answers (${bookmarkedMessages.size})"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = RoyalTextPrimary
                )
                HorizontalDivider(color = RoyalBorder)
                if (bookmarkedMessages.isEmpty()) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "এখনো কোনো উত্তর সংরক্ষণ করা হয়নি। যেকোনো উত্তরের বুকমার্ক আইকনে ট্যাপ করুন।"
                            AppLanguage.HINDI -> "अभी कोई उत्तर सहेजा नहीं गया है। किसी भी उत्तर पर बुकमार्क आइकन टैप करें।"
                            AppLanguage.ENGLISH -> "No saved answers yet. Tap the bookmark icon on any AI reply to save it for offline reading."
                        },
                        color = RoyalTextSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(bookmarkedMessages, key = { it.id }) { saved ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                                border = BorderStroke(1.dp, RoyalBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (saved.searchQuery.isNotBlank()) {
                                        Text(
                                            text = "Q: ${saved.searchQuery}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = RoyalSoftGold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = saved.text,
                                        fontSize = 13.sp,
                                        color = RoyalTextPrimary,
                                        lineHeight = 19.sp
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        TextButton(
                                            onClick = { toggleSpeak("saved_${saved.id}", saved.text) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = if (speakingMessageId == "saved_${saved.id}") "Stop" else "🔊 Listen",
                                                color = RoyalSoftGold,
                                                fontSize = 12.sp
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    dao.setMessageBookmarked(saved.id, effectiveUserId, false)
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Remove", color = RoyalTextSecondary, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showClearChatDialog) {
        AlertDialog(
            onDismissRequest = { showClearChatDialog = false },
            containerColor = RoyalGreenCardBg,
            titleContentColor = RoyalSoftGold,
            textContentColor = RoyalTextPrimary,
            modifier = Modifier.testTag("sathi_clear_chat_dialog"),
            title = {
                Text(
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "বর্তমান আলোচনা মুছে ফেলবেন?"
                        AppLanguage.HINDI -> "वर्तमान बातचीत साफ़ करें?"
                        AppLanguage.ENGLISH -> "Clear Current Chat?"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "এই সেশনের বার্তাগুলো মুছে ফেলা হবে (সংরক্ষিত বুকমার্ক ও মাটি রিপোর্ট অক্ষত থাকবে)।"
                        AppLanguage.HINDI -> "इस सत्र के संदेश हटा दिए जाएंगे (सहेजे गए बुकमार्क व मृदा रिपोर्ट सुरक्षित रहेंगे)।"
                        AppLanguage.ENGLISH -> "Messages in the active chat will be removed. Saved bookmarks and Soil Health reports remain safe."
                    },
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sId = currentSessionId
                        showClearChatDialog = false
                        if (sId != null) {
                            coroutineScope.launch {
                                dao.deleteMessagesForSession(sId, effectiveUserId)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("sathi_confirm_clear_chat_btn")
                ) {
                    Text(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "মুছুন"
                            AppLanguage.HINDI -> "साफ़ करें"
                            AppLanguage.ENGLISH -> "Clear"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearChatDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "বাতিল"
                            AppLanguage.HINDI -> "रद्द करें"
                            AppLanguage.ENGLISH -> "Cancel"
                        },
                        color = RoyalTextSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun SathiSoilInterpreterDialog(
    currentLanguage: AppLanguage,
    activeCrop: MasterCrop?,
    savedReports: List<SoilHealthReportEntity>,
    onDismiss: () -> Unit,
    onSaveOffline: (SoilHealthInput) -> Unit,
    onAskSathiAi: (SoilHealthInput, SoilHealthInterpretation) -> Unit
) {
    var plotName by remember { mutableStateOf("") }
    var soilType by remember { mutableStateOf("") }
    var phText by remember { mutableStateOf("") }
    var ecText by remember { mutableStateOf("") }
    var ocText by remember { mutableStateOf("") }
    var nText by remember { mutableStateOf("") }
    var pText by remember { mutableStateOf("") }
    var kText by remember { mutableStateOf("") }
    var sText by remember { mutableStateOf("") }
    var znText by remember { mutableStateOf("") }
    var bText by remember { mutableStateOf("") }
    var feText by remember { mutableStateOf("") }
    var labName by remember { mutableStateOf("") }
    var latestInterp by remember { mutableStateOf<SoilHealthInterpretation?>(null) }

    fun buildInput() = SoilHealthInput(
        plotName = plotName.trim().ifBlank { "My Farm Plot" },
        cropId = activeCrop?.cropId.orEmpty(),
        soilType = soilType.trim(),
        ph = phText.trim().toDoubleOrNull(),
        ecDsM = ecText.trim().toDoubleOrNull(),
        organicCarbonPct = ocText.trim().toDoubleOrNull(),
        nitrogenKgHa = nText.trim().toDoubleOrNull(),
        phosphorusKgHa = pText.trim().toDoubleOrNull(),
        potassiumKgHa = kText.trim().toDoubleOrNull(),
        sulphurPpm = sText.trim().toDoubleOrNull(),
        zincPpm = znText.trim().toDoubleOrNull(),
        boronPpm = bText.trim().toDoubleOrNull(),
        ironPpm = feText.trim().toDoubleOrNull(),
        labName = labName.trim()
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = RoyalGreenCardBg,
            contentColor = RoyalTextPrimary,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .testTag("sathi_soil_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.BENGALI -> "🧪 মাটির স্বাস্থ্য কার্ড বিশ্লেষক (ICAR)"
                        AppLanguage.HINDI -> "🧪 मृदा स्वास्थ्य कार्ड विश्लेषक (ICAR)"
                        AppLanguage.ENGLISH -> "🧪 Soil Health Card Interpreter (ICAR)"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = RoyalSoftGold
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "যে পরীক্ষাগুলো রিপোর্টে আছে শুধু সেগুলো লিখুন; ফাঁকা ঘর NOT_TESTED হিসেবে থাকবে।"
                            AppLanguage.HINDI -> "केवल वे मान दर्ज करें जो लैब रिपोर्ट में हैं; खाली मान NOT_TESTED रहेंगे।"
                            AppLanguage.ENGLISH -> "Enter only parameters printed on your lab card. Blank fields stay NOT_TESTED and are never guessed."
                        },
                        fontSize = 11.5.sp,
                        color = RoyalTextSecondary
                    )
                    latestInterp?.let { interp ->
                        Surface(
                            color = RoyalGreenSecondaryBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().testTag("sathi_soil_result_box")
                        ) {
                            Text(
                                text = interp.localizedReport,
                                fontSize = 11.5.sp,
                                color = RoyalTextPrimary,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = plotName,
                        onValueChange = { plotName = it },
                        label = { Text("Plot / Garden Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("sathi_soil_plot_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = phText,
                            onValueChange = { phText = it },
                            label = { Text("pH") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).widthIn(min = 0.dp).testTag("sathi_soil_ph_input")
                        )
                        OutlinedTextField(
                            value = ecText,
                            onValueChange = { ecText = it },
                            label = { Text("EC (dS/m)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).widthIn(min = 0.dp).testTag("sathi_soil_ec_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = ocText,
                            onValueChange = { ocText = it },
                            label = { Text("OC %") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).widthIn(min = 0.dp).testTag("sathi_soil_oc_input")
                        )
                        OutlinedTextField(
                            value = nText,
                            onValueChange = { nText = it },
                            label = { Text("N (kg/ha)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).widthIn(min = 0.dp).testTag("sathi_soil_n_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = pText,
                            onValueChange = { pText = it },
                            label = { Text("P (kg/ha)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).widthIn(min = 0.dp).testTag("sathi_soil_p_input")
                        )
                        OutlinedTextField(
                            value = kText,
                            onValueChange = { kText = it },
                            label = { Text("K (kg/ha)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).widthIn(min = 0.dp).testTag("sathi_soil_k_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = sText,
                            onValueChange = { sText = it },
                            label = { Text("S (ppm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).widthIn(min = 0.dp).testTag("sathi_soil_s_input")
                        )
                        OutlinedTextField(
                            value = znText,
                            onValueChange = { znText = it },
                            label = { Text("Zn (ppm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).widthIn(min = 0.dp).testTag("sathi_soil_zn_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = bText,
                            onValueChange = { bText = it },
                            label = { Text("B (ppm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).widthIn(min = 0.dp).testTag("sathi_soil_b_input")
                        )
                        OutlinedTextField(
                            value = feText,
                            onValueChange = { feText = it },
                            label = { Text("Fe (ppm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).widthIn(min = 0.dp).testTag("sathi_soil_fe_input")
                        )
                    }
                    OutlinedTextField(
                        value = soilType,
                        onValueChange = { soilType = it },
                        label = { Text("Soil Type (Loam / Clay / Sandy)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = labName,
                        onValueChange = { labName = it },
                        label = { Text("Testing Lab / KVK Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("sathi_soil_lab_input")
                    )

                    if (latestInterp == null && savedReports.isNotEmpty()) {
                        Text(
                            text = "Recent Saved Reports:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = RoyalSoftGold
                        )
                        savedReports.take(2).forEach { rep ->
                            Surface(
                                color = RoyalGreenSecondaryBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, RoyalBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${rep.plotName}: ${rep.interpretationSummary.take(180)}",
                                    fontSize = 11.sp,
                                    color = RoyalTextSecondary,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "বন্ধ করুন"
                                AppLanguage.HINDI -> "बंद करें"
                                AppLanguage.ENGLISH -> "Close"
                            },
                            color = RoyalTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val inp = buildInput()
                            val interp = SoilHealthInterpreter.interpret(inp, currentLanguage)
                            latestInterp = interp
                            onSaveOffline(inp)
                        },
                        border = BorderStroke(1.dp, RoyalGold),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("sathi_soil_interpret_btn")
                    ) {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "অফলাইন বিশ্লেষণ"
                                AppLanguage.HINDI -> "ऑफ़लाइन जांच"
                                AppLanguage.ENGLISH -> "Interpret"
                            },
                            color = RoyalSoftGold,
                            fontSize = 12.sp
                        )
                    }
                    Button(
                        onClick = {
                            val inp = buildInput()
                            val interp = SoilHealthInterpreter.interpret(inp, currentLanguage)
                            onSaveOffline(inp)
                            onAskSathiAi(inp, interp)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("sathi_soil_ask_ai_btn")
                    ) {
                        Text(
                            when (currentLanguage) {
                                AppLanguage.BENGALI -> "SATHI AI-কে বলুন"
                                AppLanguage.HINDI -> "SATHI AI से पूछें"
                                AppLanguage.ENGLISH -> "Ask AI"
                            },
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

