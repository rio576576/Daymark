package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DayAttendanceStatus
import com.example.data.model.EventCategory
import com.example.data.model.NetworkStatus
import com.example.data.model.SubjectAttendanceStatus
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrickClay
import com.example.ui.theme.BrickClayDeep
import com.example.ui.theme.EspressoHigh
import com.example.ui.theme.EspressoLow
import com.example.ui.theme.EspressoMid
import com.example.ui.theme.MossSage
import com.example.ui.theme.MossSageDeep
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SandTaupe
import com.example.ui.theme.SandTaupeDeep
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StoneSubtle
import com.example.ui.theme.TerracottaDeep
import com.example.ui.theme.TerracottaGold
import com.example.ui.theme.UmberDivider
import com.example.ui.theme.WarmSand
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

fun dayStatusColor(status: DayAttendanceStatus): Color = when (status) {
    DayAttendanceStatus.PRESENT -> MossSage
    DayAttendanceStatus.ABSENT -> BrickClay
    DayAttendanceStatus.LATE -> TerracottaGold
    DayAttendanceStatus.HOLIDAY -> SandTaupe
}

fun dayStatusContainer(status: DayAttendanceStatus): Color = when (status) {
    DayAttendanceStatus.PRESENT -> MossSageDeep
    DayAttendanceStatus.ABSENT -> BrickClayDeep
    DayAttendanceStatus.LATE -> TerracottaDeep
    DayAttendanceStatus.HOLIDAY -> SandTaupeDeep
}

fun subjectStatusColor(status: SubjectAttendanceStatus): Color = when (status) {
    SubjectAttendanceStatus.PRESENT -> MossSage
    SubjectAttendanceStatus.ABSENT -> BrickClay
    SubjectAttendanceStatus.LATE -> TerracottaGold
    SubjectAttendanceStatus.EXCUSED -> SandTaupe
}

fun subjectStatusContainer(status: SubjectAttendanceStatus): Color = when (status) {
    SubjectAttendanceStatus.PRESENT -> MossSageDeep
    SubjectAttendanceStatus.ABSENT -> BrickClayDeep
    SubjectAttendanceStatus.LATE -> TerracottaDeep
    SubjectAttendanceStatus.EXCUSED -> SandTaupeDeep
}

fun eventCategoryColor(category: EventCategory): Color = when (category) {
    EventCategory.EXAM -> BrickClay
    EventCategory.EVENT -> WarmSand
    EventCategory.ASSIGNMENT -> TerracottaGold
    EventCategory.HOLIDAY -> MossSage
    EventCategory.REMINDER -> SandTaupe
}

