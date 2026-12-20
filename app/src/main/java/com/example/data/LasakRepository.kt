package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

sealed interface RegistrationResult {
    data object Success : RegistrationResult
    data class DeviceLimitReached(val count: Int, val deviceId: String) : RegistrationResult
    data class DeviceBlocked(val reason: String, val caseId: String, val deviceId: String) : RegistrationResult
    data class Error(val message: String) : RegistrationResult
}

class LasakRepository(
    internal val db: FirebaseFirestore,
    private val deviceId: String
) {
    private val auth = Firebase.auth

    private fun requireUid(): String = auth.currentUser?.uid
        ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    fun currentDeviceId(): String = deviceId

    fun isVerifiedPrimaryAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    suspend fun ensureAdminMarkerIfPrimary() {
        val user = auth.currentUser ?: return
        if (!isVerifiedPrimaryAdmin()) return
        val path = "admins/${user.uid}"
        try {
            val docRef = db.collection("admins").document(user.uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "email" to PRIMARY_ADMIN_EMAIL,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    fun observeMyAccount(uid: String): Flow<UserAccount?> =
        db.collection("users").document(uid).snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(UserAccount::class.java, ServerTimestampBehavior.ESTIMATE)
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser?.uid == uid) handleFirestoreError(fe, OperationType.GET, "users/$uid")
                throw e
            }

    fun observeDeviceRecord(): Flow<DeviceRecord?> =
        db.collection("devices").document(deviceId).snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(DeviceRecord::class.java, ServerTimestampBehavior.ESTIMATE)
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser != null) handleFirestoreError(fe, OperationType.GET, "devices/$deviceId")
                throw e
            }

    fun observePublicProfiles(): Flow<List<PublicProfile>> =
        db.collection("public_profiles").snapshots()
            .map { snap -> snap.toObjects(PublicProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser != null) handleFirestoreError(fe, OperationType.LIST, "public_profiles")
                throw e
            }

    fun observeMyFollows(uid: String): Flow<List<FollowEdge>> =
        db.collection("follows").whereEqualTo("followerUid", uid).snapshots()
            .map { snap -> snap.toObjects(FollowEdge::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser?.uid == uid) handleFirestoreError(fe, OperationType.LIST, "follows")
                throw e
            }

    fun observeFollowersOf(uid: String): Flow<List<FollowEdge>> =
        db.collection("follows").whereEqualTo("targetUid", uid).snapshots()
            .map { snap -> snap.toObjects(FollowEdge::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser?.uid == uid) handleFirestoreError(fe, OperationType.LIST, "follows")
                throw e
            }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("notifications").whereEqualTo("recipientUid", uid).snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser?.uid == uid) handleFirestoreError(fe, OperationType.LIST, "notifications")
                throw e
            }

    fun observeAppConfig(): Flow<AppConfig> =
        db.collection("app_config").document("global").snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(AppConfig::class.java, ServerTimestampBehavior.ESTIMATE) ?: AppConfig()
                else AppConfig()
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                emit(AppConfig())
            }

    fun observeMyPremiumPayments(uid: String): Flow<List<PremiumPayment>> =
        db.collection("premium_payments").whereEqualTo("userId", uid).snapshots()
            .map { snap ->
                snap.toObjects(PremiumPayment::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser?.uid == uid) handleFirestoreError(fe, OperationType.LIST, "premium_payments")
                throw e
            }

    fun observeMyAppeals(uid: String): Flow<List<Appeal>> =
        db.collection("appeals").whereEqualTo("userId", uid).snapshots()
            .map { snap ->
                snap.toObjects(Appeal::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser?.uid == uid) handleFirestoreError(fe, OperationType.LIST, "appeals")
                throw e
            }

    suspend fun completeOnboarding(
        displayName: String,
        rawUsername: String,
        bio: String
    ): RegistrationResult {
        val user = auth.currentUser ?: return RegistrationResult.Error("Sesi login tidak ditemukan.")
        val uid = user.uid
        val email = user.email ?: return RegistrationResult.Error("Email Gmail tidak tersedia.")
        val username = MediaUtils.sanitizeUsername(rawUsername)
        val cleanName = displayName.trim().take(60)
        val cleanBio = bio.trim().take(240)

        if (cleanName.isBlank()) return RegistrationResult.Error("Nama tampilan wajib diisi.")
        if (username.length < 3) return RegistrationResult.Error("Nama pengguna minimal 3 karakter (huruf, angka, titik, underscore).")

        return try {
            // 1. Check device multi-account limit (Max 5)
            val deviceRef = db.collection("devices").document(deviceId)
            val deviceSnap = deviceRef.get().await()
            if (deviceSnap.exists()) {
                val dev = deviceSnap.toObject(DeviceRecord::class.java)
                if (dev?.blocked == true) {
                    return RegistrationResult.DeviceBlocked(
                        reason = dev.blockReason.ifBlank { "Perangkat dibatasi karena aktivitas mencurigakan." },
                        caseId = dev.caseId.ifBlank { "DEV-${deviceId.takeLast(6).uppercase()}" },
                        deviceId = deviceId
                    )
                }
                val existingUids = dev?.accountUids ?: emptyList()
                if (uid !in existingUids && existingUids.size >= MAX_ACCOUNTS_PER_DEVICE) {
                    // Log security event!
                    logSecurityEvent("MULTI_ACCOUNT_LIMIT", "Percobaan membuat akun ke-${existingUids.size + 1} pada perangkat $deviceId")
                    try {
                        deviceRef.update(
                            mapOf(
                                "suspiciousAttempts" to FieldValue.increment(1),
                                "lastModel" to MediaUtils.deviceModelName(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } catch (_: Exception) {}
                    return RegistrationResult.DeviceLimitReached(existingUids.size, deviceId)
                }
                if (uid !in existingUids) {
                    val updatedUids = (existingUids + uid).distinct()
                    deviceRef.update(
                        mapOf(
                            "accountUids" to updatedUids,
                            "accountCount" to updatedUids.size,
                            "lastModel" to MediaUtils.deviceModelName(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                deviceRef.set(
                    mapOf(
                        "deviceId" to deviceId,
                        "accountUids" to listOf(uid),
                        "accountCount" to 1,
                        "blocked" to false,
                        "blockReason" to "",
                        "caseId" to "",
                        "suspiciousAttempts" to 0,
                        "lastModel" to MediaUtils.deviceModelName(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 2. Check username uniqueness
            val usernameRef = db.collection("usernames").document(username)
            val usernameSnap = usernameRef.get().await()
            if (usernameSnap.exists() && usernameSnap.getString("ownerUid") != uid) {
                return RegistrationResult.Error("Nama pengguna @$username sudah digunakan. Silakan pilih yang lain.")
            }

            val batch = db.batch()
            if (!usernameSnap.exists()) {
                batch.set(
                    usernameRef,
                    mapOf("ownerUid" to uid, "createdAt" to FieldValue.serverTimestamp())
                )
            }

            val userRef = db.collection("users").document(uid)
            batch.set(
                userRef,
                mapOf(
                    "userId" to uid,
                    "email" to email,
                    "username" to username,
                    "displayName" to cleanName,
                    "bio" to cleanBio,
                    "avatarData" to "",
                    "deviceId" to deviceId,
                    "status" to "ACTIVE",
                    "blockReason" to "",
                    "violationInfo" to "",
                    "caseId" to "",
                    "premiumTier" to "NONE",
                    "premiumExpiresAtMillis" to 0L,
                    "acceptedLiveTerms" to false,
                    "privacyLastSeen" to "EVERYONE",
                    "privacyOnline" to "EVERYONE",
                    "privacyMessages" to "EVERYONE",
                    "blockedUids" to emptyList<String>(),
                    "online" to true,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val pubRef = db.collection("public_profiles").document(uid)
            batch.set(
                pubRef,
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "username" to username,
                    "bio" to cleanBio,
                    "avatarData" to "",
                    "online" to true,
                    "premiumActive" to false,
                    "premiumExpiresAtMillis" to 0L,
                    "followersCount" to 0,
                    "followingCount" to 0,
                    "accountStatus" to "ACTIVE",
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            ensureAdminMarkerIfPrimary()
            sendNotification(
                recipientUid = uid,
                type = "SYSTEM",
                title = "Selamat Datang di LASAK CHAT",
                body = "Akun @$username berhasil dibuat. Mulai chat, buat grup, atau jelajahi siaran LIVE sekarang!",
                targetId = uid
            )
            RegistrationResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            RegistrationResult.Error(e.localizedMessage ?: "Gagal menyimpan akun.")
        }
    }

    suspend fun updateProfile(
        displayName: String,
        bio: String,
        avatarData: String? = null
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "users") {
        val uid = requireUid()
        val cleanName = displayName.trim().take(60)
        require(cleanName.isNotBlank()) { "Nama tampilan tidak boleh kosong." }
        val cleanBio = bio.trim().take(240)
        val updates = mutableMapOf<String, Any>(
            "displayName" to cleanName,
            "bio" to cleanBio,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (avatarData != null) updates["avatarData"] = avatarData
        val batch = db.batch()
        batch.update(db.collection("users").document(uid), updates)
        batch.update(db.collection("public_profiles").document(uid), updates)
        batch.commit().await()
    }

    suspend fun setOnlineStatus(online: Boolean): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "users") {
        val uid = requireUid()
        val updates = mapOf(
            "online" to online,
            "lastSeenAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val batch = db.batch()
        batch.update(db.collection("users").document(uid), updates)
        batch.update(db.collection("public_profiles").document(uid), updates)
        batch.commit().await()
    }

    suspend fun updatePrivacy(
        lastSeen: String,
        onlineVisibility: String,
        messagesFrom: String
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "users") {
        val uid = requireUid()
        db.collection("users").document(uid).update(
            mapOf(
                "privacyLastSeen" to lastSeen,
                "privacyOnline" to onlineVisibility,
                "privacyMessages" to messagesFrom,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun acceptLiveTerms(): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "users") {
        val uid = requireUid()
        db.collection("users").document(uid).update(
            mapOf(
                "acceptedLiveTerms" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun toggleFollow(targetUid: String, currentlyFollowing: Boolean, myName: String): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "follows") {
            val uid = requireUid()
            require(targetUid != uid) { "Tidak dapat mengikuti diri sendiri." }
            val edgeId = "${uid}_$targetUid"
            val edgeRef = db.collection("follows").document(edgeId)
            val myPubRef = db.collection("public_profiles").document(uid)
            val targetPubRef = db.collection("public_profiles").document(targetUid)
            if (currentlyFollowing) {
                edgeRef.delete().await()
                try {
                    myPubRef.update(mapOf("followingCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())).await()
                    targetPubRef.update(mapOf("followersCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())).await()
                } catch (_: Exception) {}
            } else {
                edgeRef.set(
                    mapOf(
                        "followerUid" to uid,
                        "targetUid" to targetUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                try {
                    myPubRef.update(mapOf("followingCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()
                    targetPubRef.update(mapOf("followersCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()
                } catch (_: Exception) {}
                sendNotification(
                    recipientUid = targetUid,
                    type = "FOLLOW",
                    title = "Pengikut Baru",
                    body = "$myName mulai mengikuti Anda.",
                    targetId = uid,
                    actorName = myName
                )
            }
        }

    suspend fun toggleBlockUser(targetUid: String, currentBlocked: List<String>): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "users") {
            val uid = requireUid()
            val updated = if (targetUid in currentBlocked) currentBlocked - targetUid else (currentBlocked + targetUid).distinct()
            db.collection("users").document(uid).update(
                mapOf(
                    "blockedUids" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetName: String,
        reason: String,
        details: String
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "reports") {
        val uid = requireUid()
        require(reason.trim().length >= 3) { "Pilih atau isi alasan laporan." }
        db.collection("reports").document().set(
            mapOf(
                "reporterUid" to uid,
                "targetType" to targetType,
                "targetId" to targetId.take(128),
                "targetName" to targetName.take(100),
                "reason" to reason.trim().take(120),
                "details" to details.trim().take(1000),
                "status" to "OPEN",
                "adminNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun submitPremiumPayment(
        userName: String,
        userEmail: String,
        plan: String,
        proofData: String,
        referenceNote: String
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "premium_payments") {
        val uid = requireUid()
        require(proofData.isNotBlank()) { "Unggah gambar bukti pembayaran terlebih dahulu." }
        val amountIdr = if (plan == "TWO_WEEKS") 5000 else 20000
        val durationDays = if (plan == "TWO_WEEKS") 14 else 30
        val docRef = db.collection("premium_payments").document()
        docRef.set(
            mapOf(
                "userId" to uid,
                "userName" to userName.take(60),
                "userEmail" to userEmail.take(160),
                "plan" to plan,
                "amountIdr" to amountIdr,
                "durationDays" to durationDays,
                "proofData" to proofData,
                "referenceNote" to referenceNote.trim().take(300),
                "status" to "PENDING",
                "adminNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        sendNotification(
            recipientUid = uid,
            type = "PREMIUM",
            title = "Bukti Pembayaran Premium Terkirim",
            body = "Paket ${if (plan == "TWO_WEEKS") "2 Minggu (Rp5.000)" else "1 Bulan (Rp20.000)"} sedang menunggu verifikasi manual admin.",
            targetId = docRef.id,
            actorName = userName
        )
    }

    suspend fun submitAppeal(
        userEmail: String,
        lastName: String,
        reason: String,
        explanation: String,
        caseId: String
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "appeals") {
        val uid = requireUid()
        require(lastName.trim().isNotEmpty()) { "Nama belakang wajib diisi." }
        require(reason.trim().length >= 3) { "Alasan banding minimal 3 karakter." }
        require(explanation.trim().length >= 5) { "Penjelasan minimal 5 karakter." }
        val docRef = db.collection("appeals").document()
        docRef.set(
            mapOf(
                "userId" to uid,
                "userEmail" to userEmail.trim().take(160),
                "lastName" to lastName.trim().take(80),
                "reason" to reason.trim().take(120),
                "explanation" to explanation.trim().take(1500),
                "caseId" to caseId.ifBlank { MediaUtils.generateCaseId() }.take(128),
                "deviceId" to deviceId,
                "status" to "PENDING",
                "adminNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "notifications/$notificationId") {
            requireUid()
            db.collection("notifications").document(notificationId).update("read", true).await()
        }

    suspend fun markAllNotificationsRead(items: List<NotificationItem>): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "notifications") {
            requireUid()
            val batch = db.batch()
            items.filter { !it.read && it.id.isNotBlank() }.take(40).forEach { item ->
                batch.update(db.collection("notifications").document(item.id), "read", true)
            }
            batch.commit().await()
        }

    suspend fun sendNotification(
        recipientUid: String,
        type: String,
        title: String,
        body: String,
        targetId: String = "",
        actorName: String = ""
    ) {
        if (recipientUid.isBlank()) return
        try {
            val uid = auth.currentUser?.uid ?: "system"
            db.collection("notifications").document().set(
                mapOf(
                    "recipientUid" to recipientUid,
                    "actorUid" to uid,
                    "actorName" to actorName.take(60),
                    "type" to type.take(50),
                    "title" to title.take(120),
                    "body" to body.take(400),
                    "targetId" to targetId.take(128),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
        }
    }

    suspend fun logSecurityEvent(eventType: String, details: String) {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("security_events").document().set(
                mapOf(
                    "deviceId" to deviceId,
                    "userId" to uid,
                    "eventType" to eventType.take(60),
                    "details" to details.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {}
    }

    private inline fun runCatchingFirestore(
        op: OperationType,
        path: String,
        block: () -> Unit
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
