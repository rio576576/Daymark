package com.example.ui

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.location.CampusLocationResult
import com.example.data.location.CampusLocationTracker
import com.example.data.local.CalendarEventEntity
import com.example.data.local.DayAttendanceEntity
import com.example.data.local.StudentIdEntity
import com.example.data.local.StudyNoteWithAttachments
import com.example.data.local.SubjectAttendanceEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyncLogEntity
import com.example.data.local.TaskEntity
import com.example.data.model.BunkAdvice
import com.example.data.model.DayAttendanceStatus
import com.example.data.model.EventCategory
import com.example.data.model.NetworkStatus
import com.example.data.model.NoteCategory
import com.example.data.model.StudentProfile
import com.example.data.model.SubjectAttendanceStatus
import com.example.data.model.SubjectSummary
import com.example.data.model.SyncDirection
import com.example.data.model.SyncLogStatus
import com.example.data.model.TaskPriority
import com.example.data.model.RollCallIdCardDesigns
import com.example.data.model.computeBunkAdvice
import com.example.data.model.generateUniqueRollCallId
import com.example.data.preferences.SyncPreferencesRepository
import com.example.data.preferences.SyncSettings
import com.example.data.reminder.DailyReminderScheduler
import com.example.data.repository.AttendanceRepository
import com.example.data.repository.PendingAttachmentInput
import com.example.data.sync.DriveAuthOutcome
import com.example.data.sync.DriveSyncOutcome
import com.example.data.sync.GoogleDriveSyncManager
import com.example.data.sync.NetworkMonitor
import com.example.util.DateUtils
import com.example.util.ExportHelper
import com.example.util.PersistedPdfInfo
import com.example.util.PhotoStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class UiEffect {
    data class ShowMessage(val text: String) : UiEffect()
    data class LaunchDriveConsent(val pendingIntent: PendingIntent) : UiEffect()
}

