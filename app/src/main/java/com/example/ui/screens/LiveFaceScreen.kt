package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.GeminiLiveConnectionState
import com.example.core.LiveTransportMode
import com.example.core.OrbMood
import com.example.core.resolveLiveTransportMode
import com.example.data.SettingsRepository
import com.example.device.AppLauncherHelper
import com.example.device.BluetoothPhoneStatus
import com.example.device.DetectedNotification
import com.example.device.InstalledAppInfo
import com.example.device.TimeLocationReferenceHelper
import com.example.ui.AndeeViewModel
import com.example.ui.components.GazeTarget
import com.example.ui.components.LiveCameraPreviewBox
import com.example.ui.components.LiveCyberEyesCanvas
import com.example.ui.components.LiveEyePaletteMode
import com.example.ui.components.normalizeTouchToGaze
import kotlinx.coroutines.delay
import kotlin.math.hypot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveFaceScreen(
    viewModel: AndeeViewModel,
    onRequestMicPermission: () -> Unit,
    onExit: () -> Unit,
    onOpenDashboard: () -> Unit = onExit,
    isLauncherRoot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val liveState by viewModel.geminiLiveState.collectAsStateWithLifecycle()
    val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val isNetworkOnline by viewModel.isNetworkOnline.collectAsStateWithLifecycle()
    val bluetoothPhoneStatus by viewModel.bluetoothPhoneStatus.collectAsStateWithLifecycle()
    val latestNotification by viewModel.latestNotification.collectAsStateWithLifecycle()
    val detectedNotifications by viewModel.detectedNotifications.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val learningState by viewModel.learningState.collectAsStateWithLifecycle()
    val effectiveLowRamMode by viewModel.effectiveLowRamMode.collectAsStateWithLifecycle()

    var showHud by rememberSaveable { mutableStateOf(true) }
    var showVoiceMenu by remember { mutableStateOf(false) }
    var showTextComposer by rememberSaveable { mutableStateOf(false) }
    var composerText by rememberSaveable { mutableStateOf("") }
    var showAllAppsDrawer by rememberSaveable { mutableStateOf(false) }
    var appSearchQuery by rememberSaveable { mutableStateOf("") }
    var showBtReplySheet by rememberSaveable { mutableStateOf(false) }
    var btReplyInput by rememberSaveable { mutableStateOf("") }
    var paletteMode by remember { mutableStateOf(LiveEyePaletteMode.SIGNATURE_VISOR) }
    var autoGazeEnabled by rememberSaveable { mutableStateOf(true) }
    var blinkTriggerNonce by remember { mutableIntStateOf(0) }
    var manualGazeTarget by remember { mutableStateOf<GazeTarget?>(null) }
    var lastTouchTimestampMs by remember { mutableLongStateOf(0L) }
    var isCameraExpandedFull by rememberSaveable { mutableStateOf(false) }
    var cameraErrorBanner by remember { mutableStateOf<String?>(null) }
    var clockTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            clockTickMs = System.currentTimeMillis()
        }
    }

    val currentTimeRef = remember(clockTickMs, settings.referenceTimeZoneId) {
        TimeLocationReferenceHelper.readCurrentTimeReference(settings.referenceTimeZoneId, clockTickMs)
    }

    val latestBtOrSystemNotif = remember(detectedNotifications, latestNotification) {
        detectedNotifications.firstOrNull { it.isFromBluetoothPhone && !it.isActedOn }
            ?: detectedNotifications.firstOrNull { it.isFromBluetoothPhone }
            ?: latestNotification
    }

    val pinnedPackageList = remember(settings.pinnedDockPackages) {
        settings.pinnedDockPackages
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    val dockApps = remember(installedApps, pinnedPackageList) {
        resolveDockShortcutApps(installedApps = installedApps, pinnedPackages = pinnedPackageList)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted) {
            cameraErrorBanner = null
            viewModel.setLiveCameraEnabled(true)
        } else {
            cameraErrorBanner = "Izin kamera ditolak. Aktifkan izin kamera agar A.S.U Live bisa melihat."
        }
    }

    fun toggleLiveCameraWithPermission() {
        if (liveState.isCameraEnabled) {
            cameraErrorBanner = null
            viewModel.setLiveCameraEnabled(false)
            isCameraExpandedFull = false
            return
        }
        val hasCamera = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCamera) {
            cameraErrorBanner = null
            viewModel.setLiveCameraEnabled(true)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val isSessionActive = liveState.connectionState == GeminiLiveConnectionState.CONNECTING ||
        liveState.connectionState == GeminiLiveConnectionState.LIVE_LISTENING ||
        liveState.connectionState == GeminiLiveConnectionState.THINKING_TOOL ||
        liveState.connectionState == GeminiLiveConnectionState.LIVE_SPEAKING

    val effectiveTransport = if (isSessionActive) {
        liveState.transportMode
    } else {
        resolveLiveTransportMode(settings, isNetworkOnline)
    }

    val isLiveSpeaking = liveState.connectionState == GeminiLiveConnectionState.LIVE_SPEAKING
    val isLiveListening = liveState.connectionState == GeminiLiveConnectionState.LIVE_LISTENING && !liveState.isMuted
    val isLiveBusyThinking = liveState.connectionState == GeminiLiveConnectionState.CONNECTING ||
        liveState.connectionState == GeminiLiveConnectionState.THINKING_TOOL

    val effectiveMood = when {
        settings.sleepModeEnabled -> OrbMood.SLEEPY
        liveState.connectionState == GeminiLiveConnectionState.ERROR -> OrbMood.ERROR
        isLiveSpeaking -> OrbMood.SPEAKING
        isLiveBusyThinking -> OrbMood.THINKING
        isLiveListening -> OrbMood.LISTENING
        else -> OrbMood.IDLE
    }

    val effectiveVoiceRms = when {
        isLiveSpeaking -> liveState.speakerRms
        isLiveListening -> liveState.micRms
        else -> 0f
    }

    DisposableEffect(activity, view) {
        val window = activity?.window
        val previousOrientation = activity?.requestedOrientation
            ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

        if (activity != null) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            viewModel.setLiveCameraEnabled(false)
            viewModel.stopGeminiLiveSession()
            if (activity != null && !isLauncherRoot) {
                activity.requestedOrientation = previousOrientation
            }
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Auto-start Live session when mic is granted & awake
    LaunchedEffect(permissionStatus.microphoneGranted, settings.sleepModeEnabled) {
        val hasMic = permissionStatus.microphoneGranted || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic && !settings.sleepModeEnabled && !isSessionActive) {
            viewModel.startGeminiLiveSession(onRequestMicPermission)
        }
    }

    BackHandler {
        when {
            showAllAppsDrawer -> showAllAppsDrawer = false
            showBtReplySheet -> showBtReplySheet = false
            showTextComposer -> showTextComposer = false
            !isLauncherRoot -> onExit()
        }
    }

    LaunchedEffect(lastTouchTimestampMs) {
        if (lastTouchTimestampMs > 0L && manualGazeTarget != null) {
            delay(2400L)
            manualGazeTarget = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("live_face_root")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    val hudHiddenAtDown = !showHud
                    var movedFar = false

                    fun updateGazeFromPosition(posX: Float, posY: Float) {
                        manualGazeTarget = normalizeTouchToGaze(
                            posX = posX,
                            posY = posY,
                            width = size.width.toFloat(),
                            height = size.height.toFloat()
                        )
                        lastTouchTimestampMs = System.currentTimeMillis()
                    }

                    updateGazeFromPosition(startPos.x, startPos.y)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!change.pressed) {
                            if (!movedFar && !change.isConsumed) {
                                blinkTriggerNonce++
                                if (hudHiddenAtDown && !showHud) {
                                    showHud = true
                                }
                            }
                            lastTouchTimestampMs = System.currentTimeMillis()
                            break
                        }
                        val pos = change.position
                        if (hypot(pos.x - startPos.x, pos.y - startPos.y) > 16f) {
                            movedFar = true
                        }
                        updateGazeFromPosition(pos.x, pos.y)
                    }
                }
            }
    ) {
        // 1. Fullscreen Visor Eyes (default) OR Expanded Live Camera
        if (liveState.isCameraEnabled && isCameraExpandedFull) {
            LiveCameraPreviewBox(
                useFrontCamera = liveState.useFrontCamera,
                onFrameJpeg = { jpeg ->
                    cameraErrorBanner = null
                    viewModel.updateLiveCameraFrame(jpeg)
                },
                onCameraError = { msg -> cameraErrorBanner = msg },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("live_camera_fullscreen")
            )
        } else {
            LiveCyberEyesCanvas(
                character = settings.character,
                mood = effectiveMood,
                isListening = isLiveListening,
                isSpeaking = isLiveSpeaking,
                voiceRms = effectiveVoiceRms,
                manualGazeTarget = manualGazeTarget,
                paletteMode = paletteMode,
                autoGazeEnabled = autoGazeEnabled,
                isDemoSpeaking = false,
                blinkTriggerNonce = blinkTriggerNonce,
                isLowRamMode = effectiveLowRamMode,
                isAnimationsPaused = showAllAppsDrawer || showBtReplySheet,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("live_cyber_eyes_canvas")
            )
        }

        // 2. Minimal Corner Restore Button when HUD is hidden
        if (!showHud) {
            if (liveState.isCameraEnabled) {
                LiveBottomMiniAimWindow(
                    isCameraExpandedFull = isCameraExpandedFull,
                    useFrontCamera = liveState.useFrontCamera,
                    hasCameraFrame = liveState.hasCameraFrame,
                    showControls = false,
                    character = settings.character,
                    mood = effectiveMood,
                    isListening = isLiveListening,
                    isSpeaking = isLiveSpeaking,
                    voiceRms = effectiveVoiceRms,
                    manualGazeTarget = manualGazeTarget,
                    paletteMode = paletteMode,
                    autoGazeEnabled = autoGazeEnabled,
                    blinkTriggerNonce = blinkTriggerNonce,
                    isLowRamMode = effectiveLowRamMode,
                    onFrameJpeg = { jpeg ->
                        cameraErrorBanner = null
                        viewModel.updateLiveCameraFrame(jpeg)
                    },
                    onCameraError = { msg -> cameraErrorBanner = msg },
                    onFlipCamera = { viewModel.toggleLiveCameraFacing() },
                    onAnalyzeNow = { viewModel.analyzeLiveCameraNow() },
                    onSwapLayout = { isCameraExpandedFull = !isCameraExpandedFull },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(start = 16.dp, bottom = 10.dp)
                )
            }
            IconButton(
                onClick = { showHud = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(12.dp)
                    .size(48.dp)
                    .testTag("btn_live_show_hud")
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.live_face_toggle_hud_desc),
                    tint = Color.White.copy(alpha = 0.34f)
                )
            }
        }

        // 3. Fullscreen Head Unit Launcher HUD + Cockpit Widgets + App Dock
        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                val availableWidth = maxWidth
                val availableHeight = maxHeight
                val isWideCockpit = availableWidth >= 640.dp && availableHeight >= 320.dp

                // Top Status Bar
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Agent + Transport + Phase badge
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xCC0B0E17),
                            modifier = Modifier.border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                val dotColor = when {
                                    liveState.connectionState == GeminiLiveConnectionState.ERROR -> Color(0xFFEF4444)
                                    isLiveListening -> Color(0xFFFB7185)
                                    isLiveSpeaking -> Color(0xFFA855F7)
                                    isLiveBusyThinking -> Color(0xFFFBBF24)
                                    effectiveTransport == LiveTransportMode.OFFLINE_AUTONOMOUS -> Color(0xFF38BDF8)
                                    isSessionActive -> Color(0xFF00E5FF)
                                    else -> Color(0xFF64748B)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                val agentTitle = settings.agentCallName.ifBlank { "A.S.U" }
                                val transportLabel = when (effectiveTransport) {
                                    LiveTransportMode.GEMINI_CLOUD -> "Gemini Live"
                                    LiveTransportMode.CUSTOM_WEBSOCKET -> "Custom WS"
                                    LiveTransportMode.CUSTOM_HTTP_VOICE -> "Local/HTTP LLM"
                                    LiveTransportMode.OFFLINE_AUTONOMOUS -> "Offline Otonom"
                                }
                                val camTag = if (liveState.isCameraEnabled) " • Cam" else ""
                                val phaseLabel = when {
                                    settings.sleepModeEnabled -> "Tidur"
                                    liveState.connectionState == GeminiLiveConnectionState.CONNECTING -> "Menghubungkan..."
                                    liveState.connectionState == GeminiLiveConnectionState.THINKING_TOOL ->
                                        liveState.activeToolLabel ?: "Memproses aksi"
                                    liveState.connectionState == GeminiLiveConnectionState.LIVE_SPEAKING -> "Berbicara"
                                    liveState.connectionState == GeminiLiveConnectionState.LIVE_LISTENING && liveState.isMuted ->
                                        "Mic Bisukan"
                                    liveState.connectionState == GeminiLiveConnectionState.LIVE_LISTENING -> "Mendengarkan"
                                    liveState.connectionState == GeminiLiveConnectionState.ERROR -> "Perlu Izin / Ulang"
                                    else -> "Siap"
                                }
                                Text(
                                    text = "$agentTitle • $transportLabel$camTag • $phaseLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Time + BT status pill
                        if (availableWidth >= 520.dp) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xCC0B0E17),
                                modifier = Modifier
                                    .border(
                                        1.dp,
                                        if (bluetoothPhoneStatus.isPhoneConnected) Color(0xFF38BDF8).copy(alpha = 0.45f)
                                        else Color.White.copy(alpha = 0.12f),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .clickable { viewModel.refreshBluetoothPhoneStatus() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = currentTimeRef.formattedTime,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Icon(
                                        imageVector = if (bluetoothPhoneStatus.isPhoneConnected) {
                                            Icons.Filled.BluetoothConnected
                                        } else {
                                            Icons.Filled.BluetoothDisabled
                                        },
                                        contentDescription = "Status Bluetooth HP",
                                        tint = if (bluetoothPhoneStatus.isPhoneConnected) {
                                            Color(0xFF38BDF8)
                                        } else {
                                            Color.White.copy(alpha = 0.45f)
                                        },
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = bluetoothPhoneStatus.connectedPhoneName ?: "BT Siaga",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Top-right HUD controls
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Native Voice Picker
                        Box {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xCC0B0E17),
                                modifier = Modifier
                                    .height(48.dp)
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { showVoiceMenu = true }
                                    .testTag("btn_live_voice")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RecordVoiceOver,
                                        contentDescription = stringResource(R.string.live_face_voice_picker_desc),
                                        tint = Color(0xFFA855F7),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = settings.geminiLiveVoiceName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showVoiceMenu,
                                onDismissRequest = { showVoiceMenu = false }
                            ) {
                                SettingsRepository.supportedGeminiLiveVoices.forEach { (voiceId, label) ->
                                    val selected = settings.geminiLiveVoiceName.equals(voiceId, ignoreCase = true)
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            showVoiceMenu = false
                                            viewModel.setGeminiLiveVoice(voiceId)
                                        }
                                    )
                                }
                            }
                        }

                        // Palette toggle
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xCC0B0E17),
                            modifier = Modifier
                                .height(48.dp)
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    paletteMode = if (paletteMode == LiveEyePaletteMode.SIGNATURE_VISOR) {
                                        LiveEyePaletteMode.CHARACTER_THEME
                                    } else {
                                        LiveEyePaletteMode.SIGNATURE_VISOR
                                    }
                                }
                                .testTag("btn_live_palette")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = stringResource(R.string.live_face_palette_desc),
                                    tint = if (paletteMode == LiveEyePaletteMode.SIGNATURE_VISOR) {
                                        Color(0xFF00E5FF)
                                    } else {
                                        settings.character.primaryColor
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (paletteMode == LiveEyePaletteMode.SIGNATURE_VISOR) {
                                        stringResource(R.string.live_face_palette_visor)
                                    } else {
                                        stringResource(R.string.live_face_palette_character)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }

                        // Auto-gaze toggle
                        IconButton(
                            onClick = { autoGazeEnabled = !autoGazeEnabled },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Color(0xCC0B0E17),
                                contentColor = if (autoGazeEnabled) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                .testTag("btn_live_autogaze")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RemoveRedEye,
                                contentDescription = stringResource(R.string.live_face_autogaze_desc)
                            )
                        }

                        // Hide HUD
                        IconButton(
                            onClick = {
                                showHud = false
                                showVoiceMenu = false
                                showTextComposer = false
                            },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Color(0xCC0B0E17),
                                contentColor = Color.White.copy(alpha = 0.88f)
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                .testTag("btn_live_toggle_hud")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = stringResource(R.string.live_face_toggle_hud_desc)
                            )
                        }

                        // Open Dashboard & Settings
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xCC0B0E17),
                            modifier = Modifier
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenDashboard)
                                .testTag("btn_open_dashboard")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Dashboard,
                                    contentDescription = stringResource(R.string.live_open_dashboard_desc),
                                    tint = Color(0xFF00E5FF),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Dashboard",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.94f)
                                )
                            }
                        }

                        if (!isLauncherRoot) {
                            IconButton(
                                onClick = onExit,
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = Color(0xCC0B0E17),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                    .testTag("btn_exit_live_face")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FullscreenExit,
                                    contentDescription = stringResource(R.string.live_face_exit_desc)
                                )
                            }
                        }
                    }
                }

                // Side Cockpit Widgets on Wide Head Units (keeps center eyes unobstructed!)
                if (isWideCockpit && !isCameraExpandedFull) {
                    BtPhoneNotificationCockpitCard(
                        btStatus = bluetoothPhoneStatus,
                        notification = latestBtOrSystemNotif,
                        onReadAloud = { viewModel.readLatestBtNotificationAloud() },
                        onOpenReply = { showBtReplySheet = true },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(bottom = 52.dp)
                            .width(208.dp)
                    )

                    CarQuickActionsCockpitCard(
                        isRecordingSkill = learningState.isRecording,
                        recordedStepsCount = learningState.steps.size,
                        onOpenMaps = {
                            val res = viewModel.launchTargetApp("maps")
                            if (!res.launched) {
                                val navIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                AppLauncherHelper.tryStartActivity(context, navIntent)
                            }
                        },
                        onOpenMusic = {
                            val res = viewModel.launchTargetApp("musik")
                            if (!res.launched) {
                                viewModel.launchTargetApp("youtube")
                            }
                        },
                        onOpenDialer = {
                            val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            AppLauncherHelper.tryStartActivity(context, dialIntent)
                        },
                        onToggleRecordSkill = {
                            if (learningState.isRecording) {
                                viewModel.finishSkillLearning()
                            } else {
                                viewModel.startSkillLearningFromCockpit(onPermissionMissing = onOpenDashboard)
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(bottom = 52.dp)
                            .width(196.dp)
                    )
                }

                // Bottom Area: Caption + Optional Composer + Car App & Voice Dock
                @Composable
                fun BottomDockSection(dockModifier: Modifier, dockHorizontalAlignment: Alignment.Horizontal) {
                    Column(
                        modifier = dockModifier.navigationBarsPadding(),
                        horizontalAlignment = dockHorizontalAlignment,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val captionText = when {
                            learningState.isRecording ->
                                "Merekam Skill (${learningState.steps.size} langkah) — lakukan aksi di app lalu ketuk Simpan"
                            !cameraErrorBanner.isNullOrBlank() -> cameraErrorBanner.orEmpty()
                            !liveState.errorMessage.isNullOrBlank() -> liveState.errorMessage.orEmpty()
                            liveState.assistantTranscript.isNotBlank() && isLiveSpeaking ->
                                liveState.assistantTranscript
                            liveState.userTranscript.isNotBlank() && isLiveListening ->
                                "\"${liveState.userTranscript}\""
                            liveState.assistantTranscript.isNotBlank() -> liveState.assistantTranscript
                            liveState.userTranscript.isNotBlank() -> "\"${liveState.userTranscript}\""
                            isSessionActive ->
                                liveState.statusMessage.ifBlank { stringResource(R.string.live_face_hint_active) }
                            else -> stringResource(R.string.live_face_hint_idle)
                        }
                        val captionColor = when {
                            learningState.isRecording -> Color(0xFFFBBF24)
                            !cameraErrorBanner.isNullOrBlank() || !liveState.errorMessage.isNullOrBlank() -> Color(0xFFFB7185)
                            isLiveListening && liveState.userTranscript.isNotBlank() -> Color(0xFF00E5FF)
                            else -> Color.White.copy(alpha = 0.9f)
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xBA0B0E17),
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
                        ) {
                            Text(
                                text = captionText,
                                style = MaterialTheme.typography.bodySmall,
                                color = captionColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }

                        AnimatedVisibility(visible = showTextComposer) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = Color(0xE60B0E17),
                                modifier = Modifier
                                    .widthIn(max = 620.dp)
                                    .fillMaxWidth()
                                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = composerText,
                                        onValueChange = { composerText = it },
                                        placeholder = {
                                            Text(
                                                "Ketik ke ${settings.agentCallName.ifBlank { "A.S.U" }}...",
                                                color = Color.White.copy(alpha = 0.45f)
                                            )
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(20.dp),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                        keyboardActions = KeyboardActions(
                                            onSend = {
                                                if (composerText.isNotBlank()) {
                                                    viewModel.sendGeminiLiveText(composerText)
                                                    composerText = ""
                                                    showTextComposer = false
                                                }
                                            }
                                        ),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = Color(0xFF00E5FF),
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("live_text_input")
                                    )
                                    FilledIconButton(
                                        onClick = {
                                            if (composerText.isNotBlank()) {
                                                viewModel.sendGeminiLiveText(composerText)
                                                composerText = ""
                                                showTextComposer = false
                                            }
                                        },
                                        enabled = composerText.isNotBlank(),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("btn_live_send_text")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = stringResource(R.string.live_face_send_text_desc)
                                        )
                                    }
                                    IconButton(
                                        onClick = { showTextComposer = false },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = stringResource(R.string.live_face_close_text_desc),
                                            tint = Color.White.copy(alpha = 0.75f)
                                        )
                                    }
                                }
                            }
                        }

                        // Head Unit Launcher Dock Row
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Pinned / Quick Car Apps (hidden gracefully on super-narrow test viewports if desired, or shown cleanly)
                            dockApps.forEachIndexed { idx, appInfo ->
                                DockAppShortcutButton(
                                    app = appInfo,
                                    onClick = { viewModel.launchTargetApp(appInfo.packageName) },
                                    modifier = Modifier.testTag("btn_dock_app_$idx")
                                )
                            }

                            IconButton(
                                onClick = { showTextComposer = !showTextComposer },
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = Color(0xCC0B0E17),
                                    contentColor = if (showTextComposer) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.85f)
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                    .testTag("btn_live_keyboard")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Keyboard,
                                    contentDescription = "Ketik pesan ke A.S.U Live"
                                )
                            }

                            IconButton(
                                onClick = { toggleLiveCameraWithPermission() },
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = if (liveState.isCameraEnabled) {
                                        Color(0xCC06283D)
                                    } else {
                                        Color(0xCC0B0E17)
                                    },
                                    contentColor = if (liveState.isCameraEnabled) {
                                        Color(0xFF00E5FF)
                                    } else {
                                        Color.White.copy(alpha = 0.85f)
                                    }
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .border(
                                        width = 1.dp,
                                        color = if (liveState.isCameraEnabled) {
                                            Color(0xFF00E5FF).copy(alpha = 0.7f)
                                        } else {
                                            Color.White.copy(alpha = 0.14f)
                                        },
                                        shape = CircleShape
                                    )
                                    .testTag("btn_live_camera")
                            ) {
                                Icon(
                                    imageVector = if (liveState.isCameraEnabled) {
                                        Icons.Filled.Videocam
                                    } else {
                                        Icons.Filled.VideocamOff
                                    },
                                    contentDescription = if (liveState.isCameraEnabled) {
                                        stringResource(R.string.live_face_camera_on_desc)
                                    } else {
                                        stringResource(R.string.live_face_camera_off_desc)
                                    }
                                )
                            }

                            val micBrush = if (isSessionActive) {
                                Brush.horizontalGradient(listOf(Color(0xFFFB7185), Color(0xFFE11D48)))
                            } else {
                                Brush.horizontalGradient(listOf(Color(0xFFA855F7), Color(0xFF00E5FF)))
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(micBrush)
                                    .clickable {
                                        when {
                                            settings.sleepModeEnabled -> {
                                                viewModel.setSleepModeEnabled(false)
                                                viewModel.startGeminiLiveSession(onRequestMicPermission)
                                            }
                                            isSessionActive -> viewModel.stopGeminiLiveSession()
                                            else -> viewModel.startGeminiLiveSession(onRequestMicPermission)
                                        }
                                    }
                                    .testTag("btn_live_mic")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            liveState.connectionState == GeminiLiveConnectionState.CONNECTING -> Icons.Filled.GraphicEq
                                            isSessionActive -> Icons.Filled.Stop
                                            else -> Icons.Filled.Mic
                                        },
                                        contentDescription = stringResource(R.string.live_face_primary_action_desc),
                                        tint = Color.Black,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = when {
                                            settings.sleepModeEnabled -> "Bangunkan"
                                            liveState.connectionState == GeminiLiveConnectionState.CONNECTING -> "Menghubungkan..."
                                            isSessionActive -> "Hentikan Live"
                                            else -> "Mulai Live"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                            }

                            IconButton(
                                onClick = { viewModel.toggleGeminiLiveMute() },
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = if (liveState.isMuted) {
                                        Color(0xFF7F1D1D).copy(alpha = 0.85f)
                                    } else {
                                        Color(0xCC0B0E17)
                                    },
                                    contentColor = if (liveState.isMuted) Color(0xFFFCA5A5) else Color(0xFF00E5FF)
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                    .testTag("btn_live_mute")
                            ) {
                                Icon(
                                    imageVector = if (liveState.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                    contentDescription = if (liveState.isMuted) {
                                        stringResource(R.string.live_face_unmute_desc)
                                    } else {
                                        stringResource(R.string.live_face_mute_desc)
                                    }
                                )
                            }

                            // All-Apps Drawer trigger
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xCC0B0E17),
                                modifier = Modifier
                                    .height(52.dp)
                                    .minimumInteractiveComponentSize()
                                    .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        viewModel.refreshInstalledApps()
                                        showAllAppsDrawer = true
                                    }
                                    .testTag("btn_open_all_apps")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Apps,
                                        contentDescription = "Buka Semua Aplikasi",
                                        tint = Color(0xFFA855F7),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Aplikasi",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                if (!liveState.isCameraEnabled) {
                    BottomDockSection(
                        dockModifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter),
                        dockHorizontalAlignment = Alignment.CenterHorizontally
                    )
                } else {
                    val miniWindowWidth = if (availableWidth < 700.dp) 156.dp else 184.dp
                    val miniPreviewHeight = if (availableWidth < 700.dp) 82.dp else 98.dp
                    if (availableWidth >= 540.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            LiveBottomMiniAimWindow(
                                isCameraExpandedFull = isCameraExpandedFull,
                                useFrontCamera = liveState.useFrontCamera,
                                hasCameraFrame = liveState.hasCameraFrame,
                                showControls = true,
                                character = settings.character,
                                mood = effectiveMood,
                                isListening = isLiveListening,
                                isSpeaking = isLiveSpeaking,
                                voiceRms = effectiveVoiceRms,
                                manualGazeTarget = manualGazeTarget,
                                paletteMode = paletteMode,
                                autoGazeEnabled = autoGazeEnabled,
                                blinkTriggerNonce = blinkTriggerNonce,
                                isLowRamMode = effectiveLowRamMode,
                                onFrameJpeg = { jpeg ->
                                    cameraErrorBanner = null
                                    viewModel.updateLiveCameraFrame(jpeg)
                                },
                                onCameraError = { msg -> cameraErrorBanner = msg },
                                onFlipCamera = { viewModel.toggleLiveCameraFacing() },
                                onAnalyzeNow = { viewModel.analyzeLiveCameraNow() },
                                onSwapLayout = { isCameraExpandedFull = !isCameraExpandedFull },
                                windowWidth = miniWindowWidth,
                                previewHeight = miniPreviewHeight
                            )
                            BottomDockSection(
                                dockModifier = Modifier.weight(1f),
                                dockHorizontalAlignment = Alignment.CenterHorizontally
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            LiveBottomMiniAimWindow(
                                isCameraExpandedFull = isCameraExpandedFull,
                                useFrontCamera = liveState.useFrontCamera,
                                hasCameraFrame = liveState.hasCameraFrame,
                                showControls = true,
                                character = settings.character,
                                mood = effectiveMood,
                                isListening = isLiveListening,
                                isSpeaking = isLiveSpeaking,
                                voiceRms = effectiveVoiceRms,
                                manualGazeTarget = manualGazeTarget,
                                paletteMode = paletteMode,
                                autoGazeEnabled = autoGazeEnabled,
                                blinkTriggerNonce = blinkTriggerNonce,
                                isLowRamMode = effectiveLowRamMode,
                                onFrameJpeg = { jpeg ->
                                    cameraErrorBanner = null
                                    viewModel.updateLiveCameraFrame(jpeg)
                                },
                                onCameraError = { msg -> cameraErrorBanner = msg },
                                onFlipCamera = { viewModel.toggleLiveCameraFacing() },
                                onAnalyzeNow = { viewModel.analyzeLiveCameraNow() },
                                onSwapLayout = { isCameraExpandedFull = !isCameraExpandedFull },
                                windowWidth = miniWindowWidth,
                                previewHeight = miniPreviewHeight,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            BottomDockSection(
                                dockModifier = Modifier.fillMaxWidth(),
                                dockHorizontalAlignment = Alignment.CenterHorizontally
                            )
                        }
                    }
                }
            }
        }

        // 4. All-Apps Launcher Drawer Overlay
        AnimatedVisibility(
            visible = showAllAppsDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            AllAppsDrawerOverlay(
                installedApps = installedApps,
                pinnedPackages = pinnedPackageList,
                searchQuery = appSearchQuery,
                onSearchChange = { appSearchQuery = it },
                onLaunchApp = { app ->
                    showAllAppsDrawer = false
                    viewModel.launchTargetApp(app.packageName)
                },
                onTogglePin = { pkg ->
                    val updated = if (pinnedPackageList.contains(pkg)) {
                        pinnedPackageList.filterNot { it == pkg }
                    } else {
                        (pinnedPackageList + pkg).takeLast(4)
                    }
                    viewModel.setPinnedDockPackages(updated.joinToString(","))
                },
                onClose = { showAllAppsDrawer = false }
            )
        }

        // 5. Hands-Free Quick Reply Modal for Bluetooth Phone Notification
        AnimatedVisibility(
            visible = showBtReplySheet,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            BtQuickReplyOverlay(
                targetNotification = latestBtOrSystemNotif,
                replyInput = btReplyInput,
                onReplyInputChange = { btReplyInput = it },
                onSendReply = { msg ->
                    viewModel.replyLatestBtNotification(msg)
                    btReplyInput = ""
                    showBtReplySheet = false
                },
                onDismiss = { showBtReplySheet = false }
            )
        }
    }
}

