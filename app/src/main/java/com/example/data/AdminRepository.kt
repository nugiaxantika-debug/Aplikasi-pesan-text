package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireAdmin(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Tidak terautentikasi.")
        check(user.email.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            "Akses ditolak: hanya administrator utama yang diizinkan."
        }
        return user.uid
    }

    private suspend fun logAdminAction(action: String, targetType: String, targetId: String, details: String) {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("admin_logs").document().set(
                mapOf(
                    "adminUid" to uid,
                    "adminEmail" to PRIMARY_ADMIN_EMAIL,
                    "action" to action.take(100),
                    "targetType" to targetType.take(60),
                    "targetId" to targetId.take(128),
                    "details" to details.take(800),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {}
    }

    fun observeAllUsers(): Flow<List<UserAccount>> =
        db.collection("users").snapshots()
            .map { snap ->
                snap.toObjects(UserAccount::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                handleFirestoreError(fe, OperationType.LIST, "users")
                throw e
            }

    fun observeAllDevices(): Flow<List<DeviceRecord>> =
        db.collection("devices").snapshots()
            .map { snap -> snap.toObjects(DeviceRecord::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                handleFirestoreError(fe, OperationType.LIST, "devices")
                throw e
            }

    fun observeAllChats(): Flow<List<ChatRoom>> =
        db.collection("chats").snapshots()
            .map { snap -> snap.toObjects(ChatRoom::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                handleFirestoreError(fe, OperationType.LIST, "chats")
                throw e
            }

    fun observeAllPremiumPayments(): Flow<List<PremiumPayment>> =
        db.collection("premium_payments").snapshots()
            .map { snap ->
                snap.toObjects(PremiumPayment::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                handleFirestoreError(fe, OperationType.LIST, "premium_payments")
                throw e
            }

    fun observeAllLivePayments(): Flow<List<LivePayment>> =
        db.collection("live_payments").snapshots()
            .map { snap ->
                snap.toObjects(LivePayment::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                handleFirestoreError(fe, OperationType.LIST, "live_payments")
                throw e
            }

    fun observeAllAppeals(): Flow<List<Appeal>> =
        db.collection("appeals").snapshots()
            .map { snap ->
                snap.toObjects(Appeal::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                handleFirestoreError(fe, OperationType.LIST, "appeals")
                throw e
            }

    fun observeAllReports(): Flow<List<AbuseReport>> =
        db.collection("reports").snapshots()
            .map { snap ->
                snap.toObjects(AbuseReport::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                handleFirestoreError(fe, OperationType.LIST, "reports")
                throw e
            }

    fun observeAdminLogs(): Flow<List<AdminLog>> =
        db.collection("admin_logs").snapshots()
            .map { snap ->
                snap.toObjects(AdminLog::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                handleFirestoreError(fe, OperationType.LIST, "admin_logs")
                throw e
            }

    fun observeSecurityEvents(): Flow<List<SecurityEvent>> =
        db.collection("security_events").snapshots()
            .map { snap ->
                snap.toObjects(SecurityEvent::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                handleFirestoreError(fe, OperationType.LIST, "security_events")
                throw e
            }

    suspend fun banOrUnbanUser(targetUser: UserAccount, ban: Boolean, reason: String, violation: String): Result<Unit> = try {
        requireAdmin()
        val caseId = if (ban) targetUser.caseId.ifBlank { MediaUtils.generateCaseId() } else ""
        val status = if (ban) "BANNED" else "ACTIVE"
        val batch = db.batch()
        batch.update(
            db.collection("users").document(targetUser.userId),
            mapOf(
                "status" to status,
                "blockReason" to if (ban) reason.trim().take(500) else "",
                "violationInfo" to if (ban) violation.trim().take(500) else "",
                "caseId" to caseId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("public_profiles").document(targetUser.userId),
            mapOf("accountStatus" to status, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.commit().await()
        logAdminAction(if (ban) "BAN_USER" else "UNBAN_USER", "USER", targetUser.userId, "Alasan: $reason")
        sendUserNotification(
            targetUser.userId,
            "ACCOUNT_STATUS",
            if (ban) "Akun Dibatasi" else "Akses Akun Dipulihkan",
            if (ban) "Akun Anda dibatasi: $reason" else "Administrator telah membuka pembatasan akun Anda."
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${targetUser.userId}")
        Result.failure(e)
    }

    suspend fun blockOrUnblockDevice(device: DeviceRecord, block: Boolean, reason: String): Result<Unit> = try {
        requireAdmin()
        val caseId = if (block) device.caseId.ifBlank { MediaUtils.generateCaseId() } else ""
        db.collection("devices").document(device.deviceId).update(
            mapOf(
                "blocked" to block,
                "blockReason" to if (block) reason.trim().take(500) else "",
                "caseId" to caseId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAdminAction(if (block) "BLOCK_DEVICE" else "UNBLOCK_DEVICE", "DEVICE", device.deviceId, reason)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "devices/${device.deviceId}")
        Result.failure(e)
    }

    suspend fun verifyPremiumPayment(payment: PremiumPayment, approve: Boolean, adminNote: String): Result<Unit> = try {
        requireAdmin()
        val status = if (approve) "APPROVED" else "REJECTED"
        val batch = db.batch()
        batch.update(
            db.collection("premium_payments").document(payment.id),
            mapOf(
                "status" to status,
                "adminNote" to adminNote.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (approve) {
            val expires = System.currentTimeMillis() + payment.durationDays * 86_400_000L
            batch.update(
                db.collection("users").document(payment.userId),
                mapOf(
                    "premiumTier" to payment.plan,
                    "premiumExpiresAtMillis" to expires,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("public_profiles").document(payment.userId),
                mapOf(
                    "premiumActive" to true,
                    "premiumExpiresAtMillis" to expires,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        logAdminAction(if (approve) "APPROVE_PREMIUM" else "REJECT_PREMIUM", "PREMIUM_PAYMENT", payment.id, "User: ${payment.userEmail}, Note: $adminNote")
        sendUserNotification(
            payment.userId,
            "PREMIUM",
            if (approve) "Premium Aktif!" else "Pembayaran Premium Ditolak",
            if (approve) "Selamat! Akun Anda kini berstatus Premium (${payment.durationDays} hari)."
            else "Permintaan upgrade ditolak. ${adminNote.ifBlank { "Periksa bukti transfer Anda." }}"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "premium_payments/${payment.id}")
        Result.failure(e)
    }

    suspend fun updateUserPremiumManual(userId: String, tier: String, durationDays: Long): Result<Unit> = try {
        requireAdmin()
        val expires = if (tier == "NONE") 0L else System.currentTimeMillis() + durationDays * 86_400_000L
        val batch = db.batch()
        batch.update(
            db.collection("users").document(userId),
            mapOf("premiumTier" to tier, "premiumExpiresAtMillis" to expires, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.update(
            db.collection("public_profiles").document(userId),
            mapOf("premiumActive" to (tier != "NONE"), "premiumExpiresAtMillis" to expires, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.commit().await()
        logAdminAction("MANUAL_PREMIUM_UPDATE", "USER", userId, "Tier: $tier, Hari: $durationDays")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
        Result.failure(e)
    }

    suspend fun decideAppeal(appeal: Appeal, approve: Boolean, adminNote: String): Result<Unit> = try {
        requireAdmin()
        val batch = db.batch()
        batch.update(
            db.collection("appeals").document(appeal.id),
            mapOf(
                "status" to if (approve) "APPROVED" else "REJECTED",
                "adminNote" to adminNote.trim().take(600),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (approve) {
            batch.update(
                db.collection("users").document(appeal.userId),
                mapOf("status" to "ACTIVE", "blockReason" to "", "violationInfo" to "", "caseId" to "", "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("public_profiles").document(appeal.userId),
                mapOf("accountStatus" to "ACTIVE", "updatedAt" to FieldValue.serverTimestamp())
            )
            if (appeal.deviceId.isNotBlank()) {
                try {
                    db.collection("devices").document(appeal.deviceId).update(
                        mapOf("blocked" to false, "blockReason" to "", "caseId" to "", "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                } catch (_: Exception) {}
            }
        }
        batch.commit().await()
        logAdminAction(if (approve) "APPROVE_APPEAL" else "REJECT_APPEAL", "APPEAL", appeal.id, "User: ${appeal.userEmail}, Note: $adminNote")
        sendUserNotification(
            appeal.userId,
            "APPEAL",
            if (approve) "Banding Disetujui!" else "Banding Ditolak",
            if (approve) "Akses LASAK CHAT Anda telah dipulihkan. $adminNote" else "Banding ditolak: $adminNote"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "appeals/${appeal.id}")
        Result.failure(e)
    }

    suspend fun resolveReport(report: AbuseReport, status: String, note: String): Result<Unit> = try {
        requireAdmin()
        db.collection("reports").document(report.id).update(
            mapOf(
                "status" to status,
                "adminNote" to note.trim().take(600),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAdminAction("RESOLVE_REPORT", "REPORT", report.id, "Status: $status, Note: $note")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "reports/${report.id}")
        Result.failure(e)
    }

    suspend fun forceEndLive(streamId: String): Result<Unit> = try {
        requireAdmin()
        db.collection("live_streams").document(streamId).update(
            mapOf("status" to "ENDED", "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        logAdminAction("FORCE_END_LIVE", "LIVE", streamId, "Dihentikan oleh Admin")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "live_streams/$streamId")
        Result.failure(e)
    }

    suspend fun deleteChat(chatId: String): Result<Unit> = try {
        requireAdmin()
        db.collection("chats").document(chatId).delete().await()
        logAdminAction("DELETE_CHAT", "CHAT", chatId, "Dihapus oleh Admin")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "chats/$chatId")
        Result.failure(e)
    }

    suspend fun updateAppConfig(
        maintenanceMode: Boolean,
        allowNewRegistrations: Boolean,
        maxAccountsPerDevice: Long,
        liveEnabled: Boolean,
        premiumEnabled: Boolean,
        premiumQrisData: String,
        premiumQrisMerchant: String,
        premiumQrisInstructions: String,
        announcement: String
    ): Result<Unit> = try {
        requireAdmin()
        db.collection("app_config").document("global").set(
            mapOf(
                "maintenanceMode" to maintenanceMode,
                "allowNewRegistrations" to allowNewRegistrations,
                "maxAccountsPerDevice" to maxAccountsPerDevice.coerceIn(1L, 20L),
                "liveEnabled" to liveEnabled,
                "premiumEnabled" to premiumEnabled,
                "premiumQrisData" to premiumQrisData,
                "premiumQrisMerchant" to premiumQrisMerchant.trim().take(100),
                "premiumQrisInstructions" to premiumQrisInstructions.trim().take(600),
                "announcement" to announcement.trim().take(600),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAdminAction("UPDATE_APP_CONFIG", "CONFIG", "global", "Maintenance=$maintenanceMode, Live=$liveEnabled, MaxAcc=$maxAccountsPerDevice")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_config/global")
        Result.failure(e)
    }

    private suspend fun sendUserNotification(recipientUid: String, type: String, title: String, body: String) {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("notifications").document().set(
                mapOf(
                    "recipientUid" to recipientUid,
                    "actorUid" to uid,
                    "actorName" to "Admin LASAK CHAT",
                    "type" to type,
                    "title" to title.take(120),
                    "body" to body.take(400),
                    "targetId" to "",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {}
    }
}
