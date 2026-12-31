package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.ui.text.style.TextDecoration
import com.example.data.model.DayAttendanceStatus
import com.example.data.model.EventCategory
import com.example.data.model.SubjectAttendanceStatus
import com.example.data.model.TaskPriority
import com.example.data.model.WeekDayLabels
import com.example.data.model.weekdayMaskToLabel
import com.example.ui.AttendanceUiState
import com.example.ui.components.AttendanceRingGauge
import com.example.ui.components.SubjectQuickStatusRow
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.dayStatusColor
import com.example.ui.components.dayStatusContainer
import com.example.ui.components.eventCategoryColor
import com.example.ui.components.formatWelcomeGreeting
import com.example.ui.components.taskPriorityColor
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrickClay
import com.example.ui.theme.BrickClayDeep
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.EspressoMid
import com.example.ui.theme.MossSage
import com.example.ui.theme.MossSageDeep
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SandTaupe
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StoneSubtle
import com.example.ui.theme.TerracottaGold
import com.example.ui.theme.UmberDivider
import com.example.ui.theme.classAccentColor
import com.example.util.DateUtils
import java.io.File
import java.util.Locale

@Composable
fun DashboardScreen(
    state: AttendanceUiState,
    onMarkDay: (String, DayAttendanceStatus) -> Unit,
    onMarkSubject: (String, String, SubjectAttendanceStatus) -> Unit,
    onOpenSyncTab: () -> Unit,
    onOpenTasksTab: () -> Unit,
    onToggleTask: (String, Boolean) -> Unit,
    onOpenCalendarTab: () -> Unit,
    onOpenSubjectsTab: () -> Unit,
    onOpenAccountTab: () -> Unit,
    onPreviewPopup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = state.profile
    val todayLog = state.dayLogMap[state.todayIso]
    val todayStatus = todayLog?.let { DayAttendanceStatus.fromCode(it.status) }
    val todayBit = 1 shl DateUtils.weekdayIndexMonBased(state.todayIso)
    val todaySubjects = remember(state.subjectSummaries, todayBit) {
        val scheduled = state.subjectSummaries.filter { it.weekdaysMask == 0 || (it.weekdaysMask and todayBit) != 0 }
        scheduled.ifEmpty { state.subjectSummaries }
    }
    val openTasks = remember(state.tasks) {
        state.tasks
            .filter { !it.isCompleted }
            .sortedWith(
                compareBy<com.example.data.local.TaskEntity> { TaskPriority.fromCode(it.priority).sortOrder }
                    .thenBy { it.dueDate.ifBlank { "9999-99-99" } }
            )
    }

    val greeting = formatWelcomeGreeting(profile.studentName)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Minimal clean Dashboard header (college/year/sem moved to Account tab)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineLarge,
                color = BoneWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            SyncStatusPill(
                networkStatus = state.networkStatus,
                isSyncing = state.isSyncing,
                isDriveConnected = state.syncSettings.isDriveConnected,
                pendingCount = state.pendingCount,
                needsReconnect = state.needsDriveReconnect,
                onClick = onOpenSyncTab
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // One-tap Today's College Check-In Card (above Overall Standing, disappears once marked)
            item(key = "today_checkin") {
                AnimatedVisibility(
                    visible = todayStatus == null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = EspressoLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("today_checkin_card")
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
                                        text = "Going to ${profile.institutionType.lowercase()} today?",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BoneWhite
                                    )
                                    Text(
                                        text = DateUtils.formatFullDate(state.todayIso),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StoneMuted
                                    )
                                }
                                if (profile.reminderEnabled) {
                                    Surface(
                                        onClick = onPreviewPopup,
                                        shape = RoundedCornerShape(999.dp),
                                        color = EspressoHigh,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Alarm,
                                                contentDescription = "Reminder time",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = DateUtils.formatTime12h(
                                                    profile.reminderHour,
                                                    profile.reminderMinute
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BoneWhite
                                            )
                                        }
                                    }
                                }
                            }

                            if (profile.hasCampusLocation && profile.locationAutoCheckInEnabled) {
                                Surface(
                                    onClick = onOpenAccountTab,
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (state.isInsideCampus) MossSageDeep else EspressoHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = if (state.isInsideCampus) MossSage else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = state.locationStatusText.ifBlank { "Campus auto-tracking active" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (state.isInsideCampus) MossSage else StoneMuted
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DayAttendanceStatus.entries.forEach { st ->
                                    Surface(
                                        onClick = { onMarkDay(state.todayIso, st) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = EspressoHigh,
                                        border = BorderStroke(1.dp, UmberDivider),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dash_mark_${st.code.lowercase()}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = st.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = StoneMuted,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Hero Attendance Ring & Breakdown
            item(key = "hero_ring") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = EspressoMid,
                    border = BorderStroke(1.dp, UmberDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AttendanceRingGauge(
                            percentage = state.overallBunkAdvice.percentage,
                            targetPercentage = profile.targetPercentage,
                            hasData = state.overallBunkAdvice.totalCounted > 0,
                            size = 142.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "OVERALL STANDING",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            MiniCountRow(MossSage, "Present", state.presentDays)
                            MiniCountRow(BrickClay, "Absent", state.absentDays)
                            MiniCountRow(TerracottaGold, "Late", state.lateDays)
                            MiniCountRow(SandTaupe, "Holiday", state.holidayDays)
                        }
                    }
                }
            }

            // Customizable Widget 1: Safe-to-Skip Bunk Meter
            item(key = "bunk_meter") {
                AnimatedVisibility(visible = profile.showBunkMeter) {
                    val advice = state.overallBunkAdvice
                    val safeColor = if (advice.isSafe) MossSage else BrickClay
                    val safeBg = if (advice.isSafe) MossSageDeep.copy(alpha = 0.6f) else BrickClayDeep.copy(alpha = 0.6f)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = safeBg,
                        border = BorderStroke(1.dp, safeColor.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ObsidianBlack.copy(alpha = 0.45f))
                            ) {
                                Icon(
                                    imageVector = if (advice.isSafe) Icons.Rounded.Shield else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = safeColor
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SAFE-TO-SKIP METER", style = MaterialTheme.typography.labelSmall, color = safeColor)
                                Text(advice.headline, style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                            }
                        }
                    }
                }
            }

            // Customizable Widget 2: 7-Day Pulse & Streak
            item(key = "streak_pulse") {
                AnimatedVisibility(visible = profile.showStreak) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = EspressoLow,
                        border = BorderStroke(1.dp, UmberDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Last 7 Days · Mon–Sun", style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${state.currentStreak} day streak",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                state.weekDaysMonToSun.forEachIndexed { index, (iso, status) ->
                                    val dotColor = status?.let { dayStatusColor(it) } ?: EspressoHigh
                                    val isToday = iso == state.todayIso
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(dotColor.copy(alpha = if (status != null) 0.25f else 1f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(if (status != null) 12.dp else 6.dp)
                                                    .clip(CircleShape)
                                                    .background(if (status != null) dotColor else StoneSubtle.copy(alpha = 0.4f))
                                            )
                                        }
                                        Text(
                                            text = WeekDayLabels.getOrElse(index) { DateUtils.formatDayInitial(iso) },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isToday) MaterialTheme.colorScheme.primary else StoneSubtle,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Customizable Widget 3: Upcoming Events
            if (profile.showUpcomingEvents) {
                item(key = "events_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Upcoming Events", style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                        Surface(
                            onClick = onOpenCalendarTab,
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianBlack,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text("Calendar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (state.upcomingEvents.isEmpty()) {
                    item(key = "no_events_card") {
                        Surface(
                            onClick = onOpenCalendarTab,
                            shape = RoundedCornerShape(16.dp),
                            color = EspressoLow,
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Add exams, fests or holidays", style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                                    Text("Mark dates on your calendar with photo covers", style = MaterialTheme.typography.bodySmall, color = StoneMuted)
                                }
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = StoneMuted)
                            }
                        }
                    }
                } else {
                    items(state.upcomingEvents.take(3), key = { "ev_${it.id}" }) { event ->
                        val cat = EventCategory.fromCode(event.category)
                        val col = eventCategoryColor(cat)
                        Surface(
                            onClick = onOpenCalendarTab,
                            shape = RoundedCornerShape(16.dp),
                            color = EspressoLow,
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!event.photoPath.isNullOrBlank()) {
                                    AsyncImage(
                                        model = File(event.photoPath),
                                        contentDescription = event.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(col.copy(alpha = 0.16f))
                                    ) {
                                        Text(
                                            text = DateUtils.dayNumberOf(event.date).toString(),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = col,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(event.title, style = MaterialTheme.typography.titleSmall, color = BoneWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        listOf(cat.label, event.timeLabel, DateUtils.formatShortLabel(event.date))
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StoneMuted
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = col.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = DateUtils.formatCountdown(event.date),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = col,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tasks Manager Preview Section
            item(key = "tasks_preview_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (openTasks.isNotEmpty()) "Tasks (${openTasks.size} open)" else "Tasks",
                        style = MaterialTheme.typography.titleMedium,
                        color = BoneWhite
                    )
                    Surface(
                        onClick = onOpenTasksTab,
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianBlack,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dashboard_open_tasks_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text("Manage", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (openTasks.isEmpty()) {
                item(key = "tasks_preview_empty") {
                    Surface(
                        onClick = onOpenTasksTab,
                        shape = RoundedCornerShape(16.dp),
                        color = EspressoLow,
                        border = BorderStroke(1.dp, UmberDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Add assignments & daily tasks", style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                                Text("Prioritize homework, labs & reminders offline", style = MaterialTheme.typography.bodySmall, color = StoneMuted)
                            }
                        }
                    }
                }
            } else {
                items(openTasks.take(3), key = { "dash_task_${it.id}" }) { task ->
                    val p = TaskPriority.fromCode(task.priority)
                    val pColor = taskPriorityColor(p)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EspressoLow,
                        border = BorderStroke(1.dp, UmberDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onToggleTask(task.id, true) }
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = ObsidianBlack,
                                    border = BorderStroke(2.dp, pColor),
                                    modifier = Modifier.size(22.dp)
                                ) {}
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BoneWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = listOfNotNull(
                                    if (task.dueDate.isNotBlank()) DateUtils.formatCountdown(task.dueDate) else null,
                                    task.subjectName.ifBlank { null }
                                ).joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(meta, style = MaterialTheme.typography.labelSmall, color = StoneMuted)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = pColor.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.Flag, contentDescription = null, tint = pColor, modifier = Modifier.size(11.dp))
                                    Text(p.label, style = MaterialTheme.typography.labelSmall, color = pColor)
                                }
                            }
                        }
                    }
                }
            }

            // Customizable Widget 4: Today's Subjects
            if (profile.showSubjectsOverview) {
                item(key = "subjects_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Today's Subjects", style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                        Surface(
                            onClick = onOpenSubjectsTab,
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianBlack,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text("Manage", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (todaySubjects.isEmpty()) {
                    item(key = "no_subjects") {
                        Surface(
                            onClick = onOpenSubjectsTab,
                            shape = RoundedCornerShape(16.dp),
                            color = EspressoLow,
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Add your classes & subjects", style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                                    Text("Track separate percentages and photo covers per class", style = MaterialTheme.typography.bodySmall, color = StoneMuted)
                                }
                            }
                        }
                    }
                } else {
                    items(todaySubjects.take(4), key = { "dash_sub_${it.id}" }) { sub ->
                        val accent = classAccentColor(sub.accentKey)
                        val pct = if (sub.bunkAdvice.totalCounted == 0) "—" else "${(sub.bunkAdvice.percentage * 100).toInt()}%"
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = EspressoLow,
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(30.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(accent)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(sub.name, style = MaterialTheme.typography.titleSmall, color = BoneWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(weekdayMaskToLabel(sub.weekdaysMask), style = MaterialTheme.typography.labelSmall, color = StoneSubtle)
                                        }
                                    }
                                    Text(
                                        text = pct,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (sub.bunkAdvice.isSafe) MossSage else BrickClay,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                SubjectQuickStatusRow(
                                    selectedStatus = sub.todayStatus,
                                    onSelect = { onMarkSubject(sub.id, state.todayIso, it) }
                                )
                            }
                        }
                    }
                }
            }

            // Customizable Widget 5: Daily Focus Tip
            item(key = "focus_note") {
                AnimatedVisibility(visible = profile.showFocusNote) {
                    val note = when {
                        state.overallBunkAdvice.totalCounted == 0 ->
                            "Start strong: mark today once to unlock live attendance math."
                        !state.overallBunkAdvice.isSafe ->
                            "Showing up consistently this week is the fastest way back above ${profile.targetPercentage}%."
                        state.upcomingEvents.any { it.category == EventCategory.EXAM.code } ->
                            "An exam is coming up — check the Calendar tab to plan your study blocks."
                        else ->
                            "All changes save offline instantly and back up to Google Drive whenever you reconnect."
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EspressoLow,
                        border = BorderStroke(1.dp, UmberDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(note, style = MaterialTheme.typography.bodySmall, color = StoneMuted)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(84.dp)) }
        }
    }
}

@Composable
private fun MiniCountRow(color: androidx.compose.ui.graphics.Color, label: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(label, style = MaterialTheme.typography.bodySmall, color = StoneMuted)
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = BoneWhite,
            fontWeight = FontWeight.Bold
        )
    }
}
