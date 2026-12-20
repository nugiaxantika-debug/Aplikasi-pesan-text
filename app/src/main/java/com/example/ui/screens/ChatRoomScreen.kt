package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.*
import com.example.ui.components.LasakGlassCard
import com.example.ui.components.SmartImage
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalLasakColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatRoomScreen(
    chat: ChatRoom,
    myAccount: UserAccount,
    allChats: List<ChatRoom>,
    publicProfiles: List<PublicProfile>,
    chatRepo: ChatRepository,
    lasakRepo: LasakRepository,
    onBack: () -> Unit,
    onCallStarted: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalLasakColors.current
    val listState = rememberLazyListState()

    val messages by remember(chat.id, myAccount.userId) {
        chatRepo.observeMessages(chat.id, myAccount.userId)
    }.collectAsState(initial = emptyList())

    val profileMap = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val otherProfile = if (chat.type == "DIRECT") {
        val otherId = chat.memberUids.firstOrNull { it != myAccount.userId }
        profileMap[otherId]
    } else null
    val headerTitle = otherProfile?.displayName ?: chat.title.ifBlank { "Obrolan" }

    var messageText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editingTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var actionTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var showAttachBar by remember { mutableStateOf(false) }
    var showStickerBar by remember { mutableStateOf(false) }
    var showGroupMembers by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }

    val quickEmojis = remember { listOf("👍", "❤️", "😂", "🔥", "😮", "🙏") }
    val stickers = remember { listOf("🚀 Mantap!", "🎉 Gas LIVE!", "💎 Premium", "🔥 Keren!", "⚡ Lasak!", "👑 Sultan!") }

    // Mark incoming messages read & scroll to bottom
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
            chatRepo.markMessagesRead(chat.id, messages)
        }
    }

    // Voice recording timer
    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordingSeconds = 0
            while (isRecordingVoice) {
                delay(1000L)
                recordingSeconds++
            }
        }
    }

    // Zero-permission Photo Picker
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            showAttachBar = false
            scope.launch {
                MediaUtils.compressUriToBase64DataUrl(context, uri, maxDimension = 560, quality = 65)
                    .onSuccess { base64 ->
                        chatRepo.sendMessage(chat, myAccount.displayName, "PHOTO", "📷 Foto", mediaData = base64)
                            .onFailure { onShowMessage(it.message ?: "Gagal mengirim foto") }
                    }
                    .onFailure { onShowMessage(it.message ?: "Gagal memproses foto") }
            }
        }
    }

    // Document Picker (SAF)
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            showAttachBar = false
            val fileName = MediaUtils.readFileName(context, uri)
            scope.launch {
                chatRepo.sendMessage(chat, myAccount.displayName, "DOCUMENT", "📄 $fileName", mediaName = fileName)
                    .onFailure { onShowMessage(it.message ?: "Gagal mengirim dokumen") }
            }
        }
    }

    // Audio permission launcher for Voice Note
    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            isRecordingVoice = true
        } else {
            onShowMessage("Izin mikrofon diperlukan untuk merekam pesan suara.")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.clickable { if (chat.type == "GROUP") showGroupMembers = true }
                    ) {
                        UserAvatar(
                            name = headerTitle,
                            avatarData = otherProfile?.avatarData ?: "",
                            size = 38.dp,
                            online = otherProfile?.online
                        )
                        Column {
                            Text(headerTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = when {
                                    chat.type == "GROUP" -> "${chat.memberUids.size} anggota · ketuk kelola"
                                    otherProfile?.online == true -> "Online"
                                    else -> "Offline"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (otherProfile?.online == true) extras.success else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (otherProfile != null) {
                        IconButton(onClick = {
                            scope.launch {
                                chatRepo.startCall(myAccount.displayName, otherProfile.userId, otherProfile.displayName, "VOICE")
                                    .onSuccess(onCallStarted)
                                    .onFailure { onShowMessage(it.message ?: "Gagal memulai panggilan") }
                            }
                        }) {
                            Icon(Icons.Rounded.Call, contentDescription = "Panggilan suara")
                        }
                        IconButton(onClick = {
                            scope.launch {
                                chatRepo.startCall(myAccount.displayName, otherProfile.userId, otherProfile.displayName, "VIDEO")
                                    .onSuccess(onCallStarted)
                                    .onFailure { onShowMessage(it.message ?: "Gagal memulai video call") }
                            }
                        }) {
                            Icon(Icons.Rounded.Videocam, contentDescription = "Panggilan video")
                        }
                    }
                    IconButton(onClick = { showReportDialog = true }) {
                        Icon(Icons.Rounded.Flag, contentDescription = "Laporkan obrolan")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "Belum ada pesan. Kirim sapaan pertama!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderUid == myAccount.userId
                    val isReadByOther = msg.readBy.any { it != msg.senderUid }
                    val groupedReactions = msg.reactions
                        .mapNotNull { it.substringAfter(":", "").takeIf { e -> e.isNotBlank() } }
                        .groupingBy { it }
                        .eachCount()

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (isMine) 18.dp else 4.dp,
                                bottomEnd = if (isMine) 4.dp else 18.dp
                            ),
                            color = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .widthIn(max = 290.dp)
                                .combinedClickable(
                                    onClick = { actionTarget = msg },
                                    onLongClick = { actionTarget = msg }
                                )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                if (!isMine && chat.type == "GROUP") {
                                    Text(
                                        msg.senderName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (msg.forwarded) {
                                    Text(
                                        "↪ Diteruskan",
                                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (msg.replyToText.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                            Text(msg.replyToSender, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                            Text(msg.replyToText, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                if (msg.type == "PHOTO" && msg.mediaData.isNotBlank() && !msg.deleted) {
                                    SmartImage(
                                        data = msg.mediaData,
                                        contentDescription = "Lampiran foto",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 120.dp, max = 210.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                } else if (msg.type == "VOICE" && !msg.deleted) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                    }
                                } else if (msg.type == "DOCUMENT" && !msg.deleted) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                    }
                                } else if (msg.type == "LOCATION" && !msg.deleted) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = extras.liveBadge)
                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                    }
                                } else if (msg.type == "STICKER" && !msg.deleted) {
                                    Text(msg.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontStyle = if (msg.deleted) FontStyle.Italic else FontStyle.Normal
                                        ),
                                        color = if (msg.deleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    modifier = Modifier.align(Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (msg.edited && !msg.deleted) {
                                        Text("diedit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        MediaUtils.formatTime(msg.createdAt?.toDate()?.time ?: 0L),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isMine) {
                                        Icon(
                                            if (isReadByOther) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                            contentDescription = if (isReadByOther) "Dibaca" else "Terkirim",
                                            tint = if (isReadByOther) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (groupedReactions.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                            ) {
                                groupedReactions.forEach { (emoji, count) ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        onClick = { scope.launch { chatRepo.toggleReaction(chat.id, msg, emoji) } }
                                    ) {
                                        Text("$emoji $count", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Reply / Edit quote bar
            if (replyTarget != null || editingTarget != null) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (editingTarget != null) Icons.Rounded.Edit else Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (editingTarget != null) "Mengedit pesan" else "Membalas ${replyTarget?.senderName}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                editingTarget?.text ?: replyTarget?.text ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { replyTarget = null; editingTarget = null; messageText = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Batal")
                        }
                    }
                }
            }

            // Attachment quick bar
            if (showAttachBar) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AttachOption(Icons.Rounded.Photo, "Foto", MaterialTheme.colorScheme.primary) {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        AttachOption(Icons.Rounded.Description, "Dokumen", MaterialTheme.colorScheme.secondary) {
                            docPicker.launch(arrayOf("*/*"))
                        }
                        AttachOption(Icons.Rounded.LocationOn, "Lokasi", extras.liveBadge) {
                            showAttachBar = false
                            showLocationDialog = true
                        }
                        AttachOption(Icons.Rounded.EmojiEmotions, "Stiker", extras.goldAccent) {
                            showAttachBar = false
                            showStickerBar = !showStickerBar
                        }
                    }
                }
            }

            if (showStickerBar) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(stickers) { st ->
                        FilledTonalButton(onClick = {
                            showStickerBar = false
                            scope.launch {
                                chatRepo.sendMessage(chat, myAccount.displayName, "STICKER", st)
                            }
                        }) { Text(st) }
                    }
                }
            }

            // Input bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
            ) {
                if (isRecordingVoice) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = extras.liveBadge)
                        Text(
                            "Merekam pesan suara... ${MediaUtils.formatMmSs(recordingSeconds)}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { isRecordingVoice = false }) { Text("Batal") }
                        Button(onClick = {
                            val dur = recordingSeconds.coerceAtLeast(1)
                            isRecordingVoice = false
                            scope.launch {
                                chatRepo.sendMessage(chat, myAccount.displayName, "VOICE", "", mediaDurationSec = dur)
                            }
                        }) { Text("Kirim") }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = { showAttachBar = !showAttachBar; showStickerBar = false }) {
                            Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Lampiran")
                        }
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it.take(4000) },
                            placeholder = { Text("Tulis pesan...") },
                            maxLines = 4,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f).testTag("chat_message_input")
                        )
                        if (messageText.isBlank() && editingTarget == null) {
                            IconButton(onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) isRecordingVoice = true
                                else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }) {
                                Icon(Icons.Rounded.Mic, contentDescription = "Rekam suara", tint = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    val txt = messageText
                                    val edit = editingTarget
                                    val reply = replyTarget
                                    messageText = ""
                                    editingTarget = null
                                    replyTarget = null
                                    scope.launch {
                                        if (edit != null) {
                                            chatRepo.editMessage(chat.id, edit.id, txt)
                                                .onFailure { onShowMessage(it.message ?: "Gagal mengedit pesan") }
                                        } else {
                                            chatRepo.sendMessage(chat, myAccount.displayName, "TEXT", txt, replyTo = reply)
                                                .onFailure { onShowMessage(it.message ?: "Gagal mengirim pesan") }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                                    .testTag("chat_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Kirim pesan", tint = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    // Message Action Dialog (Reply / Forward / Edit / Delete / React)
    actionTarget?.let { msg ->
        val isMine = msg.senderUid == myAccount.userId
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            title = { Text("Aksi Pesan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        quickEmojis.forEach { emoji ->
                            TextButton(onClick = {
                                scope.launch { chatRepo.toggleReaction(chat.id, msg, emoji) }
                                actionTarget = null
                            }) { Text(emoji, fontSize = 20.sp) }
                        }
                    }
                    HorizontalDivider()
                    TextButton(onClick = { replyTarget = msg; actionTarget = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Rounded.Reply, null); Spacer(Modifier.width(8.dp)); Text("Balas Pesan")
                    }
                    TextButton(onClick = { forwardTarget = msg; actionTarget = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Rounded.Forward, null); Spacer(Modifier.width(8.dp)); Text("Teruskan ke Obrolan Lain")
                    }
                    if (isMine && !msg.deleted && msg.type == "TEXT") {
                        TextButton(onClick = { editingTarget = msg; messageText = msg.text; actionTarget = null }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Edit, null); Spacer(Modifier.width(8.dp)); Text("Edit Pesan")
                        }
                    }
                    if (isMine && !msg.deleted) {
                        TextButton(onClick = {
                            scope.launch { chatRepo.deleteMessage(chat.id, msg.id) }
                            actionTarget = null
                        }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error); Spacer(Modifier.width(8.dp))
                            Text("Hapus Pesan", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { actionTarget = null }) { Text("Tutup") } }
        )
    }

    // Forward Dialog
    forwardTarget?.let { msg ->
        AlertDialog(
            onDismissRequest = { forwardTarget = null },
            title = { Text("Teruskan Pesan") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(allChats.filter { it.id != chat.id }, key = { it.id }) { targetChat ->
                        LasakGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                scope.launch {
                                    chatRepo.sendMessage(targetChat, myAccount.displayName, msg.type, msg.text, mediaData = msg.mediaData, mediaName = msg.mediaName, forwarded = true)
                                        .onSuccess { onShowMessage("Pesan diteruskan ke ${targetChat.title}") }
                                }
                                forwardTarget = null
                            },
                            contentPadding = PaddingValues(10.dp)
                        ) { Text(targetChat.title.ifBlank { "Obrolan" }, style = MaterialTheme.typography.titleSmall) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { forwardTarget = null }) { Text("Batal") } }
        )
    }

    // Location Share Dialog
    if (showLocationDialog) {
        var locLabel by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = { Text("Bagikan Lokasi") },
            text = {
                OutlinedTextField(
                    value = locLabel,
                    onValueChange = { locLabel = it.take(160) },
                    label = { Text("Nama Tempat / Koordinat") },
                    placeholder = { Text("Contoh: Jakarta Selatan (-6.2615, 106.8106)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (locLabel.isNotBlank()) {
                        scope.launch { chatRepo.sendMessage(chat, myAccount.displayName, "LOCATION", "📍 $locLabel") }
                        showLocationDialog = false
                    }
                }) { Text("Kirim Lokasi") }
            },
            dismissButton = { TextButton(onClick = { showLocationDialog = false }) { Text("Batal") } }
        )
    }

    // Group Members Management Dialog
    if (showGroupMembers && chat.type == "GROUP") {
        val isAdmin = myAccount.userId in chat.adminUids
        val nonMembers = publicProfiles.filter { it.userId !in chat.memberUids }
        AlertDialog(
            onDismissRequest = { showGroupMembers = false },
            title = { Text("Anggota ${chat.title}") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(chat.memberUids) { uid ->
                        val p = profileMap[uid]
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p?.displayName ?: uid.take(10), style = MaterialTheme.typography.titleSmall)
                                Text(if (uid == chat.createdBy) "Pemilik Grup" else if (uid in chat.adminUids) "Admin Grup" else "Anggota", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isAdmin && uid != chat.createdBy && uid != myAccount.userId) {
                                TextButton(onClick = {
                                    scope.launch {
                                        chatRepo.removeGroupMember(chat, uid)
                                            .onSuccess { onShowMessage("Anggota dihapus dari grup") }
                                    }
                                }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                    if (isAdmin && nonMembers.isNotEmpty()) {
                        item { HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp)); Text("Undang Anggota Baru", style = MaterialTheme.typography.labelLarge) }
                        items(nonMembers, key = { it.userId }) { p ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${p.displayName} (@${p.username})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    scope.launch {
                                        chatRepo.addGroupMember(chat, p.userId)
                                            .onSuccess { onShowMessage("${p.displayName} ditambahkan ke grup") }
                                    }
                                }) { Text("Undang") }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showGroupMembers = false }) { Text("Tutup") } }
        )
    }

    if (showReportDialog) {
        ReportDialog(
            title = "Laporkan Obrolan",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                scope.launch {
                    lasakRepo.submitReport("CHAT", chat.id, headerTitle, reason, details)
                        .onSuccess { onShowMessage("Laporan obrolan terkirim.") }
                    showReportDialog = false
                }
            }
        )
    }
}

