package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.core.ButtonPressType
import com.example.core.ButtonRecordingState
import com.example.core.ExecutionSafetyMode
import com.example.core.OrbCharacter
import com.example.core.OrbMood
import com.example.core.RecordedButtonCandidate
import com.example.core.VoicePreset
import com.example.data.AuthUiState
import com.example.data.CloudSyncStatus
import com.example.data.SettingsRepository
import com.example.device.ButtonGestureProcessor
import com.example.device.GpsSyncUiState
import com.example.device.TimeLocationReferenceHelper
import com.example.ui.AndeeViewModel
import com.example.ui.GitHubUpdateUiState
import com.example.ui.SettingsBackupUiStatus
import com.example.ui.components.MiniCyberVisorBadge
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonaAndPermissionsScreen(
    viewModel: AndeeViewModel,
    onRequestMicPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val perms by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val mood by viewModel.currentMood.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val ttsReady by viewModel.ttsReady.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val voiceRms by viewModel.voiceRms.collectAsStateWithLifecycle()
    val bluetoothPhoneStatus by viewModel.bluetoothPhoneStatus.collectAsStateWithLifecycle()
    val effectiveLowRamMode by viewModel.effectiveLowRamMode.collectAsStateWithLifecycle()
    val availableTtsVoices by viewModel.availableTtsVoices.collectAsStateWithLifecycle()
    val personalizationSavedMsg by viewModel.personalizationSavedMessage.collectAsStateWithLifecycle()
    val bluetoothMic by viewModel.bluetoothMicStatus.collectAsStateWithLifecycle()
    val effectiveSilentState by viewModel.effectiveSilentState.collectAsStateWithLifecycle()
    val headsetStatus by viewModel.headsetModeStatus.collectAsStateWithLifecycle()
    val recordingState by viewModel.buttonRecordingState.collectAsStateWithLifecycle()
    val githubUpdateState by viewModel.githubUpdateState.collectAsStateWithLifecycle()
    val settingsBackupStatus by viewModel.settingsBackupStatus.collectAsStateWithLifecycle()
    val settingsImportRevision by viewModel.settingsImportRevision.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val gpsSyncState by viewModel.gpsSyncState.collectAsStateWithLifecycle()
    val activeProtectedPackage by viewModel.activeProtectedPackage.collectAsStateWithLifecycle()
    val manualSafePaused by viewModel.manualSafePaused.collectAsStateWithLifecycle()
    val virtualScreenStatus by viewModel.virtualScreenStatus.collectAsStateWithLifecycle()
    val isTestingVirtualScreen by viewModel.isTestingVirtualScreen.collectAsStateWithLifecycle()

    LaunchedEffect(settings.backgroundScreenEnabled) {
        viewModel.refreshVirtualScreenStatus()
    }

    var includeSensitiveInExport by rememberSaveable { mutableStateOf(false) }
    var refClockTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            refClockTickMs = System.currentTimeMillis()
        }
    }

    val exportSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportSettingsToUri(uri, includeSensitiveTokens = includeSensitiveInExport)
        }
    }

    val importSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importSettingsFromUri(uri)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopButtonRecording()
        }
    }

    var agentNameInput by rememberSaveable { mutableStateOf("") }
    var userCallInput by rememberSaveable { mutableStateOf("") }
    var languageStyleInput by rememberSaveable { mutableStateOf("") }
    var behaviorInput by rememberSaveable { mutableStateOf("") }
    var personaDirty by rememberSaveable { mutableStateOf(false) }

    var customSensitiveInput by rememberSaveable { mutableStateOf("") }
    var customSensitiveDirty by rememberSaveable { mutableStateOf(false) }

    var githubRepoInput by rememberSaveable { mutableStateOf("") }
    var githubTokenInput by rememberSaveable { mutableStateOf("") }
    var githubDirty by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(settingsImportRevision) {
        if (settingsImportRevision > 0) {
            personaDirty = false
            customSensitiveDirty = false
            githubDirty = false
        }
    }

    LaunchedEffect(
        settings.agentCallName,
        settings.userCallName,
        settings.languageStyle,
        settings.behaviorPersonality,
        settingsImportRevision
    ) {
        if (!personaDirty) {
            agentNameInput = settings.agentCallName
            userCallInput = settings.userCallName
            languageStyleInput = settings.languageStyle
            behaviorInput = settings.behaviorPersonality
        }
    }

    LaunchedEffect(settings.customSensitivePackages, settingsImportRevision) {
        if (!customSensitiveDirty) {
            customSensitiveInput = settings.customSensitivePackages
        }
    }

    LaunchedEffect(settings.githubRepoOrUser, settings.githubAccessToken, settingsImportRevision) {
        if (!githubDirty) {
            githubRepoInput = settings.githubRepoOrUser
            githubTokenInput = settings.githubAccessToken
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section 1: Android 13-16 Restricted Settings & Permissions Wizard
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Izin Perangkat & Solusi Restricted Settings",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${perms.coreReadyCount}/4 izin utama aktif",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { viewModel.refreshPermissions() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Segarkan status izin")
                        }
                    }

                    // Restricted Settings 2-step guide
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Jika Aksesibilitas terkunci / abu-abu di Android 13–16:",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "1. Ketuk 'Buka Info Aplikasi' di bawah -> tekan ikon ⋮ (kanan atas) -> pilih 'Izinkan setelan terbatas' (Allow restricted settings).\n2. Kembali, lalu ketuk 'Buka Aksesibilitas' dan aktifkan A.S.U.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.permissionsController.openAppInfoForRestrictedSettings() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_open_app_info")
                                ) {
                                    Icon(ImageVector.vectorResource(R.drawable.ic_lock_open), contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Info Aplikasi")
                                }
                                Button(
                                    onClick = { viewModel.permissionsController.openAccessibilitySettings() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_open_accessibility")
                                ) {
                                    Icon(ImageVector.vectorResource(R.drawable.ic_accessibility_new), contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Aksesibilitas")
                                }
                            }
                            OutlinedButton(
                                onClick = { viewModel.permissionsController.openAccessibilitySetupActivity() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_open_accessibility_wizard")
                            ) {
                                Text("Buka Layar Panduan Aksesibilitas Khusus")
                            }
                        }
                    }

                    PermissionRowItem(
                        icon = ImageVector.vectorResource(R.drawable.ic_accessibility_new),
                        title = "Accessibility Service (Baca & Kontrol Layar)",
                        granted = perms.accessibilityEnabled,
                        actionLabel = if (perms.accessibilityEnabled) "Aktif" else "Aktifkan",
                        onClick = { viewModel.permissionsController.openAccessibilitySettings() }
                    )

                    PermissionRowItem(
                        icon = ImageVector.vectorResource(R.drawable.ic_layers),
                        title = "Overlay Kontrol Layar (Rekam Skill & Konfirmasi)",
                        granted = perms.overlayEnabled,
                        actionLabel = if (perms.overlayEnabled) "Aktif" else "Izinkan",
                        onClick = { viewModel.permissionsController.openOverlaySettings() }
                    )

                    PermissionRowItem(
                        icon = ImageVector.vectorResource(R.drawable.ic_mic),
                        title = "Mikrofon (Perintah Suara)",
                        granted = perms.microphoneGranted,
                        actionLabel = if (perms.microphoneGranted) "Aktif" else "Izinkan",
                        onClick = onRequestMicPermission
                    )

                    PermissionRowItem(
                        icon = Icons.Filled.Notifications,
                        title = "Notifikasi Sistem",
                        granted = perms.notificationsGranted,
                        actionLabel = if (perms.notificationsGranted) "Aktif" else "Izinkan",
                        onClick = onRequestNotificationPermission
                    )

                    PermissionRowItem(
                        icon = Icons.Filled.Notifications,
                        title = "Notification Listener (Baca Notifikasi HP/Head Unit)",
                        granted = perms.notificationListenerEnabled,
                        actionLabel = if (perms.notificationListenerEnabled) "Aktif" else "Atur",
                        onClick = { viewModel.permissionsController.openNotificationListenerSettings() }
                    )

                    PermissionRowItem(
                        icon = ImageVector.vectorResource(R.drawable.ic_bluetooth_audio),
                        title = "Bluetooth HP & Headset Mic (Android 12+)",
                        granted = perms.bluetoothGranted,
                        actionLabel = if (perms.bluetoothGranted) "Aktif" else "Izinkan",
                        onClick = onRequestBluetoothPermission
                    )

                    PermissionRowItem(
                        icon = Icons.Filled.Home,
                        title = "Launcher Homescreen Utama Head Unit",
                        granted = perms.homeLauncherSet,
                        actionLabel = if (perms.homeLauncherSet) "Aktif" else "Pilih",
                        onClick = { viewModel.openHomeLauncherChooser() }
                    )
                }
            }
        }

        // Section 1B: Head Unit Mobil, Launcher & HP Bluetooth Reader
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_directions_car),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Head Unit Mobil & Pembaca Notif HP",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = if (bluetoothPhoneStatus.isPhoneConnected) {
                                    "HP Tersambung: ${bluetoothPhoneStatus.connectedPhoneName ?: "Bluetooth Phone"}"
                                } else {
                                    "Siap membaca notifikasi dari HP yang terhubung Bluetooth."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { viewModel.openHomeLauncherChooser() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("btn_set_home_launcher")
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (perms.homeLauncherSet) "A.S.U Live Aktif Sebagai Launcher Utama"
                            else "Jadikan A.S.U Live Launcher Homescreen Utama"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Baca Notifikasi & Panggilan HP Bluetooth", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Otomatis membacakan SMS, pesan MAP/HFP, dan notifikasi Bluetooth yang masuk dari HP di kokpit mobil.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.headUnitAutoAnnounceBtNotifs,
                            onCheckedChange = { viewModel.setHeadUnitAutoAnnounceBtNotifs(it) },
                            modifier = Modifier.testTag("switch_auto_announce_bt_notifs")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mode Hemat RAM Head Unit (≤ 4 GB)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Menonaktifkan efek bloom animasi berat agar lancar pada head unit RAM 4 GB dan Android ≤ 12.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.lowRamHeadUnitMode,
                            onCheckedChange = { viewModel.setLowRamHeadUnitMode(it) },
                            modifier = Modifier.testTag("switch_low_ram_mode")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Prioritaskan Suara Offline saat Tanpa Internet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Gunakan paket pengenalan suara offline bawaan perangkat bila head unit sedang offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.preferredOfflineVoiceFallback,
                            onCheckedChange = { viewModel.setPreferredOfflineVoiceFallback(it) },
                            modifier = Modifier.testTag("switch_offline_voice_fallback")
                        )
                    }
                }
            }
        }

        // Section 2: Personalisasi Nama, Panggilan & Kepribadian A.S.U
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Personalisasi Identitas & Kepribadian A.S.U",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Atur nama panggilan agen, bagaimana dia memanggilmu, serta gaya bahasa & perilakunya.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = agentNameInput,
                        onValueChange = {
                            agentNameInput = it
                            personaDirty = true
                            viewModel.clearPersonalizationSavedMessage()
                        },
                        label = { Text("Nama Panggilan Jika Dipanggil") },
                        placeholder = { Text("A.S.U") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_agent_call_name")
                    )

                    OutlinedTextField(
                        value = userCallInput,
                        onValueChange = {
                            userCallInput = it
                            personaDirty = true
                            viewModel.clearPersonalizationSavedMessage()
                        },
                        label = { Text("Memanggilku Dengan Sebutan") },
                        placeholder = { Text("Bos / Kak / Tuan / Nama Kamu") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_user_call_name")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SettingsRepository.suggestedUserCallNames) { presetCall ->
                            FilterChip(
                                selected = userCallInput.equals(presetCall, ignoreCase = true),
                                onClick = {
                                    userCallInput = presetCall
                                    personaDirty = true
                                    viewModel.clearPersonalizationSavedMessage()
                                },
                                label = { Text(presetCall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = languageStyleInput,
                        onValueChange = {
                            languageStyleInput = it
                            personaDirty = true
                            viewModel.clearPersonalizationSavedMessage()
                        },
                        label = { Text("Kepribadian dalam Berbahasa") },
                        placeholder = { Text("Santai & Ramah / Sopan / Gaul / Tegas") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_language_style")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SettingsRepository.suggestedLanguageStyles) { stylePreset ->
                            FilterChip(
                                selected = languageStyleInput.equals(stylePreset, ignoreCase = true),
                                onClick = {
                                    languageStyleInput = stylePreset
                                    personaDirty = true
                                    viewModel.clearPersonalizationSavedMessage()
                                },
                                label = { Text(stylePreset) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = behaviorInput,
                        onValueChange = {
                            behaviorInput = it
                            personaDirty = true
                            viewModel.clearPersonalizationSavedMessage()
                        },
                        label = { Text("Kepribadian & Perilaku") },
                        placeholder = { Text("Mis. Cekatan, proaktif, loyal, dan selalu konfirmasi...") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_behavior_personality")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SettingsRepository.suggestedBehaviorPersonalities) { traitPreset ->
                            FilterChip(
                                selected = behaviorInput == traitPreset,
                                onClick = {
                                    behaviorInput = traitPreset
                                    personaDirty = true
                                    viewModel.clearPersonalizationSavedMessage()
                                },
                                label = { Text(traitPreset.take(28) + "...") }
                            )
                        }
                    }

                    personalizationSavedMsg?.takeIf { it.isNotBlank() }?.let { savedMsg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Text(savedMsg, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            personaDirty = false
                            viewModel.savePersonalization(
                                agentCallName = agentNameInput,
                                userCallName = userCallInput,
                                languageStyle = languageStyleInput,
                                behaviorPersonality = behaviorInput
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_save_personalization")
                    ) {
                        Icon(ImageVector.vectorResource(R.drawable.ic_save), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Simpan Personalisasi A.S.U")
                    }
                }
            }
        }

        // Section 2A: Akun Google & Sinkronisasi Cloud Otomatis
        item {
            val signedInEmail = (authState as? AuthUiState.SignedIn)?.email
                ?: runCatching { Firebase.auth.currentUser?.email }.getOrNull()
                ?: "Akun Google Terhubung"
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_cloud_sync),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Akun Google & Sinkronisasi Lintas Perangkat",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Akun aktif: $signedInEmail",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    val syncText = when (val st = cloudSyncStatus) {
                        CloudSyncStatus.Disconnected -> "Sinkronisasi cloud belum aktif."
                        CloudSyncStatus.Syncing -> "Menyinkronkan ingatan, kebiasaan, skill, dan preferensi..."
                        is CloudSyncStatus.Synced -> {
                            val timeStr = remember(st.lastSyncedAtMs) {
                                SimpleDateFormat("HH:mm:ss", Locale("id", "ID")).format(Date(st.lastSyncedAtMs))
                            }
                            "Tersinkron pukul $timeStr (${st.memoryCount} ingatan • ${st.skillCount} skill • ${st.taskCount} jadwal)"
                        }
                        is CloudSyncStatus.Error -> st.message
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = syncText,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.triggerCloudSyncNow() },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("btn_cloud_sync_now")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Sinkronkan Sekarang")
                        }
                        OutlinedButton(
                            onClick = { viewModel.signOut() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("btn_google_sign_out")
                        ) {
                            Icon(ImageVector.vectorResource(R.drawable.ic_logout), contentDescription = "Keluar akun Google", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Keluar")
                        }
                    }
                }
            }
        }

        // Section 2B: Mode Aman Perbankan & Anti-Bentrok Aksesibilitas
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_security),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mode Aman Perbankan & Anti-Bentrok",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Otomatis menghapus overlay kontrol, melepas filter tombol, dan menjeda pembacaan layar saat m-banking / e-wallet dibuka.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Catatan sistem Android: Android tidak mengizinkan aplikasi non-root menyembunyikan status aktif Aksesibilitas dari daftar sistem. Mode ini mencegah bentrok di layar bank & menyediakan jeda 1-ketuk jika bank tetap memblokir Aksesibilitas aktif.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Proteksi Otomatis Saat Buka App Bank",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Berlaku untuk m-banking (BCA, Mandiri, BRI, BNI, SeaBank, Jago, Jenius), e-wallet, & aplikasi 2FA.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.bankingSafeModeEnabled,
                            onCheckedChange = { viewModel.setBankingSafeModeEnabled(it) },
                            modifier = Modifier.testTag("switch_banking_safe_mode")
                        )
                    }

                    val protectionBadge = when {
                        manualSafePaused -> "Sedang dijeda sementara (Aksesibilitas dinonaktifkan agar aman membuka m-banking)."
                        !activeProtectedPackage.isNullOrBlank() -> "App sensitif terdeteksi ($activeProtectedPackage) — overlay & pemindaian dijeda otomatis."
                        settings.bankingSafeModeEnabled -> "Siaga memproteksi aplikasi perbankan."
                        else -> "Mode Aman Perbankan sedang nonaktif."
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (manualSafePaused || !activeProtectedPackage.isNullOrBlank()) {
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = protectionBadge,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    OutlinedTextField(
                        value = customSensitiveInput,
                        onValueChange = {
                            customSensitiveInput = it
                            customSensitiveDirty = true
                        },
                        label = { Text("Package App Tambahan (pisahkan koma)") },
                        placeholder = { Text("Mis. com.bank.ku, id.app.finance") },
                        singleLine = false,
                        minLines = 1,
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_custom_sensitive_pkgs")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                customSensitiveDirty = false
                                viewModel.setCustomSensitivePackages(customSensitiveInput)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("btn_save_custom_sensitive_pkgs")
                        ) {
                            Icon(ImageVector.vectorResource(R.drawable.ic_save), contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Simpan Daftar App")
                        }
                        if (manualSafePaused || !perms.accessibilityEnabled) {
                            Button(
                                onClick = { viewModel.resumeFromBankingPause() },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_resume_accessibility_bank")
                            ) {
                                Text("Aktifkan Ulang")
                            }
                        } else {
                            Button(
                                onClick = { viewModel.pauseAccessibilityForBanking() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_pause_accessibility_bank")
                            ) {
                                Text("Jeda Aman Bank")
                            }
                        }
                    }
                }
            }
        }

        // Section 2C: Pembaca Jam & Sinkronisasi Lokasi Otomatis via GPS
        item {
            val timeRef = remember(refClockTickMs, settings.referenceTimeZoneId) {
                TimeLocationReferenceHelper.readCurrentTimeReference(settings.referenceTimeZoneId, refClockTickMs)
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Jam & Lokasi Otomatis (GPS)",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Saat GPS dinyalakan, A.S.U langsung menyinkronkan kota dan zona waktu untuk menyesuaikan jawaban dengan kondisimu saat itu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_schedule),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = timeRef.toSummaryLine(),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            if (settings.referenceLocationSummary.isNotBlank()) {
                                val coordText = if (settings.referenceLatitude != null && settings.referenceLongitude != null) {
                                    " (${"%.4f".format(Locale.US, settings.referenceLatitude)}, ${"%.4f".format(Locale.US, settings.referenceLongitude)})"
                                } else ""
                                Text(
                                    text = "Lokasi terdeteksi: ${settings.referenceLocationSummary}$coordText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (settings.referenceLocationSource.isNotBlank()) {
                                    Text(
                                        text = "Sumber: ${settings.referenceLocationSource}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else {
                                Text(
                                    text = "Belum ada lokasi GPS tersinkron. Izinkan lokasi dan nyalakan GPS agar A.S.U mendeteksi posisimu secara otomatis.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Deteksi Lokasi Otomatis Saat GPS Nyala",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Perbarui wilayah otomatis setiap GPS diaktifkan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.gpsAutoLocationEnabled,
                            onCheckedChange = { viewModel.setGpsAutoLocationEnabled(it) },
                            modifier = Modifier.testTag("switch_gps_auto_location")
                        )
                    }

                    when (val gState = gpsSyncState) {
                        GpsSyncUiState.Idle -> Unit
                        GpsSyncUiState.Detecting -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Membaca lokasi GPS perangkat...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is GpsSyncUiState.Ready -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                    Text("Lokasi GPS aktif: ${gState.summary}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        is GpsSyncUiState.GpsOffOrDenied -> {
                            Text(
                                text = gState.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!perms.locationGranted) {
                            Button(
                                onClick = onRequestLocationPermission,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_grant_gps_location")
                            ) {
                                Text("Izinkan Lokasi")
                            }
                        } else if (!perms.gpsProviderEnabled) {
                            OutlinedButton(
                                onClick = { viewModel.permissionsController.openLocationSettings() },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_open_gps_settings")
                            ) {
                                Text("Nyalakan GPS")
                            }
                        }
                        Button(
                            onClick = { viewModel.syncGpsLocationNow() },
                            enabled = gpsSyncState !is GpsSyncUiState.Detecting,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("btn_sync_gps_now")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Sinkronkan GPS")
                        }
                    }
                }
            }
        }

        // Section 3: Character & 19 Expression Studio
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Studio Karakter & 19 Ekspresi A.S.U",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.fillMaxWidth()
                    )

                    MiniCyberVisorBadge(
                        character = settings.character,
                        mood = mood,
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        voiceRms = voiceRms,
                        size = 128.dp,
                        lowRamMode = effectiveLowRamMode
                    )

                    Text(
                        text = "${settings.character.displayName} — ${mood.label}",
                        style = MaterialTheme.typography.titleMedium,
                        color = settings.character.primaryColor
                    )

                    Text(
                        text = "Pilih 6 Karakter Persona",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(OrbCharacter.entries) { character ->
                            val selected = character == settings.character
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) {
                                    character.primaryColor.copy(alpha = 0.22f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = if (selected) BorderStroke(1.5.dp, character.primaryColor) else null,
                                modifier = Modifier
                                    .clickable { viewModel.selectCharacter(character) }
                                    .testTag("character_${character.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    MiniCyberVisorBadge(
                                        character = character,
                                        mood = OrbMood.HAPPY,
                                        isListening = false,
                                        isSpeaking = false,
                                        voiceRms = 0f,
                                        size = 54.dp,
                                        lowRamMode = effectiveLowRamMode
                                    )
                                    Text(
                                        text = character.displayName,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = character.tagline,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Uji 19 Ekspresi Animasi",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OrbMood.entries.forEach { m ->
                            FilterChip(
                                selected = mood == m,
                                onClick = { viewModel.previewMood(m) },
                                label = { Text(m.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        // Section 3: Voice & TTS Controls
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Pengaturan Suara & Bicara (STT / TTS)",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mode Tidur / Nonaktif", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Nonaktifkan sementara A.S.U (suara, ringkasan notifikasi, heartbeat, shortcut tombol, & active sensing).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.sleepModeEnabled,
                            onCheckedChange = { viewModel.setSleepModeEnabled(it) },
                            modifier = Modifier.testTag("switch_sleep_mode")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mode Senyap (Bisukan Suara)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "A.S.U tetap aktif membantu lewat chat & layar, tetapi suara TTS dibisukan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.silentModeEnabled,
                            onCheckedChange = { viewModel.setSilentModeEnabled(it) },
                            modifier = Modifier.testTag("switch_silent_mode")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mode Senyap Ikuti Profil HP", style = MaterialTheme.typography.titleMedium)
                            val profileDesc = if (settings.followSystemSilentProfile) {
                                if (effectiveSilentState.isSilentBySystemProfile) {
                                    "Profil HP saat ini: ${effectiveSilentState.systemRingerProfile.displayName} — suara A.S.U otomatis dibisukan."
                                } else {
                                    "Profil HP saat ini: ${effectiveSilentState.systemRingerProfile.displayName} — otomatis senyap bila HP masuk mode Senyap/Getar."
                                }
                            } else {
                                "Nonaktif: suara A.S.U tidak mengikuti profil dering HP."
                            }
                            Text(
                                text = profileDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (effectiveSilentState.isSilentBySystemProfile) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Switch(
                            checked = settings.followSystemSilentProfile,
                            onCheckedChange = { viewModel.setFollowSystemSilentProfile(it) },
                            modifier = Modifier.testTag("switch_follow_system_silent")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Balas otomatis dengan suara (TTS)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "A.S.U membacakan jawabannya dengan animasi gelombang suara.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoSpeakReplies,
                            onCheckedChange = { viewModel.setAutoSpeak(it) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gunakan Mic Headset Bluetooth", style = MaterialTheme.typography.titleMedium)
                            val btLabel = if (bluetoothMic.isAvailable) {
                                "Terdeteksi: ${bluetoothMic.deviceName ?: "Headset Bluetooth"} (${if (bluetoothMic.isBleAudio) "BLE Audio" else "SCO/HFP"})"
                            } else {
                                "Otomatis memakai mikrofon headset Bluetooth saat terhubung."
                            }
                            Text(
                                text = btLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (bluetoothMic.isAvailable) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.preferBluetoothMic,
                            onCheckedChange = {
                                viewModel.setPreferBluetoothMic(it)
                                viewModel.refreshBluetoothMicStatus()
                            },
                            modifier = Modifier.testTag("switch_prefer_bluetooth_mic")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Shortcut Tombol Volume", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tekan Volume Naik 3x berturut-turut atau Volume Naik + Turun bersamaan saat Aksesibilitas aktif; A.S.U berkata \"Aku mendengarkanmu sekarang\" dan langsung merekam suara.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.volumeShortcutEnabled,
                            onCheckedChange = { viewModel.setVolumeShortcutEnabled(it) },
                            modifier = Modifier.testTag("switch_volume_shortcut")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Overlay Kontrol Layar & Konfirmasi", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tampilkan overlay bingkai & dialog interaktif di atas layar yang dikontrol untuk konfirmasi atau bantuan lanjutan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.screenControlOverlayEnabled,
                            onCheckedChange = { viewModel.setScreenControlOverlayEnabled(it) },
                            modifier = Modifier.testTag("switch_screen_control_overlay")
                        )
                    }

                    // Layar Latar Belakang (Shizuku VirtualDisplay)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            virtualScreenStatus.virtualDisplayActive ->
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                            virtualScreenStatus.isRootModeWarning ->
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                virtualScreenStatus.virtualDisplayActive -> MaterialTheme.colorScheme.tertiary
                                virtualScreenStatus.isRootModeWarning -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.background_screen_title),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = stringResource(R.string.background_screen_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { viewModel.refreshVirtualScreenStatus() },
                                        modifier = Modifier.testTag("btn_refresh_vscreen")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = "Segarkan status Shizuku",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Switch(
                                        checked = settings.backgroundScreenEnabled,
                                        onCheckedChange = { enabled ->
                                            viewModel.setBackgroundScreenEnabled(enabled)
                                            if (enabled &&
                                                virtualScreenStatus.androidSupported &&
                                                virtualScreenStatus.shizukuBinderAlive &&
                                                !virtualScreenStatus.shizukuPermissionGranted
                                            ) {
                                                viewModel.requestShizukuPermission()
                                            }
                                        },
                                        modifier = Modifier.testTag("switch_background_screen")
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = virtualScreenStatus.summaryText,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = when {
                                            virtualScreenStatus.virtualDisplayActive -> MaterialTheme.colorScheme.tertiary
                                            !virtualScreenStatus.androidSupported || virtualScreenStatus.isRootModeWarning -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                    )
                                    if (virtualScreenStatus.detailText.isNotBlank()) {
                                        Text(
                                            text = virtualScreenStatus.detailText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (virtualScreenStatus.androidSupported) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (virtualScreenStatus.shizukuBinderAlive &&
                                        !virtualScreenStatus.shizukuPermissionGranted
                                    ) {
                                        Button(
                                            onClick = { viewModel.requestShizukuPermission() },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("btn_request_shizuku_permission")
                                        ) {
                                            Text("Minta Izin Shizuku")
                                        }
                                    }
                                    if (!virtualScreenStatus.virtualDisplayActive) {
                                        OutlinedButton(
                                            onClick = { viewModel.testStartVirtualScreen() },
                                            enabled = virtualScreenStatus.shizukuBinderAlive &&
                                                virtualScreenStatus.shizukuPermissionGranted &&
                                                !isTestingVirtualScreen,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("btn_test_start_vscreen")
                                        ) {
                                            if (isTestingVirtualScreen) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(Modifier.size(6.dp))
                                            }
                                            Text("Uji nyalakan")
                                        }
                                    } else {
                                        Button(
                                            onClick = { viewModel.stopVirtualScreen() },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.error
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("btn_stop_vscreen")
                                        ) {
                                            Text("Matikan layar latar")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Konfirmasi & Mikrofon Lanjutan Usai Tugas", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "A.S.U menjalankan tugas & membacakan hasilnya lebih dulu, lalu mengaktifkan mikrofon selama durasi tertentu untuk perintah lanjutan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.continuousFollowUpConfirmEnabled,
                            onCheckedChange = { viewModel.setContinuousFollowUpConfirmEnabled(it) },
                            modifier = Modifier.testTag("switch_continuous_followup")
                        )
                    }

                    AnimatedVisibility(visible = settings.continuousFollowUpConfirmEnabled) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Durasi Mikrofon Aktif Usai Membacakan Hasil: ${settings.followUpMicTimeoutSeconds} detik",
                                style = MaterialTheme.typography.labelLarge
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SettingsRepository.followUpMicTimeoutOptionsSeconds.forEach { sec ->
                                    FilterChip(
                                        selected = settings.followUpMicTimeoutSeconds == sec,
                                        onClick = { viewModel.setFollowUpMicTimeoutSeconds(sec) },
                                        label = { Text("$sec dtk", style = MaterialTheme.typography.labelMedium) },
                                        modifier = Modifier.testTag("followup_timeout_${sec}s")
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.triggerVolumeShortcutTest() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_test_volume_shortcut")
                    ) {
                        Icon(ImageVector.vectorResource(R.drawable.ic_mic), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Uji Panggilan Suara \"Aku mendengarkanmu sekarang\"")
                    }

                    // Mode Headset & Active Sensing Section
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (headsetStatus.isHeadsetModeActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (headsetStatus.isHeadsetModeActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_headset_mic),
                                    contentDescription = "Mode Headset Active Sensing",
                                    tint = if (headsetStatus.isHeadsetModeActive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Mode Headset & Active Sensing",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val connectionDesc = when {
                                        headsetStatus.isHeadsetConnected ->
                                            "Terdeteksi: ${headsetStatus.headsetName ?: "Headset Bluetooth"} (${if (headsetStatus.supportsMic) "Mic & Audio" else "Audio"})"
                                        else -> "Belum ada headset Bluetooth tersambung"
                                    }
                                    Text(
                                        text = connectionDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (headsetStatus.isHeadsetConnected) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Aktifkan Mode Headset", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "Bisa diaktifkan manual atau lewat perintah suara \"Aktifkan mode headset\".",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = settings.headsetModeEnabled || headsetStatus.isHeadsetModeActive,
                                    onCheckedChange = { viewModel.toggleHeadsetMode(it) },
                                    modifier = Modifier.testTag("switch_headset_mode")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Active Sensing Otomatis", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "Otomatis menyalakan Mode Headset & sensor tombol MediaSession saat headset Bluetooth terhubung.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = settings.headsetActiveSensingEnabled,
                                    onCheckedChange = { viewModel.setHeadsetActiveSensingEnabled(it) },
                                    modifier = Modifier.testTag("switch_headset_active_sensing")
                                )
                            }

                        }
                    }

                    // Remap Tombol Pemanggil A.S.U (Record & Detect Headset Button)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (settings.remappedButton.enabled) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_touch_app),
                                    contentDescription = "Remap Tombol Headset",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Remap Tombol Pemanggil ${settings.agentCallName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (settings.remappedButton.enabled) {
                                            "Custom Aktif (menggantikan default): ${settings.remappedButton.formatSummary()}"
                                        } else {
                                            "Saat ini memakai Default: Volume Naik 3x atau Volume Naik + Turun. Sinyal Play/Pause Bluetooth disinkronkan otomatis agar lebih sensitif."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (settings.remappedButton.enabled) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            when (val rec = recordingState) {
                                is ButtonRecordingState.Idle -> {
                                    Button(
                                        onClick = { viewModel.startButtonRecording() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("btn_start_button_record")
                                    ) {
                                        Icon(ImageVector.vectorResource(R.drawable.ic_fiber_manual_record), contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(8.dp))
                                        Text("Rekam Tombol Headset / Fisik")
                                    }
                                }

                                is ButtonRecordingState.Listening -> {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp
                                                )
                                                Text(
                                                    text = "Merekam Tombol...",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = rec.liveHint,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (rec.candidate != null) {
                                                    Button(
                                                        onClick = { viewModel.saveRecordedButtonRemap(rec.candidate) },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("btn_use_live_candidate")
                                                    ) {
                                                        Text("Simpan (${rec.candidate.tapCount}x)")
                                                    }
                                                }
                                                OutlinedButton(
                                                    onClick = { viewModel.stopButtonRecording() },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("btn_cancel_button_record")
                                                ) {
                                                    Text("Batal")
                                                }
                                            }
                                        }
                                    }
                                }

                                is ButtonRecordingState.Captured -> {
                                    var editedPressType by remember(rec.candidate) { mutableStateOf(rec.candidate.pressType) }
                                    var editedTapCount by remember(rec.candidate) {
                                        mutableIntStateOf(rec.candidate.tapCount.coerceIn(1, 5))
                                    }
                                    val finalizedCandidate = RecordedButtonCandidate(
                                        keyCode = rec.candidate.keyCode,
                                        keyLabel = rec.candidate.keyLabel,
                                        pressType = editedPressType,
                                        tapCount = if (editedPressType == ButtonPressType.MULTI_PRESS) {
                                            editedTapCount.coerceIn(2, 5)
                                        } else {
                                            1
                                        },
                                        holdDurationMs = rec.candidate.holdDurationMs
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Tombol Terdeteksi: ${finalizedCandidate.formatSummary()}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                FilterChip(
                                                    selected = editedPressType == ButtonPressType.SHORT_PRESS,
                                                    onClick = {
                                                        editedPressType = ButtonPressType.SHORT_PRESS
                                                        editedTapCount = 1
                                                    },
                                                    label = { Text("1x Singkat") }
                                                )
                                                FilterChip(
                                                    selected = editedPressType == ButtonPressType.MULTI_PRESS && editedTapCount == 2,
                                                    onClick = {
                                                        editedPressType = ButtonPressType.MULTI_PRESS
                                                        editedTapCount = 2
                                                    },
                                                    label = { Text("2x Ketukan") }
                                                )
                                                FilterChip(
                                                    selected = editedPressType == ButtonPressType.MULTI_PRESS && editedTapCount == 3,
                                                    onClick = {
                                                        editedPressType = ButtonPressType.MULTI_PRESS
                                                        editedTapCount = 3
                                                    },
                                                    label = { Text("3x Ketukan") }
                                                )
                                                FilterChip(
                                                    selected = editedPressType == ButtonPressType.LONG_PRESS,
                                                    onClick = {
                                                        editedPressType = ButtonPressType.LONG_PRESS
                                                        editedTapCount = 1
                                                    },
                                                    label = { Text("Tekan & Tahan") }
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { viewModel.saveRecordedButtonRemap(finalizedCandidate) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("btn_save_button_remap")
                                                ) {
                                                    Icon(ImageVector.vectorResource(R.drawable.ic_save), contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.size(6.dp))
                                                    Text("Simpan & Gantikan Default")
                                                }
                                                OutlinedButton(
                                                    onClick = { viewModel.startButtonRecording() },
                                                    modifier = Modifier.testTag("btn_rerecord_button")
                                                ) {
                                                    Text("Ulang")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "Atau pilih tombol headset populer secara cepat (2x ketukan):",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(ButtonGestureProcessor.commonHeadsetKeyPresets) { (code, label) ->
                                    val selected = settings.remappedButton.enabled &&
                                        settings.remappedButton.keyCode == code
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            viewModel.applyPresetButtonRemap(
                                                keyCode = code,
                                                keyLabel = label,
                                                pressType = ButtonPressType.MULTI_PRESS,
                                                tapCount = 2
                                            )
                                        },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            if (settings.remappedButton.enabled) {
                                OutlinedButton(
                                    onClick = { viewModel.resetButtonRemapToDefault() },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_reset_button_remap")
                                ) {
                                    Icon(ImageVector.vectorResource(R.drawable.ic_restart_alt), contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Kembalikan ke Tombol Default (Volume)")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ringkas notifikasi otomatis (Gemini)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "AccessibilityService mendeteksi notifikasi masuk lalu meringkasnya otomatis dengan Gemini AI.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoSummarizeNotifications,
                            onCheckedChange = { viewModel.setAutoSummarizeNotifications(it) },
                            modifier = Modifier.testTag("switch_auto_summarize_notifs")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bacakan ringkasan notifikasi baru", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "A.S.U membacakan ringkasan notifikasi agar kamu bisa langsung membalas atau mengarsipkan lewat suara.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoSpeakNotificationSummaries,
                            onCheckedChange = { viewModel.setAutoSpeakNotificationSummaries(it) },
                            modifier = Modifier.testTag("switch_auto_speak_notifs")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.voiceLocaleTag == "id-ID",
                            onClick = { viewModel.setVoiceLocale("id-ID") },
                            label = { Text("Bahasa Indonesia (id-ID)") }
                        )
                        FilterChip(
                            selected = settings.voiceLocaleTag == "en-US",
                            onClick = { viewModel.setVoiceLocale("en-US") },
                            label = { Text("English (en-US)") }
                        )
                    }

                    Text(
                        text = "Karakter Suara TTS (${settings.voicePreset.displayName})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = settings.voicePreset.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VoicePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = settings.voicePreset == preset,
                                onClick = { viewModel.setVoicePreset(preset) },
                                label = { Text(preset.displayName, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.testTag("voice_preset_${preset.name}")
                            )
                        }
                    }

                    if (availableTtsVoices.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Suara TTS Terpasang di Perangkat (${availableTtsVoices.size})",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.refreshTtsVoices() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Segarkan daftar suara TTS")
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(availableTtsVoices, key = { it.name }) { voice ->
                                val isChosen = settings.voicePreset == VoicePreset.SYSTEM_CUSTOM &&
                                    settings.customTtsVoiceName == voice.name
                                FilterChip(
                                    selected = isChosen,
                                    onClick = { viewModel.setCustomTtsVoiceName(voice.name) },
                                    label = {
                                        Text(
                                            text = voice.displayName,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Text("Kecepatan bicara: ${"%.2f".format(settings.speechRate)}x", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = settings.speechRate,
                        onValueChange = { viewModel.setSpeechRate(it) },
                        valueRange = 0.6f..1.7f
                    )

                    Text("Nada suara dasar (Pitch): ${"%.2f".format(settings.speechPitch)}x", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = settings.speechPitch,
                        onValueChange = { viewModel.setSpeechPitch(it) },
                        valueRange = 0.65f..1.5f
                    )

                    Text(
                        text = "Ketuk 'Rekam Skill' langsung di layar A.S.U Live agar A.S.U merekam ketukan & geseran layarmu menjadi Skill otonom.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.testTtsVoice() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_test_tts_voice")
                        ) {
                            Icon(ImageVector.vectorResource(R.drawable.ic_graphic_eq), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Uji Suara")
                        }
                        OutlinedButton(
                            onClick = { viewModel.openInstallTtsDataSettings() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_install_tts_voices")
                        ) {
                            Icon(ImageVector.vectorResource(R.drawable.ic_open_in_new), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Unduh Suara")
                        }
                    }

                    val currentVoiceError = voiceError?.takeIf { it.isNotBlank() }
                    val ttsStatusLine = when {
                        currentVoiceError != null -> currentVoiceError
                        settings.sleepModeEnabled -> "Mode Tidur aktif — suara & pembacaan otomatis dijeda."
                        effectiveSilentState.isEffectiveSilent -> "Mode Senyap aktif — suara TTS dibisukan."
                        !ttsReady -> "Menyiapkan mesin suara (TTS)..."
                        else -> "Mesin suara siap (${availableTtsVoices.size} profil terpasang)."
                    }
                    Text(
                        text = ttsStatusLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (currentVoiceError != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.testTag("txt_tts_voice_status")
                    )
                }
            }
        }

        // Section: Mika Safety Mode, Vision Fallback & MCP Server/Client
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_hub),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kontrol Agen & Persepsi Visi (Mika)",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Ask/Autonomous guardrail & Vision fallback saat node layar terbatas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Safety Mode Selector (Ask vs Autonomous)
                    Text(
                        text = "Mode Keamanan Eksekusi",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = settings.executionSafetyMode == ExecutionSafetyMode.ASK_MODE,
                            onClick = { viewModel.setExecutionSafetyMode(ExecutionSafetyMode.ASK_MODE) },
                            leadingIcon = {
                                Icon(ImageVector.vectorResource(R.drawable.ic_security), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Ask Mode (Konfirmasi Sensitif)") },
                            modifier = Modifier.testTag("chip_safety_ask_mode")
                        )
                        FilterChip(
                            selected = settings.executionSafetyMode == ExecutionSafetyMode.AUTONOMOUS,
                            onClick = { viewModel.setExecutionSafetyMode(ExecutionSafetyMode.AUTONOMOUS) },
                            leadingIcon = {
                                Icon(ImageVector.vectorResource(R.drawable.ic_bolt), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Autonomous (Eksekusi Penuh)") },
                            modifier = Modifier.testTag("chip_safety_autonomous_mode")
                        )
                    }
                    Text(
                        text = if (settings.executionSafetyMode == ExecutionSafetyMode.ASK_MODE) {
                            "Ask Mode aktif: A.S.U berhenti meminta persetujuan langsung di layar HP sebelum menekan tombol pembayaran, transfer, hapus/uninstall, atau verifikasi PIN/OTP."
                        } else {
                            "Autonomous Mode aktif: perintah lokal berjalan langsung tanpa jeda konfirmasi."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Vision Perception Fallback Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Persepsi Visi Layar (Vision Fallback)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Jika node Accessibility minim (WebView/kanvas/ikon tanpa teks) atau langkah gagal, kirim tangkapan layar ke Brain untuk mengetuk koordinat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.visionPerceptionEnabled,
                            onCheckedChange = { viewModel.setVisionPerceptionEnabled(it) },
                            modifier = Modifier.testTag("switch_vision_perception")
                        )
                    }

                }
            }
        }

        // Section 5: GitHub Direct App Self-Updater
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_system_update),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Update Aplikasi via Akun GitHub", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Versi terpasang: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        text = "Masukkan username GitHub (untuk memilih repo) atau langsung owner/repo atau URL GitHub Release untuk mengunduh dan memasang APK versi terbaru.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = githubRepoInput,
                        onValueChange = {
                            githubRepoInput = it
                            githubDirty = true
                        },
                        label = { Text("Akun / Repositori GitHub") },
                        placeholder = { Text("username atau owner/repo atau https://github.com/owner/repo") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_github_repo")
                    )

                    OutlinedTextField(
                        value = githubTokenInput,
                        onValueChange = {
                            githubTokenInput = it
                            githubDirty = true
                        },
                        label = { Text("GitHub Token (Opsional, untuk repo privat)") },
                        placeholder = { Text("ghp_... (kosongkan jika repo publik)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_github_token")
                    )

                    Button(
                        onClick = {
                            githubDirty = false
                            viewModel.checkGitHubUpdate(githubRepoInput, githubTokenInput)
                        },
                        enabled = githubUpdateState !is GitHubUpdateUiState.Checking &&
                            githubUpdateState !is GitHubUpdateUiState.DiscoveringRepos &&
                            githubUpdateState !is GitHubUpdateUiState.Downloading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_check_github_update")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Cek Update dari GitHub")
                    }

                    when (val state = githubUpdateState) {
                        GitHubUpdateUiState.Idle -> Unit

                        is GitHubUpdateUiState.DiscoveringRepos,
                        is GitHubUpdateUiState.Checking -> {
                            val msg = when (state) {
                                is GitHubUpdateUiState.DiscoveringRepos -> state.message
                                is GitHubUpdateUiState.Checking -> state.message
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(msg, style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        is GitHubUpdateUiState.RepoListReady -> {
                            Text(
                                text = "Pilih repositori milik ${state.username}:",
                                style = MaterialTheme.typography.labelLarge
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.repos.forEach { repo ->
                                    FilterChip(
                                        selected = githubRepoInput.equals(repo.fullName, ignoreCase = true),
                                        onClick = {
                                            githubRepoInput = repo.fullName
                                            githubDirty = false
                                            viewModel.selectGitHubRepoAndCheck(repo.fullName, githubTokenInput)
                                        },
                                        label = { Text(repo.fullName) }
                                    )
                                }
                            }
                        }

                        is GitHubUpdateUiState.ReleaseReady -> {
                            val rel = state.release
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val buildSuffix = rel.remoteVersionCode?.let { " • build $it" }.orEmpty()
                                    Text(
                                        text = if (rel.isUpdateAvailable) {
                                            "Pembaruan tersedia: ${rel.tagName}$buildSuffix (${rel.repoFullName})"
                                        } else {
                                            "Versi GitHub terbaru: ${rel.tagName}$buildSuffix — aplikasi sudah terbaru"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (rel.isUpdateAvailable) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (rel.body.isNotBlank()) {
                                        Text(
                                            text = rel.body.take(260),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (!rel.apkBrowserDownloadUrl.isNullOrBlank() || !rel.apkApiAssetUrl.isNullOrBlank()) {
                                            Button(
                                                onClick = { viewModel.downloadAndInstallGitHubUpdate(rel, githubTokenInput) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("btn_install_github_apk")
                                            ) {
                                                Icon(ImageVector.vectorResource(R.drawable.ic_cloud_download), contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.size(6.dp))
                                                Text("Unduh & Pasang")
                                            }
                                        }
                                        if (rel.htmlUrl.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { viewModel.openGitHubReleaseInBrowser(rel.htmlUrl) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(ImageVector.vectorResource(R.drawable.ic_open_in_new), contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.size(6.dp))
                                                Text("Lihat Rilis")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        is GitHubUpdateUiState.Downloading -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Mengunduh ${state.release.apkAssetName ?: "APK"} (${state.progressPct}%)...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                LinearProgressIndicator(
                                    progress = { (state.progressPct / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        is GitHubUpdateUiState.NeedsUnknownSourcePermission -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "APK sudah diunduh! Izinkan 'Instal aplikasi yang tidak dikenal' untuk A.S.U lalu pasang.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { viewModel.permissionsController.openUnknownAppSourcesSettings() },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Buka Izin Instal")
                                        }
                                        Button(
                                            onClick = { viewModel.retryPendingApkInstall(state.release) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Pasang Sekarang")
                                        }
                                    }
                                }
                            }
                        }

                        is GitHubUpdateUiState.SignatureMismatch -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Tanda Tangan APK Berbeda (Bentrok dengan Versi Terpasang)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = "Versi lama di HP memakai kunci berbeda (SHA-256: ${state.installedSha256.take(17)}... vs APK baru: ${state.downloadedSha256.take(17)}...), sehingga Android melarang menimpa langsung.\n\nSolusi 1 kali saja: (1) Tekan 'Unduh di Browser' agar APK tersimpan di folder Download, (2) Tekan 'Info Aplikasi' lalu Uninstall versi lama, (3) Pasang APK yang diunduh. Mulai versi ini dan seterusnya, update akan langsung menimpa tanpa uninstall!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (state.release.htmlUrl.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { viewModel.openGitHubReleaseInBrowser(state.release.htmlUrl) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Unduh di Browser")
                                            }
                                        }
                                        Button(
                                            onClick = { viewModel.openAppDetailsForUninstall() },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Info Aplikasi")
                                        }
                                    }
                                }
                            }
                        }

                        is GitHubUpdateUiState.InstallerOpened -> {
                            Text(
                                text = "Installer Android dibuka untuk ${state.release.tagName}. Ikuti konfirmasi instalasi sistem.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        is GitHubUpdateUiState.Error -> {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Section: Export & Import Settings (Zero-Permission SAF)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_save),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ekspor & Impor Pengaturan",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Simpan cadangan atau pindahkan konfigurasi ke perangkat lain dalam format JSON",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Mencakup karakter & ukuran orb, suara/TTS, gaya persona, mode otak AI & model, tombol remap, mode headset, notifikasi, dan konfigurasi GitHub.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sertakan API Key & Token GitHub",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (includeSensitiveInExport) {
                                        "Peringatan: API Key AI & Token GitHub akan ikut ditulis ke file JSON."
                                    } else {
                                        "Aman dibagikan: API Key & Token GitHub dikosongkan saat ekspor."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (includeSensitiveInExport) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Switch(
                                checked = includeSensitiveInExport,
                                onCheckedChange = { includeSensitiveInExport = it },
                                modifier = Modifier.testTag("switch_include_sensitive_backup")
                            )
                        }
                    }

                    val isWorking = settingsBackupStatus is SettingsBackupUiStatus.Working
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.clearSettingsBackupStatus()
                                val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                                exportSettingsLauncher.launch("asu-settings-$stamp.json")
                            },
                            enabled = !isWorking,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("btn_export_settings")
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_file_upload),
                                contentDescription = "Ekspor pengaturan",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Ekspor JSON")
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.clearSettingsBackupStatus()
                                importSettingsLauncher.launch(
                                    arrayOf("application/json", "text/plain", "*/*")
                                )
                            },
                            enabled = !isWorking,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("btn_import_settings")
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_file_download),
                                contentDescription = "Impor pengaturan",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Impor JSON")
                        }
                    }

                    when (val status = settingsBackupStatus) {
                        SettingsBackupUiStatus.Idle -> Unit
                        is SettingsBackupUiStatus.Working -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = status.message,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        is SettingsBackupUiStatus.Success -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = status.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        is SettingsBackupUiStatus.Error -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = status.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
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
private fun PermissionRowItem(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge)
            }
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else ImageVector.vectorResource(R.drawable.ic_radio_button_unchecked),
                contentDescription = actionLabel,
                tint = if (granted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
