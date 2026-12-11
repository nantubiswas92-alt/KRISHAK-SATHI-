package com.example.ui.connect

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.ConnectContextType
import com.example.data.remote.ConnectRepository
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatThreadScreen(
    conversationId: String,
    currentUserId: String,
    currentUserName: String,
    currentLanguage: AppLanguage,
    repository: ConnectRepository,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val conversation by repository.observeConversation(conversationId).collectAsState(initial = null)
    val messages by repository.observeMessages(conversationId).collectAsState(initial = emptyList())
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> selectedPhotoUri = uri }

    LaunchedEffect(conversationId, messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
        repository.markConversationRead(conversationId)
    }

    val otherId = conversation?.counterpartyId(currentUserId).orEmpty()
    val otherName = conversation?.counterpartyName(currentUserId) ?: when (currentLanguage) {
        AppLanguage.BENGALI -> "সরাসরি কথোপকথন"
        AppLanguage.HINDI -> "सीधी बातचीत"
        AppLanguage.ENGLISH -> "Direct Conversation"
    }
    val otherRole = conversation?.counterpartyRole(currentUserId).orEmpty()
    val blockedByMe = conversation?.blockedByMe(currentUserId) == true
    val isBlocked = conversation?.chatBlocked() == true

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = RoyalGreenPrimaryBg,
        topBar = {
            Surface(color = RoyalGreenSecondaryBg, border = BorderStroke(1.dp, RoyalBorder)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("connect_chat_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                        Text(
                            text = otherName,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = listOfNotNull(
                            otherRole.takeIf { it.isNotBlank() },
                            conversation?.contextTitle?.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                color = RoyalSoftGold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = { showBlockDialog = true },
                        modifier = Modifier.size(48.dp).testTag("connect_chat_block_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = "Block or Unblock user",
                            tint = if (blockedByMe) Color(0xFFFF8A80) else RoyalSoftGold
                        )
                    }
                    IconButton(
                        onClick = { showReportDialog = true },
                        modifier = Modifier.size(48.dp).testTag("connect_chat_report_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = "Report conversation",
                            tint = RoyalSoftGold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            conversation?.let { conv ->
                if (conv.contextType.isNotBlank() || conv.contextTitle.isNotBlank()) {
                    Surface(
                        color = RoyalGreenCardBg,
                        border = BorderStroke(1.dp, RoyalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = RoyalGreenEmerald, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = ConnectContextType.label(conv.contextType, currentLanguage),
                                    color = RoyalSoftGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (conv.contextTitle.isNotBlank()) {
                                Text(
                                    text = conv.contextTitle,
                                    color = RoyalTextPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (isBlocked) {
                Surface(
                    color = Color(0xFF4A1818),
                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.BENGALI -> "এই কথোপকথন ব্লক করা হয়েছে।"
                                AppLanguage.HINDI -> "यह बातचीत ब्लॉक कर दी गई है।"
                                AppLanguage.ENGLISH -> "This conversation is blocked."
                            },
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (blockedByMe && otherId.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        repository.unblockUser(otherId, conversationId)
                                    }
                                }
                            ) {
                                Text(
                                    text = when (currentLanguage) {
                                        AppLanguage.BENGALI -> "আনব্লক"
                                        AppLanguage.HINDI -> "अनब्लॉक"
                                        AppLanguage.ENGLISH -> "Unblock"
                                    },
                                    color = RoyalSoftGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = RoyalGreenCardBg),
                            border = BorderStroke(1.dp, RoyalBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (currentLanguage) {
                                    AppLanguage.BENGALI -> "এখনও কোনো বার্তা পাঠানো হয়নি। নিচে লিখে সরাসরি কথা শুরু করুন।"
                                    AppLanguage.HINDI -> "अभी तक कोई संदेश नहीं है। नीचे लिखकर सीधे बात शुरू करें।"
                                    AppLanguage.ENGLISH -> "No messages yet. Type below to start a direct conversation."
                                },
                                color = RoyalTextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(messages, key = { it.id.ifBlank { it.clientCreatedAtMillis.toString() } }) { msg ->
                        ChatMessageBubble(msg = msg, isMine = msg.senderId == currentUserId)
                    }
                }
            }

            if (selectedPhotoUri != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .background(RoyalGreenSecondaryBg)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when (currentLanguage) {
                            AppLanguage.BENGALI -> "ছবি সংযুক্ত করা হয়েছে"
                            AppLanguage.HINDI -> "फ़ोटो संलग्न किया गया"
                            AppLanguage.ENGLISH -> "Photo attached"
                        },
                        color = RoyalSoftGold,
                        fontSize = 12.sp
                    )
                    IconButton(onClick = { selectedPhotoUri = null }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Remove photo", tint = Color.White)
                    }
                }
            }

            Surface(color = RoyalGreenSecondaryBg, border = BorderStroke(1.dp, RoyalBorder)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isBlocked && !isSending,
                        modifier = Modifier.size(48.dp).testTag("connect_chat_attach_photo_btn")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Attach photo", tint = RoyalSoftGold)
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        enabled = !isBlocked && !isSending,
                        placeholder = {
                            Text(
                                text = when (currentLanguage) {
                                    AppLanguage.BENGALI -> "বার্তা লিখুন..."
                                    AppLanguage.HINDI -> "संदेश लिखें..."
                                    AppLanguage.ENGLISH -> "Write a message..."
                                },
                                color = RoyalTextSecondary,
                                fontSize = 13.sp
                            )
                        },
                        colors = royalOutlinedTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        maxLines = 4,
                        modifier = Modifier.weight(1f).testTag("connect_chat_message_input")
                    )

                    Button(
                        onClick = {
                            if (isSending || isBlocked) return@Button
                            isSending = true
                            scope.launch {
                                try {
                                    repository.sendMessage(
                                        conversationId = conversationId,
                                        senderName = currentUserName,
                                        text = inputText,
                                        attachmentUri = selectedPhotoUri
                                    ).onSuccess {
                                        inputText = ""
                                        selectedPhotoUri = null
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Failed to send", Toast.LENGTH_SHORT).show()
                                    }
                                } catch (ce: CancellationException) {
                                    throw ce
                                } finally {
                                    isSending = false
                                }
                            }
                        },
                        enabled = !isBlocked && !isSending && (inputText.isNotBlank() || selectedPhotoUri != null),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("connect_chat_send_btn")
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = RoyalSoftGold, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                        }
                    }
                }
            }
        }
    }

    if (showBlockDialog && otherId.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            containerColor = RoyalGreenCardBg,
            titleContentColor = RoyalGold,
            textContentColor = RoyalTextPrimary,
            title = {
                Text(
                    if (blockedByMe) {
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "ব্যবহারকারী আনব্লক করবেন?"
                            AppLanguage.HINDI -> "उपयोगकर्ता अनब्लॉक करें?"
                            AppLanguage.ENGLISH -> "Unblock User?"
                        }
                    } else {
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "ব্যবহারকারীকে ব্লক করবেন?"
                            AppLanguage.HINDI -> "उपयोगकर्ता को ब्लॉक करें?"
                            AppLanguage.ENGLISH -> "Block User?"
                        }
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (blockedByMe) {
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "আপনি পুনরায় $otherName-এর সাথে চ্যাট করতে পারবেন।"
                            AppLanguage.HINDI -> "आप फिर से $otherName के साथ चैट कर सकेंगे।"
                            AppLanguage.ENGLISH -> "You will be able to chat with $otherName again."
                        }
                    } else {
                        when (currentLanguage) {
                            AppLanguage.BENGALI -> "ব্লক করলে $otherName আর আপনাকে এই চ্যাটে বার্তা পাঠাতে পারবেন না।"
                            AppLanguage.HINDI -> "ब्लॉक करने पर $otherName आपको इस चैट में संदेश नहीं भेज पाएंगे।"
                            AppLanguage.ENGLISH -> "Blocking stops $otherName from sending messages in this conversation."
                        }
                    },
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val res = if (blockedByMe) {
                                repository.unblockUser(otherId, conversationId)
                            } else {
                                repository.blockUser(otherId, otherName, conversationId)
                            }
                            res.onFailure { Toast.makeText(context, it.message ?: "Action failed", Toast.LENGTH_SHORT).show() }
                            showBlockDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (blockedByMe) "Unblock" else "Confirm Block", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showBlockDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel", color = RoyalTextSecondary)
                }
            }
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = RoyalGreenCardBg,
            titleContentColor = RoyalGold,
            textContentColor = RoyalTextPrimary,
            title = {
                Text(
                    when (currentLanguage) {
                        AppLanguage.BENGALI -> "চ্যাট বা ব্যবহারকারী রিপোর্ট করুন"
                        AppLanguage.HINDI -> "चैट या उपयोगकर्ता की रिपोर्ट करें"
                        AppLanguage.ENGLISH -> "Report Conversation"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    label = { Text("Reason (min 8 chars)") },
                    colors = royalOutlinedTextFieldColors(),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repository.reportPartnerOrChat(
                                targetType = "CONNECT_CHAT",
                                targetId = conversationId,
                                targetName = otherName,
                                targetOwnerUserId = otherId,
                                reasonCode = "CHAT_ABUSE_OR_SCAM",
                                description = reportReason,
                                reporterName = currentUserName
                            ).onSuccess {
                                Toast.makeText(context, "Report submitted to Admin Moderation", Toast.LENGTH_SHORT).show()
                                reportReason = ""
                                showReportDialog = false
                            }.onFailure {
                                Toast.makeText(context, it.message ?: "Report failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGreenEmerald, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Submit Report", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showReportDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel", color = RoyalTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ChatMessageBubble(msg: ChatMessage, isMine: Boolean) {
    val timeText = remember(msg.clientCreatedAtMillis) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(msg.clientCreatedAtMillis))
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isMine) RoyalGreenEmerald else RoyalGreenCardBg,
            border = BorderStroke(1.dp, if (isMine) RoyalGold.copy(alpha = 0.55f) else RoyalBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!isMine && msg.senderName.isNotBlank()) {
                    Text(
                        text = msg.senderName,
                        color = RoyalSoftGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (msg.attachmentDownloadUrl.isNotBlank()) {
                    AsyncImage(
                        model = msg.attachmentDownloadUrl,
                        contentDescription = msg.attachmentName.ifBlank { "Chat attachment" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else if (msg.attachmentName.isNotBlank()) {
                    Text(
                        text = "📎 ${msg.attachmentName}",
                        color = RoyalSoftGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (msg.text.isNotBlank()) {
                    Text(
                        text = msg.text,
                        color = Color.White,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
                Text(
                    text = timeText,
                    color = RoyalTextSecondary,
                    fontSize = 10.sp
                )
            }
        }
    }
}
