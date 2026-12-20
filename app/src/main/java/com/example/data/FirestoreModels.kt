package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarData: String = "",
    val deviceId: String = "",
    val status: String = "ACTIVE", // ACTIVE, BANNED
    val blockReason: String = "",
    val violationInfo: String = "",
    val caseId: String = "",
    val premiumTier: String = "NONE", // NONE, TWO_WEEKS, ONE_MONTH
    val premiumExpiresAtMillis: Long = 0L,
    val acceptedLiveTerms: Boolean = false,
    val privacyLastSeen: String = "EVERYONE", // EVERYONE, CONTACTS, NOBODY
    val privacyOnline: String = "EVERYONE",
    val privacyMessages: String = "EVERYONE",
    val blockedUids: List<String> = emptyList(),
    val online: Boolean = true,
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val activePremium: Boolean
        get() = premiumTier != "NONE" && premiumExpiresAtMillis > System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarData: String = "",
    val online: Boolean = false,
    val premiumActive: Boolean = false,
    val premiumExpiresAtMillis: Long = 0L,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val accountStatus: String = "ACTIVE",
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasValidPremium: Boolean
        get() = premiumActive && (premiumExpiresAtMillis == 0L || premiumExpiresAtMillis > System.currentTimeMillis())
}

@Keep
@IgnoreExtraProperties
data class DeviceRecord(
    @DocumentId val id: String = "",
    val deviceId: String = "",
    val accountUids: List<String> = emptyList(),
    val accountCount: Long = 0L,
    val blocked: Boolean = false,
    val blockReason: String = "",
    val caseId: String = "",
    val suspiciousAttempts: Long = 0L,
    val lastModel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val type: String = "DIRECT", // DIRECT, GROUP
    val title: String = "",
    val description: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val archivedBy: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderUid: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val type: String = "TEXT", // TEXT, PHOTO, VIDEO, VOICE, DOCUMENT, LOCATION, STICKER
    val text: String = "",
    val mediaData: String = "",
    val mediaName: String = "",
    val mediaDurationSec: Long = 0L,
    val replyToId: String = "",
    val replyToText: String = "",
    val replyToSender: String = "",
    val forwarded: Boolean = false,
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val readBy: List<String> = emptyList(),
    val reactions: List<String> = emptyList(), // "uid:emoji"
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val callerUid: String = "",
    val callerName: String = "",
    val calleeUid: String = "",
    val calleeName: String = "",
    val callType: String = "VOICE", // VOICE, VIDEO
    val status: String = "RINGING", // RINGING, ACTIVE, ENDED, REJECTED, MISSED
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveStream(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val hostUsername: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Ngobrol",
    val mode: String = "FREE", // FREE, LOCK
    val status: String = "LIVE", // LIVE, LOCKED, ENDED
    val freeDurationMinutes: Long = 10L,
    val afterFreeAction: String = "END_STREAM", // END_STREAM, SWITCH_TO_LOCK
    val lockPriceIdr: Long = 0L,
    val lockDurationMinutes: Long = 60L,
    val viewerCount: Long = 0L,
    val likesCount: Long = 0L,
    val startedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveComment(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorPremium: Boolean = false,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveViewer(
    @DocumentId val id: String = "",
    val viewerUid: String = "",
    val displayName: String = "",
    val username: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QrisConfig(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val imageData: String = "",
    val merchantName: String = "",
    val instructions: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LivePayment(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val streamTitle: String = "",
    val hostUid: String = "",
    val payerUid: String = "",
    val payerName: String = "",
    val amountIdr: Long = 0L,
    val durationMinutes: Long = 60L,
    val proofData: String = "",
    val referenceNote: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val hostNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveAccess(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val hostUid: String = "",
    val viewerUid: String = "",
    val paymentId: String = "",
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val grantedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PremiumPayment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val plan: String = "TWO_WEEKS", // TWO_WEEKS, ONE_MONTH
    val amountIdr: Long = 5000L,
    val durationDays: Long = 14L,
    val proofData: String = "",
    val referenceNote: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Appeal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val lastName: String = "",
    val reason: String = "",
    val explanation: String = "",
    val caseId: String = "",
    val deviceId: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AbuseReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val targetType: String = "USER", // USER, CHAT, LIVE, MESSAGE
    val targetId: String = "",
    val targetName: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN", // OPEN, RESOLVED, DISMISSED
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val type: String = "SYSTEM",
    val title: String = "",
    val body: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val followerUid: String = "",
    val targetUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val maintenanceMode: Boolean = false,
    val allowNewRegistrations: Boolean = true,
    val maxAccountsPerDevice: Long = 5L,
    val liveEnabled: Boolean = true,
    val premiumEnabled: Boolean = true,
    val premiumQrisData: String = "",
    val premiumQrisMerchant: String = "LASAK CHAT Official",
    val premiumQrisInstructions: String = "Scan QRIS menggunakan m-banking atau e-wallet, bayar sesuai nominal paket, lalu unggah bukti transfer.",
    val announcement: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SecurityEvent(
    @DocumentId val id: String = "",
    val deviceId: String = "",
    val userId: String = "",
    val eventType: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
