package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.remote.BoothRoom
import com.example.data.remote.ParticipantRole
import com.example.data.remote.RoomParticipant
import com.example.data.remote.RoomStatus
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.onGoogleSignInClicked
import com.example.data.remote.signOutFromGoogle
import com.example.model.BoothLayout
import com.example.model.GroupMode
import com.example.ui.components.ErrorBanner
import com.example.ui.components.StickerCard
import com.example.ui.components.Y2KBadgePill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ButterAccent
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.PinkContainer
import com.example.ui.viewmodel.PartyRoomUiState
import com.google.firebase.auth.FirebaseUser

/**
 * Unauthenticated gate for Party Room: uses Jetpack Credential Manager Google Sign-In exclusively.
 */
@Composable
fun PartyRoomAuthGate(
    onBack: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 560.dp)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("party_auth_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = s.backLabel
                )
            }
            Text(
                text = s.partyTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.weight(0.5f))

        StickerCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(LavenderContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Devices,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(42.dp)
                    )
                }

                Text(
                    text = s.partySignInTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = s.partySignInBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Y2KBadgePill(
                        text = s.partyRoomCodeLabel,
                        icon = Icons.Rounded.Key,
                        backgroundColor = ButterAccent,
                        contentColor = Color(0xFF3A1F0A)
                    )
                    Y2KBadgePill(
                        text = "Sync 12×",
                        icon = Icons.Rounded.Groups,
                        backgroundColor = MintContainer,
                        contentColor = OnMintContainer
                    )
                }

                authError?.let { msg ->
                    ErrorBanner(message = msg, onRetry = { authError = null })
                }

                Button(
                    onClick = {
                        authError = null
                        isSigningIn = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isSigningIn = false
                                onFeedback(s.partyTitle)
                            },
                            onAuthError = { msg ->
                                isSigningIn = false
                                authError = msg
                            },
                            onAuthCancelled = {
                                isSigningIn = false
                            }
                        )
                    },
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("party_google_sign_in_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = s.partySignInBtn,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartyRoomScreen(
    currentUser: FirebaseUser,
    uiState: PartyRoomUiState,
    defaultLayout: BoothLayout,
    defaultGroupMode: GroupMode,
    defaultCountdown: Int,
    defaultEventTitle: String,
    normalizeCode: (String) -> String,
    onCreateRoom: (displayName: String, eventTitle: String, layout: BoothLayout, groupMode: GroupMode, countdown: Int) -> Unit,
    onJoinRoom: (code: String, displayName: String) -> Unit,
    onRejoinRoom: (code: String) -> Unit,
    onUpdateSettings: (BoothLayout, GroupMode, Int, String) -> Unit,
    onToggleReady: () -> Unit,
    onStartTogether: () -> Unit,
    onPrepareNewRound: () -> Unit,
    onLeaveOrClose: () -> Unit,
    onClearError: () -> Unit,
    onBeforeSignOut: suspend () -> Unit,
    onBack: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val initialName = remember(currentUser.uid) {
        currentUser.displayName?.trim().orEmpty()
            .ifBlank { currentUser.email?.substringBefore("@")?.trim().orEmpty() }
            .ifBlank { "Friend" }
            .take(50)
    }

    var displayName by remember(currentUser.uid) { mutableStateOf(initialName) }
    var joinCodeInput by remember { mutableStateOf("") }

    BackHandler(onBack = onBack)

    val resolvedError = when (uiState.errorKey) {
        "INVALID_CODE" -> s.partyErrInvalidCode
        "ROOM_NOT_FOUND" -> s.partyErrNotFound
        "ROOM_ALREADY_STARTED" -> s.partyErrAlreadyStarted
        "ROOM_FULL" -> s.partyErrFull
        "GENERIC" -> uiState.customErrorMessage ?: s.partyErrGeneric
        else -> null
    }

    val activeRoom = uiState.activeRoom

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("party_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = s.backLabel
                        )
                    }
                    Column {
                        Text(
                            text = s.partyTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = s.partySignedInAs(initialName),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = {
                        signOutFromGoogle(
                            credentialManager = credentialManager,
                            scope = scope,
                            beforeSignOut = onBeforeSignOut
                        )
                    },
                    modifier = Modifier.testTag("party_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = s.partySignOutBtn,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (uiState.roomClosedNotice) {
            item {
                StickerCard(containerColor = PinkContainer) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.partyRoomClosedNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF331830),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearError) {
                            Text(s.boothClose)
                        }
                    }
                }
            }
        }

        if (resolvedError != null) {
            item {
                ErrorBanner(message = resolvedError, onRetry = onClearError)
            }
        }

        if (activeRoom == null) {
            // Display name input
            item {
                StickerCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = s.partyNameLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(50) },
                            placeholder = { Text(s.partyNameHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("party_display_name_input")
                        )
                    }
                }
            }

            // Host / Server Card
            item {
                StickerCard(
                    containerColor = PinkContainer.copy(alpha = 0.65f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.partyHostCardTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color(0xFF331830)
                                )
                                Text(
                                    text = "${s.layoutLabel(defaultLayout)} • ${s.groupLabel(defaultGroupMode)} • ${defaultCountdown}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = s.partyHostCardBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF4A2545)
                        )
                        Button(
                            onClick = {
                                onCreateRoom(
                                    displayName.ifBlank { initialName },
                                    defaultEventTitle,
                                    defaultLayout,
                                    defaultGroupMode,
                                    defaultCountdown
                                )
                            },
                            enabled = !uiState.isBusy,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("party_create_room_button")
                        ) {
                            if (uiState.isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = s.partyCreateBtn,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }

            // Client Join Card with Special 6-Char Code
            item {
                StickerCard(
                    containerColor = LavenderContainer.copy(alpha = 0.7f),
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.secondary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = s.partyJoinCardTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFF2B145C)
                            )
                        }
                        Text(
                            text = s.partyJoinCardBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF3E266B)
                        )
                        OutlinedTextField(
                            value = joinCodeInput,
                            onValueChange = { joinCodeInput = normalizeCode(it) },
                            label = { Text(s.partyCodeInputLabel) },
                            placeholder = { Text(s.partyCodeInputHint) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = MaterialTheme.typography.labelSmall.fontFamily,
                                letterSpacing = 6.sp,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold
                            ),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("party_join_code_input")
                        )
                        Button(
                            onClick = {
                                onJoinRoom(joinCodeInput, displayName.ifBlank { initialName })
                            },
                            enabled = !uiState.isBusy && joinCodeInput.length == 6,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("party_join_room_button")
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = s.partyJoinBtn,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            // Rejoin Active Rooms
            if (uiState.myRooms.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = s.partyMyActiveRooms,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        uiState.myRooms.forEach { room ->
                            StickerCard(
                                modifier = Modifier.clickable { onRejoinRoom(room.displayCode) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = room.displayCode,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                letterSpacing = 3.sp
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${room.hostName} • ${room.memberUids.size} devices",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Y2KBadgePill(
                                        text = s.partyRejoinBtn,
                                        icon = Icons.Rounded.PlayArrow,
                                        backgroundColor = MintContainer,
                                        contentColor = OnMintContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // === ACTIVE ROOM LOBBY ===
            val isHost = activeRoom.hostUid == currentUser.uid
            val myParticipant = uiState.participants.firstOrNull { it.userId == currentUser.uid }
            val code = activeRoom.displayCode

            item {
                RoomCodeHeroCard(
                    code = code,
                    eventTitle = activeRoom.eventTitle,
                    isHost = isHost,
                    onCopy = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("SnapComel Room Code", code))
                        onFeedback(s.partyCodeCopied)
                    },
                    onShare = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, s.partyShareMessage(code))
                        }
                        context.startActivity(Intent.createChooser(intent, s.partyShareCode))
                    }
                )
            }

            // Host controls for shared layout / group / countdown
            if (isHost) {
                item {
                    StickerCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BoothLayout.entries.forEach { layout ->
                                    val selected = activeRoom.boothLayout == layout
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("party_layout_${layout.id}")
                                            .clickable {
                                                onUpdateSettings(
                                                    layout,
                                                    activeRoom.groupMode,
                                                    activeRoom.countdownSeconds.toInt(),
                                                    activeRoom.eventTitle
                                                )
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = s.layoutLabel(layout),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(3, 5, 10).forEach { sec ->
                                    val selected = activeRoom.countdownSeconds.toInt() == sec
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("party_timer_$sec")
                                            .clickable {
                                                onUpdateSettings(
                                                    activeRoom.boothLayout,
                                                    activeRoom.groupMode,
                                                    sec,
                                                    activeRoom.eventTitle
                                                )
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${sec}s",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            if (activeRoom.roomStatus != RoomStatus.WAITING) {
                                OutlinedButton(
                                    onClick = onPrepareNewRound,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("party_new_round_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.partyBackToLobbyStatus)
                                }
                            }

                            Button(
                                onClick = onStartTogether,
                                enabled = !uiState.isBusy,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .testTag("party_start_together_button")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = s.partyStartTogetherBtn,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }
                    }
                }
            } else {
                // Client waiting / Ready card
                item {
                    StickerCard(containerColor = LavenderContainer.copy(alpha = 0.72f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.HourglassTop,
                                    contentDescription = null,
                                    tint = Color(0xFF3E266B)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = s.partyWaitingForHost,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color(0xFF2B145C)
                                )
                            }
                            Text(
                                text = "${s.layoutLabel(activeRoom.boothLayout)} • ${s.groupLabel(activeRoom.groupMode)} • ${activeRoom.countdownSeconds}s",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            val isReady = myParticipant?.ready == true
                            Button(
                                onClick = onToggleReady,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isReady) MintContainer else MaterialTheme.colorScheme.primary,
                                    contentColor = if (isReady) OnMintContainer else Color.White
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("party_toggle_ready_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isReady) s.partyCancelReady else s.partyToggleReady,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }

            // Connected devices roster
            item {
                Text(
                    text = s.partyParticipantsTitle(uiState.participants.size),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(uiState.participants, key = { it.userId }) { member ->
                ParticipantRowCard(
                    participant = member,
                    isSelf = member.userId == currentUser.uid,
                    totalShots = activeRoom.shotCount.toInt()
                )
            }

            item {
                OutlinedButton(
                    onClick = onLeaveOrClose,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("party_leave_or_close_button")
                ) {
                    Text(
                        text = if (isHost) s.partyCloseRoomBtn else s.partyLeaveBtn,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun RoomCodeHeroCard(
    code: String,
    eventTitle: String,
    isHost: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val s = LocalAppStrings.current
    StickerCard(
        containerColor = Color(0xFFFFF8DC),
        borderColor = ButterAccent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Y2KBadgePill(
                text = if (isHost) "${s.partyHostBadge} • ${s.partyRoomCodeLabel}" else s.partyRoomCodeLabel,
                icon = if (isHost) Icons.Rounded.Star else Icons.Rounded.Key,
                backgroundColor = ButterAccent,
                contentColor = Color(0xFF3A1F0A)
            )
            Text(
                text = code,
                style = MaterialTheme.typography.displayLarge.copy(
                    letterSpacing = 10.sp,
                    fontSize = 42.sp
                ),
                color = Color(0xFF331830),
                modifier = Modifier.testTag("party_active_room_code")
            )
            if (eventTitle.isNotBlank()) {
                Text(
                    text = eventTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF5A3B2E)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCopy,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("party_copy_code_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.partyCopyCode)
                }
                Button(
                    onClick = onShare,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("party_share_code_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.partyShareCode)
                }
            }
        }
    }
}

@Composable
private fun ParticipantRowCard(
    participant: RoomParticipant,
    isSelf: Boolean,
    totalShots: Int
) {
    val s = LocalAppStrings.current
    val isHost = participant.participantRole == ParticipantRole.HOST
    val shotsDone = participant.shotsCompleted.toInt()
    val finished = shotsDone >= totalShots

    StickerCard(
        containerColor = if (isSelf) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isHost) ButterAccent else LavenderContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isHost) "👑" else participant.displayName.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF331830),
                        fontSize = if (isHost) 18.sp else 16.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = participant.displayName + if (isSelf) " • You" else "",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isHost) s.partyHostBadge else s.partyClientBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Y2KBadgePill(
                text = when {
                    finished -> "${s.partyDoneBadge} $shotsDone/$totalShots"
                    shotsDone > 0 -> "$shotsDone/$totalShots"
                    participant.ready -> s.partyReadyLabel
                    else -> s.partyWaitingLabel
                },
                icon = if (finished || participant.ready) Icons.Rounded.CheckCircle else Icons.Rounded.HourglassTop,
                backgroundColor = if (finished || participant.ready) MintContainer else PinkContainer,
                contentColor = if (finished || participant.ready) OnMintContainer else Color(0xFF331830)
            )
        }
    }
}
