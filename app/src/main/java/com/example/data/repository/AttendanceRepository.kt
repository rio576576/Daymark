package com.example.data.repository

import android.os.Build
import com.example.data.local.AttendanceDao
import com.example.data.local.CalendarEventEntity
import com.example.data.local.DayAttendanceEntity
import com.example.data.local.NoteAttachmentEntity
import com.example.data.local.StudentIdEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.StudyNoteWithAttachments
import com.example.data.local.SubjectAttendanceEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyncLogEntity
import com.example.data.local.TaskEntity
import com.example.data.model.AttendanceBackupPayload
import com.example.data.model.DayAttendanceStatus
import com.example.data.model.DriveDayLogDto
import com.example.data.model.DriveEventDto
import com.example.data.model.DriveProfileSnapshotDto
import com.example.data.model.DriveStudentIdDto
import com.example.data.model.DriveStudyNoteDto
import com.example.data.model.DriveSubjectDto
import com.example.data.model.DriveSubjectLogDto
import com.example.data.model.DriveTaskDto
import com.example.data.model.EventCategory
import com.example.data.model.NoteAttachmentType
import com.example.data.model.NoteCategory
import com.example.data.model.StudentIdRegistryPayload
import com.example.data.model.StudentProfile
import com.example.data.model.SubjectAttendanceStatus
import com.example.data.model.SyncDirection
import com.example.data.model.SyncLogStatus
import com.example.data.model.SyncState
import com.example.data.model.TaskPriority
import com.example.data.model.RollCallIdCardDesigns
import com.example.data.model.idCardDesignName
import com.example.util.PhotoStorageHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

data class PendingAttachmentInput(
    val id: String = UUID.randomUUID().toString(),
    val type: NoteAttachmentType,
    val filePath: String,
    val displayName: String = "",
    val sizeBytes: Long = 0L,
    val pageCount: Int = 0
)

data class MergeResult(
    val subjectsMerged: Int,
    val dayLogsMerged: Int,
    val subjectLogsMerged: Int,
    val eventsMerged: Int,
    val tasksMerged: Int = 0,
    val idsMerged: Int = 0,
    val notesMerged: Int = 0
) {
    val totalChanged: Int
        get() = subjectsMerged + dayLogsMerged + subjectLogsMerged + eventsMerged + tasksMerged + idsMerged + notesMerged
}

class AttendanceRepository(private val dao: AttendanceDao) {

    val activeSubjects: Flow<List<SubjectEntity>> = dao.observeActiveSubjects()
    val allDayAttendance: Flow<List<DayAttendanceEntity>> = dao.observeAllDayAttendance()
    val allSubjectAttendance: Flow<List<SubjectAttendanceEntity>> = dao.observeAllSubjectAttendance()
    val activeEvents: Flow<List<CalendarEventEntity>> = dao.observeActiveEvents()
    val activeTasks: Flow<List<TaskEntity>> = dao.observeActiveTasks()
    val activeNotes: Flow<List<StudyNoteWithAttachments>> = dao.observeActiveNotesWithAttachments()
    val issuedStudentIds: Flow<List<StudentIdEntity>> = dao.observeAllStudentIds()
    val syncLogs: Flow<List<SyncLogEntity>> = dao.observeSyncLogs()

    val pendingChangeCount: Flow<Int> = combine(
        combine(
            dao.observePendingSubjectCount(),
            dao.observePendingDayCount(),
            dao.observePendingSubjectLogCount()
        ) { s, d, sl -> s + d + sl },
        dao.observePendingEventCount(),
        dao.observePendingTaskCount(),
        combine(
            dao.observePendingStudentIdCount(),
            dao.observePendingNoteCount()
        ) { ids, n -> ids + n }
    ) { core, e, t, extras -> core + e + t + extras }

    suspend fun getPendingTotal(): Int =
        dao.getPendingSubjectCount() +
            dao.getPendingDayCount() +
            dao.getPendingSubjectLogCount() +
            dao.getPendingEventCount() +
            dao.getPendingTaskCount() +
            dao.getPendingStudentIdCount() +
            dao.getPendingNoteCount()

