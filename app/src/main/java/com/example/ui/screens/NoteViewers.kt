package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.local.NoteAttachmentEntity
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrickClay
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.UmberDivider
import com.example.util.PhotoStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun NotePhotoViewerDialog(
    photos: List<NoteAttachmentEntity>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    onDeletePhoto: ((NoteAttachmentEntity) -> Unit)? = null
) {
    if (photos.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val safeStart = initialIndex.coerceIn(0, photos.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { photos.size })
    var isZoomed by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isZoomed,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val photo = photos[page]
                ZoomableBox(
                    onZoomChanged = { zoomed ->
                        if (pagerState.currentPage == page) isZoomed = zoomed
                    }
                ) {
                    AsyncImage(
                        model = File(photo.filePath),
                        contentDescription = "Note photo ${page + 1} of ${photos.size}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Top overlay bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("photo_viewer_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close photo viewer",
                        tint = BoneWhite
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = EspressoHigh.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${photos.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BoneWhite,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                if (onDeletePhoto != null) {
                    IconButton(
                        onClick = {
                            val current = photos.getOrNull(pagerState.currentPage)
                            if (current != null) onDeletePhoto(current)
                        },
                        modifier = Modifier.testTag("photo_viewer_delete")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete photo",
                            tint = BrickClay
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            // Subtle zoom hint at bottom
            if (!isZoomed) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 20.dp)
                ) {
                    Text(
                        text = if (photos.size > 1) "Swipe to browse · Pinch or double-tap to zoom" else "Pinch or double-tap to zoom",
                        style = MaterialTheme.typography.labelSmall,
                        color = StoneMuted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NotePdfViewerDialog(
    pdf: NoteAttachmentEntity,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(pdf.pageCount.coerceAtLeast(0)) }
    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isZoomed by remember { mutableStateOf(false) }

    val renderMutex = remember { Mutex() }
    var pdfHolder by remember { mutableStateOf<Pair<ParcelFileDescriptor, PdfRenderer>?>(null) }

    DisposableEffect(pdf.filePath) {
        val opened = runCatching {
            val file = File(pdf.filePath)
            if (!file.exists()) error("PDF file is no longer available on this device.")
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            pfd to renderer
        }
        opened.onSuccess { pair ->
            pdfHolder = pair
            pageCount = pair.second.pageCount
            if (pair.second.pageCount == 0) {
                errorMessage = "This PDF has no readable pages."
                isLoading = false
            }
        }.onFailure { err ->
            errorMessage = err.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Could not open this PDF inside Daymark. It may be password-protected or corrupted."
            isLoading = false
        }
        onDispose {
            val toClose = pdfHolder
            pdfHolder = null
            runCatching { toClose?.second?.close() }
            runCatching { toClose?.first?.close() }
        }
    }

    LaunchedEffect(pdfHolder, pageIndex) {
        val holder = pdfHolder ?: return@LaunchedEffect
        if (holder.second.pageCount <= 0) return@LaunchedEffect
        val safePage = pageIndex.coerceIn(0, holder.second.pageCount - 1)
        isLoading = true
        val rendered = withContext(Dispatchers.IO) {
            renderMutex.withLock {
                runCatching {
                    holder.second.openPage(safePage).use { page ->
                        val maxWidth = 1600
                        val scale = maxWidth.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val w = (page.width * scale).toInt().coerceIn(200, 2000)
                        val h = (page.height * scale).toInt().coerceIn(200, 2800)
                        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bitmap).drawColor(AndroidColor.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        }
        rendered.onSuccess { bmp ->
            currentBitmap = bmp
            errorMessage = null
        }.onFailure {
            errorMessage = "Could not render page ${safePage + 1}. Try opening in an external PDF app."
        }
        isLoading = false
    }

    fun openExternal() {
        val ok = PhotoStorageHelper.openPdfExternally(context, pdf.filePath, pdf.displayName)
        if (!ok) onShowMessage("No external PDF app found on this device.")
    }

    fun shareDoc() {
        val ok = PhotoStorageHelper.sharePdf(context, pdf.filePath, pdf.displayName)
        if (!ok) onShowMessage("Could not share this PDF file.")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top bar with External Open & Share
            Surface(
                color = EspressoLow,
                border = BorderStroke(1.dp, UmberDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("pdf_viewer_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close PDF viewer", tint = BoneWhite)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pdf.displayName.ifBlank { "Document.pdf" },
                            style = MaterialTheme.typography.titleSmall,
                            color = BoneWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                if (pageCount > 0) "Page ${pageIndex + 1} of $pageCount" else null,
                                PhotoStorageHelper.formatFileSize(pdf.sizeBytes)
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = StoneMuted
                        )
                    }
                    IconButton(
                        onClick = ::shareDoc,
                        modifier = Modifier.testTag("pdf_viewer_share")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share PDF", tint = BoneWhite)
                    }
                    IconButton(
                        onClick = ::openExternal,
                        modifier = Modifier.testTag("pdf_viewer_open_external")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open in external PDF app",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Main reader body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF0A0A0A)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    errorMessage != null -> {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = EspressoLow,
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier
                                .padding(24.dp)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(BrickClay.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        Icons.Rounded.PictureAsPdf,
                                        contentDescription = null,
                                        tint = BrickClay,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = "Unable to preview in Daymark",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BoneWhite,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StoneMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = ::openExternal,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = ObsidianBlack
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Open in External App")
                                }
                            }
                        }
                    }

                    currentBitmap != null -> {
                        ZoomableBox(
                            resetKey = pageIndex,
                            onZoomChanged = { isZoomed = it }
                        ) {
                            Image(
                                bitmap = currentBitmap!!.asImageBitmap(),
                                contentDescription = "PDF page ${pageIndex + 1} of $pageCount",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 12.dp)
                            )
                        }
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    else -> {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Bottom page controls
            if (pageCount > 0 && errorMessage == null) {
                Surface(
                    color = EspressoLow,
                    border = BorderStroke(1.dp, UmberDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { if (pageIndex > 0) pageIndex-- },
                            enabled = pageIndex > 0,
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pdf_prev_page")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous page"
                            )
                            Text("Prev")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Page ${pageIndex + 1} / $pageCount",
                                style = MaterialTheme.typography.titleSmall,
                                color = BoneWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!isZoomed) {
                                Text(
                                    text = "Pinch to zoom",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StoneMuted
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { if (pageIndex < pageCount - 1) pageIndex++ },
                            enabled = pageIndex < pageCount - 1,
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pdf_next_page")
                        ) {
                            Text("Next")
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next page"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableBox(
    resetKey: Any? = null,
    onZoomChanged: (Boolean) -> Unit = {},
    content: @Composable () -> Unit
) {
    var scale by remember(resetKey) { mutableFloatStateOf(1f) }
    var offset by remember(resetKey) { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(scale) {
        onZoomChanged(scale > 1.02f)
    }

    fun clampOffset(raw: Offset, currentScale: Float): Offset {
        if (currentScale <= 1f) return Offset.Zero
        val maxX = (boxSize.width * (currentScale - 1f)) / 2f
        val maxY = (boxSize.height * (currentScale - 1f)) / 2f
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY)
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { boxSize = it }
            .pointerInput(resetKey) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(resetKey) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                    scale = newScale
                    offset = if (newScale <= 1.01f) {
                        Offset.Zero
                    } else {
                        clampOffset(offset + pan, newScale)
                    }
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
    ) {
        content()
    }
}
