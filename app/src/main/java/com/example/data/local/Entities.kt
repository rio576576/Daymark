package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.data.model.DayAttendanceStatus
import com.example.data.model.EventCategory
import com.example.data.model.NoteAttachmentType
import com.example.data.model.NoteCategory
import com.example.data.model.SubjectAttendanceStatus
import com.example.data.model.SyncState

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val code: String = "",
    val roomOrTeacher: String = "",
    val weekdaysMask: Int = 0b0011111, // Mon-Fri default
    val accentKey: String = "sand",
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val syncState: String = SyncState.PENDING.code
)

@Entity(tableName = "day_attendance")
data class DayAttendanceEntity(
    @PrimaryKey val date: String,
    val status: String = DayAttendanceStatus.PRESENT.code,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val syncState: String = SyncState.PENDING.code
)

@Entity(
    tableName = "subject_attendance",
    indices = [
        Index(value = ["subjectId", "date"]),
        Index(value = ["date"])
    ]
)
data class SubjectAttendanceEntity(
    @PrimaryKey val id: String, // "${subjectId}_${date}"
    val subjectId: String,
    val date: String,
    val status: String = SubjectAttendanceStatus.PRESENT.code,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val syncState: String = SyncState.PENDING.code
)

@Entity(
    tableName = "calendar_events",
    indices = [Index(value = ["date"])]
)
data class CalendarEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String = EventCategory.EVENT.code,
    val date: String,
    val timeLabel: String = "",
    val description: String = "",
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val syncState: String = SyncState.PENDING.code
)

@Entity(
    tableName = "tasks",
    indices = [Index(value = ["dueDate"]), Index(value = ["isCompleted"])]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String = "",
    val dueDate: String = "",
    val dueTimeLabel: String = "",
    val priority: String = "MEDIUM",
    val subjectName: String = "",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val syncState: String = SyncState.PENDING.code
)

@Entity(tableName = "student_ids")
data class StudentIdEntity(
    @PrimaryKey val idCode: String,
    val studentName: String,
    val institutionType: String,
    val institutionName: String,
    val gradeOrYear: String,
    val designIndex: Int,
    val designName: String,
    val targetPercentage: Int,
    val deviceLabel: String,
    val createdAt: Long = System.currentTimeMillis(),
    val syncState: String = SyncState.PENDING.code
)

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestamp: Long = System.currentTimeMillis(),
    val direction: String,
    val status: String,
    val summary: String,
    val recordsAffected: Int = 0,
    val driveFileId: String? = null
)

@Entity(
    tableName = "study_notes",
    indices = [
        Index(value = ["category"]),
        Index(value = ["updatedAt"])
    ]
)
data class StudyNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String = "",
    val category: String = NoteCategory.TEXTBOOK.code,
    val subjectName: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val syncState: String = SyncState.PENDING.code
)

@Entity(
    tableName = "note_attachments",
    foreignKeys = [
        ForeignKey(
            entity = StudyNoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["noteId"])]
)
data class NoteAttachmentEntity(
    @PrimaryKey val id: String,
    val noteId: String,
    val type: String = NoteAttachmentType.IMAGE.code,
    val filePath: String,
    val displayName: String = "",
    val sizeBytes: Long = 0L,
    val pageCount: Int = 0,
    val orderIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class StudyNoteWithAttachments(
    @Embedded val note: StudyNoteEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val attachments: List<NoteAttachmentEntity> = emptyList()
) {
    val images: List<NoteAttachmentEntity>
        get() = attachments
            .filter { it.type == NoteAttachmentType.IMAGE.code }
            .sortedWith(compareBy({ it.orderIndex }, { it.createdAt }))

    val pdfs: List<NoteAttachmentEntity>
        get() = attachments
            .filter { it.type == NoteAttachmentType.PDF.code }
            .sortedWith(compareBy({ it.orderIndex }, { it.createdAt }))
}
