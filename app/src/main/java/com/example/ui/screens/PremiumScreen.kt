package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.ui.components.LasakGlassCard
import com.example.ui.components.PremiumBadge
import com.example.ui.components.SmartImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalLasakColors
import kotlinx.coroutines.launch

@Composable
fun PremiumScreen(
    myAccount: UserAccount,
    appConfig: AppConfig,
    myPayments: List<PremiumPayment>,
    lasakRepo: LasakRepository,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalLasakColors.current

    var selectedPlan by remember { mutableStateOf("TWO_WEEKS") } // TWO_WEEKS | ONE_MONTH
    var proofImage by remember { mutableStateOf("") }
    var referenceNote by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }

    val proofPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                MediaUtils.compressUriToBase64DataUrl(context, uri, maxDimension = 560, quality = 68)
                    .onSuccess { proofImage = it }
                    .onFailure { onShowMessage(it.message ?: "Gagal membaca gambar bukti") }
            }
        }
    }

    val selectedNominal = if (selectedPlan == "TWO_WEEKS") 5000 else 20000
    val selectedLabel = if (selectedPlan == "TWO_WEEKS") "2 Minggu (14 Hari)" else "1 Bulan (30 Hari)"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner
        item {
            Box(modifier = Modifier.fillMaxWidth().height(164.dp).clip(MaterialTheme.shapes.large)) {
                Image(
                    painter = painterResource(id = R.drawable.img_premium_crown),
                    contentDescription = "LASAK CHAT Premium",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0x55000000), Color(0xEE070B14))))
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    PremiumBadge()
                    Column {
                        Text("LASAK CHAT Premium", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                        Text(
                            if (myAccount.activePremium) "Aktif · Sisa ${MediaUtils.formatRemainingDuration(myAccount.premiumExpiresAtMillis)}"
                            else "Lencana eksklusif, sorotan komentar LIVE & prioritas fitur.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDDE6FA)
                        )
                    }
                }
            }
        }

        // Plan Selector
        item {
            Text("Pilih Paket Berlangganan", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PlanCard(
                    title = "2 Minggu",
                    price = "Rp5.000",
                    subtitle = "14 hari penuh",
                    selected = selectedPlan == "TWO_WEEKS",
                    onClick = { selectedPlan = "TWO_WEEKS" },
                    modifier = Modifier.weight(1f)
                )
                PlanCard(
                    title = "1 Bulan",
                    price = "Rp20.000",
                    subtitle = "30 hari penuh",
                    selected = selectedPlan == "ONE_MONTH",
                    onClick = { selectedPlan = "ONE_MONTH" },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Admin QRIS Display
        item {
            LasakGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = extras.goldAccent.copy(alpha = 0.45f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("QRIS Resmi Admin", style = MaterialTheme.typography.titleMedium)
                    StatusPill(selectedLabel, extras.goldAccent)
                }
                Spacer(Modifier.height(6.dp))
                Text("Nominal Pembayaran: ${MediaUtils.formatRupiah(selectedNominal)}", style = MaterialTheme.typography.headlineMedium, color = extras.goldAccent)
                Text("Merchant: ${appConfig.premiumQrisMerchant.ifBlank { "LASAK CHAT Official" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))

                if (appConfig.premiumQrisData.isNotBlank()) {
                    SmartImage(
                        data = appConfig.premiumQrisData,
                        contentDescription = "QRIS Admin Premium",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                    )
                } else {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = extras.goldAccent, modifier = Modifier.size(32.dp))
                            Text(
                                "Administrator belum mengunggah gambar QRIS Premium. Silakan hubungi $PRIMARY_ADMIN_EMAIL.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(appConfig.premiumQrisInstructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Proof Submission
        item {
            LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Unggah Bukti Pembayaran", style = MaterialTheme.typography.titleMedium)
                Text("Akun Premium hanya aktif setelah diverifikasi manual oleh administrator.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                if (proofImage.isNotBlank()) {
                    SmartImage(
                        data = proofImage,
                        contentDescription = "Bukti transfer",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black)
                    )
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedButton(
                    onClick = { proofPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Upload, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (proofImage.isBlank()) "Pilih Gambar Bukti Transfer" else "Ganti Bukti Transfer")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = referenceNote,
                    onValueChange = { referenceNote = it.take(200) },
                    label = { Text("Catatan / Nama Pengirim (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        submitting = true
                        scope.launch {
                            lasakRepo.submitPremiumPayment(
                                userName = myAccount.displayName,
                                userEmail = myAccount.email,
                                plan = selectedPlan,
                                proofData = proofImage,
                                referenceNote = referenceNote
                            ).onSuccess {
                                onShowMessage("Bukti pembayaran dikirim! Menunggu verifikasi admin.")
                                proofImage = ""
                                referenceNote = ""
                            }.onFailure { onShowMessage(it.message ?: "Gagal mengirim bukti") }
                            submitting = false
                        }
                    },
                    enabled = !submitting && proofImage.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(if (submitting) "Mengirim..." else "Kirim Permintaan Upgrade")
                }
            }
        }

        // Payment History
        if (myPayments.isNotEmpty()) {
            item { Text("Riwayat Pembayaran Premium", style = MaterialTheme.typography.titleMedium) }
            items(myPayments, key = { it.id }) { p ->
                LasakGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(if (p.plan == "TWO_WEEKS") "Paket 2 Minggu · Rp5.000" else "Paket 1 Bulan · Rp20.000", style = MaterialTheme.typography.titleSmall)
                            Text(MediaUtils.formatDateTime(p.createdAt?.toDate()?.time ?: 0L), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (p.adminNote.isNotBlank()) {
                                Text("Catatan Admin: ${p.adminNote}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        StatusPill(
                            label = p.status,
                            color = when (p.status) {
                                "APPROVED" -> extras.success
                                "REJECTED" -> MaterialTheme.colorScheme.error
                                else -> extras.goldAccent
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanCard(
    title: String,
    price: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gold = LocalLasakColors.current.goldAccent
    LasakGlassCard(
        modifier = modifier,
        onClick = onClick,
        borderColor = if (selected) gold else MaterialTheme.colorScheme.outlineVariant,
        containerColor = if (selected) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (selected) Icon(Icons.Rounded.CheckCircle, null, tint = gold, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(price, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = if (selected) gold else MaterialTheme.colorScheme.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
