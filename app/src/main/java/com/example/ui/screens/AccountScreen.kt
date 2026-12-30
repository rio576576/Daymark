package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.AttendanceUiState
import com.example.ui.components.AutoSlashAcademicFields
import com.example.ui.components.RollCallStudentIdCard
import com.example.ui.components.formatWelcomeGreeting
import com.example.ui.components.joinAcademicParts
import com.example.ui.components.rollCallFieldColors
import com.example.ui.components.splitAcademicParts
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrickClay
import com.example.ui.theme.BrickClayDeep
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.EspressoMid
import com.example.ui.theme.MossSage
import com.example.ui.theme.MossSageDeep
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.TerracottaDeep
import com.example.ui.theme.TerracottaGold
import com.example.ui.theme.UmberDivider
import java.util.Locale

@Composable
fun AccountScreen(
    state: AttendanceUiState,
    hasLocationPermission: Boolean,
    onEditProfile: (name: String, institutionType: String, institutionName: String, gradeOrYear: String) -> Unit,
    onShuffleIdDesign: () -> Unit,
    onDeleteAccount: () -> Unit,
    onPinCampusLocation: (radiusMeters: Int) -> Unit,
    onCheckCampusArrival: () -> Unit,
    onUpdateLocationSettings: (radiusMeters: Int, autoEnabled: Boolean) -> Unit,
    onClearCampusLocation: () -> Unit,
    onOpenTasksTab: () -> Unit,
    onOpenCalendarTab: () -> Unit,
    onOpenSubjectsTab: () -> Unit,
    onOpenSyncTab: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onReplaySetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = state.profile
    var radiusSlider by remember(profile.campusRadiusMeters) { mutableFloatStateOf(profile.campusRadiusMeters.toFloat()) }
    var pendingAction by remember { mutableStateOf<String?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            when (pendingAction) {
                "pin" -> onPinCampusLocation(radiusSlider.toInt())
                "check" -> onCheckCampusArrival()
            }
        }
        pendingAction = null
    }

    val isIdBackedUpToDrive = state.syncSettings.isDriveConnected && state.pendingCount == 0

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
                text = formatWelcomeGreeting(profile.studentName),
                style = MaterialTheme.typography.headlineLarge,
                color = BoneWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "My Account & Settings",
                style = MaterialTheme.typography.bodySmall,
                color = StoneMuted
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Daymark Student ID Card (unlocked — edit & shuffle anytime)
            item(key = "profile_card") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RollCallStudentIdCard(
                        studentName = profile.studentName,
                        institutionType = profile.institutionType,
                        institutionName = profile.institutionName,
                        gradeOrYear = profile.gradeOrYear,
                        idCode = profile.studentIdCode,
                        designIndex = profile.idCardDesignIndex,
                        modifier = Modifier.testTag("account_id_card")
                    )

                    // Edit Details + Shuffle Card Design actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("account_edit_profile_button")
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Profile", color = BoneWhite, style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onShuffleIdDesign,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("account_shuffle_card_button")
                        ) {
                            Icon(
                                Icons.Rounded.Shuffle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shuffle Card", color = BoneWhite, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Surface(
                        onClick = onOpenSyncTab,
                        shape = RoundedCornerShape(14.dp),
                        color = if (isIdBackedUpToDrive) MossSageDeep else TerracottaDeep.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            if (isIdBackedUpToDrive) MossSage.copy(alpha = 0.4f) else TerracottaGold.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("account_id_drive_status")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isIdBackedUpToDrive) Icons.Rounded.CloudDone else if (state.syncSettings.isDriveConnected) Icons.Rounded.CloudSync else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = if (isIdBackedUpToDrive) MossSage else TerracottaGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when {
                                        isIdBackedUpToDrive -> "Saved to Google Drive"
                                        state.syncSettings.isDriveConnected -> "${state.pendingCount} pending sync"
                                        else -> "Connect Drive to back up your ID"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isIdBackedUpToDrive) MossSage else BoneWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = if (isIdBackedUpToDrive) MossSage else TerracottaGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Campus Location Auto-Tracking Card
            item(key = "location_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = EspressoLow,
                    border = BorderStroke(
                        1.dp,
                        if (profile.hasCampusLocation && profile.locationAutoCheckInEnabled) MossSage.copy(alpha = 0.45f) else UmberDivider
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (profile.hasCampusLocation) MossSageDeep else EspressoHigh)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = if (profile.hasCampusLocation) MossSage else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column {
                                    Text("Campus Auto-Check", style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                    Text(
                                        text = if (profile.hasCampusLocation) {
                                            String.format(Locale.US, "Pinned · %.4f, %.4f", profile.campusLatitude, profile.campusLongitude)
                                        } else {
                                            "Auto-mark Present when you reach ${profile.institutionName.ifBlank { profile.institutionType }}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StoneMuted
                                    )
                                }
                            }
                            if (profile.hasCampusLocation) {
                                Switch(
                                    checked = profile.locationAutoCheckInEnabled,
                                    onCheckedChange = { onUpdateLocationSettings(radiusSlider.toInt(), it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianBlack,
                                        checkedTrackColor = MossSage,
                                        uncheckedThumbColor = StoneMuted,
                                        uncheckedTrackColor = EspressoHigh
                                    )
                                )
                            }
                        }

                        if (state.locationStatusText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (state.isInsideCampus) MossSageDeep else EspressoHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    if (state.isCheckingLocation) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = state.locationStatusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (state.isInsideCampus) MossSage else BoneWhite
                                    )
                                }
                            }
                        }

                        if (profile.hasCampusLocation) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Arrival Radius", style = MaterialTheme.typography.labelMedium, color = StoneMuted)
                                    Text("${radiusSlider.toInt()} m", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = radiusSlider,
                                    onValueChange = { radiusSlider = it },
                                    onValueChangeFinished = {
                                        onUpdateLocationSettings(radiusSlider.toInt(), profile.locationAutoCheckInEnabled)
                                    },
                                    valueRange = 100f..500f,
                                    steps = 7,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = EspressoHigh
                                    )
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (hasLocationPermission) {
                                        onPinCampusLocation(radiusSlider.toInt())
                                    } else {
                                        pendingAction = "pin"
                                        locationPermLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                enabled = !state.isCheckingLocation,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pin_campus_button")
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (profile.hasCampusLocation) "Update Pin" else "Pin Campus")
                            }

                            if (profile.hasCampusLocation) {
                                Surface(
                                    onClick = {
                                        if (hasLocationPermission) {
                                            onCheckCampusArrival()
                                        } else {
                                            pendingAction = "check"
                                            locationPermLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = EspressoHigh,
                                    border = BorderStroke(1.dp, UmberDivider),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("check_location_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                        Text("Check Now", style = MaterialTheme.typography.labelLarge, color = BoneWhite)
                                    }
                                }
                            }
                        }

                        if (profile.hasCampusLocation) {
                            TextButton(onClick = onClearCampusLocation) {
                                Text("Remove saved campus pin", color = BrickClay, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            item(key = "quick_tools_header") {
                Text(
                    "TOOLS & SHORTCUTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = StoneMuted,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                )
            }

            item(key = "quick_tools_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = EspressoLow,
                    border = BorderStroke(1.dp, UmberDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        AccountOptionRow(
                            icon = Icons.Rounded.TaskAlt,
                            title = "Task Manager",
                            subtitle = if (state.openTasksCount > 0) "${state.openTasksCount} open tasks" else "Add homework, labs & reminders",
                            onClick = onOpenTasksTab,
                            testTag = "account_open_tasks"
                        )
                        AccountDivider()
                        AccountOptionRow(
                            icon = Icons.Rounded.CalendarMonth,
                            title = "Calendar & Events",
                            subtitle = "${state.events.size} marked events",
                            onClick = onOpenCalendarTab,
                            testTag = "account_open_calendar"
                        )
                        AccountDivider()
                        AccountOptionRow(
                            icon = Icons.Rounded.Book,
                            title = "Subjects & Classes",
                            subtitle = "${state.subjects.size} classes tracked",
                            onClick = onOpenSubjectsTab,
                            testTag = "account_open_subjects"
                        )
                        AccountDivider()
                        AccountOptionRow(
                            icon = if (state.syncSettings.isDriveConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                            iconTint = if (state.syncSettings.isDriveConnected) MossSage else MaterialTheme.colorScheme.primary,
                            title = "Google Drive Sync & Backup",
                            subtitle = if (state.syncSettings.isDriveConnected) "Connected · ${state.pendingCount} queued" else "Connect Drive or inspect sync logs",
                            onClick = onOpenSyncTab,
                            testTag = "account_open_sync"
                        )
                    }
                }
            }

            item(key = "other_options_header") {
                Text(
                    "DATA & OTHER OPTIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = StoneMuted,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                )
            }

            item(key = "other_options_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = EspressoLow,
                    border = BorderStroke(1.dp, UmberDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        AccountOptionRow(
                            icon = Icons.Rounded.Download,
                            title = "Export CSV Report",
                            subtitle = "Attendance, subjects, events & tasks spreadsheet",
                            onClick = onExportCsv,
                            testTag = "account_export_csv"
                        )
                        AccountDivider()
                        AccountOptionRow(
                            icon = Icons.Rounded.Download,
                            title = "Save Local JSON Backup",
                            subtitle = "Create a full offline backup file",
                            onClick = onExportJsonBackup,
                            testTag = "account_export_json"
                        )
                        AccountDivider()
                        AccountOptionRow(
                            icon = Icons.Rounded.FileUpload,
                            title = "Restore / Import Backup",
                            subtitle = "Merge a saved Daymark JSON file",
                            onClick = onImportJsonBackup,
                            testTag = "account_import_json"
                        )
                        AccountDivider()
                        AccountOptionRow(
                            icon = Icons.Rounded.RestartAlt,
                            iconTint = StoneMuted,
                            title = "Replay Setup Wizard",
                            subtitle = "Walk through profile, goal & reminder setup again",
                            onClick = onReplaySetup,
                            testTag = "account_replay_setup"
                        )
                    }
                }
            }

            // Delete Account section
            item(key = "delete_account_card") {
                Surface(
                    onClick = { showDeleteDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    color = BrickClayDeep.copy(alpha = 0.48f),
                    border = BorderStroke(1.dp, BrickClay.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_delete_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = "Delete account",
                            tint = BrickClay,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Delete Account",
                                style = MaterialTheme.typography.titleSmall,
                                color = BrickClay,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Remove your profile, ID card, and all local data",
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = BrickClay
                        )
                    }
                }
            }

            item(key = "about_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EspressoLow,
                    border = BorderStroke(1.dp, UmberDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = StoneMuted)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daymark · Version 1.0", style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                            Text(
                                "${state.dayLogs.size} days · ${state.subjects.size} subjects · ${state.events.size} events · ${state.tasks.size} tasks stored offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(92.dp)) }
        }
    }

    if (showEditDialog) {
        val parts = remember(profile.gradeOrYear) { splitAcademicParts(profile.gradeOrYear) }
        var name by remember { mutableStateOf(profile.studentName) }
        var instType by remember { mutableStateOf(profile.institutionType.ifBlank { "College" }) }
        var instName by remember { mutableStateOf(profile.institutionName) }
        var p1 by remember { mutableStateOf(parts.first) }
        var p2 by remember { mutableStateOf(parts.second) }
        var p3 by remember { mutableStateOf(parts.third) }
        val valid = name.isNotBlank() && instName.isNotBlank() && p1.isNotBlank() && p2.isNotBlank() &&
            (instType != "College" || p3.isNotBlank())

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = EspressoMid,
            titleContentColor = BoneWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Edit Profile", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("College" to Icons.Rounded.School, "School" to Icons.Rounded.MenuBook).forEach { (type, icon) ->
                            val selected = instType == type
                            Surface(
                                onClick = { instType = type },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else EspressoLow,
                                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else UmberDivider),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        icon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else StoneMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(type, style = MaterialTheme.typography.labelLarge, color = BoneWhite)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Your Name") },
                        singleLine = true,
                        colors = rollCallFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = instName,
                        onValueChange = { instName = it },
                        label = { Text("$instType Name") },
                        singleLine = true,
                        colors = rollCallFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    AutoSlashAcademicFields(
                        institutionType = instType,
                        part1 = p1,
                        part2 = p2,
                        part3 = p3,
                        onPart1Change = { p1 = it },
                        onPart2Change = { p2 = it },
                        onPart3Change = { p3 = it }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel", color = StoneMuted)
                }
            },
            confirmButton = {
                Button(
                    enabled = valid,
                    onClick = {
                        onEditProfile(name, instType, instName, joinAcademicParts(instType, p1, p2, p3))
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("save_profile_edit_button")
                ) {
                    Text("Save")
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = EspressoMid,
            titleContentColor = BoneWhite,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = BrickClay,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = { Text("Delete Account?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "This removes your Daymark profile, ID card, attendance records, tasks, and events from this device and returns you to setup.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StoneMuted
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier.testTag("cancel_delete_account_button")
                ) {
                    Text("Cancel", color = StoneMuted)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrickClay,
                        contentColor = BoneWhite
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("Delete")
                }
            }
        )
    }
}

@Composable
private fun AccountOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    iconTint: androidx.compose.ui.graphics.Color? = null
) {
    Surface(
        onClick = onClick,
        color = EspressoLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint ?: MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = StoneMuted)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = StoneMuted)
        }
    }
}

@Composable
private fun AccountDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(UmberDivider.copy(alpha = 0.65f))
    )
}
