package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalLasakColors
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    account: UserAccount,
    followersCount: Int,
    followingCount: Int,
    lasakRepo: LasakRepository,
    onOpenHostStudio: () -> Unit,
    onOpenPremium: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editName by remember(account.displayName) { mutableStateOf(account.displayName) }
    var editBio by remember(account.bio) { mutableStateOf(account.bio) }
    var isEditing by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                MediaUtils.compressUriToBase64DataUrl(context, uri, maxDimension = 360, quality = 70)
                    .onSuccess { b64 ->
                        lasakRepo.updateProfile(account.displayName, account.bio, avatarData = b64)
                            .onSuccess { onShowMessage("Foto profil berhasil diperbarui!") }
                    }
                    .onFailure { onShowMessage(it.message ?: "Gagal memperbarui foto") }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(6.dp))
        UserAvatar(
            name = account.displayName,
            avatarData = account.avatarData,
            size = 96.dp,
            online = account.online,
            premium = account.activePremium
        )
        TextButton(onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
            Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ganti Foto Profil")
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(account.displayName, style = MaterialTheme.typography.headlineMedium)
            if (account.activePremium) PremiumBadge()
        }
        Text("@${account.username} · ${account.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (account.bio.isNotBlank()) {
            Text(account.bio, style = MaterialTheme.typography.bodyMedium)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatMetricCard("Pengikut", followersCount.toString(), Icons.Rounded.People, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            StatMetricCard("Mengikuti", followingCount.toString(), Icons.Rounded.PersonAdd, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
        }

        LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Status Aktif", style = MaterialTheme.typography.titleSmall)
                    Text(if (account.online) "Online sekarang" else "Offline (Tersembunyi)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = account.online,
                    onCheckedChange = { scope.launch { lasakRepo.setOnlineStatus(it) } }
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            if (isEditing) {
                OutlinedTextField(value = editName, onValueChange = { editName = it.take(60) }, label = { Text("Nama Tampilan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = editBio, onValueChange = { editBio = it.take(240) }, label = { Text("Bio") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = {
                        scope.launch {
                            lasakRepo.updateProfile(editName, editBio)
                                .onSuccess { isEditing = false; onShowMessage("Profil disimpan!") }
                                .onFailure { onShowMessage(it.message ?: "Gagal menyimpan profil") }
                        }
                    }, modifier = Modifier.weight(1f)) { Text("Simpan") }
                    OutlinedButton(onClick = { isEditing = false }, modifier = Modifier.weight(1f)) { Text("Batal") }
                }
            } else {
                OutlinedButton(onClick = { isEditing = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Edit Profil")
                }
            }
        }

        LasakGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenHostStudio) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Sensors, null, tint = LocalLasakColors.current.liveBadge)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Studio Host LIVE & QRIS", style = MaterialTheme.typography.titleSmall)
                    Text("Kelola siaran gratis, LIVE LOCK & bukti bayar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Rounded.ChevronRight, null)
            }
        }

        LasakGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenPremium) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.WorkspacePremium, null, tint = LocalLasakColors.current.goldAccent)
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (account.activePremium) "Status Premium Aktif" else "Upgrade ke Premium", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (account.activePremium) "Sisa ${MediaUtils.formatRemainingDuration(account.premiumExpiresAtMillis)}"
                        else "Rp5.000 / 2 minggu · Rp20.000 / 1 bulan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.Rounded.ChevronRight, null)
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, null)
            Spacer(Modifier.width(8.dp))
            Text("Keluar dari Akun")
        }
    }
}

@Composable
fun SettingsScreen(
    account: UserAccount,
    deviceRecord: DeviceRecord?,
    darkTheme: Boolean,
    notifMessages: Boolean,
    notifLive: Boolean,
    isAdmin: Boolean,
    lasakRepo: LasakRepository,
    prefs: AppPreferences,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var lastSeen by remember(account.privacyLastSeen) { mutableStateOf(account.privacyLastSeen) }
    var onlineVis by remember(account.privacyOnline) { mutableStateOf(account.privacyOnline) }
    var msgVis by remember(account.privacyMessages) { mutableStateOf(account.privacyMessages) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Appearance
        LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Tampilan & Tema", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(if (darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode, null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(if (darkTheme) "Mode Gelap (Obsidian)" else "Mode Terang", style = MaterialTheme.typography.titleSmall)
                        Text("Ubah nuansa visual LASAK CHAT", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = darkTheme,
                    onCheckedChange = { scope.launch { prefs.setDarkTheme(it) } },
                    modifier = Modifier.testTag("theme_toggle_switch")
                )
            }
        }

        // Privacy
        LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Privasi Akun & Obrolan", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text("Terakhir Dilihat", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("EVERYONE" to "Semua", "CONTACTS" to "Kontak", "NOBODY" to "Tidak Ada").forEach { (key, lbl) ->
                    FilterChip(selected = lastSeen == key, onClick = { lastSeen = key }, label = { Text(lbl) })
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Siapa yang Dapat Mengirim Pesan", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("EVERYONE" to "Semua", "CONTACTS" to "Kontak Saja").forEach { (key, lbl) ->
                    FilterChip(selected = msgVis == key, onClick = { msgVis = key }, label = { Text(lbl) })
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                scope.launch {
                    lasakRepo.updatePrivacy(lastSeen, onlineVis, msgVis)
                        .onSuccess { onShowMessage("Pengaturan privasi disimpan!") }
                }
            }) { Text("Simpan Privasi") }
        }

        // Notifications
        LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Notifikasi", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Notifikasi Pesan Masuk", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = notifMessages, onCheckedChange = { scope.launch { prefs.setNotifMessages(it) } })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Notifikasi Host Mulai LIVE", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = notifLive, onCheckedChange = { scope.launch { prefs.setNotifLive(it) } })
            }
        }

        // Security & Device Info
        LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Keamanan Multi-Akun Perangkat", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text("ID Perangkat: ${lasakRepo.currentDeviceId()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "Slot akun terdaftar pada perangkat ini: ${deviceRecord?.accountUids?.size ?: 1} / $MAX_ACCOUNTS_PER_DEVICE akun",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Pengguna Diblokir: ${account.blockedUids.size} akun", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // SECRET ADMIN ENTRY — STRICTLY SHOWN ONLY TO VERIFIED nugiaxantika@gmail.com
        if (isAdmin) {
            LasakGlassCard(
                modifier = Modifier.fillMaxWidth().testTag("secret_admin_entry"),
                onClick = onOpenAdminDashboard,
                borderColor = LocalLasakColors.current.goldAccent,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = LocalLasakColors.current.goldAccent, modifier = Modifier.size(32.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dasbor Administrator Utama", style = MaterialTheme.typography.titleMedium, color = LocalLasakColors.current.goldAccent)
                        Text("Terverifikasi: $PRIMARY_ADMIN_EMAIL · 22 Modul Kontrol", style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = LocalLasakColors.current.goldAccent)
                }
            }
        }

        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Icon(Icons.AutoMirrored.Rounded.Logout, null)
            Spacer(Modifier.width(8.dp))
            Text("Keluar dari Akun")
        }
        Spacer(Modifier.height(16.dp))
    }
}