@Composable
private fun AttachOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier.size(44.dp).background(color.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = color)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun CallOverlayDialog(
    call: CallRecord,
    myUid: String,
    chatRepo: ChatRepository,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val isCaller = call.callerUid == myUid
    val extras = LocalLasakColors.current

    AlertDialog(
        onDismissRequest = {},
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    if (call.callType == "VIDEO") Icons.Rounded.Videocam else Icons.Rounded.Call,
                    contentDescription = null,
                    tint = extras.success
                )
                Text(if (call.callType == "VIDEO") "Panggilan Video" else "Panggilan Suara")
            }
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                UserAvatar(
                    name = if (isCaller) call.calleeName else call.callerName,
                    avatarData = "",
                    size = 72.dp,
                    online = true
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(if (isCaller) call.calleeName else call.callerName, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    when (call.status) {
                        "RINGING" -> if (isCaller) "Memanggil..." else "Panggilan masuk!"
                        "ACTIVE" -> "Terhubung (Sinyal Real-Time)"
                        else -> call.status
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            if (!isCaller && call.status == "RINGING") {
                Button(
                    onClick = { scope.launch { chatRepo.updateCallStatus(call.id, "ACTIVE") } },
                    colors = ButtonDefaults.buttonColors(containerColor = extras.success, contentColor = Color(0xFF002116))
                ) { Text("Terima") }
            }
        },
        dismissButton = {
            Button(
                onClick = {
                    scope.launch {
                        chatRepo.updateCallStatus(call.id, if (!isCaller && call.status == "RINGING") "REJECTED" else "ENDED")
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) { Text("Akhiri") }
        }
    )
}
