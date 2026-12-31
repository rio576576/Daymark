package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.NoteAttachmentEntity
import com.example.data.local.StudyNoteWithAttachments
import com.example.data.model.NoteCategory
import com.example.data.repository.PendingAttachmentInput
import com.example.ui.AttendanceUiState
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrickClay
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StoneSubtle
import com.example.ui.theme.UmberDivider
import com.example.util.DateUtils
import com.example.util.PhotoStorageHelper
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    state: AttendanceUiState,
    isImportingMedia: Boolean,
    pendingNoteAttachments: List<PendingAttachmentInput>,
    onConsumePendingAttachments: () -> Unit,
    onPickPhotosFromGallery: () -> Unit,
    onTakePhotoWithCamera: () -> Unit,
    onPickPdfs: () -> Unit,
    onSaveNote: (
        existingId: String?,
        title: String,
        body: String,
        category: NoteCategory,
        subjectName: String,
        attachments: List<PendingAttachmentInput>
    ) -> Unit,
    onDeleteNote: (String) -> Unit,
    onDeleteAttachment: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<NoteCategory?>(null) }
    var selectedSubject by remember { mutableStateOf("") }

    var showEditor by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<StudyNoteWithAttachments?>(null) }

    var viewerPhotos by remember { mutableStateOf<List<NoteAttachmentEntity>?>(null) }
    var viewerInitialIndex by remember { mutableStateOf(0) }
    var viewerCanDelete by remember { mutableStateOf(false) }

    var pdfActionTarget by remember { mutableStateOf<NoteAttachmentEntity?>(null) }
    var activePdfViewer by remember { mutableStateOf<NoteAttachmentEntity?>(null) }

    val filteredNotes = remember(state.notes, searchQuery, selectedCategory, selectedSubject) {
        val q = searchQuery.trim().lowercase()
        state.notes.filter { item ->
            val catMatch = selectedCategory == null || item.note.category == selectedCategory?.code
            val subMatch = selectedSubject.isBlank() ||
                item.note.subjectName.equals(selectedSubject, ignoreCase = true)
            val queryMatch = q.isBlank() ||
                item.note.title.lowercase().contains(q) ||
                item.note.body.lowercase().contains(q) ||
                item.note.subjectName.lowercase().contains(q) ||
                item.pdfs.any { it.displayName.lowercase().contains(q) }
            catMatch && subMatch && queryMatch
        }
    }

    val textbookCount = remember(state.notes) {
        state.notes.count { it.note.category == NoteCategory.TEXTBOOK.code }
    }
    val assignmentCount = remember(state.notes) {
        state.notes.count { it.note.category == NoteCategory.ASSIGNMENT.code }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Study Notes",
                        style = MaterialTheme.typography.headlineLarge,
                        color = BoneWhite
                    )
                    Text(
                        text = "$textbookCount textbooks · $assignmentCount assignments",
                        style = MaterialTheme.typography.bodySmall,
                        color = StoneMuted
                    )
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search notes, subjects, or PDFs…", color = StoneSubtle) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = StoneMuted)
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = StoneMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = EspressoLow,
                    unfocusedContainerColor = EspressoLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = UmberDivider,
                    focusedTextColor = BoneWhite,
                    unfocusedTextColor = BoneWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("notes_search_input")
            )

            // Category filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All (${state.notes.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("notes_filter_all")
                )
                FilterChip(
                    selected = selectedCategory == NoteCategory.TEXTBOOK,
                    onClick = {
                        selectedCategory = if (selectedCategory == NoteCategory.TEXTBOOK) null else NoteCategory.TEXTBOOK
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Textbooks") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("notes_filter_textbooks")
                )
                FilterChip(
                    selected = selectedCategory == NoteCategory.ASSIGNMENT,
                    onClick = {
                        selectedCategory = if (selectedCategory == NoteCategory.ASSIGNMENT) null else NoteCategory.ASSIGNMENT
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Assignments") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("notes_filter_assignments")
                )
                if (state.subjects.isNotEmpty()) {
                    state.subjects.forEach { sub ->
                        val active = selectedSubject.equals(sub.name, ignoreCase = true)
                        FilterChip(
                            selected = active,
                            onClick = { selectedSubject = if (active) "" else sub.name },
                            label = { Text(sub.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EspressoHigh,
                                selectedLabelColor = BoneWhite
                            )
                        )
                    }
                }
            }

            if (filteredNotes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = EspressoLow,
                        border = BorderStroke(1.dp, UmberDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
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
                                    Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = if (state.notes.isEmpty()) "No study notes yet" else "No matching notes",
                                style = MaterialTheme.typography.titleMedium,
                                color = BoneWhite
                            )
                            Text(
                                text = if (state.notes.isEmpty()) {
                                    "Save textbook chapters, assignment photos, and lecture PDFs in one offline place."
                                } else {
                                    "Try clearing your search or switching category filters."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredNotes, key = { it.note.id }) { item ->
                        StudyNoteCard(
                            item = item,
                            onEdit = {
                                editingNote = item
                                showEditor = true
                            },
                            onOpenPhoto = { index ->
                                viewerPhotos = item.images
                                viewerInitialIndex = index
                                viewerCanDelete = true
                            },
                            onTapPdf = { pdf -> pdfActionTarget = pdf },
                            onOpenPdfExternal = { pdf ->
                                val ok = PhotoStorageHelper.openPdfExternally(context, pdf.filePath, pdf.displayName)
                                if (!ok) onShowMessage("No external PDF app found on this device.")
                            }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingNote = null
                showEditor = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = ObsidianBlack,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_note_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add study note")
        }
    }

    if (showEditor) {
        NoteEditorDialog(
            existing = editingNote,
            subjects = state.subjects,
            isImportingMedia = isImportingMedia,
            pendingAdditions = pendingNoteAttachments,
            onConsumePendingAdditions = onConsumePendingAttachments,
            onDismiss = {
                showEditor = false
                editingNote = null
            },
            onPickPhotosFromGallery = onPickPhotosFromGallery,
            onTakePhotoWithCamera = onTakePhotoWithCamera,
            onPickPdfs = onPickPdfs,
            onPreviewPhoto = { list, idx ->
                viewerPhotos = list
                viewerInitialIndex = idx
                viewerCanDelete = false
            },
            onPreviewPdf = { pdf -> activePdfViewer = pdf },
            onSave = { id, title, body, cat, sub, list ->
                onSaveNote(id, title, body, cat, sub, list)
                showEditor = false
                editingNote = null
            },
            onDeleteNote = { id ->
                onDeleteNote(id)
                showEditor = false
                editingNote = null
            }
        )
    }

    if (viewerPhotos != null) {
        NotePhotoViewerDialog(
            photos = viewerPhotos.orEmpty(),
            initialIndex = viewerInitialIndex,
            onDismiss = { viewerPhotos = null },
            onDeletePhoto = if (viewerCanDelete) {
                { attachment ->
                    onDeleteAttachment(attachment.id)
                    val remaining = viewerPhotos.orEmpty().filterNot { it.id == attachment.id }
                    viewerPhotos = remaining.ifEmpty { null }
                }
            } else null
        )
    }

    val sheetPdf = pdfActionTarget
    if (sheetPdf != null) {
        ModalBottomSheet(
            onDismissRequest = { pdfActionTarget = null },
            containerColor = EspressoLow,
            contentColor = BoneWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrickClay.copy(alpha = 0.16f))
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = BrickClay)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sheetPdf.displayName.ifBlank { "Document.pdf" },
                            style = MaterialTheme.typography.titleMedium,
                            color = BoneWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                if (sheetPdf.pageCount > 0) "${sheetPdf.pageCount} pages" else null,
                                PhotoStorageHelper.formatFileSize(sheetPdf.sizeBytes)
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted
                        )
                    }
                }

                SheetOptionRow(
                    icon = Icons.Rounded.Visibility,
                    title = "View in Daymark",
                    subtitle = "Fast offline reader with zoom & page controls",
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = {
                        pdfActionTarget = null
                        activePdfViewer = sheetPdf
                    },
                    testTag = "pdf_option_view_in_app"
                )
                SheetOptionRow(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    title = "Open in External App",
                    subtitle = "Drive PDF Viewer, Acrobat, or default reader",
                    accent = BoneWhite,
                    onClick = {
                        pdfActionTarget = null
                        val ok = PhotoStorageHelper.openPdfExternally(context, sheetPdf.filePath, sheetPdf.displayName)
                        if (!ok) onShowMessage("No external PDF app found on this device.")
                    },
                    testTag = "pdf_option_open_external"
                )
                SheetOptionRow(
                    icon = Icons.Rounded.Share,
                    title = "Share PDF",
                    subtitle = "Send via WhatsApp, email, or Drive",
                    accent = BoneWhite,
                    onClick = {
                        pdfActionTarget = null
                        val ok = PhotoStorageHelper.sharePdf(context, sheetPdf.filePath, sheetPdf.displayName)
                        if (!ok) onShowMessage("Could not share this PDF.")
                    },
                    testTag = "pdf_option_share"
                )
            }
        }
    }

    val openPdf = activePdfViewer
    if (openPdf != null) {
        NotePdfViewerDialog(
            pdf = openPdf,
            onDismiss = { activePdfViewer = null },
            onShowMessage = onShowMessage
        )
    }
}

