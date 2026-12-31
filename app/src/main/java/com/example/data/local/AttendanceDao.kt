package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {

    // Subjects
    @Query("SELECT * FROM subjects WHERE isDeleted = 0 ORDER BY createdAt ASC")
    fun observeActiveSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects")
    suspend fun getAllSubjectsIncludingDeleted(): List<SubjectEntity>

    @Query("SELECT * FROM subjects WHERE id = :id LIMIT 1")
    suspend fun getSubjectById(id: String): SubjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubject(entity: SubjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubjects(entities: List<SubjectEntity>)

    @Query("UPDATE subjects SET isDeleted = 1, updatedAt = :updatedAt, syncState = 'PENDING' WHERE id = :id")
    suspend fun softDeleteSubject(id: String, updatedAt: Long)

    @Query("UPDATE subjects SET syncState = :state")
    suspend fun updateAllSubjectsSyncState(state: String)

    @Query("SELECT COUNT(*) FROM subjects WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    fun observePendingSubjectCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM subjects WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    suspend fun getPendingSubjectCount(): Int

    // Whole-day attendance
    @Query("SELECT * FROM day_attendance ORDER BY date DESC")
    fun observeAllDayAttendance(): Flow<List<DayAttendanceEntity>>

    @Query("SELECT * FROM day_attendance WHERE date = :date LIMIT 1")
    suspend fun getDayAttendanceByDate(date: String): DayAttendanceEntity?

    @Query("SELECT * FROM day_attendance")
    suspend fun getAllDayAttendance(): List<DayAttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDayAttendance(entity: DayAttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDayAttendanceList(entities: List<DayAttendanceEntity>)

    @Query("UPDATE day_attendance SET syncState = :state")
    suspend fun updateAllDayAttendanceSyncState(state: String)

    @Query("UPDATE day_attendance SET syncState = 'FAILED' WHERE syncState = 'PENDING'")
    suspend fun markPendingDayAttendanceFailed()

    @Query("SELECT COUNT(*) FROM day_attendance WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    fun observePendingDayCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM day_attendance WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    suspend fun getPendingDayCount(): Int

    // Subject attendance
    @Query("SELECT * FROM subject_attendance ORDER BY date DESC, updatedAt DESC")
    fun observeAllSubjectAttendance(): Flow<List<SubjectAttendanceEntity>>

    @Query("SELECT * FROM subject_attendance WHERE id = :id LIMIT 1")
    suspend fun getSubjectAttendanceById(id: String): SubjectAttendanceEntity?

    @Query("SELECT * FROM subject_attendance")
    suspend fun getAllSubjectAttendance(): List<SubjectAttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubjectAttendance(entity: SubjectAttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubjectAttendanceList(entities: List<SubjectAttendanceEntity>)

    @Query("UPDATE subject_attendance SET syncState = :state")
    suspend fun updateAllSubjectAttendanceSyncState(state: String)

    @Query("UPDATE subject_attendance SET syncState = 'FAILED' WHERE syncState = 'PENDING'")
    suspend fun markPendingSubjectAttendanceFailed()

    @Query("SELECT COUNT(*) FROM subject_attendance WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    fun observePendingSubjectLogCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM subject_attendance WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    suspend fun getPendingSubjectLogCount(): Int

    // Calendar events
    @Query("SELECT * FROM calendar_events WHERE isDeleted = 0 ORDER BY date ASC, createdAt ASC")
    fun observeActiveEvents(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events")
    suspend fun getAllEventsIncludingDeleted(): List<CalendarEventEntity>

    @Query("SELECT * FROM calendar_events WHERE id = :id LIMIT 1")
    suspend fun getEventById(id: String): CalendarEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(entity: CalendarEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvents(entities: List<CalendarEventEntity>)

    @Query("UPDATE calendar_events SET isDeleted = 1, updatedAt = :updatedAt, syncState = 'PENDING' WHERE id = :id")
    suspend fun softDeleteEvent(id: String, updatedAt: Long)

    @Query("UPDATE calendar_events SET syncState = :state")
    suspend fun updateAllEventsSyncState(state: String)

    @Query("SELECT COUNT(*) FROM calendar_events WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    fun observePendingEventCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM calendar_events WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    suspend fun getPendingEventCount(): Int

    // Tasks
    @Query("SELECT * FROM tasks WHERE isDeleted = 0 ORDER BY isCompleted ASC, CASE WHEN dueDate = '' THEN 1 ELSE 0 END ASC, dueDate ASC, createdAt DESC")
    fun observeActiveTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksIncludingDeleted(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(entity: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(entities: List<TaskEntity>)

    @Query("UPDATE tasks SET isCompleted = :completed, updatedAt = :updatedAt, syncState = 'PENDING' WHERE id = :id")
    suspend fun setTaskCompleted(id: String, completed: Boolean, updatedAt: Long)

    @Query("UPDATE tasks SET isDeleted = 1, updatedAt = :updatedAt, syncState = 'PENDING' WHERE id = :id")
    suspend fun softDeleteTask(id: String, updatedAt: Long)

    @Query("UPDATE tasks SET isDeleted = 1, updatedAt = :updatedAt, syncState = 'PENDING' WHERE isCompleted = 1 AND isDeleted = 0")
    suspend fun softDeleteCompletedTasks(updatedAt: Long)

    @Query("UPDATE tasks SET syncState = :state")
    suspend fun updateAllTasksSyncState(state: String)

    @Query("SELECT COUNT(*) FROM tasks WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    fun observePendingTaskCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tasks WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    suspend fun getPendingTaskCount(): Int

    // Issued Student IDs Registry (append-only)
    @Query("SELECT * FROM student_ids ORDER BY createdAt DESC")
    fun observeAllStudentIds(): Flow<List<StudentIdEntity>>

    @Query("SELECT * FROM student_ids")
    suspend fun getAllStudentIds(): List<StudentIdEntity>

    @Query("SELECT * FROM student_ids WHERE idCode = :idCode LIMIT 1")
    suspend fun getStudentIdByCode(idCode: String): StudentIdEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStudentIdIfAbsent(entity: StudentIdEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudentIds(entities: List<StudentIdEntity>)

    @Query("UPDATE student_ids SET syncState = :state")
    suspend fun updateAllStudentIdsSyncState(state: String)

    @Query("SELECT COUNT(*) FROM student_ids WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    fun observePendingStudentIdCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM student_ids WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    suspend fun getPendingStudentIdCount(): Int

    // Study notes & attachments (photos + PDFs)
    @Transaction
    @Query("SELECT * FROM study_notes WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeActiveNotesWithAttachments(): Flow<List<StudyNoteWithAttachments>>

    @Query("SELECT * FROM study_notes")
    suspend fun getAllNotesIncludingDeleted(): List<StudyNoteEntity>

    @Query("SELECT * FROM study_notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: String): StudyNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(entity: StudyNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotes(entities: List<StudyNoteEntity>)

    @Query("UPDATE study_notes SET isDeleted = 1, updatedAt = :updatedAt, syncState = 'PENDING' WHERE id = :id")
    suspend fun softDeleteNote(id: String, updatedAt: Long)

    @Query("UPDATE study_notes SET syncState = :state")
    suspend fun updateAllNotesSyncState(state: String)

    @Query("SELECT COUNT(*) FROM study_notes WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    fun observePendingNoteCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM study_notes WHERE syncState = 'PENDING' OR syncState = 'FAILED'")
    suspend fun getPendingNoteCount(): Int

    @Query("SELECT * FROM note_attachments WHERE noteId = :noteId ORDER BY orderIndex ASC, createdAt ASC")
    suspend fun getAttachmentsForNote(noteId: String): List<NoteAttachmentEntity>

    @Query("SELECT * FROM note_attachments WHERE id = :id LIMIT 1")
    suspend fun getAttachmentById(id: String): NoteAttachmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachments(entities: List<NoteAttachmentEntity>)

    @Query("DELETE FROM note_attachments WHERE id = :id")
    suspend fun deleteAttachmentById(id: String)

    @Query("DELETE FROM note_attachments WHERE noteId = :noteId")
    suspend fun deleteAttachmentsForNote(noteId: String)

    // Sync logs
    @Query("SELECT * FROM sync_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeSyncLogs(): Flow<List<SyncLogEntity>>

    @Insert
    suspend fun insertSyncLog(log: SyncLogEntity)

    @Query("DELETE FROM sync_logs")
    suspend fun clearSyncLogs()
}
