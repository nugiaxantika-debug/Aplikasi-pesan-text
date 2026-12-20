package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max

const val PRIMARY_ADMIN_EMAIL = "nugiaxantika@gmail.com"
const val MAX_ACCOUNTS_PER_DEVICE = 5

object MediaUtils {

    @SuppressLint("HardwareIds")
    fun computeDeviceId(context: Context): String {
        val raw = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            ?: "unknown_device"
        val signature = "lasak_chat_v1|$raw|${Build.MANUFACTURER}|${Build.MODEL}"
        val digest = MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
        return "dev_" + digest.take(12).joinToString("") { "%02x".format(it) }
    }

    fun deviceModelName(): String = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(100)

    fun generateCaseId(): String = "CASE-" + UUID.randomUUID().toString().take(8).uppercase(Locale.ROOT)

    fun formatRupiah(amount: Long): String {
        val fmt = NumberFormat.getNumberInstance(Locale("id", "ID"))
        return "Rp${fmt.format(amount)}"
    }

    fun formatRupiah(amount: Int): String = formatRupiah(amount.toLong())

    fun formatTime(millis: Long): String {
        if (millis <= 0L) return ""
        val sdf = SimpleDateFormat("HH:mm", Locale("id", "ID"))
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "-"
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
        return sdf.format(Date(millis))
    }

    fun formatRemainingDuration(expiresAtMillis: Long): String {
        val diff = expiresAtMillis - System.currentTimeMillis()
        if (diff <= 0L) return "Berakhir"
        val totalSeconds = diff / 1000L
        val days = totalSeconds / 86400L
        val hours = (totalSeconds % 86400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            days > 0 -> "$days hari $hours jam"
            hours > 0 -> "${hours}j ${minutes}m"
            minutes > 0 -> "${minutes}m ${seconds}d"
            else -> "${seconds}d"
        }
    }

    fun formatMmSs(totalSeconds: Int): String {
        val s = max(0, totalSeconds)
        return "%02d:%02d".format(s / 60, s % 60)
    }

    fun readFileName(context: Context, uri: Uri): String {
        var name = "Dokumen"
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    name = cursor.getString(idx) ?: "Dokumen"
                }
            }
        } catch (_: Exception) {}
        return name.take(120)
    }

    suspend fun compressUriToBase64DataUrl(
        context: Context,
        uri: Uri,
        maxDimension: Int = 520,
        quality: Int = 68,
        maxBytes: Int = 260_000
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalArgumentException("Gagal membuka gambar"))
            val original = input.use { BitmapFactory.decodeStream(it) }
                ?: return@withContext Result.failure(IllegalArgumentException("Format gambar tidak didukung"))

            val largest = max(original.width, original.height)
            val scaled = if (largest > maxDimension) {
                val ratio = maxDimension.toFloat() / largest.toFloat()
                val w = (original.width * ratio).toInt().coerceAtLeast(1)
                val h = (original.height * ratio).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(original, w, h, true)
            } else original

            var currentQuality = quality
            var bytes: ByteArray
            do {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, currentQuality, out)
                bytes = out.toByteArray()
                currentQuality -= 10
            } while (bytes.size > maxBytes && currentQuality >= 25)

            if (scaled !== original) scaled.recycle()
            original.recycle()

            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            Result.success("data:image/jpeg;base64,$encoded")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeBase64DataUrl(dataUrl: String): ByteArray? {
        return try {
            val clean = if (dataUrl.contains(",")) dataUrl.substringAfter(",") else dataUrl
            Base64.decode(clean, Base64.DEFAULT)
        } catch (_: Exception) {
            null
        }
    }

    fun sanitizeUsername(raw: String): String {
        return raw.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9._]"), "")
            .take(30)
    }

    fun isSafeId(value: String): Boolean {
        return value.isNotBlank() && value.length <= 128 && value.matches(Regex("^[a-zA-Z0-9_\\-\\.]+$"))
    }
}
