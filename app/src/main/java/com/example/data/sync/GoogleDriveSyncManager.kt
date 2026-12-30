package com.example.data.sync

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.model.AttendanceBackupPayload
import com.example.data.model.DriveProfileSnapshotDto
import com.example.data.model.SyncDirection
import com.example.data.model.SyncLogStatus
import com.example.data.preferences.SyncPreferencesRepository
import com.example.data.repository.AttendanceRepository
import com.example.util.ExportHelper
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed class DriveAuthOutcome {
    data class Authorized(val accessToken: String, val email: String) : DriveAuthOutcome()
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthOutcome()
    data class Error(val message: String) : DriveAuthOutcome()
}

sealed class DriveSyncOutcome {
    data class Success(
        val summary: String,
        val fileId: String,
        val mergedFromRemote: Int,
        val uploadedCount: Int,
        val restoredProfileSnapshot: DriveProfileSnapshotDto? = null
    ) : DriveSyncOutcome()

    data class NeedsReconnect(val pendingIntent: PendingIntent?, val message: String) : DriveSyncOutcome()
    data class Failed(val message: String) : DriveSyncOutcome()
}

class GoogleDriveSyncManager(
    private val context: Context,
    private val repository: AttendanceRepository,
    private val preferences: SyncPreferencesRepository
) {
    companion object {
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
        const val USERINFO_EMAIL_SCOPE = "https://www.googleapis.com/auth/userinfo.email"
        const val OPENID_SCOPE = "openid"
        const val BACKUP_FOLDER_NAME = "RollCall Attendance Backups"
        const val BACKUP_FILE_NAME = "rollcall_attendance_sync.json"
        const val ID_REGISTRY_FILE_NAME = "rollcall_student_ids.json"

        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    // In-memory only: never persist raw OAuth access tokens on disk
    @Volatile
    private var cachedAccessToken: String? = null

    private val requiredScopes: List<Scope> = listOf(
        Scope(DRIVE_FILE_SCOPE),
        Scope(USERINFO_EMAIL_SCOPE),
        Scope(OPENID_SCOPE)
    )

    suspend fun requestDriveAuthorization(): DriveAuthOutcome = withContext(Dispatchers.IO) {
        try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(requiredScopes)
                .build()
            val result = authorizeAwait(request)
            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                if (pendingIntent != null) {
                    return@withContext DriveAuthOutcome.NeedsConsent(pendingIntent)
                }
                return@withContext DriveAuthOutcome.Error("Google authorization required but no prompt was provided.")
            }
            val token = result.accessToken
            if (token.isNullOrBlank()) {
                return@withContext DriveAuthOutcome.Error("Could not obtain a Google Drive access token.")
            }
            cachedAccessToken = token
            val email = fetchUserEmail(token).orEmpty()
            preferences.setDriveConnected(connected = true, email = email)
            DriveAuthOutcome.Authorized(token, email)
        } catch (e: Exception) {
            val detail = e.localizedMessage ?: "Play Services authorization unavailable on this device."
            DriveAuthOutcome.Error(detail)
        }
    }

    suspend fun handleAuthorizationIntentResult(data: Intent?): DriveAuthOutcome =
        withContext(Dispatchers.IO) {
            try {
                val result = Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(data)
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    return@withContext DriveAuthOutcome.Error("Authorization canceled or empty token received.")
                }
                cachedAccessToken = token
                val email = fetchUserEmail(token).orEmpty()
                preferences.setDriveConnected(connected = true, email = email)
                DriveAuthOutcome.Authorized(token, email)
            } catch (e: Exception) {
                DriveAuthOutcome.Error(e.localizedMessage ?: "Google Drive sign-in failed.")
            }
        }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        val token = cachedAccessToken
        cachedAccessToken = null
        if (!token.isNullOrBlank()) {
            runCatching {
                GoogleAuthUtil.clearToken(context, token)
            }
        }
        preferences.setDriveConnected(connected = false, email = "")
    }

    suspend fun syncWithDrive(interactiveConsentHint: Boolean = false): DriveSyncOutcome =
        withContext(Dispatchers.IO) {
            val tokenOutcome = obtainFreshToken(allowCache = true)
            val accessToken = when (tokenOutcome) {
                is DriveAuthOutcome.Authorized -> tokenOutcome.accessToken
                is DriveAuthOutcome.NeedsConsent -> {
                    val msg = "Google Drive permission needs to be renewed."
                    repository.logSyncEvent(SyncDirection.PUSH, SyncLogStatus.FAILED, msg, 0)
                    return@withContext DriveSyncOutcome.NeedsReconnect(tokenOutcome.pendingIntent, msg)
                }
                is DriveAuthOutcome.Error -> {
                    val msg = tokenOutcome.message
                    repository.logSyncEvent(SyncDirection.PUSH, SyncLogStatus.FAILED, msg, 0)
                    return@withContext DriveSyncOutcome.Failed(msg)
                }
            }

            try {
                executeTwoWaySync(accessToken)
            } catch (e: UnauthorizedDriveException) {
                clearTokenCache(accessToken)
                val retryAuth = obtainFreshToken(allowCache = false)
                if (retryAuth is DriveAuthOutcome.Authorized) {
                    try {
                        executeTwoWaySync(retryAuth.accessToken)
                    } catch (inner: Exception) {
                        handleSyncFailure(inner)
                    }
                } else if (retryAuth is DriveAuthOutcome.NeedsConsent && !interactiveConsentHint) {
                    val msg = "Session expired. Tap Connect to re-authorize Drive."
                    repository.logSyncEvent(SyncDirection.PUSH, SyncLogStatus.FAILED, msg, 0)
                    DriveSyncOutcome.NeedsReconnect(retryAuth.pendingIntent, msg)
                } else {
                    handleSyncFailure(e)
                }
            } catch (e: Exception) {
                handleSyncFailure(e)
            }
        }

    private suspend fun executeTwoWaySync(accessToken: String): DriveSyncOutcome {
        val prefs = preferences.settings.first()
        var folderId = prefs.driveFolderId
        if (folderId.isBlank() || !fileExists(accessToken, folderId)) {
            folderId = findFolderId(accessToken) ?: createFolder(accessToken)
        }

        var fileId = prefs.driveFileId
        if (fileId.isBlank() || !fileExists(accessToken, fileId)) {
            fileId = findFileByName(accessToken, folderId, BACKUP_FILE_NAME).orEmpty()
        }

        val pendingBefore = repository.getPendingTotal()
        var mergedCount = 0
        var remoteProfileSnapshot: DriveProfileSnapshotDto? = null

        if (fileId.isNotBlank()) {
            val remoteJson = downloadFileContent(accessToken, fileId)
            val remotePayload = remoteJson?.let { ExportHelper.decodeBackup(it) }
            if (remotePayload != null) {
                remoteProfileSnapshot = remotePayload.profileSnapshot
                val mergeResult = repository.mergeRemotePayload(
                    remote = remotePayload,
                    markMergedAsSynced = true
                )
                mergedCount = mergeResult.totalChanged
            }
        }

        // Also sync dedicated append-only Student ID registry file
        val idRegistryFileId = findFileByName(accessToken, folderId, ID_REGISTRY_FILE_NAME).orEmpty()
        if (idRegistryFileId.isNotBlank()) {
            val remoteIdJson = downloadFileContent(accessToken, idRegistryFileId)
            val remoteRegistry = remoteIdJson?.let { ExportHelper.decodeIdRegistry(it) }
            if (remoteRegistry != null) {
                mergedCount += repository.mergeRemoteIdDtos(remoteRegistry.issuedIds, markAsSynced = true)
            }
        }

        val profile = preferences.studentProfile.first()
        val effectiveProfileForBackup = if (!profile.onboardingCompleted && remoteProfileSnapshot != null) {
            profile.copy(
                studentName = remoteProfileSnapshot.studentName,
                institutionType = remoteProfileSnapshot.institutionType,
                institutionName = remoteProfileSnapshot.institutionName,
                gradeOrYear = remoteProfileSnapshot.gradeOrYear,
                targetPercentage = remoteProfileSnapshot.targetPercentage,
                accentKey = remoteProfileSnapshot.accentKey,
                reminderEnabled = remoteProfileSnapshot.reminderEnabled,
                reminderHour = remoteProfileSnapshot.reminderHour,
                reminderMinute = remoteProfileSnapshot.reminderMinute,
                studentIdCode = remoteProfileSnapshot.studentIdCode,
                idCardDesignIndex = remoteProfileSnapshot.idCardDesignIndex,
                profileLocked = false,
                onboardingCompleted = true
            )
        } else {
            profile
        }

        val mergedPayload: AttendanceBackupPayload = repository.buildBackupPayload(effectiveProfileForBackup)
        val encoded = ExportHelper.encodeBackup(mergedPayload)

        val finalFileId = if (fileId.isBlank()) {
            createNamedJsonFile(accessToken, folderId, BACKUP_FILE_NAME, encoded)
        } else {
            updateBackupFile(accessToken, fileId, encoded)
        }

        // Upload updated append-only rollcall_student_ids.json
        val idRegistryPayload = repository.buildIdRegistryPayload()
        val encodedRegistry = ExportHelper.encodeIdRegistry(idRegistryPayload)
        if (idRegistryFileId.isBlank()) {
            createNamedJsonFile(accessToken, folderId, ID_REGISTRY_FILE_NAME, encodedRegistry)
        } else {
            updateBackupFile(accessToken, idRegistryFileId, encodedRegistry)
        }

        preferences.updateDriveFileIds(folderId, finalFileId)
        repository.markAllSynced()

        val uploadedRecords = mergedPayload.dayLogs.size +
            mergedPayload.subjectLogs.size +
            mergedPayload.events.size +
            mergedPayload.tasks.size +
            idRegistryPayload.issuedIds.size
        val summary = buildString {
            append("Synced ")
            append(mergedPayload.dayLogs.size)
            append(" days, ")
            append(idRegistryPayload.issuedIds.size)
            append(" IDs, ")
            append(mergedPayload.subjects.count { !it.isDeleted })
            append(" subjects, ")
            append(mergedPayload.tasks.count { !it.isDeleted })
            append(" tasks")
            if (mergedCount > 0) {
                append(" ($mergedCount merged)")
            }
        }
        val direction = if (mergedCount > 0 && pendingBefore == 0) {
            SyncDirection.PULL
        } else {
            SyncDirection.PUSH
        }
        repository.logSyncEvent(
            direction = direction,
            status = SyncLogStatus.SUCCESS,
            summary = summary,
            recordsAffected = maxOf(pendingBefore, mergedCount, uploadedRecords),
            driveFileId = finalFileId
        )
        preferences.recordSyncOutcome(System.currentTimeMillis(), summary)
        return DriveSyncOutcome.Success(
            summary = summary,
            fileId = finalFileId,
            mergedFromRemote = mergedCount,
            uploadedCount = uploadedRecords,
            restoredProfileSnapshot = remoteProfileSnapshot
        )
    }

    private suspend fun handleSyncFailure(error: Exception): DriveSyncOutcome {
        val message = error.localizedMessage ?: "Unable to reach Google Drive right now."
        repository.markPendingAsFailed()
        repository.logSyncEvent(
            direction = SyncDirection.PUSH,
            status = SyncLogStatus.FAILED,
            summary = message,
            recordsAffected = repository.getPendingTotal()
        )
        preferences.recordSyncOutcome(System.currentTimeMillis(), "Sync error: $message")
        return DriveSyncOutcome.Failed(message)
    }

    private suspend fun obtainFreshToken(allowCache: Boolean): DriveAuthOutcome {
        val existing = cachedAccessToken
        if (allowCache && !existing.isNullOrBlank()) {
            return DriveAuthOutcome.Authorized(existing, preferences.settings.first().connectedEmail)
        }
        return requestDriveAuthorization()
    }

    private fun clearTokenCache(token: String) {
        cachedAccessToken = null
        runCatching {
            GoogleAuthUtil.clearToken(context, token)
        }
    }

    private suspend fun authorizeAwait(request: AuthorizationRequest): AuthorizationResult =
        suspendCancellableCoroutine { cont ->
            Identity.getAuthorizationClient(context)
                .authorize(request)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener { exc ->
                    if (cont.isActive) cont.resumeWithException(exc)
                }
        }

    private fun fetchUserEmail(accessToken: String): String? {
        val req = Request.Builder()
            .url("https://www.googleapis.com/oauth2/v3/userinfo")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val body = res.body?.string() ?: return@use null
                JSONObject(body).optString("email", "").takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    private fun fileExists(accessToken: String, fileId: String): Boolean {
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId?fields=id,trashed")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        return httpClient.newCall(req).execute().use { res ->
            if (res.code == 401) throw UnauthorizedDriveException()
            if (!res.isSuccessful) return@use false
            val body = res.body?.string() ?: return@use false
            !JSONObject(body).optBoolean("trashed", false)
        }
    }

    private fun findFolderId(accessToken: String): String? {
        val query = "name='$BACKUP_FOLDER_NAME' and mimeType='application/vnd.google-apps.folder' and trashed=false"
        return queryFirstFileId(accessToken, query)
    }

    private fun findFileByName(accessToken: String, folderId: String, fileName: String): String? {
        val query = "name='$fileName' and '$folderId' in parents and trashed=false"
        return queryFirstFileId(accessToken, query)
    }

    private fun queryFirstFileId(accessToken: String, query: String): String? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?q=$encoded&fields=files(id,name)&spaces=drive&pageSize=1")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        return httpClient.newCall(req).execute().use { res ->
            if (res.code == 401) throw UnauthorizedDriveException()
            if (!res.isSuccessful) return@use null
            val body = res.body?.string() ?: return@use null
            val files = JSONObject(body).optJSONArray("files") ?: return@use null
            if (files.length() == 0) null else files.getJSONObject(0).optString("id", "").takeIf { it.isNotBlank() }
        }
    }

    private fun createFolder(accessToken: String): String {
        val json = JSONObject()
            .put("name", BACKUP_FOLDER_NAME)
            .put("mimeType", "application/vnd.google-apps.folder")
            .toString()
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?fields=id")
            .header("Authorization", "Bearer $accessToken")
            .post(json.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        return httpClient.newCall(req).execute().use { res ->
            if (res.code == 401) throw UnauthorizedDriveException()
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) error("Could not create Drive folder (${res.code}).")
            JSONObject(body).getString("id")
        }
    }

    private fun downloadFileContent(accessToken: String, fileId: String): String? {
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        return httpClient.newCall(req).execute().use { res ->
            if (res.code == 401) throw UnauthorizedDriveException()
            if (!res.isSuccessful) return@use null
            res.body?.string()
        }
    }

    private fun createNamedJsonFile(
        accessToken: String,
        folderId: String,
        fileName: String,
        jsonContent: String
    ): String {
        val boundary = "rollcall_boundary_${System.currentTimeMillis()}"
        val metadata = JSONObject()
            .put("name", fileName)
            .put("mimeType", "application/json")
            .put("parents", org.json.JSONArray().put(folderId))
            .toString()

        val multipartBody = buildString {
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadata)
            append("\r\n--$boundary\r\n")
            append("Content-Type: application/json\r\n\r\n")
            append(jsonContent)
            append("\r\n--$boundary--\r\n")
        }

        val mediaType = "multipart/related; boundary=$boundary".toMediaType()
        val req = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id")
            .header("Authorization", "Bearer $accessToken")
            .post(multipartBody.toRequestBody(mediaType))
            .build()
        return httpClient.newCall(req).execute().use { res ->
            if (res.code == 401) throw UnauthorizedDriveException()
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) error("Could not upload backup (${res.code}).")
            JSONObject(body).getString("id")
        }
    }

    private fun updateBackupFile(accessToken: String, fileId: String, jsonContent: String): String {
        val req = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=media&fields=id")
            .header("Authorization", "Bearer $accessToken")
            .patch(jsonContent.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        return httpClient.newCall(req).execute().use { res ->
            if (res.code == 401) throw UnauthorizedDriveException()
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) error("Could not update Drive backup (${res.code}).")
            JSONObject(body).optString("id", fileId)
        }
    }

    private class UnauthorizedDriveException : Exception("Google Drive token expired (401).")
}
