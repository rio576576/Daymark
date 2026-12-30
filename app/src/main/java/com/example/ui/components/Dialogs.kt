package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CalendarEventEntity
import com.example.data.local.SubjectEntity
import com.example.data.model.DayAttendanceStatus
import com.example.data.model.EventCategory
import com.example.data.model.StudentProfile
import com.example.data.model.WeekDayLabels
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrickClay
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.EspressoMid
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StoneSubtle
import com.example.ui.theme.TaupeOutline
import com.example.ui.theme.UmberDivider
import com.example.util.DateUtils

@Composable
fun rollCallFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = TaupeOutline,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = StoneMuted,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedTextColor = BoneWhite,
    unfocusedTextColor = BoneWhite,
    focusedContainerColor = EspressoLow,
    unfocusedContainerColor = EspressoLow
)

@Composable
fun MorningCheckInPopup(
    institutionLabel: String,
    targetPercentage: Int,
    reminderTimeLabel: String,
    currentStreak: Int,
    onMark: (DayAttendanceStatus) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoMid,
        titleContentColor = BoneWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "$reminderTimeLabel Check-In",
                        style = MaterialTheme.typography.titleLarge,
                        color = BoneWhite
                    )
                    Text(
                        text = "Going to $institutionLabel today?",
                        style = MaterialTheme.typography.bodySmall,
                        color = StoneMuted
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (currentStreak > 0) {
                        "Keep your $currentStreak-day streak going and stay above $targetPercentage%."
                    } else {
                        "Tap once to log today's attendance. It saves offline and syncs when online."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = StoneMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayAttendanceStatus.entries.take(2).forEach { st ->
                        Surface(
                            onClick = { onMark(st) },
                            shape = RoundedCornerShape(14.dp),
                            color = dayStatusContainer(st),
                            border = BorderStroke(1.dp, dayStatusColor(st).copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("popup_mark_${st.code.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = st.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = dayStatusColor(st),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayAttendanceStatus.entries.drop(2).forEach { st ->
                        Surface(
                            onClick = { onMark(st) },
                            shape = RoundedCornerShape(14.dp),
                            color = dayStatusContainer(st),
                            border = BorderStroke(1.dp, dayStatusColor(st).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("popup_mark_${st.code.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = st.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = dayStatusColor(st)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Remind me later", color = StoneMuted)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoSourceSheet(
    onDismiss: () -> Unit,
    onPickFromGallery: () -> Unit,
    onTakePhotoWithCamera: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = EspressoMid,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Add Cover Photo",
                style = MaterialTheme.typography.titleLarge,
                color = BoneWhite
            )
            Text(
                text = "Gallery uses Android's private Photo Picker with zero storage permission.",
                style = MaterialTheme.typography.bodySmall,
                color = StoneMuted
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                onClick = {
                    onDismiss()
                    onPickFromGallery()
                },
                shape = RoundedCornerShape(16.dp),
                color = EspressoLow,
                border = BorderStroke(1.dp, UmberDivider),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("photo_source_gallery")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("Choose from Gallery", style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                        Text("No storage permission required", style = MaterialTheme.typography.bodySmall, color = StoneSubtle)
                    }
                }
            }
            Surface(
                onClick = {
                    onDismiss()
                    onTakePhotoWithCamera()
                },
                shape = RoundedCornerShape(16.dp),
                color = EspressoLow,
                border = BorderStroke(1.dp, UmberDivider),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("photo_source_camera")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column {
                        Text("Take a Photo", style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                        Text("Requests Camera permission", style = MaterialTheme.typography.bodySmall, color = StoneSubtle)
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditSubjectDialog(
    initial: SubjectEntity? = null,
    selectedPhotoPath: String?,
    onRequestPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, code: String, room: String, weekdaysMask: Int, accentKey: String, photoPath: String?) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var room by remember { mutableStateOf(initial?.roomOrTeacher ?: "") }
    var weekdaysMask by remember { mutableIntStateOf(initial?.weekdaysMask ?: 0b0011111) }
    var accentKey by remember { mutableStateOf(initial?.accentKey ?: "sand") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoMid,
        titleContentColor = BoneWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(if (initial == null) "Add Subject" else "Edit Subject", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                CoverPhotoSelectorField(
                    photoPath = selectedPhotoPath,
                    label = "Subject cover photo",
                    onPickClick = onRequestPhoto,
                    onClearClick = onClearPhoto
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subject Name") },
                    placeholder = { Text("e.g. Data Structures") },
                    singleLine = true,
                    colors = rollCallFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_name_input")
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Code (optional)") },
                    placeholder = { Text("e.g. CS-201") },
                    singleLine = true,
                    colors = rollCallFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room or Professor (optional)") },
                    singleLine = true,
                    colors = rollCallFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Class Days", style = MaterialTheme.typography.labelMedium, color = StoneMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    WeekDayLabels.forEachIndexed { idx, letter ->
                        val bit = 1 shl idx
                        val active = (weekdaysMask and bit) != 0
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.primary else EspressoLow)
                                .clickable {
                                    weekdaysMask = if (active) weekdaysMask and bit.inv() else weekdaysMask or bit
                                }
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (active) ObsidianBlack else StoneMuted
                            )
                        }
                    }
                }
                Text("Accent Tone", style = MaterialTheme.typography.labelMedium, color = StoneMuted)
                AccentColorDotRow(selectedKey = accentKey, onSelect = { accentKey = it })
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = StoneMuted) }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), code.trim(), room.trim(), weekdaysMask, accentKey, selectedPhotoPath) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("save_subject_button")
            ) {
                Text(if (initial == null) "Add" else "Save")
            }
        }
    )
}

