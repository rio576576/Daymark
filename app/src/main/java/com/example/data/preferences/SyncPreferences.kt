package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.StudentProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.syncDataStore: DataStore<Preferences> by preferencesDataStore(name = "rollcall_sync_prefs")

data class SyncSettings(
    val isDriveConnected: Boolean = false,
    val connectedEmail: String = "",
    val driveFolderId: String = "",
    val driveFileId: String = "",
    val autoSyncEnabled: Boolean = true,
    val wifiOnlySync: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
    val lastSyncSummary: String = "Not synced yet"
)

class SyncPreferencesRepository(private val context: Context) {

    private object Keys {
        // Drive Sync
        val IS_DRIVE_CONNECTED = booleanPreferencesKey("is_drive_connected")
        val CONNECTED_EMAIL = stringPreferencesKey("connected_email")
        val DRIVE_FOLDER_ID = stringPreferencesKey("drive_folder_id")
        val DRIVE_FILE_ID = stringPreferencesKey("drive_file_id")
        val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
        val WIFI_ONLY_SYNC = booleanPreferencesKey("wifi_only_sync")
        val LAST_SYNC_EPOCH_MS = longPreferencesKey("last_sync_epoch_ms")
        val LAST_SYNC_SUMMARY = stringPreferencesKey("last_sync_summary")

        // Student Profile & Dashboard Customization
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val STUDENT_NAME = stringPreferencesKey("student_name")
        val INSTITUTION_TYPE = stringPreferencesKey("institution_type")
        val INSTITUTION_NAME = stringPreferencesKey("institution_name")
        val GRADE_OR_YEAR = stringPreferencesKey("grade_or_year")
        val TARGET_PERCENTAGE = intPreferencesKey("target_percentage")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val LAST_DISMISSED_CHECKIN = stringPreferencesKey("last_dismissed_checkin")
        val ACCENT_KEY = stringPreferencesKey("accent_key")
        val SHOW_BUNK_METER = booleanPreferencesKey("show_bunk_meter")
        val SHOW_STREAK = booleanPreferencesKey("show_streak")
        val SHOW_UPCOMING_EVENTS = booleanPreferencesKey("show_upcoming_events")
        val SHOW_SUBJECTS_OVERVIEW = booleanPreferencesKey("show_subjects_overview")
        val SHOW_FOCUS_NOTE = booleanPreferencesKey("show_focus_note")

        // Campus Location Auto Check-In
        val HAS_CAMPUS_LOCATION = booleanPreferencesKey("has_campus_location")
        val CAMPUS_LATITUDE = doublePreferencesKey("campus_latitude")
        val CAMPUS_LONGITUDE = doublePreferencesKey("campus_longitude")
        val CAMPUS_RADIUS_METERS = intPreferencesKey("campus_radius_meters")
        val LOCATION_AUTO_CHECKIN = booleanPreferencesKey("location_auto_checkin")

        // Locked Student ID Card
        val STUDENT_ID_CODE = stringPreferencesKey("student_id_code")
        val ID_CARD_DESIGN_INDEX = intPreferencesKey("id_card_design_index")
        val PROFILE_LOCKED = booleanPreferencesKey("profile_locked")
    }

