package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TaskEntity
import com.example.data.model.TaskPriority
import com.example.ui.AttendanceUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EarthDatePickerDialog
import com.example.ui.components.formatWelcomeGreeting
import com.example.ui.components.rollCallFieldColors
import com.example.ui.components.taskPriorityColor
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrickClay
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.EspressoMid
import com.example.ui.theme.MossSage
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SandTaupe
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StoneSubtle
import com.example.ui.theme.TerracottaGold
import com.example.ui.theme.UmberDivider
import com.example.util.DateUtils

private enum class TaskFilter(val label: String, val testTag: String) {
    ALL("All", "task_filter_all"),
    ACTIVE("Active", "task_filter_active"),
    TODAY("Today", "task_filter_today"),
    HIGH("High Priority", "task_filter_high"),
    DONE("Done", "task_filter_done")
}

@Composable
fun TasksScreen(
    state: AttendanceUiState,
    onSaveTask: (
        existingId: String?,
        title: String,
        notes: String,
        dueDate: String,
        dueTimeLabel: String,
        priority: TaskPriority,
        subjectName: String
    ) -> Unit,
    onToggleTask: (id: String, completed: Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(TaskFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var deletingTask by remember { mutableStateOf<TaskEntity?>(null) }

    val dueTodayCount = remember(state.tasks, state.todayIso) {
        state.tasks.count { !it.isCompleted && it.dueDate == state.todayIso }
    }
    val highPriorityCount = remember(state.tasks) {
        state.tasks.count { !it.isCompleted && it.priority == TaskPriority.HIGH.code }
    }

    val filteredTasks = remember(state.tasks, selectedFilter, state.todayIso) {
        val base = when (selectedFilter) {
            TaskFilter.ALL -> state.tasks
            TaskFilter.ACTIVE -> state.tasks.filter { !it.isCompleted }
            TaskFilter.TODAY -> state.tasks.filter { it.dueDate == state.todayIso }
            TaskFilter.HIGH -> state.tasks.filter { !it.isCompleted && it.priority == TaskPriority.HIGH.code }
            TaskFilter.DONE -> state.tasks.filter { it.isCompleted }
        }
        base.sortedWith(
            compareBy<TaskEntity> { it.isCompleted }
                .thenBy { TaskPriority.fromCode(it.priority).sortOrder }
                .thenBy { it.dueDate.ifBlank { "9999-99-99" } }
                .thenByDescending { it.createdAt }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Consistent Hi, (name) welcome header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatWelcomeGreeting(state.profile.studentName),
                        style = MaterialTheme.typography.headlineLarge,
                        color = BoneWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Task Manager · ${state.openTasksCount} open",
                        style = MaterialTheme.typography.bodySmall,
                        color = StoneMuted
                    )
                }
                if (state.completedTasksCount > 0) {
                    Surface(
                        onClick = onClearCompleted,
                        shape = RoundedCornerShape(14.dp),
                        color = EspressoLow,
                        border = BorderStroke(1.dp, UmberDivider),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("clear_completed_tasks_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear done tasks",
                                tint = SandTaupe,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Clear Done", style = MaterialTheme.typography.labelSmall, color = SandTaupe)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Compact Metrics Row
                item(key = "task_metrics") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TaskMetricCard(
                            label = "Open",
                            value = state.openTasksCount.toString(),
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        TaskMetricCard(
                            label = "Due Today",
                            value = dueTodayCount.toString(),
                            accent = TerracottaGold,
                            modifier = Modifier.weight(1f)
                        )
                        TaskMetricCard(
                            label = "High",
                            value = highPriorityCount.toString(),
                            accent = BrickClay,
                            modifier = Modifier.weight(1f)
                        )
                        TaskMetricCard(
                            label = "Done",
                            value = state.completedTasksCount.toString(),
                            accent = MossSage,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Filter Slide Chips
                item(key = "task_filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TaskFilter.entries.forEach { filter ->
                            val selected = selectedFilter == filter
                            val bg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else EspressoLow,
                                animationSpec = tween(180),
                                label = "task_filter_bg_${filter.name}"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.primary else StoneMuted,
                                animationSpec = tween(180),
                                label = "task_filter_fg_${filter.name}"
                            )
                            Surface(
                                onClick = { selectedFilter = filter },
                                shape = RoundedCornerShape(20.dp),
                                color = bg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else UmberDivider
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag(filter.testTag)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = filter.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = fg,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredTasks.isEmpty()) {
                    item(key = "tasks_empty") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = EspressoLow,
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                ) {
                                    Icon(
                                        Icons.Rounded.TaskAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = if (selectedFilter == TaskFilter.ALL) "No tasks yet" else "No matching tasks",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BoneWhite
                                )
                                Text(
                                    text = if (selectedFilter == TaskFilter.ALL) {
                                        "Add assignments, lab records, exam prep, or quick daily reminders."
                                    } else {
                                        "Switch filters or add a new task for this view."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StoneMuted
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = {
                                        editingTask = null
                                        showAddDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add First Task")
                                }
                            }
                        }
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            todayIso = state.todayIso,
                            onToggle = { onToggleTask(task.id, !task.isCompleted) },
                            onEdit = {
                                editingTask = task
                                showAddDialog = true
                            },
                            onDelete = { deletingTask = task }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(96.dp)) }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingTask = null
                showAddDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("New Task", fontWeight = FontWeight.SemiBold) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_task_fab")
        )
    }

    if (showAddDialog) {
        AddEditTaskDialog(
            initialTask = editingTask,
            defaultDate = state.todayIso,
            subjectNames = state.subjects.map { it.name },
            onDismiss = {
                showAddDialog = false
                editingTask = null
            },
            onSave = { title, notes, dueDate, dueTime, priority, subject ->
                onSaveTask(
                    editingTask?.id,
                    title,
                    notes,
                    dueDate,
                    dueTime,
                    priority,
                    subject
                )
                showAddDialog = false
                editingTask = null
            }
        )
    }

    deletingTask?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Task?",
            message = "\"${target.title}\" will be removed from your task list.",
            onDismiss = { deletingTask = null },
            onConfirm = {
                onDeleteTask(target.id)
                deletingTask = null
            }
        )
    }
}

@Composable
private fun TaskMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EspressoLow,
        border = BorderStroke(1.dp, UmberDivider),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = StoneMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TaskCard(
    task: TaskEntity,
    todayIso: String,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val priority = TaskPriority.fromCode(task.priority)
    val pColor = taskPriorityColor(priority)
    val isOverdue = !task.isCompleted && task.dueDate.isNotBlank() && task.dueDate < todayIso
    val checkBg by animateColorAsState(
        targetValue = if (task.isCompleted) MossSage else Color.Transparent,
        animationSpec = tween(180),
        label = "task_check_bg_${task.id}"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EspressoLow,
        border = BorderStroke(
            1.dp,
            when {
                task.isCompleted -> UmberDivider.copy(alpha = 0.55f)
                isOverdue -> BrickClay.copy(alpha = 0.55f)
                else -> UmberDivider
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (task.isCompleted) 0.72f else 1f)
            .testTag("task_card_${task.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Top
        ) {
            // 48dp touch-target checkbox
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggle)
                    .testTag("task_checkbox_${task.id}")
            ) {
                Surface(
                    shape = CircleShape,
                    color = checkBg,
                    border = BorderStroke(2.dp, if (task.isCompleted) MossSage else pColor),
                    modifier = Modifier.size(24.dp)
                ) {
                    if (task.isCompleted) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Completed",
                                tint = ObsidianBlack,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 6.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (task.isCompleted) StoneMuted else BoneWhite
                )

                AnimatedVisibility(visible = task.notes.isNotBlank()) {
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = StoneSubtle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Meta tags row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = pColor.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, tint = pColor, modifier = Modifier.size(12.dp))
                            Text(priority.label, style = MaterialTheme.typography.labelSmall, color = pColor)
                        }
                    }

                    if (task.dueDate.isNotBlank()) {
                        val dueColor = when {
                            task.isCompleted -> StoneSubtle
                            isOverdue -> BrickClay
                            task.dueDate == todayIso -> TerracottaGold
                            else -> SandTaupe
                        }
                        val dueLabel = buildString {
                            append(DateUtils.formatCountdown(task.dueDate))
                            if (task.dueTimeLabel.isNotBlank()) {
                                append(" · ")
                                append(task.dueTimeLabel)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = dueColor.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = dueColor, modifier = Modifier.size(12.dp))
                                Text(dueLabel, style = MaterialTheme.typography.labelSmall, color = dueColor)
                            }
                        }
                    }

                    if (task.subjectName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EspressoHigh
                        ) {
                            Text(
                                text = task.subjectName,
                                style = MaterialTheme.typography.labelSmall,
                                color = BoneWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Column {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.cd_edit),
                        tint = StoneMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = BrickClay.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddEditTaskDialog(
    initialTask: TaskEntity?,
    defaultDate: String,
    subjectNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        notes: String,
        dueDate: String,
        dueTimeLabel: String,
        priority: TaskPriority,
        subjectName: String
    ) -> Unit
) {
    var title by remember { mutableStateOf(initialTask?.title.orEmpty()) }
    var notes by remember { mutableStateOf(initialTask?.notes.orEmpty()) }
    var dueDate by remember { mutableStateOf(initialTask?.dueDate ?: defaultDate) }
    var dueTime by remember { mutableStateOf(initialTask?.dueTimeLabel.orEmpty()) }
    var priority by remember { mutableStateOf(TaskPriority.fromCode(initialTask?.priority)) }
    var subjectName by remember { mutableStateOf(initialTask?.subjectName.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val timePresets = listOf("9:00 AM", "12:00 PM", "5:00 PM", "11:59 PM")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoMid,
        titleContentColor = BoneWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (initialTask == null) "New Task" else "Edit Task",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    placeholder = { Text("e.g., Submit AI lab record") },
                    singleLine = true,
                    colors = rollCallFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    placeholder = { Text("Pages, portal link, checklist…") },
                    maxLines = 3,
                    colors = rollCallFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                // Priority Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Priority", style = MaterialTheme.typography.labelSmall, color = StoneMuted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TaskPriority.entries.forEach { p ->
                            val selected = priority == p
                            val pCol = taskPriorityColor(p)
                            Surface(
                                onClick = { priority = p },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) pCol.copy(alpha = 0.22f) else EspressoLow,
                                border = BorderStroke(1.dp, if (selected) pCol else UmberDivider),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = p.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) pCol else StoneMuted,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Due Date Row
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Due Date", style = MaterialTheme.typography.labelSmall, color = StoneMuted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            color = EspressoLow,
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (dueDate.isNotBlank()) DateUtils.formatShortLabel(dueDate) else "No due date",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (dueDate.isNotBlank()) BoneWhite else StoneMuted
                                )
                            }
                        }
                        if (dueDate.isNotBlank()) {
                            IconButton(onClick = { dueDate = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear due date", tint = StoneMuted)
                            }
                        }
                    }
                }

                // Time Preset Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Due Time (optional)", style = MaterialTheme.typography.labelSmall, color = StoneMuted)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        timePresets.forEach { preset ->
                            val selected = dueTime == preset
                            Surface(
                                onClick = { dueTime = if (selected) "" else preset },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else EspressoLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else UmberDivider
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = preset,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.primary else StoneMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // Subject Quick Picker
                if (subjectNames.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Subject Tag (optional)", style = MaterialTheme.typography.labelSmall, color = StoneMuted)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            subjectNames.forEach { name ->
                                val selected = subjectName == name
                                Surface(
                                    onClick = { subjectName = if (selected) "" else name },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else EspressoLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else UmberDivider
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else StoneMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = StoneMuted)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim(), notes.trim(), dueDate, dueTime, priority, subjectName) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("task_save_button")
            ) {
                Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (initialTask == null) "Add Task" else "Save")
            }
        }
    )

    if (showDatePicker) {
        EarthDatePickerDialog(
            initialIsoDate = dueDate.ifBlank { defaultDate },
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                dueDate = it
                showDatePicker = false
            }
        )
    }
}
