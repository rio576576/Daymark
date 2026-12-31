package com.example.data.model

import com.squareup.moshi.JsonClass
import kotlin.math.ceil
import kotlin.math.floor

enum class DayAttendanceStatus(val code: String, val label: String) {
    PRESENT("PRESENT", "Present"),
    ABSENT("ABSENT", "Absent"),
    LATE("LATE", "Late"),
    HOLIDAY("HOLIDAY", "Holiday");

    companion object {
        fun fromCode(code: String?): DayAttendanceStatus =
            entries.firstOrNull { it.code == code } ?: PRESENT
    }
}

enum class SubjectAttendanceStatus(val code: String, val label: String, val short: String) {
    PRESENT("PRESENT", "Present", "P"),
    ABSENT("ABSENT", "Absent", "A"),
    LATE("LATE", "Late", "L"),
    EXCUSED("EXCUSED", "Excused", "E");

    companion object {
        fun fromCode(code: String?): SubjectAttendanceStatus =
            entries.firstOrNull { it.code == code } ?: PRESENT
    }
}

enum class EventCategory(val code: String, val label: String) {
    EXAM("EXAM", "Exam"),
    EVENT("EVENT", "Event"),
    ASSIGNMENT("ASSIGNMENT", "Task"),
    HOLIDAY("HOLIDAY", "Holiday"),
    REMINDER("REMINDER", "Reminder");

    companion object {
        fun fromCode(code: String?): EventCategory =
            entries.firstOrNull { it.code == code } ?: EVENT
    }
}

enum class TaskPriority(val code: String, val label: String, val sortOrder: Int) {
    HIGH("HIGH", "High", 0),
    MEDIUM("MEDIUM", "Medium", 1),
    LOW("LOW", "Low", 2);

    companion object {
        fun fromCode(code: String?): TaskPriority =
            entries.firstOrNull { it.code == code } ?: MEDIUM
    }
}

enum class NoteCategory(val code: String, val label: String) {
    TEXTBOOK("TEXTBOOK", "Textbook"),
    ASSIGNMENT("ASSIGNMENT", "Assignment");

    companion object {
        fun fromCode(code: String?): NoteCategory =
            entries.firstOrNull { it.code == code } ?: TEXTBOOK
    }
}

enum class NoteAttachmentType(val code: String) {
    IMAGE("IMAGE"),
    PDF("PDF");

    companion object {
        fun fromCode(code: String?): NoteAttachmentType =
            entries.firstOrNull { it.code == code } ?: IMAGE
    }
}

enum class SyncState(val code: String) {
    PENDING("PENDING"),
    SYNCED("SYNCED"),
    FAILED("FAILED")
}

enum class SyncDirection(val code: String, val label: String) {
    PUSH("PUSH", "Upload"),
    PULL("PULL", "Merge"),
    EXPORT("EXPORT", "Export"),
    IMPORT("IMPORT", "Import")
}

enum class SyncLogStatus(val code: String, val label: String) {
    SUCCESS("SUCCESS", "Success"),
    FAILED("FAILED", "Failed"),
    OFFLINE("OFFLINE", "Queued Offline")
}

val EarthAccentOptions: List<Pair<String, String>> = listOf(
    "sand" to "Warm Sand",
    "sage" to "Moss Sage",
    "terracotta" to "Terracotta",
    "clay" to "Brick Clay",
    "stone" to "Stone"
)

val WeekDayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

fun weekdayMaskToLabel(mask: Int): String {
    if (mask == 0) return "Flexible"
    val full = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val days = (0..6).filter { (mask and (1 shl it)) != 0 }.map { full[it] }
    return when {
        days.size == 7 -> "Every day"
        mask == 0b0011111 -> "Mon–Fri"
        else -> days.joinToString(" · ")
    }
}

data class BunkAdvice(
    val attended: Int,
    val totalCounted: Int,
    val percentage: Float,
    val safeToSkip: Int,
    val needToAttend: Int,
    val headline: String,
    val isSafe: Boolean
)