@Composable
private fun BtPhoneNotificationCockpitCard(
    btStatus: BluetoothPhoneStatus,
    notification: DetectedNotification?,
    onReadAloud: () -> Unit,
    onOpenReply: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xCC0B0E17),
        modifier = modifier
            .border(
                1.dp,
                if (btStatus.isPhoneConnected || notification?.isFromBluetoothPhone == true) {
                    Color(0xFF38BDF8).copy(alpha = 0.45f)
                } else {
                    Color.White.copy(alpha = 0.14f)
                },
                RoundedCornerShape(18.dp)
            )
            .testTag("cockpit_bt_notif_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.BluetoothConnected,
                    contentDescription = "Notif HP Bluetooth",
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = btStatus.connectedPhoneName ?: "Notif HP Bluetooth",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val previewTitle = when {
                !btStatus.activeCallInfo.isNullOrBlank() -> btStatus.activeCallInfo.orEmpty()
                notification != null -> "${notification.title} (${notification.appName})"
                else -> "Siaga membaca notif"
            }
            val previewBody = when {
                notification != null -> (notification.geminiSummary ?: notification.text.ifBlank { notification.subText })
                btStatus.isPhoneConnected -> "Pesan masuk dari HP akan dibacakan otomatis."
                else -> "Hubungkan HP via Bluetooth atau aktifkan Notification Listener."
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = previewTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF38BDF8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = previewBody.ifBlank { "Ketuk Bacakan untuk mendengar pesan terbaru." },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E293B),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onReadAloud)
                        .testTag("btn_bt_read_notif")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VolumeUp,
                            contentDescription = "Bacakan notifikasi HP",
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Baca",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E293B),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenReply)
                        .testTag("btn_bt_reply_notif")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Reply,
                            contentDescription = "Balas notifikasi HP",
                            tint = Color(0xFFA855F7),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Balas",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CarQuickActionsCockpitCard(
    isRecordingSkill: Boolean,
    recordedStepsCount: Int,
    onOpenMaps: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenDialer: () -> Unit,
    onToggleRecordSkill: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xCC0B0E17),
        modifier = modifier
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .testTag("cockpit_car_actions_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Aksi Mobil",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.9f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CockpitActionTile(
                    icon = Icons.Filled.Navigation,
                    label = "Maps",
                    tint = Color(0xFF34D399),
                    onClick = onOpenMaps,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_live_nav_maps")
                )
                CockpitActionTile(
                    icon = Icons.Filled.MusicNote,
                    label = "Musik",
                    tint = Color(0xFF60A5FA),
                    onClick = onOpenMusic,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_live_music")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CockpitActionTile(
                    icon = Icons.Filled.Call,
                    label = "Telepon",
                    tint = Color(0xFFC084FC),
                    onClick = onOpenDialer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_live_phone_dialer")
                )
                CockpitActionTile(
                    icon = if (isRecordingSkill) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                    label = if (isRecordingSkill) "Simpan ($recordedStepsCount)" else "Skill",
                    tint = if (isRecordingSkill) Color(0xFFFB7185) else Color(0xFFFBBF24),
                    highlighted = isRecordingSkill,
                    onClick = onToggleRecordSkill,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_live_record_skill")
                )
            }
        }
    }
}

