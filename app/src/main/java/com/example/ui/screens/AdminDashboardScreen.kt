package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalLasakColors
import com.example.viewmodel.AdminViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    adminVm: AdminViewModel,
    appConfig: AppConfig,
    liveStreams: List<LiveStream>,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalLasakColors.current

    val users by adminVm.users.collectAsStateWithLifecycle()
    val devices by adminVm.devices.collectAsStateWithLifecycle()
    val chats by adminVm.chats.collectAsStateWithLifecycle()
    val premiumPayments by adminVm.premiumPayments.collectAsStateWithLifecycle()
    val livePayments by adminVm.livePayments.collectAsStateWithLifecycle()
    val appeals by adminVm.appeals.collectAsStateWithLifecycle()
    val reports by adminVm.reports.collectAsStateWithLifecycle()
    val adminLogs by adminVm.adminLogs.collectAsStateWithLifecycle()
    val securityEvents by adminVm.securityEvents.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Statistik", "Pengguna", "Chat & Laporan", "LIVE & Host",
        "QRIS & Premium", "Perangkat", "Banding", "Pengaturan & Log"
    )

    var selectedUserForAction by remember { mutableStateOf<UserAccount?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali") }
                },
                title = {
                    Column {
                        Text("Admin LASAK CHAT", style = MaterialTheme.typography.titleLarge)
                        Text(PRIMARY_ADMIN_EMAIL, style = MaterialTheme.typography.labelSmall, color = extras.goldAccent)
                    }
                }
            )
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { i, t ->
                    Tab(selected = selectedTab == i, onClick = { selectedTab = i }, text = { Text(t, maxLines = 1) })
                }
            }

            when (selectedTab) {
                // 0: STATISTIK (Menu 1 & 21)
                0 -> {
                    val activePrem = users.count { it.activePremium }
                    val bannedCount = users.count { it.status == "BANNED" }
                    val blockedDev = devices.count { it.blocked }
                    val pendingPrem = premiumPayments.count { it.status == "PENDING" }
                    val pendingAppeals = appeals.count { it.status == "PENDING" }
                    val approvedRevenue = premiumPayments.filter { it.status == "APPROVED" }.sumOf { it.amountIdr }

                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatMetricCard("Total Pengguna", "${users.size}", Icons.Rounded.People, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                StatMetricCard("Premium Aktif", "$activePrem", Icons.Rounded.WorkspacePremium, extras.goldAccent, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatMetricCard("Obrolan & Grup", "${chats.size}", Icons.Rounded.Forum, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                StatMetricCard("LIVE Aktif", "${liveStreams.count { it.status != "ENDED" }}", Icons.Rounded.Sensors, extras.liveBadge, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatMetricCard("Bayar Pending", "$pendingPrem", Icons.Rounded.ReceiptLong, extras.goldAccent, Modifier.weight(1f))
                                StatMetricCard("Banding Pending", "$pendingAppeals", Icons.Rounded.Gavel, MaterialTheme.colorScheme.error, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatMetricCard("Akun Diblokir", "$bannedCount", Icons.Rounded.Block, MaterialTheme.colorScheme.error, Modifier.weight(1f))
                                StatMetricCard("Perangkat Blokir", "$blockedDev", Icons.Rounded.PhonelinkErase, MaterialTheme.colorScheme.error, Modifier.weight(1f))
                            }
                        }
                        item {
                            LasakGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = extras.success.copy(alpha = 0.45f)) {
                                Text("Total Pendapatan Premium Disetujui", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(MediaUtils.formatRupiah(approvedRevenue), style = MaterialTheme.typography.headlineLarge, color = extras.success)
                                Text("Total transaksi LIVE LOCK tercatat: ${livePayments.size}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        item {
                            Text("Peringatan Keamanan Terbaru (${securityEvents.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(securityEvents.take(10), key = { it.id }) { ev ->
                            LasakGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                                Text("${ev.eventType} · ${ev.deviceId}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                                Text(ev.details, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // 1: PENGGUNA (Menu 2,3,4,5,13,16)
                1 -> {
                    var onlyBanned by remember { mutableStateOf(false) }
                    val shown = if (onlyBanned) users.filter { it.status == "BANNED" } else users
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !onlyBanned, onClick = { onlyBanned = false }, label = { Text("Semua (${users.size})") })
                            FilterChip(selected = onlyBanned, onClick = { onlyBanned = true }, label = { Text("Diblokir (${users.count { it.status == "BANNED" }})") })
                        }
                        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(shown, key = { it.id }) { u ->
                                LasakGlassCard(modifier = Modifier.fillMaxWidth(), onClick = { selectedUserForAction = u }, contentPadding = PaddingValues(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        UserAvatar(u.displayName, u.avatarData, 42.dp, u.online, u.activePremium)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${u.displayName} (@${u.username})", style = MaterialTheme.typography.titleSmall)
                                            Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Perangkat: ${u.deviceId} · Status: ${u.status}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        StatusPill(
                                            if (u.status == "BANNED") "BANNED" else if (u.activePremium) "PREMIUM" else "AKTIF",
                                            if (u.status == "BANNED") MaterialTheme.colorScheme.error else if (u.activePremium) extras.goldAccent else extras.success
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2: CHAT, GRUP & LAPORAN (Menu 6, 7, 15)
                2 -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item { Text("Laporan Pengguna (${reports.size})", style = MaterialTheme.typography.titleMedium) }
                        items(reports, key = { it.id }) { rep ->
                            var note by remember { mutableStateOf("") }
                            LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("[${rep.targetType}] ${rep.targetName}", style = MaterialTheme.typography.titleSmall)
                                    StatusPill(rep.status, if (rep.status == "OPEN") extras.goldAccent else extras.success)
                                }
                                Text("Alasan: ${rep.reason}", style = MaterialTheme.typography.bodySmall)
                                if (rep.details.isNotBlank()) Text(rep.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (rep.status == "OPEN") {
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedTextField(value = note, onValueChange = { note = it.take(200) }, label = { Text("Catatan Admin") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { scope.launch { adminVm.adminRepo.resolveReport(rep, "RESOLVED", note).onSuccess { onShowMessage("Laporan diselesaikan") } } }) { Text("Selesaikan") }
                                        OutlinedButton(onClick = { scope.launch { adminVm.adminRepo.resolveReport(rep, "DISMISSED", note).onSuccess { onShowMessage("Laporan diabaikan") } } }) { Text("Abaikan") }
                                    }
                                }
                            }
                        }
                        item { HorizontalDivider(); Text("Semua Obrolan & Grup (${chats.size})", style = MaterialTheme.typography.titleMedium) }
                        items(chats, key = { it.id }) { c ->
                            LasakGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${c.type}: ${c.title}", style = MaterialTheme.typography.titleSmall)
                                        Text("${c.memberUids.size} anggota · ${c.lastMessage}", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    }
                                    TextButton(onClick = {
                                        scope.launch { adminVm.adminRepo.deleteChat(c.id).onSuccess { onShowMessage("Obrolan dihapus") } }
                                    }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }

                // 3: LIVE & HOST (Menu 8, 9, 10)
                3 -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item { Text("Semua Siaran LIVE (${liveStreams.size})", style = MaterialTheme.typography.titleMedium) }
                        items(liveStreams, key = { it.id }) { st ->
                            LasakGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(st.title, style = MaterialTheme.typography.titleSmall)
                                        Text("Host: ${st.hostName} (@${st.hostUsername}) · ${st.mode} · ${st.status} · ${st.viewerCount} penonton", style = MaterialTheme.typography.bodySmall)
                                        if (st.mode == "LOCK") {
                                            Text("Harga: ${MediaUtils.formatRupiah(st.lockPriceIdr)} / ${st.lockDurationMinutes} mnt", style = MaterialTheme.typography.labelSmall, color = extras.goldAccent)
                                        }
                                    }
                                    if (st.status != "ENDED") {
                                        OutlinedButton(onClick = {
                                            scope.launch { adminVm.adminRepo.forceEndLive(st.id).onSuccess { onShowMessage("Siaran dihentikan") } }
                                        }) { Text("Hentikan", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                        item { HorizontalDivider(); Text("Riwayat Transaksi LIVE LOCK (${livePayments.size})", style = MaterialTheme.typography.titleMedium) }
                        items(livePayments, key = { it.id }) { lp ->
                            LasakGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("${lp.payerName} -> ${lp.streamTitle}", style = MaterialTheme.typography.titleSmall)
                                        Text("${MediaUtils.formatRupiah(lp.amountIdr)} · ${lp.durationMinutes} mnt", style = MaterialTheme.typography.bodySmall)
                                    }
                                    StatusPill(lp.status, if (lp.status == "APPROVED") extras.success else if (lp.status == "REJECTED") MaterialTheme.colorScheme.error else extras.goldAccent)
                                }
                            }
                        }
                    }
                }

                // 4: QRIS ADMIN & VERIFIKASI PREMIUM (Menu 11, 12, 14)
                4 -> {
                    var qrisMerchant by remember(appConfig.premiumQrisMerchant) { mutableStateOf(appConfig.premiumQrisMerchant) }
                    var qrisInstructions by remember(appConfig.premiumQrisInstructions) { mutableStateOf(appConfig.premiumQrisInstructions) }
                    var qrisData by remember(appConfig.premiumQrisData) { mutableStateOf(appConfig.premiumQrisData) }
                    val adminQrisPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                        if (uri != null) {
                            scope.launch {
                                MediaUtils.compressUriToBase64DataUrl(context, uri, maxDimension = 560, quality = 72)
                                    .onSuccess { qrisData = it }
                            }
                        }
                    }

                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            LasakGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = extras.goldAccent.copy(alpha = 0.45f)) {
                                Text("QRIS Resmi Pembayaran Premium", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                if (qrisData.isNotBlank()) {
                                    SmartImage(qrisData, "QRIS Admin", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(10.dp)).background(Color.White))
                                    Spacer(Modifier.height(8.dp))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { adminQrisPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                                        Text(if (qrisData.isBlank()) "Unggah QRIS" else "Ganti QRIS")
                                    }
                                    if (qrisData.isNotBlank()) {
                                        OutlinedButton(onClick = { qrisData = "" }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(value = qrisMerchant, onValueChange = { qrisMerchant = it.take(100) }, label = { Text("Nama Merchant") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(value = qrisInstructions, onValueChange = { qrisInstructions = it.take(600) }, label = { Text("Instruksi Pembayaran") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(10.dp))
                                Button(onClick = {
                                    scope.launch {
                                        adminVm.adminRepo.updateAppConfig(
                                            appConfig.maintenanceMode, appConfig.allowNewRegistrations, appConfig.maxAccountsPerDevice,
                                            appConfig.liveEnabled, appConfig.premiumEnabled, qrisData, qrisMerchant, qrisInstructions, appConfig.announcement
                                        ).onSuccess { onShowMessage("QRIS Premium Admin disimpan!") }
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Text("Simpan QRIS Premium") }
                            }
                        }

                        item { Text("Verifikasi Pembayaran Premium (${premiumPayments.size})", style = MaterialTheme.typography.titleMedium) }
                        items(premiumPayments, key = { it.id }) { pay ->
                            var note by remember { mutableStateOf("") }
                            LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${pay.userName} (${pay.userEmail})", style = MaterialTheme.typography.titleSmall)
                                        Text("${if (pay.plan == "TWO_WEEKS") "2 Minggu" else "1 Bulan"} · ${MediaUtils.formatRupiah(pay.amountIdr)}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    StatusPill(pay.status, if (pay.status == "APPROVED") extras.success else if (pay.status == "REJECTED") MaterialTheme.colorScheme.error else extras.goldAccent)
                                }
                                if (pay.referenceNote.isNotBlank()) Text("Catatan: ${pay.referenceNote}", style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(8.dp))
                                SmartImage(pay.proofData, "Bukti Premium", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black))
                                if (pay.status == "PENDING") {
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(value = note, onValueChange = { note = it.take(200) }, label = { Text("Catatan Verifikasi Admin") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { scope.launch { adminVm.adminRepo.verifyPremiumPayment(pay, true, note).onSuccess { onShowMessage("Premium diaktifkan!") } } },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = extras.success, contentColor = Color(0xFF002116))
                                        ) { Text("Setujui") }
                                        OutlinedButton(
                                            onClick = { scope.launch { adminVm.adminRepo.verifyPremiumPayment(pay, false, note).onSuccess { onShowMessage("Pembayaran ditolak") } } },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Tolak", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5: PERANGKAT & MULTI-AKUN (Menu 17)
                5 -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item { Text("Manajemen Perangkat (${devices.size})", style = MaterialTheme.typography.titleMedium) }
                        items(devices, key = { it.id }) { dev ->
                            var reason by remember { mutableStateOf("Pembuatan akun berulang mencurigakan") }
                            LasakGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = if (dev.blocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(dev.deviceId, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    StatusPill(if (dev.blocked) "DIBLOKIR" else "AMAN", if (dev.blocked) MaterialTheme.colorScheme.error else extras.success)
                                }
                                Text("${dev.lastModel} · ${dev.accountCount}/5 akun · ${dev.suspiciousAttempts} percobaan mencurigakan", style = MaterialTheme.typography.bodySmall)
                                if (dev.blocked && dev.blockReason.isNotBlank()) Text("Alasan: ${dev.blockReason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.height(8.dp))
                                if (!dev.blocked) {
                                    OutlinedTextField(value = reason, onValueChange = { reason = it.take(200) }, label = { Text("Alasan Blokir Perangkat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(6.dp))
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            adminVm.adminRepo.blockOrUnblockDevice(dev, !dev.blocked, reason)
                                                .onSuccess { onShowMessage(if (dev.blocked) "Blokir perangkat dibuka" else "Perangkat diblokir") }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (dev.blocked) extras.success else MaterialTheme.colorScheme.error)
                                ) { Text(if (dev.blocked) "Buka Blokir Perangkat" else "Blokir Perangkat") }
                            }
                        }
                    }
                }

                // 6: BANDING (Menu 18 & 19)
                6 -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item { Text("Permohonan Banding (${appeals.size})", style = MaterialTheme.typography.titleMedium) }
                        items(appeals, key = { it.id }) { ap ->
                            var decisionNote by remember { mutableStateOf("") }
                            LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${ap.userEmail} (${ap.lastName})", style = MaterialTheme.typography.titleSmall)
                                        Text("Kasus: ${ap.caseId} · Perangkat: ${ap.deviceId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    StatusPill(ap.status, if (ap.status == "APPROVED") extras.success else if (ap.status == "REJECTED") MaterialTheme.colorScheme.error else extras.goldAccent)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Alasan: ${ap.reason}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text(ap.explanation, style = MaterialTheme.typography.bodySmall)
                                if (ap.status == "PENDING") {
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(value = decisionNote, onValueChange = { decisionNote = it.take(300) }, label = { Text("Catatan Keputusan Admin") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { scope.launch { adminVm.adminRepo.decideAppeal(ap, true, decisionNote).onSuccess { onShowMessage("Banding disetujui & akses dipulihkan!") } } },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = extras.success, contentColor = Color(0xFF002116))
                                        ) { Text("Setujui & Pulihkan") }
                                        OutlinedButton(
                                            onClick = { scope.launch { adminVm.adminRepo.decideAppeal(ap, false, decisionNote).onSuccess { onShowMessage("Banding ditolak") } } },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Tolak", color = MaterialTheme.colorScheme.error) }
                                    }
                                } else if (ap.adminNote.isNotBlank()) {
                                    Text("Catatan Keputusan: ${ap.adminNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // 7: PENGATURAN APLIKASI & LOG ADMIN (Menu 20 & 22)
                7 -> {
                    var maintenance by remember(appConfig.maintenanceMode) { mutableStateOf(appConfig.maintenanceMode) }
                    var allowReg by remember(appConfig.allowNewRegistrations) { mutableStateOf(appConfig.allowNewRegistrations) }
                    var liveEnabled by remember(appConfig.liveEnabled) { mutableStateOf(appConfig.liveEnabled) }
                    var premEnabled by remember(appConfig.premiumEnabled) { mutableStateOf(appConfig.premiumEnabled) }
                    var maxAcc by remember(appConfig.maxAccountsPerDevice) { mutableStateOf(appConfig.maxAccountsPerDevice.toString()) }
                    var announcement by remember(appConfig.announcement) { mutableStateOf(appConfig.announcement) }

                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Pengaturan Aplikasi Real-Time", style = MaterialTheme.typography.titleMedium)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Mode Pemeliharaan"); Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Izinkan Registrasi Baru"); Switch(checked = allowReg, onCheckedChange = { allowReg = it })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Aktifkan Fitur LIVE"); Switch(checked = liveEnabled, onCheckedChange = { liveEnabled = it })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Aktifkan Upgrade Premium"); Switch(checked = premEnabled, onCheckedChange = { premEnabled = it })
                                }
                                OutlinedTextField(value = maxAcc, onValueChange = { maxAcc = it.filter(Char::isDigit).take(2) }, label = { Text("Maks. Akun per Perangkat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(value = announcement, onValueChange = { announcement = it.take(500) }, label = { Text("Pengumuman Global (Beranda)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(10.dp))
                                Button(onClick = {
                                    scope.launch {
                                        adminVm.adminRepo.updateAppConfig(
                                            maintenance, allowReg, maxAcc.toLongOrNull() ?: 5L,
                                            liveEnabled, premEnabled, appConfig.premiumQrisData,
                                            appConfig.premiumQrisMerchant, appConfig.premiumQrisInstructions, announcement
                                        ).onSuccess { onShowMessage("Pengaturan global diperbarui!") }
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Text("Simpan Pengaturan") }
                            }
                        }
                        item { Text("Log Aktivitas Administrator (${adminLogs.size})", style = MaterialTheme.typography.titleMedium) }
                        items(adminLogs, key = { it.id }) { lg ->
                            LasakGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                                Text("${lg.action} · ${lg.targetType}/${lg.targetId.take(10)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(lg.details, style = MaterialTheme.typography.bodySmall)
                                Text(MediaUtils.formatDateTime(lg.createdAt?.toDate()?.time ?: 0L), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    // User Detail / Ban / Manual Premium Dialog
    selectedUserForAction?.let { u ->
        var banReason by remember { mutableStateOf("Melanggar ketentuan komunitas") }
        var violation by remember { mutableStateOf("Pelanggaran keamanan / spam") }
        AlertDialog(
            onDismissRequest = { selectedUserForAction = null },
            title = { Text("Kelola ${u.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Email: ${u.email}", style = MaterialTheme.typography.bodySmall)
                    Text("Username: @${u.username}", style = MaterialTheme.typography.bodySmall)
                    Text("Device ID: ${u.deviceId}", style = MaterialTheme.typography.labelSmall)
                    Text("Status: ${u.status} · Premium: ${u.premiumTier}", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    Text("Ubah Premium Manual:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { scope.launch { adminVm.adminRepo.updateUserPremiumManual(u.userId, "TWO_WEEKS", 14L).onSuccess { onShowMessage("Premium 14 hari diberikan") } }; selectedUserForAction = null }) { Text("+14 Hr") }
                        TextButton(onClick = { scope.launch { adminVm.adminRepo.updateUserPremiumManual(u.userId, "ONE_MONTH", 30L).onSuccess { onShowMessage("Premium 30 hari diberikan") } }; selectedUserForAction = null }) { Text("+30 Hr") }
                        TextButton(onClick = { scope.launch { adminVm.adminRepo.updateUserPremiumManual(u.userId, "NONE", 0L).onSuccess { onShowMessage("Premium dicabut") } }; selectedUserForAction = null }) { Text("Cabut") }
                    }
                    HorizontalDivider()
                    if (u.status != "BANNED") {
                        OutlinedTextField(value = banReason, onValueChange = { banReason = it }, label = { Text("Alasan Blokir") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = violation, onValueChange = { violation = it }, label = { Text("Info Pelanggaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                adminVm.adminRepo.banOrUnbanUser(u, u.status != "BANNED", banReason, violation)
                                    .onSuccess { onShowMessage(if (u.status == "BANNED") "Akun dibuka kembali" else "Akun diblokir") }
                            }
                            selectedUserForAction = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (u.status == "BANNED") extras.success else MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (u.status == "BANNED") "Buka Blokir Akun" else "Blokir Akun") }
                }
            },
            confirmButton = { TextButton(onClick = { selectedUserForAction = null }) { Text("Tutup") } }
        )
    }
}