fun computeBunkAdvice(attended: Int, totalCounted: Int, targetPct: Int): BunkAdvice {
    if (totalCounted <= 0) {
        return BunkAdvice(
            attended = 0,
            totalCounted = 0,
            percentage = 0f,
            safeToSkip = 0,
            needToAttend = 0,
            headline = "Mark your first day to unlock skip & target math",
            isSafe = true
        )
    }
    val pct = attended.toFloat() / totalCounted.toFloat()
    val r = (targetPct.coerceIn(50, 99)) / 100.0
    return if (pct + 1e-6 >= r) {
        val skip = floor((attended - r * totalCounted) / r).toInt().coerceAtLeast(0)
        val msg = when (skip) {
            0 -> "Right on the line — don't miss the next class"
            1 -> "You can safely skip 1 class"
            else -> "You can safely skip $skip classes"
        }
        BunkAdvice(attended, totalCounted, pct, skip, 0, msg, true)
    } else {
        val need = ceil((r * totalCounted - attended) / (1.0 - r)).toInt().coerceAtLeast(1)
        val msg = if (need == 1) {
            "Attend the next 1 class to reach $targetPct%"
        } else {
            "Attend the next $need classes to reach $targetPct%"
        }
        BunkAdvice(attended, totalCounted, pct, 0, need, msg, false)
    }
}

data class SubjectSummary(
    val id: String,
    val name: String,
    val code: String,
    val roomOrTeacher: String,
    val weekdaysMask: Int,
    val accentKey: String,
    val photoPath: String?,
    val todayStatus: SubjectAttendanceStatus?,
    val bunkAdvice: BunkAdvice
)

data class NetworkStatus(
    val isOnline: Boolean = false,
    val isWifi: Boolean = false,
    val transportLabel: String = "Offline"
)

data class StudentProfile(
    val onboardingCompleted: Boolean = false,
    val studentName: String = "",
    val institutionType: String = "College",
    val institutionName: String = "",
    val gradeOrYear: String = "",
    val targetPercentage: Int = 75,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val lastDismissedCheckInDate: String = "",
    val accentKey: String = "sand",
    val showBunkMeter: Boolean = true,
    val showStreak: Boolean = true,
    val showUpcomingEvents: Boolean = true,
    val showSubjectsOverview: Boolean = true,
    val showFocusNote: Boolean = true,
    val hasCampusLocation: Boolean = false,
    val campusLatitude: Double = 0.0,
    val campusLongitude: Double = 0.0,
    val campusRadiusMeters: Int = 200,
    val locationAutoCheckInEnabled: Boolean = false,
    val studentIdCode: String = "",
    val idCardDesignIndex: Int = -1,
    val profileLocked: Boolean = false
)

data class IdCardDesignMeta(
    val index: Int,
    val name: String,
    val tagline: String
)

val RollCallIdCardDesigns: List<IdCardDesignMeta> = listOf(
    IdCardDesignMeta(0, "Azure Banner", "Crisp white · slanted cobalt ribbon"),
    IdCardDesignMeta(1, "Obsidian Ribbon", "Matte carbon · warm sand slash"),
    IdCardDesignMeta(2, "Emerald Ribbon", "Alabaster · deep forest banner"),
    IdCardDesignMeta(3, "Crimson Banner", "Pure white · ruby angled facets"),
    IdCardDesignMeta(4, "Sandstone Split", "Warm ivory · diagonal espresso cut"),
    IdCardDesignMeta(5, "Midnight Split", "Deep slate · bronze diagonal edge"),
    IdCardDesignMeta(6, "Terracotta Split", "Light linen · burnt clay chevron"),
    IdCardDesignMeta(7, "Ocean Split", "Ice white · crisp navy facet"),
    IdCardDesignMeta(8, "Amber Horizon", "Charcoal · golden layered waves"),
    IdCardDesignMeta(9, "Sage Horizon", "Cream white · botanical curves"),
    IdCardDesignMeta(10, "Indigo Horizon", "Soft slate · midnight ocean crest"),
    IdCardDesignMeta(11, "Garnet Horizon", "Warm obsidian · rosewood arcs"),
    IdCardDesignMeta(12, "Copper Frame", "Pure ivory · architectural corners"),
    IdCardDesignMeta(13, "Graphite Frame", "Pure black · brushed sand border"),
    IdCardDesignMeta(14, "Cobalt Frame", "Clean white · precision dot grid"),
    IdCardDesignMeta(15, "Olive Frame", "Muted dark · moss geometric trim"),
    IdCardDesignMeta(16, "Saffron Pillar", "Crisp white · gold vertical panel"),
    IdCardDesignMeta(17, "Walnut Pillar", "Soft cream · espresso side bar"),
    IdCardDesignMeta(18, "Teal Pillar", "Charcoal · slate vertical band"),
    IdCardDesignMeta(19, "Berry Pillar", "Pearl white · plum accent rail"),
    IdCardDesignMeta(20, "Bronze Arcs", "Obsidian · concentric warm rings"),
    IdCardDesignMeta(21, "Forest Arcs", "Light paper · layered sage arcs"),
    IdCardDesignMeta(22, "Steel Arcs", "Cool white · radial navy sweeps"),
    IdCardDesignMeta(23, "Coral Arcs", "Deep ink · terracotta ripple"),
    IdCardDesignMeta(24, "Gold Prism", "Matte black · faceted triangle peak"),
    IdCardDesignMeta(25, "Quartz Prism", "Crisp white · slate shard cluster"),
    IdCardDesignMeta(26, "Moss Prism", "Warm dark · sage diamond fold"),
    IdCardDesignMeta(27, "Sunset Prism", "Ivory · amber & navy facets"),
    IdCardDesignMeta(28, "Velocity Amber", "Obsidian · angled speed stripes"),
    IdCardDesignMeta(29, "Velocity Navy", "Pure white · slanted stripe trio"),
    IdCardDesignMeta(30, "Velocity Clay", "Warm charcoal · brick slash bars"),
    IdCardDesignMeta(31, "Velocity Pine", "Crisp alabaster · deep pine bands")
)

