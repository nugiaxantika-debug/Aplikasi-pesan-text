package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class LasakViewModel(
    val lasakRepo: LasakRepository,
    val chatRepo: ChatRepository,
    val liveRepo: LiveRepository,
    val currentUserId: String
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val isAdmin: Boolean = lasakRepo.isVerifiedPrimaryAdmin()

    init {
        if (isAdmin) {
            viewModelScope.launch { lasakRepo.ensureAdminMarkerIfPrimary() }
        }
    }

    val myAccount: StateFlow<UiState<UserAccount?>> = lasakRepo.observeMyAccount(currentUserId)
        .asUiState("myAccount")

    val deviceRecord: StateFlow<DeviceRecord?> = lasakRepo.observeDeviceRecord()
        .catch { e -> handleStreamError(e, "deviceRecord"); emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val publicProfiles: StateFlow<List<PublicProfile>> = lasakRepo.observePublicProfiles()
        .catch { e -> handleStreamError(e, "publicProfiles"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myFollows: StateFlow<List<FollowEdge>> = lasakRepo.observeMyFollows(currentUserId)
        .catch { e -> handleStreamError(e, "myFollows"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myFollowers: StateFlow<List<FollowEdge>> = lasakRepo.observeFollowersOf(currentUserId)
        .catch { e -> handleStreamError(e, "myFollowers"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chats: StateFlow<List<ChatRoom>> = chatRepo.observeMyChats(currentUserId)
        .catch { e -> handleStreamError(e, "chats"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val incomingCalls: StateFlow<List<CallRecord>> = chatRepo.observeIncomingCalls(currentUserId)
        .catch { e -> handleStreamError(e, "calls"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveStreams: StateFlow<List<LiveStream>> = liveRepo.observeLiveStreams()
        .catch { e -> handleStreamError(e, "liveStreams"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myQrisConfig: StateFlow<QrisConfig?> = liveRepo.observeQrisConfig(currentUserId)
        .catch { e -> handleStreamError(e, "myQris"); emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val hostLivePayments: StateFlow<List<LivePayment>> = liveRepo.observeHostLivePayments(currentUserId)
        .catch { e -> handleStreamError(e, "hostLivePayments"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myLivePayments: StateFlow<List<LivePayment>> = liveRepo.observeMyLivePayments(currentUserId)
        .catch { e -> handleStreamError(e, "myLivePayments"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myLiveAccess: StateFlow<List<LiveAccess>> = liveRepo.observeMyLiveAccess(currentUserId)
        .catch { e -> handleStreamError(e, "myLiveAccess"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = lasakRepo.observeNotifications(currentUserId)
        .catch { e -> handleStreamError(e, "notifications"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appConfig: StateFlow<AppConfig> = lasakRepo.observeAppConfig()
        .catch { e -> handleStreamError(e, "appConfig"); emit(AppConfig()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppConfig())

    val myPremiumPayments: StateFlow<List<PremiumPayment>> = lasakRepo.observeMyPremiumPayments(currentUserId)
        .catch { e -> handleStreamError(e, "myPremiumPayments"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myAppeals: StateFlow<List<Appeal>> = lasakRepo.observeMyAppeals(currentUserId)
        .catch { e -> handleStreamError(e, "myAppeals"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = notifications
        .map { list -> list.count { !it.read } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val pendingHostRequestsCount: StateFlow<Int> = hostLivePayments
        .map { list -> list.count { it.status == "PENDING" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    fun clearMessage() {
        _toastMessage.value = null
    }

    fun setOnline(online: Boolean) {
        viewModelScope.launch {
            lasakRepo.setOnlineStatus(online)
        }
    }

    private fun <T> Flow<T>.asUiState(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fe == null && error is CancellationException) throw error
                val root = fe ?: error
                Log.w("LasakVM", "Stream error [$tag]", root)
                emit(UiState.Error(root.message ?: "Gagal memuat data $tag"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    private fun handleStreamError(error: Throwable, tag: String) {
        val fe = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fe == null && error is CancellationException) throw error
        Log.w("LasakVM", "Stream error [$tag]", fe ?: error)
    }
}
