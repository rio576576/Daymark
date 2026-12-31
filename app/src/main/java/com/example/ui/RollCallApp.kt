package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.NoteAttachmentType
import com.example.data.repository.PendingAttachmentInput
import com.example.ui.components.MorningCheckInPopup
import com.example.ui.components.PhotoSourceSheet
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.CalendarEventsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SubjectsScreen
import com.example.ui.screens.SyncScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.UmberDivider
import com.example.util.DateUtils
import com.example.util.PhotoStorageHelper
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_TASKS = "tasks"
const val ROUTE_NOTES = "notes"
const val ROUTE_CALENDAR = "calendar"
const val ROUTE_SUBJECTS = "subjects"
const val ROUTE_SYNC = "sync"
const val ROUTE_ACCOUNT = "account"

private data class StudentNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val BottomNavDestinations = listOf(
    StudentNavItem(ROUTE_DASHBOARD, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    StudentNavItem(ROUTE_TASKS, R.string.nav_tasks, Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt, "nav_tasks"),
    StudentNavItem(ROUTE_NOTES, R.string.nav_notes, Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, "nav_notes"),
    StudentNavItem(ROUTE_CALENDAR, R.string.nav_calendar, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
    StudentNavItem(ROUTE_SUBJECTS, R.string.nav_subjects, Icons.Rounded.Book, Icons.Outlined.Book, "nav_subjects"),
    StudentNavItem(ROUTE_ACCOUNT, R.string.nav_account, Icons.Rounded.Person, Icons.Outlined.Person, "nav_account")
)

@Composable
fun RollCallApp(
    openCheckInFromNotification: Boolean = false,
    viewModel: AttendanceViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Shared photo & PDF upload state (zero-permission Photo Picker / SAF + on-demand Camera permission)
    var showPhotoSourceSheet by remember { mutableStateOf(false) }
    var showCameraPermissionDialog by remember { mutableStateOf(false) }
    var photoCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isImportingNoteMedia by remember { mutableStateOf(false) }
    var pendingNoteAttachments by remember { mutableStateOf<List<PendingAttachmentInput>>(emptyList()) }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = viewModel.persistPickedPhoto(uri)
                if (savedPath != null) {
                    photoCallback?.invoke(savedPath)
                } else {
                    snackbarHostState.showSnackbar("Could not load selected photo.")
                }
                photoCallback = null
            }
        }
    }

    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isImportingNoteMedia = true
                val paths = viewModel.persistPickedPhotos(uris)
                if (paths.isNotEmpty()) {
                    pendingNoteAttachments = pendingNoteAttachments + paths.map { path ->
                        PendingAttachmentInput(
                            type = NoteAttachmentType.IMAGE,
                            filePath = path
                        )
                    }
                } else {
                    snackbarHostState.showSnackbar("Could not import selected photos.")
                }
                isImportingNoteMedia = false
            }
        }
    }

    val multiPdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isImportingNoteMedia = true
                val added = mutableListOf<PendingAttachmentInput>()
                var failedMessage: String? = null
                uris.forEach { uri ->
                    viewModel.persistPickedPdf(uri)
                        .onSuccess { info ->
                            added.add(
                                PendingAttachmentInput(
                                    type = NoteAttachmentType.PDF,
                                    filePath = info.filePath,
                                    displayName = info.displayName,
                                    sizeBytes = info.sizeBytes,
                                    pageCount = info.pageCount
                                )
                            )
                        }
                        .onFailure { err ->
                            failedMessage = err.localizedMessage ?: "Could not attach selected PDF."
                        }
                }
                if (added.isNotEmpty()) {
                    pendingNoteAttachments = pendingNoteAttachments + added
                }
                if (failedMessage != null) {
                    snackbarHostState.showSnackbar(failedMessage.orEmpty())
                }
                isImportingNoteMedia = false
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scope.launch {
                isImportingNoteMedia = true
                val savedPath = viewModel.persistPickedPhoto(uri)
                if (savedPath != null) {
                    photoCallback?.invoke(savedPath)
                } else {
                    snackbarHostState.showSnackbar("Could not save captured photo.")
                }
                photoCallback = null
                isImportingNoteMedia = false
            }
        } else {
            photoCallback = null
        }
        pendingCameraUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (_, uri) = PhotoStorageHelper.createCameraCaptureTarget(context)
            pendingCameraUri = uri
            runCatching { takePictureLauncher.launch(uri) }
                .onFailure {
                    photoCallback = null
                    scope.launch { snackbarHostState.showSnackbar("Camera unavailable on this device.") }
                }
        } else {
            photoCallback = null
            showCameraPermissionDialog = true
        }
    }

    fun launchCameraFlow() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            val (_, uri) = PhotoStorageHelper.createCameraCaptureTarget(context)
            pendingCameraUri = uri
            runCatching { takePictureLauncher.launch(uri) }
                .onFailure {
                    photoCallback = null
                    scope.launch { snackbarHostState.showSnackbar("Camera unavailable on this device.") }
                }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result -> viewModel.handleDriveConsentResult(result.data) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) viewModel.exportCsvToUri(uri) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportJsonBackupToUri(uri) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importJsonBackupFromUri(uri) }

    LaunchedEffect(openCheckInFromNotification) {
        if (openCheckInFromNotification) {
            viewModel.openMorningPopupNow()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is UiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.text)
                is UiEffect.LaunchDriveConsent -> {
                    val req = IntentSenderRequest.Builder(effect.pendingIntent.intentSender).build()
                    runCatching { driveConsentLauncher.launch(req) }
                        .onFailure {
                            snackbarHostState.showSnackbar("Could not open Google Drive consent prompt.")
                        }
                }
            }
        }
    }

    MyApplicationTheme(accentKey = state.profile.accentKey) {
        if (!state.isLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack)
            )
            return@MyApplicationTheme
        }

        AnimatedContent(
            targetState = state.profile.onboardingCompleted,
            transitionSpec = { fadeIn(tween(380)) togetherWith fadeOut(tween(240)) },
            label = "root_onboarding_switch"
        ) { doneOnboarding ->
            if (!doneOnboarding) {
                OnboardingScreen(
                    initialProfile = state.profile,
                    existingIdCodes = state.issuedStudentIds.map { it.idCode }.toSet(),
                    networkStatus = state.networkStatus,
                    isDriveSyncing = state.isSyncing,
                    onAccentPreview = viewModel::updateAccentColor,
                    onRestoreFromDrive = viewModel::restoreFromGoogleDrive,
                    onFinish = viewModel::completeOnboarding
                )
            } else {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route

                fun navigateTab(route: String) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack)
                ) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        containerColor = ObsidianBlack,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = EspressoHigh,
                                    contentColor = BoneWhite,
                                    actionColor = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                        },
                        bottomBar = {
                            if (!useRail) {
                                SlidingIconBottomBar(
                                    destinations = BottomNavDestinations,
                                    currentRoute = currentRoute,
                                    studentName = state.profile.studentName,
                                    openTasksCount = state.openTasksCount,
                                    onSelectRoute = ::navigateTab
                                )
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = CharcoalBase,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    BottomNavDestinations.dropLast(1).forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateTab(dest.route) },
                                            icon = {
                                                NavSymbolIcon(
                                                    dest = dest,
                                                    selected = selected,
                                                    openTasksCount = state.openTasksCount,
                                                    studentName = state.profile.studentName,
                                                    tint = if (selected) MaterialTheme.colorScheme.primary else StoneMuted
                                                )
                                            },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                unselectedIconColor = StoneMuted
                                            ),
                                            modifier = Modifier.testTag(dest.testTag)
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    val accountDest = BottomNavDestinations.last()
                                    val accountSelected = currentRoute == accountDest.route
                                    NavigationRailItem(
                                        selected = accountSelected,
                                        onClick = { navigateTab(accountDest.route) },
                                        icon = {
                                            NavSymbolIcon(
                                                dest = accountDest,
                                                selected = accountSelected,
                                                openTasksCount = state.openTasksCount,
                                                studentName = state.profile.studentName,
                                                tint = if (accountSelected) MaterialTheme.colorScheme.primary else StoneMuted
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = StoneMuted
                                        ),
                                        modifier = Modifier.testTag(accountDest.testTag)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(1.dp)
                                        .background(UmberDivider)
                                )
                            }

                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                NavHost(
                                    navController = navController,
                                    startDestination = ROUTE_DASHBOARD,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 860.dp)
                                ) {
                                    composable(ROUTE_DASHBOARD) {
                                        DashboardScreen(
                                            state = state,
                                            onMarkDay = viewModel::markDay,
                                            onMarkSubject = viewModel::markSubject,
                                            onOpenSyncTab = { navigateTab(ROUTE_SYNC) },
                                            onOpenTasksTab = { navigateTab(ROUTE_TASKS) },
                                            onToggleTask = viewModel::toggleTaskCompleted,
                                            onOpenCalendarTab = { navigateTab(ROUTE_CALENDAR) },
                                            onOpenSubjectsTab = { navigateTab(ROUTE_SUBJECTS) },
                                            onOpenAccountTab = { navigateTab(ROUTE_ACCOUNT) },
                                            onPreviewPopup = viewModel::openMorningPopupNow
                                        )
                                    }

                                    composable(ROUTE_TASKS) {
                                        TasksScreen(
                                            state = state,
                                            onSaveTask = viewModel::saveTask,
                                            onToggleTask = viewModel::toggleTaskCompleted,
                                            onDeleteTask = viewModel::deleteTask,
                                            onClearCompleted = viewModel::clearCompletedTasks
                                        )
                                    }

                                    composable(ROUTE_NOTES) {
                                        NotesScreen(
                                            state = state,
                                            isImportingMedia = isImportingNoteMedia,
                                            pendingNoteAttachments = pendingNoteAttachments,
                                            onConsumePendingAttachments = { pendingNoteAttachments = emptyList() },
                                            onPickPhotosFromGallery = {
                                                multiPhotoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            onTakePhotoWithCamera = {
                                                photoCallback = { path ->
                                                    pendingNoteAttachments = pendingNoteAttachments + PendingAttachmentInput(
                                                        type = NoteAttachmentType.IMAGE,
                                                        filePath = path
                                                    )
                                                }
                                                launchCameraFlow()
                                            },
                                            onPickPdfs = {
                                                multiPdfPickerLauncher.launch(arrayOf("application/pdf"))
                                            },
                                            onSaveNote = viewModel::saveNote,
                                            onDeleteNote = viewModel::deleteNote,
                                            onDeleteAttachment = viewModel::deleteNoteAttachment,
                                            onShowMessage = viewModel::showMessage
                                        )
                                    }

                                    composable(ROUTE_CALENDAR) {
                                        CalendarEventsScreen(
                                            state = state,
                                            onSelectDate = viewModel::selectDate,
                                            onShiftMonth = viewModel::shiftMonth,
                                            onMarkDay = viewModel::markDay,
                                            onSaveEvent = viewModel::saveEvent,
                                            onDeleteEvent = viewModel::deleteEvent,
                                            onRequestPhoto = { cb ->
                                                photoCallback = cb
                                                showPhotoSourceSheet = true
                                            }
                                        )
                                    }

                                    composable(ROUTE_SUBJECTS) {
                                        SubjectsScreen(
                                            state = state,
                                            onSaveSubject = viewModel::saveSubject,
                                            onDeleteSubject = viewModel::deleteSubject,
                                            onMarkSubjectToday = { id, status ->
                                                viewModel.markSubject(id, state.todayIso, status)
                                            },
                                            onRequestPhoto = { cb ->
                                                photoCallback = cb
                                                showPhotoSourceSheet = true
                                            }
                                        )
                                    }

                                    composable(ROUTE_SYNC) {
                                        SyncScreen(
                                            state = state,
                                            onConnectDrive = viewModel::connectGoogleDrive,
                                            onDisconnectDrive = viewModel::disconnectGoogleDrive,
                                            onSyncNow = viewModel::syncNow,
                                            onToggleAutoSync = viewModel::toggleAutoSync,
                                            onToggleWifiOnly = viewModel::toggleWifiOnly,
                                            onExportCsv = {
                                                exportCsvLauncher.launch("rollcall_student_${DateUtils.todayIso()}.csv")
                                            },
                                            onExportJsonBackup = {
                                                exportJsonLauncher.launch("rollcall_backup_${DateUtils.todayIso()}.json")
                                            },
                                            onImportJsonBackup = {
                                                importJsonLauncher.launch(arrayOf("application/json", "text/*"))
                                            }
                                        )
                                    }

                                    composable(ROUTE_ACCOUNT) {
                                        AccountScreen(
                                            state = state,
                                            hasLocationPermission = viewModel.hasLocationPermission(),
                                            onEditProfile = viewModel::updateProfileBasics,
                                            onShuffleIdDesign = viewModel::shuffleIdCardDesign,
                                            onDeleteAccount = viewModel::deleteAccount,
                                            onPinCampusLocation = { radius ->
                                                viewModel.pinCurrentLocationAsCampus(radius)
                                            },
                                            onCheckCampusArrival = {
                                                viewModel.checkCampusArrival(userInitiated = true)
                                            },
                                            onUpdateLocationSettings = viewModel::updateLocationSettings,
                                            onClearCampusLocation = viewModel::clearCampusLocation,
                                            onOpenTasksTab = { navigateTab(ROUTE_TASKS) },
                                            onOpenCalendarTab = { navigateTab(ROUTE_CALENDAR) },
                                            onOpenSubjectsTab = { navigateTab(ROUTE_SUBJECTS) },
                                            onOpenSyncTab = { navigateTab(ROUTE_SYNC) },
                                            onExportCsv = {
                                                exportCsvLauncher.launch("rollcall_student_${DateUtils.todayIso()}.csv")
                                            },
                                            onExportJsonBackup = {
                                                exportJsonLauncher.launch("rollcall_backup_${DateUtils.todayIso()}.json")
                                            },
                                            onImportJsonBackup = {
                                                importJsonLauncher.launch(arrayOf("application/json", "text/*"))
                                            },
                                            onReplaySetup = viewModel::replayOnboarding
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Daily Popup Check-In Dialog
                    if (state.shouldShowMorningPopup) {
                        MorningCheckInPopup(
                            institutionLabel = state.profile.institutionName.ifBlank { state.profile.institutionType },
                            targetPercentage = state.profile.targetPercentage,
                            reminderTimeLabel = DateUtils.formatTime12h(
                                state.profile.reminderHour,
                                state.profile.reminderMinute
                            ),
                            currentStreak = state.currentStreak,
                            onMark = { status -> viewModel.markDay(state.todayIso, status) },
                            onDismiss = viewModel::dismissMorningPopup
                        )
                    }
                }
            }
        }

        if (showPhotoSourceSheet) {
            PhotoSourceSheet(
                onDismiss = { showPhotoSourceSheet = false },
                onPickFromGallery = {
                    galleryPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onTakePhotoWithCamera = { launchCameraFlow() }
            )
        }

        if (showCameraPermissionDialog) {
            AlertDialog(
                onDismissRequest = { showCameraPermissionDialog = false },
                containerColor = EspressoLow,
                title = { Text("Camera permission needed", color = BoneWhite) },
                text = {
                    Text(
                        "Enable Camera access in Settings to snap textbook pages directly. You can still attach photos from your gallery or upload PDFs without it.",
                        color = StoneMuted
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showCameraPermissionDialog = false
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Open Settings")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCameraPermissionDialog = false }) {
                        Text("Not now", color = StoneMuted)
                    }
                }
            )
        }
    }
}

