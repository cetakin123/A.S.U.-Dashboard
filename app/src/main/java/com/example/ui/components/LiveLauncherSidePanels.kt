package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.core.OrbCharacter
import com.example.core.OrbMood
import com.example.device.BluetoothPhoneStatus
import com.example.device.DetectedNotification
import com.example.device.InstalledAppInfo

@Composable
internal fun LeftAppAccessPanel(
    visible: Boolean,
    isCompactRail: Boolean,
    leftApps: List<InstalledAppInfo>,
    btStatus: BluetoothPhoneStatus,
    notification: DetectedNotification?,
    onToggleVisible: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenMusic: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onReadAloud: () -> Unit,
    onOpenReply: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.CenterStart) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
        ) {
            val panelWidth = if (isCompactRail) 72.dp else 184.dp
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xBA090B14),
                modifier = Modifier
                    .width(panelWidth)
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                    .testTag("left_app_panel")
            ) {
                Column(
                    modifier = Modifier
                        .padding(8.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (isCompactRail) Arrangement.Center else Arrangement.SpaceBetween
                    ) {
                        if (!isCompactRail) {
                            Text(
                                text = "Navigasi & Media",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleVisible,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_toggle_left_panel")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Sembunyikan panel app kiri",
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    SidePanelSystemAppButton(
                        icon = Icons.Filled.Navigation,
                        label = "Maps",
                        tint = Color(0xFF34D399),
                        compact = isCompactRail,
                        onClick = onOpenMaps,
                        modifier = Modifier.testTag("btn_live_nav_maps")
                    )

                    SidePanelSystemAppButton(
                        icon = Icons.Filled.MusicNote,
                        label = "Musik",
                        tint = Color(0xFF60A5FA),
                        compact = isCompactRail,
                        onClick = onOpenMusic,
                        modifier = Modifier.testTag("btn_live_music")
                    )

                    leftApps.forEachIndexed { idx, app ->
                        SidePanelInstalledAppButton(
                            app = app,
                            compact = isCompactRail,
                            onClick = { onLaunchApp(app) },
                            modifier = Modifier.testTag("btn_dock_app_$idx")
                        )
                    }

                    // Compact BT Phone Notification strip
                    BtCompactNotifSection(
                        compact = isCompactRail,
                        btStatus = btStatus,
                        notification = notification,
                        onReadAloud = onReadAloud,
                        onOpenReply = onOpenReply
                    )
                }
            }
        }

        if (!visible) {
            CollapsedEdgeHandle(
                isLeftSide = true,
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Tampilkan panel app kiri",
                onClick = onToggleVisible,
                modifier = Modifier.testTag("btn_toggle_left_panel")
            )
        }
    }
}

@Composable
internal fun RightAppAccessPanel(
    visible: Boolean,
    isCompactRail: Boolean,
    rightApps: List<InstalledAppInfo>,
    isRecordingSkill: Boolean,
    recordedStepsCount: Int,
    onToggleVisible: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenDialer: () -> Unit,
    onToggleRecordSkill: () -> Unit,
    onOpenAllApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.CenterEnd) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        ) {
            val panelWidth = if (isCompactRail) 72.dp else 184.dp
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xBA090B14),
                modifier = Modifier
                    .width(panelWidth)
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                    .testTag("right_app_panel")
            ) {
                Column(
                    modifier = Modifier
                        .padding(8.dp)
                        .verticalScroll(rememberScrollState())
                        .testTag("cockpit_car_actions_card"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (isCompactRail) Arrangement.Center else Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onToggleVisible,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_toggle_right_panel")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Sembunyikan panel app kanan",
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (!isCompactRail) {
                            Text(
                                text = "Aplikasi Cepat",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp)
                            )
                        }
                    }

                    rightApps.forEachIndexed { offsetIdx, app ->
                        val dockIdx = offsetIdx + 2
                        SidePanelInstalledAppButton(
                            app = app,
                            compact = isCompactRail,
                            onClick = { onLaunchApp(app) },
                            modifier = Modifier.testTag("btn_dock_app_$dockIdx")
                        )
                    }

                    SidePanelSystemAppButton(
                        icon = Icons.Filled.Call,
                        label = "Telepon",
                        tint = Color(0xFFC084FC),
                        compact = isCompactRail,
                        onClick = onOpenDialer,
                        modifier = Modifier.testTag("btn_live_phone_dialer")
                    )

                    SidePanelSystemAppButton(
                        icon = if (isRecordingSkill) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                        label = if (isRecordingSkill) "Simpan ($recordedStepsCount)" else "Rekam Skill",
                        tint = if (isRecordingSkill) Color(0xFFFB7185) else Color(0xFFFBBF24),
                        highlighted = isRecordingSkill,
                        compact = isCompactRail,
                        onClick = onToggleRecordSkill,
                        modifier = Modifier.testTag("btn_live_record_skill")
                    )

                    SidePanelSystemAppButton(
                        icon = Icons.Filled.Apps,
                        label = "Semua App",
                        tint = Color(0xFF00E5FF),
                        compact = isCompactRail,
                        onClick = onOpenAllApps,
                        modifier = Modifier.testTag("btn_open_all_apps")
                    )
                }
            }
        }

        if (!visible) {
            CollapsedEdgeHandle(
                isLeftSide = false,
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Tampilkan panel app kanan",
                onClick = onToggleVisible,
                modifier = Modifier.testTag("btn_toggle_right_panel")
            )
        }
    }
}

