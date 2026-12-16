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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import com.example.device.InstalledAppInfo
import com.example.device.TimeLocationReferenceHelper
import com.example.ui.AndeeViewModel
import com.example.ui.components.AllAppsDrawerOverlay
import com.example.ui.components.BtQuickReplyOverlay
import com.example.ui.components.GazeTarget
import com.example.ui.components.LeftAppAccessPanel
import com.example.ui.components.LiveBottomMiniAimWindow
import com.example.ui.components.LiveCameraPreviewBox
import com.example.ui.components.LiveEyePaletteMode
import com.example.ui.components.RightAppAccessPanel
import com.example.ui.components.RobotCatAvatarView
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
    var showLeftPanel by rememberSaveable { mutableStateOf(true) }
    var showRightPanel by rememberSaveable { mutableStateOf(true) }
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
    val leftSideApps = remember(dockApps) { dockApps.take(2) }
    val rightSideApps = remember(dockApps) { dockApps.drop(2).take(2) }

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
            .background(Color(0xFF05020D))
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
        // 1. Centered 3D Robot Cat Avatar (or Expanded Live Camera)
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
            RobotCatAvatarView(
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
                isPaused = showAllAppsDrawer || showBtReplySheet,
                onAvatarTap = { blinkTriggerNonce++ },
                modifier = Modifier.fillMaxSize()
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
                    tint = Color.White.copy(alpha = 0.38f)
                )
            }
        }

        // 3. Clean Head Unit HUD: Slim Top Pill + Hideable Left/Right App Panels + Minimal Voice Bar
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
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                val availableWidth = maxWidth
                val isCompactRail = availableWidth < 600.dp

                // Clean Minimal Top Bar
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Single compact identity + transport + clock + BT status pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xBA090B14),
                        modifier = Modifier
                            .height(48.dp)
                            .border(
                                width = 1.dp,
                                color = if (bluetoothPhoneStatus.isPhoneConnected) {
                                    Color(0xFF38BDF8).copy(alpha = 0.35f)
                                } else {
                                    Color.White.copy(alpha = 0.12f)
                                },
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { viewModel.refreshBluetoothPhoneStatus() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            val agentTitle = settings.agentCallName.ifBlank { "A.S.U" }
                            val transportShort = when (effectiveTransport) {
                                LiveTransportMode.GEMINI_CLOUD -> "Live"
                                LiveTransportMode.CUSTOM_WEBSOCKET -> "WS"
                                LiveTransportMode.CUSTOM_HTTP_VOICE -> "Local LLM"
                                LiveTransportMode.OFFLINE_AUTONOMOUS -> "Offline"
                            }
                            val phaseLabel = when {
                                settings.sleepModeEnabled -> "Tidur"
                                liveState.connectionState == GeminiLiveConnectionState.CONNECTING -> "Menghubungkan"
                                liveState.connectionState == GeminiLiveConnectionState.THINKING_TOOL ->
                                    liveState.activeToolLabel ?: "Memproses"
                                liveState.connectionState == GeminiLiveConnectionState.LIVE_SPEAKING -> "Berbicara"
                                liveState.connectionState == GeminiLiveConnectionState.LIVE_LISTENING && liveState.isMuted ->
                                    "Mic Bisukan"
                                liveState.connectionState == GeminiLiveConnectionState.LIVE_LISTENING -> "Mendengar"
                                liveState.connectionState == GeminiLiveConnectionState.ERROR -> "Ulangi"
                                else -> "Siap"
                            }
                            Text(
                                text = "$agentTitle • $transportShort • $phaseLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "• ${currentTimeRef.formattedTime}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.85f)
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
                        }
                    }

                    // Clean Minimal Top-Right Controls
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xBA090B14),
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

                        IconButton(
                            onClick = {
                                paletteMode = if (paletteMode == LiveEyePaletteMode.SIGNATURE_VISOR) {
                                    LiveEyePaletteMode.CHARACTER_THEME
                                } else {
                                    LiveEyePaletteMode.SIGNATURE_VISOR
                                }
                            },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Color(0xBA090B14),
                                contentColor = if (paletteMode == LiveEyePaletteMode.SIGNATURE_VISOR) {
                                    Color(0xFFA855F7)
                                } else {
                                    Color(0xFF00E5FF)
                                }
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                .testTag("btn_live_palette")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = stringResource(R.string.live_face_palette_desc)
                            )
                        }

                        IconButton(
                            onClick = { autoGazeEnabled = !autoGazeEnabled },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Color(0xBA090B14),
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

                        IconButton(
                            onClick = {
                                showHud = false
                                showVoiceMenu = false
                                showTextComposer = false
                            },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Color(0xBA090B14),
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

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xBA090B14),
                            modifier = Modifier
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.38f), RoundedCornerShape(999.dp))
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
                                    containerColor = Color(0xBA090B14),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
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

                // Hideable Left & Right Side Panels for Quick App Access (leaving center avatar unobstructed!)
                if (!isCameraExpandedFull) {
                    LeftAppAccessPanel(
                        visible = showLeftPanel,
                        isCompactRail = isCompactRail,
                        leftApps = leftSideApps,
                        btStatus = bluetoothPhoneStatus,
                        notification = latestBtOrSystemNotif,
                        onToggleVisible = { showLeftPanel = !showLeftPanel },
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
                        onLaunchApp = { app -> viewModel.launchTargetApp(app.packageName) },
                        onReadAloud = { viewModel.readLatestBtNotificationAloud() },
                        onOpenReply = { showBtReplySheet = true },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(top = 56.dp, bottom = 72.dp)
                    )

                    RightAppAccessPanel(
                        visible = showRightPanel,
                        isCompactRail = isCompactRail,
                        rightApps = rightSideApps,
                        isRecordingSkill = learningState.isRecording,
                        recordedStepsCount = learningState.steps.size,
                        onToggleVisible = { showRightPanel = !showRightPanel },
                        onLaunchApp = { app -> viewModel.launchTargetApp(app.packageName) },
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
                        onOpenAllApps = {
                            viewModel.refreshInstalledApps()
                            showAllAppsDrawer = true
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(top = 56.dp, bottom = 72.dp)
                    )
                }

                // Minimal Bottom Voice & Caption Dock
                @Composable
                fun BottomDockSection(dockModifier: Modifier, dockHorizontalAlignment: Alignment.Horizontal) {
                    Column(
                        modifier = dockModifier.navigationBarsPadding(),
                        horizontalAlignment = dockHorizontalAlignment,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val captionText = when {
                            learningState.isRecording ->
                                "Merekam Skill (${learningState.steps.size} langkah) — ketuk Simpan jika selesai"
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
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xAD090B14),
                            modifier = Modifier
                                .widthIn(max = 580.dp)
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(999.dp))
                        ) {
                            Text(
                                text = captionText,
                                style = MaterialTheme.typography.bodySmall,
                                color = captionColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        AnimatedVisibility(visible = showTextComposer) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = Color(0xE6090B14),
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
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

                        // Clean Voice Control Pill
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xBA090B14),
                            modifier = Modifier.border(
                                1.dp,
                                Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(999.dp)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { showTextComposer = !showTextComposer },
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = if (showTextComposer) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.85f)
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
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
                                            Color(0x9906283D)
                                        } else {
                                            Color.Transparent
                                        },
                                        contentColor = if (liveState.isCameraEnabled) {
                                            Color(0xFF00E5FF)
                                        } else {
                                            Color.White.copy(alpha = 0.85f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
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
                                        .height(48.dp)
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
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Text(
                                            text = when {
                                                settings.sleepModeEnabled -> "Bangunkan"
                                                liveState.connectionState == GeminiLiveConnectionState.CONNECTING -> "Menghubungkan"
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
                                            Color(0x997F1D1D)
                                        } else {
                                            Color.Transparent
                                        },
                                        contentColor = if (liveState.isMuted) Color(0xFFFCA5A5) else Color(0xFF00E5FF)
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
