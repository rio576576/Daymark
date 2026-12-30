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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SubjectEntity
import com.example.data.model.SubjectAttendanceStatus
import com.example.data.model.SubjectSummary
import com.example.data.model.weekdayMaskToLabel
import com.example.ui.AttendanceUiState
import com.example.ui.components.AddEditSubjectDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.SubjectQuickStatusRow
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrickClay
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.MossSage
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StoneSubtle
import com.example.ui.theme.UmberDivider
import com.example.ui.theme.classAccentColor
import java.io.File

@Composable
fun SubjectsScreen(
    state: AttendanceUiState,
    onSaveSubject: (existingId: String?, name: String, code: String, room: String, weekdaysMask: Int, accentKey: String, photoPath: String?) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onMarkSubjectToday: (String, SubjectAttendanceStatus) -> Unit,
    onRequestPhoto: (onPicked: (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var deletingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var dialogPhotoPath by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                    "My Subjects · ${state.subjects.size} classes · goal ${state.profile.targetPercentage}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted
                )
            }

            if (state.subjectSummaries.isEmpty()) {
                val preview = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_empty_classes_1798632631829)
                } else null
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AsyncImage(
                                model = R.drawable.img_empty_classes_1798632631829,
                                contentDescription = stringResource(R.string.cd_empty_classes),
                                placeholder = preview,
                                error = preview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth(0.76f)
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(20.dp))
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Add your classes & labs", style = MaterialTheme.typography.headlineMedium, color = BoneWhite, textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Track attendance per subject with safe-to-skip math, weekly schedules, and photo covers.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StoneMuted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = {
                                    editingSubject = null
                                    dialogPhotoPath = null
                                    showDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("add_first_subject_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add Subject")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.subjectSummaries, key = { it.id }) { summary ->
                        val raw = state.subjects.firstOrNull { it.id == summary.id }
                        SubjectCard(
                            summary = summary,
                            onMarkToday = { onMarkSubjectToday(summary.id, it) },
                            onEdit = {
                                raw?.let {
                                    editingSubject = it
                                    dialogPhotoPath = it.photoPath
                                    showDialog = true
                                }
                            },
                            onDelete = { raw?.let { deletingSubject = it } }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(92.dp)) }
                }
            }
        }

        if (state.subjectSummaries.isNotEmpty()) {
            FloatingActionButton(
                onClick = {
                    editingSubject = null
                    dialogPhotoPath = null
                    showDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp)
                    .testTag("add_subject_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_subject))
            }
        }
    }

    if (showDialog) {
        AddEditSubjectDialog(
            initial = editingSubject,
            selectedPhotoPath = dialogPhotoPath,
            onRequestPhoto = { onRequestPhoto { path -> dialogPhotoPath = path } },
            onClearPhoto = { dialogPhotoPath = null },
            onDismiss = { showDialog = false },
            onSave = { name, code, room, mask, accent, photo ->
                onSaveSubject(editingSubject?.id, name, code, room, mask, accent, photo)
                showDialog = false
            }
        )
    }

    deletingSubject?.let { sub ->
        ConfirmDeleteDialog(
            title = "Remove ${sub.name}?",
            message = "This removes the subject from your schedule and synced Google Drive backup.",
            onDismiss = { deletingSubject = null },
            onConfirm = {
                onDeleteSubject(sub.id)
                deletingSubject = null
            }
        )
    }
}

@Composable
private fun SubjectCard(
    summary: SubjectSummary,
    onMarkToday: (SubjectAttendanceStatus) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = classAccentColor(summary.accentKey)
    val advice = summary.bunkAdvice
    val pctLabel = if (advice.totalCounted == 0) "—" else "${(advice.percentage * 100).toInt()}%"
    val statusTone = if (advice.totalCounted == 0) StoneSubtle else if (advice.isSafe) MossSage else BrickClay

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EspressoLow,
        border = BorderStroke(1.dp, UmberDivider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            if (!summary.photoPath.isNullOrBlank()) {
                AsyncImage(
                    model = File(summary.photoPath),
                    contentDescription = summary.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 6f)
                )
            }
            Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 10.dp)) {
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
                                .height(38.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(accent)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = summary.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = BoneWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOf(summary.code, summary.roomOrTeacher, weekdayMaskToLabel(summary.weekdaysMask))
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = pctLabel,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = statusTone,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { advice.percentage.coerceIn(0f, 1f) },
                    color = if (advice.isSafe) MossSage else BrickClay,
                    trackColor = EspressoHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${advice.attended}/${advice.totalCounted} attended · ${advice.headline}",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusTone
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SubjectQuickStatusRow(
                        selectedStatus = summary.todayStatus,
                        onSelect = onMarkToday
                    )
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
}