@Composable
fun AddEditEventDialog(
    initial: CalendarEventEntity? = null,
    defaultDate: String,
    selectedPhotoPath: String?,
    onRequestPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (title: String, category: EventCategory, date: String, timeLabel: String, desc: String, photoPath: String?) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var category by remember { mutableStateOf(initial?.let { EventCategory.fromCode(it.category) } ?: EventCategory.EVENT) }
    var date by remember { mutableStateOf(initial?.date ?: defaultDate) }
    var timeLabel by remember { mutableStateOf(initial?.timeLabel ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoMid,
        titleContentColor = BoneWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(if (initial == null) "New Calendar Event" else "Edit Event", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                CoverPhotoSelectorField(
                    photoPath = selectedPhotoPath,
                    label = "Event photo cover",
                    onPickClick = onRequestPhoto,
                    onClearClick = onClearPhoto
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event Title") },
                    placeholder = { Text("e.g. Midterm Exam, Tech Fest") },
                    singleLine = true,
                    colors = rollCallFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_title_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EventCategory.entries.forEach { cat ->
                        val active = category == cat
                        val col = eventCategoryColor(cat)
                        Surface(
                            onClick = { category = cat },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) col.copy(alpha = 0.2f) else EspressoLow,
                            border = BorderStroke(1.dp, if (active) col else UmberDivider),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(cat.label, style = MaterialTheme.typography.labelMedium, color = if (active) col else StoneMuted)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        color = EspressoLow,
                        border = BorderStroke(1.dp, TaupeOutline),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text("Date", style = MaterialTheme.typography.labelSmall, color = StoneMuted)
                            Text(DateUtils.formatShortLabel(date), style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                        }
                    }
                    OutlinedTextField(
                        value = timeLabel,
                        onValueChange = { timeLabel = it },
                        label = { Text("Time") },
                        placeholder = { Text("10:30 AM") },
                        singleLine = true,
                        colors = rollCallFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes / Venue (optional)") },
                    minLines = 2,
                    maxLines = 3,
                    colors = rollCallFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = StoneMuted) }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim(), category, date, timeLabel.trim(), description.trim(), selectedPhotoPath) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("save_event_button")
            ) {
                Text(if (initial == null) "Mark Event" else "Save")
            }
        }
    )

    if (showDatePicker) {
        EarthDatePickerDialog(
            initialIsoDate = date,
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                date = it
                showDatePicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeDashboardSheet(
    profile: StudentProfile,
    onDismiss: () -> Unit,
    onAccentChange: (String) -> Unit,
    onTargetChange: (Int) -> Unit,
    onReminderChange: (Boolean, Int, Int) -> Unit,
    onWidgetsChange: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onUpdateProfileBasics: (name: String, type: String, institution: String, grade: String) -> Unit,
    onPreviewPopup: () -> Unit,
    onReplaySetup: () -> Unit
) {
    var targetSlider by remember(profile.targetPercentage) { mutableFloatStateOf(profile.targetPercentage.toFloat()) }
    var studentName by remember(profile.studentName) { mutableStateOf(profile.studentName) }
    var institution by remember(profile.institutionName) { mutableStateOf(profile.institutionName) }
    var grade by remember(profile.gradeOrYear) { mutableStateOf(profile.gradeOrYear) }
    var reminderHour by remember(profile.reminderHour) { mutableIntStateOf(profile.reminderHour) }
    var reminderMinute by remember(profile.reminderMinute) { mutableIntStateOf(profile.reminderMinute) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = EspressoMid,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Customize Dashboard", style = MaterialTheme.typography.headlineMedium, color = BoneWhite)

            Text("Earth Accent Color", style = MaterialTheme.typography.labelMedium, color = StoneMuted)
            AccentColorDotRow(selectedKey = profile.accentKey, onSelect = onAccentChange)

            // Target Attendance Slider
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EspressoLow,
                border = BorderStroke(1.dp, UmberDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Minimum Goal", style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                        Text(
                            "${targetSlider.toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = targetSlider,
                        onValueChange = { targetSlider = it },
                        onValueChangeFinished = { onTargetChange(targetSlider.toInt()) },
                        valueRange = 50f..95f,
                        steps = 8,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = EspressoHigh
                        )
                    )
                }
            }

            // Reminder Controls
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EspressoLow,
                border = BorderStroke(1.dp, UmberDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Popup Reminder", style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                            Text(
                                DateUtils.formatTime12h(reminderHour, reminderMinute),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Switch(
                            checked = profile.reminderEnabled,
                            onCheckedChange = { onReminderChange(it, reminderHour, reminderMinute) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = StoneMuted,
                                uncheckedTrackColor = EspressoHigh
                            )
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(7 to 30, 8 to 0, 8 to 30, 9 to 0, 9 to 30, 10 to 0).forEach { (h, m) ->
                            val selected = reminderHour == h && reminderMinute == m
                            Surface(
                                onClick = {
                                    reminderHour = h
                                    reminderMinute = m
                                    onReminderChange(true, h, m)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else EspressoHigh,
                                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else UmberDivider),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        DateUtils.formatTime12h(h, m),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else StoneMuted
                                    )
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = {
                            onDismiss()
                            onPreviewPopup()
                        }
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Preview 9:00 AM Check-In Popup", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Dashboard Widget Visibility Toggles
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EspressoLow,
                border = BorderStroke(1.dp, UmberDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("Visible Cards", style = MaterialTheme.typography.labelMedium, color = StoneMuted, modifier = Modifier.padding(vertical = 6.dp))
                    WidgetToggleRow("Safe-to-Skip Meter", profile.showBunkMeter) {
                        onWidgetsChange(it, profile.showStreak, profile.showUpcomingEvents, profile.showSubjectsOverview, profile.showFocusNote)
                    }
                    WidgetToggleRow("7-Day Pulse & Streak", profile.showStreak) {
                        onWidgetsChange(profile.showBunkMeter, it, profile.showUpcomingEvents, profile.showSubjectsOverview, profile.showFocusNote)
                    }
                    WidgetToggleRow("Upcoming Events", profile.showUpcomingEvents) {
                        onWidgetsChange(profile.showBunkMeter, profile.showStreak, it, profile.showSubjectsOverview, profile.showFocusNote)
                    }
                    WidgetToggleRow("Today's Subjects", profile.showSubjectsOverview) {
                        onWidgetsChange(profile.showBunkMeter, profile.showStreak, profile.showUpcomingEvents, it, profile.showFocusNote)
                    }
                    WidgetToggleRow("Daily Focus Card", profile.showFocusNote) {
                        onWidgetsChange(profile.showBunkMeter, profile.showStreak, profile.showUpcomingEvents, profile.showSubjectsOverview, it)
                    }
                }
            }

            // Profile Quick Edit
            OutlinedTextField(
                value = studentName,
                onValueChange = { studentName = it },
                label = { Text("Your Name") },
                singleLine = true,
                colors = rollCallFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = institution,
                onValueChange = { institution = it },
                label = { Text("${profile.institutionType} Name") },
                singleLine = true,
                colors = rollCallFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = grade,
                onValueChange = { grade = it },
                label = { Text("Grade / Year / Semester") },
                singleLine = true,
                colors = rollCallFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onUpdateProfileBasics(studentName, profile.institutionType, institution, grade)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Save Changes")
                }
                Surface(
                    onClick = {
                        onDismiss()
                        onReplaySetup()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = EspressoHigh,
                    modifier = Modifier.height(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text("Replay Setup", style = MaterialTheme.typography.labelLarge, color = StoneMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = BoneWhite)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = StoneMuted,
                uncheckedTrackColor = EspressoHigh
            )
        )
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoMid,
        titleContentColor = BoneWhite,
        textContentColor = StoneMuted,
        shape = RoundedCornerShape(22.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = StoneMuted) }
        },
        confirmButton = {
            Surface(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                color = BrickClay,
                modifier = Modifier.height(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text("Delete", style = MaterialTheme.typography.labelLarge, color = ObsidianBlack)
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EarthDatePickerDialog(
    initialIsoDate: String,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = DateUtils.toEpochMillis(initialIsoDate)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = EspressoMid),
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        onDateSelected(DateUtils.fromEpochMillisUtc(millis))
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text("Select", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = StoneMuted) }
        }
    ) {
        DatePicker(
            state = pickerState,
            colors = DatePickerDefaults.colors(
                containerColor = EspressoMid,
                titleContentColor = StoneMuted,
                headlineContentColor = BoneWhite,
                weekdayContentColor = StoneSubtle,
                subheadContentColor = StoneMuted,
                dayContentColor = BoneWhite,
                selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                selectedDayContentColor = ObsidianBlack,
                todayContentColor = MaterialTheme.colorScheme.primary,
                todayDateBorderColor = MaterialTheme.colorScheme.primary,
                navigationContentColor = BoneWhite,
                dividerColor = UmberDivider,
                yearContentColor = BoneWhite,
                selectedYearContainerColor = EspressoHigh,
                selectedYearContentColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
