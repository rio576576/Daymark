package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

data class PersistedPdfInfo(
    val filePath: String,
    val displayName: String,
    val sizeBytes: Long,
    val pageCount: Int
)

object PhotoStorageHelper {
    private const val MAX_DIM = 1600
    private const val MAX_PDF_BYTES = 50L * 1024L * 1024L // 50 MB guardrail

    fun createCameraCaptureTarget(context: Context): Pair<File, Uri> {
        val capturesDir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(capturesDir, "capture_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    suspend fun persistImageUri(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(sourceUri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, bounds)
                }
                var sampleSize = 1
                val largest = maxOf(bounds.outWidth, bounds.outHeight)
                while (largest / sampleSize > MAX_DIM) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bitmap = resolver.openInputStream(sourceUri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, decodeOpts)
                } ?: return@runCatching null

                val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
                val targetFile = File(mediaDir, "note_img_${UUID.randomUUID()}.jpg")
                FileOutputStream(targetFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }
                bitmap.recycle()
                targetFile.absolutePath
            }.getOrNull()
        }

    suspend fun persistPdfUri(context: Context, sourceUri: Uri): Result<PersistedPdfInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val rawName = queryDisplayName(context, sourceUri)
                    ?.let(::sanitizeFileName)
                    .orEmpty()
                    .ifBlank { "Document_${System.currentTimeMillis()}.pdf" }
                val displayName = if (rawName.lowercase(Locale.US).endsWith(".pdf")) rawName else "$rawName.pdf"

                val mime = resolver.getType(sourceUri)?.lowercase(Locale.US).orEmpty()
                if (mime.isNotBlank() && mime != "application/pdf" && !displayName.lowercase(Locale.US).endsWith(".pdf")) {
                    error("Please select a valid PDF file.")
                }

                val mediaDir = File(context.filesDir, "media/pdfs").apply { mkdirs() }
                val targetFile = File(mediaDir, "doc_${UUID.randomUUID()}.pdf")
                var bytesCopied = 0L
                val input = resolver.openInputStream(sourceUri) ?: error("Could not read selected PDF.")
                input.use { src ->
                    FileOutputStream(targetFile).use { out ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = src.read(buffer)
                            if (read <= 0) break
                            bytesCopied += read
                            if (bytesCopied > MAX_PDF_BYTES) {
                                out.close()
                                targetFile.delete()
                                error("PDF exceeds the 50 MB size limit.")
                            }
                            out.write(buffer, 0, read)
                        }
                    }
                }
                if (bytesCopied == 0L) {
                    targetFile.delete()
                    error("Selected PDF file is empty.")
                }

                val pages = inspectPdfPageCount(targetFile)
                PersistedPdfInfo(
                    filePath = targetFile.absolutePath,
                    displayName = displayName,
                    sizeBytes = bytesCopied,
                    pageCount = pages
                )
            }
        }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()

    fun sanitizeFileName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
        return base.replace(Regex("[^a-zA-Z0-9._() -]"), "_").trim().take(80)
    }

    private fun inspectPdfPageCount(file: File): Int = runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer -> renderer.pageCount }
        }
    }.getOrDefault(0)

    fun formatFileSize(bytes: Long): String = when {
        bytes <= 0L -> "—"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }

    fun isInsideAppMediaDir(context: Context, path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return runCatching {
            val baseDir = File(context.filesDir, "media").canonicalPath + File.separator
            val target = File(path).canonicalPath
            target.startsWith(baseDir)
        }.getOrDefault(false)
    }

    fun deleteLocalPhoto(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    fun deleteLocalMediaSafely(context: Context, path: String?) {
        if (!isInsideAppMediaDir(context, path)) return
        deleteLocalPhoto(path)
    }

    fun buildSafeFileUri(context: Context, path: String): Uri? {
        if (!isInsideAppMediaDir(context, path)) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    fun openPdfExternally(context: Context, filePath: String, displayName: String): Boolean {
        val uri = buildSafeFileUri(context, filePath) ?: return false
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Open ${displayName.ifBlank { "PDF" }} with").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun sharePdf(context: Context, filePath: String, displayName: String): Boolean {
        val uri = buildSafeFileUri(context, filePath) ?: return false
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, displayName.ifBlank { "Study Document.pdf" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share ${displayName.ifBlank { "PDF" }}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}
