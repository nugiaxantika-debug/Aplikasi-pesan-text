package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.*
import com.example.ui.components.LasakLogoBadge
import com.example.ui.screens.*
import com.example.ui.theme.LasakChatTheme
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.LasakViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefs = remember { AppPreferences(context.applicationContext) }
            val darkTheme by prefs.darkTheme.collectAsStateWithLifecycle(initialValue = true)

            LasakChatTheme(darkTheme = darkTheme) {
                LasakAppRoot(prefs = prefs, darkTheme = darkTheme)
            }
        }
    }
}

enum class MainNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Beranda", Icons.Rounded.Home, Icons.Outlined.Home),
    CHATS("Obrolan", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    CONTACTS("Kontak", Icons.Rounded.People, Icons.Outlined.PeopleOutline),
    LIVE("LIVE", Icons.Rounded.Sensors, Icons.Outlined.Sensors),
    NOTIFICATIONS("Notifikasi", Icons.Rounded.Notifications, Icons.Outlined.Notifications),
    PREMIUM("Premium", Icons.Rounded.WorkspacePremium, Icons.Outlined.WorkspacePremium),
    PROFILE("Profil", Icons.Rounded.Person, Icons.Outlined.PersonOutline),
    SETTINGS("Pengaturan", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
private fun LasakAppRoot(
    prefs: AppPreferences,
    darkTheme: Boolean
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedLasakApp(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                defaultDisplayName = user.displayName.orEmpty(),
                prefs = prefs,
                darkTheme = darkTheme
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedLasakApp(
    currentUserId: String,
    userEmail: String,
    defaultDisplayName: String,
    prefs: AppPreferences,
    darkTheme: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: LasakViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                val deviceId = MediaUtils.computeDeviceId(app)
                LasakViewModel(
                    lasakRepo = LasakRepository(db, deviceId),
                    chatRepo = ChatRepository(db),
                    liveRepo = LiveRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val accountState by vm.myAccount.collectAsStateWithLifecycle()
    val deviceRecord by vm.deviceRecord.collectAsStateWithLifecycle()
    val publicProfiles by vm.publicProfiles.collectAsStateWithLifecycle()
    val myFollows by vm.myFollows.collectAsStateWithLifecycle()
    val myFollowers by vm.myFollowers.collectAsStateWithLifecycle()
    val chats by vm.chats.collectAsStateWithLifecycle()
    val incomingCalls by vm.incomingCalls.collectAsStateWithLifecycle()
    val liveStreams by vm.liveStreams.collectAsStateWithLifecycle()
    val myQris by vm.myQrisConfig.collectAsStateWithLifecycle()
    val hostPayments by vm.hostLivePayments.collectAsStateWithLifecycle()
    val myLivePayments by vm.myLivePayments.collectAsStateWithLifecycle()
    val myLiveAccess by vm.myLiveAccess.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val appConfig by vm.appConfig.collectAsStateWithLifecycle()
    val myPremiumPayments by vm.myPremiumPayments.collectAsStateWithLifecycle()
    val myAppeals by vm.myAppeals.collectAsStateWithLifecycle()
    val unreadCount by vm.unreadNotificationCount.collectAsStateWithLifecycle()
    val pendingHostCount by vm.pendingHostRequestsCount.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

    val notifMessages by prefs.notifMessages.collectAsStateWithLifecycle(initialValue = true)
    val notifLive by prefs.notifLive.collectAsStateWithLifecycle(initialValue = true)

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }

    val doSignOut: () -> Unit = {
        signOutLasak(credentialManager, scope)
    }

    when (val state = accountState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LasakLogoBadge(size = 64.dp)
                    CircularProgressIndicator()
                    Text("Memuat akun LASAK CHAT...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                    Text("Gagal memuat akun", style = MaterialTheme.typography.titleLarge)
                    Text(state.message, style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = doSignOut) { Text("Keluar & Coba Lagi") }
                }
            }
        }
        is UiState.Success -> {
            val account = state.data
            if (account == null) {
                OnboardingScreen(
                    email = userEmail,
                    defaultDisplayName = defaultDisplayName,
                    lasakRepo = vm.lasakRepo,
                    deviceRecord = deviceRecord,
                    onCompleted = { vm.showMessage("Selamat datang di LASAK CHAT!") },
                    onSignOut = doSignOut
                )
            } else if ((account.status == "BANNED" || deviceRecord?.blocked == true) && !vm.isAdmin) {
                BannedAppealScreen(
                    account = account,
                    deviceRecord = deviceRecord,
                    userEmail = userEmail,
                    lasakRepo = vm.lasakRepo,
                    myAppeals = myAppeals,
                    onSignOut = doSignOut
                )
            } else {
                // Authenticated Main Workspace
                var currentTab by remember { mutableStateOf(MainNavTab.HOME) }
                var openChatId by remember { mutableStateOf<String?>(null) }
                var openStreamId by remember { mutableStateOf<String?>(null) }
                var showLiveInfoCenter by remember { mutableStateOf(false) }
                var showHostStudio by remember { mutableStateOf(false) }
                var showAdminDashboard by remember { mutableStateOf(false) }
                var dismissedCallId by remember { mutableStateOf<String?>(null) }

                val openChat = remember(chats, openChatId) { chats.firstOrNull { it.id == openChatId } }
                val openStream = remember(liveStreams, openStreamId) { liveStreams.firstOrNull { it.id == openStreamId } }

                // Route Full-Screen Sub-destinations first
                when {
                    showAdminDashboard && vm.isAdmin -> {
                        val adminVm: AdminViewModel = viewModel(
                            key = "admin_$currentUserId",
                            factory = viewModelFactory {
                                initializer {
                                    AdminViewModel(AdminRepository(vm.lasakRepo.db))
                                }
                            }
                        )
                        AdminDashboardScreen(
                            adminVm = adminVm,
                            appConfig = appConfig,
                            liveStreams = liveStreams,
                            onBack = { showAdminDashboard = false },
                            onShowMessage = vm::showMessage
                        )
                    }
                    openChat != null -> {
                        ChatRoomScreen(
                            chat = openChat,
                            myAccount = account,
                            allChats = chats,
                            publicProfiles = publicProfiles,
                            chatRepo = vm.chatRepo,
                            lasakRepo = vm.lasakRepo,
                            onBack = { openChatId = null },
                            onCallStarted = { vm.showMessage("Memulai panggilan...") },
                            onShowMessage = vm::showMessage
                        )
                    }
                    openStream != null -> {
                        LiveViewerRoomScreen(
                            stream = openStream,
                            myAccount = account,
                            myAccess = myLiveAccess,
                            myLivePayments = myLivePayments,
                            myFollows = myFollows,
                            liveRepo = vm.liveRepo,
                            lasakRepo = vm.lasakRepo,
                            onBack = { openStreamId = null },
                            onShowMessage = vm::showMessage
                        )
                    }
                    showLiveInfoCenter -> {
                        LiveInfoCenterScreen(
                            accepted = account.acceptedLiveTerms,
                            lasakRepo = vm.lasakRepo,
                            onBack = { showLiveInfoCenter = false },
                            onAccepted = {
                                showLiveInfoCenter = false
                                showHostStudio = true
                            },
                            onShowMessage = vm::showMessage
                        )
                    }
                    showHostStudio -> {
                        HostStudioScreen(
                            myAccount = account,
                            myQris = myQris,
                            hostPayments = hostPayments,
                            myStreams = liveStreams,
                            followerUids = myFollowers.map { it.followerUid },
                            liveRepo = vm.liveRepo,
                            onBack = { showHostStudio = false },
                            onOpenStream = {
                                showHostStudio = false
                                openStreamId = it.id
                            },
                            onShowMessage = vm::showMessage
                        )
                    }
                    else -> {
                        val openHostStudioAction = {
                            if (account.acceptedLiveTerms) showHostStudio = true
                            else showLiveInfoCenter = true
                        }
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val isWide = maxWidth >= 600.dp
                            val primaryBottomTabs = listOf(
                                MainNavTab.HOME,
                                MainNavTab.CHATS,
                                MainNavTab.CONTACTS,
                                MainNavTab.LIVE,
                                MainNavTab.PROFILE
                            )

                            Row(modifier = Modifier.fillMaxSize()) {
                                if (isWide) {
                                    NavigationRail(
                                        header = {
                                            Box(modifier = Modifier.padding(vertical = 12.dp)) {
                                                LasakLogoBadge(size = 38.dp)
                                            }
                                        }
                                    ) {
                                        MainNavTab.entries.forEach { tab ->
                                            NavigationRailItem(
                                                selected = currentTab == tab,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    if (tab == MainNavTab.NOTIFICATIONS && unreadCount > 0) {
                                                        BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
                                                            Icon(if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon, tab.label)
                                                        }
                                                    } else {
                                                        Icon(if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon, tab.label)
                                                    }
                                                },
                                                label = { Text(tab.label, maxLines = 1) }
                                            )
                                        }
                                    }
                                }

                                Scaffold(
                                    modifier = Modifier.weight(1f),
                                    snackbarHost = { SnackbarHost(snackbarHostState) },
                                    topBar = {
                                        TopAppBar(
                                            title = {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    LasakLogoBadge(size = 30.dp)
                                                    Column {
                                                        Text(
                                                            text = if (currentTab == MainNavTab.HOME) "LASAK CHAT" else currentTab.label,
                                                            style = MaterialTheme.typography.titleLarge
                                                        )
                                                    }
                                                }
                                            },
                                            actions = {
                                                if (!isWide) {
                                                    IconButton(onClick = { currentTab = MainNavTab.PREMIUM }) {
                                                        Icon(Icons.Rounded.WorkspacePremium, "Premium", tint = com.example.ui.theme.LasakGold)
                                                    }
                                                    IconButton(onClick = { currentTab = MainNavTab.NOTIFICATIONS }) {
                                                        BadgedBox(badge = { if (unreadCount > 0) Badge { Text(if (unreadCount > 9) "9+" else "$unreadCount") } }) {
                                                            Icon(Icons.Rounded.Notifications, "Notifikasi")
                                                        }
                                                    }
                                                    IconButton(onClick = { currentTab = MainNavTab.SETTINGS }) {
                                                        Icon(Icons.Rounded.Settings, "Pengaturan")
                                                    }
                                                }
                                            }
                                        )
                                    },
                                    bottomBar = {
                                        if (!isWide) {
                                            NavigationBar {
                                                primaryBottomTabs.forEach { tab ->
                                                    NavigationBarItem(
                                                        selected = currentTab == tab,
                                                        onClick = { currentTab = tab },
                                                        icon = { Icon(if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon, tab.label) },
                                                        label = { Text(tab.label, maxLines = 1) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                ) { innerPad ->
                                    Box(modifier = Modifier.fillMaxSize().padding(innerPad)) {
                                        Crossfade(targetState = currentTab, label = "tab") { tab ->
                                            when (tab) {
                                                MainNavTab.HOME -> HomeScreen(
                                                    account = account,
                                                    appConfig = appConfig,
                                                    liveStreams = liveStreams,
                                                    chats = chats,
                                                    unreadNotifs = unreadCount,
                                                    onOpenChatTab = { currentTab = MainNavTab.CHATS },
                                                    onOpenChat = { openChatId = it.id },
                                                    onOpenLiveTab = { currentTab = MainNavTab.LIVE },
                                                    onOpenLiveStream = { openStreamId = it.id },
                                                    onOpenHostStudio = openHostStudioAction,
                                                    onOpenPremium = { currentTab = MainNavTab.PREMIUM },
                                                    onOpenNotifications = { currentTab = MainNavTab.NOTIFICATIONS },
                                                    onOpenContacts = { currentTab = MainNavTab.CONTACTS }
                                                )
                                                MainNavTab.CHATS -> ChatListScreen(
                                                    myAccount = account,
                                                    chats = chats,
                                                    publicProfiles = publicProfiles,
                                                    chatRepo = vm.chatRepo,
                                                    onOpenChat = { openChatId = it.id },
                                                    onShowMessage = vm::showMessage
                                                )
                                                MainNavTab.CONTACTS -> ContactsScreen(
                                                    myAccount = account,
                                                    publicProfiles = publicProfiles,
                                                    myFollows = myFollows,
                                                    myFollowers = myFollowers,
                                                    lasakRepo = vm.lasakRepo,
                                                    chatRepo = vm.chatRepo,
                                                    onOpenChat = { openChatId = it },
                                                    onShowMessage = vm::showMessage
                                                )
                                                MainNavTab.LIVE -> LiveExploreScreen(
                                                    myAccount = account,
                                                    liveStreams = liveStreams,
                                                    myAccess = myLiveAccess,
                                                    pendingHostCount = pendingHostCount,
                                                    onOpenStream = { openStreamId = it.id },
                                                    onOpenHostStudio = openHostStudioAction,
                                                    onOpenInfoCenter = { showLiveInfoCenter = true }
                                                )
                                                MainNavTab.NOTIFICATIONS -> NotificationsScreen(
                                                    notifications = notifications,
                                                    lasakRepo = vm.lasakRepo,
                                                    onNotificationTap = { n ->
                                                        when (n.type) {
                                                            "MESSAGE" -> if (n.targetId.isNotBlank()) openChatId = n.targetId
                                                            "LIVE_START" -> if (n.targetId.isNotBlank()) openStreamId = n.targetId
                                                            "LIVE_LOCK_REQUEST" -> showHostStudio = true
                                                            "PREMIUM" -> currentTab = MainNavTab.PREMIUM
                                                        }
                                                    }
                                                )
                                                MainNavTab.PREMIUM -> PremiumScreen(
                                                    myAccount = account,
                                                    appConfig = appConfig,
                                                    myPayments = myPremiumPayments,
                                                    lasakRepo = vm.lasakRepo,
                                                    onShowMessage = vm::showMessage
                                                )
                                                MainNavTab.PROFILE -> ProfileScreen(
                                                    account = account,
                                                    followersCount = myFollowers.size,
                                                    followingCount = myFollows.size,
                                                    lasakRepo = vm.lasakRepo,
                                                    onOpenHostStudio = openHostStudioAction,
                                                    onOpenPremium = { currentTab = MainNavTab.PREMIUM },
                                                    onSignOut = doSignOut,
                                                    onShowMessage = vm::showMessage
                                                )
                                                MainNavTab.SETTINGS -> SettingsScreen(
                                                    account = account,
                                                    deviceRecord = deviceRecord,
                                                    darkTheme = darkTheme,
                                                    notifMessages = notifMessages,
                                                    notifLive = notifLive,
                                                    isAdmin = vm.isAdmin,
                                                    lasakRepo = vm.lasakRepo,
                                                    prefs = prefs,
                                                    onOpenAdminDashboard = { showAdminDashboard = true },
                                                    onSignOut = doSignOut,
                                                    onShowMessage = vm::showMessage
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Incoming / Active Call Overlay
                val activeCall = incomingCalls.firstOrNull { it.id != dismissedCallId }
                if (activeCall != null) {
                    CallOverlayDialog(
                        call = activeCall,
                        myUid = currentUserId,
                        chatRepo = vm.chatRepo,
                        onDismiss = { dismissedCallId = activeCall.id }
                    )
                }
            }
        }
    }
}