    suspend fun markDayAttendance(date: String, status: DayAttendanceStatus, note: String? = null) {
        val existing = dao.getDayAttendanceByDate(date)
        dao.upsertDayAttendance(
            DayAttendanceEntity(
                date = date,
                status = status.code,
                note = note ?: existing?.note ?: "",
                updatedAt = System.currentTimeMillis(),
                syncState = SyncState.PENDING.code
            )
        )
    }

    suspend fun markSubjectAttendance(
        subjectId: String,
        date: String,
        status: SubjectAttendanceStatus,
        note: String? = null
    ) {
        val id = "${subjectId}_${date}"
        val existing = dao.getSubjectAttendanceById(id)
        dao.upsertSubjectAttendance(
            SubjectAttendanceEntity(
                id = id,
                subjectId = subjectId,
                date = date,
                status = status.code,
                note = note ?: existing?.note ?: "",
                updatedAt = System.currentTimeMillis(),
                syncState = SyncState.PENDING.code
            )
        )
    }

    suspend fun saveSubject(
        existingId: String? = null,
        name: String,
        code: String,
        roomOrTeacher: String,
        weekdaysMask: Int,
        accentKey: String,
        photoPath: String?
    ): String {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { dao.getSubjectById(it) }
        val id = existingId ?: UUID.randomUUID().toString()
        if (existing?.photoPath != null && existing.photoPath != photoPath) {
            PhotoStorageHelper.deleteLocalPhoto(existing.photoPath)
        }
        dao.upsertSubject(
            SubjectEntity(
                id = id,
                name = name.trim(),
                code = code.trim(),
                roomOrTeacher = roomOrTeacher.trim(),
                weekdaysMask = weekdaysMask,
                accentKey = accentKey,
                photoPath = photoPath,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                isDeleted = false,
                syncState = SyncState.PENDING.code
            )
        )
        return id
    }

    suspend fun deleteSubject(id: String) {
        val existing = dao.getSubjectById(id)
        PhotoStorageHelper.deleteLocalPhoto(existing?.photoPath)
        dao.softDeleteSubject(id, System.currentTimeMillis())
    }

    suspend fun saveEvent(
        existingId: String? = null,
        title: String,
        category: EventCategory,
        date: String,
        timeLabel: String,
        description: String,
        photoPath: String?
    ): String {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { dao.getEventById(it) }
        val id = existingId ?: UUID.randomUUID().toString()
        if (existing?.photoPath != null && existing.photoPath != photoPath) {
            PhotoStorageHelper.deleteLocalPhoto(existing.photoPath)
        }
        dao.upsertEvent(
            CalendarEventEntity(
                id = id,
                title = title.trim(),
                category = category.code,
                date = date,
                timeLabel = timeLabel.trim(),
                description = description.trim(),
                photoPath = photoPath,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                isDeleted = false,
                syncState = SyncState.PENDING.code
            )
        )
        return id
    }

    suspend fun deleteEvent(id: String) {
        val existing = dao.getEventById(id)
        PhotoStorageHelper.deleteLocalPhoto(existing?.photoPath)
        dao.softDeleteEvent(id, System.currentTimeMillis())
    }

    suspend fun saveTask(
        existingId: String? = null,
        title: String,
        notes: String,
        dueDate: String,
        dueTimeLabel: String,
        priority: TaskPriority,
        subjectName: String,
        isCompleted: Boolean = false
    ): String {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { dao.getTaskById(it) }
        val id = existingId ?: UUID.randomUUID().toString()
        dao.upsertTask(
            TaskEntity(
                id = id,
                title = title.trim(),
                notes = notes.trim(),
                dueDate = dueDate.trim(),
                dueTimeLabel = dueTimeLabel.trim(),
                priority = priority.code,
                subjectName = subjectName.trim(),
                isCompleted = existing?.isCompleted ?: isCompleted,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                isDeleted = false,
                syncState = SyncState.PENDING.code
            )
        )
        return id
    }