@Composable
fun AttendanceRingGauge(
    percentage: Float,
    targetPercentage: Int,
    hasData: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 154.dp,
    strokeWidth: Dp = 13.dp
) {
    val animatedSweep by animateFloatAsState(
        targetValue = if (hasData) percentage.coerceIn(0f, 1f) * 360f else 0f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "ring_sweep"
    )
    val ringColor by animateColorAsState(
        targetValue = when {
            !hasData -> UmberDivider
            percentage * 100f >= targetPercentage -> MossSage
            percentage * 100f >= (targetPercentage - 12).coerceAtLeast(40) -> TerracottaGold
            else -> BrickClay
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "ring_color"
    )
    val primaryAccent = MaterialTheme.colorScheme.primary

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f + 4.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Outer subtle track
            drawArc(
                color = EspressoHigh,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            // Active attendance sweep
            if (animatedSweep > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            // Target tick marker on the ring
            val targetAngleRad = Math.toRadians((-90.0 + (targetPercentage / 100.0) * 360.0))
            val radius = arcSize.width / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val innerR = radius - stroke * 0.65f
            val outerR = radius + stroke * 0.65f
            drawLine(
                color = primaryAccent,
                start = Offset(
                    center.x + (innerR * cos(targetAngleRad)).toFloat(),
                    center.y + (innerR * sin(targetAngleRad)).toFloat()
                ),
                end = Offset(
                    center.x + (outerR * cos(targetAngleRad)).toFloat(),
                    center.y + (outerR * sin(targetAngleRad)).toFloat()
                ),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (hasData) "${(percentage * 100).toInt()}%" else "—",
                style = MaterialTheme.typography.displayMedium,
                color = BoneWhite
            )
            Text(
                text = "Goal $targetPercentage%",
                style = MaterialTheme.typography.labelSmall,
                color = primaryAccent
            )
        }
    }
}

@Composable
fun SyncStatusPill(
    networkStatus: NetworkStatus,
    isSyncing: Boolean,
    isDriveConnected: Boolean,
    pendingCount: Int,
    needsReconnect: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val (label, icon, tint, bgColor) = when {
        isSyncing -> SyncMeta("Syncing", Icons.Rounded.CloudSync, accent, EspressoHigh)
        !networkStatus.isOnline -> SyncMeta(
            if (pendingCount > 0) "Offline · $pendingCount" else "Offline",
            Icons.Rounded.CloudOff,
            SandTaupe,
            EspressoMid
        )
        needsReconnect -> SyncMeta("Reconnect", Icons.Rounded.ErrorOutline, BrickClay, BrickClayDeep)
        !isDriveConnected -> SyncMeta(
            if (pendingCount > 0) "Local · $pendingCount" else "Local",
            Icons.Rounded.CloudUpload,
            accent,
            EspressoMid
        )
        pendingCount > 0 -> SyncMeta("$pendingCount queued", Icons.Rounded.CloudUpload, TerracottaGold, TerracottaDeep)
        else -> SyncMeta("Synced", Icons.Rounded.CloudDone, MossSage, MossSageDeep)
    }

    val animatedBg by animateColorAsState(
        targetValue = bgColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sync_pill_bg"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = animatedBg,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = modifier
            .height(48.dp)
            .testTag("sync_status_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private data class SyncMeta(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tint: Color,
    val bg: Color
)

@Composable
fun SubjectQuickStatusRow(
    selectedStatus: SubjectAttendanceStatus?,
    onSelect: (SubjectAttendanceStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SubjectAttendanceStatus.entries.forEach { status ->
            val selected = selectedStatus == status
            val bg by animateColorAsState(
                targetValue = if (selected) subjectStatusContainer(status) else EspressoHigh,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "sub_btn_${status.short}"
            )
            val fg = if (selected) subjectStatusColor(status) else StoneSubtle
            val border = if (selected) subjectStatusColor(status).copy(alpha = 0.7f) else UmberDivider

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(status) }
                    .testTag("sub_status_${status.short.lowercase()}")
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = status.short,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = fg
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CoverPhotoSelectorField(
    photoPath: String?,
    label: String,
    onPickClick: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onPickClick,
        shape = RoundedCornerShape(16.dp),
        color = EspressoLow,
        border = BorderStroke(1.dp, UmberDivider),
        modifier = modifier
            .fillMaxWidth()
            .height(if (photoPath != null) 136.dp else 72.dp)
            .testTag("attach_photo_field")
    ) {
        if (!photoPath.isNullOrBlank()) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(ObsidianBlack.copy(alpha = 0.3f))
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianBlack.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = BoneWhite, modifier = Modifier.size(14.dp))
                        Text("Change photo", style = MaterialTheme.typography.labelSmall, color = BoneWhite)
                    }
                }
                IconButton(
                    onClick = onClearClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(ObsidianBlack.copy(alpha = 0.65f), CircleShape)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Remove photo",
                        tint = BoneWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EspressoHigh)
                ) {
                    Icon(
                        Icons.Rounded.AddAPhoto,
                        contentDescription = stringResource(R.string.cd_attach_photo),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(label, style = MaterialTheme.typography.titleSmall, color = BoneWhite)
                    Text(
                        "Pick from gallery or snap with camera",
                        style = MaterialTheme.typography.bodySmall,
                        color = StoneMuted
                    )
                }
            }
        }
    }
}

@Composable
fun AccentColorDotRow(
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        com.example.data.model.EarthAccentOptions.forEach { (key, name) ->
            val color = com.example.ui.theme.classAccentColor(key)
            val selected = selectedKey == key
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onSelect(key) }
                    .testTag("accent_dot_$key")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(color)
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = name,
                            tint = ObsidianBlack,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

fun formatWelcomeGreeting(studentName: String): String {
    val first = studentName
        .trim()
        .substringBefore(" ")
        .replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString()
        }
    return if (first.isNotBlank()) "Hi, $first" else "Hi there"
}

fun taskPriorityColor(priority: com.example.data.model.TaskPriority): Color = when (priority) {
    com.example.data.model.TaskPriority.HIGH -> BrickClay
    com.example.data.model.TaskPriority.MEDIUM -> TerracottaGold
    com.example.data.model.TaskPriority.LOW -> MossSage
}