    val settings: Flow<SyncSettings> = context.syncDataStore.data.map { prefs ->
        SyncSettings(
            isDriveConnected = prefs[Keys.IS_DRIVE_CONNECTED] ?: false,
            connectedEmail = prefs[Keys.CONNECTED_EMAIL] ?: "",
            driveFolderId = prefs[Keys.DRIVE_FOLDER_ID] ?: "",
            driveFileId = prefs[Keys.DRIVE_FILE_ID] ?: "",
            autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: true,
            wifiOnlySync = prefs[Keys.WIFI_ONLY_SYNC] ?: false,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_EPOCH_MS] ?: 0L,
            lastSyncSummary = prefs[Keys.LAST_SYNC_SUMMARY] ?: "Not synced yet"
        )
    }

    val studentProfile: Flow<StudentProfile> = context.syncDataStore.data.map { prefs ->
        StudentProfile(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            studentName = prefs[Keys.STUDENT_NAME] ?: "",
            institutionType = prefs[Keys.INSTITUTION_TYPE] ?: "College",
            institutionName = prefs[Keys.INSTITUTION_NAME] ?: "",
            gradeOrYear = prefs[Keys.GRADE_OR_YEAR] ?: "",
            targetPercentage = prefs[Keys.TARGET_PERCENTAGE] ?: 75,
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: true,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 9,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            lastDismissedCheckInDate = prefs[Keys.LAST_DISMISSED_CHECKIN] ?: "",
            accentKey = prefs[Keys.ACCENT_KEY] ?: "sand",
            showBunkMeter = prefs[Keys.SHOW_BUNK_METER] ?: true,
            showStreak = prefs[Keys.SHOW_STREAK] ?: true,
            showUpcomingEvents = prefs[Keys.SHOW_UPCOMING_EVENTS] ?: true,
            showSubjectsOverview = prefs[Keys.SHOW_SUBJECTS_OVERVIEW] ?: true,
            showFocusNote = prefs[Keys.SHOW_FOCUS_NOTE] ?: true,
            hasCampusLocation = prefs[Keys.HAS_CAMPUS_LOCATION] ?: false,
            campusLatitude = prefs[Keys.CAMPUS_LATITUDE] ?: 0.0,
            campusLongitude = prefs[Keys.CAMPUS_LONGITUDE] ?: 0.0,
            campusRadiusMeters = prefs[Keys.CAMPUS_RADIUS_METERS] ?: 200,
            locationAutoCheckInEnabled = prefs[Keys.LOCATION_AUTO_CHECKIN] ?: false,
            studentIdCode = prefs[Keys.STUDENT_ID_CODE] ?: "",
            idCardDesignIndex = prefs[Keys.ID_CARD_DESIGN_INDEX] ?: -1,
            profileLocked = prefs[Keys.PROFILE_LOCKED] ?: false
        )
    }

    suspend fun saveProfile(profile: StudentProfile) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = profile.onboardingCompleted
            prefs[Keys.STUDENT_NAME] = profile.studentName
            prefs[Keys.INSTITUTION_TYPE] = profile.institutionType
            prefs[Keys.INSTITUTION_NAME] = profile.institutionName
            prefs[Keys.GRADE_OR_YEAR] = profile.gradeOrYear
            prefs[Keys.TARGET_PERCENTAGE] = profile.targetPercentage.coerceIn(50, 99)
            prefs[Keys.REMINDER_ENABLED] = profile.reminderEnabled
            prefs[Keys.REMINDER_HOUR] = profile.reminderHour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = profile.reminderMinute.coerceIn(0, 59)
            prefs[Keys.ACCENT_KEY] = profile.accentKey
            prefs[Keys.SHOW_BUNK_METER] = profile.showBunkMeter
            prefs[Keys.SHOW_STREAK] = profile.showStreak
            prefs[Keys.SHOW_UPCOMING_EVENTS] = profile.showUpcomingEvents
            prefs[Keys.SHOW_SUBJECTS_OVERVIEW] = profile.showSubjectsOverview
            prefs[Keys.SHOW_FOCUS_NOTE] = profile.showFocusNote
            prefs[Keys.HAS_CAMPUS_LOCATION] = profile.hasCampusLocation
            prefs[Keys.CAMPUS_LATITUDE] = profile.campusLatitude
            prefs[Keys.CAMPUS_LONGITUDE] = profile.campusLongitude
            prefs[Keys.CAMPUS_RADIUS_METERS] = profile.campusRadiusMeters.coerceIn(100, 500)
            prefs[Keys.LOCATION_AUTO_CHECKIN] = profile.locationAutoCheckInEnabled
            prefs[Keys.STUDENT_ID_CODE] = profile.studentIdCode
            prefs[Keys.ID_CARD_DESIGN_INDEX] = profile.idCardDesignIndex
            prefs[Keys.PROFILE_LOCKED] = profile.profileLocked
        }
    }

    suspend fun updateCampusLocation(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        autoEnabled: Boolean
    ) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.HAS_CAMPUS_LOCATION] = true
            prefs[Keys.CAMPUS_LATITUDE] = latitude
            prefs[Keys.CAMPUS_LONGITUDE] = longitude
            prefs[Keys.CAMPUS_RADIUS_METERS] = radiusMeters.coerceIn(100, 500)
            prefs[Keys.LOCATION_AUTO_CHECKIN] = autoEnabled
        }
    }

    suspend fun updateLocationSettings(radiusMeters: Int, autoEnabled: Boolean) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.CAMPUS_RADIUS_METERS] = radiusMeters.coerceIn(100, 500)
            prefs[Keys.LOCATION_AUTO_CHECKIN] = autoEnabled
        }
    }

    suspend fun clearCampusLocation() {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.HAS_CAMPUS_LOCATION] = false
            prefs[Keys.CAMPUS_LATITUDE] = 0.0
            prefs[Keys.CAMPUS_LONGITUDE] = 0.0
            prefs[Keys.LOCATION_AUTO_CHECKIN] = false
        }
    }

    suspend fun updateOnboardingCompleted(completed: Boolean) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setAccentKey(key: String) {
        context.syncDataStore.edit { prefs -> prefs[Keys.ACCENT_KEY] = key }
    }

    suspend fun setTargetPercentage(pct: Int) {
        context.syncDataStore.edit { prefs -> prefs[Keys.TARGET_PERCENTAGE] = pct.coerceIn(50, 99) }
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.REMINDER_ENABLED] = enabled
            prefs[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun dismissCheckInForDate(isoDate: String) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.LAST_DISMISSED_CHECKIN] = isoDate
        }
    }

    suspend fun setDashboardWidgets(
        showBunkMeter: Boolean,
        showStreak: Boolean,
        showUpcomingEvents: Boolean,
        showSubjectsOverview: Boolean,
        showFocusNote: Boolean
    ) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.SHOW_BUNK_METER] = showBunkMeter
            prefs[Keys.SHOW_STREAK] = showStreak
            prefs[Keys.SHOW_UPCOMING_EVENTS] = showUpcomingEvents
            prefs[Keys.SHOW_SUBJECTS_OVERVIEW] = showSubjectsOverview
            prefs[Keys.SHOW_FOCUS_NOTE] = showFocusNote
        }
    }

    suspend fun setDriveConnected(connected: Boolean, email: String) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.IS_DRIVE_CONNECTED] = connected
            prefs[Keys.CONNECTED_EMAIL] = email
            if (!connected) {
                prefs[Keys.DRIVE_FOLDER_ID] = ""
                prefs[Keys.DRIVE_FILE_ID] = ""
            }
        }
    }

    suspend fun updateDriveFileIds(folderId: String, fileId: String) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.DRIVE_FOLDER_ID] = folderId
            prefs[Keys.DRIVE_FILE_ID] = fileId
        }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        context.syncDataStore.edit { prefs -> prefs[Keys.AUTO_SYNC_ENABLED] = enabled }
    }

    suspend fun setWifiOnlySync(wifiOnly: Boolean) {
        context.syncDataStore.edit { prefs -> prefs[Keys.WIFI_ONLY_SYNC] = wifiOnly }
    }

    suspend fun recordSyncOutcome(epochMs: Long, summary: String) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_EPOCH_MS] = epochMs
            prefs[Keys.LAST_SYNC_SUMMARY] = summary
        }
    }

    suspend fun clearAll() {
        context.syncDataStore.edit { prefs -> prefs.clear() }
    }
}
