package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import kotlinx.coroutines.launch

@Composable
fun ContactsScreen(
    myAccount: UserAccount,
    publicProfiles: List<PublicProfile>,
    myFollows: List<FollowEdge>,
    myFollowers: List<FollowEdge>,
    lasakRepo: LasakRepository,
    chatRepo: ChatRepository,
    onOpenChat: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Semua, 1=Mengikuti, 2=Pengikut, 3=Diblokir
    var reportTarget by remember { mutableStateOf<PublicProfile?>(null) }

    val followingSet = remember(myFollows) { myFollows.map { it.targetUid }.toSet() }
    val followerSet = remember(myFollowers) { myFollowers.map { it.followerUid }.toSet() }
    val blockedSet = remember(myAccount.blockedUids) { myAccount.blockedUids.toSet() }

    val filtered = remember(publicProfiles, search, selectedTab, followingSet, followerSet, blockedSet, myAccount.userId) {
        publicProfiles
            .filter { it.userId != myAccount.userId }
            .filter {
                when (selectedTab) {
                    1 -> it.userId in followingSet
                    2 -> it.userId in followerSet
                    3 -> it.userId in blockedSet
                    else -> it.userId !in blockedSet
                }
            }
            .filter {
                search.isBlank() ||
                    it.displayName.contains(search, ignoreCase = true) ||
                    it.username.contains(search, ignoreCase = true)
            }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Cari nama atau @username...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
            listOf(
                "Semua (${publicProfiles.count { it.userId != myAccount.userId && it.userId !in blockedSet }})",
                "Mengikuti (${followingSet.size})",
                "Pengikut (${followerSet.size})",
                "Diblokir (${blockedSet.size})"
            ).forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1) }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.PeopleOutline,
                title = "Belum ada pengguna di daftar ini",
                subtitle = "Ajak teman Anda bergabung di LASAK CHAT menggunakan akun Google mereka."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.userId }) { profile ->
                    val isFollowing = profile.userId in followingSet
                    val isBlocked = profile.userId in blockedSet
                    var menuExpanded by remember { mutableStateOf(false) }

                    LasakGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            UserAvatar(
                                name = profile.displayName,
                                avatarData = profile.avatarData,
                                size = 48.dp,
                                online = profile.online,
                                premium = profile.hasValidPremium
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(profile.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (profile.hasValidPremium) {
                                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = "Premium", tint = com.example.ui.theme.LasakGold, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text("@${profile.username} · ${if (profile.online) "Online" else "Offline"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (profile.bio.isNotBlank()) {
                                    Text(profile.bio, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Row {
                                if (!isBlocked) {
                                    IconButton(onClick = {
                                        scope.launch {
                                            chatRepo.openOrCreateDirectChat(profile.userId, profile.displayName, myAccount.displayName)
                                                .onSuccess(onOpenChat)
                                                .onFailure { onShowMessage(it.message ?: "Gagal membuka obrolan") }
                                        }
                                    }) {
                                        Icon(Icons.Rounded.Chat, contentDescription = "Mulai chat", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Box {
                                    IconButton(onClick = { menuExpanded = true }) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = "Opsi kontak")
                                    }
                                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                        DropdownMenuItem(
                                            text = { Text(if (isFollowing) "Berhenti Ikuti" else "Ikuti") },
                                            leadingIcon = { Icon(if (isFollowing) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd, null) },
                                            onClick = {
                                                menuExpanded = false
                                                scope.launch {
                                                    lasakRepo.toggleFollow(profile.userId, isFollowing, myAccount.displayName)
                                                        .onSuccess { onShowMessage(if (isFollowing) "Berhenti mengikuti @${profile.username}" else "Mengikuti @${profile.username}") }
                                                }
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isBlocked) "Buka Blokir" else "Blokir Pengguna") },
                                            leadingIcon = { Icon(Icons.Rounded.Block, null) },
                                            onClick = {
                                                menuExpanded = false
                                                scope.launch {
                                                    lasakRepo.toggleBlockUser(profile.userId, myAccount.blockedUids)
                                                        .onSuccess { onShowMessage(if (isBlocked) "Blokir dibuka" else "Pengguna diblokir") }
                                                }
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Laporkan Akun") },
                                            leadingIcon = { Icon(Icons.Rounded.Flag, null, tint = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                menuExpanded = false
                                                reportTarget = profile
                                            }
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

    reportTarget?.let { target ->
        ReportDialog(
            title = "Laporkan @${target.username}",
            onDismiss = { reportTarget = null },
            onSubmit = { reason, details ->
                scope.launch {
                    lasakRepo.submitReport("USER", target.userId, target.displayName, reason, details)
                        .onSuccess { onShowMessage("Laporan berhasil dikirim ke administrator.") }
                        .onFailure { onShowMessage(it.message ?: "Gagal mengirim laporan.") }
                    reportTarget = null
                }
            }
        )
    }
}

@Composable
fun ReportDialog(
    title: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var selectedReason by remember { mutableStateOf("Spam / Penipuan") }
    var details by remember { mutableStateOf("") }
    val reasons = listOf("Spam / Penipuan", "Pelecehan / Ujaran Kebencian", "Konten Tidak Pantas", "Penipuan Pembayaran QRIS", "Lainnya")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reasons.forEach { r ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selectedReason == r, onClick = { selectedReason = r })
                        Text(r, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(500) },
                    label = { Text("Keterangan Tambahan") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(selectedReason, details) }) { Text("Kirim Laporan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