    suspend fun toggleTaskCompleted(id: String, completed: Boolean) {
        dao.setTaskCompleted(id, completed, System.currentTimeMillis())
    }

    suspend fun deleteTask(id: String) {
        dao.softDeleteTask(id, System.currentTimeMillis())
    }

    suspend fun clearCompletedTasks() {
        dao.softDeleteCompletedTasks(System.currentTimeMillis())
    }

    suspend fun saveNote(
        existingId: String? = null,
        title: String,
        body: String,
        category: NoteCategory,
        subjectName: String,
        attachments: List<PendingAttachmentInput>
    ): String {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { dao.getNoteById(it) }
        val id = existingId ?: UUID.randomUUID().toString()
        val fallbackTitle = when {
            title.isNotBlank() -> title.trim()
            attachments.any { it.type == NoteAttachmentType.PDF } ->
                attachments.first { it.type == NoteAttachmentType.PDF }.displayName.removeSuffix(".pdf")
            else -> "${category.label} Note"
        }
        dao.upsertNote(
            StudyNoteEntity(
                id = id,
                title = fallbackTitle,
                body = body.trim(),
                category = category.code,
                subjectName = subjectName.trim(),
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                isDeleted = false,
                syncState = SyncState.PENDING.code
            )
        )

        val previous = dao.getAttachmentsForNote(id)
        val keepPaths = attachments.map { it.filePath }.toSet()
        previous.filter { it.filePath !in keepPaths }.forEach { removed ->
            PhotoStorageHelper.deleteLocalPhoto(removed.filePath)
        }
        dao.deleteAttachmentsForNote(id)
        if (attachments.isNotEmpty()) {
            val entities = attachments.mapIndexed { index, item ->
                NoteAttachmentEntity(
                    id = item.id,
                    noteId = id,
                    type = item.type.code,
                    filePath = item.filePath,
                    displayName = item.displayName,
                    sizeBytes = item.sizeBytes,
                    pageCount = item.pageCount,
                    orderIndex = index,
                    createdAt = now + index
                )
            }
            dao.insertAttachments(entities)
        }
        return id
    }

    suspend fun deleteNoteAttachment(attachmentId: String) {
        val existing = dao.getAttachmentById(attachmentId) ?: return
        PhotoStorageHelper.deleteLocalPhoto(existing.filePath)
        dao.deleteAttachmentById(attachmentId)
        val parent = dao.getNoteById(existing.noteId)
        if (parent != null) {
            dao.upsertNote(parent.copy(updatedAt = System.currentTimeMillis(), syncState = SyncState.PENDING.code))
        }
    }

    suspend fun deleteNote(id: String) {
        val attachments = dao.getAttachmentsForNote(id)
        attachments.forEach { PhotoStorageHelper.deleteLocalPhoto(it.filePath) }
        dao.deleteAttachmentsForNote(id)
        dao.softDeleteNote(id, System.currentTimeMillis())
    }

    suspend fun recordIssuedStudentId(profile: StudentProfile) {
        if (profile.studentIdCode.isBlank()) return
        val entity = StudentIdEntity(
            idCode = profile.studentIdCode,
            studentName = profile.studentName.trim(),
            institutionType = profile.institutionType,
            institutionName = profile.institutionName.trim(),
            gradeOrYear = profile.gradeOrYear.trim(),
            designIndex = profile.idCardDesignIndex.coerceIn(0, RollCallIdCardDesigns.lastIndex),
            designName = idCardDesignName(profile.idCardDesignIndex),
            targetPercentage = profile.targetPercentage,
            deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            createdAt = System.currentTimeMillis(),
            syncState = SyncState.PENDING.code
        )
        dao.insertStudentIdIfAbsent(entity)
    }