@Composable
private fun StudyNoteCard(
    item: StudyNoteWithAttachments,
    onEdit: () -> Unit,
    onOpenPhoto: (Int) -> Unit,
    onTapPdf: (NoteAttachmentEntity) -> Unit,
    onOpenPdfExternal: (NoteAttachmentEntity) -> Unit
) {
    val category = NoteCategory.fromCode(item.note.category)
    val images = item.images
    val pdfs = item.pdfs

    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(20.dp),
        color = EspressoLow,
        border = BorderStroke(1.dp, UmberDivider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("note_card_${item.note.id}")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (category == NoteCategory.TEXTBOOK) Icons.Rounded.MenuBook else Icons.Rounded.Assignment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (item.note.subjectName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EspressoHigh
                        ) {
                            Text(
                                text = item.note.subjectName,
                                style = MaterialTheme.typography.labelSmall,
                                color = BoneWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Text(
                    text = DateUtils.formatLogTimestamp(item.note.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = StoneSubtle
                )
            }

            Text(
                text = item.note.title,
                style = MaterialTheme.typography.titleMedium,
                color = BoneWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (item.note.body.isNotBlank()) {
                Text(
                    text = item.note.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Multi-photo thumbnail strip
            if (images.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val visible = images.take(4)
                    val overflow = images.size - visible.size
                    visible.forEachIndexed { idx, img ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(76.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenPhoto(idx) }
                        ) {
                            AsyncImage(
                                model = File(img.filePath),
                                contentDescription = "Photo ${idx + 1} of ${images.size}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (idx == visible.lastIndex && overflow > 0) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.58f))
                                ) {
                                    Text(
                                        text = "+$overflow",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BoneWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    if (visible.size < 4) {
                        repeat(4 - visible.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Attached PDF rows
            if (pdfs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pdfs.forEach { pdf ->
                        Surface(
                            onClick = { onTapPdf(pdf) },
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
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BrickClay.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        Icons.Rounded.PictureAsPdf,
                                        contentDescription = "PDF document",
                                        tint = BrickClay,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pdf.displayName.ifBlank { "Document.pdf" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BoneWhite,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            if (pdf.pageCount > 0) "${pdf.pageCount} pages" else null,
                                            PhotoStorageHelper.formatFileSize(pdf.sizeBytes)
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StoneMuted
                                    )
                                }
                                IconButton(
                                    onClick = { onOpenPdfExternal(pdf) },
                                    modifier = Modifier.testTag("note_pdf_open_ext_${pdf.id}")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open PDF externally",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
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

@Composable
private fun SheetOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = EspressoHigh,
        border = BorderStroke(1.dp, UmberDivider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = StoneMuted)
            }
        }
    }
}
