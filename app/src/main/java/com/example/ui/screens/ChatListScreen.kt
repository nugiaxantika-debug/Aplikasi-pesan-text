package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import kotlinx.coroutines.launch

@Composable
fun ChatListScreen(
    myAccount: UserAccount,
    chats: List<ChatRoom>,
    publicProfiles: List<PublicProfile>,
    chatRepo: ChatRepository,
    onOpenChat: (ChatRoom) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(false) }
    var showCreateGroup by remember { mutableStateOf(false) }
    var showNewDirect by remember { mutableStateOf(false) }

    val profileMap = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val archivedCount = remember(chats, myAccount.userId) { chats.count { myAccount.userId in it.archivedBy } }

    val filtered = remember(chats, search, showArchived, myAccount.userId, profileMap) {
        chats
            .filter { if (showArchived) myAccount.userId in it.archivedBy else myAccount.userId !in it.archivedBy }
            .filter { chat ->
                if (search.isBlank()) true
                else {
                    val otherName = if (chat.type == "DIRECT") {
                        val otherId = chat.memberUids.firstOrNull { it != myAccount.userId }
                        profileMap[otherId]?.displayName ?: chat.title
                    } else chat.title
                    otherName.contains(search, ignoreCase = true) ||
                        chat.lastMessage.contains(search, ignoreCase = true)
                }
            }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Cari percakapan atau pesan...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("chat_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !showArchived,
                    onClick = { showArchived = false },
                    label = { Text("Utama (${chats.size - archivedCount})") }
                )
                FilterChip(
                    selected = showArchived,
                    onClick = { showArchived = true },
                    leadingIcon = { Icon(Icons.Rounded.Archive, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Arsip ($archivedCount)") }
                )
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = { showCreateGroup = true }) {
                    Icon(Icons.Rounded.GroupAdd, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Grup")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                EmptyStatePanel(
                    icon = if (showArchived) Icons.Rounded.Archive else Icons.Rounded.ChatBubbleOutline,
                    title = if (showArchived) "Tidak ada obrolan diarsipkan" else "Belum ada obrolan",
                    subtitle = if (showArchived) "Arsipkan percakapan penting agar daftar utama tetap rapi."
                    else "Mulai obrolan pribadi atau buat grup baru sekarang.",
                    actionLabel = if (showArchived) "Kembali ke Utama" else "Obrolan Baru",
                    onAction = { if (showArchived) showArchived = false else showNewDirect = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.id }) { chat ->
                        val otherProfile = if (chat.type == "DIRECT") {
                            val otherUid = chat.memberUids.firstOrNull { it != myAccount.userId }
                            profileMap[otherUid]
                        } else null
                        val title = otherProfile?.displayName ?: chat.title.ifBlank { "Obrolan" }
                        val isArchived = myAccount.userId in chat.archivedBy

                        LasakGlassCard(
                            modifier = Modifier.fillMaxWidth().testTag("chat_item_${chat.id}"),
                            onClick = { onOpenChat(chat) },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                UserAvatar(
                                    name = title,
                                    avatarData = otherProfile?.avatarData ?: "",
                                    size = 50.dp,
                                    online = otherProfile?.online,
                                    premium = otherProfile?.hasValidPremium == true
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (chat.type == "GROUP") {
                                                Icon(Icons.Rounded.Groups, contentDescription = "Grup", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                            }
                                            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text(
                                            text = MediaUtils.formatTime(chat.lastMessageAt?.toDate()?.time ?: 0L),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = chat.lastMessage.ifBlank { "Mulai percakapan..." },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = {
                                            scope.launch {
                                                chatRepo.toggleArchiveChat(chat)
                                                    .onSuccess { onShowMessage(if (isArchived) "Obrolan dikeluarkan dari arsip" else "Obrolan diarsipkan") }
                                            }
                                        }) {
                                            Icon(
                                                if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                                contentDescription = if (isArchived) "Buka arsip" else "Arsipkan",
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showNewDirect = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("new_chat_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = "Mulai obrolan baru")
        }
    }

    if (showCreateGroup) {
        CreateGroupDialog(
            contacts = publicProfiles.filter { it.userId != myAccount.userId && it.userId !in myAccount.blockedUids },
            onDismiss = { showCreateGroup = false },
            onCreate = { title, desc, members ->
                scope.launch {
                    chatRepo.createGroupChat(title, desc, members)
                        .onSuccess {
                            showCreateGroup = false
                            onShowMessage("Grup \"$title\" berhasil dibuat!")
                        }
                        .onFailure { onShowMessage(it.message ?: "Gagal membuat grup") }
                }
            }
        )
    }

    if (showNewDirect) {
        NewDirectChatDialog(
            contacts = publicProfiles.filter { it.userId != myAccount.userId && it.userId !in myAccount.blockedUids },
            onDismiss = { showNewDirect = false },
            onSelect = { profile ->
                showNewDirect = false
                scope.launch {
                    chatRepo.openOrCreateDirectChat(profile.userId, profile.displayName, myAccount.displayName)
                        .onSuccess { chatId ->
                            val found = chats.firstOrNull { it.id == chatId }
                            if (found != null) onOpenChat(found)
                            else onShowMessage("Obrolan dengan ${profile.displayName} siap.")
                        }
                        .onFailure { onShowMessage(it.message ?: "Gagal memulai chat") }
                }
            }
        )
    }
}

@Composable
private fun CreateGroupDialog(
    contacts: List<PublicProfile>,
    onDismiss: () -> Unit,
    onCreate: (String, String, List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Grup Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Nama Grup") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it.take(300) }, label = { Text("Deskripsi (Opsional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Text("Undang Anggota (${selectedIds.size} dipilih)", style = MaterialTheme.typography.labelLarge)
                if (contacts.isEmpty()) {
                    Text("Belum ada pengguna lain terdaftar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                        items(contacts, key = { it.userId }) { p ->
                            val checked = p.userId in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - p.userId else selectedIds + p.userId
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedIds = if (it) selectedIds + p.userId else selectedIds - p.userId
                                    }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${p.displayName} (@${p.username})", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, desc, selectedIds.toList()) },
                enabled = title.trim().length >= 2
            ) { Text("Buat Grup") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun NewDirectChatDialog(
    contacts: List<PublicProfile>,
    onDismiss: () -> Unit,
    onSelect: (PublicProfile) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mulai Obrolan Pribadi") },
        text = {
            if (contacts.isEmpty()) {
                Text("Belum ada pengguna lain yang dapat dihubungi.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(contacts, key = { it.userId }) { p ->
                        LasakGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSelect(p) },
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UserAvatar(name = p.displayName, avatarData = p.avatarData, size = 38.dp, online = p.online)
                                Column {
                                    Text(p.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text("@${p.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}
