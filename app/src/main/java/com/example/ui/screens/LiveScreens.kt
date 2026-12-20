package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalLasakColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LiveExploreScreen(
    myAccount: UserAccount,
    liveStreams: List<LiveStream>,
    myAccess: List<LiveAccess>,
    pendingHostCount: Int,
    onOpenStream: (LiveStream) -> Unit,
    onOpenHostStudio: () -> Unit,
    onOpenInfoCenter: () -> Unit
) {
    var modeFilter by remember { mutableStateOf("ALL") } // ALL, FREE, LOCK
    val extras = LocalLasakColors.current

    val activeStreams = remember(liveStreams, modeFilter) {
        liveStreams
            .filter { it.status != "ENDED" }
            .filter { modeFilter == "ALL" || it.mode == modeFilter }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = modeFilter == "ALL", onClick = { modeFilter = "ALL" }, label = { Text("Semua") })
                FilterChip(selected = modeFilter == "FREE", onClick = { modeFilter = "FREE" }, label = { Text("Gratis") })
                FilterChip(selected = modeFilter == "LOCK", onClick = { modeFilter = "LOCK" }, label = { Text("LIVE LOCK") })
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onOpenInfoCenter) {
                    Icon(Icons.Rounded.Info, contentDescription = "Pusat Informasi LIVE", tint = MaterialTheme.colorScheme.primary)
                }
            }

            // Host Studio Card
            LasakGlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenHostStudio,
                borderColor = extras.liveBadge.copy(alpha = 0.4f),
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier.size(44.dp).background(extras.liveBadge.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.VideoSettings, contentDescription = null, tint = extras.liveBadge)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Studio Host & Kelola QRIS", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (pendingHostCount > 0) "$pendingHostCount permintaan akses LIVE LOCK menunggu verifikasi"
                            else "Mulai LIVE Gratis, atur LIVE LOCK, dan kelola QRIS pribadi Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pendingHostCount > 0) extras.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (pendingHostCount > 0) {
                        Badge { Text("$pendingHostCount") }
                    } else {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (activeStreams.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Sensors,
                    title = "Belum ada siaran LIVE aktif",
                    subtitle = "Mulai siaran langsung Gratis dengan batas waktu atau LIVE LOCK berbayar dengan QRIS Anda sendiri.",
                    actionLabel = "Mulai Siaran LIVE",
                    onAction = onOpenHostStudio
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(activeStreams, key = { it.id }) { stream ->
                        val isLock = stream.mode == "LOCK"
                        val hasAccess = stream.hostUid == myAccount.userId ||
                            myAccess.any { it.streamId == stream.id && it.expiresAtMillis > System.currentTimeMillis() }

                        Surface(
                            onClick = { onOpenStream(stream) },
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth().height(190.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                    painter = painterResource(if (isLock) R.drawable.img_live_lock_vault else R.drawable.img_live_stage_free),
                                    contentDescription = stream.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Brush.verticalGradient(listOf(Color(0x55000000), Color(0xEE060A14))))
                                )
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(
                                                label = if (isLock) "LIVE LOCK" else "LIVE GRATIS",
                                                color = if (isLock) extras.goldAccent else extras.success,
                                                icon = if (isLock) Icons.Rounded.Lock else Icons.Rounded.Sensors
                                            )
                                            if (isLock && hasAccess) {
                                                StatusPill("IZIN AKTIF", extras.success, Icons.Rounded.CheckCircle)
                                            }
                                        }
                                        StatusPill("${stream.viewerCount} penonton", Color.White, Icons.Rounded.Visibility)
                                    }
                                    Column {
                                        Text(stream.title, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (isLock) "Host: ${stream.hostName} · ${MediaUtils.formatRupiah(stream.lockPriceIdr)} / ${stream.lockDurationMinutes} mnt"
                                            else "Host: ${stream.hostName} · Gratis ${stream.freeDurationMinutes} mnt",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFD5E1F8)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onOpenHostStudio,
            icon = { Icon(Icons.Rounded.Sensors, null) },
            text = { Text("Mulai LIVE") },
            containerColor = extras.liveBadge,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp).testTag("start_live_fab")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveInfoCenterScreen(
    accepted: Boolean,
    lasakRepo: LasakRepository,
    onBack: () -> Unit,
    onAccepted: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    var checked by remember { mutableStateOf(accepted) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali") } },
                title = { Text("Pusat Informasi LIVE") }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoGuideCard("1. Perbedaan LIVE GRATIS & LIVE LOCK", "LIVE GRATIS dapat ditonton semua pengguna selama durasi gratis yang Anda atur (5, 10, 30 menit, 1 jam, atau kustom). LIVE LOCK mengunci siaran khusus bagi penonton yang sudah membayar dan Anda verifikasi.")
            InfoGuideCard("2. Mengatur Durasi LIVE GRATIS", "Tentukan berapa menit siaran terbuka gratis. Setelah durasi habis, sistem otomatis mengakhiri sesi atau mengubahnya ke mode LIVE LOCK jika diaktifkan.")
            InfoGuideCard("3. Mengatur QRIS Pribadi Host", "Di Studio Host, unggah gambar QRIS Anda sendiri beserta nama merchant dan instruksi. Hanya Anda yang dapat mengubah atau menghapus QRIS milik Anda.")
            InfoGuideCard("4. Menentukan Harga & Durasi LIVE LOCK", "Atur nominal akses (Rp) dan masa tonton (menit) sesuai nilai konten Anda. Penonton akan melihat harga dan QRIS Anda secara otomatis pada halaman kunci.")
            InfoGuideCard("5. Verifikasi Pembayaran Manual", "JANGAN pernah memberikan akses tanpa memeriksa bukti transfer! Periksa mutasi pada m-banking/e-wallet Anda, lalu klik Setujui atau Tolak di tab Permintaan Akses.")
            InfoGuideCard("6. Hak, Tanggung Jawab & Anti-Penipuan", "Host bertanggung jawab penuh atas konten dan transaksi QRIS. Segala bentuk penipuan, konten ilegal, atau penyalahgunaan akan mengakibatkan pemblokiran akun dan perangkat secara permanen.")

            LasakGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = checked, onCheckedChange = { checked = it })
                    Text(
                        "Saya telah membaca dan menyetujui seluruh ketentuan Host LIVE LASAK CHAT.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        scope.launch {
                            lasakRepo.acceptLiveTerms()
                                .onSuccess { onAccepted() }
                                .onFailure { onShowMessage(it.message ?: "Gagal menyimpan persetujuan.") }
                        }
                    },
                    enabled = checked,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("accept_live_terms_button")
                ) { Text("Setuju & Lanjut ke Studio Host") }
            }
        }
    }
}

