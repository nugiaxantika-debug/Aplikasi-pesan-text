package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*

class AdminViewModel(
    val adminRepo: AdminRepository
) : ViewModel() {

    val users: StateFlow<List<UserAccount>> = adminRepo.observeAllUsers()
        .safeState("users")

    val devices: StateFlow<List<DeviceRecord>> = adminRepo.observeAllDevices()
        .safeState("devices")

    val chats: StateFlow<List<ChatRoom>> = adminRepo.observeAllChats()
        .safeState("chats")

    val premiumPayments: StateFlow<List<PremiumPayment>> = adminRepo.observeAllPremiumPayments()
        .safeState("premiumPayments")

    val livePayments: StateFlow<List<LivePayment>> = adminRepo.observeAllLivePayments()
        .safeState("livePayments")

    val appeals: StateFlow<List<Appeal>> = adminRepo.observeAllAppeals()
        .safeState("appeals")

    val reports: StateFlow<List<AbuseReport>> = adminRepo.observeAllReports()
        .safeState("reports")

    val adminLogs: StateFlow<List<AdminLog>> = adminRepo.observeAdminLogs()
        .safeState("adminLogs")

    val securityEvents: StateFlow<List<SecurityEvent>> = adminRepo.observeSecurityEvents()
        .safeState("securityEvents")

    private fun <T> Flow<List<T>>.safeState(tag: String): StateFlow<List<T>> =
        this.catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            Log.w("AdminVM", "Admin stream error [$tag]", fe ?: error)
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
