package com.example.util

import com.example.data.local.CalendarEventEntity
import com.example.data.local.DayAttendanceEntity
import com.example.data.local.StudentIdEntity
import com.example.data.local.SubjectAttendanceEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.TaskEntity
import com.example.data.model.AttendanceBackupPayload
import com.example.data.model.StudentIdRegistryPayload
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object ExportHelper {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val backupAdapter = moshi.adapter(AttendanceBackupPayload::class.java).indent("  ")
    private val idRegistryAdapter = moshi.adapter(StudentIdRegistryPayload::class.java).indent("  ")

    fun encodeBackup(payload: AttendanceBackupPayload): String = backupAdapter.toJson(payload)

    fun decodeBackup(json: String): AttendanceBackupPayload? =
        runCatching { backupAdapter.fromJson(json) }.getOrNull()

    fun encodeIdRegistry(payload: StudentIdRegistryPayload): String = idRegistryAdapter.toJson(payload)

    fun decodeIdRegistry(json: String): StudentIdRegistryPayload? =
        runCatching { idRegistryAdapter.fromJson(json) }.getOrNull()

    fun buildCsv(
        subjects: List<SubjectEntity>,
        dayLogs: List<DayAttendanceEntity>,
        subjectLogs: List<SubjectAttendanceEntity>,
        events: List<CalendarEventEntity>,
        tasks: List<TaskEntity> = emptyList(),
        issuedIds: List<StudentIdEntity> = emptyList()
    ): String {
        val subjectMap = subjects.associateBy { it.id }
        val sb = StringBuilder()

        sb.appendLine("Type,Date,Title/Subject,Code,Status/Category,Note/Description,Sync State")
        issuedIds.sortedByDescending { it.createdAt }.forEach { id ->
            sb.append("StudentID,")
                .append(esc(DateUtils.formatLogTimestamp(id.createdAt))).append(',')
                .append(esc(id.studentName)).append(',')
                .append(esc(id.idCode)).append(',')
                .append(esc("${id.institutionName} · ${id.gradeOrYear}")).append(',')
                .append(esc("Design: ${id.designName}")).append(',')
                .append(esc(id.syncState))
                .appendLine()
        }
        dayLogs.sortedByDescending { it.date }.forEach { log ->
            sb.append("Day,")
                .append(esc(log.date)).append(',')
                .append(esc("College Day")).append(',')
                .append(',')
                .append(esc(log.status)).append(',')
                .append(esc(log.note)).append(',')
                .append(esc(log.syncState))
                .appendLine()
        }
        subjectLogs.sortedByDescending { it.date }.forEach { log ->
            val sub = subjectMap[log.subjectId]
            sb.append("Subject,")
                .append(esc(log.date)).append(',')
                .append(esc(sub?.name ?: "Subject")).append(',')
                .append(esc(sub?.code ?: "")).append(',')
                .append(esc(log.status)).append(',')
                .append(esc(log.note)).append(',')
                .append(esc(log.syncState))
                .appendLine()
        }
        events.sortedBy { it.date }.forEach { ev ->
            sb.append("Event,")
                .append(esc(ev.date)).append(',')
                .append(esc(ev.title)).append(',')
                .append(esc(ev.timeLabel)).append(',')
                .append(esc(ev.category)).append(',')
                .append(esc(ev.description)).append(',')
                .append(esc(ev.syncState))
                .appendLine()
        }
        tasks.sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenBy { it.dueDate.ifBlank { "9999-99-99" } }).forEach { t ->
            sb.append("Task,")
                .append(esc(t.dueDate)).append(',')
                .append(esc(t.title)).append(',')
                .append(esc(t.subjectName)).append(',')
                .append(esc("${if (t.isCompleted) "DONE" else "OPEN"} / ${t.priority}")).append(',')
                .append(esc(t.notes)).append(',')
                .append(esc(t.syncState))
                .appendLine()
        }
        return sb.toString()
    }

    private fun esc(value: String): String {
        val quote = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (quote) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}
