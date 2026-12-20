package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.*
import com.example.ui.components.LasakGlassCard
import com.example.ui.components.LasakLogoBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalLasakColors
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Futuristic hero art backdrop
        Image(
            painter = painterResource(id = R.drawable.img_auth_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(64.dp))
            LasakLogoBadge(size = 86.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "LASAK CHAT",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Komunikasi sosial modern, grup real-time & live streaming eksklusif dalam satu ekosistem futuristik.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))

            // Feature highlights
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AuthFeaturePill(Icons.Rounded.ChatBubble, "Chat & Grup", Modifier.weight(1f))
                AuthFeaturePill(Icons.Rounded.Sensors, "LIVE & LOCK", Modifier.weight(1f))
                AuthFeaturePill(Icons.Rounded.VerifiedUser, "Aman", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(28.dp))

            LasakGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            ) {
                Text(
                    text = "Masuk / Daftar dengan Gmail",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Gunakan akun Google (Gmail) Anda untuk masuk secara aman. Maksimal 5 akun diizinkan per perangkat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        isLoading = true
                        errorMessage = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = { isLoading = false }
                        )
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Menghubungkan...")
                    } else {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Lanjutkan dengan Google", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Dengan masuk, Anda menyetujui ketentuan komunitas & sistem keamanan anti multi-akun LASAK CHAT.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AuthFeaturePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

@Composable
fun OnboardingScreen(
    email: String,
    defaultDisplayName: String,
    lasakRepo: LasakRepository,
    deviceRecord: DeviceRecord?,
    onCompleted: () -> Unit,
    onSignOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var displayName by remember { mutableStateOf(defaultDisplayName.ifBlank { email.substringBefore("@") }) }
    var username by remember { mutableStateOf(MediaUtils.sanitizeUsername(email.substringBefore("@"))) }
    var bio by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var limitWarning by remember { mutableStateOf<RegistrationResult.DeviceLimitReached?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LasakLogoBadge(size = 64.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text("Lengkapi Identitas Akun", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Masuk sebagai $email",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))

        val usedSlots = deviceRecord?.accountUids?.size ?: 0
        StatusPill(
            label = "Slot Perangkat: $usedSlots / $MAX_ACCOUNTS_PER_DEVICE akun",
            color = if (usedSlots >= MAX_ACCOUNTS_PER_DEVICE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            icon = Icons.Rounded.Devices
        )

        if (limitWarning != null) {
            Spacer(modifier = Modifier.height(16.dp))
            LasakGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = MaterialTheme.colorScheme.error,
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Text("Batas Multi-Akun Tercapai", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Perangkat ini telah mencapai batas maksimal $MAX_ACCOUNTS_PER_DEVICE akun LASAK CHAT. " +
                        "Percobaan berulang dapat menyebabkan pembatasan perangkat otomatis. (ID: ${limitWarning!!.deviceId})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(60) },
                label = { Text("Nama Tampilan") },
                leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = MediaUtils.sanitizeUsername(it) },
                label = { Text("Nama Pengguna Unik") },
                prefix = { Text("@") },
                leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                supportingText = { Text("Minimal 3 karakter: huruf kecil, angka, titik, underscore") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("onboarding_username_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(240) },
                label = { Text("Bio (Opsional)") },
                leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = {
                    loading = true
                    errorMsg = null
                    limitWarning = null
                    scope.launch {
                        when (val res = lasakRepo.completeOnboarding(displayName, username, bio)) {
                            RegistrationResult.Success -> onCompleted()
                            is RegistrationResult.DeviceLimitReached -> limitWarning = res
                            is RegistrationResult.DeviceBlocked -> errorMsg = "Perangkat dibatasi (${res.caseId}): ${res.reason}"
                            is RegistrationResult.Error -> errorMsg = res.message
                        }
                        loading = false
                    }
                },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_submit_button")
            ) {
                if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                else Text("Buat Akun LASAK CHAT")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        TextButton(onClick = onSignOut) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Keluar / Ganti Akun Google")
        }
    }
}

@Composable
fun BannedAppealScreen(
    account: UserAccount?,
    deviceRecord: DeviceRecord?,
    userEmail: String,
    lasakRepo: LasakRepository,
    myAppeals: List<Appeal>,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAppealForm by remember { mutableStateOf(false) }
    var lastName by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("Kesalahpahaman / Tidak Sengaja") }
    var explanation by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val isDeviceBlocked = deviceRecord?.blocked == true
    val reasonText = when {
        account?.status == "BANNED" -> account.blockReason.ifBlank { "Pelanggaran ketentuan layanan LASAK CHAT." }
        isDeviceBlocked -> deviceRecord?.blockReason?.ifBlank { "Perangkat terdeteksi melakukan aktivitas mencurigakan." } ?: ""
        else -> "Pembatasan keamanan."
    }
    val violationText = account?.violationInfo?.ifBlank { "Sistem keamanan mendeteksi indikasi pelanggaran kebijakan." }
        ?: "Deteksi otomatis perangkat multi-akun / aktivitas tidak wajar."
    val caseId = (account?.caseId?.takeIf { it.isNotBlank() }
        ?: deviceRecord?.caseId?.takeIf { it.isNotBlank() }
        ?: MediaUtils.generateCaseId())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .size(78.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.errorContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.GppBad, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(42.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "AKSES LASAK CHAT DIBATASI",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isDeviceBlocked) "Perangkat ini sedang dibatasi sementara." else "Akun Anda sedang dinonaktifkan sementara.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(18.dp))
        LasakGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)) {
            InfoRow("Alasan Pembatasan", reasonText)
            Spacer(modifier = Modifier.height(8.dp))
            InfoRow("Informasi Pelanggaran", violationText)
            Spacer(modifier = Modifier.height(8.dp))
            InfoRow("ID Kasus", caseId)
            Spacer(modifier = Modifier.height(8.dp))
            InfoRow("ID Perangkat", lasakRepo.currentDeviceId())
            Spacer(modifier = Modifier.height(8.dp))
            val latestAppeal = myAppeals.firstOrNull()
            InfoRow(
                "Status Permintaan",
                when (latestAppeal?.status) {
                    "PENDING" -> "Banding Sedang Ditinjau"
                    "REJECTED" -> "Banding Ditolak (${latestAppeal.adminNote})"
                    "APPROVED" -> "Banding Disetujui"
                    else -> "Belum Mengajukan Banding"
                }
            )
        }

        if (feedback != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(feedback!!, color = LocalLasakColors.current.success, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { showAppealForm = !showAppealForm },
                modifier = Modifier.weight(1f).height(50.dp).testTag("open_appeal_button")
            ) {
                Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ajukan Banding")
            }
            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:$PRIMARY_ADMIN_EMAIL")
                        putExtra(Intent.EXTRA_SUBJECT, "Banding LASAK CHAT - $caseId")
                        putExtra(Intent.EXTRA_TEXT, "Email: $userEmail\nID Kasus: $caseId\nID Perangkat: ${lasakRepo.currentDeviceId()}\n\nPenjelasan:\n")
                    }
                    try { context.startActivity(intent) } catch (_: Exception) {}
                },
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Email Admin")
            }
        }

        if (showAppealForm) {
            Spacer(modifier = Modifier.height(16.dp))
            LasakGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Formulir Permohonan Banding", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Dikirim ke administrator: $PRIMARY_ADMIN_EMAIL", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it.take(80) },
                    label = { Text("Nama Belakang") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(120) },
                    label = { Text("Alasan Banding") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = explanation,
                    onValueChange = { explanation = it.take(1500) },
                    label = { Text("Penjelasan Lengkap") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        submitting = true
                        scope.launch {
                            lasakRepo.submitAppeal(userEmail, lastName, reason, explanation, caseId)
                                .onSuccess {
                                    feedback = "Permohonan banding berhasil dikirim ke administrator."
                                    showAppealForm = false
                                    explanation = ""
                                }
                                .onFailure { feedback = it.message ?: "Gagal mengirim banding." }
                            submitting = false
                        }
                    },
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (submitting) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text("Kirim Permohonan Banding")
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            "Hubungi Administrator: $PRIMARY_ADMIN_EMAIL",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(onClick = onSignOut) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Keluar dari Akun")
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
    }
}