@Composable
private fun InfoGuideCard(title: String, body: String) {
    LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostStudioScreen(
    myAccount: UserAccount,
    myQris: QrisConfig?,
    hostPayments: List<LivePayment>,
    myStreams: List<LiveStream>,
    followerUids: List<String>,
    liveRepo: LiveRepository,
    onBack: () -> Unit,
    onOpenStream: (LiveStream) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalLasakColors.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Buat LIVE, 1=QRIS Saya, 2=Verifikasi
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("FREE") }
    var freeMinutes by remember { mutableStateOf("10") }
    var afterFreeAction by remember { mutableStateOf("END_STREAM") }
    var lockPrice by remember { mutableStateOf("15000") }
    var lockMinutes by remember { mutableStateOf("60") }
    var starting by remember { mutableStateOf(false) }

    var merchantName by remember(myQris) { mutableStateOf(myQris?.merchantName ?: myAccount.displayName) }
    var qrisInstructions by remember(myQris) {
        mutableStateOf(myQris?.instructions ?: "Transfer sesuai nominal via QRIS, lalu kirim bukti pembayaran untuk verifikasi manual host.")
    }
    var pendingQrisImage by remember { mutableStateOf<String?>(null) }

    val qrisPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                MediaUtils.compressUriToBase64DataUrl(context, uri, maxDimension = 560, quality = 72)
                    .onSuccess { pendingQrisImage = it }
                    .onFailure { onShowMessage(it.message ?: "Gagal membaca gambar QRIS") }
            }
        }
    }

    val pendingCount = hostPayments.count { it.status == "PENDING" }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali") } },
                title = { Text("Studio Host LIVE") }
            )
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Mulai LIVE") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("QRIS Saya") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Verifikasi ($pendingCount)") })
            }

            when (selectedTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val activeMine = myStreams.filter { it.hostUid == myAccount.userId && it.status != "ENDED" }
                        if (activeMine.isNotEmpty()) {
                            Text("Siaran Aktif Anda", style = MaterialTheme.typography.titleMedium)
                            activeMine.forEach { st ->
                                LasakGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = extras.liveBadge.copy(alpha = 0.45f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(st.title, style = MaterialTheme.typography.titleSmall)
                                            Text("${st.mode} · ${st.status} · ${st.viewerCount} penonton", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Row {
                                            TextButton(onClick = { onOpenStream(st) }) { Text("Masuk") }
                                            TextButton(onClick = {
                                                scope.launch { liveRepo.updateLiveStreamStatus(st.id, st.mode, "ENDED") }
                                            }) { Text("Akhiri", color = MaterialTheme.colorScheme.error) }
                                        }
                                    }
                                }
                            }
                            HorizontalDivider()
                        }

                        LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Buat Sesi Siaran Langsung Baru", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, label = { Text("Judul Siaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = description, onValueChange = { description = it.take(500) }, label = { Text("Deskripsi (Opsional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(12.dp))
                            Text("Pilih Mode Siaran", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = mode == "FREE",
                                    onClick = { mode = "FREE" },
                                    leadingIcon = { Icon(Icons.Rounded.Sensors, null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("LIVE GRATIS") }
                                )
                                FilterChip(
                                    selected = mode == "LOCK",
                                    onClick = { mode = "LOCK" },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("LIVE LOCK") }
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                            if (mode == "FREE") {
                                Text("Durasi Akses Gratis (menit)", style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("5", "10", "30", "60").forEach { d ->
                                        FilterChip(
                                            selected = freeMinutes == d,
                                            onClick = { freeMinutes = d },
                                            label = { Text(if (d == "60") "1 Jam" else "${d}m") }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = freeMinutes,
                                    onValueChange = { freeMinutes = it.filter(Char::isDigit).take(3) },
                                    label = { Text("Durasi Kustom (menit)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Text("Setelah Durasi Gratis Berakhir:", style = MaterialTheme.typography.labelLarge)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = afterFreeAction == "END_STREAM", onClick = { afterFreeAction = "END_STREAM" })
                                    Text("Hentikan Akses / Akhiri Siaran", style = MaterialTheme.typography.bodySmall)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = afterFreeAction == "SWITCH_TO_LOCK", onClick = { afterFreeAction = "SWITCH_TO_LOCK" })
                                    Text("Ubah Otomatis ke LIVE LOCK", style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            if (mode == "LOCK" || afterFreeAction == "SWITCH_TO_LOCK") {
                                Spacer(Modifier.height(10.dp))
                                if (myQris == null || myQris.imageData.isBlank()) {
                                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            "Perhatian: Anda belum mengunggah gambar QRIS di tab 'QRIS Saya'.",
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                                OutlinedTextField(
                                    value = lockPrice,
                                    onValueChange = { lockPrice = it.filter(Char::isDigit).take(8) },
                                    label = { Text("Harga Akses LIVE LOCK (Rp)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = lockMinutes,
                                    onValueChange = { lockMinutes = it.filter(Char::isDigit).take(4) },
                                    label = { Text("Durasi Menonton (menit)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    starting = true
                                    scope.launch {
                                        liveRepo.startLiveStream(
                                            hostName = myAccount.displayName,
                                            hostUsername = myAccount.username,
                                            title = title,
                                            description = description,
                                            category = "Ngobrol",
                                            mode = mode,
                                            freeDurationMinutes = freeMinutes.toIntOrNull() ?: 10,
                                            afterFreeAction = afterFreeAction,
                                            lockPriceIdr = lockPrice.toIntOrNull() ?: 0,
                                            lockDurationMinutes = lockMinutes.toIntOrNull() ?: 60,
                                            followerUids = followerUids
                                        ).onSuccess {
                                            onShowMessage("Siaran LIVE berhasil dimulai!")
                                            title = ""
                                            description = ""
                                        }.onFailure {
                                            onShowMessage(it.message ?: "Gagal memulai LIVE")
                                        }
                                        starting = false
                                    }
                                },
                                enabled = !starting && title.trim().length >= 3,
                                modifier = Modifier.fillMaxWidth().height(52.dp)
                            ) {
                                Icon(Icons.Rounded.Sensors, null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (starting) "Memulai..." else "Mulai Siaran Sekarang")
                            }
                        }
                    }
                }
                1 -> {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("QRIS Pribadi Host", style = MaterialTheme.typography.titleMedium)
                            Text("Hanya Anda yang dapat mengatur, mengganti, atau menghapus gambar QRIS ini.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(12.dp))
                            val previewData = pendingQrisImage ?: myQris?.imageData.orEmpty()
                            if (previewData.isNotBlank()) {
                                SmartImage(
                                    data = previewData,
                                    contentDescription = "QRIS Host",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                            OutlinedButton(
                                onClick = { qrisPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.QrCodeScanner, null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (previewData.isBlank()) "Pilih Gambar QRIS" else "Ganti Gambar QRIS")
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(value = merchantName, onValueChange = { merchantName = it.take(80) }, label = { Text("Nama Merchant / Pemilik QRIS") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = qrisInstructions, onValueChange = { qrisInstructions = it.take(600) }, label = { Text("Petunjuk Pembayaran") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        val finalImg = pendingQrisImage ?: myQris?.imageData.orEmpty()
                                        scope.launch {
                                            liveRepo.saveHostQris(finalImg, merchantName, qrisInstructions)
                                                .onSuccess { pendingQrisImage = null; onShowMessage("QRIS berhasil disimpan!") }
                                                .onFailure { onShowMessage(it.message ?: "Gagal menyimpan QRIS") }
                                        }
                                    },
                                    enabled = (pendingQrisImage ?: myQris?.imageData).orEmpty().isNotBlank(),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Simpan QRIS") }
                                if (myQris != null) {
                                    OutlinedButton(onClick = {
                                        scope.launch {
                                            liveRepo.deleteHostQris()
                                                .onSuccess { pendingQrisImage = null; onShowMessage("QRIS dihapus") }
                                        }
                                    }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (hostPayments.isEmpty()) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "Belum ada permintaan akses LIVE LOCK",
                            subtitle = "Bukti pembayaran dari penonton akan muncul di sini untuk Anda verifikasi secara manual."
                        )
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(hostPayments, key = { it.id }) { pay ->
                                var note by remember { mutableStateOf("") }
                                LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pay.payerName, style = MaterialTheme.typography.titleSmall)
                                            Text("${pay.streamTitle} · ${MediaUtils.formatRupiah(pay.amountIdr)} (${pay.durationMinutes} mnt)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(
                                            label = pay.status,
                                            color = when (pay.status) {
                                                "APPROVED" -> extras.success
                                                "REJECTED" -> MaterialTheme.colorScheme.error
                                                else -> extras.goldAccent
                                            }
                                        )
                                    }
                                    if (pay.referenceNote.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text("Catatan pengirim: ${pay.referenceNote}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    SmartImage(
                                        data = pay.proofData,
                                        contentDescription = "Bukti pembayaran ${pay.payerName}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black)
                                    )
                                    if (pay.status == "PENDING") {
                                        Spacer(Modifier.height(8.dp))
                                        OutlinedTextField(value = note, onValueChange = { note = it.take(200) }, label = { Text("Catatan Verifikasi (Opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = {
                                                    scope.launch {
                                                        liveRepo.hostVerifyLivePayment(pay, true, note)
                                                            .onSuccess { onShowMessage("Pembayaran disetujui, akses penonton aktif!") }
                                                            .onFailure { onShowMessage(it.message ?: "Gagal verifikasi") }
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.buttonColors(containerColor = extras.success, contentColor = Color(0xFF002116))
                                            ) { Text("Setujui") }
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        liveRepo.hostVerifyLivePayment(pay, false, note)
                                                            .onSuccess { onShowMessage("Pembayaran ditolak.") }
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Tolak", color = MaterialTheme.colorScheme.error) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiveViewerRoomScreen(
    stream: LiveStream,
    myAccount: UserAccount,
    myAccess: List<LiveAccess>,
    myLivePayments: List<LivePayment>,
    myFollows: List<FollowEdge>,
    liveRepo: LiveRepository,
    lasakRepo: LasakRepository,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalLasakColors.current

    val isHost = stream.hostUid == myAccount.userId
    val isFollowing = myFollows.any { it.targetUid == stream.hostUid }

    val hostQris by remember(stream.hostUid) {
        liveRepo.observeQrisConfig(stream.hostUid)
    }.collectAsState(initial = null)
    val comments by remember(stream.id) {
        liveRepo.observeLiveComments(stream.id)
    }.collectAsState(initial = emptyList())
    val viewers by remember(stream.id) {
        liveRepo.observeLiveViewers(stream.id)
    }.collectAsState(initial = emptyList())

    var commentText by remember { mutableStateOf("") }
    var isMuted by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showViewersSheet by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var proofImage by remember { mutableStateOf("") }
    var refNote by remember { mutableStateOf("") }
    var submittingProof by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val activeAccess = myAccess.firstOrNull { it.streamId == stream.id && it.expiresAtMillis > nowMillis }
    val pendingPayment = myLivePayments.firstOrNull { it.streamId == stream.id && it.status == "PENDING" }

    val freeExpiryMillis = if (stream.mode == "FREE" && stream.freeDurationMinutes > 0) {
        stream.startedAtMillis + stream.freeDurationMinutes * 60_000L
    } else Long.MAX_VALUE
    val freeExpired = stream.mode == "FREE" && stream.freeDurationMinutes > 0 && nowMillis >= freeExpiryMillis

    // Handle FREE duration expiration
    LaunchedEffect(freeExpired) {
        if (freeExpired && stream.status == "LIVE") {
            if (stream.afterFreeAction == "SWITCH_TO_LOCK") {
                liveRepo.updateLiveStreamStatus(stream.id, "LOCK", "LOCKED")
            } else if (isHost) {
                liveRepo.updateLiveStreamStatus(stream.id, "FREE", "ENDED")
            }
        }
    }

    val unlocked = isHost || (stream.mode == "FREE" && !freeExpired && stream.status == "LIVE") || (activeAccess != null)

    // Viewer presence
    DisposableEffect(stream.id) {
        scope.launch { liveRepo.joinAsViewer(stream.id, myAccount.displayName, myAccount.username) }
        onDispose {
            scope.launch { liveRepo.leaveAsViewer(stream.id, stream.viewerCount) }
        }
    }

    val proofPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                MediaUtils.compressUriToBase64DataUrl(context, uri, maxDimension = 560, quality = 68)
                    .onSuccess { proofImage = it }
                    .onFailure { onShowMessage(it.message ?: "Gagal memuat bukti pembayaran") }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF050811))) {
        if (!unlocked) {
            // --- LIVE LOCK PAYWALL ---
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Keluar", tint = Color.White) }
                    StatusPill("LIVE LOCK BERBAYAR", extras.goldAccent, Icons.Rounded.Lock)
                    IconButton(onClick = { showReportDialog = true }) { Icon(Icons.Rounded.Flag, "Laporkan", tint = Color.White) }
                }

                Box(modifier = Modifier.fillMaxWidth().height(150.dp).clip(MaterialTheme.shapes.large)) {
                    Image(painter = painterResource(R.drawable.img_live_lock_vault), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Box(modifier = Modifier.fillMaxSize().background(Color(0x99060A14)))
                    Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = extras.goldAccent, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(stream.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("Host: ${stream.hostName} · ${MediaUtils.formatRupiah(stream.lockPriceIdr)} / ${stream.lockDurationMinutes} mnt", color = Color(0xFFD5E1F8), style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (freeExpired && stream.afterFreeAction == "END_STREAM") {
                    LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Durasi LIVE Gratis Telah Berakhir", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                        Text("Host telah mengatur agar akses gratis berakhir otomatis.", style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    LasakGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = extras.goldAccent.copy(alpha = 0.45f)) {
                        Text("QRIS Host: ${hostQris?.merchantName ?: stream.hostName}", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("Nominal Wajib: ${MediaUtils.formatRupiah(stream.lockPriceIdr)}", style = MaterialTheme.typography.headlineMedium, color = extras.goldAccent)
                        Text("Durasi Izin Menonton: ${stream.lockDurationMinutes} menit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        if (hostQris?.imageData.orEmpty().isNotBlank()) {
                            SmartImage(
                                data = hostQris!!.imageData,
                                contentDescription = "QRIS Host",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                            )
                        } else {
                            Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                Text("Host belum mengunggah gambar QRIS. Silakan hubungi host atau coba lagi nanti.", modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(hostQris?.instructions ?: "Lakukan pembayaran sesuai nominal melalui aplikasi pembayaran Anda, lalu unggah bukti transfer.", style = MaterialTheme.typography.bodySmall)
                    }

                    if (pendingPayment != null) {
                        LasakGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.primary) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Column {
                                    Text("Menunggu Verifikasi Host", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    Text("Bukti bayar sudah terkirim. Akses otomatis terbuka setelah host menyetujui pembayaran Anda.", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    } else {
                        LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Kirim Bukti Pembayaran", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            if (proofImage.isNotBlank()) {
                                SmartImage(data = proofImage, contentDescription = "Pratinjau bukti", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black))
                                Spacer(Modifier.height(8.dp))
                            }
                            OutlinedButton(
                                onClick = { proofPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Upload, null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (proofImage.isBlank()) "Pilih Bukti Transfer" else "Ganti Bukti Transfer")
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = refNote, onValueChange = { refNote = it.take(200) }, label = { Text("Catatan / Nama Pengirim (Opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    submittingProof = true
                                    scope.launch {
                                        liveRepo.submitLiveLockPayment(stream, myAccount.displayName, proofImage, refNote)
                                            .onSuccess {
                                                onShowMessage("Bukti pembayaran dikirim! Menunggu verifikasi manual host.")
                                                proofImage = ""
                                                refNote = ""
                                            }
                                            .onFailure { onShowMessage(it.message ?: "Gagal mengirim bukti") }
                                        submittingProof = false
                                    }
                                },
                                enabled = !submittingProof && proofImage.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text(if (submittingProof) "Mengirim..." else "Kirim Bukti untuk Verifikasi")
                            }
                        }
                    }
                }
            }
        } else {
            // --- UNLOCKED LIVE STREAM STAGE ---
            Image(
                painter = painterResource(if (stream.mode == "LOCK") R.drawable.img_live_lock_vault else R.drawable.img_live_stage_free),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x99000000), Color(0x33000000), Color(0xDD04070D)))))

            Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(14.dp)) {
                // Top Bar
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Keluar", tint = Color.White) }
                        UserAvatar(name = stream.hostName, avatarData = "", size = 38.dp, online = true)
                        Column {
                            Text(stream.hostName, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("@${stream.hostUsername}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFCCD9F2))
                        }
                        if (!isHost) {
                            FilledTonalButton(
                                onClick = {
                                    scope.launch { lasakRepo.toggleFollow(stream.hostUid, isFollowing, myAccount.displayName) }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text(if (isFollowing) "Mengikuti" else "Ikuti", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    Row {
                        IconButton(onClick = { showViewersSheet = true }) {
                            Icon(Icons.Rounded.People, "Daftar penonton", tint = Color.White)
                        }
                        IconButton(onClick = { isMuted = !isMuted }) {
                            Icon(if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, "Suara", tint = Color.White)
                        }
                        IconButton(onClick = { isFullscreen = !isFullscreen }) {
                            Icon(if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen, "Layar penuh", tint = Color.White)
                        }
                    }
                }

                // Timer & mode badges
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 8.dp)) {
                    StatusPill(
                        label = if (stream.mode == "LOCK") "LIVE LOCK" else "LIVE GRATIS",
                        color = if (stream.mode == "LOCK") extras.goldAccent else extras.success,
                        icon = if (stream.mode == "LOCK") Icons.Rounded.LockOpen else Icons.Rounded.Sensors
                    )
                    StatusPill("${viewers.size.coerceAtLeast(stream.viewerCount.toInt())}", Color.White, Icons.Rounded.Visibility)
                    if (stream.mode == "FREE" && stream.freeDurationMinutes > 0) {
                        StatusPill("Sisa ${MediaUtils.formatRemainingDuration(freeExpiryMillis)}", extras.liveBadge, Icons.Rounded.Timer)
                    } else if (activeAccess != null) {
                        StatusPill("Izin ${MediaUtils.formatRemainingDuration(activeAccess.expiresAtMillis)}", extras.goldAccent, Icons.Rounded.Timer)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (!isFullscreen) {
                    // Comments feed
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(comments, key = { it.id }) { c ->
                            Surface(color = Color(0x88070B14), shape = RoundedCornerShape(14.dp)) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        c.authorName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (c.authorPremium) extras.goldAccent else MaterialTheme.colorScheme.primary
                                    )
                                    Text(c.text, style = MaterialTheme.typography.bodySmall, color = Color.White)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    // Bottom interaction bar
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = commentText,
                            onValueChange = { commentText = it.take(500) },
                            placeholder = { Text("Tulis komentar...", color = Color(0xFF9CB0D4)) },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = Color(0x990D1423),
                                unfocusedContainerColor = Color(0x880D1423)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val txt = commentText
                                commentText = ""
                                if (txt.isNotBlank()) scope.launch { liveRepo.postLiveComment(stream.id, myAccount.displayName, myAccount.activePremium, txt) }
                            },
                            modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
                        ) { Icon(Icons.AutoMirrored.Rounded.Send, "Kirim komentar", tint = Color(0xFF001F24)) }
                        IconButton(onClick = { scope.launch { liveRepo.sendLiveLike(stream.id) } }) {
                            Icon(Icons.Rounded.Favorite, "Suka", tint = extras.liveBadge)
                        }
                        IconButton(onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Tonton LIVE \"${stream.title}\" oleh ${stream.hostName} di LASAK CHAT!")
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Bagikan Siaran LIVE"))
                        }) { Icon(Icons.Rounded.Share, "Bagikan", tint = Color.White) }
                        IconButton(onClick = { showReportDialog = true }) {
                            Icon(Icons.Rounded.Flag, "Laporkan siaran", tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showViewersSheet) {
        AlertDialog(
            onDismissRequest = { showViewersSheet = false },
            title = { Text("Daftar Penonton (${viewers.size})") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(viewers, key = { it.id }) { v ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            UserAvatar(name = v.displayName, avatarData = "", size = 34.dp, online = true)
                            Column {
                                Text(v.displayName, style = MaterialTheme.typography.titleSmall)
                                Text("@${v.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showViewersSheet = false }) { Text("Tutup") } }
        )
    }

    if (showReportDialog) {
        ReportDialog(
            title = "Laporkan Siaran LIVE",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                scope.launch {
                    lasakRepo.submitReport("LIVE", stream.id, stream.title, reason, details)
                        .onSuccess { onShowMessage("Laporan siaran berhasil dikirim.") }
                    showReportDialog = false
                }
            }
        )
    }
}
