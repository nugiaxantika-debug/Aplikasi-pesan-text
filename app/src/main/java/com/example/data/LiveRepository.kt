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

class LiveRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUid(): String = auth.currentUser?.uid
        ?: throw IllegalStateException("Pengguna belum masuk.")

    fun observeLiveStreams(): Flow<List<LiveStream>> =
        db.collection("live_streams").snapshots()
            .map { snap ->
                snap.toObjects(LiveStream::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.startedAtMillis }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser != null) handleFirestoreError(fe, OperationType.LIST, "live_streams")
                throw e
            }

    fun observeLiveComments(streamId: String): Flow<List<LiveComment>> =
        db.collection("live_streams").document(streamId).collection("comments").snapshots()
            .map { snap ->
                snap.toObjects(LiveComment::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser != null) handleFirestoreError(fe, OperationType.LIST, "live_streams/$streamId/comments")
                throw e
            }

    fun observeLiveViewers(streamId: String): Flow<List<LiveViewer>> =
        db.collection("live_streams").document(streamId).collection("viewers").snapshots()
            .map { snap -> snap.toObjects(LiveViewer::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser != null) handleFirestoreError(fe, OperationType.LIST, "live_streams/$streamId/viewers")
                throw e
            }

    fun observeQrisConfig(ownerUid: String): Flow<QrisConfig?> =
        db.collection("qris_configs").document(ownerUid).snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(QrisConfig::class.java, ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                emit(null)
            }

    fun observeHostLivePayments(hostUid: String): Flow<List<LivePayment>> =
        db.collection("live_payments").whereEqualTo("hostUid", hostUid).snapshots()
            .map { snap ->
                snap.toObjects(LivePayment::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser?.uid == hostUid) handleFirestoreError(fe, OperationType.LIST, "live_payments")
                throw e
            }

    fun observeMyLivePayments(payerUid: String): Flow<List<LivePayment>> =
        db.collection("live_payments").whereEqualTo("payerUid", payerUid).snapshots()
            .map { snap ->
                snap.toObjects(LivePayment::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser?.uid == payerUid) handleFirestoreError(fe, OperationType.LIST, "live_payments")
                throw e
            }

    fun observeMyLiveAccess(viewerUid: String): Flow<List<LiveAccess>> =
        db.collection("live_access").whereEqualTo("viewerUid", viewerUid).snapshots()
            .map { snap -> snap.toObjects(LiveAccess::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser?.uid == viewerUid) handleFirestoreError(fe, OperationType.LIST, "live_access")
                throw e
            }

    suspend fun saveHostQris(imageData: String, merchantName: String, instructions: String): Result<Unit> = try {
        val uid = requireUid()
        require(imageData.isNotBlank()) { "Gambar QRIS wajib dipilih." }
        db.collection("qris_configs").document(uid).set(
            mapOf(
                "ownerUid" to uid,
                "imageData" to imageData,
                "merchantName" to merchantName.trim().take(80),
                "instructions" to instructions.trim().take(600),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "qris_configs")
        Result.failure(e)
    }

    suspend fun deleteHostQris(): Result<Unit> = try {
        val uid = requireUid()
        db.collection("qris_configs").document(uid).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "qris_configs")
        Result.failure(e)
    }

    suspend fun startLiveStream(
        hostName: String,
        hostUsername: String,
        title: String,
        description: String,
        category: String,
        mode: String,
        freeDurationMinutes: Int,
        afterFreeAction: String,
        lockPriceIdr: Int,
        lockDurationMinutes: Int,
        followerUids: List<String>
    ): Result<String> = try {
        val uid = requireUid()
        val cleanTitle = title.trim().take(100)
        require(cleanTitle.length >= 3) { "Judul LIVE minimal 3 karakter." }
        val ref = db.collection("live_streams").document()
        ref.set(
            mapOf(
                "hostUid" to uid,
                "hostName" to hostName.take(60),
                "hostUsername" to hostUsername.take(30),
                "title" to cleanTitle,
                "description" to description.trim().take(500),
                "category" to category.take(40),
                "mode" to mode,
                "status" to if (mode == "LOCK") "LOCKED" else "LIVE",
                "freeDurationMinutes" to freeDurationMinutes.coerceIn(0, 720),
                "afterFreeAction" to afterFreeAction,
                "lockPriceIdr" to lockPriceIdr.coerceIn(0, 50_000_000),
                "lockDurationMinutes" to lockDurationMinutes.coerceIn(0, 10080),
                "viewerCount" to 1,
                "likesCount" to 0,
                "startedAtMillis" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        // Notify followers that host went live!
        followerUids.take(25).forEach { fUid ->
            try {
                db.collection("notifications").document().set(
                    mapOf(
                        "recipientUid" to fUid,
                        "actorUid" to uid,
                        "actorName" to hostName.take(60),
                        "type" to "LIVE_START",
                        "title" to "$hostName sedang LIVE!",
                        "body" to "${if (mode == "LOCK") "LIVE LOCK" else "LIVE GRATIS"}: $cleanTitle",
                        "targetId" to ref.id,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {}
        }
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "live_streams")
        Result.failure(e)
    }

    suspend fun updateLiveStreamStatus(streamId: String, mode: String, status: String): Result<Unit> = try {
        requireUid()
        db.collection("live_streams").document(streamId).update(
            mapOf(
                "mode" to mode,
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "live_streams/$streamId")
        Result.failure(e)
    }

    suspend fun joinAsViewer(streamId: String, displayName: String, username: String) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("live_streams").document(streamId).collection("viewers").document(uid).set(
                mapOf(
                    "viewerUid" to uid,
                    "displayName" to displayName.take(60),
                    "username" to username.take(30),
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("live_streams").document(streamId).update(
                mapOf("viewerCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        } catch (_: Exception) {}
    }

    suspend fun leaveAsViewer(streamId: String, currentCount: Long) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("live_streams").document(streamId).collection("viewers").document(uid).delete().await()
            if (currentCount > 0) {
                db.collection("live_streams").document(streamId).update(
                    mapOf("viewerCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
        } catch (_: Exception) {}
    }

    suspend fun sendLiveLike(streamId: String) {
        auth.currentUser?.uid ?: return
        try {
            db.collection("live_streams").document(streamId).update(
                mapOf("likesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        } catch (_: Exception) {}
    }

    suspend fun postLiveComment(
        streamId: String,
        authorName: String,
        authorPremium: Boolean,
        text: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val clean = text.trim().take(500)
        require(clean.isNotBlank()) { "Komentar tidak boleh kosong." }
        db.collection("live_streams").document(streamId).collection("comments").document().set(
            mapOf(
                "streamId" to streamId,
                "authorUid" to uid,
                "authorName" to authorName.take(60),
                "authorPremium" to authorPremium,
                "text" to clean,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "live_streams/$streamId/comments")
        Result.failure(e)
    }

    suspend fun submitLiveLockPayment(
        stream: LiveStream,
        payerName: String,
        proofData: String,
        referenceNote: String
    ): Result<Unit> = try {
        val uid = requireUid()
        require(proofData.isNotBlank()) { "Unggah bukti pembayaran terlebih dahulu." }
        val ref = db.collection("live_payments").document()
        ref.set(
            mapOf(
                "streamId" to stream.id,
                "streamTitle" to stream.title.take(100),
                "hostUid" to stream.hostUid,
                "payerUid" to uid,
                "payerName" to payerName.take(60),
                "amountIdr" to stream.lockPriceIdr,
                "durationMinutes" to stream.lockDurationMinutes,
                "proofData" to proofData,
                "referenceNote" to referenceNote.trim().take(300),
                "status" to "PENDING",
                "hostNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "recipientUid" to stream.hostUid,
                    "actorUid" to uid,
                    "actorName" to payerName.take(60),
                    "type" to "LIVE_LOCK_REQUEST",
                    "title" to "Permintaan Akses LIVE LOCK",
                    "body" to "$payerName mengirim bukti bayar ${MediaUtils.formatRupiah(stream.lockPriceIdr)} untuk \"${stream.title}\".",
                    "targetId" to ref.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {}
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "live_payments")
        Result.failure(e)
    }

    suspend fun hostVerifyLivePayment(
        payment: LivePayment,
        approve: Boolean,
        hostNote: String
    ): Result<Unit> = try {
        val uid = requireUid()
        check(uid == payment.hostUid) { "Hanya host siaran ini yang dapat memverifikasi pembayaran." }
        val newStatus = if (approve) "APPROVED" else "REJECTED"
        val batch = db.batch()
        batch.update(
            db.collection("live_payments").document(payment.id),
            mapOf(
                "status" to newStatus,
                "hostNote" to hostNote.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (approve) {
            val accessId = "${payment.streamId}_${payment.payerUid}"
            val durationMillis = payment.durationMinutes.coerceAtLeast(1L) * 60_000L
            batch.set(
                db.collection("live_access").document(accessId),
                mapOf(
                    "streamId" to payment.streamId,
                    "hostUid" to uid,
                    "viewerUid" to payment.payerUid,
                    "paymentId" to payment.id,
                    "expiresAtMillis" to (System.currentTimeMillis() + durationMillis),
                    "grantedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "recipientUid" to payment.payerUid,
                    "actorUid" to uid,
                    "actorName" to "Host LIVE",
                    "type" to "PAYMENT_VERIFIED",
                    "title" to if (approve) "Akses LIVE LOCK Disetujui!" else "Pembayaran LIVE LOCK Ditolak",
                    "body" to if (approve) "Anda kini dapat menonton \"${payment.streamTitle}\" selama ${payment.durationMinutes} menit."
                    else "Pembayaran ditolak. ${hostNote.ifBlank { "Periksa kembali bukti transfer Anda." }}",
                    "targetId" to payment.streamId,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {}
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "live_payments/${payment.id}")
        Result.failure(e)
    }
}
