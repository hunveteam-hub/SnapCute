package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.AppContainer
import com.example.data.remote.ActiveRoomSyncState
import com.example.data.remote.authStateFlow
import com.example.model.AppScreen
import com.example.ui.components.PastelY2KBackground
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.BoothScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.PartyRoomAuthGate
import com.example.ui.screens.PartyRoomScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.viewmodel.BoothViewModel
import com.example.ui.viewmodel.GalleryViewModel
import com.example.ui.viewmodel.PartyRoomViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun SnapComelApp(appContainer: AppContainer) {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.provideFactory(appContainer.userSettingsRepository)
    )
    val boothViewModel: BoothViewModel = viewModel(
        factory = BoothViewModel.provideFactory(
            aiRepository = appContainer.aiRepository,
            mediaRenderRepository = appContainer.mediaRenderRepository
        )
    )
    val studioViewModel: StudioViewModel = viewModel(
        factory = StudioViewModel.provideFactory(
            aiRepository = appContainer.aiRepository,
            localRepository = appContainer.stripLocalRepository,
            mediaRenderRepository = appContainer.mediaRenderRepository
        )
    )
    val galleryViewModel: GalleryViewModel = viewModel(
        factory = GalleryViewModel.provideFactory(
            localRepository = appContainer.stripLocalRepository,
            mediaRenderRepository = appContainer.mediaRenderRepository
        )
    )

    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val boothState by boothViewModel.uiState.collectAsStateWithLifecycle()
    val savedStrips by galleryViewModel.allStrips.collectAsStateWithLifecycle()

    LaunchedEffect(
        settings.defaultGroupMode,
        settings.defaultCountdownSeconds,
        settings.autoGroupTimerBoost,
        settings.screenFlashDefault
    ) {
        boothViewModel.applySettingsDefaults(settings)
    }

    var currentScreen by remember { mutableStateOf(AppScreen.LOBBY) }
    var syncStartTriggerKey by remember { mutableLongStateOf(0L) }
    var activeRoomSyncSnapshot by remember { mutableStateOf<ActiveRoomSyncState?>(null) }
    var reportShotCallback by remember { mutableStateOf<(Int) -> Unit>({}) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    fun showToast(msg: String) {
        coroutineScope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun launchNewBoothSession(fromSyncRoom: Boolean = false) {
        if (!fromSyncRoom) {
            syncStartTriggerKey = 0L
        }
        boothViewModel.resetSession(
            layout = boothState.layout,
            groupMode = boothState.groupMode,
            countdownSeconds = boothState.countdownSeconds,
            screenFlashEnabled = settings.screenFlashDefault
        )
        currentScreen = AppScreen.BOOTH
    }

    val strings = remember(settings.language) { stringsFor(settings.language) }
    val showChrome = currentScreen == AppScreen.LOBBY ||
        currentScreen == AppScreen.GALLERY ||
        currentScreen == AppScreen.SETTINGS

    // Keep PartyRoomViewModel cleanly scoped to signed-in FirebaseUser UID (zero unauth listeners)
    val signedInUser = currentUser
    val partyRoomContent: @Composable () -> Unit = {
        if (signedInUser == null) {
            PartyRoomAuthGate(
                onBack = { currentScreen = AppScreen.LOBBY },
                onFeedback = ::showToast
            )
        } else {
            key(signedInUser.uid) {
                val partyVm: PartyRoomViewModel = viewModel(
                    key = signedInUser.uid,
                    factory = PartyRoomViewModel.provideFactory(
                        repository = appContainer.partyRoomRepository,
                        currentUserId = signedInUser.uid
                    )
                )
                val partyState by partyVm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(partyState, signedInUser.uid) {
                    activeRoomSyncSnapshot = partyState.toSyncState(signedInUser.uid)
                    reportShotCallback = { count -> partyVm.reportShotCompleted(count) }
                }

                // Auto-jump into Booth and start synchronized countdown when Host hits Start Together
                val pendingRound = partyState.pendingStartRound
                val room = partyState.activeRoom
                LaunchedEffect(pendingRound, room?.displayCode) {
                    if (pendingRound != null && room != null) {
                        partyVm.consumePendingStart(pendingRound)
                        boothViewModel.resetSession(
                            layout = room.boothLayout,
                            groupMode = room.groupMode,
                            countdownSeconds = room.countdownSeconds.toInt().coerceIn(3, 15),
                            screenFlashEnabled = settings.screenFlashDefault
                        )
                        syncStartTriggerKey = System.currentTimeMillis()
                        showToast(strings.partySyncStarting)
                        currentScreen = AppScreen.BOOTH
                    }
                }

                PartyRoomScreen(
                    currentUser = signedInUser,
                    uiState = partyState,
                    defaultLayout = boothState.layout,
                    defaultGroupMode = boothState.groupMode,
                    defaultCountdown = boothState.countdownSeconds,
                    defaultEventTitle = settings.eventTitle,
                    normalizeCode = partyVm::normalizeCode,
                    onCreateRoom = partyVm::createRoom,
                    onJoinRoom = partyVm::joinRoom,
                    onRejoinRoom = partyVm::attachToRoom,
                    onUpdateSettings = partyVm::updateRoomSettings,
                    onToggleReady = partyVm::toggleReady,
                    onStartTogether = partyVm::triggerStartTogether,
                    onPrepareNewRound = partyVm::prepareNewRound,
                    onLeaveOrClose = partyVm::leaveOrCloseRoom,
                    onClearError = partyVm::clearError,
                    onBeforeSignOut = {
                        partyVm.detachListenersForSignOut()
                        activeRoomSyncSnapshot = null
                        reportShotCallback = {}
                    },
                    onBack = { currentScreen = AppScreen.LOBBY },
                    onFeedback = ::showToast
                )
            }
        }
    }

    // Also run the auth-gated listener bridge while in Booth during an active Party Room shoot
    if (signedInUser != null && currentScreen != AppScreen.PARTY_ROOM && activeRoomSyncSnapshot != null) {
        key(signedInUser.uid) {
            val partyVm: PartyRoomViewModel = viewModel(
                key = signedInUser.uid,
                factory = PartyRoomViewModel.provideFactory(
                    repository = appContainer.partyRoomRepository,
                    currentUserId = signedInUser.uid
                )
            )
            val partyState by partyVm.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(partyState, signedInUser.uid) {
                activeRoomSyncSnapshot = partyState.toSyncState(signedInUser.uid)
                reportShotCallback = { count -> partyVm.reportShotCompleted(count) }
            }
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedWidth = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showChrome && !isExpandedWidth) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            NavigationBarItem(
                                selected = currentScreen == AppScreen.LOBBY,
                                onClick = { currentScreen = AppScreen.LOBBY },
                                icon = {
                                    Icon(
                                        imageVector = if (currentScreen == AppScreen.LOBBY) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                                        contentDescription = strings.navLobby
                                    )
                                },
                                label = { Text(strings.navLobby, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("nav_lobby")
                            )
                            NavigationBarItem(
                                selected = false,
                                onClick = { currentScreen = AppScreen.PARTY_ROOM },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = strings.navPartyRoom
                                    )
                                },
                                label = { Text(strings.navPartyRoom, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier.testTag("nav_party_room")
                            )
                            NavigationBarItem(
                                selected = false,
                                onClick = { launchNewBoothSession(false) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = strings.navBooth
                                    )
                                },
                                label = { Text(strings.navBooth, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("nav_booth")
                            )
                            NavigationBarItem(
                                selected = currentScreen == AppScreen.GALLERY,
                                onClick = { currentScreen = AppScreen.GALLERY },
                                icon = {
                                    Icon(
                                        imageVector = if (currentScreen == AppScreen.GALLERY) Icons.Rounded.Collections else Icons.Outlined.Collections,
                                        contentDescription = strings.navGallery
                                    )
                                },
                                label = { Text(strings.navGallery, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("nav_gallery")
                            )
                            NavigationBarItem(
                                selected = currentScreen == AppScreen.SETTINGS,
                                onClick = { currentScreen = AppScreen.SETTINGS },
                                icon = {
                                    Icon(
                                        imageVector = if (currentScreen == AppScreen.SETTINGS) Icons.Rounded.Settings else Icons.Outlined.Settings,
                                        contentDescription = strings.navSettings
                                    )
                                },
                                label = { Text(strings.navSettings, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                                    selectedTextColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier.testTag("nav_settings")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize()) {
                    if (showChrome && isExpandedWidth) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                        ) {
                            NavigationRailItem(
                                selected = currentScreen == AppScreen.LOBBY,
                                onClick = { currentScreen = AppScreen.LOBBY },
                                icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = strings.navLobby) },
                                label = { Text(strings.navLobby) },
                                colors = NavigationRailItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.primary
                                )
                            )
                            NavigationRailItem(
                                selected = false,
                                onClick = { currentScreen = AppScreen.PARTY_ROOM },
                                icon = { Icon(Icons.Outlined.Groups, contentDescription = strings.navPartyRoom) },
                                label = { Text(strings.navPartyRoom) }
                            )
                            NavigationRailItem(
                                selected = false,
                                onClick = { launchNewBoothSession(false) },
                                icon = { Icon(Icons.Outlined.CameraAlt, contentDescription = strings.navBooth) },
                                label = { Text(strings.navBooth) }
                            )
                            NavigationRailItem(
                                selected = currentScreen == AppScreen.GALLERY,
                                onClick = { currentScreen = AppScreen.GALLERY },
                                icon = { Icon(Icons.Rounded.Collections, contentDescription = strings.navGallery) },
                                label = { Text(strings.navGallery) },
                                colors = NavigationRailItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.primary
                                )
                            )
                            NavigationRailItem(
                                selected = currentScreen == AppScreen.SETTINGS,
                                onClick = { currentScreen = AppScreen.SETTINGS },
                                icon = { Icon(Icons.Rounded.Settings, contentDescription = strings.navSettings) },
                                label = { Text(strings.navSettings) },
                                colors = NavigationRailItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.secondary
                                )
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(innerPadding)
                    ) {
                        Crossfade(targetState = currentScreen, label = "screen_transition") { screen ->
                            when (screen) {
                                AppScreen.LOBBY -> {
                                    PastelY2KBackground {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .windowInsetsPadding(WindowInsets.safeDrawing),
                                            contentAlignment = Alignment.TopCenter
                                        ) {
                                            LobbyScreen(
                                                selectedLayout = boothState.layout,
                                                selectedGroupMode = boothState.groupMode,
                                                selectedCountdown = boothState.countdownSeconds,
                                                recentStrips = savedStrips,
                                                onSelectLayout = boothViewModel::setLayout,
                                                onSelectGroupMode = { mode ->
                                                    boothViewModel.setGroupMode(mode, autoBoostTimer = settings.autoGroupTimerBoost)
                                                    settingsViewModel.setDefaultGroupMode(mode)
                                                },
                                                onSelectCountdown = boothViewModel::setCountdownSeconds,
                                                onStartBooth = { launchNewBoothSession(false) },
                                                onOpenPartyRoom = { currentScreen = AppScreen.PARTY_ROOM },
                                                onOpenGallery = { currentScreen = AppScreen.GALLERY },
                                                onOpenSettings = { currentScreen = AppScreen.SETTINGS },
                                                onOpenStripDetail = { item ->
                                                    currentScreen = AppScreen.GALLERY
                                                    galleryViewModel.openDetail(item)
                                                }
                                            )
                                        }
                                    }
                                }

                                AppScreen.PARTY_ROOM -> {
                                    PastelY2KBackground {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .windowInsetsPadding(WindowInsets.safeDrawing),
                                            contentAlignment = Alignment.TopCenter
                                        ) {
                                            partyRoomContent()
                                        }
                                    }
                                }

                                AppScreen.BOOTH -> {
                                    BoothScreen(
                                        viewModel = boothViewModel,
                                        autoBoostGroupTimer = settings.autoGroupTimerBoost,
                                        roomSyncState = activeRoomSyncSnapshot,
                                        syncStartTriggerKey = syncStartTriggerKey,
                                        onShotCapturedForRoom = reportShotCallback,
                                        onBack = {
                                            syncStartTriggerKey = 0L
                                            currentScreen = if (activeRoomSyncSnapshot != null) {
                                                AppScreen.PARTY_ROOM
                                            } else {
                                                AppScreen.LOBBY
                                            }
                                        },
                                        onSessionReadyForStudio = { frames ->
                                            syncStartTriggerKey = 0L
                                            studioViewModel.loadSession(
                                                frames = frames,
                                                layout = boothState.layout,
                                                defaultCaption = activeRoomSyncSnapshot?.let {
                                                    settings.eventTitle.ifBlank { "Party #${it.roomCode}" }
                                                } ?: settings.eventTitle
                                            )
                                            currentScreen = AppScreen.STUDIO
                                        }
                                    )
                                }

                                AppScreen.STUDIO -> {
                                    PastelY2KBackground {
                                        StudioScreen(
                                            viewModel = studioViewModel,
                                            onBack = {
                                                currentScreen = if (activeRoomSyncSnapshot != null) {
                                                    AppScreen.PARTY_ROOM
                                                } else {
                                                    AppScreen.LOBBY
                                                }
                                            },
                                            onNextGroup = { launchNewBoothSession(false) },
                                            onFeedback = ::showToast,
                                            onSavedAndOpenGallery = { currentScreen = AppScreen.GALLERY }
                                        )
                                    }
                                }

                                AppScreen.GALLERY -> {
                                    PastelY2KBackground {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .windowInsetsPadding(WindowInsets.safeDrawing)
                                        ) {
                                            GalleryScreen(
                                                viewModel = galleryViewModel,
                                                onStartBooth = { launchNewBoothSession(false) },
                                                onRemixInStudio = { entity ->
                                                    studioViewModel.loadFromSavedEntity(entity)
                                                    currentScreen = AppScreen.STUDIO
                                                },
                                                onFeedback = ::showToast
                                            )
                                        }
                                    }
                                }

                                AppScreen.SETTINGS -> {
                                    PastelY2KBackground {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .windowInsetsPadding(WindowInsets.safeDrawing),
                                            contentAlignment = Alignment.TopCenter
                                        ) {
                                            SettingsScreen(
                                                settings = settings,
                                                onSelectLanguage = settingsViewModel::setLanguage,
                                                onSelectGroupMode = { mode ->
                                                    settingsViewModel.setDefaultGroupMode(mode)
                                                    boothViewModel.setGroupMode(mode, settings.autoGroupTimerBoost)
                                                },
                                                onSelectDefaultCountdown = { sec ->
                                                    settingsViewModel.setDefaultCountdownSeconds(sec)
                                                    boothViewModel.setCountdownSeconds(sec)
                                                },
                                                onToggleAutoGroupTimer = settingsViewModel::setAutoGroupTimerBoost,
                                                onToggleScreenFlash = { enabled ->
                                                    settingsViewModel.setScreenFlashDefault(enabled)
                                                },
                                                onEventTitleChange = settingsViewModel::setEventTitle
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
