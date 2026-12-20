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

class ChatRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUid(): String = auth.currentUser?.uid
        ?: throw IllegalStateException("Pengguna belum masuk.")

    fun observeMyChats(uid: String): Flow<List<ChatRoom>> =
        db.collection("chats").whereArrayContains("memberUids", uid).snapshots()
            .map { snap ->
                snap.toObjects(ChatRoom::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastMessageAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser?.uid == uid) handleFirestoreError(fe, OperationType.LIST, "chats")
                throw e
            }

    fun observeMessages(chatId: String, uid: String): Flow<List<ChatMessage>> =
        db.collection("chats").document(chatId).collection("messages")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser?.uid == uid) handleFirestoreError(fe, OperationType.LIST, "chats/$chatId/messages")
                throw e
            }

    fun observeIncomingCalls(uid: String): Flow<List<CallRecord>> =
        db.collection("calls").whereArrayContains("participantUids", uid).snapshots()
            .map { snap ->
                snap.toObjects(CallRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status == "RINGING" || it.status == "ACTIVE" }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                val fe = e.extractFirestoreError()
                if (fe == e && e is CancellationException) throw e
                if (auth.currentUser?.uid == uid) handleFirestoreError(fe, OperationType.LIST, "calls")
                throw e
            }

    suspend fun openOrCreateDirectChat(
        targetUid: String,
        targetName: String,
        myName: String
    ): Result<String> = try {
        val uid = requireUid()
        require(targetUid != uid) { "Tidak dapat membuat obrolan pribadi dengan diri sendiri." }
        val sorted = listOf(uid, targetUid).sorted()
        val chatId = "dm_${sorted[0].take(16)}_${sorted[1].take(16)}"
        val ref = db.collection("chats").document(chatId)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "type" to "DIRECT",
                    "title" to targetName.take(80),
                    "description" to "",
                    "memberUids" to sorted,
                    "adminUids" to sorted,
                    "archivedBy" to emptyList<String>(),
                    "lastMessage" to "Obrolan dimulai",
                    "lastSenderUid" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(chatId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "chats")
        Result.failure(e)
    }

    suspend fun createGroupChat(
        title: String,
        description: String,
        invitedMemberUids: List<String>
    ): Result<String> = try {
        val uid = requireUid()
        val cleanTitle = title.trim().take(80)
        require(cleanTitle.length >= 2) { "Nama grup minimal 2 karakter." }
        val members = (invitedMemberUids + uid).distinct().take(100)
        val ref = db.collection("chats").document()
        ref.set(
            mapOf(
                "type" to "GROUP",
                "title" to cleanTitle,
                "description" to description.trim().take(300),
                "memberUids" to members,
                "adminUids" to listOf(uid),
                "archivedBy" to emptyList<String>(),
                "lastMessage" to "Grup \"$cleanTitle\" dibuat",
                "lastSenderUid" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "chats")
        Result.failure(e)
    }

    suspend fun sendMessage(
        chat: ChatRoom,
        senderName: String,
        type: String,
        text: String,
        mediaData: String = "",
        mediaName: String = "",
        mediaDurationSec: Int = 0,
        replyTo: ChatMessage? = null,
        forwarded: Boolean = false
    ): Result<Unit> = try {
        val uid = requireUid()
        val cleanText = text.trim().ifBlank {
            when (type) {
                "PHOTO" -> "📷 Foto"
                "VIDEO" -> "🎥 Video"
                "VOICE" -> "🎤 Pesan Suara (${MediaUtils.formatMmSs(mediaDurationSec)})"
                "DOCUMENT" -> "📄 $mediaName"
                "LOCATION" -> "📍 Lokasi"
                "STICKER" -> "✨ Stiker"
                else -> ""
            }
        }.take(4000)
        require(cleanText.isNotBlank()) { "Pesan tidak boleh kosong." }

        val msgRef = db.collection("chats").document(chat.id).collection("messages").document()
        val payload = mutableMapOf<String, Any>(
            "senderUid" to uid,
            "senderName" to senderName.take(60),
            "type" to type,
            "text" to cleanText,
            "forwarded" to forwarded,
            "edited" to false,
            "deleted" to false,
            "readBy" to listOf(uid),
            "reactions" to emptyList<String>(),
            "memberUids" to chat.memberUids,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (mediaData.isNotBlank()) payload["mediaData"] = mediaData
        if (mediaName.isNotBlank()) payload["mediaName"] = mediaName.take(160)
        if (mediaDurationSec > 0) payload["mediaDurationSec"] = mediaDurationSec
        if (replyTo != null) {
            payload["replyToId"] = replyTo.id
            payload["replyToText"] = replyTo.text.take(300)
            payload["replyToSender"] = replyTo.senderName.take(60)
        }

        val batch = db.batch()
        batch.set(msgRef, payload)
        batch.update(
            db.collection("chats").document(chat.id),
            mapOf(
                "lastMessage" to cleanText.take(200),
                "lastSenderUid" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()

        // Notify other members
        chat.memberUids.filter { it != uid }.take(15).forEach { recipient ->
            try {
                db.collection("notifications").document().set(
                    mapOf(
                        "recipientUid" to recipient,
                        "actorUid" to uid,
                        "actorName" to senderName.take(60),
                        "type" to "MESSAGE",
                        "title" to if (chat.type == "GROUP") "${chat.title} · $senderName" else senderName,
                        "body" to cleanText.take(160),
                        "targetId" to chat.id,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {}
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
        Result.failure(e)
    }

    suspend fun editMessage(chatId: String, messageId: String, newText: String): Result<Unit> = try {
        requireUid()
        val clean = newText.trim().take(4000)
        require(clean.isNotBlank()) { "Teks pesan tidak boleh kosong." }
        db.collection("chats").document(chatId).collection("messages").document(messageId).update(
            mapOf(
                "text" to clean,
                "edited" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/$messageId")
        Result.failure(e)
    }

    suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit> = try {
        requireUid()
        db.collection("chats").document(chatId).collection("messages").document(messageId).update(
            mapOf(
                "text" to "Pesan ini telah dihapus.",
                "deleted" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/$messageId")
        Result.failure(e)
    }

    suspend fun toggleReaction(chatId: String, message: ChatMessage, emoji: String): Result<Unit> = try {
        val uid = requireUid()
        val token = "$uid:$emoji"
        val updated = if (token in message.reactions) {
            message.reactions - token
        } else {
            (message.reactions.filterNot { it.startsWith("$uid:") } + token).take(100)
        }
        db.collection("chats").document(chatId).collection("messages").document(message.id).update(
            mapOf(
                "reactions" to updated,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/${message.id}")
        Result.failure(e)
    }

    suspend fun markMessagesRead(chatId: String, messages: List<ChatMessage>) {
        val uid = auth.currentUser?.uid ?: return
        val unread = messages.filter { it.senderUid != uid && uid !in it.readBy && it.id.isNotBlank() }.take(20)
        if (unread.isEmpty()) return
        try {
            val batch = db.batch()
            unread.forEach { m ->
                batch.update(
                    db.collection("chats").document(chatId).collection("messages").document(m.id),
                    mapOf("readBy" to (m.readBy + uid).distinct(), "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
        } catch (_: Exception) {}
    }

    suspend fun toggleArchiveChat(chat: ChatRoom): Result<Unit> = try {
        val uid = requireUid()
        val updated = if (uid in chat.archivedBy) chat.archivedBy - uid else (chat.archivedBy + uid).distinct()
        db.collection("chats").document(chat.id).update(
            mapOf("archivedBy" to updated, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}")
        Result.failure(e)
    }

    suspend fun addGroupMember(chat: ChatRoom, newMemberUid: String): Result<Unit> = try {
        requireUid()
        val updated = (chat.memberUids + newMemberUid).distinct().take(100)
        db.collection("chats").document(chat.id).update(
            mapOf("memberUids" to updated, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}")
        Result.failure(e)
    }

    suspend fun removeGroupMember(chat: ChatRoom, targetUid: String): Result<Unit> = try {
        requireUid()
        require(targetUid != chat.createdBy) { "Pembuat grup tidak dapat dihapus." }
        val updated = chat.memberUids - targetUid
        val updatedAdmins = chat.adminUids - targetUid
        db.collection("chats").document(chat.id).update(
            mapOf(
                "memberUids" to updated,
                "adminUids" to updatedAdmins,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}")
        Result.failure(e)
    }

    suspend fun startCall(
        callerName: String,
        calleeUid: String,
        calleeName: String,
        callType: String
    ): Result<String> = try {
        val uid = requireUid()
        val ref = db.collection("calls").document()
        ref.set(
            mapOf(
                "callerUid" to uid,
                "callerName" to callerName.take(60),
                "calleeUid" to calleeUid,
                "calleeName" to calleeName.take(60),
                "callType" to callType,
                "status" to "RINGING",
                "participantUids" to listOf(uid, calleeUid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "recipientUid" to calleeUid,
                    "actorUid" to uid,
                    "actorName" to callerName.take(60),
                    "type" to "CALL",
                    "title" to if (callType == "VIDEO") "Panggilan Video Masuk" else "Panggilan Suara Masuk",
                    "body" to "$callerName sedang memanggil Anda.",
                    "targetId" to ref.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {}
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "calls")
        Result.failure(e)
    }

    suspend fun updateCallStatus(callId: String, status: String): Result<Unit> = try {
        requireUid()
        db.collection("calls").document(callId).update(
            mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "calls/$callId")
        Result.failure(e)
    }
}