@Composable
private fun CockpitActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) Color(0x55EF4444) else Color(0xFF1E293B),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DockAppShortcutButton(
    app: InstalledAppInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconBitmap = rememberAppIconBitmap(app.packageName, iconSizeDp = 28.dp)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xCC0B0E17),
        modifier = modifier
            .size(48.dp)
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = "Buka ${app.label}",
                    modifier = Modifier.size(28.dp)
                )
            } else {
                Text(
                    text = app.label.take(2).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun AllAppsDrawerOverlay(
    installedApps: List<InstalledAppInfo>,
    pinnedPackages: List<String>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onTogglePin: (String) -> Unit,
    onClose: () -> Unit
) {
    val filteredApps = remember(installedApps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) installedApps
        else installedApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE605070D))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(16.dp)
            .testTag("all_apps_drawer")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Cari aplikasi terpasang...", color = Color.White.copy(alpha = 0.5f)) },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = Color(0xFF00E5FF))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF00E5FF),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_all_apps_search")
                )
                IconButton(
                    onClick = onClose,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color(0xFF1E293B),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_close_all_apps")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup daftar aplikasi")
                }
            }

            if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tidak ada aplikasi yang cocok.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isPinned = pinnedPackages.contains(app.packageName)
                        val iconBmp = rememberAppIconBitmap(app.packageName, iconSizeDp = 36.dp)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF111827),
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (isPinned) Color(0xFF00E5FF).copy(alpha = 0.45f)
                                    else Color.White.copy(alpha = 0.1f),
                                    RoundedCornerShape(16.dp)
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onLaunchApp(app) }
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (iconBmp != null) {
                                        Image(
                                            bitmap = iconBmp,
                                            contentDescription = app.label,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .align(Alignment.Center)
                                        )
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFF1E293B),
                                            modifier = Modifier
                                                .size(36.dp)
                                                .align(Alignment.Center)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = app.label.take(2).uppercase(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { onTogglePin(app.packageName) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = if (isPinned) "Lepas dari Dock" else "Sematkan ke Dock",
                                            tint = if (isPinned) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.45f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BtQuickReplyOverlay(
    targetNotification: DetectedNotification?,
    replyInput: String,
    onReplyInputChange: (String) -> Unit,
    onSendReply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val quickPresets = listOf(
        "Lagi menyetir, nanti aku kabari lagi ya.",
        "Oke siap, terima kasih.",
        "Sebentar ya, masih di jalan."
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD905070D))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF0F172A),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = targetNotification?.let { "Balas ${it.title} (${it.appName})" }
                            ?: "Balas Notifikasi HP Bluetooth",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = Color.White)
                    }
                }

                quickPresets.forEach { preset ->
                    OutlinedButton(
                        onClick = { onSendReply(preset) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF38BDF8))
                    ) {
                        Text(preset, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = replyInput,
                        onValueChange = onReplyInputChange,
                        placeholder = { Text("Tulis balasan khusus...", color = Color.White.copy(alpha = 0.5f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { if (replyInput.isNotBlank()) onSendReply(replyInput) },
                        enabled = replyInput.isNotBlank(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Kirim")
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberAppIconBitmap(packageName: String, iconSizeDp: Dp): ImageBitmap? {
    val context = LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val px = with(density) { iconSizeDp.roundToPx().coerceIn(24, 96) }
    return remember(packageName, px) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toBitmap(width = px, height = px).asImageBitmap()
        }.getOrNull()
    }
}

internal fun resolveDockShortcutApps(
    installedApps: List<InstalledAppInfo>,
    pinnedPackages: List<String>
): List<InstalledAppInfo> {
    if (installedApps.isEmpty()) return emptyList()
    val byPkg = installedApps.associateBy { it.packageName }
    val selected = mutableListOf<InstalledAppInfo>()

    pinnedPackages.forEach { pkg ->
        byPkg[pkg]?.let { app ->
            if (selected.none { it.packageName == app.packageName }) {
                selected.add(app)
            }
        }
    }

    if (selected.size < 4) {
        val preferredPatterns = listOf(
            "maps", "waze",
            "spotify", "music", "youtube",
            "dialer", "phone", "contacts",
            "whatsapp", "telegram", "chrome"
        )
        for (pattern in preferredPatterns) {
            if (selected.size >= 4) break
            val match = installedApps.firstOrNull { app ->
                selected.none { it.packageName == app.packageName } &&
                    (app.packageName.lowercase().contains(pattern) || app.label.lowercase().contains(pattern))
            }
            if (match != null) {
                selected.add(match)
            }
        }
    }

    if (selected.size < 4) {
        for (app in installedApps) {
            if (selected.size >= 4) break
            if (selected.none { it.packageName == app.packageName }) {
                selected.add(app)
            }
        }
    }

    return selected.take(4)
}

@Composable
private fun LiveBottomMiniAimWindow(
    isCameraExpandedFull: Boolean,
    useFrontCamera: Boolean,
    hasCameraFrame: Boolean,
    showControls: Boolean,
    character: com.example.core.OrbCharacter,
    mood: OrbMood,
    isListening: Boolean,
    isSpeaking: Boolean,
    voiceRms: Float,
    manualGazeTarget: GazeTarget?,
    paletteMode: LiveEyePaletteMode,
    autoGazeEnabled: Boolean,
    blinkTriggerNonce: Int,
    isLowRamMode: Boolean,
    onFrameJpeg: (ByteArray) -> Unit,
    onCameraError: (String) -> Unit,
    onFlipCamera: () -> Unit,
    onAnalyzeNow: () -> Unit,
    onSwapLayout: () -> Unit,
    modifier: Modifier = Modifier,
    windowWidth: Dp = 184.dp,
    previewHeight: Dp = 98.dp
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xDC080C16),
        modifier = modifier
            .width(windowWidth)
            .border(
                width = 1.25.dp,
                color = if (hasCameraFrame) {
                    Color(0xFF00E5FF).copy(alpha = 0.72f)
                } else {
                    Color(0xFFA855F7).copy(alpha = 0.55f)
                },
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("live_camera_mini_window")
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(previewHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black)
            ) {
                if (isCameraExpandedFull) {
                    LiveCyberEyesCanvas(
                        character = character,
                        mood = mood,
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        voiceRms = voiceRms,
                        manualGazeTarget = manualGazeTarget,
                        paletteMode = paletteMode,
                        autoGazeEnabled = autoGazeEnabled,
                        isDemoSpeaking = false,
                        blinkTriggerNonce = blinkTriggerNonce,
                        isLowRamMode = isLowRamMode,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("live_cyber_eyes_canvas")
                    )
                } else {
                    LiveCameraPreviewBox(
                        useFrontCamera = useFrontCamera,
                        onFrameJpeg = onFrameJpeg,
                        onCameraError = onCameraError,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(onClick = onSwapLayout)
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xB3050810),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hasCameraFrame) Color(0xFF22C55E) else Color(0xFFFBBF24)
                                )
                        )
                        Text(
                            text = if (isCameraExpandedFull) "VISOR MINI" else "KAMERA",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            if (showControls) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onFlipCamera,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color(0x9912192B),
                            contentColor = Color.White.copy(alpha = 0.92f)
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_live_camera_flip")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Cameraswitch,
                            contentDescription = stringResource(R.string.live_face_camera_flip_desc),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onAnalyzeNow,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color(0x9912192B),
                            contentColor = Color(0xFF00E5FF)
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_live_camera_analyze")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = stringResource(R.string.live_face_camera_analyze_desc),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onSwapLayout,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color(0x9912192B),
                            contentColor = Color(0xFFA855F7)
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_live_camera_swap")
                    ) {
                        Icon(
                            imageVector = if (isCameraExpandedFull) {
                                Icons.Filled.CloseFullscreen
                            } else {
                                Icons.Filled.OpenInFull
                            },
                            contentDescription = stringResource(R.string.live_face_camera_swap_desc),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
