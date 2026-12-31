package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.local.NoteAttachmentEntity
import com.example.data.local.StudyNoteWithAttachments
import com.example.data.local.SubjectEntity
import com.example.data.model.NoteAttachmentType
import com.example.data.model.NoteCategory
import com.example.data.repository.PendingAttachmentInput
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrickClay
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.UmberDivider
import com.example.util.PhotoStorageHelper
import java.io.File

@Composable
fun NoteEditorDialog(
    existing: StudyNoteWithAttachments?,
    subjects: List<SubjectEntity>,
    isImportingMedia: Boolean,
    pendingAdditions: List<PendingAttachmentInput>,
    onConsumePendingAdditions: () -> Unit,
    onDismiss: () -> Unit,
    onPickPhotosFromGallery: () -> Unit,
    onTakePhotoWithCamera: () -> Unit,
    onPickPdfs: () -> Unit,
    onPreviewPhoto: (List<NoteAttachmentEntity>, Int) -> Unit,
    onPreviewPdf: (NoteAttachmentEntity) -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        body: String,
        category: NoteCategory,
        subjectName: String,
        attachments: List<PendingAttachmentInput>
    ) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    var title by remember(existing?.note?.id) { mutableStateOf(existing?.note?.title.orEmpty()) }
    var body by remember(existing?.note?.id) { mutableStateOf(existing?.note?.body.orEmpty()) }
    var category by remember(existing?.note?.id) {
        mutableStateOf(NoteCategory.fromCode(existing?.note?.category))
    }
    var subjectName by remember(existing?.note?.id) { mutableStateOf(existing?.note?.subjectName.orEmpty()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val attachments = remember(existing?.note?.id) {
        mutableStateListOf<PendingAttachmentInput>().apply {
            existing?.attachments
                ?.sortedWith(compareBy({ it.orderIndex }, { it.createdAt }))
                ?.forEach { entity ->
                    add(
                        PendingAttachmentInput(
                            id = entity.id,
                            type = NoteAttachmentType.fromCode(entity.type),
                            filePath = entity.filePath,
                            displayName = entity.displayName,
                            sizeBytes = entity.sizeBytes,
                            pageCount = entity.pageCount
                        )
                    )
                }
        }
    }

    LaunchedEffect(pendingAdditions) {
        if (pendingAdditions.isNotEmpty()) {
            attachments.addAll(pendingAdditions)
            onConsumePendingAdditions()
        }
    }

    val photos = attachments.filter { it.type == NoteAttachmentType.IMAGE }
    val pdfs = attachments.filter { it.type == NoteAttachmentType.PDF }
    val canSave = (title.isNotBlank() || attachments.isNotEmpty()) && !isImportingMedia

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = EspressoLow,
            border = BorderStroke(1.dp, UmberDivider),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 720.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existing == null) "New Study Note" else "Edit Study Note",
                        style = MaterialTheme.typography.titleLarge,
                        color = BoneWhite
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close editor", tint = StoneMuted)
                    }
                }

                // Category selector: Textbook vs Assignment
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoteCategory.entries.forEach { cat ->
                        val selected = category == cat
                        Surface(
                            onClick = { category = cat },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else EspressoHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else UmberDivider
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("note_cat_${cat.code.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = if (cat == NoteCategory.TEXTBOOK) Icons.Rounded.MenuBook else Icons.Rounded.Assignment,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else StoneMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.primary else BoneWhite
                                )
                            }
                        }
                    }
                }

                val textFieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = UmberDivider,
                    focusedTextColor = BoneWhite,
                    unfocusedTextColor = BoneWhite,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = StoneMuted,
                    cursorColor = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional if attaching photos/PDF)") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input")
                )

                // Subject chips
                if (subjects.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Subject",
                            style = MaterialTheme.typography.labelMedium,
                            color = StoneMuted
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = subjectName.isBlank(),
                                onClick = { subjectName = "" },
                                label = { Text("General") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                            subjects.forEach { sub ->
                                FilterChip(
                                    selected = subjectName.equals(sub.name, ignoreCase = true),
                                    onClick = { subjectName = sub.name },
                                    label = { Text(sub.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Notes / key points / page numbers") },
                    minLines = 3,
                    maxLines = 6,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_body_input")
                )

                // Attach action row: Gallery multi-pick, Camera, PDF upload
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Attachments",
                            style = MaterialTheme.typography.labelMedium,
                            color = StoneMuted
                        )
                        if (isImportingMedia) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text("Saving…", style = MaterialTheme.typography.labelSmall, color = StoneMuted)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AttachActionButton(
                            icon = Icons.Rounded.AddPhotoAlternate,
                            label = "Photos",
                            onClick = onPickPhotosFromGallery,
                            enabled = !isImportingMedia,
                            testTag = "note_attach_gallery",
                            modifier = Modifier.weight(1f)
                        )
                        AttachActionButton(
                            icon = Icons.Rounded.PhotoCamera,
                            label = "Camera",
                            onClick = onTakePhotoWithCamera,
                            enabled = !isImportingMedia,
                            testTag = "note_attach_camera",
                            modifier = Modifier.weight(1f)
                        )
                        AttachActionButton(
                            icon = Icons.Rounded.UploadFile,
                            label = "PDF",
                            onClick = onPickPdfs,
                            enabled = !isImportingMedia,
                            testTag = "note_attach_pdf",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Photos strip
                if (photos.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val photoEntities = photos.mapIndexed { idx, p ->
                            NoteAttachmentEntity(
                                id = p.id,
                                noteId = existing?.note?.id.orEmpty(),
                                type = NoteAttachmentType.IMAGE.code,
                                filePath = p.filePath,
                                orderIndex = idx
                            )
                        }
                        photos.forEachIndexed { idx, item ->
                            Box(modifier = Modifier.size(86.dp)) {
                                AsyncImage(
                                    model = File(item.filePath),
                                    contentDescription = "Attached photo ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onPreviewPhoto(photoEntities, idx) }
                                )
                                Surface(
                                    onClick = { attachments.remove(item) },
                                    shape = CircleShape,
                                    color = ObsidianBlack.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, UmberDivider),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .minimumInteractiveComponentSize()
                                        .size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove photo",
                                            tint = BoneWhite,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // PDFs list
                if (pdfs.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pdfs.forEach { pdfItem ->
                            val entity = NoteAttachmentEntity(
                                id = pdfItem.id,
                                noteId = existing?.note?.id.orEmpty(),
                                type = NoteAttachmentType.PDF.code,
                                filePath = pdfItem.filePath,
                                displayName = pdfItem.displayName,
                                sizeBytes = pdfItem.sizeBytes,
                                pageCount = pdfItem.pageCount
                            )
                            Surface(
                                onClick = { onPreviewPdf(entity) },
                                shape = RoundedCornerShape(12.dp),
                                color = EspressoHigh,
                                border = BorderStroke(1.dp, UmberDivider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(BrickClay.copy(alpha = 0.16f))
                                    ) {
                                        Icon(
                                            Icons.Rounded.PictureAsPdf,
                                            contentDescription = null,
                                            tint = BrickClay,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pdfItem.displayName.ifBlank { "Document.pdf" },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = BoneWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                if (pdfItem.pageCount > 0) "${pdfItem.pageCount} pages" else null,
                                                PhotoStorageHelper.formatFileSize(pdfItem.sizeBytes)
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StoneMuted
                                        )
                                    }
                                    IconButton(onClick = { attachments.remove(pdfItem) }) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove PDF",
                                            tint = StoneMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (existing != null) {
                        TextButton(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = BrickClay),
                            modifier = Modifier.testTag("note_delete_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Cancel", color = StoneMuted)
                        }
                        Button(
                            onClick = {
                                onSave(
                                    existing?.note?.id,
                                    title,
                                    body,
                                    category,
                                    subjectName,
                                    attachments.toList()
                                )
                            },
                            enabled = canSave,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = ObsidianBlack
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("note_save_button")
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && existing != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = EspressoLow,
            title = { Text("Delete this note?", color = BoneWhite) },
            text = {
                Text(
                    "All attached photos and PDFs inside this note will also be removed from your device.",
                    color = StoneMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteNote(existing.note.id)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = BrickClay)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = StoneMuted)
                }
            }
        )
    }
}

@Composable
private fun AttachActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = EspressoHigh,
        border = BorderStroke(1.dp, UmberDivider),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.primary else StoneMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) BoneWhite else StoneMuted,
                maxLines = 1
            )
        }
    }
}
