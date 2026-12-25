package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.remote.ActiveRoomSyncState
import com.example.model.AsyncState
import com.example.model.GroupMode
import com.example.model.PoseMood
import com.example.model.PosePromptItem
import com.example.ui.components.ErrorBanner
import com.example.ui.components.PastelShimmerBox
import com.example.ui.components.StickerCard
import com.example.ui.components.Y2KBadgePill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ButterAccent
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.PinkPrimarySoft
import com.example.ui.viewmodel.BoothViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BoothScreen(
    viewModel: BoothViewModel,
    autoBoostGroupTimer: Boolean,
    roomSyncState: ActiveRoomSyncState? = null,
    syncStartTriggerKey: Long = 0L,
    onShotCapturedForRoom: (Int) -> Unit = {},
    onBack: () -> Unit,
    onSessionReadyForStudio: (List<Bitmap>) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    BackHandler(onBack = onBack)

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) permissionDeniedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(state.isSessionComplete) {
        if (state.isSessionComplete && state.capturedFrames.isNotEmpty() && !state.isCapturingSequence) {
            delay(550L)
            onSessionReadyForStudio(state.capturedFrames)
        }
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    fun triggerSingleShotOrBurst() {
        if (state.isCapturingSequence) return
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
            return
        }
        coroutineScope.launch {
            viewModel.clearSessionError()
            viewModel.setCapturingSequence(true)
            val isRetake = state.retakeSlotIndex != null
            val shotsRemaining = if (isRetake) 1 else (state.layout.shotCount - state.capturedFrames.size)

            repeat(shotsRemaining.coerceAtLeast(0)) { shotIdx ->
                for (sec in state.countdownSeconds downTo 1) {
                    viewModel.setActiveCountdown(sec)
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    delay(1000L)
                }
                viewModel.setActiveCountdown(null)
                viewModel.setFlashOverlay(true)
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)

                val captured = captureBitmapFromCameraX(
                    context = context,
                    imageCapture = imageCapture,
                    mirrorHorizontal = state.useFrontCamera,
                    cropHelper = viewModel.mediaRenderRepository::cropAndOrientBitmap
                )
                delay(180L)
                viewModel.setFlashOverlay(false)

                if (captured != null) {
                    viewModel.recordCapturedFrame(captured)
                    val newCount = (viewModel.uiState.value.capturedFrames.size)
                    onShotCapturedForRoom(newCount)
                } else {
                    viewModel.setSessionError(s.boothCaptureError)
                    return@launch
                }

                if (!isRetake && shotIdx < shotsRemaining - 1) {
                    delay(650L)
                }
            }
            viewModel.setCapturingSequence(false)
        }
    }

    // Auto-trigger synchronized countdown when Host launches a Party Room round
    LaunchedEffect(syncStartTriggerKey, hasCameraPermission) {
        if (syncStartTriggerKey > 0L && hasCameraPermission && !state.isCapturingSequence && state.capturedFrames.isEmpty()) {
            delay(450L)
            triggerSingleShotOrBurst()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1D1024))
    ) {
        if (hasCameraPermission) {
            CameraPreviewSurface(
                useFrontCamera = state.useFrontCamera,
                lifecycleOwner = lifecycleOwner,
                imageCapture = imageCapture,
                onError = { detail -> viewModel.setSessionError(s.boothCameraError(detail)) },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            PermissionPlaceholder(
                denied = permissionDeniedOnce,
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onBack = onBack,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Panduan Bingkai Ramai (Group Framing Brackets) untuk Squad / Party
        if (hasCameraPermission && (state.groupMode == GroupMode.SQUAD || state.groupMode == GroupMode.PARTY)) {
            GroupFramingGuideOverlay(
                isParty = state.groupMode == GroupMode.PARTY,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Lampu kilat skrin lembut (Ring Light Pastel Y2K)
        if (state.screenFlashEnabled && state.useFrontCamera && hasCameraPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = if (state.activeCountdown != null) 18.dp else 10.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFFEDF5).copy(alpha = 0.85f),
                                Color(0xFFF3ECFF).copy(alpha = 0.85f),
                                Color(0xFFFFF8DC).copy(alpha = 0.85f)
                            )
                        ),
                        shape = RoundedCornerShape(0.dp)
                    )
            )
        }

        AnimatedVisibility(
            visible = state.flashOverlayVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.92f))
            )
        }

        val activeCount = state.activeCountdown
        if (activeCount != null) {
            val scale by animateFloatAsState(
                targetValue = 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "countdown_scale"
            )
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = PinkPrimarySoft.copy(alpha = 0.82f),
                    border = BorderStroke(4.dp, Color.White),
                    modifier = Modifier
                        .size(142.dp)
                        .scale(scale)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = activeCount.toString(),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Bar atas telus
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.45f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("booth_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = s.backLabel,
                        tint = Color.White
                    )
                }
            }

            val retakeIdx = state.retakeSlotIndex
            val badgeText = if (retakeIdx != null) {
                s.boothRetakeBadge(retakeIdx + 1)
            } else {
                s.boothSlotProgress(
                    state.capturedFrames.size + if (state.capturedFrames.size < state.layout.shotCount) 1 else 0,
                    state.layout.shotCount
                )
            }
            Y2KBadgePill(
                text = "${state.groupMode.emoji} $badgeText",
                icon = null,
                backgroundColor = if (retakeIdx != null) ButterAccent else Color.White.copy(alpha = 0.92f),
                contentColor = Color(0xFF331830)
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = LavenderContainer.copy(alpha = 0.95f),
                border = BorderStroke(1.5.dp, Color.White),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("booth_pose_ai_button")
                    .clickable { viewModel.setPoseSheetVisible(true) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.cd_pose_ai),
                        tint = Color(0xFF4B2491),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = s.boothPoseButton,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF2B145C)
                    )
                }
            }
        }

        // Pil panduan pose AI atau panduan ramai
        val activePose = state.activePose
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 68.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (roomSyncState != null) {
                Y2KBadgePill(
                    text = s.partySyncBanner(
                        roomSyncState.roomCode,
                        roomSyncState.completedCount,
                        roomSyncState.totalParticipants
                    ),
                    icon = Icons.Rounded.Groups,
                    backgroundColor = ButterAccent.copy(alpha = 0.96f),
                    contentColor = Color(0xFF3A1F0A)
                )
            }
            if (activePose != null && hasCameraPermission) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.92f),
                    border = BorderStroke(1.5.dp, PinkPrimarySoft)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = activePose.badge, fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "${s.boothSlotPrefix} ${activePose.slotNumber}: ${activePose.title}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF331830)
                            )
                            Text(
                                text = activePose.tip,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF5D3D58)
                            )
                        }
                    }
                }
            } else if (hasCameraPermission && (state.groupMode == GroupMode.SQUAD || state.groupMode == GroupMode.PARTY)) {
                Y2KBadgePill(
                    text = if (state.groupMode == GroupMode.PARTY) s.groupFramingHintParty else s.groupFramingHintSquad,
                    icon = Icons.Rounded.Groups,
                    backgroundColor = MintContainer.copy(alpha = 0.92f),
                    contentColor = OnMintContainer
                )
            }
        }

        // Bahagian Kawalan Bawah
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF1D1024).copy(alpha = 0.72f),
                            Color(0xFF1D1024).copy(alpha = 0.94f)
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            state.sessionError?.let { err ->
                ErrorBanner(
                    message = err,
                    onRetry = { viewModel.clearSessionError() }
                )
            }

            // Pratonton Slot Tangkapan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (slotIdx in 0 until state.layout.shotCount) {
                    val bmp = state.capturedFrames.getOrNull(slotIdx)
                    val isRetaking = state.retakeSlotIndex == slotIdx
                    Box(
                        modifier = Modifier
                            .size(width = 62.dp, height = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(
                                width = if (isRetaking) 2.5.dp else 1.5.dp,
                                color = if (isRetaking) ButterAccent else Color.White.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .testTag("booth_slot_$slotIdx")
                            .clickable(enabled = bmp != null && !state.isCapturingSequence) {
                                if (isRetaking) viewModel.cancelRetake() else viewModel.startRetakeSlot(slotIdx)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "${s.boothSlotPrefix} ${slotIdx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(2.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = s.boothRetakeBadge(slotIdx + 1),
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "${slotIdx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }

            // Pemilih Timer pantas
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3, 5, 10).forEach { sec ->
                    val active = state.countdownSeconds == sec
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) PinkPrimarySoft else Color.White.copy(alpha = 0.18f),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable(enabled = !state.isCapturingSequence) {
                                viewModel.setCountdownSeconds(sec)
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${sec}s",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color(0xFF331830) else Color.White
                            )
                        }
                    }
                }
            }

            // Baris Butang Utama
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (state.screenFlashEnabled) ButterAccent else Color.White.copy(alpha = 0.22f)
                ) {
                    IconButton(
                        onClick = { viewModel.toggleScreenFlash() },
                        modifier = Modifier.testTag("booth_flash_toggle")
                    ) {
                        Icon(
                            imageVector = if (state.screenFlashEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = stringResource(R.string.cd_toggle_flash),
                            tint = if (state.screenFlashEnabled) Color(0xFF3A1F0A) else Color.White
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(5.dp, PinkPrimarySoft),
                    modifier = Modifier
                        .size(82.dp)
                        .testTag("booth_shutter_button")
                        .clickable(enabled = !state.isCapturingSequence) {
                            triggerSingleShotOrBurst()
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.isCapturingSequence) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = stringResource(R.string.cd_shutter),
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                if (state.capturedFrames.isNotEmpty() && !state.isCapturingSequence && state.retakeSlotIndex == null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiary
                    ) {
                        IconButton(
                            onClick = { onSessionReadyForStudio(state.capturedFrames) },
                            modifier = Modifier.testTag("booth_next_studio_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = s.boothNextStudio,
                                tint = Color.White
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f)
                    ) {
                        IconButton(
                            onClick = { viewModel.toggleCameraFacing() },
                            modifier = Modifier.testTag("booth_switch_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = stringResource(R.string.cd_switch_camera),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet: Jurulatih Pose Pintar AI (Sedar Saiz Kumpulan & Bahasa)
    if (state.showPoseSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.setPoseSheetVisible(false) },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = s.boothPoseSheetTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(onClick = { viewModel.setPoseSheetVisible(false) }) {
                        Icon(Icons.Rounded.Close, contentDescription = s.boothClose)
                    }
                }

                // Pilih saiz kumpulan terus dalam sheet AI
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GroupMode.entries.forEach { mode ->
                        val active = mode == state.groupMode
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.5.dp,
                                if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { viewModel.setGroupMode(mode, autoBoostTimer = autoBoostGroupTimer) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(mode.emoji, fontSize = 15.sp)
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(s.groupLabel(mode), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                Text(
                    text = s.boothPoseSheetBody(state.layout.shotCount, "${s.groupLabel(state.groupMode)} (${s.groupSub(state.groupMode)})"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PoseMood.entries.forEach { mood ->
                        val active = mood == state.selectedMood
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.5.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pose_mood_${mood.name}")
                                .clickable { viewModel.selectMood(mood) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = mood.emoji, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = s.moodLabel(mood),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { viewModel.generatePosePlan(s.language) },
                    enabled = state.poseState !is AsyncState.Loading,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("generate_pose_ai_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = s.boothPoseGenerate,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                when (val poseResult = state.poseState) {
                    is AsyncState.Idle -> Unit
                    is AsyncState.Loading -> {
                        PastelShimmerBox(
                            label = s.boothPoseLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                        )
                    }
                    is AsyncState.Error -> {
                        ErrorBanner(
                            message = poseResult.message,
                            onRetry = { viewModel.generatePosePlan(s.language) }
                        )
                    }
                    is AsyncState.Success -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(poseResult.data, key = { it.slotNumber }) { pose ->
                                PoseIdeaCard(pose, s.boothSlotPrefix)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupFramingGuideOverlay(
    isParty: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val marginX = if (isParty) size.width * 0.05f else size.width * 0.09f
        val topY = size.height * 0.16f
        val bottomY = size.height * 0.67f
        val bracketLen = 30.dp.toPx()
        val strokeW = 3.dp.toPx()
        val color = Color.White.copy(alpha = 0.68f)

        // Penjuru atas kiri
        drawLine(color, Offset(marginX, topY), Offset(marginX + bracketLen, topY), strokeW, StrokeCap.Round)
        drawLine(color, Offset(marginX, topY), Offset(marginX, topY + bracketLen), strokeW, StrokeCap.Round)
        // Penjuru atas kanan
        drawLine(color, Offset(size.width - marginX, topY), Offset(size.width - marginX - bracketLen, topY), strokeW, StrokeCap.Round)
        drawLine(color, Offset(size.width - marginX, topY), Offset(size.width - marginX, topY + bracketLen), strokeW, StrokeCap.Round)
        // Penjuru bawah kiri
        drawLine(color, Offset(marginX, bottomY), Offset(marginX + bracketLen, bottomY), strokeW, StrokeCap.Round)
        drawLine(color, Offset(marginX, bottomY), Offset(marginX, bottomY - bracketLen), strokeW, StrokeCap.Round)
        // Penjuru bawah kanan
        drawLine(color, Offset(size.width - marginX, bottomY), Offset(size.width - marginX - bracketLen, bottomY), strokeW, StrokeCap.Round)
        drawLine(color, Offset(size.width - marginX, bottomY), Offset(size.width - marginX, bottomY - bracketLen), strokeW, StrokeCap.Round)
    }
}

@Composable
private fun PoseIdeaCard(pose: PosePromptItem, slotPrefix: String) {
    StickerCard(
        containerColor = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(text = pose.badge, fontSize = 22.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$slotPrefix ${pose.slotNumber} • ${pose.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = pose.tip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CameraPreviewSurface(
    useFrontCamera: Boolean,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    imageCapture: ImageCapture,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(useFrontCamera, lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null

        future.addListener({
            try {
                val provider = future.get()
                boundProvider = provider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "No camera available")
            }
        }, executor)

        onDispose {
            boundProvider?.unbindAll()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

private suspend fun captureBitmapFromCameraX(
    context: android.content.Context,
    imageCapture: ImageCapture,
    mirrorHorizontal: Boolean,
    cropHelper: (Bitmap, Float, Boolean, Float) -> Bitmap
): Bitmap? = withContext(Dispatchers.IO) {
    val executor = ContextCompat.getMainExecutor(context)
    val proxy = suspendCancellableCoroutine<ImageProxy?> { cont ->
        imageCapture.takePicture(
            executor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    if (cont.isActive) cont.resume(image) else image.close()
                }

                override fun onError(exception: ImageCaptureException) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        )
    } ?: return@withContext null

    try {
        val raw = proxy.toBitmap()
        val rotation = proxy.imageInfo.rotationDegrees.toFloat()
        cropHelper(raw, rotation, mirrorHorizontal, 4f / 3f)
    } catch (_: Exception) {
        null
    } finally {
        proxy.close()
    }
}

@Composable
private fun PermissionPlaceholder(
    denied: Boolean,
    onRequestPermission: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.VideocamOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = s.permTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (denied) s.permDeniedTip else s.permBody,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = onRequestPermission,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("grant_camera_permission_button")
        ) {
            Text(text = s.permGrantBtn, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(text = s.backLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}