    suspend fun buildIdRegistryPayload(): StudentIdRegistryPayload {
        val list = dao.getAllStudentIds().map {
            DriveStudentIdDto(
                idCode = it.idCode,
                studentName = it.studentName,
                institutionType = it.institutionType,
                institutionName = it.institutionName,
                gradeOrYear = it.gradeOrYear,
                designIndex = it.designIndex,
                designName = it.designName,
                targetPercentage = it.targetPercentage,
                deviceLabel = it.deviceLabel,
                createdAt = it.createdAt
            )
        }.sortedByDescending { it.createdAt }
        return StudentIdRegistryPayload(
            schemaVersion = 1,
            updatedAt = System.currentTimeMillis(),
            issuedIds = list
        )
    }

    suspend fun mergeRemoteIdDtos(remoteIds: List<DriveStudentIdDto>, markAsSynced: Boolean): Int {
        if (remoteIds.isEmpty()) return 0
        val existing = dao.getAllStudentIds().associateBy { it.idCode }
        val toInsert = remoteIds.filter { dto -> dto.idCode.isNotBlank() && dto.idCode !in existing }
            .map { dto ->
                StudentIdEntity(
                    idCode = dto.idCode,
                    studentName = dto.studentName,
                    institutionType = dto.institutionType,
                    institutionName = dto.institutionName,
                    gradeOrYear = dto.gradeOrYear,
                    designIndex = dto.designIndex.coerceIn(0, RollCallIdCardDesigns.lastIndex),
                    designName = dto.designName.ifBlank { idCardDesignName(dto.designIndex) },
                    targetPercentage = dto.targetPercentage,
                    deviceLabel = dto.deviceLabel,
                    createdAt = dto.createdAt,
                    syncState = if (markAsSynced) SyncState.SYNCED.code else SyncState.PENDING.code
                )
            }
        if (toInsert.isNotEmpty()) dao.upsertStudentIds(toInsert)
        return toInsert.size
    }

