package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddToDrive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.NetworkStatus
import com.example.data.model.RollCallIdCardDesigns
import com.example.data.model.StudentProfile
import com.example.data.model.generateUniqueRollCallId
import com.example.ui.components.AccentColorDotRow
import com.example.ui.components.AutoSlashAcademicFields
import com.example.ui.components.RollCallStudentIdCard
import com.example.ui.components.joinAcademicParts
import com.example.ui.components.rollCallFieldColors
import com.example.ui.components.splitAcademicParts
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.EspressoMid
import com.example.ui.theme.MossSage
import com.example.ui.theme.MossSageDeep
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StoneSubtle
import com.example.ui.theme.TerracottaDeep
import com.example.ui.theme.TerracottaGold
import com.example.ui.theme.UmberDivider
import com.example.util.DateUtils
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TOTAL_STEPS = 7

@Composable
fun OnboardingScreen(
    initialProfile: StudentProfile,
    existingIdCodes: Set<String> = emptySet(),
    networkStatus: NetworkStatus = NetworkStatus(),
    isDriveSyncing: Boolean = false,
    onAccentPreview: (String) -> Unit,
    onRestoreFromDrive: () -> Unit = {},
    onFinish: (StudentProfile, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val initialParts = remember(initialProfile.gradeOrYear) { splitAcademicParts(initialProfile.gradeOrYear) }

    var step by remember { mutableIntStateOf(0) }
    var studentName by remember { mutableStateOf(initialProfile.studentName) }
    var institutionType by remember { mutableStateOf(initialProfile.institutionType.ifBlank { "College" }) }
    var institutionName by remember { mutableStateOf(initialProfile.institutionName) }
    var academicPart1 by remember { mutableStateOf(initialParts.first) }
    var academicPart2 by remember { mutableStateOf(initialParts.second) }
    var academicPart3 by remember { mutableStateOf(initialParts.third) }
    var targetPct by remember { mutableFloatStateOf(initialProfile.targetPercentage.toFloat()) }
    var accentKey by remember { mutableStateOf(initialProfile.accentKey) }
    var reminderEnabled by remember { mutableStateOf(initialProfile.reminderEnabled) }
    var reminderHour by remember { mutableIntStateOf(initialProfile.reminderHour) }
    var reminderMinute by remember { mutableIntStateOf(initialProfile.reminderMinute) }

    // Student ID card state (can be shuffled anytime)
    var generatedIdCode by remember(initialProfile.studentIdCode) {
        mutableStateOf(
            if (initialProfile.studentIdCode.isNotBlank()) initialProfile.studentIdCode
            else generateUniqueRollCallId(existingIdCodes)
        )
    }
    var cardDesignIndex by remember(initialProfile.idCardDesignIndex) {
        mutableIntStateOf(
            if (initialProfile.idCardDesignIndex in RollCallIdCardDesigns.indices) initialProfile.idCardDesignIndex
            else RollCallIdCardDesigns.indices.random()
        )
    }

    var notificationsGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> notificationsGranted = granted }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        locationGranted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    BackHandler(enabled = step > 0) {
        step--
    }

    val infinite = rememberInfiniteTransition(label = "hero_breathe")
    val heroScale by infinite.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_scale"
    )

    var enterVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { enterVisible = true }

    val combinedGrade = joinAcademicParts(institutionType, academicPart1, academicPart2, academicPart3)

    val detailsValid = if (institutionType == "College") {
        studentName.isNotBlank() &&
            institutionName.isNotBlank() &&
            academicPart1.isNotBlank() &&
            academicPart2.isNotBlank() &&
            academicPart3.isNotBlank()
    } else {
        studentName.isNotBlank() &&
            institutionName.isNotBlank() &&
            academicPart1.isNotBlank() &&
            academicPart2.isNotBlank()
    }

    fun buildFinalProfile(): StudentProfile = initialProfile.copy(
        onboardingCompleted = true,
        studentName = studentName.trim(),
        institutionType = institutionType,
        institutionName = institutionName.trim(),
        gradeOrYear = combinedGrade,
        targetPercentage = targetPct.toInt(),
        accentKey = accentKey,
        reminderEnabled = reminderEnabled,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute,
        studentIdCode = generatedIdCode,
        idCardDesignIndex = cardDesignIndex.coerceIn(0, RollCallIdCardDesigns.lastIndex),
        profileLocked = false
    )

    val canProceed = if (step == 1) detailsValid else true

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top step indicator & back arrow
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (step > 0) {
                    IconButton(onClick = { step-- }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = BoneWhite
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(TOTAL_STEPS) { idx ->
                        val active = idx <= step
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (idx == step) 24.dp else 8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary else EspressoHigh
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.size(48.dp))
            }

            // Animated Step Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally(spring(stiffness = 380f)) { if (forward) it / 2 else -it / 2 } + fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(spring(stiffness = 380f)) { if (forward) -it / 2 else it / 2 } + fadeOut(tween(170)))
                    },
                    label = "onboarding_steps"
                ) { currentStep ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (currentStep) {
                            // STEP 0 — Welcome + Auto-Restore from Google Drive
                            0 -> {
                                val previewPainter = if (LocalInspectionMode.current) {
                                    painterResource(R.drawable.img_onboarding_hero_1798634526155)
                                } else null
                                AsyncImage(
                                    model = R.drawable.img_onboarding_hero_1798634526155,
                                    contentDescription = stringResource(R.string.cd_onboarding_hero),
                                    placeholder = previewPainter,
                                    error = previewPainter,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth(0.84f)
                                        .aspectRatio(4f / 3f)
                                        .scale(heroScale)
                                        .clip(RoundedCornerShape(24.dp))
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Your college days,\nquietly organized.",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = BoneWhite,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.alpha(if (enterVisible) 1f else 0f)
                                )
                                Text(
                                    text = "Get your personal Daymark ID, track attendance in one tap, pin campus GPS arrival, and back up automatically to Google Drive.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = StoneMuted,
                                    textAlign = TextAlign.Center
                                )
                            }

                            // STEP 1 — Student Details (always editable, no lock/warning)
                            1 -> {
                                Text(
                                    text = "Tell us where you study",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = BoneWhite,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "You can update these details anytime in Account settings.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StoneMuted,
                                    textAlign = TextAlign.Center
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    listOf(
                                        Triple("College", Icons.Rounded.School, "Degree, Sem, Branch"),
                                        Triple("School", Icons.Rounded.MenuBook, "Grade, Section")
                                    ).forEach { (type, icon, hint) ->
                                        val selected = institutionType == type
                                        Surface(
                                            onClick = { institutionType = type },
                                            shape = RoundedCornerShape(18.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else EspressoLow,
                                            border = BorderStroke(
                                                1.5.dp,
                                                if (selected) MaterialTheme.colorScheme.primary else UmberDivider
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(98.dp)
                                                .testTag("institution_type_${type.lowercase()}")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.Center,
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Icon(
                                                    icon,
                                                    contentDescription = type,
                                                    tint = if (selected) MaterialTheme.colorScheme.primary else StoneMuted,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(type, style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                                Text(hint, style = MaterialTheme.typography.labelSmall, color = StoneSubtle)
                                            }
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = studentName,
                                    onValueChange = { studentName = it },
                                    label = { Text("Your Name *") },
                                    placeholder = { Text("e.g. Rio") },
                                    singleLine = true,
                                    colors = rollCallFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_name_input")
                                )
                                OutlinedTextField(
                                    value = institutionName,
                                    onValueChange = { institutionName = it },
                                    label = { Text("$institutionType Name *") },
                                    placeholder = { Text(if (institutionType == "College") "e.g. GIET" else "e.g. Oakridge High") },
                                    singleLine = true,
                                    colors = rollCallFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_institution_input")
                                )
                                AutoSlashAcademicFields(
                                    institutionType = institutionType,
                                    part1 = academicPart1,
                                    part2 = academicPart2,
                                    part3 = academicPart3,
                                    onPart1Change = { academicPart1 = it },
                                    onPart2Change = { academicPart2 = it },
                                    onPart3Change = { academicPart3 = it }
                                )
                                if (!detailsValid) {
                                    Text(
                                        text = "All details above are required to continue.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            // STEP 2 — Attendance Goal & Earth Accent (Touchable Circular Dial, no slider bar)
                            2 -> {
                                val targetInt = targetPct.toInt()
                                val maxMissPerHundred = (100 - targetInt).coerceAtLeast(0)
                                Text(
                                    text = "SET YOUR TARGET",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Goal & Earth Accent",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = BoneWhite,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Drag or tap the circle to set your minimum target, then choose your palette.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StoneMuted,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                InteractiveTargetDial(
                                    valuePct = targetInt,
                                    onValueChange = { targetPct = it.toFloat() },
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("onboarding_target_dial")
                                )

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "Buffer: miss up to $maxMissPerHundred of every 100 classes",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = EspressoLow,
                                    border = BorderStroke(1.dp, UmberDivider),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            "Earth Accent Palette",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = BoneWhite
                                        )
                                        AccentColorDotRow(
                                            selectedKey = accentKey,
                                            onSelect = {
                                                accentKey = it
                                                onAccentPreview(it)
                                            }
                                        )
                                    }
                                }
                            }

                            // STEP 3 — DEDICATED FRESH SCREEN: Daily Popup Reminder
                            3 -> {
                                Text(
                                    text = "DAILY CHECK-IN",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "When should we\nremind you?",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = BoneWhite,
                                    textAlign = TextAlign.Center
                                )

                                // Editorial Radial Clock Centerpiece
                                RadialReminderClockPreview(
                                    hour = reminderHour,
                                    minute = reminderMinute,
                                    enabled = reminderEnabled,
                                    accentColor = MaterialTheme.colorScheme.primary
                                )

                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = EspressoLow,
                                    border = BorderStroke(1.dp, UmberDivider),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Alarm,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Column {
                                                    Text(
                                                        "Popup Reminder Message",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = BoneWhite
                                                    )
                                                    Text(
                                                        if (reminderEnabled) "Fires daily if unmarked" else "Turned off",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = StoneMuted
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = reminderEnabled,
                                                onCheckedChange = { reminderEnabled = it },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = ObsidianBlack,
                                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                                    uncheckedThumbColor = StoneMuted,
                                                    uncheckedTrackColor = EspressoHigh
                                                )
                                            )
                                        }

                                        if (reminderEnabled) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    onClick = {
                                                        val total = (reminderHour * 60 + reminderMinute - 15 + 1440) % 1440
                                                        reminderHour = total / 60
                                                        reminderMinute = total % 60
                                                    },
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = EspressoHigh,
                                                    border = BorderStroke(1.dp, UmberDivider),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("reminder_minus_15")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                                                        Text("−15m", style = MaterialTheme.typography.labelLarge, color = BoneWhite)
                                                    }
                                                }

                                                Text(
                                                    text = DateUtils.formatTime12h(reminderHour, reminderMinute),
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )

                                                Surface(
                                                    onClick = {
                                                        val total = (reminderHour * 60 + reminderMinute + 15) % 1440
                                                        reminderHour = total / 60
                                                        reminderMinute = total % 60
                                                    },
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = EspressoHigh,
                                                    border = BorderStroke(1.dp, UmberDivider),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("reminder_plus_15")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                                                        Text("+15m", style = MaterialTheme.typography.labelLarge, color = BoneWhite)
                                                    }
                                                }
                                            }

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.horizontalScroll(rememberScrollState())
                                            ) {
                                                listOf(
                                                    7 to 0, 7 to 30, 8 to 0, 8 to 30,
                                                    9 to 0, 9 to 30, 10 to 0, 10 to 30
                                                ).forEach { (h, m) ->
                                                    val active = reminderHour == h && reminderMinute == m
                                                    Surface(
                                                        onClick = {
                                                            reminderHour = h
                                                            reminderMinute = m
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = if (active) MaterialTheme.colorScheme.primaryContainer else EspressoHigh,
                                                        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else UmberDivider),
                                                        modifier = Modifier.height(48.dp)
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier.padding(horizontal = 14.dp)
                                                        ) {
                                                            Text(
                                                                DateUtils.formatTime12h(h, m),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = if (active) MaterialTheme.colorScheme.primary else StoneMuted
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Live Mini Preview of the Daily Popup Reminder Message
                                if (reminderEnabled) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = EspressoMid,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.NotificationsActive,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Preview · ${DateUtils.formatTime12h(reminderHour, reminderMinute)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "Going to ${institutionName.ifBlank { institutionType }} today?",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = BoneWhite
                                                )
                                                Text(
                                                    text = "Mark Present, Late, Absent, or Holiday in one tap.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = StoneMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // STEP 4 — Alerts & Campus GPS Permissions (NO Camera here!)
                            4 -> {
                                Text(
                                    text = "Alerts & campus detection",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = BoneWhite,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Camera permission is only requested later when you choose to take a photo for a class or event.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StoneMuted,
                                    textAlign = TextAlign.Center
                                )
                                OnboardingPermissionCard(
                                    title = "Daily ${DateUtils.formatTime12h(reminderHour, reminderMinute)} Popup Reminder",
                                    subtitle = "Shows a popup alert each day if today isn't marked yet.",
                                    icon = Icons.Rounded.NotificationsActive,
                                    granted = notificationsGranted,
                                    buttonLabel = "Allow Alerts",
                                    onRequest = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            notificationsGranted = true
                                        }
                                    }
                                )
                                OnboardingPermissionCard(
                                    title = "Campus Location Auto-Mark",
                                    subtitle = "Automatically marks Present when you reach ${institutionName.ifBlank { institutionType }}.",
                                    icon = Icons.Rounded.LocationOn,
                                    granted = locationGranted,
                                    buttonLabel = "Allow GPS",
                                    onRequest = {
                                        locationPermLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                )
                            }

                            // STEP 5 — Daymark Student ID Card Reveal (clean vector designs, shuffle anytime)
                            5 -> {
                                Text(
                                    text = "YOUR DAYMARK ID",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Meet your student ID",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = BoneWhite,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Fresh design picked from ${RollCallIdCardDesigns.size} clean templates. Shuffle anytime.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StoneMuted,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                RollCallStudentIdCard(
                                    studentName = studentName,
                                    institutionType = institutionType,
                                    institutionName = institutionName,
                                    gradeOrYear = combinedGrade,
                                    idCode = generatedIdCode,
                                    designIndex = cardDesignIndex,
                                    modifier = Modifier.testTag("onboarding_id_card_preview")
                                )

                                val designMeta = RollCallIdCardDesigns.getOrNull(cardDesignIndex)
                                if (designMeta != null) {
                                    Text(
                                        text = "${designMeta.name} (${cardDesignIndex + 1}/${RollCallIdCardDesigns.size}) · ${designMeta.tagline}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StoneMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val others = RollCallIdCardDesigns.indices.filter { it != cardDesignIndex }
                                        cardDesignIndex = others.random()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("shuffle_id_design_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Shuffle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Shuffle Design",
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            // STEP 6 — Save ID to Google Drive (Online or Skip)
                            6 -> {
                                Text(
                                    text = "CLOUD BACKUP",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Save your ID to Google Drive",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = BoneWhite,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Store your Daymark ID and attendance online so you can recover everything even after clearing data or switching phones.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StoneMuted,
                                    textAlign = TextAlign.Center
                                )

                                RollCallStudentIdCard(
                                    studentName = studentName,
                                    institutionType = institutionType,
                                    institutionName = institutionName,
                                    gradeOrYear = combinedGrade,
                                    idCode = generatedIdCode,
                                    designIndex = cardDesignIndex,
                                    compact = true
                                )

                                // Live online/offline status pill
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (networkStatus.isOnline) MossSageDeep else TerracottaDeep,
                                    border = BorderStroke(
                                        1.dp,
                                        if (networkStatus.isOnline) MossSage.copy(alpha = 0.45f) else TerracottaGold.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (networkStatus.isOnline) Icons.Rounded.Wifi else Icons.Rounded.CloudOff,
                                            contentDescription = null,
                                            tint = if (networkStatus.isOnline) MossSage else TerracottaGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (networkStatus.isOnline) {
                                                "Online (${networkStatus.transportLabel}) — Ready to save"
                                            } else {
                                                "Offline — You can skip and connect Drive later"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (networkStatus.isOnline) MossSage else TerracottaGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Action Area
            Spacer(modifier = Modifier.height(12.dp))
            when (step) {
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { step = 1 },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("onboarding_next_button")
                        ) {
                            Text("Set Up My Tracker", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        OutlinedButton(
                            onClick = onRestoreFromDrive,
                            enabled = !isDriveSyncing,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, UmberDivider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("onboarding_restore_drive_button")
                        ) {
                            if (isDriveSyncing) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Restoring from Drive…", color = BoneWhite, style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(
                                    Icons.Rounded.AddToDrive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Restore from Google Drive", color = BoneWhite, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                5 -> {
                    Button(
                        onClick = { step = 6 },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("id_continue_button")
                    ) {
                        Text(
                            text = "Continue",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                6 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onFinish(buildFinalProfile(), true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("connect_drive_save_id_button")
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Connect Google Drive & Save ID",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { onFinish(buildFinalProfile(), false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("skip_drive_finish_button")
                        ) {
                            Text(
                                "Skip for now (add later)",
                                color = StoneMuted,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                else -> {
                    Button(
                        onClick = { if (canProceed) step++ },
                        enabled = canProceed,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = EspressoHigh,
                            disabledContentColor = StoneSubtle
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_next_button")
                    ) {
                        Text("Continue", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveTargetDial(
    valuePct: Int,
    onValueChange: (Int) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val clampedValue = valuePct.coerceIn(50, 95)
    val fraction = (clampedValue - 50) / 45f
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 700f),
        label = "target_dial_fraction"
    )
    var lastEmitted by remember { mutableIntStateOf(clampedValue) }

    fun updateFromPoint(point: Offset, boxWidth: Float, boxHeight: Float) {
        val center = Offset(boxWidth / 2f, boxHeight / 2f)
        val dx = point.x - center.x
        val dy = point.y - center.y
        val rawDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        val normalized = (rawDeg + 360f) % 360f
        // Map open 270° horseshoe: 135° (bottom-left) = 50% -> 45° (bottom-right) = 95%
        val shifted = (normalized - 135f + 360f) % 360f
        val clampedDeg = when {
            shifted <= 270f -> shifted
            shifted > 315f -> 0f
            else -> 270f
        }
        val nextFrac = (clampedDeg / 270f).coerceIn(0f, 1f)
        val snapped = (((50f + nextFrac * 45f) / 5f).roundToInt() * 5).coerceIn(50, 95)
        if (snapped != lastEmitted) {
            lastEmitted = snapped
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onValueChange(snapped)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(236.dp)
            .semantics {
                contentDescription = "Minimum attendance target $clampedValue percent. Drag or tap the ring to adjust."
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    updateFromPoint(offset, size.width.toFloat(), size.height.toFloat())
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    updateFromPoint(change.position, size.width.toFloat(), size.height.toFloat())
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2f + 14.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val radius = arcSize.width / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Soft radial ambient glow behind active dial
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.20f), Color.Transparent),
                    center = center,
                    radius = radius * 1.18f
                ),
                radius = radius * 1.18f,
                center = center
            )

            // Background recessed track arc (270° horseshoe)
            drawArc(
                color = EspressoHigh,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // 10 crisp tick dots marking 5% steps from 50% to 95%
            for (stepIdx in 0..9) {
                val deg = 135.0 + (stepIdx / 9.0) * 270.0
                val rad = deg * PI / 180.0
                val tx = center.x + (radius * cos(rad)).toFloat()
                val ty = center.y + (radius * sin(rad)).toFloat()
                val passed = (50 + stepIdx * 5) <= clampedValue
                drawCircle(
                    color = if (passed) ObsidianBlack.copy(alpha = 0.45f) else StoneSubtle.copy(alpha = 0.45f),
                    radius = if (stepIdx == 0 || stepIdx == 9) 2.5.dp.toPx() else 2.dp.toPx(),
                    center = Offset(tx, ty)
                )
            }

            // Active sweep arc
            val sweepDeg = (animatedFraction * 270f).coerceAtLeast(3f)
            drawArc(
                color = accentColor,
                startAngle = 135f,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Touchable circular knob handle anchored on the arc tip
            val knobRad = (135.0 + sweepDeg) * PI / 180.0
            val knobCenter = Offset(
                center.x + (radius * cos(knobRad)).toFloat(),
                center.y + (radius * sin(knobRad)).toFloat()
            )
            // Outer halo
            drawCircle(
                color = accentColor.copy(alpha = 0.28f),
                radius = 20.dp.toPx(),
                center = knobCenter
            )
            // Crisp dark rim separating knob from track
            drawCircle(
                color = ObsidianBlack,
                radius = 14.5.dp.toPx(),
                center = knobCenter
            )
            // Accent knob body
            drawCircle(
                color = accentColor,
                radius = 11.5.dp.toPx(),
                center = knobCenter
            )
            // Inner center dot for tactile handle feel
            drawCircle(
                color = ObsidianBlack,
                radius = 3.5.dp.toPx(),
                center = knobCenter
            )
        }

        // Clean centered readout (zero overlap!)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clampedValue%",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 48.sp
                ),
                color = BoneWhite
            )
            Text(
                text = "MINIMUM GOAL",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                color = accentColor
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = StoneSubtle,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Drag ring",
                    style = MaterialTheme.typography.labelSmall,
                    color = StoneSubtle
                )
            }
        }

        // Endpoint scale labels inside bottom horseshoe opening
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.72f)
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("50%", style = MaterialTheme.typography.labelSmall, color = StoneSubtle)
            Text("95%", style = MaterialTheme.typography.labelSmall, color = StoneSubtle)
        }
    }
}

@Composable
private fun RadialReminderClockPreview(
    hour: Int,
    minute: Int,
    enabled: Boolean,
    accentColor: Color
) {
    val angleFraction = ((hour % 12) * 60 + minute) / 720f
    val periodLabel = if (hour >= 12) "PM" else "AM"

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(196.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f - 10.dp.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)

            // Subtle warm radial glow
            if (enabled) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.22f), Color.Transparent),
                        center = center,
                        radius = radius * 1.1f
                    ),
                    radius = radius * 1.1f,
                    center = center
                )
            }

            // Base outer ring
            drawCircle(
                color = EspressoHigh,
                radius = radius,
                center = center,
                style = Stroke(width = 8.dp.toPx())
            )

            // 12 hour tick marks
            for (i in 0 until 12) {
                val theta = (i * 30.0 - 90.0) * PI / 180.0
                val innerR = radius - 14.dp.toPx()
                val outerR = radius - 6.dp.toPx()
                drawLine(
                    color = if (i % 3 == 0) accentColor.copy(alpha = 0.65f) else UmberDivider,
                    start = Offset(center.x + (innerR * cos(theta)).toFloat(), center.y + (innerR * sin(theta)).toFloat()),
                    end = Offset(center.x + (outerR * cos(theta)).toFloat(), center.y + (outerR * sin(theta)).toFloat()),
                    strokeWidth = if (i % 3 == 0) 2.5.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Sweep arc representing the selected reminder time
            if (enabled) {
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = (angleFraction * 360f).coerceAtLeast(6f),
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )

                val handAngle = (angleFraction * 360.0 - 90.0) * PI / 180.0
                val dotX = center.x + (radius * cos(handAngle)).toFloat()
                val dotY = center.y + (radius * sin(handAngle)).toFloat()
                drawCircle(color = ObsidianBlack, radius = 9.dp.toPx(), center = Offset(dotX, dotY))
                drawCircle(color = accentColor, radius = 6.dp.toPx(), center = Offset(dotX, dotY))
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = DateUtils.formatTime12h(hour, minute).substringBefore(" "),
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) BoneWhite else StoneSubtle
            )
            Text(
                text = if (enabled) "$periodLabel · DAILY" else "OFF",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                color = if (enabled) accentColor else StoneSubtle
            )
        }
    }
}

@Composable
private fun OnboardingPermissionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    granted: Boolean,
    buttonLabel: String,
    onRequest: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EspressoLow,
        border = BorderStroke(1.dp, if (granted) MossSage.copy(alpha = 0.5f) else UmberDivider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (granted) MossSageDeep else EspressoHigh)
            ) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                    contentDescription = title,
                    tint = if (granted) MossSage else MaterialTheme.colorScheme.primary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = StoneMuted)
            }
            if (granted) {
                Text("Allowed", style = MaterialTheme.typography.labelMedium, color = MossSage)
            } else {
                Surface(
                    onClick = onRequest,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.height(48.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Text(buttonLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