@Composable
private fun NavSymbolIcon(
    dest: StudentNavItem,
    selected: Boolean,
    openTasksCount: Int,
    studentName: String,
    tint: Color
) {
    val label = stringResource(dest.labelRes)
    if (dest.route == ROUTE_ACCOUNT) {
        val initial = studentName.trim().firstOrNull()?.uppercaseChar()?.toString().orEmpty()
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    else EspressoHigh
                )
        ) {
            if (initial.isNotEmpty()) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.labelMedium,
                    color = tint,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    } else if (dest.route == ROUTE_TASKS && openTasksCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianBlack
                ) {
                    Text(openTasksCount.coerceAtMost(99).toString())
                }
            }
        ) {
            Icon(
                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
    } else {
        Icon(
            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun SlidingIconBottomBar(
    destinations: List<StudentNavItem>,
    currentRoute: String?,
    studentName: String,
    openTasksCount: Int,
    onSelectRoute: (String) -> Unit
) {
    val selectedIndex = remember(currentRoute, destinations) {
        val idx = destinations.indexOfFirst { it.route == currentRoute }
        if (idx >= 0) idx else 0
    }

    Surface(
        color = CharcoalBase,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(UmberDivider)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = EspressoLow,
                    border = BorderStroke(1.dp, UmberDivider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    ) {
                        val slotWidth = maxWidth / destinations.size
                        val indicatorOffset by animateDpAsState(
                            targetValue = slotWidth * selectedIndex,
                            animationSpec = spring(
                                dampingRatio = 0.76f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "bottom_bar_slide_indicator"
                        )

                        // Smoothly sliding active selection pill
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .offset(x = indicatorOffset)
                                .width(slotWidth)
                                .fillMaxHeight()
                        ) {}

                        // Fixed, non-scrolling row of 5 icon-only symbols
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            destinations.forEachIndexed { index, dest ->
                                val selected = index == selectedIndex
                                val iconTint by animateColorAsState(
                                    targetValue = if (selected) MaterialTheme.colorScheme.primary else StoneMuted,
                                    animationSpec = tween(180),
                                    label = "nav_icon_tint_${dest.route}"
                                )
                                val iconScale by animateFloatAsState(
                                    targetValue = if (selected) 1.12f else 1.0f,
                                    animationSpec = spring(
                                        dampingRatio = 0.7f,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "nav_icon_scale_${dest.route}"
                                )

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(bounded = true, color = MaterialTheme.colorScheme.primary),
                                            onClick = { onSelectRoute(dest.route) }
                                        )
                                        .testTag(dest.testTag)
                                ) {
                                    Box(modifier = Modifier.scale(iconScale)) {
                                        NavSymbolIcon(
                                            dest = dest,
                                            selected = selected,
                                            openTasksCount = openTasksCount,
                                            studentName = studentName,
                                            tint = iconTint
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