fun idCardDesignName(index: Int): String =
    RollCallIdCardDesigns.getOrNull(index)?.name ?: RollCallIdCardDesigns.first().name

fun generateUniqueRollCallId(existingCodes: Set<String> = emptySet()): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val cal = java.util.Calendar.getInstance()
    val yy = (cal.get(java.util.Calendar.YEAR) % 100).toString().padStart(2, '0')
    val rng = java.security.SecureRandom()
    repeat(40) {
        val suffix = buildString(4) {
            repeat(4) { append(alphabet[rng.nextInt(alphabet.length)]) }
        }
        val candidate = "DM-$yy-$suffix"
        if (candidate !in existingCodes) return candidate
    }
    return "DM-$yy-${(1000..9999).random()}"
}

@JsonClass(generateAdapter = true)
data class DriveSubjectDto(
    val id: String,
    val name: String,
    val code: String,
    val roomOrTeacher: String,
    val weekdaysMask: Int,
    val accentKey: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean
)

@JsonClass(generateAdapter = true)
data class DriveDayLogDto(
    val date: String,
    val status: String,
    val note: String,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class DriveSubjectLogDto(
    val id: String,
    val subjectId: String,
    val date: String,
    val status: String,
    val note: String,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class DriveEventDto(
    val id: String,
    val title: String,
    val category: String,
    val date: String,
    val timeLabel: String,
    val description: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean
)

@JsonClass(generateAdapter = true)
data class DriveTaskDto(
    val id: String,
    val title: String,
    val notes: String,
    val dueDate: String,
    val dueTimeLabel: String,
    val priority: String,
    val subjectName: String,
    val isCompleted: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean
)

@JsonClass(generateAdapter = true)
data class DriveStudentIdDto(
    val idCode: String,
    val studentName: String,
    val institutionType: String,
    val institutionName: String,
    val gradeOrYear: String,
    val designIndex: Int,
    val designName: String,
    val targetPercentage: Int,
    val deviceLabel: String,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class DriveProfileSnapshotDto(
    val studentName: String = "",
    val institutionType: String = "College",
    val institutionName: String = "",
    val gradeOrYear: String = "",
    val targetPercentage: Int = 75,
    val accentKey: String = "sand",
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val studentIdCode: String = "",
    val idCardDesignIndex: Int = 0,
    val profileLocked: Boolean = false
)

@JsonClass(generateAdapter = true)
data class StudentIdRegistryPayload(
    val schemaVersion: Int = 1,
    val updatedAt: Long = System.currentTimeMillis(),
    val issuedIds: List<DriveStudentIdDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DriveStudyNoteDto(
    val id: String,
    val title: String,
    val body: String,
    val category: String,
    val subjectName: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean
)

@JsonClass(generateAdapter = true)
data class AttendanceBackupPayload(
    val schemaVersion: Int = 5,
    val exportedAt: Long = System.currentTimeMillis(),
    val deviceLabel: String = "Android",
    val institutionName: String = "",
    val gradeOrYear: String = "",
    val targetPercentage: Int = 75,
    val subjects: List<DriveSubjectDto> = emptyList(),
    val dayLogs: List<DriveDayLogDto> = emptyList(),
    val subjectLogs: List<DriveSubjectLogDto> = emptyList(),
    val events: List<DriveEventDto> = emptyList(),
    val tasks: List<DriveTaskDto> = emptyList(),
    val issuedIds: List<DriveStudentIdDto> = emptyList(),
    val profileSnapshot: DriveProfileSnapshotDto? = null,
    val notes: List<DriveStudyNoteDto> = emptyList()
)