@Composable
private fun CollapsedEdgeHandle(
    isLeftSide: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = if (isLeftSide) {
        RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 20.dp, bottomEnd = 20.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 12.dp, bottomEnd = 12.dp)
    }
    Surface(
        shape = shape,
        color = Color(0xB30B0E17),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = 48.dp)
            .heightIn(min = 56.dp)
            .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.38f), shape)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Apps,
                contentDescription = null,
                tint = Color(0xFF00E5FF),
                modifier = Modifier.size(16.dp)
            )
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SidePanelSystemAppButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    compact: Boolean,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) Color(0x55EF4444) else Color(0x99161D2F),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .border(
                width = 1.dp,
                color = if (highlighted) Color(0xFFFB7185).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp)
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        if (compact) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.94f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SidePanelInstalledAppButton(
    app: InstalledAppInfo,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconBitmap = rememberAppIconBitmap(app.packageName, iconSizeDp = 24.dp)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0x99161D2F),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        if (compact) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = "Buka ${app.label}",
                        modifier = Modifier.size(24.dp)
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
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = "Buka ${app.label}",
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF28354E),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = app.label.take(2).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.94f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BtCompactNotifSection(
    compact: Boolean,
    btStatus: BluetoothPhoneStatus,
    notification: DetectedNotification?,
    onReadAloud: () -> Unit,
    onOpenReply: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0x99101829),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (btStatus.isPhoneConnected || notification?.isFromBluetoothPhone == true) {
                    Color(0xFF38BDF8).copy(alpha = 0.42f)
                } else {
                    Color.White.copy(alpha = 0.08f)
                },
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("cockpit_bt_notif_card")
    ) {
        if (compact) {
            Column(
                modifier = Modifier.padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(
                    onClick = onReadAloud,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_bt_read_notif")
                ) {
                    Icon(
                        imageVector = Icons.Filled.VolumeUp,
                        contentDescription = "Bacakan notifikasi HP",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onOpenReply,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_bt_reply_notif")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = "Balas notifikasi HP",
                        tint = Color(0xFFA855F7),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BluetoothConnected,
                        contentDescription = "Notif HP Bluetooth",
                        tint = if (btStatus.isPhoneConnected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = notification?.title ?: btStatus.connectedPhoneName ?: "Notif BT Siaga",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF1E293B),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onReadAloud)
                            .testTag("btn_bt_read_notif")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VolumeUp,
                                contentDescription = "Bacakan notifikasi HP",
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text("Baca", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF1E293B),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenReply)
                            .testTag("btn_bt_reply_notif")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Reply,
                                contentDescription = "Balas notifikasi HP",
                                tint = Color(0xFFA855F7),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text("Balas", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AllAppsDrawerOverlay(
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
                                            .size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = if (isPinned) "Lepas dari Panel" else "Sematkan ke Panel",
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
internal fun BtQuickReplyOverlay(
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
internal fun LiveBottomMiniAimWindow(
    isCameraExpandedFull: Boolean,
    useFrontCamera: Boolean,
    hasCameraFrame: Boolean,
    showControls: Boolean,
    character: OrbCharacter,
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

@Composable
private fun rememberAppIconBitmap(packageName: String, iconSizeDp: Dp): ImageBitmap? {
    val context = LocalContext.current
    val density = LocalDensity.current
    val px = with(density) { iconSizeDp.roundToPx().coerceIn(24, 96) }
    return remember(packageName, px) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toBitmap(width = px, height = px).asImageBitmap()
        }.getOrNull()
    }
}
