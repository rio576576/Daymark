package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CalendarEventEntity
import com.example.data.model.DayAttendanceStatus
import com.example.data.model.EventCategory
import com.example.ui.AttendanceUiState
import com.example.ui.components.AddEditEventDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.dayStatusColor
import com.example.ui.components.dayStatusContainer
import com.example.ui.components.eventCategoryColor
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrickClay
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.EspressoMid
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StoneSubtle
import com.example.ui.theme.UmberDivider
import com.example.util.DateUtils
import java.io.File

@Composable
fun CalendarEventsScreen(
    state: AttendanceUiState,
    onSelectDate: (String) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onMarkDay: (String, DayAttendanceStatus) -> Unit,
    onSaveEvent: (existingId: String?, title: String, category: EventCategory, date: String, timeLabel: String, desc: String, photoPath: String?) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onRequestPhoto: (onPicked: (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var deletingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var dialogPhotoPath by remember { mutableStateOf<String?>(null) }

    val gridCells = remember(state.calendarYear, state.calendarMonth) {
        DateUtils.monthGridDates(state.calendarYear, state.calendarMonth)
    }
    val eventsByDate = remember(state.events) {
        state.events.groupBy { it.date }
    }
    val selectedDayLog = state.dayLogMap[state.selectedDate]
    val selectedDayStatus = selectedDayLog?.let { DayAttendanceStatus.fromCode(it.status) }
    val selectedDayEvents = eventsByDate[state.selectedDate].orEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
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
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Calendar & Events · ${state.events.size} marked",
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Month Calendar Grid Card
                item(key = "calendar_grid") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = EspressoLow,
                        border = BorderStroke(1.dp, UmberDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onShiftMonth(-1) }) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = stringResource(R.string.cd_prev_month),
                                        tint = BoneWhite
                                    )
                                }
                                Text(
                                    text = DateUtils.formatMonthYear(state.calendarYear, state.calendarMonth),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BoneWhite
                                )
                                IconButton(onClick = { onShiftMonth(1) }) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.cd_next_month),
                                        tint = BoneWhite
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
                                    Text(
                                        text = d,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StoneSubtle,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            gridCells.chunked(7).forEach { week ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                ) {
                                    week.forEach { iso ->
                                        if (iso == null) {
                                            Spacer(modifier = Modifier.weight(1f).height(48.dp))
                                        } else {
                                            val isSelected = iso == state.selectedDate
                                            val isToday = iso == state.todayIso
                                            val status = state.dayLogMap[iso]?.let { DayAttendanceStatus.fromCode(it.status) }
                                            val hasEvent = !eventsByDate[iso].isNullOrEmpty()
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        when {
                                                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                            isToday -> EspressoHigh
                                                            else -> ObsidianBlack.copy(alpha = 0f)
                                                        }
                                                    )
                                                    .clickable { onSelectDate(iso) }
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = DateUtils.dayNumberOf(iso).toString(),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected || isToday) MaterialTheme.colorScheme.primary else BoneWhite
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        if (status != null) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .clip(CircleShape)
                                                                    .background(dayStatusColor(status))
                                                            )
                                                        }
                                                        if (hasEvent) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .clip(CircleShape)
                                                                    .background(MaterialTheme.colorScheme.primary)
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

                // Selected Day Status Editor
                item(key = "selected_day_panel") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = EspressoMid,
                        border = BorderStroke(1.dp, UmberDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = DateUtils.formatShortLabel(state.selectedDate),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BoneWhite
                                    )
                                    Text(
                                        text = selectedDayStatus?.let { "Marked ${it.label}" } ?: "Not marked yet",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = selectedDayStatus?.let { dayStatusColor(it) } ?: StoneMuted
                                    )
                                }
                                Surface(
                                    onClick = {
                                        dialogPhotoPath = null
                                        editingEvent = null
                                        showAddDialog = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Text("Event", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DayAttendanceStatus.entries.forEach { st ->
                                    val active = selectedDayStatus == st
                                    Surface(
                                        onClick = { onMarkDay(state.selectedDate, st) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (active) dayStatusContainer(st) else EspressoLow,
                                        border = BorderStroke(1.dp, if (active) dayStatusColor(st) else UmberDivider),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = st.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (active) dayStatusColor(st) else StoneMuted,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Events on Selected Date
                if (selectedDayEvents.isNotEmpty()) {
                    item(key = "selected_events_header") {
                        Text(
                            text = "Events on ${DateUtils.formatShortLabel(state.selectedDate)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = BoneWhite
                        )
                    }
                    items(selectedDayEvents, key = { "sel_${it.id}" }) { ev ->
                        EventPhotoCard(
                            event = ev,
                            onEdit = {
                                editingEvent = ev
                                dialogPhotoPath = ev.photoPath
                                showAddDialog = true
                            },
                            onDelete = { deletingEvent = ev }
                        )
                    }
                }

                // All Upcoming Events
                item(key = "all_events_header") {
                    Text(
                        text = if (state.upcomingEvents.isEmpty()) "All Events" else "Upcoming Schedule",
                        style = MaterialTheme.typography.titleMedium,
                        color = BoneWhite
                    )
                }

                val shownList = if (state.upcomingEvents.isNotEmpty()) state.upcomingEvents else state.events
                if (shownList.isEmpty()) {
                    item(key = "empty_events") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = EspressoLow,
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No events marked yet", style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                                Text(
                                    "Add exams, college fests, assignments, or holidays with photo covers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StoneMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(shownList, key = { "list_${it.id}" }) { ev ->
                        EventPhotoCard(
                            event = ev,
                            onEdit = {
                                editingEvent = ev
                                dialogPhotoPath = ev.photoPath
                                showAddDialog = true
                            },
                            onDelete = { deletingEvent = ev }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(92.dp)) }
            }
        }

        FloatingActionButton(
            onClick = {
                editingEvent = null
                dialogPhotoPath = null
                showAddDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("add_event_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_event))
        }
    }

    if (showAddDialog) {
        AddEditEventDialog(
            initial = editingEvent,
            defaultDate = state.selectedDate,
            selectedPhotoPath = dialogPhotoPath,
            onRequestPhoto = { onRequestPhoto { path -> dialogPhotoPath = path } },
            onClearPhoto = { dialogPhotoPath = null },
            onDismiss = { showAddDialog = false },
            onSave = { title, cat, date, time, desc, photo ->
                onSaveEvent(editingEvent?.id, title, cat, date, time, desc, photo)
                showAddDialog = false
            }
        )
    }

    deletingEvent?.let { ev ->
        ConfirmDeleteDialog(
            title = "Delete ${ev.title}?",
            message = "This removes the event from your calendar and synced Google Drive backup.",
            onDismiss = { deletingEvent = null },
            onConfirm = {
                onDeleteEvent(ev.id)
                deletingEvent = null
            }
        )
    }
}

@Composable
private fun EventPhotoCard(
    event: CalendarEventEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val category = EventCategory.fromCode(event.category)
    val accent = eventCategoryColor(category)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EspressoLow,
        border = BorderStroke(1.dp, UmberDivider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            if (!event.photoPath.isNullOrBlank()) {
                AsyncImage(
                    model = File(event.photoPath),
                    contentDescription = event.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .width(4.dp)
                            .height(38.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(accent)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = category.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            Text(
                                text = DateUtils.formatCountdown(event.date),
                                style = MaterialTheme.typography.labelSmall,
                                color = StoneSubtle
                            )
                        }
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = BoneWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = listOf(DateUtils.formatShortLabel(event.date), event.timeLabel)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = StoneMuted)
                        if (event.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(event.description, style = MaterialTheme.typography.bodySmall, color = StoneSubtle)
                        }
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit), tint = StoneMuted, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = BrickClay, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
