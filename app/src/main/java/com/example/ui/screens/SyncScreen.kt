package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToDrive
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SyncLogEntity
import com.example.data.model.SyncLogStatus
import com.example.data.model.SyncState
import com.example.ui.AttendanceUiState
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrickClay
import com.example.ui.theme.BrickClayDeep
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.EspressoMid
import com.example.ui.theme.MossSage
import com.example.ui.theme.MossSageDeep
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnWarmSand
import com.example.ui.theme.SandTaupe
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StoneSubtle
import com.example.ui.theme.TerracottaGold
import com.example.ui.theme.UmberDivider
import com.example.ui.theme.WarmSand
import com.example.util.DateUtils

@Composable
fun SyncScreen(
    state: AttendanceUiState,
    onConnectDrive: () -> Unit,
    onDisconnectDrive: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onExportCsv: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bannerPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_drive_sync_banner_1798632631254)
    } else {
        null
    }
    val settings = state.syncSettings

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = com.example.ui.components.formatWelcomeGreeting(state.profile.studentName),
                style = MaterialTheme.typography.headlineLarge,
                color = BoneWhite,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                text = "Drive Sync & Backup · offline-first",
                style = MaterialTheme.typography.bodySmall,
                color = StoneMuted
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Atmospheric Banner Card
            item(key = "sync_banner") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = EspressoMid,
                    border = BorderStroke(1.dp, UmberDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_drive_sync_banner_1798632631254,
                            contentDescription = stringResource(R.string.cd_sync_banner),
                            placeholder = bannerPreview,
                            error = bannerPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 7f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            ObsidianBlack.copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = if (state.networkStatus.isOnline) {
                                        "ONLINE · ${state.networkStatus.transportLabel.uppercase()}"
                                    } else {
                                        "OFFLINE MODE"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.networkStatus.isOnline) MossSage else SandTaupe
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (state.pendingCount == 0) {
                                        "All changes saved & clean"
                                    } else {
                                        "${state.pendingCount} changes queued locally"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BoneWhite
                                )
                            }
                            if (state.isSyncing) {
                                CircularProgressIndicator(
                                    color = WarmSand,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (state.networkStatus.isOnline) {
                                        Icons.Rounded.Wifi
                                    } else {
                                        Icons.Rounded.CloudOff
                                    },
                                    contentDescription = null,
                                    tint = if (state.networkStatus.isOnline) MossSage else SandTaupe
                                )
                            }
                        }
                    }
                }
            }

            // Google Drive Connection Card
            item(key = "drive_connection_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = EspressoLow,
                    border = BorderStroke(
                        1.dp,
                        when {
                            state.needsDriveReconnect -> BrickClay.copy(alpha = 0.6f)
                            settings.isDriveConnected -> MossSage.copy(alpha = 0.45f)
                            else -> UmberDivider
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            state.needsDriveReconnect -> BrickClayDeep
                                            settings.isDriveConnected -> MossSageDeep
                                            else -> EspressoHigh
                                        }
                                    )
                            ) {
                                Icon(
                                    imageVector = when {
                                        state.needsDriveReconnect -> Icons.Rounded.ErrorOutline
                                        settings.isDriveConnected -> Icons.Rounded.CloudDone
                                        else -> Icons.Rounded.AddToDrive
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        state.needsDriveReconnect -> BrickClay
                                        settings.isDriveConnected -> MossSage
                                        else -> WarmSand
                                    }
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (settings.isDriveConnected) {
                                        "Google Drive Connected"
                                    } else {
                                        "Link Google Drive"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BoneWhite
                                )
                                Text(
                                    text = if (settings.isDriveConnected) {
                                        settings.connectedEmail.ifBlank { "Folder: RollCall Attendance Backups" }
                                    } else {
                                        "Uses drive.file scope — only accesses Daymark backup files."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StoneMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (settings.isDriveConnected) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Last sync: ${DateUtils.formatLogTimestamp(settings.lastSyncEpochMs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = WarmSand
                            )
                            Text(
                                text = settings.lastSyncSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (!settings.isDriveConnected || state.needsDriveReconnect) {
                            Button(
                                onClick = onConnectDrive,
                                enabled = !state.isSyncing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WarmSand,
                                    contentColor = OnWarmSand
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("connect_drive_button")
                            ) {
                                Icon(Icons.Rounded.AddToDrive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (state.needsDriveReconnect) "Reconnect Google Drive" else "Connect Google Drive",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onSyncNow,
                                    enabled = !state.isSyncing,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WarmSand,
                                        contentColor = OnWarmSand
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sync_now_button")
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (state.isSyncing) "Syncing…" else "Sync Now")
                                }
                                Surface(
                                    onClick = onDisconnectDrive,
                                    shape = RoundedCornerShape(14.dp),
                                    color = EspressoHigh,
                                    border = BorderStroke(1.dp, UmberDivider),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("disconnect_drive_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Icon(Icons.Rounded.LinkOff, contentDescription = null, tint = StoneMuted, modifier = Modifier.size(18.dp))
                                        Text("Unlink", style = MaterialTheme.typography.labelLarge, color = StoneMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Archived RollCall Student IDs saved to Google Drive
            item(key = "issued_ids_archive") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EspressoLow,
                    border = BorderStroke(1.dp, UmberDivider),
                    modifier = Modifier.fillMaxWidth()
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Badge,
                                    contentDescription = null,
                                    tint = WarmSand,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Student IDs Saved in Drive",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BoneWhite
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = EspressoHigh
                            ) {
                                Text(
                                    text = "${state.issuedStudentIds.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WarmSand,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "Append-only archive synced to rollcall_student_ids.json in your Drive folder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted
                        )
                        if (state.issuedStudentIds.isEmpty()) {
                            Text(
                                text = "Created Daymark IDs will appear here once registered.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StoneSubtle
                            )
                        } else {
                            state.issuedStudentIds.take(10).forEach { idRow ->
                                val synced = idRow.syncState == SyncState.SYNCED.code
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = EspressoMid,
                                    border = BorderStroke(1.dp, UmberDivider),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${idRow.idCode} · ${idRow.studentName}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = BoneWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${idRow.institutionName} · ${idRow.designName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StoneMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(if (synced) MossSage else TerracottaGold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sync Preferences
            item(key = "sync_preferences") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EspressoLow,
                    border = BorderStroke(1.dp, UmberDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        SettingSwitchRow(
                            title = "Auto-sync when online",
                            subtitle = "Automatically push queued entries after reconnecting",
                            checked = settings.autoSyncEnabled,
                            onCheckedChange = onToggleAutoSync
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(UmberDivider)
                        )
                        SettingSwitchRow(
                            title = "Sync on Wi-Fi only",
                            subtitle = "Hold Drive uploads while on mobile data",
                            checked = settings.wifiOnlySync,
                            onCheckedChange = onToggleWifiOnly
                        )
                    }
                }
            }

            // Local Backup / Export Tools (Zero-permission SAF)
            item(key = "local_tools") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EspressoLow,
                    border = BorderStroke(1.dp, UmberDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Offline Backup & Export",
                            style = MaterialTheme.typography.titleMedium,
                            color = BoneWhite
                        )
                        Text(
                            text = "Export spreadsheets or move backups manually without internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackupActionTile(
                                label = "CSV Sheet",
                                icon = Icons.Rounded.TableChart,
                                onClick = onExportCsv,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_csv_button")
                            )
                            BackupActionTile(
                                label = "Save JSON",
                                icon = Icons.Rounded.Download,
                                onClick = onExportJsonBackup,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_json_button")
                            )
                            BackupActionTile(
                                label = "Import",
                                icon = Icons.Rounded.UploadFile,
                                onClick = onImportJsonBackup,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_json_button")
                            )
                        }
                    }
                }
            }

            // Sync Activity Log
            item(key = "sync_log_header") {
                Text(
                    text = "Sync Activity Log",
                    style = MaterialTheme.typography.titleMedium,
                    color = BoneWhite,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (state.syncLogs.isEmpty()) {
                item(key = "empty_logs") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EspressoLow,
                        border = BorderStroke(1.dp, UmberDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = StoneSubtle)
                            Text(
                                text = "Sync events, merges, and exports will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted
                            )
                        }
                    }
                }
            } else {
                items(state.syncLogs.take(20), key = { it.id }) { log ->
                    SyncLogRow(log = log)
                }
            }

            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = BoneWhite)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = StoneMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnWarmSand,
                checkedTrackColor = WarmSand,
                uncheckedThumbColor = StoneMuted,
                uncheckedTrackColor = EspressoHigh,
                uncheckedBorderColor = UmberDivider
            )
        )
    }
}

@Composable
private fun BackupActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = EspressoMid,
        border = BorderStroke(1.dp, UmberDivider),
        modifier = modifier.height(64.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = WarmSand, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = BoneWhite,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun SyncLogRow(log: SyncLogEntity) {
    val badgeColor = when (log.status) {
        SyncLogStatus.SUCCESS.code -> MossSage
        SyncLogStatus.OFFLINE.code -> TerracottaGold
        else -> BrickClay
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EspressoLow,
        border = BorderStroke(1.dp, UmberDivider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = log.direction,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = DateUtils.formatLogTimestamp(log.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = StoneSubtle
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = log.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = BoneWhite
                )
            }
        }
    }
}