    suspend fun buildBackupPayload(profile: StudentProfile? = null): AttendanceBackupPayload {
        val snapshot = profile?.takeIf { it.onboardingCompleted || it.studentIdCode.isNotBlank() }?.let {
            DriveProfileSnapshotDto(
                studentName = it.studentName,
                institutionType = it.institutionType,
                institutionName = it.institutionName,
                gradeOrYear = it.gradeOrYear,
                targetPercentage = it.targetPercentage,
                accentKey = it.accentKey,
                reminderEnabled = it.reminderEnabled,
                reminderHour = it.reminderHour,
                reminderMinute = it.reminderMinute,
                studentIdCode = it.studentIdCode,
                idCardDesignIndex = it.idCardDesignIndex.coerceIn(0, RollCallIdCardDesigns.lastIndex),
                profileLocked = it.profileLocked
            )
        }
        return AttendanceBackupPayload(
            schemaVersion = 5,
            exportedAt = System.currentTimeMillis(),
            deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            institutionName = profile?.institutionName.orEmpty(),
            gradeOrYear = profile?.gradeOrYear.orEmpty(),
            targetPercentage = profile?.targetPercentage ?: 75,
            subjects = dao.getAllSubjectsIncludingDeleted().map {
                DriveSubjectDto(
                    id = it.id,
                    name = it.name,
                    code = it.code,
                    roomOrTeacher = it.roomOrTeacher,
                    weekdaysMask = it.weekdaysMask,
                    accentKey = it.accentKey,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            dayLogs = dao.getAllDayAttendance().map {
                DriveDayLogDto(
                    date = it.date,
                    status = it.status,
                    note = it.note,
                    updatedAt = it.updatedAt
                )
            },
            subjectLogs = dao.getAllSubjectAttendance().map {
                DriveSubjectLogDto(
                    id = it.id,
                    subjectId = it.subjectId,
                    date = it.date,
                    status = it.status,
                    note = it.note,
                    updatedAt = it.updatedAt
                )
            },
            events = dao.getAllEventsIncludingDeleted().map {
                DriveEventDto(
                    id = it.id,
                    title = it.title,
                    category = it.category,
                    date = it.date,
                    timeLabel = it.timeLabel,
                    description = it.description,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            tasks = dao.getAllTasksIncludingDeleted().map {
                DriveTaskDto(
                    id = it.id,
                    title = it.title,
                    notes = it.notes,
                    dueDate = it.dueDate,
                    dueTimeLabel = it.dueTimeLabel,
                    priority = it.priority,
                    subjectName = it.subjectName,
                    isCompleted = it.isCompleted,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            issuedIds = dao.getAllStudentIds().map {
                DriveStudentIdDto(
                    idCode = it.idCode,
                    studentName = it.studentName,
                    institutionType = it.institutionType,
                    institutionName = it.institutionName,
                    gradeOrYear = it.gradeOrYear,
                    designIndex = it.designIndex,
                    designName = it.designName,
                    targetPercentage = it.targetPercentage,
                    deviceLabel = it.deviceLabel,
                    createdAt = it.createdAt
                )
            },
            profileSnapshot = snapshot,
            notes = dao.getAllNotesIncludingDeleted().map {
                DriveStudyNoteDto(
                    id = it.id,
                    title = it.title,
                    body = it.body,
                    category = it.category,
                    subjectName = it.subjectName,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            }
        )
    }

    suspend fun mergeRemotePayload(
        remote: AttendanceBackupPayload,
        markMergedAsSynced: Boolean
    ): MergeResult {
        val syncState = if (markMergedAsSynced) SyncState.SYNCED.code else SyncState.PENDING.code

        val localSubjects = dao.getAllSubjectsIncludingDeleted().associateBy { it.id }
        val subjectsToUpsert = remote.subjects.filter { dto ->
            val local = localSubjects[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map { dto ->
            SubjectEntity(
                id = dto.id,
                name = dto.name,
                code = dto.code,
                roomOrTeacher = dto.roomOrTeacher,
                weekdaysMask = dto.weekdaysMask,
                accentKey = dto.accentKey,
                photoPath = localSubjects[dto.id]?.photoPath, // preserve local photo cover
                createdAt = dto.createdAt,
                updatedAt = dto.updatedAt,
                isDeleted = dto.isDeleted,
                syncState = syncState
            )
        }
        if (subjectsToUpsert.isNotEmpty()) dao.upsertSubjects(subjectsToUpsert)

        val localDays = dao.getAllDayAttendance().associateBy { it.date }
        val daysToUpsert = remote.dayLogs.filter { dto ->
            val local = localDays[dto.date]
            local == null || dto.updatedAt > local.updatedAt
        }.map { dto ->
            DayAttendanceEntity(
                date = dto.date,
                status = dto.status,
                note = dto.note,
                updatedAt = dto.updatedAt,
                syncState = syncState
            )
        }
        if (daysToUpsert.isNotEmpty()) dao.upsertDayAttendanceList(daysToUpsert)

        val localSubjectLogs = dao.getAllSubjectAttendance().associateBy { it.id }
        val subjectLogsToUpsert = remote.subjectLogs.filter { dto ->
            val local = localSubjectLogs[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map { dto ->
            SubjectAttendanceEntity(
                id = dto.id,
                subjectId = dto.subjectId,
                date = dto.date,
                status = dto.status,
                note = dto.note,
                updatedAt = dto.updatedAt,
                syncState = syncState
            )
        }
        if (subjectLogsToUpsert.isNotEmpty()) dao.upsertSubjectAttendanceList(subjectLogsToUpsert)

        val localEvents = dao.getAllEventsIncludingDeleted().associateBy { it.id }
        val eventsToUpsert = remote.events.filter { dto ->
            val local = localEvents[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map { dto ->
            CalendarEventEntity(
                id = dto.id,
                title = dto.title,
                category = dto.category,
                date = dto.date,
                timeLabel = dto.timeLabel,
                description = dto.description,
                photoPath = localEvents[dto.id]?.photoPath, // preserve local photo cover
                createdAt = dto.createdAt,
                updatedAt = dto.updatedAt,
                isDeleted = dto.isDeleted,
                syncState = syncState
            )
        }
        if (eventsToUpsert.isNotEmpty()) dao.upsertEvents(eventsToUpsert)

        val localTasks = dao.getAllTasksIncludingDeleted().associateBy { it.id }
        val tasksToUpsert = remote.tasks.filter { dto ->
            val local = localTasks[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map { dto ->
            TaskEntity(
                id = dto.id,
                title = dto.title,
                notes = dto.notes,
                dueDate = dto.dueDate,
                dueTimeLabel = dto.dueTimeLabel,
                priority = dto.priority,
                subjectName = dto.subjectName,
                isCompleted = dto.isCompleted,
                createdAt = dto.createdAt,
                updatedAt = dto.updatedAt,
                isDeleted = dto.isDeleted,
                syncState = syncState
            )
        }
        if (tasksToUpsert.isNotEmpty()) dao.upsertTasks(tasksToUpsert)

        val idsMerged = mergeRemoteIdDtos(remote.issuedIds, markAsSynced = markMergedAsSynced)

        val localNotes = dao.getAllNotesIncludingDeleted().associateBy { it.id }
        val notesToUpsert = remote.notes.filter { dto ->
            val local = localNotes[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map { dto ->
            StudyNoteEntity(
                id = dto.id,
                title = dto.title,
                body = dto.body,
                category = dto.category,
                subjectName = dto.subjectName,
                createdAt = dto.createdAt,
                updatedAt = dto.updatedAt,
                isDeleted = dto.isDeleted,
                syncState = syncState
            )
        }
        if (notesToUpsert.isNotEmpty()) dao.upsertNotes(notesToUpsert)

        return MergeResult(
            subjectsMerged = subjectsToUpsert.size,
            dayLogsMerged = daysToUpsert.size,
            subjectLogsMerged = subjectLogsToUpsert.size,
            eventsMerged = eventsToUpsert.size,
            tasksMerged = tasksToUpsert.size,
            idsMerged = idsMerged,
            notesMerged = notesToUpsert.size
        )
    }

    suspend fun markAllSynced() {
        dao.updateAllSubjectsSyncState(SyncState.SYNCED.code)
        dao.updateAllDayAttendanceSyncState(SyncState.SYNCED.code)
        dao.updateAllSubjectAttendanceSyncState(SyncState.SYNCED.code)
        dao.updateAllEventsSyncState(SyncState.SYNCED.code)
        dao.updateAllTasksSyncState(SyncState.SYNCED.code)
        dao.updateAllStudentIdsSyncState(SyncState.SYNCED.code)
        dao.updateAllNotesSyncState(SyncState.SYNCED.code)
    }

    suspend fun markPendingAsFailed() {
        dao.markPendingDayAttendanceFailed()
        dao.markPendingSubjectAttendanceFailed()
    }

    suspend fun logSyncEvent(
        direction: SyncDirection,
        status: SyncLogStatus,
        summary: String,
        recordsAffected: Int,
        driveFileId: String? = null
    ) {
        dao.insertSyncLog(
            SyncLogEntity(
                timestamp = System.currentTimeMillis(),
                direction = direction.code,
                status = status.code,
                summary = summary,
                recordsAffected = recordsAffected,
                driveFileId = driveFileId
            )
        )
    }

    suspend fun getAllSubjectsSnapshot(): List<SubjectEntity> =
        dao.getAllSubjectsIncludingDeleted().filter { !it.isDeleted }

    suspend fun getAllDayLogsSnapshot(): List<DayAttendanceEntity> = dao.getAllDayAttendance()

    suspend fun getAllSubjectLogsSnapshot(): List<SubjectAttendanceEntity> = dao.getAllSubjectAttendance()

    suspend fun getAllEventsSnapshot(): List<CalendarEventEntity> =
        dao.getAllEventsIncludingDeleted().filter { !it.isDeleted }

    suspend fun getAllTasksSnapshot(): List<TaskEntity> =
        dao.getAllTasksIncludingDeleted().filter { !it.isDeleted }

    suspend fun getAllIssuedIdsSnapshot(): List<StudentIdEntity> =
        dao.getAllStudentIds()
}