data class AttendanceUiState(
    val isLoaded: Boolean = false,
    val profile: StudentProfile = StudentProfile(),
    val todayIso: String = DateUtils.todayIso(),
    val selectedDate: String = DateUtils.todayIso(),
    val calendarYear: Int = DateUtils.currentYearMonth().first,
    val calendarMonth: Int = DateUtils.currentYearMonth().second,
    val subjects: List<SubjectEntity> = emptyList(),
    val subjectSummaries: List<SubjectSummary> = emptyList(),
    val dayLogs: List<DayAttendanceEntity> = emptyList(),
    val dayLogMap: Map<String, DayAttendanceEntity> = emptyMap(),
    val subjectLogs: List<SubjectAttendanceEntity> = emptyList(),
    val events: List<CalendarEventEntity> = emptyList(),
    val upcomingEvents: List<CalendarEventEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val notes: List<StudyNoteWithAttachments> = emptyList(),
    val issuedStudentIds: List<StudentIdEntity> = emptyList(),
    val openTasksCount: Int = 0,
    val completedTasksCount: Int = 0,
    val overallBunkAdvice: BunkAdvice = computeBunkAdvice(0, 0, 75),
    val presentDays: Int = 0,
    val absentDays: Int = 0,
    val lateDays: Int = 0,
    val holidayDays: Int = 0,
    val currentStreak: Int = 0,
    val last7Days: List<Pair<String, DayAttendanceStatus?>> = emptyList(),
    val weekDaysMonToSun: List<Pair<String, DayAttendanceStatus?>> = emptyList(),
    val shouldShowMorningPopup: Boolean = false,
    val syncLogs: List<SyncLogEntity> = emptyList(),
    val pendingCount: Int = 0,
    val networkStatus: NetworkStatus = NetworkStatus(),
    val syncSettings: SyncSettings = SyncSettings(),
    val isSyncing: Boolean = false,
    val needsDriveReconnect: Boolean = false,
    val isCheckingLocation: Boolean = false,
    val locationStatusText: String = "",
    val lastDistanceMeters: Float? = null,
    val isInsideCampus: Boolean = false
)

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = AttendanceRepository(database.attendanceDao())
    private val preferences = SyncPreferencesRepository(application)
    private val networkMonitor = NetworkMonitor(application)
    private val locationTracker = CampusLocationTracker(application)
    private val driveManager = GoogleDriveSyncManager(application, repository, preferences)

    private val initialYM = DateUtils.currentYearMonth()
    private val _selectedDate = MutableStateFlow(DateUtils.todayIso())
    private val _calendarYearMonth = MutableStateFlow(initialYM)
    private val _forceShowPopup = MutableStateFlow(false)
    private val _isSyncing = MutableStateFlow(false)
    private val _needsDriveReconnect = MutableStateFlow(false)
    private val _locationUiState = MutableStateFlow(LocationUiBundle())

    private val _effects = MutableSharedFlow<UiEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<UiEffect> = _effects.asSharedFlow()

    private var autoSyncJob: Job? = null
    private var wasOnlinePreviously: Boolean = false
    private var didAutoCheckLocationThisSession = false
    private var restoreModeAfterAuth = false

    private val dataFlow = combine(
        repository.activeSubjects,
        repository.allDayAttendance,
        repository.allSubjectAttendance,
        repository.activeEvents,
        combine(
            repository.activeTasks,
            repository.activeNotes,
            repository.issuedStudentIds,
            repository.syncLogs
        ) { tasks, notes, ids, logs -> ExtrasBundle(tasks, notes, ids, logs) }
    ) { subjects, dayLogs, subjectLogs, events, extras ->
        RoomBundle(subjects, dayLogs, subjectLogs, events, extras.tasks, extras.notes, extras.issuedIds, extras.syncLogs)
    }

    private val metaFlow = combine(
        preferences.studentProfile,
        preferences.settings,
        networkMonitor.networkStatus,
        repository.pendingChangeCount
    ) { profile, settings, net, pending ->
        MetaBundle(profile, settings, net, pending)
    }

    private val uiControlFlow = combine(
        _selectedDate,
        _calendarYearMonth,
        _forceShowPopup,
        _isSyncing,
        _needsDriveReconnect
    ) { selDate, ym, forcePopup, syncing, reconnect ->
        ControlBundle(selDate, ym.first, ym.second, forcePopup, syncing, reconnect)
    }

    val uiState: StateFlow<AttendanceUiState> = combine(
        dataFlow,
        metaFlow,
        uiControlFlow,
        _locationUiState
    ) { data, meta, ctrl, loc ->
        val today = DateUtils.todayIso()
        val dayMap = data.dayLogs.associateBy { it.date }
        val presentDays = data.dayLogs.count { it.status == DayAttendanceStatus.PRESENT.code }
        val lateDays = data.dayLogs.count { it.status == DayAttendanceStatus.LATE.code }
        val absentDays = data.dayLogs.count { it.status == DayAttendanceStatus.ABSENT.code }
        val holidayDays = data.dayLogs.count { it.status == DayAttendanceStatus.HOLIDAY.code }

        val countedDays = presentDays + lateDays + absentDays
        val attendedDays = presentDays + lateDays
        val overallAdvice = computeBunkAdvice(
            attended = attendedDays,
            totalCounted = countedDays,
            targetPct = meta.profile.targetPercentage
        )

        val logsBySubject = data.subjectLogs.groupBy { it.subjectId }
        val subjectSummaries = data.subjects.map { sub ->
            val logs = logsBySubject[sub.id].orEmpty()
            val p = logs.count { it.status == SubjectAttendanceStatus.PRESENT.code }
            val l = logs.count { it.status == SubjectAttendanceStatus.LATE.code }
            val a = logs.count { it.status == SubjectAttendanceStatus.ABSENT.code }
            val todayLog = logs.firstOrNull { it.date == today }
            SubjectSummary(
                id = sub.id,
                name = sub.name,
                code = sub.code,
                roomOrTeacher = sub.roomOrTeacher,
                weekdaysMask = sub.weekdaysMask,
                accentKey = sub.accentKey,
                photoPath = sub.photoPath,
                todayStatus = todayLog?.let { SubjectAttendanceStatus.fromCode(it.status) },
                bunkAdvice = computeBunkAdvice(
                    attended = p + l,
                    totalCounted = p + l + a,
                    targetPct = meta.profile.targetPercentage
                )
            )
        }

        val last7 = DateUtils.lastNDates(7).map { iso ->
            iso to dayMap[iso]?.let { DayAttendanceStatus.fromCode(it.status) }
        }
        val weekMonToSun = DateUtils.currentWeekDatesMonToSun().map { iso ->
            iso to dayMap[iso]?.let { DayAttendanceStatus.fromCode(it.status) }
        }

        val streak = computeStreak(dayMap, today)
        val upcoming = data.events
            .filter { it.date >= today }
            .sortedBy { it.date }

        val todayUnmarked = dayMap[today] == null
        val pastReminderTime = DateUtils.isNowAtOrAfter(
            meta.profile.reminderHour,
            meta.profile.reminderMinute
        )
        val autoTriggerPopup = meta.profile.onboardingCompleted &&
            meta.profile.reminderEnabled &&
            todayUnmarked &&
            pastReminderTime &&
            meta.profile.lastDismissedCheckInDate != today

        AttendanceUiState(
            isLoaded = true,
            profile = meta.profile,
            todayIso = today,
            selectedDate = ctrl.selectedDate,
            calendarYear = ctrl.calYear,
            calendarMonth = ctrl.calMonth,
            subjects = data.subjects,
            subjectSummaries = subjectSummaries,
            dayLogs = data.dayLogs,
            dayLogMap = dayMap,
            subjectLogs = data.subjectLogs,
            events = data.events,
            upcomingEvents = upcoming,
            tasks = data.tasks,
            notes = data.notes,
            issuedStudentIds = data.issuedIds,
            openTasksCount = data.tasks.count { !it.isCompleted },
            completedTasksCount = data.tasks.count { it.isCompleted },
            overallBunkAdvice = overallAdvice,
            presentDays = presentDays,
            absentDays = absentDays,
            lateDays = lateDays,
            holidayDays = holidayDays,
            currentStreak = streak,
            last7Days = last7,
            weekDaysMonToSun = weekMonToSun,
            shouldShowMorningPopup = ctrl.forcePopup || autoTriggerPopup,
            syncLogs = data.syncLogs,
            pendingCount = meta.pendingCount,
            networkStatus = meta.networkStatus,
            syncSettings = meta.syncSettings,
            isSyncing = ctrl.isSyncing,
            needsDriveReconnect = ctrl.needsReconnect,
            isCheckingLocation = loc.isChecking,
            locationStatusText = loc.statusText,
            lastDistanceMeters = loc.distanceMeters,
            isInsideCampus = loc.isInside
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AttendanceUiState(isLoaded = false)
    )

    init {
        networkMonitor.start()
        DailyReminderScheduler.ensureChannel(application)
        wasOnlinePreviously = networkMonitor.currentStatus().isOnline
        observeAutoSyncTriggers()
        observeAutoCampusArrival()
        ensureLegacyProfileHasId()
    }

    private fun ensureLegacyProfileHasId() {
        viewModelScope.launch {
            val current = preferences.studentProfile.first()
            if (current.onboardingCompleted && (current.studentIdCode.isBlank() || current.idCardDesignIndex !in RollCallIdCardDesigns.indices)) {
                val existingCodes = repository.getAllIssuedIdsSnapshot().map { it.idCode }.toSet()
                val mintedCode = current.studentIdCode.ifBlank { generateUniqueRollCallId(existingCodes) }
                val designIdx = if (current.idCardDesignIndex in RollCallIdCardDesigns.indices) current.idCardDesignIndex else RollCallIdCardDesigns.indices.random()
                val upgraded = current.copy(
                    studentIdCode = mintedCode,
                    idCardDesignIndex = designIdx,
                    profileLocked = false
                )
                preferences.saveProfile(upgraded)
                repository.recordIssuedStudentId(upgraded)
            }
        }
    }

    private fun observeAutoCampusArrival() {
        viewModelScope.launch {
            preferences.studentProfile.distinctUntilChanged().collect { profile ->
                if (
                    !didAutoCheckLocationThisSession &&
                    profile.onboardingCompleted &&
                    profile.hasCampusLocation &&
                    profile.locationAutoCheckInEnabled &&
                    locationTracker.hasLocationPermission()
                ) {
                    didAutoCheckLocationThisSession = true
                    delay(900L)
                    checkCampusArrival(userInitiated = false)
                }
            }
        }
    }

    fun hasLocationPermission(): Boolean = locationTracker.hasLocationPermission()

    fun pinCurrentLocationAsCampus(radiusMeters: Int? = null) {
        viewModelScope.launch {
            _locationUiState.value = _locationUiState.value.copy(isChecking = true, statusText = "Getting GPS location…")
            when (val res = locationTracker.fetchCurrentLocation()) {
                is CampusLocationResult.Success -> {
                    val radius = radiusMeters ?: uiState.value.profile.campusRadiusMeters
                    preferences.updateCampusLocation(
                        latitude = res.latitude,
                        longitude = res.longitude,
                        radiusMeters = radius,
                        autoEnabled = true
                    )
                    val coords = locationTracker.formatCoords(res.latitude, res.longitude)
                    _locationUiState.value = LocationUiBundle(
                        isChecking = false,
                        statusText = "On campus · pinned ($coords)",
                        distanceMeters = 0f,
                        isInside = true
                    )
                    _effects.emit(UiEffect.ShowMessage("Campus location saved ($coords)"))
                }
                is CampusLocationResult.PermissionMissing -> {
                    _locationUiState.value = LocationUiBundle(isChecking = false, statusText = res.message)
                    _effects.emit(UiEffect.ShowMessage(res.message))
                }
                is CampusLocationResult.Error -> {
                    _locationUiState.value = LocationUiBundle(isChecking = false, statusText = res.message)
                    _effects.emit(UiEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun updateLocationSettings(radiusMeters: Int, autoEnabled: Boolean) {
        viewModelScope.launch {
            preferences.updateLocationSettings(radiusMeters, autoEnabled)
        }
    }

    fun clearCampusLocation() {
        viewModelScope.launch {
            preferences.clearCampusLocation()
            _locationUiState.value = LocationUiBundle()
            _effects.emit(UiEffect.ShowMessage("Campus location cleared"))
        }
    }

    fun checkCampusArrival(userInitiated: Boolean = true) {
        viewModelScope.launch {
            val profile = uiState.value.profile
            if (!profile.hasCampusLocation) {
                if (userInitiated) _effects.emit(UiEffect.ShowMessage("Save your campus location first."))
                return@launch
            }
            _locationUiState.value = _locationUiState.value.copy(isChecking = true, statusText = "Checking distance to campus…")
            when (val res = locationTracker.fetchCurrentLocation()) {
                is CampusLocationResult.Success -> {
                    val dist = locationTracker.distanceMetersBetween(
                        res.latitude, res.longitude,
                        profile.campusLatitude, profile.campusLongitude
                    )
                    val inside = dist <= profile.campusRadiusMeters.toFloat()
                    val distStr = locationTracker.formatDistance(dist)
                    val place = profile.institutionName.ifBlank { profile.institutionType }
                    val statusMsg = if (inside) {
                        "At $place ($distStr away)"
                    } else {
                        "$distStr from $place"
                    }
                    _locationUiState.value = LocationUiBundle(
                        isChecking = false,
                        statusText = statusMsg,
                        distanceMeters = dist,
                        isInside = inside
                    )
                    val today = DateUtils.todayIso()
                    val todayMarked = uiState.value.dayLogMap[today] != null
                    if (inside && profile.locationAutoCheckInEnabled && !todayMarked) {
                        repository.markDayAttendance(today, DayAttendanceStatus.PRESENT, "Auto-marked on campus arrival ($distStr)")
                        _forceShowPopup.value = false
                        preferences.dismissCheckInForDate(today)
                        _effects.emit(UiEffect.ShowMessage("Arrived at $place — marked Present automatically"))
                    } else if (userInitiated) {
                        _effects.emit(UiEffect.ShowMessage(statusMsg))
                    }
                }
                is CampusLocationResult.PermissionMissing -> {
                    _locationUiState.value = LocationUiBundle(isChecking = false, statusText = res.message)
                    if (userInitiated) _effects.emit(UiEffect.ShowMessage(res.message))
                }
                is CampusLocationResult.Error -> {
                    _locationUiState.value = LocationUiBundle(isChecking = false, statusText = res.message)
                    if (userInitiated) _effects.emit(UiEffect.ShowMessage(res.message))
                }
            }
        }
    }

    override fun onCleared() {
        networkMonitor.stop()
        super.onCleared()
    }

    private fun computeStreak(dayMap: Map<String, DayAttendanceEntity>, today: String): Int {
        var streak = 0
        var offset = if (dayMap[today] != null) 0 else -1
        for (i in 0 until 120) {
            val date = DateUtils.offsetDays(today, offset - i)
            val log = dayMap[date] ?: break
            when (DayAttendanceStatus.fromCode(log.status)) {
                DayAttendanceStatus.PRESENT, DayAttendanceStatus.LATE -> streak++
                DayAttendanceStatus.HOLIDAY -> continue
                DayAttendanceStatus.ABSENT -> break
            }
        }
        return streak
    }

    private fun observeAutoSyncTriggers() {
        viewModelScope.launch {
            combine(
                networkMonitor.networkStatus,
                repository.pendingChangeCount,
                preferences.settings
            ) { net, pending, settings ->
                Triple(net, pending, settings)
            }.distinctUntilChanged().collect { (net, pending, settings) ->
                val justCameOnline = net.isOnline && !wasOnlinePreviously
                wasOnlinePreviously = net.isOnline

                val allowedByWifiRule = !settings.wifiOnlySync || net.isWifi
                val shouldAutoSync = net.isOnline &&
                    allowedByWifiRule &&
                    settings.isDriveConnected &&
                    settings.autoSyncEnabled &&
                    !_isSyncing.value &&
                    (pending > 0 || justCameOnline)

                if (shouldAutoSync) {
                    scheduleDebouncedAutoSync(delayMs = if (justCameOnline) 1200L else 2800L)
                }
            }
        }
    }

    private fun scheduleDebouncedAutoSync(delayMs: Long) {
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            delay(delayMs)
            if (networkMonitor.currentStatus().isOnline && !_isSyncing.value) {
                performSync(userInitiated = false)
            }
        }
    }

    // Onboarding & Profile Customization
    fun completeOnboarding(profile: StudentProfile, connectDriveAfter: Boolean = false) {
        viewModelScope.launch {
            val existing = preferences.studentProfile.first()
            val existingCodes = repository.getAllIssuedIdsSnapshot().map { it.idCode }.toSet()
            val code = profile.studentIdCode.ifBlank { generateUniqueRollCallId(existingCodes) }
            val designIdx = if (profile.idCardDesignIndex in RollCallIdCardDesigns.indices) profile.idCardDesignIndex else RollCallIdCardDesigns.indices.random()
            val finalProfile = profile.copy(
                onboardingCompleted = true,
                studentIdCode = code,
                idCardDesignIndex = designIdx,
                profileLocked = false
            )
            preferences.saveProfile(finalProfile)
            repository.recordIssuedStudentId(finalProfile)
            DailyReminderScheduler.scheduleDailyReminder(
                context = getApplication(),
                hour = finalProfile.reminderHour,
                minute = finalProfile.reminderMinute,
                enabled = finalProfile.reminderEnabled
            )
            _effects.emit(UiEffect.ShowMessage("Daymark ID ${finalProfile.studentIdCode} created"))
            if (connectDriveAfter) {
                if (networkMonitor.currentStatus().isOnline) {
                    connectGoogleDrive()
                } else {
                    _effects.emit(UiEffect.ShowMessage("Offline — connect Google Drive later in Account."))
                }
            }
        }
    }

    fun restoreFromGoogleDrive() {
        viewModelScope.launch {
            if (!networkMonitor.currentStatus().isOnline) {
                _effects.emit(UiEffect.ShowMessage("Connect to the internet first to restore from Google Drive."))
                return@launch
            }
            restoreModeAfterAuth = true
            connectGoogleDrive()
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            preferences.updateOnboardingCompleted(false)
        }
    }

    fun updateProfileBasics(name: String, institutionType: String, institutionName: String, gradeOrYear: String) {
        viewModelScope.launch {
            val current = uiState.value.profile
            val updated = current.copy(
                studentName = name.trim(),
                institutionType = institutionType,
                institutionName = institutionName.trim(),
                gradeOrYear = gradeOrYear.trim(),
                profileLocked = false
            )
            preferences.saveProfile(updated)
            _effects.emit(UiEffect.ShowMessage("Profile updated"))
        }
    }

    fun shuffleIdCardDesign() {
        viewModelScope.launch {
            val current = uiState.value.profile
            val others = RollCallIdCardDesigns.indices.filter { it != current.idCardDesignIndex }
            val nextIdx = if (others.isNotEmpty()) others.random() else 0
            preferences.saveProfile(current.copy(idCardDesignIndex = nextIdx, profileLocked = false))
            _effects.emit(UiEffect.ShowMessage("Card updated to ${RollCallIdCardDesigns[nextIdx].name}"))
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            autoSyncJob?.cancel()
            val app = getApplication<Application>()
            DailyReminderScheduler.scheduleDailyReminder(app, 9, 0, false)
            runCatching { driveManager.disconnect() }
            withContext(Dispatchers.IO) {
                runCatching {
                    java.io.File(app.filesDir, "media").deleteRecursively()
                    java.io.File(app.cacheDir, "captures").deleteRecursively()
                }
                database.clearAllTables()
            }
            preferences.clearAll()
            _selectedDate.value = DateUtils.todayIso()
            _calendarYearMonth.value = DateUtils.currentYearMonth()
            _forceShowPopup.value = false
            _needsDriveReconnect.value = false
            _locationUiState.value = LocationUiBundle()
            didAutoCheckLocationThisSession = false
            _effects.emit(UiEffect.ShowMessage("Account deleted"))
        }
    }

    fun updateAccentColor(accentKey: String) {
        viewModelScope.launch { preferences.setAccentKey(accentKey) }
    }

    fun updateTargetPercentage(pct: Int) {
        viewModelScope.launch { preferences.setTargetPercentage(pct) }
    }

    fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferences.setReminder(enabled, hour, minute)
            DailyReminderScheduler.scheduleDailyReminder(getApplication(), hour, minute, enabled)
            val msg = if (enabled) {
                "Daily reminder set for ${DateUtils.formatTime12h(hour, minute)}"
            } else {
                "Daily reminder turned off"
            }
            _effects.emit(UiEffect.ShowMessage(msg))
        }
    }

    fun updateWidgetVisibility(
        showBunkMeter: Boolean,
        showStreak: Boolean,
        showUpcomingEvents: Boolean,
        showSubjectsOverview: Boolean,
        showFocusNote: Boolean
    ) {
        viewModelScope.launch {
            preferences.setDashboardWidgets(
                showBunkMeter = showBunkMeter,
                showStreak = showStreak,
                showUpcomingEvents = showUpcomingEvents,
                showSubjectsOverview = showSubjectsOverview,
                showFocusNote = showFocusNote
            )
        }
    }

    fun openMorningPopupNow() {
        _forceShowPopup.value = true
    }

    fun dismissMorningPopup() {
        _forceShowPopup.value = false
        viewModelScope.launch {
            preferences.dismissCheckInForDate(DateUtils.todayIso())
        }
    }

    // Whole-day Attendance
    fun markDay(date: String, status: DayAttendanceStatus, note: String? = null) {
        viewModelScope.launch {
            repository.markDayAttendance(date, status, note)
            if (date == DateUtils.todayIso()) {
                _forceShowPopup.value = false
                preferences.dismissCheckInForDate(date)
            }
            _effects.emit(UiEffect.ShowMessage("${DateUtils.formatShortLabel(date)} marked ${status.label}"))
        }
    }

    // Subject Attendance & CRUD
    fun markSubject(subjectId: String, date: String, status: SubjectAttendanceStatus, note: String? = null) {
        viewModelScope.launch {
            repository.markSubjectAttendance(subjectId, date, status, note)
        }
    }

    fun saveSubject(
        existingId: String? = null,
        name: String,
        code: String,
        roomOrTeacher: String,
        weekdaysMask: Int,
        accentKey: String,
        photoPath: String?
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveSubject(existingId, name, code, roomOrTeacher, weekdaysMask, accentKey, photoPath)
            _effects.emit(UiEffect.ShowMessage(if (existingId == null) "Subject added" else "Subject updated"))
        }
    }

    fun deleteSubject(id: String) {
        viewModelScope.launch {
            repository.deleteSubject(id)
            _effects.emit(UiEffect.ShowMessage("Subject removed"))
        }
    }

    // Calendar & Events
    fun selectDate(isoDate: String) {
        _selectedDate.value = isoDate
    }

    fun shiftMonth(delta: Int) {
        val (y, m) = _calendarYearMonth.value
        _calendarYearMonth.value = DateUtils.shiftYearMonth(y, m, delta)
    }

    fun saveEvent(
        existingId: String? = null,
        title: String,
        category: EventCategory,
        date: String,
        timeLabel: String,
        description: String,
        photoPath: String?
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.saveEvent(existingId, title, category, date, timeLabel, description, photoPath)
            _effects.emit(UiEffect.ShowMessage(if (existingId == null) "Event marked on calendar" else "Event updated"))
        }
    }

    fun deleteEvent(id: String) {
        viewModelScope.launch {
            repository.deleteEvent(id)
            _effects.emit(UiEffect.ShowMessage("Event deleted"))
        }
    }

    // Task Manager CRUD
    fun saveTask(
        existingId: String? = null,
        title: String,
        notes: String,
        dueDate: String,
        dueTimeLabel: String,
        priority: TaskPriority,
        subjectName: String
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.saveTask(
                existingId = existingId,
                title = title,
                notes = notes,
                dueDate = dueDate,
                dueTimeLabel = dueTimeLabel,
                priority = priority,
                subjectName = subjectName
            )
            _effects.emit(UiEffect.ShowMessage(if (existingId == null) "Task added" else "Task updated"))
        }
    }

    fun toggleTaskCompleted(id: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(id, completed)
        }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch {
            repository.deleteTask(id)
            _effects.emit(UiEffect.ShowMessage("Task deleted"))
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            repository.clearCompletedTasks()
            _effects.emit(UiEffect.ShowMessage("Cleared completed tasks"))
        }
    }

    suspend fun persistPickedPhoto(uri: Uri): String? =
        PhotoStorageHelper.persistImageUri(getApplication(), uri)

    suspend fun persistPickedPhotos(uris: List<Uri>): List<String> =
        uris.mapNotNull { PhotoStorageHelper.persistImageUri(getApplication(), it) }

    suspend fun persistPickedPdf(uri: Uri): Result<PersistedPdfInfo> =
        PhotoStorageHelper.persistPdfUri(getApplication(), uri)

    // Study Notes CRUD (textbooks & assignments with photos + PDFs)
    fun saveNote(
        existingId: String? = null,
        title: String,
        body: String,
        category: NoteCategory,
        subjectName: String,
        attachments: List<PendingAttachmentInput>
    ) {
        if (title.isBlank() && attachments.isEmpty()) return
        viewModelScope.launch {
            repository.saveNote(
                existingId = existingId,
                title = title,
                body = body,
                category = category,
                subjectName = subjectName,
                attachments = attachments
            )
            _effects.emit(UiEffect.ShowMessage(if (existingId == null) "${category.label} note saved" else "Note updated"))
        }
    }

    fun deleteNoteAttachment(attachmentId: String) {
        viewModelScope.launch {
            repository.deleteNoteAttachment(attachmentId)
            _effects.emit(UiEffect.ShowMessage("Attachment removed"))
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch {
            repository.deleteNote(id)
            _effects.emit(UiEffect.ShowMessage("Note deleted"))
        }
    }

    fun showMessage(text: String) {
        viewModelScope.launch {
            _effects.emit(UiEffect.ShowMessage(text))
        }
    }

    // Google Drive Sync & Backup
    fun connectGoogleDrive() {
        viewModelScope.launch {
            if (!networkMonitor.currentStatus().isOnline) {
                _effects.emit(UiEffect.ShowMessage("Connect to the internet first to link Google Drive."))
                return@launch
            }
            _isSyncing.value = true
            when (val outcome = driveManager.requestDriveAuthorization()) {
                is DriveAuthOutcome.Authorized -> {
                    _needsDriveReconnect.value = false
                    _isSyncing.value = false
                    val who = outcome.email.ifBlank { "Google account" }
                    _effects.emit(UiEffect.ShowMessage("Connected to Drive ($who)"))
                    performSync(userInitiated = true)
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _isSyncing.value = false
                    _effects.emit(UiEffect.LaunchDriveConsent(outcome.pendingIntent))
                }
                is DriveAuthOutcome.Error -> {
                    _isSyncing.value = false
                    restoreModeAfterAuth = false
                    _effects.emit(UiEffect.ShowMessage(outcome.message))
                }
            }
        }
    }

    fun handleDriveConsentResult(data: Intent?) {
        viewModelScope.launch {
            _isSyncing.value = true
            when (val outcome = driveManager.handleAuthorizationIntentResult(data)) {
                is DriveAuthOutcome.Authorized -> {
                    _needsDriveReconnect.value = false
                    _isSyncing.value = false
                    _effects.emit(UiEffect.ShowMessage("Google Drive connected"))
                    performSync(userInitiated = true)
                }
                is DriveAuthOutcome.Error -> {
                    _isSyncing.value = false
                    restoreModeAfterAuth = false
                    _effects.emit(UiEffect.ShowMessage(outcome.message))
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _isSyncing.value = false
                    _effects.emit(UiEffect.LaunchDriveConsent(outcome.pendingIntent))
                }
            }
        }
    }

    fun disconnectGoogleDrive() {
        viewModelScope.launch {
            driveManager.disconnect()
            _needsDriveReconnect.value = false
            _effects.emit(UiEffect.ShowMessage("Disconnected from Drive. Offline records kept."))
        }
    }

    fun toggleAutoSync(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoSyncEnabled(enabled) }
    }

    fun toggleWifiOnly(wifiOnly: Boolean) {
        viewModelScope.launch { preferences.setWifiOnlySync(wifiOnly) }
    }

    fun syncNow() {
        viewModelScope.launch { performSync(userInitiated = true) }
    }

    private suspend fun performSync(userInitiated: Boolean) {
        if (_isSyncing.value) return
        val net = networkMonitor.currentStatus()
        if (!net.isOnline) {
            val pending = repository.getPendingTotal()
            repository.logSyncEvent(
                direction = SyncDirection.PUSH,
                status = SyncLogStatus.OFFLINE,
                summary = "Offline — $pending changes queued for automatic sync",
                recordsAffected = pending
            )
            if (userInitiated) {
                _effects.emit(UiEffect.ShowMessage("You're offline. Changes are saved and queued."))
            }
            return
        }

        _isSyncing.value = true
        when (val result = driveManager.syncWithDrive(interactiveConsentHint = userInitiated)) {
            is DriveSyncOutcome.Success -> {
                _needsDriveReconnect.value = false
                val snapshot = result.restoredProfileSnapshot
                val currentProfile = preferences.studentProfile.first()
                if (snapshot != null && (restoreModeAfterAuth || !currentProfile.onboardingCompleted)) {
                    val hydrated = currentProfile.copy(
                        onboardingCompleted = true,
                        studentName = snapshot.studentName.ifBlank { currentProfile.studentName },
                        institutionType = snapshot.institutionType.ifBlank { currentProfile.institutionType },
                        institutionName = snapshot.institutionName.ifBlank { currentProfile.institutionName },
                        gradeOrYear = snapshot.gradeOrYear.ifBlank { currentProfile.gradeOrYear },
                        targetPercentage = snapshot.targetPercentage.coerceIn(50, 95),
                        accentKey = snapshot.accentKey.ifBlank { currentProfile.accentKey },
                        reminderEnabled = snapshot.reminderEnabled,
                        reminderHour = snapshot.reminderHour.coerceIn(0, 23),
                        reminderMinute = snapshot.reminderMinute.coerceIn(0, 59),
                        studentIdCode = snapshot.studentIdCode.ifBlank { currentProfile.studentIdCode },
                        idCardDesignIndex = snapshot.idCardDesignIndex.coerceIn(0, RollCallIdCardDesigns.lastIndex),
                        profileLocked = false
                    )
                    preferences.saveProfile(hydrated)
                    repository.recordIssuedStudentId(hydrated)
                    DailyReminderScheduler.scheduleDailyReminder(
                        context = getApplication(),
                        hour = hydrated.reminderHour,
                        minute = hydrated.reminderMinute,
                        enabled = hydrated.reminderEnabled
                    )
                    restoreModeAfterAuth = false
                    _effects.emit(UiEffect.ShowMessage("Restored your Daymark ID & data!"))
                } else {
                    restoreModeAfterAuth = false
                    if (userInitiated) _effects.emit(UiEffect.ShowMessage(result.summary))
                }
            }
            is DriveSyncOutcome.NeedsReconnect -> {
                _needsDriveReconnect.value = true
                if (userInitiated && result.pendingIntent != null) {
                    _effects.emit(UiEffect.LaunchDriveConsent(result.pendingIntent))
                } else {
                    restoreModeAfterAuth = false
                    if (userInitiated) _effects.emit(UiEffect.ShowMessage(result.message))
                }
            }
            is DriveSyncOutcome.Failed -> {
                restoreModeAfterAuth = false
                if (userInitiated) _effects.emit(UiEffect.ShowMessage(result.message))
            }
        }
        _isSyncing.value = false
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val subjects = repository.getAllSubjectsSnapshot()
                    val dayLogs = repository.getAllDayLogsSnapshot()
                    val subjectLogs = repository.getAllSubjectLogsSnapshot()
                    val events = repository.getAllEventsSnapshot()
                    val tasks = repository.getAllTasksSnapshot()
                    val issuedIds = repository.getAllIssuedIdsSnapshot()
                    val csv = ExportHelper.buildCsv(subjects, dayLogs, subjectLogs, events, tasks, issuedIds)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open destination file.")
                    dayLogs.size + subjectLogs.size + events.size + tasks.size + issuedIds.size
                }
            }
            result.onSuccess { count ->
                repository.logSyncEvent(
                    direction = SyncDirection.EXPORT,
                    status = SyncLogStatus.SUCCESS,
                    summary = "Exported CSV report ($count entries)",
                    recordsAffected = count
                )
                _effects.emit(UiEffect.ShowMessage("Exported CSV ($count entries)"))
            }.onFailure { err ->
                _effects.emit(UiEffect.ShowMessage("CSV export failed: ${err.localizedMessage}"))
            }
        }
    }

    fun exportJsonBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = repository.buildBackupPayload(uiState.value.profile)
                    val json = ExportHelper.encodeBackup(payload)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open backup destination.")
                    payload.dayLogs.size + payload.subjectLogs.size + payload.events.size + payload.tasks.size
                }
            }
            result.onSuccess { count ->
                repository.logSyncEvent(
                    direction = SyncDirection.EXPORT,
                    status = SyncLogStatus.SUCCESS,
                    summary = "Saved local JSON backup ($count entries)",
                    recordsAffected = count
                )
                _effects.emit(UiEffect.ShowMessage("Backup saved ($count entries)"))
            }.onFailure { err ->
                _effects.emit(UiEffect.ShowMessage("Backup export failed: ${err.localizedMessage}"))
            }
        }
    }

    fun importJsonBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Could not read selected file.")
                    val payload = ExportHelper.decodeBackup(text)
                        ?: error("Invalid Daymark backup JSON format.")
                    repository.mergeRemotePayload(payload, markMergedAsSynced = false)
                }
            }
            result.onSuccess { merged ->
                repository.logSyncEvent(
                    direction = SyncDirection.IMPORT,
                    status = SyncLogStatus.SUCCESS,
                    summary = "Merged ${merged.dayLogsMerged} days, ${merged.subjectsMerged} subjects, ${merged.eventsMerged} events",
                    recordsAffected = merged.totalChanged
                )
                _effects.emit(UiEffect.ShowMessage("Merged ${merged.totalChanged} items from backup"))
            }.onFailure { err ->
                _effects.emit(UiEffect.ShowMessage("Import failed: ${err.localizedMessage}"))
            }
        }
    }

    private data class ExtrasBundle(
        val tasks: List<TaskEntity>,
        val notes: List<StudyNoteWithAttachments>,
        val issuedIds: List<StudentIdEntity>,
        val syncLogs: List<SyncLogEntity>
    )

    private data class RoomBundle(
        val subjects: List<SubjectEntity>,
        val dayLogs: List<DayAttendanceEntity>,
        val subjectLogs: List<SubjectAttendanceEntity>,
        val events: List<CalendarEventEntity>,
        val tasks: List<TaskEntity>,
        val notes: List<StudyNoteWithAttachments>,
        val issuedIds: List<StudentIdEntity>,
        val syncLogs: List<SyncLogEntity>
    )

    private data class MetaBundle(
        val profile: StudentProfile,
        val syncSettings: SyncSettings,
        val networkStatus: NetworkStatus,
        val pendingCount: Int
    )

    private data class ControlBundle(
        val selectedDate: String,
        val calYear: Int,
        val calMonth: Int,
        val forcePopup: Boolean,
        val isSyncing: Boolean,
        val needsReconnect: Boolean
    )

    private data class LocationUiBundle(
        val isChecking: Boolean = false,
        val statusText: String = "",
        val distanceMeters: Float? = null,
        val isInside: Boolean = false
    )
}
